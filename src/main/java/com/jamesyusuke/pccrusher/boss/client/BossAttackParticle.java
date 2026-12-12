package com.jamesyusuke.pccrusher.boss.client;

import com.jamesyusuke.pccrusher.boss.AttackParticleOptions;
import com.jamesyusuke.pccrusher.boss.BossAttack;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.particles.DustColorTransitionOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

public final class BossAttackParticle extends Particle {
    private static final DustColorTransitionOptions AMETHYST = new DustColorTransitionOptions(
            Vec3.fromRGB24(0xFCDDFF).toVector3f(), Vec3.fromRGB24(0x9C46ED).toVector3f(), 1.2F);
    private static final ParticleRenderType SIGIL = (tesselator, textures) -> {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.depthMask(false);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        return tesselator.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
    };

    private final BossAttack attack;
    private final int remaining;
    private final float direction;
    private final float range;
    private final float inner;
    private final float width;

    public BossAttackParticle(AttackParticleOptions options, ClientLevel level, double x, double y, double z,
                              double dx, double dy, double dz) {
        super(level, x, y, z);
        attack = options.attack();
        remaining = options.remaining();
        direction = (float) Math.atan2(dz, dx);
        range = (float) attack.range;
        inner = (float) attack.inner;
        width = (float) attack.width;
        // Each warning ends at the next server refresh. Only a confirmed impact produces a burst.
        lifetime = remaining == 0 ? 13 : 1 + (remaining - 1) % AttackParticleOptions.REFRESH_TICKS;
        setSize(2 * (range + 1), 6);
    }

    @Override
    public ParticleRenderType getRenderType() {
        return SIGIL;
    }

    @Override
    public void tick() {
        if (++age >= lifetime) {
            remove();
        } else if (remaining == 0 && age <= 5) {
            scatter();
        }
    }

    private void scatter() {
        ParticleOptions spark = switch (attack) {
            case SWING, SHIELD_WAVE, SHIELD_DISC -> ParticleTypes.CRIT;
            case CLEAVE, TRIPLE_CUT -> AMETHYST;
            case SUN, SUNBURST -> ParticleTypes.END_ROD;
            case FROST, CROSS, ICE_RIFT, WINTER_WALTZ -> ParticleTypes.SNOWFLAKE;
            case FORGE, ERUPTION -> ParticleTypes.FLAME;
            case ECLIPSE, VOID_STAR, SINGULARITY -> ParticleTypes.REVERSE_PORTAL;
        };
        int count = attack == BossAttack.SWING ? 5 : 9;
        for (int i = 0; i < count; i++) {
            float angle = direction;
            float offset = 0;
            if (attack.rays() > 0) {
                angle += attack.rayAngle(random.nextInt(attack.rays()));
                offset = (random.nextFloat() * 2 - 1) * width * 0.75F;
            } else if (attack == BossAttack.SHIELD_WAVE) {
                angle += (random.nextFloat() * 2 - 1) * BossAttack.SHIELD_HALF_ANGLE;
            } else {
                angle += random.nextFloat() * Mth.TWO_PI;
            }
            float distance = Mth.lerp((age - random.nextFloat()) / 5, inner, range);
            float dx = Mth.cos(angle);
            float dz = Mth.sin(angle);
            level.addParticle(spark, x + dx * distance - dz * offset, y + 0.2, z + dz * distance + dx * offset,
                    dx * 0.05, 0.05 + random.nextDouble() * 0.16, dz * 0.05);
        }
    }

    @Override
    public void render(VertexConsumer buffer, Camera camera, float partialTick) {
        Vec3 eye = camera.getPosition();
        Matrix4f pose = new Matrix4f().translation((float) (x - eye.x), (float) (y - eye.y) + 0.12F, (float) (z - eye.z))
                .rotateY(-direction);
        float time = age + partialTick;
        float progress = Mth.clamp(time / lifetime, 0, 1);
        float ticksLeft = remaining - time;
        float intensity = remaining == 0 ? 1 - progress * progress : 0.73F + 0.22F * Mth.cos(ticksLeft * 0.7F);
        if (attack.rays() > 0) {
            for (int i = 0; i < attack.rays(); i++) {
                lane(buffer, new Matrix4f(pose).rotateY(-attack.rayAngle(i)), ticksLeft, intensity, progress);
            }
            return;
        }
        if (attack == BossAttack.SHIELD_WAVE) {
            shieldWave(buffer, pose, ticksLeft, intensity, progress);
            return;
        }

        band(buffer, pose, inner, range, 0, Mth.TWO_PI, 0, tint(0.12F * intensity), tint(0.23F * intensity));
        rim(buffer, pose, range, -1, intensity);
        if (inner > 0) {
            rim(buffer, pose, inner, 1, intensity);
        }
        if (remaining > 0) {
            float orbit = -ticksLeft * 0.045F;
            for (int i = 0; i < 8; i++) {
                float angle = orbit + i * Mth.PI / 4;
                band(buffer, pose, range - 0.48F, range - 0.37F, angle, 0.46F, 0, tint(intensity), tint(intensity));
                diamond(buffer, pose, angle, range - 0.42F, 0.22F, 0.15F, tint(intensity));
            }
        } else {
            burst(buffer, pose, progress, intensity);
        }
    }

