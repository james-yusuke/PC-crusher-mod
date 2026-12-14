package com.jamesyusuke.pccrusher.time;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/** Clockwork spell geometry, in room coordinates. No dependencies on the boss being in view. */
final class MeridianParticle extends Particle {
    private static final int GOLD = 0xffa526, WHITE = 0xfff7d1, RED = 0xff3025, VIOLET = 0xaa51ff;
    private static final int CYAN = 0x44faff, BLUE = 0x3373ff, PINK = 0xff419e;
    private static final ParticleRenderType GLYPH = (tesselator, textures) -> {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.depthMask(false);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        return tesselator.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
    };

    private final MeridianEffect.Shape shape;
    private final boolean warning;
    private final float dx, dy, dz;
    private final float heading;

    MeridianParticle(MeridianEffect effect, ClientLevel level, double x, double y, double z, double dx, double dy, double dz) {
        super(level, x, y, z);
        this.dx = (float) dx;
        this.dy = (float) dy;
        this.dz = (float) dz;
        heading = (float) -Math.atan2(dz, dx);
        shape = effect.shape();
        warning = effect.warningTicks() > 0;
        lifetime = warning ? effect.warningTicks() : switch (shape) {
            case PORTAL, RAY -> 9;
            case CROSS, ECHO -> 11;
            case COLLAPSE, DIAL -> 15;
            case WAVE -> Meridian.WAVE_TICKS;
            case SHATTER -> Finale.DEATH_TICKS;
        };
    }

    @Override
    public ParticleRenderType getRenderType() {
        return GLYPH;
    }

    @Override
    public AABB getRenderBoundingBox(float delta) {
        return Chronology.ROOM;
    }

    @Override
    public void tick() {
        if (++age >= lifetime) remove();
    }

    @Override
    public void render(VertexConsumer buffer, Camera camera, float partialTick) {
        Vec3 eye = camera.getPosition();
        Matrix4f pose = new Matrix4f().translation((float) (x - eye.x), (float) (y - eye.y), (float) (z - eye.z));
        float time = age + partialTick;
        float t = Mth.clamp(time / lifetime, 0, 1);
        float strength = warning ? .62F + .38F * t : 1 - t * t;
        if (shape == MeridianEffect.Shape.WAVE) strength = Math.max(strength, .65F);
        Brush b = new Brush(buffer, strength);
        switch (shape) {
            case PORTAL -> portal(b, pose, t);
            case RAY -> ray(b, pose, t);
            case COLLAPSE -> collapse(b, pose, t);
            case CROSS -> cross(b, pose, t);
            case DIAL -> reverse(b, pose, t);
            case ECHO -> echo(b, pose, t);
            case WAVE -> wave(b, pose, time, t);
            case SHATTER -> shatter(b, pose, time);
        }
    }

    private void shatter(Brush b, Matrix4f pose, float time) {
        float rise = Mth.clamp(time / 36, 0, 1);
        float breakaway = Mth.clamp((time - 36) / 16, 0, 1);
        float r = 1.3F + 2.5F * Mth.sin(Mth.PI * rise) + 13 * breakaway;
        pose.translate(0, 1.18F * rise, 0);
        for (int i = 0; i < 3; i++) {
            Matrix4f loop = new Matrix4f(pose).rotateY(i * 2.1F + rise * 5)
                    .rotateZ(1.4F - rise + i * .24F).rotateY(time * .17F);
            b.clock(loop, r, i == 1 ? CYAN : GOLD, 24);
        }
        for (int i = 0; i < 56; i++) {
            float a = i * 2.4F + time * .05F;
            float lift = (i % 11 - 5) * (.5F * Mth.sin(rise * Mth.PI) + breakaway);
            Matrix4f shard = new Matrix4f(pose).rotateY(a).translate(r * (1 + i % 3 * .22F), lift, 0)
                    .rotateZ(a + time * .08F);
            b.crystal(shard, .12F, .24F + (i % 4) * .13F, i % 2 == 0 ? GOLD : CYAN);
        }
        float flash = Mth.clamp((time - 26) / 11, 0, 1) * (1 - breakaway);
        if (flash > 0) {
            Matrix4f column = new Matrix4f(pose).translate(0, -4, 0);
            b.wall(column, flash * 1.24F, 32, b.tint(WHITE, .98F), b.tint(GOLD, 0));
            b.wall(column, flash * 2, 42, b.tint(CYAN, .6F), b.tint(WHITE, 0));
        }
    }

