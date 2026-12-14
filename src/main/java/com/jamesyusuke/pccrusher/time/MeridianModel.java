package com.jamesyusuke.pccrusher.time;

import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/** A floating clockmaker with two independently turning escapements and articulated sleeves. */
final class MeridianModel extends HierarchicalModel<Meridian> {
    private static final int INK = 0, CLOTH = 1, GOLD = 2, IVORY = 3, FIRE = 4, LIGHT = 5, RUBY = 6, BLACK = 7;
    private final ModelPart root;
    private final ModelPart[] parts;

    MeridianModel(ModelPart root) {
        this.root = root;
        parts = root.getAllParts().toArray(ModelPart[]::new);
    }

    private static PartDefinition joint(PartDefinition parent, String name, float x, float y, float z) {
        return parent.addOrReplaceChild(name, CubeListBuilder.create(), PartPose.offset(x, y, z));
    }

    private static void piece(PartDefinition parent, String name, int color, float x, float y, float z,
            float w, float h, float d, float angle) {
        var box = CubeListBuilder.create().texOffs((color % 4) * 32, (color / 4) * 32)
                .addBox(-w / 2, -h / 2, -d / 2, w, h, d);
        parent.addOrReplaceChild(name, box, PartPose.offsetAndRotation(x, y, z, 0, 0, angle));
    }

    static LayerDefinition layer() {
        MeshDefinition mesh = new MeshDefinition();
        var root = mesh.getRoot();
        var body = joint(root, "body", 0, 0, 0);
        piece(body, "coat", INK, 0, 6, 0, 9, 12, 5, 0);
        piece(body, "belt", GOLD, 0, 10, 0, 9.6F, 1.6F, 5.7F, 0);
        piece(body, "buckle", RUBY, 0, 10, -3, 2, 2, 1, .785F);
        piece(body, "tabard", CLOTH, 0, 16, -2, 4, 10, 1, 0);
        piece(body, "hem", GOLD, 0, 21, -2, 4, 1, 1, 0);
        piece(body, "glass", GOLD, 0, 4, -3.5F, 5, 5, 1, .785F);
        piece(body, "dial", BLACK, 0, 4, -4, 4.1F, 4.1F, 1, .785F);
        piece(body, "heart", LIGHT, 0, 4, -4.7F, 2.6F, 2.6F, 1, .785F);
        var head = joint(body, "head", 0, -.6F, -.65F);
        piece(head, "helm", INK, 0, -3.2F, 0, 7, 7, 6, 0);
        piece(head, "void", BLACK, 0, -3, -3.2F, 6.4F, 5.8F, .6F, 0);
        piece(head, "brow", GOLD, 0, -5.6F, -3, 7.8F, .87F, 1.4F, 0);
        piece(head, "plumb", GOLD, 0, -2, -3.65F, .62F, 5.1F, .55F, 0);
        piece(head, "star", FIRE, 0, -5.8F, -4, 1.65F, 1.65F, .6F, .785F);
        piece(head, "spire", IVORY, 0, -8, -2, 1, 4, 1.5F, 0);
        for (int s : new int[]{-1, 1}) {
            piece(head, "eye" + s, LIGHT, s * 1.52F, -3.7F, -3.66F, 2.08F, .67F, .42F, -.22F * s);
            piece(head, "mask" + s, IVORY, s * 2.24F, -1.64F, -3.3F, 1.33F, 4.2F, 1.1F, -.39F * s);
            piece(head, "horn" + s, GOLD, s * 3.9F, -6, -.7F, 1.4F, 7.1F, 2.4F, .28F * s);
            piece(head, "tip" + s, FIRE, s * 5.05F, -9.9F, -.7F, .8F, 2.4F, 1.3F, .28F * s);
            piece(body, "collar" + s, RUBY, s * 5, -1, 1.5F, 2.7F, 9, 3, .55F * s);
            piece(body, "lapel" + s, IVORY, s * 3.6F, 2, -2.8F, 2, 9, 1, .72F * s);
            piece(body, "cord" + s, GOLD, s * 3.3F, 5, -3, .65F, 8, .9F, .5F * s);
            piece(body, "greave" + s, BLACK, s * 2.5F, 16, 0, 3.6F, 10, 4, -.07F * s);
            piece(body, "boot" + s, GOLD, s * 2.9F, 21.5F, -.7F, 3.6F, 2, 5, 0);
            var tail = joint(body, "tail" + s, 3.3F * s, 9, 2.3F);
            piece(tail, "mantle", CLOTH, 0, 6, 0, 5, 14, 2, 0);
            piece(tail, "border", GOLD, 2.45F * s, 6, 0, .62F, 14, 2.2F, 0);
            piece(tail, "pendant", FIRE, 0, 13, 0, 2, 2, 2, .785F);
            var arm = joint(body, "arm" + s, s * 6, 1, 0);
            piece(arm, "sleeve", CLOTH, 0, 3, 0, 4.2F, 7, 4.3F, 0);
            for (int i = 0; i < 3; i++) {
                piece(arm, "plate" + i, i == 1 ? GOLD : IVORY, s * (1.4F - i * .5F),
                        -1.6F + 1.16F * i, 0, 7 - i, 1.65F, 6.2F, s * .28F);
            }
            piece(arm, "gem", FIRE, s, -1, -3.25F, 1.64F, 1.64F, .7F, .785F);
            var wrist = joint(arm, "wrist", 0, 6, 0);
            piece(wrist, "cuff", INK, 0, 2, 0, 4.3F, 5, 4.7F, 0);
            piece(wrist, "rim", GOLD, 0, 4, 0, 4.7F, 1.4F, 5, 0);
            piece(wrist, "hand", BLACK, 0, 6, 0, 3.5F, 3, 4, 0);
            piece(wrist, "rune", LIGHT, 0, 2, -2.45F, 1.8F, 1.8F, .55F, .785F);
            wheel(wrist, "sigil", 0, 8.7F, 0, 3.4F, 8);
        }
        wheel(root, "outer", 0, -2, 5.5F, 14, 24);
        wheel(root, "inner", 0, -2, 4.4F, 10.9F, 12);
        return LayerDefinition.create(mesh, 128, 64);
    }

