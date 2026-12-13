package com.jamesyusuke.pccrusher.boss;

import com.jamesyusuke.pccrusher.ExampleMod;
import com.jamesyusuke.pccrusher.island.EncounterSpawn;
import com.jamesyusuke.pccrusher.island.SpawnIsland;
import com.jamesyusuke.pccrusher.time.TimeTravel;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class BossEncounters {
    static final int RESET_TICKS = 200;
    private static final String SAVE_ID = ExampleMod.MODID + "_boss_arena";
    private static final BossArena[] ARENAS = BossArena.values();
    private static final List<BlockPos> SPAWN_OFFSETS = List.of(BlockPos.ZERO, new BlockPos(6, 0, 0),
            new BlockPos(-6, 0, 0), new BlockPos(0, 0, 6), new BlockPos(0, 0, -6));
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, ExampleMod.MODID);
    private static final DeferredRegister<SoundEvent> MUSIC = DeferredRegister.create(Registries.SOUND_EVENT, ExampleMod.MODID);
    public static final DeferredHolder<EntityType<?>, EntityType<ArenaBoss>> BOSS = ENTITIES.register("arena_boss", id ->
            EntityType.Builder.of(ArenaBoss::new, MobCategory.MONSTER).sized(1.3F, 2.32F)
                    .clientTrackingRange(8).noSave().build(id.toString()));

    private BossEncounters() {}

    public static void register(IEventBus modBus) {
        for (BossKind kind : BossKind.ORDER) {
            MUSIC.register(kind.music.getLocation().getPath(), () -> kind.music);
        }
        MUSIC.register(modBus);
        ENTITIES.register(modBus);
        AttackParticleOptions.PARTICLES.register(modBus);
        modBus.addListener(BossEncounters::registerAttributes);
        NeoForge.EVENT_BUS.addListener(BossEncounters::tickLevel);
    }

    private static void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(BOSS.get(), ArenaBoss.attributes().build());
    }

    public static boolean isParticipant(ServerPlayer player) {
        return player.isAlive() && !player.isSpectator() && !(player instanceof FakePlayer);
    }

    private static void tickLevel(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !SpawnIsland.isEnabled(level)
                || level.getGameTime() % 10 != 0 || level.getDifficulty() == Difficulty.PEACEFUL) {
            return;
        }
        updateEncounters(level);
    }

    static void updateEncounters(ServerLevel level) {
        EncounterData data = data(level);
        long now = level.getGameTime();
        for (BossArena arena : ARENAS) {
            List<ServerPlayer> players = level.getPlayers(player -> isParticipant(player) && arena.contains(player.blockPosition()));
            data.updatePresence(arena, !players.isEmpty(), now);
            if (players.isEmpty() || data.defeatedThisVisit.contains(arena)
                    || (arena == BossArena.RUSH && now < data.nextRushSpawn)) {
                continue;
            }
            ArenaBoss active = data.active.get(arena);
            if (active != null && !active.isRemoved()) {
                if (active.isAlive() && players.stream().noneMatch(active::isInCombatArea)) {
                    for (ServerPlayer player : players) {
                        Placement placement = findPlacement(level, arena, active, player);
                        if (placement != null) {
                            active.moveHome(placement.pos(), placement.scale());
                            break;
                        }
                    }
                }
                continue;
            }
            data.active.remove(arena);
            for (ServerPlayer player : players) {
                BossKind kind = arena == BossArena.RUSH ? BossKind.ORDER.get(data.rushWave) : arena.boss;
                ArenaBoss boss = spawn(level, arena, kind, player);
                if (boss != null) {
                    data.active.put(arena, boss);
                    break;
                }
            }
        }
    }

    private static Placement findPlacement(ServerLevel level, BossArena arena, ArenaBoss boss, ServerPlayer player) {
        EntityDimensions fullSize = boss.getDefaultDimensions(Pose.STANDING);
        if (arena.areaAt(player.blockPosition()) == BossArena.Area.ARENA) {
            for (BlockPos offset : SPAWN_OFFSETS) {
                BlockPos pos = arena.center().offset(offset);
                if (player.distanceToSqr(Vec3.atBottomCenterOf(pos)) >= 3 * 3 && EncounterSpawn.canStand(level, boss, pos, fullSize)) {
                    return new Placement(pos, 1.0F);
                }
            }
        }

        boolean indoor = arena.areaAt(player.blockPosition()) == BossArena.Area.LANDMARK;
        BlockPos pos = EncounterSpawn.findNear(level, arena, player, boss, fullSize, indoor);
        if (pos != null) {
            return new Placement(pos, 1.0F);
        }
        // A stage can have passages large enough for a player but too small for its boss.
        float compactScale = Math.min(0.74F / fullSize.width(), 1.8F / fullSize.height());
        pos = EncounterSpawn.findNear(level, arena, player, boss, fullSize.scale(compactScale), false);
        return pos == null ? null : new Placement(pos, compactScale);
    }

    private static ArenaBoss spawn(ServerLevel level, BossArena arena, BossKind kind, ServerPlayer player) {
        ArenaBoss boss = BOSS.get().create(level);
        if (boss == null) {
            return null;
        }
        boss.initialize(arena, kind);
        Placement placement = findPlacement(level, arena, boss, player);
        if (placement == null) {
            return null;
        }
        boss.moveHome(placement.pos(), placement.scale());
        if (!level.addFreshEntity(boss)) {
            return null;
        }
        level.playSound(null, placement.pos(), SoundEvents.BEACON_ACTIVATE, SoundSource.HOSTILE, 1.0F, 0.65F);
        level.sendParticles(ParticleTypes.PORTAL, boss.getX(), boss.getY() + 1.1, boss.getZ(), 35, 0.7, 1.1, 0.7, 0.07);
        return boss;
    }

    private record Placement(BlockPos pos, float scale) {}

    static boolean defeat(ServerLevel level, BossArena arena, BossKind kind, ServerPlayer player) {
        if (!arena.contains(player.blockPosition())) {
            return false;
        }
        EncounterData data = data(level);
        if (data.defeatedThisVisit.contains(arena)) {
            return false;
        }
        if (arena == BossArena.RUSH) {
            if (kind.ordinal() != data.rushWave) {
                return false;
            }
            data.rushWave++;
            data.nextRushSpawn = level.getGameTime() + 55;
            if (data.rushWave < BossKind.ORDER.size()) {
                player.displayClientMessage(Component.translatable("pc_crusher.boss.rush_next", data.rushWave, BossKind.ORDER.size()), true);
                return false;
            }
        }

        data.defeatedThisVisit.add(arena);
        boolean firstClear = data.cleared.add(arena);
        if (firstClear) {
            data.setDirty();
        }
        ResourceLocation id = arena == BossArena.RUSH
                ? ResourceLocation.fromNamespaceAndPath(ExampleMod.MODID, "bosses/rush")
                : kind.resource("bosses/", "");
        AdvancementHolder advancement = level.getServer().getAdvancements().get(id);
        if (advancement != null) {
            player.getAdvancements().award(advancement, "defeat");
        }
        if (kind == BossKind.ECLIPSE_KING && (arena == BossArena.ECLIPSE || arena == BossArena.RUSH)) {
            TimeTravel.onVictory(player);
        }
        return firstClear;
    }

    private static EncounterData data(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(EncounterData.FACTORY, SAVE_ID);
    }

    private static final class EncounterData extends SavedData {
        private static final Factory<EncounterData> FACTORY = new Factory<>(EncounterData::new, (tag, registries) -> load(tag));

        private final EnumSet<BossArena> cleared = EnumSet.noneOf(BossArena.class);
        private final EnumSet<BossArena> defeatedThisVisit = EnumSet.noneOf(BossArena.class);
        private final EnumMap<BossArena, ArenaBoss> active = new EnumMap<>(BossArena.class);
        private final EnumMap<BossArena, Long> lastOccupied = new EnumMap<>(BossArena.class);
        private int rushWave;
        private long nextRushSpawn;

        private void updatePresence(BossArena arena, boolean occupied, long now) {
            if (occupied) {
                lastOccupied.put(arena, now);
                return;
            }
            Long lastVisit = lastOccupied.get(arena);
            if (lastVisit != null && now - lastVisit >= RESET_TICKS) {
                lastOccupied.remove(arena);
                defeatedThisVisit.remove(arena);
                ArenaBoss previous = active.remove(arena);
                if (previous != null && !previous.isRemoved()) {
                    previous.discard();
                }
                if (arena == BossArena.RUSH) {
                    rushWave = 0;
                    nextRushSpawn = 0;
                }
            }
        }

        private static EncounterData load(CompoundTag tag) {
            EncounterData data = new EncounterData();
            for (BossArena arena : ARENAS) {
                if (tag.getBoolean(arena.name())) {
                    data.cleared.add(arena);
                }
            }
            return data;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
            for (BossArena arena : cleared) {
                tag.putBoolean(arena.name(), true);
            }
            return tag;
        }
    }
}
