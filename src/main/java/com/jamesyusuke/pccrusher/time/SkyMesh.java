package com.jamesyusuke.pccrusher.time;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.Random;
import net.minecraft.util.FastColor;
import org.joml.Matrix4f;

/** Two static meshes per sky. Coordinates are camera-relative, independent of player position. */
final class SkyMesh {
    private static final double TAU = Math.PI * 2;
    private static final float DISTANCE = 24;
    private final BufferBuilder mesh = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
    private final Matrix4f plane = new Matrix4f();

    static VertexBuffer firmament(Era era, int[] gradient) {
        SkyMesh sky = new SkyMesh();
        sky.dome(gradient);
        sky.stars(era);
        switch (era) {
            case PAST -> {
                sky.face(28, 29);
                sky.sun(false);
                sky.moon(-56, 43, 2.5F, 0xffe9cf, 0xaf7192);
                sky.moon(154, 26, 4, 0xffddc1, 0xaf7192);
            }
            case FUTURE -> {
                sky.face(-28, 34);
                sky.planet();
                sky.moon(46, 45, 2, 0xbffaff, 0x35285d);
                sky.moon(146, 21, 4.5F, 0x80e6fc, 0x382078);
                sky.moon(130, 31, 1.4F, 0xffb7ea, 0x44256c);
            }
            case BUREAU, ZERO_HOUR -> {
                sky.face(0, 44);
                sky.sun(true);
                for (int i = 0; i < 12; i++) {
                    sky.moon(i * 30, 15 + 5 * Math.sin(i), 1.7F, 0xffd297, 0x4b183d);
                    sky.ring(2.1, 2.18, 0xffffc981, 1, 0, TAU);
                }
            }
            case CONFLUENCE -> {
                sky.face(26, 33);
                sky.sun(true);
                sky.moon(-37, 27, 3.2F, 0xa9fff8, 0x634f9a);
                sky.moon(-26, 35, 1.2F, 0xffcfca, 0x8c5ba3);
                sky.face(172, 39);
                sky.planet();
            }
        }
        return sky.upload();
    }

    static VertexBuffer atmosphere(Era era) {
        SkyMesh sky = new SkyMesh();
        if (era == Era.BUREAU || era == Era.ZERO_HOUR) {
            sky.curtain(0, 0xff4719, 0xffb643);
            sky.curtain(1.7, 0xffc856, 0x980f4a);
            return sky.upload();
        }
        if (era != Era.PAST) {
            sky.curtain(0, 0x50f9ec, 0x31a4ff);
            sky.curtain(1.9, 0xff86ec, 0x775bff);
        }
        if (era != Era.FUTURE) sky.clouds(era == Era.PAST);
        return sky.upload();
    }

    private VertexBuffer upload() {
        VertexBuffer buffer = new VertexBuffer(VertexBuffer.Usage.STATIC);
        buffer.bind();
        buffer.upload(mesh.buildOrThrow());
        return buffer;
    }

    private void dome(int[] gradient) {
        int[] latitude = {-90, -15, 0, 13, 42, 90};
        int[] colours = {gradient[0], gradient[0], gradient[0], gradient[1], gradient[2], gradient[3]};
        for (int i = 1; i < latitude.length; i++) {
            for (int j = 0; j < 64; j++) {
                double a = j * TAU / 64, b = (j + 1) * TAU / 64;
                int low = colours[i - 1] | 0xff000000, high = colours[i] | 0xff000000;
                polar(a, latitude[i - 1], low);
                polar(b, latitude[i - 1], low);
                polar(b, latitude[i], high);
                polar(a, latitude[i], high);
            }
        }
    }

    private void polar(double angle, double elevation, int colour) {
        double pitch = Math.toRadians(elevation);
        double r = DISTANCE * Math.cos(pitch);
        mesh.addVertex((float) (r * Math.sin(angle)), (float) (DISTANCE * Math.sin(pitch)),
                (float) (-r * Math.cos(angle))).setColor(colour);
    }

    private void face(double azimuth, double elevation) {
        plane.rotationY((float) -Math.toRadians(azimuth)).rotateX((float) Math.toRadians(elevation));
    }

