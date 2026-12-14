package com.jamesyusuke.pccrusher.time;

import com.jamesyusuke.pccrusher.ExampleMod;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import java.io.IOException;
import net.minecraft.client.renderer.ShaderInstance;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;

@EventBusSubscriber(modid = ExampleMod.MODID, value = Dist.CLIENT)
final class ChronoRenderers {
    private static final ModelLayerLocation LAYER = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(ExampleMod.MODID, "meridian"), "main");
    private static final ResourceLocation ROBES = texture("meridian");
    private static final ResourceLocation LIGHT = texture("meridian_glow");
    private static final ResourceLocation[] UNIFORMS = {texture("clerk_0"), texture("clerk_1"), texture("clerk_2")};

    private static ResourceLocation texture(String name) {
        return ResourceLocation.fromNamespaceAndPath(ExampleMod.MODID, "textures/entity/time/" + name + ".png");
    }

    @SubscribeEvent
    static void shaders(RegisterShadersEvent event) throws IOException {
        var sky = ResourceLocation.fromNamespaceAndPath(ExampleMod.MODID, "midnight");
        var land = ResourceLocation.fromNamespaceAndPath(ExampleMod.MODID, "fracture");
        event.registerShader(new ShaderInstance(event.getResourceProvider(), sky, DefaultVertexFormat.POSITION),
                shader -> CollapseScene.sky = shader);
        event.registerShader(new ShaderInstance(event.getResourceProvider(), land, DefaultVertexFormat.BLOCK),
                shader -> CollapseScene.terrain = shader);
    }

    @SubscribeEvent
    static void layers(EntityRenderersEvent.RegisterLayerDefinitions e) {
        e.registerLayerDefinition(LAYER, MeridianModel::layer);
    }

    @SubscribeEvent
    static void particles(RegisterParticleProvidersEvent event) {
        event.registerSpecial(MeridianEffect.TYPE.get(), MeridianParticle::new);
    }

    @SubscribeEvent
    static void renderers(EntityRenderersEvent.RegisterRenderers e) {
        e.registerEntityRenderer(Chronology.CLERK.get(), ClerkRenderer::new);
        e.registerEntityRenderer(Chronology.REGENT.get(), RegentRenderer::new);
    }

    private static final class ClerkRenderer extends HumanoidMobRenderer<TimeClerk, HumanoidModel<TimeClerk>> {
        ClerkRenderer(EntityRendererProvider.Context ctx) {
            super(ctx, new HumanoidModel<>(ctx.bakeLayer(ModelLayers.PLAYER)), .38F);
        }

        @Override
        public ResourceLocation getTextureLocation(TimeClerk clerk) {
            return UNIFORMS[Math.floorMod(clerk.getUUID().hashCode(), UNIFORMS.length)];
        }
    }

    private static final class RegentRenderer extends MobRenderer<Meridian, MeridianModel> {
        RegentRenderer(EntityRendererProvider.Context ctx) {
            super(ctx, new MeridianModel(ctx.bakeLayer(LAYER)), 1.25F);
            addLayer(new RenderLayer<>(this) {
                @Override
                public void render(PoseStack pose, MultiBufferSource buffers, int light, Meridian entity,
                        float swing, float amount, float delta, float time, float yaw, float pitch) {
                    if (entity.isInvisible()) return;
                    getParentModel().renderToBuffer(pose, buffers.getBuffer(RenderType.eyes(LIGHT)),
                            LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, -1);
                }
            });
        }

        @Override
        protected float getFlipDegrees(Meridian entity) {
            return 0;
        }

        @Override
        protected void scale(Meridian entity, PoseStack pose, float partial) {
            pose.scale(2.04F, 2.04F, 2.04F);
        }

        @Override
        public ResourceLocation getTextureLocation(Meridian entity) {
            return ROBES;
        }
    }
}
