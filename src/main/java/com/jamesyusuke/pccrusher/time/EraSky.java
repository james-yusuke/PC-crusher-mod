package com.jamesyusuke.pccrusher.time;

import com.jamesyusuke.pccrusher.ExampleMod;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexBuffer;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RegisterDimensionSpecialEffectsEvent;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Sky effects are installed only for the time dimensions and only on the client. */
@EventBusSubscriber(modid = ExampleMod.MODID, value = Dist.CLIENT)
final class EraSky extends DimensionSpecialEffects {
    private static final EraSky[] SKIES = {
            new EraSky(Era.PAST, 0xffc68b, 0xf59683, 0x86639f, 0x443a77),
            new EraSky(Era.FUTURE, 0x682c91, 0x2c1661, 0x101442, 0x04081f),
            new EraSky(Era.CONFLUENCE, 0xff96b4, 0xb278cb, 0x413e93, 0x151b51),
            new EraSky(Era.BUREAU, 0xe29856, 0xbf603b, 0x532646, 0x160e29),
            new EraSky(Era.ZERO_HOUR, 0x8c2036, 0x451440, 0x160e2c, 0x040313)
    };
    private final Era era;
    private final int[] gradient;
    private final Vec3 horizon;
    private VertexBuffer sky;
    private VertexBuffer weather;

    private EraSky(Era era, int... gradient) {
        super(Float.NaN, true, SkyType.NORMAL, false, false);
        this.era = era;
        this.gradient = gradient;
        horizon = Vec3.fromRGB24(gradient[0]);
    }

    @SubscribeEvent
    static void register(RegisterDimensionSpecialEffectsEvent event) {
        for (EraSky sky : SKIES) event.register(sky.era.key.location(), sky);
    }

    @SubscribeEvent
    static void release(ClientPlayerNetworkEvent.LoggingOut event) {
        for (EraSky effects : SKIES) {
            if (effects.sky != null) effects.sky.close();
            if (effects.weather != null) effects.weather.close();
            effects.sky = null;
            effects.weather = null;
        }
    }

    @Override
    public Vec3 getBrightnessDependentFogColor(Vec3 colour, float brightness) {
        return horizon;
    }

    @Override
    public float[] getSunriseColor(float timeOfDay, float partialTick) {
        return null;
    }

    @Override
    public boolean isFoggyAt(int x, int z) {
        return false;
    }

    @Override
    public void adjustLightmapColors(ClientLevel level, float partialTicks, float skyDarken, float blockLightRed,
            float blockLightFlicker, int blockLight, int skyLight, Vector3f colour) {
        // Preserve lantern colours indoors. Tint only exposed skylight.
        float tint = skyLight / 15F * (1 - blockLight / 15F);
        switch (era) {
            case PAST -> colour.mul(1, 1 - 0.07F * tint, 1 - 0.16F * tint);
            case FUTURE -> colour.add(0.016F * tint, 0.02F * tint, 0.096F * tint);
            case CONFLUENCE -> colour.mul(1, 1 - 0.09F * tint, 1);
        }
    }

    @Override
    public boolean renderSky(ClientLevel level, int ticks, float partialTick, Matrix4f view, Camera camera,
            Matrix4f projection, boolean foggy, Runnable setupFog) {
        setupFog.run();
        if (foggy || camera.getFluidInCamera() != FogType.NONE
                || camera.getEntity() instanceof LivingEntity viewer
                && (viewer.hasEffect(MobEffects.BLINDNESS) || viewer.hasEffect(MobEffects.DARKNESS))) {
            return true;
        }
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShaderColor(1, 1, 1, 1);
        try {
            if (sky == null) sky = SkyMesh.firmament(era, gradient);
            if (weather == null) weather = SkyMesh.atmosphere(era);
            sky.bind();
            sky.drawWithShader(view, projection, GameRenderer.getPositionColorShader());
            float rotation = (float) ((level.getGameTime() % 18000 + partialTick) * Math.PI / 9000);
            weather.bind();
            weather.drawWithShader(new Matrix4f(view).rotateY(rotation), projection, GameRenderer.getPositionColorShader());
        } finally {
            VertexBuffer.unbind();
            RenderSystem.disableBlend();
            RenderSystem.enableCull();
            RenderSystem.depthMask(true);
        }
        return true;
    }
}
