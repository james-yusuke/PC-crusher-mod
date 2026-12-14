package com.jamesyusuke.pccrusher.time;

import com.jamesyusuke.pccrusher.ExampleMod;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Locale;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** A single packet per telegraph or impact. The client builds the entire moving shape. */
record MeridianEffect(Shape shape, int warningTicks) implements ParticleOptions {
    enum Shape implements StringRepresentable {
        PORTAL, RAY, COLLAPSE, CROSS, DIAL, ECHO, WAVE, SHATTER;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    static final DeferredRegister<ParticleType<?>> PARTICLES =
            DeferredRegister.create(Registries.PARTICLE_TYPE, ExampleMod.MODID);
    private static final MapCodec<MeridianEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            StringRepresentable.fromEnum(Shape::values).fieldOf("shape").forGetter(MeridianEffect::shape),
            Codec.intRange(0, 40).fieldOf("warning").forGetter(MeridianEffect::warningTicks)
    ).apply(instance, MeridianEffect::new));
    private static final StreamCodec<RegistryFriendlyByteBuf, MeridianEffect> STREAM = StreamCodec.of(
            (buf, fx) -> buf.writeEnum(fx.shape).writeByte(fx.warningTicks),
            buf -> new MeridianEffect(buf.readEnum(Shape.class), buf.readUnsignedByte()));

    static final DeferredHolder<ParticleType<?>, ParticleType<MeridianEffect>> TYPE =
            PARTICLES.register("meridian", () -> new ParticleType<MeridianEffect>(true) {
                @Override
                public MapCodec<MeridianEffect> codec() {
                    return CODEC;
                }

                @Override
                public StreamCodec<RegistryFriendlyByteBuf, MeridianEffect> streamCodec() {
                    return STREAM;
                }
            });

    @Override
    public ParticleType<?> getType() {
        return TYPE.get();
    }

    static void show(ServerLevel level, Shape shape, Vec3 start, Vec3 vector, int warning) {
        var effect = new MeridianEffect(shape, warning);
        // Count zero preserves the exact vector. A beam can originate across the room, beyond 32 blocks.
        for (var viewer : level.players()) {
            if (Chronology.ROOM.contains(viewer.position())) {
                level.sendParticles(viewer, effect, true, start.x, start.y, start.z, 0, vector.x, vector.y, vector.z, 1);
            }
        }
    }
}
