package com.jamesyusuke.pccrusher.time;

import com.jamesyusuke.pccrusher.ExampleMod;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ReceivingLevelScreen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.SelectMusicEvent;
import org.joml.Matrix4f;

/** A private cinematic. Never move the actual camera, edit the level or change the player's game mode. */
@EventBusSubscriber(modid = ExampleMod.MODID, value = Dist.CLIENT)
final class CollapseScene {
    static ShaderInstance sky;
    static ShaderInstance terrain;
    private static CollapseScene scene;
    private final ClientLevel level;
    private final SimpleSoundInstance music = SimpleSoundInstance.forMusic(TimeTravel.FINALE.get());
    private VertexBuffer landscape;
    private int ticks;
    private int loading;

    private CollapseScene(ClientLevel level) {
        this.level = level;
    }

    static void start() {
        stop();
        ClientLevel level = Minecraft.getInstance().level;
        if (level != null && level.dimension() == Level.OVERWORLD) scene = new CollapseScene(level);
    }

    private static void stop() {
        if (scene == null) return;
        if (scene.landscape != null) scene.landscape.close();
        Minecraft.getInstance().getSoundManager().stop(scene.music);
        scene = null;
    }

    @SubscribeEvent
    static void logout(ClientPlayerNetworkEvent.LoggingOut e) {
        stop();
    }

    @SubscribeEvent
    static void music(SelectMusicEvent e) {
        if (scene != null) e.setMusic(null);
    }

    @SubscribeEvent
    static void input(MovementInputUpdateEvent e) {
        if (scene == null) return;
        var input = e.getInput();
        input.forwardImpulse = input.leftImpulse = 0;
        input.up = input.down = input.left = input.right = input.jumping = input.shiftKeyDown = false;
    }

    @SubscribeEvent
    static void interact(InputEvent.InteractionKeyMappingTriggered e) {
        if (scene == null) return;
        e.setSwingHand(false);
        e.setCanceled(true);
    }