    private void portal(Brush b, Matrix4f pose, float t) {
        for (int side = 0; side < 2; side++) {
            Matrix4f m = new Matrix4f(pose).translate(side * dx, 2.2F + side * dy, side * dz)
                    .rotateY(heading).rotateZ(Mth.HALF_PI).rotateY(side == 0 ? 4 * t : -4 * t);
            float r = 2.2F * (side == 0 ? 1 - t : .6F + .4F * Mth.sin(t * Mth.PI));
            b.clock(m, r, side == 0 ? VIOLET : GOLD, 12);
            b.ring(m, 0, r, b.tint(BLUE, .01F), b.tint(CYAN, .32F));
        }
        for (int i = 0; i < 15; i++) {
            float f = (i + t) / 15;
            Matrix4f m = new Matrix4f(pose).translate(f * dx, 2 + f * dy + Mth.sin(f * Mth.PI), f * dz)
                    .rotateY(heading).rotateX(f * 10);
            b.strip(m, -.56F, .56F, .038F, b.tint(CYAN, .85F));
        }
    }

    private void ray(Brush b, Matrix4f pose, float t) {
        float length = Meridian.BEAM_LENGTH;
        pose.rotateY(heading);
        Matrix4f floor = new Matrix4f(pose).translate(0, (float) (65.09 - y), 0);
        float pitch = (float) Math.asin(Mth.clamp(dy, -1, 1));
        pose.rotateZ(pitch);
        if (warning) {
            b.lane(floor, 0, length * Mth.cos(pitch), Meridian.BEAM_RADIUS, GOLD);
            b.strip(pose, 0, length, .04F, b.tint(WHITE, .95F));
        } else {
            // Crossed luminous planes keep the core visible even from a grazing angle.
            for (int i = 0; i < 3; i++) {
                Matrix4f m = new Matrix4f(pose).rotateX(i * Mth.PI / 3 + 3 * t);
                b.strip(m, 0, length, .86F * (1 - t), b.tint(GOLD, .22F));
                b.strip(m, 0, length, .26F * (1 - t), b.tint(WHITE, .96F));
            }
        }
        for (int i = 0; i < 3; i++) {
            float u = warning ? 1.15F + i * (1.4F - t) : length * t + i * 2;
            Matrix4f m = new Matrix4f(pose).translate(u, 0, 0).rotateZ(Mth.HALF_PI)
                    .rotateY((i % 2 == 0 ? 1 : -1) * t * 3);
            b.clock(m, warning ? 1.56F - i * .28F : 1.7F, i == 1 ? CYAN : GOLD, 12);
        }
        if (!warning) {
            for (int i = 0; i < 76; i++) {
                float angle = .42F * i - t * 9;
                float radius = 1.38F - t;
                float mid = radius * Mth.cos(.21F);
                float half = length / 152;
                float tilt = (float) Math.atan2(radius * Mth.sin(.21F), half);
                float reach = half / Mth.cos(tilt) + .022F;
                for (int s = -1; s <= 1; s += 2) {
                    Matrix4f strand = new Matrix4f(pose).translate((2 * i + 1) * half, 0, 0)
                            .rotateX(angle).translate(0, s * mid, 0).rotateY(-s * tilt).rotateX(.8F);
                    b.strip(strand, -reach, reach, .076F, b.tint(s > 0 ? CYAN : WHITE, .92F));
                }
            }
        }
    }

    private void collapse(Brush b, Matrix4f pose, float t) {
        float r = Meridian.BLAST_RADIUS;
        pose.translate(0, .1F, 0);
        Matrix4f floor = new Matrix4f(pose).rotateY(t * 1.7F);
        b.clock(floor, r, RED, 12);
        if (warning) {
            b.ring(floor, 0, r, b.tint(RED, .08F), b.tint(RED, .36F));
            b.ring(floor, r * t, r * t + .095F, b.tint(GOLD, .95F), b.tint(WHITE, .95F));
            float height = 1.25F + 10 * (1 - t * t);
            Matrix4f crystal = new Matrix4f(pose).translate(0, height, 0).rotateY(-t * 4);
            b.crystal(crystal, .85F, 2.2F, RED);
            b.clock(crystal, 1.85F, GOLD, 6);
            for (int i = 0; i < 6; i++) {
                Matrix4f m = new Matrix4f(crystal).rotateY(i * Mth.TWO_PI / 6).translate(1.48F, .2F, 0);
                b.crystal(m, .19F, .62F, GOLD);
            }
        } else {
            float height = 18 * (1 - t);
            b.wall(pose, .65F + 2 * t, height, b.tint(WHITE, .85F), b.tint(RED, 0));
            b.wall(pose, r * (1 - t), height * .6F, b.tint(RED, .72F), b.tint(GOLD, 0));
            for (int i = 0; i < 18; i++) {
                Matrix4f m = new Matrix4f(pose).rotateY(i * Mth.TWO_PI / 18);
                float d = 1 + (i % 5 + 3) * t;
                float h = (2 + i % 6) * Mth.sin(t * Mth.PI);
                b.strip(m, .4F, d, .07F, b.tint(GOLD, .83F));
                m.translate(d, h, 0).rotateZ(t * 5 + i);
                b.crystal(m, .15F + i % 4 * .065F, .89F, i % 2 == 0 ? RED : GOLD);
            }
        }
    }

