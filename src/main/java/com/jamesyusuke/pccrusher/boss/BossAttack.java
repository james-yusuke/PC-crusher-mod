package com.jamesyusuke.pccrusher.boss;

import java.util.List;
import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.phys.Vec3;

public enum BossAttack implements StringRepresentable {
    SWING(23, 2.7, 0, 0, 1.0F, 0xFFB15D),
    CLEAVE(21, 7.0, 0, 1.25, 1.15F, 0xD199FF),
    SUN(30, 3.3, 0, 0, 1.15F, 0xFFD559),
    FROST(28, 5.5, 0, 0, 0.95F, 0x81E7FF),
    CROSS(22, 7.5, 0, 1.15, 1.15F, 0xD5ECFF),
    FORGE(24, 7.0, 2.2, 0, 1.20F, 0xFF7141),
    ECLIPSE(26, 9.0, 3.0, 0, 1.30F, 0xE792FF),
    SHIELD_WAVE(26, 5.8, 0, 0, 1.25F, 0xFFAB45),
    SHIELD_DISC(24, 8.0, 0, 0.9, 1.05F, 0xFFA84B),
    TRIPLE_CUT(20, 8.0, 0, 0.78, 1.20F, 0xCA7AFF),
    SUNBURST(25, 9.5, 0, 0.83, 1.25F, 0xFFD039),
    ICE_RIFT(24, 1.95, 0, 0, 1.25F, 0x54D9FF),
    WINTER_WALTZ(24, 6.2, 1.95, 0, 1.30F, 0xA2CCFF),
    ERUPTION(24, 2.1, 0, 0, 1.22F, 0xFF5932),
    VOID_STAR(23, 10.5, 0, 1.02, 1.24F, 0xCD7BFF),
    SINGULARITY(29, 3.9, 0, 0, 1.40F, 0xAD66FF);

    private static final BossAttack[] ATTACKS = values();
    public static final float SHIELD_HALF_ANGLE = (float) Math.toRadians(55);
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

    static BossAttack byId(int id) {
        return id < 0 || id >= ATTACKS.length ? null : ATTACKS[id];
    }

    Component displayName() {
        return Component.translatable("pc_crusher.attack." + getSerializedName());
    }

    SoundEvent impactSound() {
        return switch (this) {
            case SHIELD_WAVE -> SoundEvents.ANVIL_LAND;
            case SHIELD_DISC -> SoundEvents.SHIELD_BLOCK;
            case TRIPLE_CUT -> SoundEvents.AMETHYST_CLUSTER_BREAK;
            case SUNBURST -> SoundEvents.BEACON_ACTIVATE;
            case ICE_RIFT -> SoundEvents.GLASS_BREAK;
            case WINTER_WALTZ -> SoundEvents.TRIDENT_RIPTIDE_3.value();
            case ERUPTION -> SoundEvents.GENERIC_EXPLODE.value();
            case VOID_STAR -> SoundEvents.ENDERMAN_TELEPORT;
            case SINGULARITY -> SoundEvents.RESPAWN_ANCHOR_DEPLETE.value();
            default -> SoundEvents.PLAYER_ATTACK_SWEEP;
        };
    }

    BossAttack followUp() {
        return switch (this) {
            case SHIELD_WAVE -> SHIELD_DISC;
            case TRIPLE_CUT -> CLEAVE;
            case SUNBURST -> SUN;
            case ICE_RIFT -> FROST;
            case WINTER_WALTZ -> CROSS;
            case ERUPTION -> FORGE;
            case VOID_STAR -> ECLIPSE;
            case ECLIPSE -> SINGULARITY;
            default -> null;
        };
    }

    double startDistance() {
        return switch (this) {
            case SWING -> 2.5;
            case SUN, ERUPTION, SINGULARITY -> 10.0;
            case ICE_RIFT -> 9.0;
            default -> range - 0.5;
        };
    }

    // The server and renderer use exactly the same fan of rays, in radians relative to the aim.
    public int rays() {
        return switch (this) {
            case CLEAVE, SHIELD_DISC -> 1;
            case TRIPLE_CUT -> 3;
            case CROSS -> 4;
            case VOID_STAR -> 5;
            case SUNBURST -> 6;
            default -> 0;
        };
    }

    public float rayAngle(int index) {
        return (float) (this == TRIPLE_CUT ? (index - 1) * 0.72 : Math.TAU * index / rays());
    }

    // Freeze all centers at the start of the warning. Overlapping circles still hit only once.
    List<Vec3> centers(Vec3 origin, Vec3 forward, Vec3 target) {
        return switch (this) {
            case SUN, SINGULARITY -> List.of(target);
            case ICE_RIFT -> List.of(origin.add(forward.scale(1.8)), origin.add(forward.scale(4.9)),
                    origin.add(forward.scale(8)));
            case ERUPTION -> {
                Vec3 side = new Vec3(-forward.z, 0, forward.x).scale(4.6);
                yield List.of(target, target.add(side), target.subtract(side));
            }
            default -> List.of(origin);
        };
    }

    boolean hits(Vec3 center, Vec3 forward, Vec3 player) {
        Vec3 offset = player.subtract(center);
        if (Math.abs(offset.y) > 2.25) {
            return false;
        }
        double along = offset.x * forward.x + offset.z * forward.z;
        double across = offset.x * -forward.z + offset.z * forward.x;
        if (rays() > 0) {
            for (int i = 0; i < rays(); i++) {
                double cos = Math.cos(rayAngle(i));
                double sin = Math.sin(rayAngle(i));
                double length = along * cos + across * sin;
                if (length >= 0 && length <= range && Math.abs(across * cos - along * sin) <= width) {
                    return true;
                }
            }
            return false;
        }
        double squared = offset.horizontalDistanceSqr();
        return squared >= inner * inner && squared <= range * range
                && (this != SHIELD_WAVE || along >= Math.sqrt(squared) * Math.cos(SHIELD_HALF_ANGLE));
    }

    void show(ServerLevel level, Vec3 center, Vec3 forward, int remaining) {
        // A count of zero transmits the exact direction instead of randomizing the offsets.
        level.sendParticles(new AttackParticleOptions(this, remaining), center.x, center.y, center.z,
                0, forward.x, 0, forward.z, 1);
    }
}
