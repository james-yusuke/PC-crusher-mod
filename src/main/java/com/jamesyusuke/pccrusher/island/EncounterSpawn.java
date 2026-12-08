package com.jamesyusuke.pccrusher.island;

import com.jamesyusuke.pccrusher.boss.BossArena;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class EncounterSpawn {
    private static final int[] HEIGHTS = {0, -1, 1, -2, 2, -3, 3};
    private static final List<BlockPos> OFFSETS = offsets();

    private EncounterSpawn() {}

    public static BlockPos findNear(ServerLevel level, BossArena stage, ServerPlayer player, Mob enemy) {
        return findNear(level, stage, player, enemy, enemy.getDimensions(Pose.STANDING), false);
    }

    public static BlockPos findNear(ServerLevel level, BossArena stage, ServerPlayer player, Mob enemy, EntityDimensions dimensions,
                                   boolean requireSight) {
        BlockPos entry = player.blockPosition();
        BossArena.Area area = stage.areaAt(entry);
        if (area == null) {
            return null;
        }
        Vec3 eyePosition = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        int start = level.random.nextInt(OFFSETS.size());
        BlockPos fallback = null;
        BlockPos visible = null;
        for (int i = 0; i < OFFSETS.size(); i++) {
            BlockPos column = entry.offset(OFFSETS.get((start + i) % OFFSETS.size()));
            if (!isReady(level, column)) {
                continue;
            }
            for (int height : HEIGHTS) {
                BlockPos pos = column.offset(0, height, 0);
                if (stage.areaAt(pos) != area || !hasRoom(level, enemy, pos, dimensions)) {
                    continue;
                }
                if (fallback == null) {
                    fallback = pos;
                }
                Vec3 eye = Vec3.atBottomCenterOf(pos).add(0, dimensions.eyeHeight(), 0);
                var ray = new ClipContext(eyePosition, eye, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player);
                if (level.clip(ray).getType() == HitResult.Type.MISS) {
                    if (eye.subtract(eyePosition).normalize().dot(look) >= 0.35) {
                        return pos;
                    }
                    if (visible == null) {
                        visible = pos;
                    }
                }
            }
        }
        return visible != null || requireSight ? visible : fallback;
    }

    public static boolean canStand(ServerLevel level, Mob enemy, BlockPos pos, EntityDimensions dimensions) {
        return isReady(level, pos) && hasRoom(level, enemy, pos, dimensions);
    }

    private static boolean isReady(ServerLevel level, BlockPos pos) {
        return level.isPositionEntityTicking(pos) && level.areEntitiesLoaded(ChunkPos.asLong(pos));
    }

    private static boolean hasRoom(ServerLevel level, Mob enemy, BlockPos pos, EntityDimensions dimensions) {
        BlockPos floor = pos.below();
        if (!level.getBlockState(floor).isFaceSturdy(level, floor, Direction.UP)) {
            return false;
        }
        var box = dimensions.makeBoundingBox(Vec3.atBottomCenterOf(pos));
        return level.noCollision(enemy, box) && !level.containsAnyLiquid(box)
                && level.getEntitiesOfClass(LivingEntity.class, box, occupant -> occupant != enemy && occupant.isAlive()).isEmpty();
    }

    private static List<BlockPos> offsets() {
        var offsets = new ArrayList<BlockPos>();
        for (int x = -8; x <= 8; x += 2) {
            for (int z = -8; z <= 8; z += 2) {
                int distance = x * x + z * z;
                if (distance >= 16 && distance <= 81) {
                    offsets.add(new BlockPos(x, 0, z));
                }
            }
        }
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            offsets.add(BlockPos.ZERO.relative(direction, 3));
        }
        return List.copyOf(offsets);
    }
}