    private void cross(Brush b, Matrix4f pose, float t) {
        float length = Meridian.HAND_LENGTH;
        pose.translate(0, .14F, 0).rotateY(heading);
        for (int i = 0; i < 4; i++) {
            Matrix4f m = new Matrix4f(pose).rotateY(Mth.HALF_PI * i);
            int color = i % 2 == 0 ? VIOLET : PINK;
            if (warning) {
                b.lane(m, 0, length, Meridian.HAND_WIDTH, color);
                b.strip(m, 0, length * t, .11F, b.tint(WHITE, .85F));
                for (int k = 0; k < 7; k++) {
                    Matrix4f arrow = new Matrix4f(m).translate(3 + 4 * k - 2 * t, 0, 0);
                    b.diamond(arrow, 1, .41F, b.tint(color, .97F));
                }
            } else {
                for (int k = 0; k < 24; k++) {
                    float x = k * length / 24;
                    float h = Meridian.HAND_HEIGHT * (1 - t) * (k % 3 == 0 ? 1 : .67F);
                    Matrix4f spike = new Matrix4f(m).translate(x, h * .5F, 0).rotateZ(.37F);
                    b.crystal(spike, .49F * (1 - t), h * .62F, color);
                }
                Matrix4f cut = new Matrix4f(m).translate(0, .6F + 2.6F * t, 0).rotateX(.57F);
                b.strip(cut, 0, length, .7F * (1 - t), b.tint(color, .54F));
                b.strip(cut, 0, length, .1F, b.tint(WHITE, .96F));
            }
        }
        b.clock(pose, 3.3F, VIOLET, 12);
    }

    private void reverse(Brush b, Matrix4f pose, float t) {
        Matrix4f ground = new Matrix4f(pose).translate(0, .15F, 0).rotateY(-t * 2);
        float r = warning ? 26 - 21 * t : 5 + 21 * t;
        b.clock(ground, r, CYAN, 24);
        b.wall(ground, r, 2.5F, b.tint(BLUE, .4F), b.tint(CYAN, 0));
        Matrix4f dial = new Matrix4f(pose).translate(0, 6.1F, 0).rotateX(Mth.HALF_PI);
        b.clock(dial, 5.5F, CYAN, 12);
        b.clock(new Matrix4f(dial).rotateY(-t * 4), 4.5F, BLUE, 36);
        for (int i = 1; i <= 2; i++) {
            Matrix4f hand = new Matrix4f(dial).rotateY(-t * i * Mth.TWO_PI);
            b.strip(hand, -.45F, i * 1.92F, .1F, b.tint(WHITE, .92F));
        }
    }

    private void echo(Brush b, Matrix4f pose, float t) {
        if (warning) {
            b.clock(pose.translate(0, .1F, 0).rotateY(-4 * t), 1.3F, CYAN, 8);
            b.wall(pose, .64F, 2.5F, b.tint(CYAN, .52F), b.tint(BLUE, 0));
        } else {
            for (int i = 0; i < 12; i++) {
                float f = (i + t) / 12;
                Matrix4f m = new Matrix4f(pose).translate(dx * f, dy * f + 1, dz * f).rotateY(heading).rotateZ(Mth.HALF_PI);
                b.ring(m, .83F, .92F, b.tint(WHITE, .85F), b.tint(CYAN, .36F));
            }
        }
    }

    private void wave(Brush b, Matrix4f pose, float time, float t) {
        float r = warning ? 3 - 2 * t : time;
        pose.translate(0, .14F, 0).rotateY(time * .035F);
        b.clock(pose, r, PINK, 24);
        b.wall(pose, r, .84F, b.tint(WHITE, .93F), b.tint(PINK, .08F));
        if (warning) {
            // Two tilted crowns close around the caster, striking the floor at the release.
            for (int s = -1; s <= 1; s += 2) {
                Matrix4f crown = new Matrix4f(pose).translate(0, 3.3F * (1 - t * t), 0)
                        .rotateZ(s * .48F * (1 - t)).rotateY(s * t * 3.5F);
                b.clock(crown, 4.2F - 1.9F * t, s == 1 ? GOLD : PINK, 12);
                for (int i = 0; i < 6; i++) {
                    Matrix4f ornament = new Matrix4f(crown).rotateY(i * Mth.PI / 3).translate(4.2F - 1.9F * t, 0, 0);
                    b.crystal(ornament, .15F, .51F, s == 1 ? PINK : GOLD);
                }
            }
        } else {
            b.ring(pose, Math.max(0, r - 1.5F), r, b.tint(VIOLET, 0), b.tint(PINK, .82F));
            for (int i = 0; i < 36; i++) {
                Matrix4f m = new Matrix4f(pose).rotateY(i * Mth.TWO_PI / 36).translate(r, .47F, 0);
                b.crystal(m, .17F, .45F, GOLD);
            }
        }
    }

