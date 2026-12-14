package com.jamesyusuke.pccrusher.time;

import static net.minecraft.world.level.block.Blocks.*;

import com.jamesyusuke.pccrusher.ExampleMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredHolder;
import org.joml.Vector3f;

final class Chronology {
    static final String SUMMONS = "pc_crusher:tribunal";
    static final int EXIT = 24;
    static final AABB ROOM = new AABB(-36, 55, -36, 37, 115, 37);
    private static final DustParticleOptions RED = new DustParticleOptions(new Vector3f(1, .025F, .018F), 1.6F);
    private static final DeferredRegister<EntityType<?>> TYPES = DeferredRegister.create(Registries.ENTITY_TYPE, ExampleMod.MODID);
    static final DeferredHolder<EntityType<?>, EntityType<TimeClerk>> CLERK = TYPES.register("time_clerk", id ->
            EntityType.Builder.of(TimeClerk::new, MobCategory.CREATURE).sized(.6F, 1.85F)
                    .clientTrackingRange(6).noSave().build(id.toString()));
    static final DeferredHolder<EntityType<?>, EntityType<Meridian>> REGENT = TYPES.register("meridian", id ->
            EntityType.Builder.of(Meridian::new, MobCategory.MISC).sized(2.3F, 4.4F)
                    .clientTrackingRange(10).noSave().fireImmune().build(id.toString()));

    private Chronology() {}

    static void register(IEventBus bus) {
        TYPES.register(bus);
        MeridianEffect.PARTICLES.register(bus);
        bus.addListener((EntityAttributeCreationEvent e) -> {
            e.put(CLERK.get(), TimeClerk.attributes().build());
            e.put(REGENT.get(), Meridian.attributes().build());
        });
        NeoForge.EVENT_BUS.addListener(Chronology::staff);
    }

    // Install the arch on first approach, including on old saves. Never replace a player's blocks.
    static void buildGate(ServerLevel level, BlockPos base) {
        for (int s : new int[] {-1, 1}) {
            for (int i = 0; i <= 6; i++) {
                place(level, base.offset(s * 2, i, 0), RED_STAINED_GLASS);
                place(level, base.offset(s * 3, i, 0), i % 3 == 0 ? GILDED_BLACKSTONE : RED_NETHER_BRICKS);
                for (int z : new int[] {-1, 1}) {
                    place(level, base.offset(s * 3, i, z), i == 0 || i == 6 ? POLISHED_BLACKSTONE : REDSTONE_BLOCK);
                    place(level, base.offset(s * 2, i, z), i % 3 == 0 ? SHROOMLIGHT : RED_STAINED_GLASS);
                }
                int x = i - 3;
                int y = 8 - Math.abs(x);
                place(level, base.offset(x, y, s), REDSTONE_BLOCK);
                place(level, base.offset(x, y + 1, s), POLISHED_BLACKSTONE);
                place(level, base.offset(x, y, 0), RED_STAINED_GLASS);
            }
        }
        place(level, base.above(7), SHROOMLIGHT);
        place(level, base.above(6), REDSTONE_BLOCK);
    }

    private static void place(ServerLevel level, BlockPos pos, Block block) {
        if (level.isEmptyBlock(pos)) level.setBlockAndUpdate(pos, block.defaultBlockState());
    }

    static boolean redGate(ServerPlayer player, Era city, int center) {
        ServerLevel level = player.serverLevel();
        if (city == Era.CONFLUENCE || CitySite.offset(level) != center) return false;
        CitySite.prepareGate(level, center);
        BlockPos pos = player.blockPosition();
        if (player.tickCount % 3 == 0) {
            double wave = Math.sin(level.getGameTime() * .15);
            level.sendParticles(RED, center + .5, 67.5, -9.5, 30, .82, 1.25, .065, 0);
            for (int i = 0; i < 8; i++) {
                level.sendParticles(RED, center + .5 + wave * (1.4 - i * .4), 65.3 + i * .61, -9.5, 1, .045, .05, .03, 0);
            }
        }
        if (Math.abs(pos.getX() - center) <= 1 && pos.getZ() == -10 && pos.getY() >= 65 && pos.getY() < 70) {
            TimeTravel.travel(player, Era.BUREAU);
            return true;
        }
        if (player.tickCount % 10 == 0 && pos.closerThan(Era.PLAZA.offset(center, 0, -10), 5)) {
            player.displayClientMessage(Component.translatable("pc_crusher.time.bureau"), true);
        }
        return false;
    }

    static boolean visit(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        boolean office = level.dimension() == Era.BUREAU.key;
        if (player.getPersistentData().contains(SUMMONS)) {
            player.getPersistentData().remove(SUMMONS);
            if (office) {
                TimeTravel.travel(player, Era.ZERO_HOUR);
                return true;
            }
        }
        if (!office && level.dimension() != Era.ZERO_HOUR.key) return false;
        BlockPos pos = player.blockPosition();
        if (pos.getY() < 50 || Math.abs(pos.getX()) <= 2 && pos.getZ() == EXIT && pos.getY() >= 65 && pos.getY() < 70) {
            TimeTravel.travel(player, Era.CONFLUENCE);
        } else if (pos.closerThan(Era.PLAZA.south(EXIT), 7) && player.tickCount % 8 == 0) {
            player.displayClientMessage(Component.translatable("pc_crusher.time.exit"), true);
            level.sendParticles(ParticleTypes.END_ROD, .5, 66.8, EXIT + .5, 12, 1.2, .85, .12, .02);
        }
        return true;
    }

    private static void staff(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.getGameTime() % 5 != 0) return;
        boolean office = level.dimension() == Era.BUREAU.key;
        if (!office && level.dimension() != Era.ZERO_HOUR.key) return;
        if (level.players().stream().noneMatch(p -> p.isAlive() && !p.isSpectator() && !Finale.pending(p) && ROOM.contains(p.position()))) return;
        // A newly arrived player can be visible before the four central chunks accept entities.
        // Wait for every possible spawn/warp chunk so a hidden entity never counts as a vacancy.
        for (int x = -1; x <= 0; x++) {
            for (int z = -1; z <= 0; z++) {
                if (!level.areEntitiesLoaded(ChunkPos.asLong(x, z))
                        || !level.isPositionEntityTicking(new BlockPos(x, Era.FLOOR, z))) return;
            }
        }
        if (!office) {
            if (level.getEntitiesOfClass(Meridian.class, ROOM).isEmpty()) {
                Meridian boss = REGENT.get().create(level);
                if (boss != null) {
                    boss.moveTo(.5, 65.4, -5.5, 0, 0);
                    level.addFreshEntity(boss);
                }
            }
            return;
        }
        int count = level.getEntitiesOfClass(TimeClerk.class, ROOM).size();
        if (count >= 10) return;
        for (int z : new int[] {10, 5, 0, -5, -10}) {
            for (int x : new int[] {-5, 5}) {
                BlockPos spot = Era.PLAZA.offset(x, 0, z);
                if (!level.hasChunkAt(spot) || !level.isEmptyBlock(spot) || !level.isEmptyBlock(spot.above())
                        || !level.noCollision(new AABB(spot).expandTowards(0, 1, 0))) continue;
                TimeClerk clerk = CLERK.get().create(level);
                if (clerk != null) {
                    clerk.moveTo(x + .5, 65, z + .5, x * 6, 0);
                    if (level.addFreshEntity(clerk) && ++count >= 10) return;
                }
            }
        }
    }
}