    private void shieldWave(VertexConsumer out, Matrix4f pose, float ticksLeft, float alpha, float progress) {
        float half = BossAttack.SHIELD_HALF_ANGLE;
        band(out, pose, 0, range, -half, 2 * half, 0, tint(0.12F * alpha), tint(0.32F * alpha));
        band(out, pose, range - 0.12F, range, -half, 2 * half, 0, tint(alpha), white(alpha));
        for (int side = -1; side <= 1; side += 2) {
            strip(out, new Matrix4f(pose).rotateY(side * half), 0, range, 0, 0.05F, 0.05F, 0, tint(alpha));
        }
        if (remaining > 0) {
            float phase = Mth.frac(-ticksLeft * 0.1F);
            for (float r = 0.15F + phase * 1.7F; r < range - 0.2F; r += 1.7F) {
                band(out, pose, r, r + 0.14F, -half, 2 * half, 0, tint(0), tint(alpha));
            }
        } else {
            float front = range * (1 - (1 - progress) * (1 - progress));
            float height = Mth.sin(Mth.sqrt(progress) * Mth.PI);
            for (int i = 0; i < 3; i++) {
                float r = Math.max(0.05F, front - i * 0.34F);
                band(out, pose, Math.max(0, r - 0.82F), r, -half, 2 * half, height * (0.1F + 0.44F * i),
                        tint(0), tint(alpha));
                band(out, pose, r - 0.04F, r, -half, 2 * half, height * (0.1F + 0.44F * i), white(alpha), white(alpha));
            }
            for (int i = -4; i <= 4; i++) {
                var p = new Matrix4f(pose).rotateY(half * i * 0.22F);
                spike(out, p, front, 0, 0.26F * height, height * 0.8F, 0.47F, alpha);
            }
        }
    }

    private void rim(VertexConsumer out, Matrix4f pose, float radius, int side, float alpha) {
        // A dark keyline keeps the edge readable against snow and pale temple floors.
        band(out, pose, radius - 0.09F, radius + 0.09F, 0, Mth.TWO_PI, 0, shade(0x160F25, alpha), shade(0x160F25, alpha));
        band(out, pose, radius - 0.045F, radius + 0.045F, 0, Mth.TWO_PI, 0, tint(alpha), tint(alpha));
        if (side > 0) {
            band(out, pose, radius, radius + 0.38F, 0, Mth.TWO_PI, 0, tint(alpha * 0.6F), tint(0));
        } else {
            band(out, pose, radius - 0.38F, radius, 0, Mth.TWO_PI, 0, tint(0), tint(alpha * 0.6F));
        }
    }