    private static void wheel(PartDefinition parent, String name, float x, float y, float z, float r, int segments) {
        var wheel = joint(parent, name, x, y, z);
        float length = 2 * r * (float) Math.tan(Math.PI / segments);
        for (int i = 0; i < segments; i++) {
            float a = i * Mth.TWO_PI / segments;
            float dx = Mth.sin(a), dy = -Mth.cos(a);
            piece(wheel, "arc" + i, segments == 12 ? LIGHT : GOLD, dx * r, dy * r, 0,
                    length + .1F, segments == 24 ? .85F : .45F, .7F, a);
            if (segments == 24 && i % 2 == 0) {
                piece(wheel, "gear" + i, INK, dx * r, dy * r, 0, 2.6F, 3.4F, 1.5F, a);
                piece(wheel, "mark" + i, FIRE, dx * r, dy * r, -.86F, 1.05F, i % 6 == 0 ? 6 : 2.7F, .6F, a);
            } else piece(wheel, "tick" + i, segments == 8 ? LIGHT : FIRE, dx * r, dy * r, 0, .6F, 1.5F, 1, a);
        }
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(Meridian boss, float swing, float amount, float time, float yaw, float pitch) {
        for (var part : parts) {
            part.resetPose();
            part.visible = true;
        }
        if (boss.deathTime > 0) {
            unravel(boss.deathTime + time - boss.tickCount);
            return;
        }
        float age = boss.animationTime(time - boss.tickCount);
        var spell = boss.spell();
        // Let the arms follow through on one strike before winding up the next.
        int index = spell.index(Mth.ceil(age) - 6);
        float beat = age - index * spell.interval;
        float until = spell.interval - beat;
        float windup = beat - (index == 0 ? 0 : 6);
        float charge = Mth.clamp(windup / (windup + until), 0, 1) * Mth.clamp((until + 6) / 6, 0, 1);
        float strike = Mth.sin(Mth.clamp((3 - until) / 9, 0, 1) * Mth.PI);
        float rotation = time * .024F + charge * charge * 4;
        if (spell == Meridian.Spell.REVERSE) rotation = -rotation * 2;
        root.y = Mth.sin(time * .077F) * 1.1F - 2.2F * charge + strike;
        root.getChild("outer").zRot = rotation;
        root.getChild("inner").zRot = -rotation * 1.7F;
        var body = root.getChild("body");
        body.getChild("head").xRot = -.2F * charge + .4F * strike;
        body.xRot = strike * .31F;
        if (spell == Meridian.Spell.SHIFT) {
            body.yRot = Mth.TWO_PI * (float) Mth.smoothstep(Mth.clamp(windup / 9, 0, 1));
        }
        if (spell == Meridian.Spell.CROSS) body.zRot = (index == 1 ? -1 : 1) * .38F * strike;
        for (int s : new int[]{-1, 1}) {
            var arm = body.getChild("arm" + s);
            arm.zRot = s * (.2F + .08F * Mth.sin(time * .1F));
            arm.xRot = -.24F;
            switch (spell) {
                case SHIFT -> arm.xRot -= s == (index == 1 ? 1 : -1) ? 1.39F * charge + .45F * strike : .25F;
                case RUPTURE -> arm.xRot -= 2.7F * charge - 1.8F * strike;
                case CROSS -> {
                    arm.xRot -= 1.15F * charge;
                    arm.zRot += s * (1.26F * charge - 1.88F * strike);
                    arm.yRot += s * .64F * strike;
                }
                case REVERSE -> arm.zRot += s * 1.6F * charge;
                case WAVE -> {
                    arm.xRot -= 1.4F * charge;
                    arm.zRot += s * (1.6F * strike - .43F * charge);
                }
            }
            var wrist = arm.getChild("wrist");
            wrist.xRot = -.51F + .36F * strike;
            var seal = wrist.getChild("sigil");
            seal.visible = charge > .16F;
            seal.zRot = s * rotation * 3;
            seal.xRot = -arm.xRot - wrist.xRot;
            var tail = body.getChild("tail" + s);
            tail.xRot = .29F + .24F * Mth.cos(time * .13F + s) + strike * .66F;
            tail.zRot = -s * (.18F + .26F * charge);
        }
    }

    private void unravel(float time) {
        float recoil = Mth.sin(Mth.PI * Mth.clamp(time / 14, 0, 1));
        float rise = (float) Mth.smoothstep(Mth.clamp(time / 36, 0, 1));
        float fold = (float) Mth.smoothstep(Mth.clamp((time - 28) / 10, 0, 1));
        var body = root.getChild("body");
        body.y -= 9 * rise;
        body.xRot = -.48F * recoil - .22F * rise;
        body.getChild("head").xRot = -.55F * recoil + .65F * rise;
        body.yRot = rise * rise * Mth.TWO_PI;
        body.xScale = body.zScale = 1 - fold;
        body.yScale = 1 - fold;
        body.visible = fold < 1;
        for (int s = -1; s <= 1; s += 2) {
            var ring = root.getChild(s < 0 ? "outer" : "inner");
            ring.y -= 8 * rise;
            ring.zRot = s * time * time * .012F;
            ring.xRot = s * rise * 1.25F;
            ring.xScale = ring.yScale = 1 + .6F * rise - 1.6F * fold;
            ring.visible = fold < 1;
            var arm = body.getChild("arm" + s);
            arm.zRot = s * (.3F + recoil + 1.48F * rise);
            arm.xRot = -.5F * recoil;
            arm.getChild("wrist").xRot = -.8F + rise;
            body.getChild("tail" + s).xRot = .5F + .9F * rise;
        }
    }
}