    private void stars(Era era) {
        Random random = new Random(1941);
        int count = era == Era.PAST ? 440 : 2100;
        for (int i = 0; i < count; i++) {
            face(random.nextDouble() * 360, 4 + Math.toDegrees(Math.asin(random.nextDouble())) * 0.95);
            double r = 0.01 + random.nextDouble() * 0.033;
            int rgb = i % 3 == 0 ? 0xffe8a6 : i % 3 == 1 ? 0xb9fbff : 0xffeeff;
            rectangle(-r, -r, r, r, rgb | (85 + random.nextInt(170)) << 24);
            if (i % 27 == 0) {
                rectangle(-r, -5 * r, r, 5 * r, rgb | 0xb0000000);
                rectangle(-3 * r, -r, 3 * r, r, rgb | 0xb0000000);
                halo(0, 0.42, rgb, 84);
            }
        }
    }

    private void clouds(boolean warm) {
        Random random = new Random(121);
        for (int i = 0; i < (warm ? 56 : 24); i++) {
            face(random.nextDouble() * 360, 2 + Math.pow(random.nextDouble(), 1.8) * 18);
            double pixel = 0.09 + random.nextDouble() * 0.13;
            int width = 14 + random.nextInt(22);
            int shade = warm ? 0x6eba6f96 : 0x526461b1;
            int body = warm ? 0x79ffb398 : 0x66eb9ed2;
            int light = warm ? 0xbcffdfab : 0x87ffd6ee;
            // Overlapping lobes share a flat underside. Snap the sunlit tops to pixel steps.
            int bulge = random.nextInt(width) - width / 2;
            for (int x = -width; x < width; x++) {
                double edge = Math.abs((x + 0.5) / width);
                double bump = Math.max(0, 1 - Math.abs(x - bulge) / (width * 0.52));
                int h = 1 + (int) ((1 - edge) * (2 + Math.sin(x * 0.53)) + 5 * bump * bump);
                double left = x * pixel, right = (x + 1) * pixel;
                rectangle(left, 0, right, pixel, shade);
                if (h > 1) rectangle(left, pixel, right, h * pixel, body);
                rectangle(left, h * pixel, right, (h + 0.7) * pixel, light);
            }
            rectangle(-width * pixel * 1.2, -pixel, width * pixel * 0.72, -pixel * 0.5, body);
        }
    }

    private void curtain(double phase, int light, int tip) {
        for (int i = 0; i < 384; i++) {
            double a = TAU * i / 384, b = TAU * (i + 1) / 384;
            double h = wave(a, phase), k = wave(b, phase);
            double fade = 0.48 + 0.36 * Math.sin(5 * a - phase) + 0.15 * Math.cos(a * 83);
            double span = 15 + Math.sin(11 * a + phase) * 5;
            int colour = light | (int) (fade * 132) << 24;
            polar(a, h, colour);
            polar(b, k, colour);
            polar(b, k + span, tip);
            polar(a, h + span, tip);
            polar(a, h - 1.8, light);
            polar(b, k - 1.8, light);
            polar(b, k, colour);
            polar(a, h, colour);
        }
    }

    private static double wave(double a, double phase) {
        return 31 + 7 * phase + 9 * Math.sin(3 * a + phase) + 5 * Math.cos(7 * a + phase * 2);
    }

    private void sun(boolean eclipse) {
        int corona = eclipse ? 0xff9adb : 0xffdf77;
        int rim = eclipse ? 0xffd7ffff : 0xfffff2b4;
        halo(3.6, 12, corona, 175);
        ring(4.27, 4.43, rim, 1, 0, TAU);
        ring(5.2, 5.26, rim, 1, 0, TAU);
        for (int i = 0; i < 12; i++) {
            double angle = i * TAU / 12;
            if (!eclipse || i % 4 != 0) ring(5.7, 5.82, rim, 1, angle + 0.02, angle + 0.49);
            double length = i % 3 == 0 ? 7.8 : 6.3;
            spoke(angle, 4.8, length, 0.1, rim);
            spoke(angle + TAU / 24, 5.1, 5.45, 0.05, rim);
        }
        ring(3.8, 4.15, eclipse ? 0xffffbcee : 0xffffdf75, 1, 0, TAU);
        for (int y = -28; y <= 28; y++) {
            double width = Math.round(Math.sqrt(28 * 28 - y * y)) * 0.14;
            int colour = eclipse ? blend(0x170e43, 0x692678, (y + 28) / 56.0)
                    : blend(0xffbd52, 0xffffdc, Math.min(1, (y + 28) / 30.0));
            rectangle(-width, y * 0.14 - 0.07, width, y * 0.14 + 0.07, colour);
        }
        if (eclipse) {
            ring(3.78, 4.05, 0xffe7feff, 1, 0.25, 3.2);
            spoke(2.25, 0, 2.05, 0.1, rim);
            spoke(0.52, 0, 3.0, 0.08, rim);
            rectangle(-0.25, -0.25, 0.25, 0.25, 0xffffbaf2);
        }
    }