    // Local +X points down the lane. The four arms of CROSS share an open central square.
    private void lane(VertexConsumer out, Matrix4f pose, float ticksLeft, float alpha, float progress) {
        boolean cross = attack == BossAttack.CROSS;
        float start = cross ? width : 0;
        strip(out, pose, 0, range, 0, width, width, 0, tint(alpha * (attack.rays() > 1 ? 0.10F : 0.16F)));
        strip(out, pose, range - 0.09F, range, 0, width, width, 0, tint(alpha));
        if (!cross) {
            strip(out, pose, 0, 0.09F, 0, width, width, 0, tint(alpha));
        }
        for (int side = -1; side <= 1; side += 2) {
            strip(out, pose, start, range, side * (width - 0.05F), 0.10F, 0.10F, 0, shade(0x160F25, alpha));
            strip(out, pose, start, range, side * (width - 0.05F), 0.05F, 0.05F, 0, tint(alpha));
            strip(out, pose, start, range, side * (width - 0.16F), 0.08F, 0.08F, 0, tint(alpha * 0.3F));
        }
        if (remaining > 0) {
            float phase = Mth.frac(-ticksLeft * 0.10F);
            for (float pos = start + phase * 1.5F; pos < range - 0.45F; pos += 1.5F) {
                strip(out, pose, pos, pos + 0.45F, 0, 0.28F, 0, 0, tint(alpha));
            }
        } else {
            float rise = Mth.sin(progress * Mth.PI);
            strip(out, pose, 0, range, 0, 0.41F * alpha, 0, 0.12F, tint(alpha));
            strip(out, pose, 0, range, 0, 0.11F * alpha, 0, 0.14F, white(alpha));
            if (cross) {
                for (int i = 0; i < 6; i++) {
                    float pos = 0.9F + i * 1.07F;
                    spike(out, pose, pos, i % 2 == 0 ? 0.46F : -0.46F, 0.23F, rise * (1.55F - i * 0.14F), 0.75F * rise, alpha);
                }
            } else if (attack == BossAttack.SHIELD_DISC) {
                float pos = range * Math.min(1, progress * 1.5F);
                var disc = new Matrix4f(pose).translate(pos, 1.08F, 0).rotateX(0.36F).rotateY(progress * Mth.TWO_PI);
                band(out, disc, 0, width, 0, Mth.TWO_PI, 0, white(alpha), tint(alpha));
                column(out, disc, 0, -0.14F, width, 0, width, tint(alpha), white(alpha));
                for (int i = 0; i < 4; i++) {
                    diamond(out, disc, i * Mth.HALF_PI, 0.56F, 0.55F, 0.13F, white(alpha));
                }
                strip(out, pose, Math.max(0, pos - 3.2F), pos, 0, 0, width, 1.04F, tint(0.55F * alpha));
            } else if (attack == BossAttack.SUNBURST) {
                float beam = rise * 0.66F;
                for (int i = 0; i < 4; i++) {
                    var ray = new Matrix4f(pose).translate(0, 0.87F, 0).rotateX(i * Mth.HALF_PI + progress * Mth.PI);
                    strip(out, ray, 0, range, 0, beam, beam * 0.42F, 0, tint(alpha * 0.7F));
                    strip(out, ray, 0, range, 0, beam * 0.33F, beam * 0.21F, 0.01F, white(alpha));
                }
                column(out, pose, range - 0.46F, 0, 0.43F * rise, 4 * rise, 0.17F * rise, white(alpha), tint(0));
            } else if (attack == BossAttack.VOID_STAR) {
                for (int i = 1; i <= 5; i++) {
                    float pos = range * i / 5.5F;
                    float height = rise * (1.3F + i * 0.23F);
                    float radius = 0.66F * rise;
                    column(out, pose, pos, 0, 0, height, radius, tint(alpha), shade(0x290942, alpha));
                    column(out, pose, pos, height, radius, height * 1.6F, 0, shade(0x290942, alpha), white(alpha));
                    diamond(out, pose, 0, pos, 1.68F, 0.71F, tint(alpha));
                }
            } else {
                // Three blades tear forward together, leaving a tapered trail.
                float tip = range * Math.min(1, progress * 3);
                float tail = range * progress * progress;
                int blades = attack == BossAttack.TRIPLE_CUT ? 0 : 1;
                for (int i = -blades; i <= blades; i++) {
                    Matrix4f cut = new Matrix4f(pose).translate(0, rise * (1.45F - Math.abs(i) * 0.67F), i * 0.72F)
                            .rotateX(-0.89F);
                    for (int face = 0; face < 2; face++) {
                        strip(out, cut, tail, tip, 0, 0.025F, 0.36F, 0, tint(alpha * 0.66F));
                        strip(out, cut, tail, tip, 0, 0.014F, 0.09F, 0.01F, white(alpha));
                        cut.rotateX(Mth.PI);
                    }
                }
            }
        }
    }

