package com.jamesyusuke.pccrusher.boss;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

enum BossAttack {
    SWING(23, 2.7, 0, 0, 1.0F, 0xFFB15D),
    CLEAVE(21, 7.0, 0, 1.25, 1.15F, 0xD199FF),
    SUN(30, 3.3, 0, 0, 1.15F, 0xFFD559),
    FROST(28, 5.5, 0, 0, 0.95F, 0x81E7FF),
    CROSS(22, 7.5, 0, 1.15, 1.15F, 0xD5ECFF),
    FORGE(24, 7.0, 2.2, 0, 1.20F, 0xFF7141),
    ECLIPSE(26, 9.0, 3.0, 0, 1.30F, 0xE792FF);

    final int windup;
    final float damageMultiplier;
    private final double range;
    private final double inner;
    private final double width;
    private final DustParticleOptions warning;

    BossAttack(int windup, double range, double inner, double width, float damageMultiplier, int color) {
        this.windup = windup;
        this.range = range;
        this.inner = inner;
        this.width = width;
        this.damageMultiplier = damageMultiplier;
        this.warning = new DustParticleOptions(new Vector3f((color >> 16) / 255.0F,
                ((color >> 8) & 255) / 255.0F, (color & 255) / 255.0F), 1.1F);
    }

    double startDistance() {
        return switch (this) {
            case SWING -> 2.5;
            case SUN -> 10.0;
            default -> range - 0.5;
        };
    }

    boolean hits(Vec3 center, Vec3 forward, Vec3 player) {
        Vec3 offset = player.subtract(center);
        if (Math.abs(offset.y) > 2.25) {
            return false;
        }
        double along = offset.x * forward.x + offset.z * forward.z;
        double across = offset.x * -forward.z + offset.z * forward.x;
        return switch (this) {
            case CLEAVE -> along >= 0 && along <= range && Math.abs(across) <= width;
            case CROSS -> (Math.abs(along) <= range && Math.abs(across) <= width)
                    || (Math.abs(across) <= range && Math.abs(along) <= width);
            default -> {
                double squared = offset.horizontalDistanceSqr();
                yield squared >= inner * inner && squared <= range * range;
            }
        };
    }

    void telegraph(ServerLevel level, Vec3 center, Vec3 forward) {
        if (this == CLEAVE || this == CROSS) {
            strip(level, center, forward, this == CLEAVE ? 0 : -range);
            if (this == CROSS) {
                strip(level, center, new Vec3(-forward.z, 0, forward.x), -range);
            }
        } else {
            ring(level, center, range);
            if (inner > 0) {
                ring(level, center, inner);
            }
        }
    }

    void impact(ServerLevel level, Vec3 center, Vec3 forward) {
        telegraph(level, center, forward);
        level.sendParticles(ParticleTypes.CRIT, center.x, center.y + 0.4, center.z, 14, 0.8, 0.3, 0.8, 0.15);
    }

    private void strip(ServerLevel level, Vec3 center, Vec3 forward, double first) {
        for (double step = first; step <= range; step += 0.85) {
            particle(level, center.x + step * forward.x + width * forward.z, center.y, center.z + step * forward.z - width * forward.x);
            particle(level, center.x + step * forward.x - width * forward.z, center.y, center.z + step * forward.z + width * forward.x);
        }
    }

    private void ring(ServerLevel level, Vec3 center, double radius) {
        int points = Mth.ceil(radius * 5);
        for (int point = 0; point < points; point++) {
            float angle = point * Mth.TWO_PI / points;
            particle(level, center.x + radius * Mth.cos(angle), center.y, center.z + radius * Mth.sin(angle));
        }
    }

    private void particle(ServerLevel level, double x, double y, double z) {
        level.sendParticles(warning, x, y + 0.13, z, 1, 0, 0, 0, 0);
    }
}