    private void planet() {
        halo(5.3, 9, 0x76bcff, 122);
        plane.rotateZ(0.32F);
        rings(0);
        int[] bands = {0x496ccf, 0x7896ff, 0xa4ceff, 0x79b7fc, 0x4874cf, 0x3d50ba, 0x916ed4, 0xeb99da,
                0x9269d2, 0x545eda, 0x6989f9, 0x6eb3ee, 0x99e6ff, 0x99c9fc, 0x6984db, 0x5853b2};
        for (int y = -40; y <= 40; y++) {
            for (int x = -40; x <= 40; x++) {
                double r2 = (x * x + y * y) / 1600.0;
                if (r2 > 1) continue;
                double depth = Math.sqrt(1 - r2);
                int stripe = (int) ((40 + y - 7 * depth + 1.4 * Math.sin(0.2 * x + y * 0.12)) / 5);
                double light = Math.clamp((-x + y) / 57.0 + 0.52 * depth, 0, 1);
                int colour = blend(0x241647, bands[Math.clamp(stripe, 0, 15)], Math.floor(light * 10) / 10);
                if (r2 > 0.93) colour = blend(colour, 0xbfeeff, 0.25 + 0.7 * light);
                rectangle((x - 0.5) * 0.14, (y - 0.5) * 0.14, (x + 0.5) * 0.14, (y + 0.5) * 0.14, colour);
            }
        }
        rings(Math.PI);
    }

    private void rings(double from) {
        ring(6.6, 7.1, 0x997a79db, 0.27, from, from + Math.PI);
        ring(7.2, 8.5, 0xcba6deff, 0.27, from, from + Math.PI);
        ring(8.5, 8.7, 0xffe2ffff, 0.27, from, from + Math.PI);
        ring(9.1, 9.7, 0xafd58cea, 0.27, from, from + Math.PI);
        ring(10.2, 10.3, 0xff98ecff, 0.27, from, from + Math.PI);
    }

    private void moon(double angle, double elevation, float r, int lit, int shadow) {
        face(angle, elevation);
        halo(r * 0.8, r * 1.9, lit, 120);
        for (int y = -19; y <= 19; y++) {
            double h = y * r / 19, w = Math.round(Math.sqrt(361 - y * y)) * r / 19;
            double split = Math.clamp(w * 0.38 - 0.32 * h, -w, w);
            rectangle(-w, h - r / 38, split, h + r / 38, shadow | 0xff000000);
            rectangle(split, h - r / 38, w, h + r / 38, lit | 0xff000000);
        }
    }

    private void halo(double inner, double outer, int rgb, int opacity) {
        for (int i = 0; i < 72; i++) {
            double a = i * TAU / 72, b = (i + 1) * TAU / 72;
            discVertex(a, inner, 1, rgb | opacity << 24);
            discVertex(b, inner, 1, rgb | opacity << 24);
            discVertex(b, outer, 1, rgb);
            discVertex(a, outer, 1, rgb);
        }
    }

    private void ring(double inner, double outer, int colour, double tilt, double from, double to) {
        int steps = (int) Math.ceil(28 * (to - from));
        for (int i = 0; i < steps; i++) {
            double a = from + i * (to - from) / steps, b = from + (i + 1) * (to - from) / steps;
            discVertex(a, inner, tilt, colour);
            discVertex(b, inner, tilt, colour);
            discVertex(b, outer, tilt, colour);
            discVertex(a, outer, tilt, colour);
        }
    }

    private void discVertex(double angle, double r, double tilt, int colour) {
        vertex(r * Math.cos(angle), r * tilt * Math.sin(angle), colour);
    }

    private void spoke(double a, double from, double to, double w, int colour) {
        double x = Math.cos(a), y = Math.sin(a);
        vertex(x * from + w * y, y * from - w * x, colour);
        vertex(x * from - w * y, y * from + w * x, colour);
        vertex(x * to - w * y, y * to + w * x, colour);
        vertex(x * to + w * y, y * to - w * x, colour);
    }

    private void rectangle(double x, double y, double u, double v, int colour) {
        vertex(x, y, colour);
        vertex(u, y, colour);
        vertex(u, v, colour);
        vertex(x, v, colour);
    }

    private void vertex(double x, double y, int colour) {
        mesh.addVertex(plane, (float) x, (float) y, -DISTANCE).setColor(colour);
    }

    private static int blend(int a, int b, double t) {
        return FastColor.ARGB32.lerp((float) t, 0xff000000 | a, 0xff000000 | b);
    }
}
