package com.jamesyusuke.pccrusher.time;

import com.jamesyusuke.pccrusher.ExampleMod;
import com.jamesyusuke.pccrusher.island.SpawnIsland;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class TimeTravel {
    private static final String DEPARTURE = "pc_crusher:time_departure";
    private static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(Registries.FEATURE, ExampleMod.MODID);
    private static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, ExampleMod.MODID);
    static final Map<Era, Supplier<SoundEvent>> THEMES = new EnumMap<>(Era.class);

    static final Supplier<SoundEvent> FINALE = SOUNDS.register("music.midnight", SoundEvent::createVariableRangeEvent);

    private TimeTravel() {}

    public static void register(IEventBus modBus) {
        for (Era era : new Era[] {Era.PAST, Era.FUTURE, Era.CONFLUENCE, Era.BUREAU, Era.ZERO_HOUR}) {
            THEMES.put(era, SOUNDS.register("music.era." + era.key.location().getPath(), SoundEvent::createVariableRangeEvent));
        }
        SOUNDS.register(modBus);
        Chronology.register(modBus);
        Finale.register(modBus);
        FEATURES.register("time_city", TimeCityFeature::new);
        FEATURES.register(modBus);
        NeoForge.EVENT_BUS.addListener(CitySite::load);
        NeoForge.EVENT_BUS.addListener(TimeTravel::tick);
        NeoForge.EVENT_BUS.addListener(TimeTravel::useClock);
    }

    public static void onVictory(ServerPlayer player) {
        // Leave the player in the arena for the final animation, XP and drops.
        player.getPersistentData().putLong(DEPARTURE, player.serverLevel().getGameTime() + 60);
        player.displayClientMessage(Component.translatable("pc_crusher.time.departure"), true);
    }

    private static void tick(ServerTickEvent.Post event) {
        for (ServerPlayer player : event.getServer().getPlayerList().getPlayers()) {
            if (player instanceof FakePlayer || Finale.tick(player)) {
                continue;
            }
            ServerLevel level = player.serverLevel();
            boolean eligible = player.isAlive() && !player.isSpectator();
            var data = player.getPersistentData();
            if (data.contains(DEPARTURE)) {
                if (!eligible || level.dimension() != Level.OVERWORLD) {
                    data.remove(DEPARTURE);
                } else if (level.getGameTime() >= data.getLong(DEPARTURE)) {
                    data.remove(DEPARTURE);
                    travel(player, Era.CONFLUENCE);
                }
                continue;
            }
            if (eligible && Chronology.visit(player)) continue;
            Era city = Era.city(level.dimension());
            if (city != null && eligible) {
                int offset = CitySite.nearestPlaza(level, player.getBlockX());
                if (player.blockPosition().closerThan(Era.PLAZA.offset(offset, 0, 0), 17)) {
                    if (!Chronology.redGate(player, city, offset)) checkGates(player, city, offset);
                }
            }
        }
    }

    private static void checkGates(ServerPlayer player, Era city, int offset) {
        BlockPos pos = player.blockPosition();
        for (Era.Gate gate : city.gates()) {
            BlockPos center = gate.center().offset(offset, 0, 0);
            if (!player.serverLevel().getBlockState(center.below()).is(gate.destination().light)) {
                continue;
            }
            if (gate.contains(pos.offset(-offset, 0, 0)) && player.isShiftKeyDown()
                    && player.serverLevel().getBlockState(pos.below()).is(gate.destination().light)) {
                travel(player, gate.destination());
                return;
            }
            if (player.tickCount % 10 == 0) {
                if (pos.closerThan(center, 5)) {
                    player.displayClientMessage(Component.translatable("pc_crusher.time.enter", gate.destination().title()), true);
                }
                player.serverLevel().sendParticles(ParticleTypes.END_ROD, center.getX() + 0.5, center.getY() + 1.1,
                        center.getZ() + 0.5, 4, gate.x() == 0 ? 0.85 : 0.1, 1.0, gate.z() == 0 ? 0.85 : 0.1, 0.015);
            }
        }
    }

    private static void useClock(PlayerInteractEvent.RightClickItem event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player instanceof FakePlayer
                || !event.getItemStack().is(Items.CLOCK) || player.isSpectator() || !player.isAlive()
                || Finale.busy(player) || player.getPersistentData().contains(DEPARTURE)) {
            return;
        }
        var key = player.serverLevel().dimension();
        if (key == Level.OVERWORLD && (completed(player, "eclipse_king") || completed(player, "rush"))) {
            travel(player, Era.CONFLUENCE);
        } else if (Era.at(key) != null) {
            travel(player, Era.HOME);
        } else {
            return;
        }
        player.getCooldowns().addCooldown(Items.CLOCK, 20);
        event.setCancellationResult(InteractionResult.SUCCESS);
        event.setCanceled(true);
    }

    private static boolean completed(ServerPlayer player, String id) {
        var advancement = player.server.getAdvancements().get(ResourceLocation.fromNamespaceAndPath(ExampleMod.MODID, "bosses/" + id));
        return advancement != null && player.getAdvancements().getOrStartProgress(advancement).isDone();
    }

    static void travel(ServerPlayer player, Era destination) {
        ServerLevel level = player.server.getLevel(destination.key);
        BlockPos arrival = level == null ? null : landing(level, destination);
        if (arrival == null) {
            player.displayClientMessage(Component.translatable("pc_crusher.time.unavailable"), true);
            return;
        }
        player.teleportTo(level, arrival.getX() + 0.5, arrival.getY(), arrival.getZ() + 0.5, 180, 0);
        if (player.serverLevel() != level) {
            return;
        }
        player.setDeltaMovement(Vec3.ZERO);
        player.resetFallDistance();
        level.playSound(null, arrival, SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.8F, 1.25F);
        if (destination == Era.HOME) {
            if (Finale.pending(player)) return;
            player.sendSystemMessage(Component.translatable("pc_crusher.time.returned"));
        } else if (destination == Era.BUREAU || destination == Era.ZERO_HOUR) {
            player.sendSystemMessage(Component.translatable("pc_crusher.time." + destination.key.location().getPath() + ".welcome"));
        } else {
            if (destination != Era.CONFLUENCE) {
                player.sendSystemMessage(Component.translatable("pc_crusher.time.red_gate"));
            }
            var gates = destination.gates();
            player.sendSystemMessage(Component.translatable("pc_crusher.time.welcome", destination.title(),
                    gates.get(0).destination().title(), gates.get(1).destination().title()));
        }
    }

    private static BlockPos landing(ServerLevel level, Era destination) {
        BlockPos center;
        if (destination == Era.HOME) {
            center = SpawnIsland.isEnabled(level) ? new BlockPos(0, SpawnIsland.SURFACE_Y + 1, 0) : level.getSharedSpawnPos();
        } else if (destination == Era.BUREAU || destination == Era.ZERO_HOUR) {
            center = Era.PLAZA.south(16);
        } else {
            center = CitySite.arrival(level);
        }
        // Load the destination before teleporting. Never overwrite edits to the plaza.
        level.getChunkAt(center);
        int radius = destination == Era.HOME ? 16 : 6;
        for (BlockPos pos : BlockPos.withinManhattan(center, radius, 3, radius)) {
            if (safe(level, pos)) return pos.immutable();
        }
        if (destination == Era.HOME) {
            // The original plaza can be built over. Try the surface without clearing any blocks.
            for (BlockPos column : BlockPos.withinManhattan(center, 16, 0, 16)) {
                BlockPos pos = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, column);
                if (pos.getY() >= center.getY() - 16 && pos.getY() < level.getMaxBuildHeight() - 1
                        && safe(level, pos)) return pos;
            }
        }
        return null;
    }

    private static boolean safe(ServerLevel level, BlockPos pos) {
        var floor = level.getBlockState(pos.below());
        return floor.isFaceSturdy(level, pos.below(), Direction.UP) && !floor.is(Blocks.MAGMA_BLOCK)
                && !floor.is(Blocks.CAMPFIRE) && !floor.is(Blocks.SOUL_CAMPFIRE)
                && level.isEmptyBlock(pos) && level.isEmptyBlock(pos.above()) && level.getWorldBorder().isWithinBounds(pos);
    }
}