    private void burst(VertexConsumer out, Matrix4f pose, float progress, float alpha) {
        float wave = Mth.lerp(1 - (1 - progress) * (1 - progress), inner, range);
        band(out, pose, Math.max(inner, wave - 0.7F), wave, 0, Mth.TWO_PI, 0.04F, tint(0), tint(alpha));
        band(out, pose, Math.max(inner, wave - 0.10F), wave, 0, Mth.TWO_PI, 0.05F, white(alpha), white(alpha));
        float rise = Mth.sin(Mth.PI * Mth.sqrt(progress));
        switch (attack) {
            case SWING -> {
                for (int i = 0; i < 2; i++) {
                    float angle = progress * Mth.TWO_PI + i * Mth.PI;
                    band(out, pose, range * 0.60F, range * 0.94F, angle, 2.45F, 0.45F + i * 0.42F, tint(0), tint(alpha));
                    band(out, pose, range * 0.91F, range * 0.94F, angle, 2.45F, 0.45F + i * 0.42F, white(alpha), white(alpha));
                }
            }
            case SUN -> {
                column(out, pose, 0, 0, 0.94F * alpha, 5.5F, 0.52F * alpha, tint(0.73F * alpha), tint(0));
                column(out, pose, 0, 0, 0.32F * alpha, 5.5F, 0.22F * alpha, white(alpha), tint(0.2F * alpha));
                band(out, pose, 0.85F, 0.94F, 0, Mth.TWO_PI, progress * 4.8F, tint(alpha), white(alpha));
                for (int i = 0; i < 12; i++) {
                    diamond(out, pose, i * Mth.PI / 6 + progress, range * 0.55F, 1.2F, 0.22F, tint(alpha));
                }
            }
            case FROST -> {
                for (int i = 0; i < 12; i++) {
                    float radius = range * (i % 2 == 0 ? 0.79F : 0.48F);
                    spike(out, pose, radius, 0, 0.42F * rise, 2.45F * rise, 0.65F * rise, alpha);
                    spike(out, pose, radius - 0.16F, 0.34F, 0.24F * rise, 1.33F * rise, -0.27F * rise, alpha);
                    spike(out, pose, radius + 0.16F, -0.28F, 0.2F * rise, 1.09F * rise, 0.82F * rise, alpha);
                    pose.rotateY(Mth.PI / 6);
                }
            }
            case ICE_RIFT -> {
                spike(out, pose, 0, 0, 0.81F * rise, 3.32F * rise, 0.85F * rise, alpha);
                for (int i = 0; i < 7; i++) {
                    spike(out, pose, 0.93F, 0, 0.4F * rise, (1.48F + 0.55F * Mth.sin(i * 4)) * rise, 0.58F * rise, alpha);
                    pose.rotateY(Mth.TWO_PI / 7);
                }
            }
            case WINTER_WALTZ -> {
                for (int i = 0; i < 4; i++) {
                    float angle = i * Mth.HALF_PI + progress * Mth.TWO_PI;
                    float radius = range - i * 0.93F;
                    float h = (0.45F + 0.42F * i) * rise;
                    band(out, pose, radius - 1.12F, radius, angle, 2.4F, h, tint(0), tint(alpha));
                    band(out, pose, radius - 0.10F, radius, angle, 2.4F, h, white(alpha), white(alpha));
                    diamond(out, pose, angle + 2.4F, radius - 0.4F, 1.4F, 0.24F, tint(alpha));
                }
            }
            case ERUPTION -> {
                column(out, pose, 0, 0, 1.57F * rise, 5.65F * rise, 0.38F * rise, tint(alpha), shade(0xFFA519, 0));
                column(out, pose, 0, 0, 0.92F * rise, 4.12F * rise, 0.15F * rise, white(alpha), shade(0xFFC61C, alpha * 0.2F));
                for (int i = 0; i < 8; i++) {
                    float r = rise * 1.36F;
                    float h = (2.61F + 0.83F * Mth.sin(i * 4)) * rise;
                    column(out, pose, r, h - rise, 0.02F, h, 0.18F * rise, tint(0), white(alpha));
                    pose.rotateY(Mth.PI / 4);
                }
            }
            case SINGULARITY -> {
                float r = 1.7F * rise;
                float h = 1.85F;
                int core = shade(0x100820, alpha);
                column(out, pose, 0, h - r, 0, h, r, tint(alpha), core);
                column(out, pose, 0, h, r, h + r, 0, core, tint(alpha));
                for (int side = -1; side <= 1; side += 2) {
                    var orbit = new Matrix4f(pose).translate(0, h, 0).rotateY(side * progress * 4).rotateX(side * 0.55F);
                    float edge = r + 1.55F * alpha;
                    band(out, orbit, r * 0.94F, edge, 0, Mth.TWO_PI, 0, white(alpha), tint(0));
                    band(out, orbit, edge, edge + 0.1F, 0, Mth.TWO_PI, 0, tint(alpha), white(alpha));
                }
            }
            case FORGE -> {
                for (int i = 0; i < 20; i++) {
                    float radius = Mth.lerp(i % 2 == 0 ? 0.82F : 0.33F, inner, range);
                    float height = rise * (2.25F + 0.87F * Mth.sin(i * 5.3F + progress * 14));
                    column(out, pose, radius, 0, 0.63F * rise, height, 0.32F * rise,
                            shade(0xFFB129, alpha), shade(0xFF3011, 0));
                    column(out, pose, radius, 0, 0.35F * rise, height * 0.64F, 0.12F * rise, white(alpha), tint(0));
                    pose.rotateY(Mth.PI / 10);
                }
            }
            case ECLIPSE -> {
                pose.rotateY(progress * 0.65F);
                for (int i = 0; i < 16; i++) {
                    float radius = Mth.lerp(i % 2 == 0 ? 0.82F : 0.37F, inner, range);
                    float mid = rise * (1.92F + 0.44F * Mth.sin(i * 2 + progress * 9));
                    diamond(out, pose, 0, radius, 1.06F, 0.45F, tint(alpha));
                    column(out, pose, radius, mid - rise, 0, mid, 0.45F * rise, white(alpha), shade(0x651AAD, alpha));
                    column(out, pose, radius, mid, 0.45F * rise, mid + rise, 0, shade(0x421778, alpha), tint(alpha));
                    pose.rotateY(Mth.PI / 8);
                }
            }
            default -> throw new IllegalStateException("Unexpected radial attack " + attack);
        }
    }

