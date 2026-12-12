package com.jamesyusuke.pccrusher.boss;

import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;

final class BossDefeat {
    private static final ParticleOptions COPPER = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.CUT_COPPER.defaultBlockState());
    private static final ParticleOptions AMETHYST = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.AMETHYST_BLOCK.defaultBlockState());
    private static final ParticleOptions ICE = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.BLUE_ICE.defaultBlockState());

    private BossDefeat() {}

    static void particles(ArenaBoss boss, int tick) {
        float progress = tick / 20.0F;
        boolean finish = tick == 20;
        float width = boss.getBbWidth();
        float height = boss.getBbHeight();
        var random = boss.getRandom();
        for (int i = 0; i < (finish ? 32 : 4); i++) {
            float angle = finish ? Mth.TWO_PI * i / 32 : tick * 0.53F + i * Mth.HALF_PI;
            float x = Mth.cos(angle);
            float z = Mth.sin(angle);
            float spread = width * (0.22F + random.nextFloat() * 0.34F);
            float y = height * random.nextFloat();
            switch (boss.kind()) {
                case BULWARK -> emit(boss, finish ? COPPER : ParticleTypes.CRIT, x * spread, y * (1 - progress),
                        z * spread, x * 0.14, 0.13, z * 0.14);
                case STALKER -> emit(boss, finish ? AMETHYST : ParticleTypes.WITCH, x * spread, y, z * spread,
                        x * 0.27, 0.06, z * 0.27);
                case SUNKEEPER -> emit(boss, ParticleTypes.END_ROD, x * spread, height * progress, z * spread,
                        -z * 0.05, 0.14, x * 0.05);
                case GLACIER -> emit(boss, tick < 11 ? ParticleTypes.SNOWFLAKE : ICE, x * spread,
                        y * (1.1 - progress * 0.78), z * spread, x * 0.22, random.nextFloat() * 0.24, z * 0.22);
                case WINTERBLADE -> emit(boss, ParticleTypes.SNOWFLAKE, x * width * progress, height * (1 - progress),
                        z * width * progress, -z * 0.27, 0.07, x * 0.27);
                case FORGE_WARDEN -> emit(boss, tick < 13 ? ParticleTypes.FLAME : ParticleTypes.LARGE_SMOKE,
                        x * spread, y * (1 - progress) + 0.22, z * spread, x * 0.08, 0.18, z * 0.08);
                case ECLIPSE_KING -> {
                    float radius = width * (1 - progress) * 1.55F;
                    emit(boss, finish ? ParticleTypes.REVERSE_PORTAL : ParticleTypes.SOUL_FIRE_FLAME,
                            x * radius, height * 0.51, z * radius, -x * 0.16, 0, -z * 0.16);
                }
            }
        }
    }

    private static void emit(ArenaBoss boss, ParticleOptions particle, double x, double y, double z,
                             double dx, double dy, double dz) {
        boss.level().addParticle(particle, boss.getX() + x, boss.getY() + y, boss.getZ() + z, dx, dy, dz);
    }
}
