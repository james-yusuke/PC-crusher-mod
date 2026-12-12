package com.jamesyusuke.pccrusher.boss;

import java.util.Locale;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.phys.Vec3;

public enum BossAttack implements StringRepresentable {
    SWING(23, 2.7, 0, 0, 1.0F, 0xFFB15D),
    CLEAVE(21, 7.0, 0, 1.25, 1.15F, 0xD199FF),
    SUN(30, 3.3, 0, 0, 1.15F, 0xFFD559),
    FROST(28, 5.5, 0, 0, 0.95F, 0x81E7FF),
    CROSS(22, 7.5, 0, 1.15, 1.15F, 0xD5ECFF),
    FORGE(24, 7.0, 2.2, 0, 1.20F, 0xFF7141),
    ECLIPSE(26, 9.0, 3.0, 0, 1.30F, 0xE792FF);

    final int windup;
    final float damageMultiplier;
    public final double range;
    public final double inner;
    public final double width;
    public final int color;

    BossAttack(int windup, double range, double inner, double width, float damageMultiplier, int color) {
        this.windup = windup;
        this.range = range;
        this.inner = inner;
        this.width = width;
        this.damageMultiplier = damageMultiplier;
        this.color = color;
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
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

    void show(ServerLevel level, Vec3 center, Vec3 forward, int remaining) {
        // A count of zero transmits the exact direction instead of randomizing the offsets.
        level.sendParticles(new AttackParticleOptions(this, remaining), center.x, center.y, center.z,
                0, forward.x, 0, forward.z, 1);
    }
}
