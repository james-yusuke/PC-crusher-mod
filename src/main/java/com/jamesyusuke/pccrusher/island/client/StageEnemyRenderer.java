package com.jamesyusuke.pccrusher.island.client;

import com.jamesyusuke.pccrusher.island.StageEnemy;
import com.jamesyusuke.pccrusher.island.StageEnemyKind;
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
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

public final class StageEnemyRenderer extends MobRenderer<StageEnemy, StageEnemyModel> {
    private final Map<StageEnemyKind, StageEnemyModel> models = new EnumMap<>(StageEnemyKind.class);

    private StageEnemyRenderer(EntityRendererProvider.Context context) {
        super(context, new StageEnemyModel(context.bakeLayer(layer(StageEnemyKind.COPPER_SENTRY))), 0.4F);
        models.put(StageEnemyKind.COPPER_SENTRY, model);
        for (StageEnemyKind kind : StageEnemyKind.values()) {
            if (kind != StageEnemyKind.COPPER_SENTRY) {
                models.put(kind, new StageEnemyModel(context.bakeLayer(layer(kind))));
            }
        }
        addLayer(new GlowLayer(this));
    }

    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(StageEnemy.TYPE.get(), StageEnemyRenderer::new);
    }

    public static void registerLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        for (StageEnemyKind kind : StageEnemyKind.values()) {
            event.registerLayerDefinition(layer(kind), () -> StageEnemyModel.layer(kind));
        }
    }

    private static ModelLayerLocation layer(StageEnemyKind kind) {
        return new ModelLayerLocation(kind.resource("stage_enemy/", ""), "main");
    }

    @Override
    public ResourceLocation getTextureLocation(StageEnemy enemy) {
        return enemy.kind().resource("textures/entity/stage_enemy/", ".png");
    }

    @Override
    public void render(StageEnemy enemy, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        model = models.get(enemy.kind());
        super.render(enemy, yaw, partialTick, pose, buffers, light);
    }

    @Override
    protected void scale(StageEnemy enemy, PoseStack pose, float partialTick) {
        float scale = enemy.kind().height / (enemy.kind() == StageEnemyKind.MAZE_CRAWLER ? 0.84F : 1.38F);
        pose.scale(scale, scale, scale);
    }

    private static final class GlowLayer extends RenderLayer<StageEnemy, StageEnemyModel> {
        private GlowLayer(StageEnemyRenderer renderer) {
            super(renderer);
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, StageEnemy enemy, float stride,
                float amount, float partialTick, float time, float yaw, float pitch) {
            if (!enemy.isInvisible()) {
                ResourceLocation texture = enemy.kind().resource("textures/entity/stage_enemy/", "_glow.png");
                getParentModel().renderToBuffer(pose, buffers.getBuffer(RenderType.eyes(texture)), LightTexture.FULL_BRIGHT,
                        OverlayTexture.NO_OVERLAY, -1);
            }
        }
    }
}
