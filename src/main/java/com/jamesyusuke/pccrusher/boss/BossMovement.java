package com.jamesyusuke.pccrusher.boss;

import com.jamesyusuke.pccrusher.island.EncounterSpawn;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

enum BossMovement {
    SHIELD_RUSH(7, 7, 78, ParticleTypes.DUST_PLUME, SoundEvents.SHIELD_BLOCK),
    FEINT(3, 7, 44, ParticleTypes.WITCH, SoundEvents.PLAYER_ATTACK_SWEEP),
    SUN_BLINK(9, 1, 95, ParticleTypes.END_ROD, SoundEvents.BEACON_POWER_SELECT),
    LEAP(7, 13, 89, ParticleTypes.SNOWFLAKE, SoundEvents.IRON_GOLEM_STEP),
    ICE_SLIDE(4, 6, 53, ParticleTypes.CLOUD, SoundEvents.TRIDENT_RIPTIDE_3.value()),
    JET_STEP(6, 8, 68, ParticleTypes.FLAME, SoundEvents.BLAZE_SHOOT),
    SHADOW_WARP(8, 1, 59, ParticleTypes.REVERSE_PORTAL, SoundEvents.ENDERMAN_TELEPORT);

    final int preparation;
    final int travel;
    final int cooldown;
    private final SimpleParticleType trail;
    private final SoundEvent sound;

    BossMovement(int preparation, int travel, int cooldown, SimpleParticleType trail, SoundEvent sound) {
        this.preparation = preparation;
        this.travel = travel;
        this.cooldown = cooldown;
        this.trail = trail;
        this.sound = sound;
    }

    private boolean warp() {
        return this == SUN_BLINK || this == SHADOW_WARP;
    }

    record Route(Vec3 start, Vec3 end) {}

    Route plan(ServerLevel level, ArenaBoss boss, LivingEntity target) {
        Vec3 start = boss.position();
        Vec3 offset = target.position().subtract(start).multiply(1, 0, 1);
        double distance = offset.length();
        if (distance < 0.1 || distance > 15 || !boss.onGround() || !boss.getSensing().hasLineOfSight(target)) {
            return null;
        }
        Vec3 forward = offset.normalize();
        Vec3 right = new Vec3(-forward.z, 0, forward.x);
        int side = boss.getRandom().nextBoolean() ? 1 : -1;
        int directions = this == SHIELD_RUSH || this == LEAP ? 1 : 2;
        for (int attempt = 0; attempt < directions; attempt++, side = -side) {
            Vec3 lateral = right.scale(side);
            Vec3 step = switch (this) {
                case SHIELD_RUSH -> forward.scale(Math.clamp(distance - 1.9, 0, 5.5));
                case FEINT -> forward.scale(Math.min(4, distance - 1.5)).add(lateral.scale(3.2));
                case SUN_BLINK -> offset.subtract(forward.scale(3.5)).add(lateral.scale(4.2));
                case LEAP -> forward.scale(Math.clamp(distance - 2.6, 0, 5.9));
                case ICE_SLIDE -> forward.scale(Math.min(6, distance - 1.8)).add(lateral.scale(2.1));
                case JET_STEP -> forward.scale(distance < 4 ? -3.2 : Math.min(5, distance - 2.2)).add(lateral.scale(1.25));
                case SHADOW_WARP -> offset.subtract(Vec3.directionFromRotation(0, target.getYRot()).scale(4))
                        .add(lateral.scale(1.7));
            };
            if (step.lengthSqr() < 2.25) {
                continue;
            }
            BlockPos landing = BlockPos.containing(start.add(step));
            Vec3 end = Vec3.atBottomCenterOf(landing);
            if (!boss.containsCombatPosition(end) || end.distanceToSqr(start) < 2.25
                    || !EncounterSpawn.canStand(level, boss, landing, boss.getDimensions(boss.getPose()))) {
                continue;
            }
            Route route = new Route(start, end);
            if (warp()) {
                Vec3 eye = end.add(0, boss.getEyeHeight(), 0);
                var ray = new ClipContext(target.getEyePosition(), eye, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, target);
                if (level.clip(ray).getType() == HitResult.Type.MISS) {
                    return route;
                }
            } else if (clearRoute(level, boss, route)) {
                return route;
            }
        }
        return null;
    }

    private boolean clearRoute(ServerLevel level, ArenaBoss boss, Route route) {
        Vec3 previous = route.start;
        for (int i = 1; i <= travel; i++) {
            Vec3 next = point(route, i);
            if (!clear(level, boss, previous, next)) {
                return false;
            }
            previous = next;
        }
        return true;
    }

    private Vec3 point(Route route, int tick) {
        double progress = (double) tick / travel;
        Vec3 point = route.start.lerp(route.end, Mth.smoothstep(progress));
        double arc = Math.sin(progress * Math.PI);
        return switch (this) {
            case LEAP -> point.add(0, 2.15 * arc, 0);
            case JET_STEP -> point.add(0, 0.56 * arc, 0);
            case FEINT -> {
                Vec3 axis = route.end.subtract(route.start).normalize();
                yield point.add(-axis.z * arc, 0, axis.x * arc);
            }
            default -> point;
        };
    }

    private boolean clear(ServerLevel level, ArenaBoss boss, Vec3 from, Vec3 to) {
        BlockPos floor = BlockPos.containing(to.x, from.y - 0.01, to.z);
        if (!boss.containsCombatPosition(to) || !level.isPositionEntityTicking(floor)) {
            return false;
        }
        if (this != LEAP && this != JET_STEP && !level.getBlockState(floor).isFaceSturdy(level, floor, Direction.UP)) {
            return false;
        }
        var swept = boss.getBoundingBox().move(from.subtract(boss.position())).expandTowards(to.subtract(from));
        return level.noCollision(boss, swept) && !level.containsAnyLiquid(swept);
    }

    boolean advance(ServerLevel level, ArenaBoss boss, Route route, int tick) {
        boss.setDeltaMovement(Vec3.ZERO);
        boss.setZza(0);
        boss.setXxa(0);
        if (tick <= preparation) {
            if (tick == 1) {
                boss.playSound(sound, 0.9F, 0.87F);
            }
            if (tick % 2 == 1) {
                burst(level, route.start, 3);
                if (warp() || this == LEAP) {
                    burst(level, route.end, 4);
                }
            }
            return true;
        }

        int step = tick - preparation;
        // A player can block the landing during the windup.
        if (step == 1 && !EncounterSpawn.canStand(level, boss, BlockPos.containing(route.end), boss.getDimensions(boss.getPose()))) {
            return false;
        }
        if (warp()) {
            Vec3 end = route.end;
            burst(level, boss.position(), 24);
            boss.teleportTo(end.x, end.y, end.z);
            boss.playSound(sound, 0.85F, 1.25F);
        } else {
            Vec3 next = point(route, step);
            if (next.distanceToSqr(boss.position()) > 4 || !clear(level, boss, boss.position(), next)) {
                return false;
            }
            boss.move(MoverType.SELF, next.subtract(boss.position()));
            boss.resetFallDistance();
            burst(level, boss.position(), 4);
        }
        if (step >= travel) {
            burst(level, boss.position(), 22);
            if (this == LEAP) {
                boss.playSound(SoundEvents.GLASS_BREAK, 1.1F, 0.6F);
            }
            return false;
        }
        return true;
    }

    private void burst(ServerLevel level, Vec3 at, int count) {
        level.sendParticles(trail, at.x, at.y + (warp() ? 1.1 : 0.25), at.z,
                count, 0.43, warp() ? 0.75 : 0.16, 0.43, 0.055);
    }
}
