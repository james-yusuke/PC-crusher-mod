package com.jamesyusuke.pccrusher.boss.client;

import com.jamesyusuke.pccrusher.boss.ArenaBoss;
import com.jamesyusuke.pccrusher.boss.BossEncounters;
import com.jamesyusuke.pccrusher.boss.BossKind;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

public final class ArenaBossRenderer extends MobRenderer<ArenaBoss, ArenaBossModel> {
    private final Map<BossKind, ArenaBossModel> models = new EnumMap<>(BossKind.class);

    private ArenaBossRenderer(EntityRendererProvider.Context context) {
        super(context, new ArenaBossModel(context.bakeLayer(layer(BossKind.BULWARK))), 0.65F);
        models.put(BossKind.BULWARK, model);
        for (BossKind kind : BossKind.values()) {
            if (kind != BossKind.BULWARK) {
                models.put(kind, new ArenaBossModel(context.bakeLayer(layer(kind))));
            }
        }
        addLayer(new EmissiveLayer(this));
    }

    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(BossEncounters.BOSS.get(), ArenaBossRenderer::new);
    }

    public static void registerLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        for (BossKind kind : BossKind.values()) {
            event.registerLayerDefinition(layer(kind), () -> ArenaBossModel.layer(kind));
        }
    }

    private static ModelLayerLocation layer(BossKind kind) {
        return new ModelLayerLocation(kind.resource("arena_boss/", ""), "main");
    }

    @Override
    public ResourceLocation getTextureLocation(ArenaBoss boss) {
        return boss.kind().resource("textures/entity/arena_boss/", ".png");
    }

    @Override
    public void render(ArenaBoss boss, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        model = models.get(boss.kind());
        shadowRadius = boss.kind().scale * 0.37F;
        super.render(boss, yaw, partialTick, pose, buffers, light);
    }

    @Override
    protected void scale(ArenaBoss boss, PoseStack pose, float partialTick) {
        float scale = boss.kind().scale;
        pose.scale(scale, scale, scale);
    }

    private static final class EmissiveLayer extends RenderLayer<ArenaBoss, ArenaBossModel> {
        private EmissiveLayer(ArenaBossRenderer renderer) {
            super(renderer);
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, ArenaBoss boss, float limbSwing,
                float limbAmount, float partialTick, float age, float yaw, float pitch) {
            if (boss.isInvisible()) {
                return;
            }
            ResourceLocation texture = boss.kind().resource("textures/entity/arena_boss/", "_glow.png");
            var glow = buffers.getBuffer(RenderType.eyes(texture));
            getParentModel().renderToBuffer(pose, glow, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, -1);
            if (boss.isCharging()) {
                float pulse = 0.72F + 0.28F * Mth.cos(age * 0.85F);
                int brightness = (int) (255 * pulse * boss.chargeProgress(age));
                int color = 0xFF000000 | brightness * 0x010101;
                getParentModel().renderToBuffer(pose, glow, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, color);
            }
        }
    }
}
