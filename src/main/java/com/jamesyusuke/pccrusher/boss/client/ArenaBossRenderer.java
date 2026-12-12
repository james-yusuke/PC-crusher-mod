package com.jamesyusuke.pccrusher.boss.client;

import com.jamesyusuke.pccrusher.boss.ArenaBoss;
import com.jamesyusuke.pccrusher.boss.BossEncounters;
import com.jamesyusuke.pccrusher.boss.BossKind;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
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
    protected float getFlipDegrees(ArenaBoss boss) {
        return 0;
    }

    @Override
    protected void scale(ArenaBoss boss, PoseStack pose, float partialTick) {
        float scale = boss.kind().scale;
        pose.scale(scale, scale, scale);
        if (boss.deathTime > 0) {
            float progress = Mth.clamp((boss.deathTime + partialTick - 1) / 19, 0, 1);
            defeat(boss.kind(), pose, progress);
            return;
        }
        float motion = boss.movementProgress(boss.tickCount + partialTick);
        float lean = Mth.sin(motion * Mth.PI);
        if (motion > 0) {
            switch (boss.kind()) {
                case BULWARK -> pose.mulPose(Axis.XP.rotation(-0.22F * lean));
                case STALKER -> pose.mulPose(Axis.ZP.rotation(Mth.sin(motion * Mth.TWO_PI) * 0.34F));
                case SUNKEEPER -> {
                    pose.translate(0, -0.24F * lean, 0);
                    pose.mulPose(Axis.YP.rotation(motion * Mth.TWO_PI));
                }
                case GLACIER -> pose.scale(1, 1 - 0.17F * Mth.sin(motion * Mth.TWO_PI), 1);
                case WINTERBLADE -> pose.mulPose(Axis.XP.rotation(-0.33F * lean));
                case FORGE_WARDEN -> pose.mulPose(Axis.XP.rotation(-0.16F * lean));
                case ECLIPSE_KING -> {
                    float width = 1 - 0.92F * lean * lean;
                    pose.scale(width, 1 + 0.19F * lean, width);
                }
            }
        }
    }

    private static void defeat(BossKind kind, PoseStack pose, float progress) {
        float fall = (float) Mth.smoothstep(progress);
        float collapse = (float) Mth.smoothstep(Mth.clamp((progress - 0.53F) / 0.47F, 0, 1));
        float remnant = Math.max(0.01F, 1 - collapse);
        switch (kind) {
            case BULWARK -> {
                pose.translate(0, -0.26F * fall, 0);
                pose.mulPose(Axis.XP.rotation(-Mth.HALF_PI * fall));
            }
            case STALKER -> {
                pose.mulPose(Axis.YP.rotation(fall * Mth.TWO_PI));
                pose.scale(remnant, remnant, remnant);
            }
            case SUNKEEPER -> {
                pose.translate(0, -1.22F * fall, 0);
                pose.scale(remnant, 1 - 0.88F * collapse, remnant);
            }
            case GLACIER -> pose.scale(1 + 0.22F * collapse, remnant, 1 + 0.22F * collapse);
            case WINTERBLADE -> {
                pose.translate(0, 0.38F * fall, 0);
                pose.mulPose(Axis.YP.rotation(0.74F * fall));
                pose.scale(remnant, 1 - 0.64F * collapse, remnant);
            }
            case FORGE_WARDEN -> {
                float size = remnant + 0.28F * Mth.sin(collapse * Mth.PI);
                pose.scale(size, size, size);
            }
            case ECLIPSE_KING -> {
                pose.translate(0, -0.83F * collapse, 0);
                pose.mulPose(Axis.YP.rotation(-progress * progress * Mth.TWO_PI));
                pose.scale(remnant * remnant, remnant, remnant * remnant);
            }
        }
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