    @SubscribeEvent
    static void tick(ClientTickEvent.Post e) {
        if (scene == null) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != scene.level || mc.player == null || !mc.player.isAlive()) {
            stop();
            return;
        }
        if (mc.isPaused()) return;
        if (scene.ticks == 0) {
            // Give the terrain in front of the landing time to arrive, including the island keep.
            int distance = Math.min(72, mc.options.getEffectiveRenderDistance() * 12);
            BlockPos ahead = mc.player.blockPosition().north(distance);
            if (scene.loading++ < Finale.LOAD_TICKS && (mc.screen instanceof ReceivingLevelScreen
                    || scene.level.getChunkSource().getChunkNow(ahead.getX() >> 4, ahead.getZ() >> 4) == null)) return;
            mc.getMusicManager().stopPlaying();
            mc.getSoundManager().play(scene.music);
        }
        if (++scene.ticks >= Finale.SCENE_TICKS) stop();
    }

    @SubscribeEvent
    static void render(RenderGuiEvent.Pre e) {
        if (scene == null || sky == null || terrain == null) return;
        e.setCanceled(true);
        if (scene.ticks == 0) {
            GuiGraphics gui = e.getGuiGraphics();
            cover(gui, 0x04030b, 1);
            dial(gui, gui.guiWidth() / 2, gui.guiHeight() / 2, scene.loading * .15F, 1);
            return;
        }
        float time = (scene.ticks + e.getPartialTick().getGameTimeDeltaPartialTick(false)) / 20;
        scene.draw(e.getGuiGraphics(), time);
    }

    private void draw(GuiGraphics gui, float t) {
        Minecraft mc = Minecraft.getInstance();
        int w = gui.guiWidth(), h = gui.guiHeight();
        // Briefly show the landing in the actual Overworld before taking the snapshot.
        if (t < 1.6F) {
            cover(gui, 0x04030b, 1 - ease(0, .65F, t));
            cover(gui, 0xfff1d2, ease(1.15F, 1.6F, t));
            return;
        }
        if (t < 13.5F) {
            if (landscape == null) {
                BlockPos origin = mc.player.blockPosition();
                landscape = FractureMesh.capture(level, origin);
            }
            gui.flush();
            float aspect = (float) mc.getWindow().getWidth() / mc.getWindow().getHeight();
            float center = .204F * (1 - ease(8, 12.4F, t));
            try {
                RenderSystem.disableDepthTest();
                RenderSystem.disableBlend();
                RenderSystem.disableCull();
                RenderSystem.setShaderColor(1, 1, 1, 1);
                RenderSystem.setShader(() -> sky);
                sky.safeGetUniform("Phase").set(t, aspect, center, 0F);
                var quad = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION);
                quad.addVertex(-1, -1, 0);
                quad.addVertex(1, -1, 0);
                quad.addVertex(1, 1, 0);
                quad.addVertex(-1, 1, 0);
                BufferUploader.drawWithShader(quad.buildOrThrow());
                if (landscape != null) drawLand(t, aspect, center);
            } finally {
                VertexBuffer.unbind();
                RenderSystem.enableCull();
                RenderSystem.enableDepthTest();
                RenderSystem.depthMask(true);
                RenderSystem.clear(256, Minecraft.ON_OSX);
                RenderSystem.enableBlend();
                RenderSystem.defaultBlendFunc();
            }
            cover(gui, 0xfff1d2, 1 - ease(1.6F, 2.24F, t));
            cover(gui, 0xffefd6, ease(13.1F, 13.5F, t));
        } else {
            cover(gui, 0x04030b, 1 - ease(17.1F, 18, t));
            cover(gui, 0xffefd6, 1 - ease(13.5F, 14.2F, t));
            float alpha = ease(14.45F, 15.45F, t) * (1 - ease(16.6F, 17.25F, t));
            if (alpha > .04F) {
                int ink = (int) (255 * alpha) << 24;
                int cx = w / 2, cy = h / 2;
                dial(gui, cx, cy - 28, 0, alpha);
                int reach = Math.round(alpha * Math.min(w / 4, 96));
                if (reach > 48) {
                    gui.fill(cx - reach, cy, cx - 48, cy + 1, ink | 0xb78140);
                    gui.fill(cx + 48, cy, cx + reach, cy + 1, ink | 0xb78140);
                }
                gui.pose().pushPose();
                gui.pose().translate(cx, cy, 0);
                gui.pose().scale(2, 2, 1);
                Component title = Component.translatable("pc_crusher.time.finale");
                gui.drawString(mc.font, title, -mc.font.width(title) / 2, -4, ink | 0xffe6aa, false);
                gui.pose().popPose();
            }
        }
    }

    private void drawLand(float t, float aspect, float center) {
        float lift = ease(2.0F, 8.6F, t);
        float zoom = ease(9.5F, 13, t);
        float x = 18 * Mth.sin(lift * 4.2F);
        float y = 1.62F + 39 * lift;
        float z = 1 + 78 * lift - 56 * zoom;
        // Keep the vanishing point of the terrain locked to the shader's event horizon.
        Matrix4f view = new Matrix4f().lookAt(x, y, z, 0, 14, -35, 0, 1, 0);
        Matrix4f projection = new Matrix4f().perspective(1.19F, aspect, .12F, 280).m21(-2 * center);
        RenderSystem.depthMask(true);
        RenderSystem.clear(256, Minecraft.ON_OSX);
        RenderSystem.enableDepthTest();
        RenderSystem.enableCull();
        RenderSystem.setShaderTexture(0, TextureAtlas.LOCATION_BLOCKS);
        terrain.safeGetUniform("Time").set(t);
        landscape.bind();
        landscape.drawWithShader(view, projection, terrain);
    }

    private static void dial(GuiGraphics gui, int x, int y, float angle, float alpha) {
        int gold = ((int) (255 * alpha) << 24) | 0xffd587;
        for (int i = 0; i < 12; i++) {
            float a = i * Mth.TWO_PI / 12;
            int px = Math.round(x + Mth.sin(a) * 11);
            int py = Math.round(y + Mth.cos(a) * 11);
            int r = i % 3 == 0 ? 1 : 0;
            gui.fill(px - r, py - r, px + 1, py + 1, gold);
        }
        gui.pose().pushPose();
        gui.pose().translate(x, y, 0);
        gui.pose().mulPose(com.mojang.math.Axis.ZP.rotation(-angle));
        gui.fill(0, -8, 1, 2, gold);
        gui.pose().mulPose(com.mojang.math.Axis.ZP.rotation(angle * .7F));
        gui.fill(-1, -5, 0, 2, gold);
        gui.pose().popPose();
    }

    private static void cover(GuiGraphics gui, int rgb, float alpha) {
        if (alpha > 0) gui.fill(0, 0, gui.guiWidth(), gui.guiHeight(), ((int) (255 * alpha) << 24) | rgb);
    }

    private static float ease(float start, float end, float value) {
        return (float) Mth.smoothstep(Mth.clamp((value - start) / (end - start), 0, 1));
    }
}