    private int tint(float opacity) {
        return shade(attack.color, opacity);
    }

    private static int white(float opacity) {
        return shade(0xFFF9EE, opacity);
    }

    private static int shade(int rgb, float opacity) {
        return (int) (opacity * 255) << 24 | rgb;
    }

    private static void diamond(VertexConsumer out, Matrix4f pose, float angle, float center, float length, float width, int color) {
        pose.rotateY(-angle);
        strip(out, pose, center - length, center, 0, 0, width, 0, color);
        strip(out, pose, center, center + length, 0, width, 0, 0, color);
        pose.rotateY(angle);
    }

    private static void strip(VertexConsumer out, Matrix4f pose, float from, float to, float z, float startWidth,
                              float endWidth, float height, int color) {
        out.addVertex(pose, from, height, z - startWidth).setColor(color);
        out.addVertex(pose, from, height, z + startWidth).setColor(color);
        out.addVertex(pose, to, height, z + endWidth).setColor(color);
        out.addVertex(pose, to, height, z - endWidth).setColor(color);
    }

    private static void band(VertexConsumer out, Matrix4f pose, float inside, float outside, float start, float arc,
                             float height, int insideColor, int outsideColor) {
        int segments = Mth.ceil(arc * Math.max(6, outside * 2));
        float x0 = Mth.cos(start);
        float z0 = Mth.sin(start);
        for (int i = 1; i <= segments; i++) {
            float angle = start + arc * i / segments;
            float x1 = Mth.cos(angle);
            float z1 = Mth.sin(angle);
            out.addVertex(pose, x0 * inside, height, z0 * inside).setColor(insideColor);
            out.addVertex(pose, x1 * inside, height, z1 * inside).setColor(insideColor);
            out.addVertex(pose, x1 * outside, height, z1 * outside).setColor(outsideColor);
            out.addVertex(pose, x0 * outside, height, z0 * outside).setColor(outsideColor);
            x0 = x1;
            z0 = z1;
        }
    }

    private static void column(VertexConsumer out, Matrix4f pose, float x, float bottom, float baseRadius,
                               float top, float tipRadius, int baseColor, int tipColor) {
        for (int i = 0; i < 8; i++) {
            float a = i * Mth.PI / 4;
            float b = a + Mth.PI / 4;
            out.addVertex(pose, x + Mth.cos(a) * baseRadius, bottom, Mth.sin(a) * baseRadius).setColor(baseColor);
            out.addVertex(pose, x + Mth.cos(a) * tipRadius, top, Mth.sin(a) * tipRadius).setColor(tipColor);
            out.addVertex(pose, x + Mth.cos(b) * tipRadius, top, Mth.sin(b) * tipRadius).setColor(tipColor);
            out.addVertex(pose, x + Mth.cos(b) * baseRadius, bottom, Mth.sin(b) * baseRadius).setColor(baseColor);
        }
    }

    private void spike(VertexConsumer out, Matrix4f pose, float x, float z, float radius, float height, float lean, float alpha) {
        for (int i = 0; i < 4; i++) {
            float a = i * Mth.HALF_PI;
            float b = a + Mth.HALF_PI;
            int base = tint(alpha * (i % 2 == 0 ? 0.82F : 0.52F));
            out.addVertex(pose, x + Mth.cos(a) * radius, 0, z + Mth.sin(a) * radius).setColor(base);
            out.addVertex(pose, x + lean, height, z).setColor(white(alpha));
            out.addVertex(pose, x + lean, height, z).setColor(white(alpha));
            out.addVertex(pose, x + Mth.cos(b) * radius, 0, z + Mth.sin(b) * radius).setColor(base);
        }
    }
}
