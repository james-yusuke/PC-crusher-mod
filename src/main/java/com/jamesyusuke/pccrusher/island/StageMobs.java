package com.jamesyusuke.pccrusher.island;

import com.jamesyusuke.pccrusher.boss.BossArena;
import com.jamesyusuke.pccrusher.boss.BossEncounters;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.ChunkPos;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.MobSpawnEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

final class StageMobs {
    private static final int RESET_TICKS = 200;
    private static final String ENEMY_TAG = "pc_crusher_stage_enemy";
    private static final int[] HEIGHT_OFFSETS = {0, -1, 1, -2, 2, -3, 3};
    private static final List<BlockPos> SPAWN_OFFSETS = spawnOffsets();
    private static final Map<ServerLevel, EnumMap<Stage, Visit>> VISITS = Collections.synchronizedMap(new WeakHashMap<>());

    private StageMobs() {}

    static void tickLevel(LevelTickEvent.Post event) {
        if (event.getLevel() instanceof ServerLevel level && SpawnIsland.isEnabled(level) && level.getGameTime() % 10 == 0) {
            update(level);
        }
    }

    static void filterJoiningEnemy(EntityJoinLevelEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !SpawnIsland.isEnabled(level)) {
            return;
        }
        Entity entity = event.getEntity();
        // A previous mod version saved its entry groups as regular entities.
        if ((event.loadedFromDisk() && entity.getTags().contains(ENEMY_TAG)) || isVanillaIslandEnemy(entity)) {
            event.setCanceled(true);
        }
    }

    static void filterSpawnPosition(MobSpawnEvent.PositionCheck event) {
        if (SpawnIsland.isEnabled(event.getLevel().getLevel()) && isVanillaIslandEnemy(event.getEntity())) {
            event.setResult(MobSpawnEvent.PositionCheck.Result.FAIL);
        }
    }

    private static boolean isVanillaIslandEnemy(Entity entity) {
        EntityType<?> type = entity.getType();
        return type.getCategory() == MobCategory.MONSTER
                && EntityType.getKey(type).getNamespace().equals(ResourceLocation.DEFAULT_NAMESPACE)
                && SpawnIslandFeature.isInIslandSpawnZone(entity.blockPosition());
    }

    static void update(ServerLevel level) {
        if (level.getDifficulty() == Difficulty.PEACEFUL) {
            EnumMap<Stage, Visit> visits = VISITS.remove(level);
            if (visits != null) {
                visits.values().forEach(visit -> visit.discardEnemies(level));
            }
            return;
        }

        var visits = VISITS.computeIfAbsent(level, ignored -> new EnumMap<>(Stage.class));
        long now = level.getGameTime();
        for (Stage stage : Stage.values()) {
            List<ServerPlayer> players = level.getPlayers(player -> BossEncounters.isParticipant(player)
                    && stage.contains(player.blockPosition()));
            if (players.isEmpty()) {
                Visit visit = visits.get(stage);
                if (visit != null && now - visit.lastOccupied >= RESET_TICKS) {
                    visit.discardEnemies(level);
                    visits.remove(stage);
                }
            } else {
                Visit visit = visits.computeIfAbsent(stage, ignored -> new Visit(stage.enemies));
                visit.lastOccupied = now;
                spawnPending(level, stage, visit, players);
            }
        }
    }

    private static void spawnPending(ServerLevel level, Stage stage, Visit visit, List<ServerPlayer> players) {
        Iterator<StageEnemyKind> pending = visit.pending.iterator();
        while (pending.hasNext()) {
            StageEnemyKind kind = pending.next();
            for (ServerPlayer player : players) {
                StageEnemy enemy = spawnNear(level, stage, player, kind);
                if (enemy != null) {
                    visit.spawned.add(enemy.getUUID());
                    pending.remove();
                    break;
                }
            }
        }
    }

    private static StageEnemy spawnNear(ServerLevel level, Stage stage, ServerPlayer player, StageEnemyKind kind) {
        StageEnemy enemy = StageEnemy.TYPE.get().create(level);
        if (enemy == null) {
            return null;
        }

        BlockPos entry = player.blockPosition();
        enemy.initialize(kind, entry);
        int start = level.random.nextInt(SPAWN_OFFSETS.size());
        for (int i = 0; i < SPAWN_OFFSETS.size(); i++) {
            BlockPos column = entry.offset(SPAWN_OFFSETS.get((start + i) % SPAWN_OFFSETS.size()));
            if (!level.isPositionEntityTicking(column) || !level.areEntitiesLoaded(ChunkPos.asLong(column))) {
                continue;
            }
            for (int dy : HEIGHT_OFFSETS) {
                BlockPos pos = column.offset(0, dy, 0);
                BlockPos ground = pos.below();
                if (!stage.contains(pos) || !level.getBlockState(ground).isFaceSturdy(level, ground, Direction.UP)) {
                    continue;
                }
                enemy.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, level.random.nextFloat() * 360, 0);
                if (level.noCollision(enemy) && enemy.checkSpawnObstruction(level)) {
                    return spawn(level, player, enemy, pos) ? enemy : null;
                }
            }
        }
        return null;
    }

    private static boolean spawn(ServerLevel level, ServerPlayer player, StageEnemy enemy, BlockPos pos) {
        EventHooks.finalizeMobSpawn(enemy, level, level.getCurrentDifficultyAt(pos), MobSpawnType.TRIGGERED, null);
        if (enemy.isSpawnCancelled()) {
            return false;
        }
        enemy.addTag(ENEMY_TAG);
        if (!level.addFreshEntity(enemy)) {
            return false;
        }
        if (enemy.canAttack(player)) {
            enemy.setTarget(player);
        }
        return true;
    }

    private static List<BlockPos> spawnOffsets() {
        List<BlockPos> offsets = new ArrayList<>();
        for (int x = -8; x <= 8; x += 2) {
            for (int z = -8; z <= 8; z += 2) {
                int distance = x * x + z * z;
                if (distance >= 16 && distance <= 81) {
                    offsets.add(new BlockPos(x, 0, z));
                }
            }
        }
        return List.copyOf(offsets);
    }

    private enum Stage {
        FORT(Landmark.FORT, BossArena.FORT, StageEnemyKind.COPPER_SENTRY, StageEnemyKind.COPPER_SENTRY),
        MAZE(Landmark.MAZE, BossArena.MAZE, StageEnemyKind.MAZE_CRAWLER, StageEnemyKind.MAZE_CRAWLER, StageEnemyKind.COPPER_SENTRY),
        TEMPLE(Landmark.TEMPLE, BossArena.TEMPLE, StageEnemyKind.SUN_GUARD, StageEnemyKind.SUN_GUARD,
                StageEnemyKind.SUN_GUARD, StageEnemyKind.COPPER_SENTRY),
        GLACIAL_CAVE(Landmark.CAVE_ONE, BossArena.GLACIAL_CAVE, StageEnemyKind.ICE_SHARD, StageEnemyKind.ICE_SHARD,
                StageEnemyKind.ICE_SHARD, StageEnemyKind.MAZE_CRAWLER),
        WINTER_CAVE(Landmark.CAVE_TWO, BossArena.WINTER_CAVE, StageEnemyKind.RIME_LANCER, StageEnemyKind.RIME_LANCER,
                StageEnemyKind.RIME_LANCER, StageEnemyKind.ICE_SHARD),
        FORGE(null, BossArena.FORGE, StageEnemyKind.EMBER_WORKER, StageEnemyKind.EMBER_WORKER, StageEnemyKind.EMBER_WORKER,
                StageEnemyKind.SUN_GUARD, StageEnemyKind.SUN_GUARD),
        ECLIPSE(null, BossArena.ECLIPSE, StageEnemyKind.ECLIPSE_PAGE, StageEnemyKind.ECLIPSE_PAGE, StageEnemyKind.ECLIPSE_PAGE,
                StageEnemyKind.ECLIPSE_PAGE, StageEnemyKind.EMBER_WORKER, StageEnemyKind.RIME_LANCER),
        RUSH(null, BossArena.RUSH, StageEnemyKind.ECLIPSE_PAGE, StageEnemyKind.ECLIPSE_PAGE, StageEnemyKind.EMBER_WORKER,
                StageEnemyKind.EMBER_WORKER, StageEnemyKind.RIME_LANCER, StageEnemyKind.RIME_LANCER);

        private final Landmark landmark;
        private final BossArena arena;
        private final List<StageEnemyKind> enemies;

        Stage(Landmark landmark, BossArena arena, StageEnemyKind... enemies) {
            this.landmark = landmark;
            this.arena = arena;
            this.enemies = List.of(enemies);
        }

        private boolean contains(BlockPos pos) {
            return arena.contains(pos) || (landmark != null && landmark.containsStagePosition(pos));
        }
    }

    private static final class Visit {
        private final List<StageEnemyKind> pending;
        private final List<UUID> spawned = new ArrayList<>();
        private long lastOccupied;

        private Visit(List<StageEnemyKind> enemies) {
            pending = new ArrayList<>(enemies);
        }

        private void discardEnemies(ServerLevel level) {
            for (UUID id : spawned) {
                Entity enemy = level.getEntity(id);
                if (enemy != null && enemy.getTags().contains(ENEMY_TAG)) {
                    enemy.discard();
                }
            }
        }
    }
}
