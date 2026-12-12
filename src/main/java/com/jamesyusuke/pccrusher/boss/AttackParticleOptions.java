package com.jamesyusuke.pccrusher.boss;

import com.jamesyusuke.pccrusher.ExampleMod;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringRepresentable;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public record AttackParticleOptions(BossAttack attack, int remaining) implements ParticleOptions {
    public static final int REFRESH_TICKS = 7;
    static final DeferredRegister<ParticleType<?>> PARTICLES = DeferredRegister.create(Registries.PARTICLE_TYPE, ExampleMod.MODID);
    private static final MapCodec<AttackParticleOptions> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            StringRepresentable.fromEnum(BossAttack::values).fieldOf("attack").forGetter(AttackParticleOptions::attack),
            Codec.intRange(0, 30).fieldOf("remaining").forGetter(AttackParticleOptions::remaining)
    ).apply(instance, AttackParticleOptions::new));
    private static final StreamCodec<RegistryFriendlyByteBuf, AttackParticleOptions> STREAM_CODEC = StreamCodec.of(
            (buffer, options) -> buffer.writeEnum(options.attack).writeVarInt(options.remaining),
            buffer -> new AttackParticleOptions(buffer.readEnum(BossAttack.class), buffer.readVarInt()));

    // Keep the damage boundary visible even on minimal particles. Debris uses the normal particle setting.
    public static final DeferredHolder<ParticleType<?>, ParticleType<AttackParticleOptions>> TYPE =
            PARTICLES.register("boss_attack", () -> new ParticleType<AttackParticleOptions>(true) {
                @Override
                public MapCodec<AttackParticleOptions> codec() {
                    return CODEC;
                }

                @Override
                public StreamCodec<RegistryFriendlyByteBuf, AttackParticleOptions> streamCodec() {
                    return STREAM_CODEC;
                }
            });

    @Override
    public ParticleType<AttackParticleOptions> getType() {
        return TYPE.get();
    }
}