    private record Brush(VertexConsumer out, float strength) {
        int tint(int rgb, float alpha) {
            return ((int) (255 * alpha * strength) << 24) | rgb;
        }

        void clock(Matrix4f m, float radius, int color, int marks) {
            float w = Mth.clamp(radius * .035F, .036F, .14F);
            ring(m, radius - w * 3, radius, tint(color, 0), tint(color, .83F));
            ring(m, radius, radius + w, tint(WHITE, .96F), tint(color, .9F));
            ring(m, radius + w, radius + w * 2.5F, tint(color, .73F), tint(color, 0));
            for (int i = 0; i < marks; i++) {
                Matrix4f tick = new Matrix4f(m).rotateY(i * Mth.TWO_PI / marks).translate(radius, 0, 0);
                if (i % (marks / 4) == 0) diamond(tick, w * 5, w * 2, tint(WHITE, .96F));
                else strip(tick, -w * 3, w * 2, w * .66F, tint(color, .93F));
            }
        }

        void lane(Matrix4f m, float start, float end, float width, int color) {
            strip(m, start, end, width, tint(color, .2F));
            for (int s = -1; s <= 1; s += 2) {
                Matrix4f edge = new Matrix4f(m).translate(0, 0, s * width);
                strip(edge, start, end, .085F, tint(color, .96F));
                strip(edge, start, end, .024F, tint(WHITE, .94F));
            }
        }

        void strip(Matrix4f m, float x0, float x1, float width, int color) {
            flat(m, x0, -width, x0, width, x1, width, x1, -width, color, color);
        }

        void diamond(Matrix4f m, float length, float width, int color) {
            flat(m, -length, 0, 0, width, length, 0, 0, -width, color, color);
        }

        void ring(Matrix4f m, float inner, float outer, int start, int end) {
            int n = Math.clamp((int) (outer * 8), 32, 112);
            for (int i = 0; i < n; i++) {
                float a = Mth.TWO_PI * i / n, b = Mth.TWO_PI * (i + 1) / n;
                float x0 = Mth.cos(a), z0 = Mth.sin(a), x1 = Mth.cos(b), z1 = Mth.sin(b);
                flat(m, inner * x0, inner * z0, inner * x1, inner * z1,
                        outer * x1, outer * z1, outer * x0, outer * z0, start, end);
            }
        }

        // Emit both faces so a vertical seal is visible from either side without changing the cull state.
        void flat(Matrix4f m, float a, float b, float c, float d, float e, float f, float g, float h, int from, int to) {
            out.addVertex(m, a, 0, b).setColor(from);
            out.addVertex(m, c, 0, d).setColor(from);
            out.addVertex(m, e, 0, f).setColor(to);
            out.addVertex(m, g, 0, h).setColor(to);
            out.addVertex(m, g, 0, h).setColor(to);
            out.addVertex(m, e, 0, f).setColor(to);
            out.addVertex(m, c, 0, d).setColor(from);
            out.addVertex(m, a, 0, b).setColor(from);
        }

        void wall(Matrix4f m, float radius, float height, int base, int tip) {
            for (int side = -1; side <= 1; side += 2) {
                for (int i = 0; i < 64; i++) {
                    float a = side * i * Mth.TWO_PI / 64, b = side * (i + 1) * Mth.TWO_PI / 64;
                    float x0 = Mth.cos(a) * radius, z0 = Mth.sin(a) * radius;
                    float x1 = Mth.cos(b) * radius, z1 = Mth.sin(b) * radius;
                    out.addVertex(m, x0, 0, z0).setColor(base);
                    out.addVertex(m, x0, height, z0).setColor(tip);
                    out.addVertex(m, x1, height, z1).setColor(tip);
                    out.addVertex(m, x1, 0, z1).setColor(base);
                }
            }
        }

        void crystal(Matrix4f m, float width, float height, int color) {
            for (int i = 0; i < 4; i++) {
                float a = i * Mth.HALF_PI, c = a + Mth.HALF_PI;
                int edge = tint(color, i % 2 == 0 ? .91F : .52F);
                out.addVertex(m, 0, height, 0).setColor(tint(WHITE, .99F));
                out.addVertex(m, Mth.cos(a) * width, 0, Mth.sin(a) * width).setColor(edge);
                out.addVertex(m, 0, -height, 0).setColor(tint(color, .87F));
                out.addVertex(m, Mth.cos(c) * width, 0, Mth.sin(c) * width).setColor(edge);
            }
        }
    }
}
