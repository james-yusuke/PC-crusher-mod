package com.jamesyusuke.pccrusher.boss.client;

import com.jamesyusuke.pccrusher.boss.ArenaBoss;
import com.jamesyusuke.pccrusher.boss.BossKind;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

final class ArenaBossModel extends HierarchicalModel<ArenaBoss> {
    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart leftArm;
    private final ModelPart rightArm;
    private final ModelPart leftLeg;
    private final ModelPart rightLeg;

    ArenaBossModel(ModelPart root) {
        this.root = root;
        body = root.getChild("body");
        head = root.getChild("head");
        leftArm = root.getChild("left_arm");
        rightArm = root.getChild("right_arm");
        leftLeg = root.getChild("left_leg");
        rightLeg = root.getChild("right_leg");
    }

    static LayerDefinition layer(BossKind kind) {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 11)
                .addBox(-4, 0, -2, 8, 7, 4), PartPose.offset(0, 10, 0));
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-3, -6, -2.5F, 6, 6, 5), PartPose.offset(0, 10, 0));
        float shoulders = switch (kind) {
            case GLACIER, FORGE_WARDEN, ECLIPSE_KING -> 6.2F;
            default -> 5.3F;
        };
        PartDefinition leftArm = limb(root, "left_arm", shoulders, 10);
        PartDefinition rightArm = limb(root, "right_arm", -shoulders, 10);
        PartDefinition leftLeg = limb(root, "left_leg", 2.1F, 17);
        PartDefinition rightLeg = limb(root, "right_leg", -2.1F, 17);
        plate(leftLeg, "boot", 0, 4.8F, -0.65F, 0);
        plate(rightLeg, "boot", 0, 4.8F, -0.65F, 0);

        switch (kind) {
            case BULWARK -> bulwark(head, leftArm, rightArm);
            case STALKER -> stalker(body, head, leftArm, rightArm);
            case SUNKEEPER -> sunkeeper(body, head, leftArm, rightArm);
            case GLACIER -> glacier(body, head, leftArm, rightArm);
            case WINTERBLADE -> winterblade(body, head, leftArm, rightArm);
            case FORGE_WARDEN -> forge(body, head, leftArm, rightArm);
            case ECLIPSE_KING -> eclipse(body, head, leftArm, rightArm);
        }
        return LayerDefinition.create(mesh, 32, 32);
    }

    private static void bulwark(PartDefinition head, PartDefinition leftArm, PartDefinition rightArm) {
        ornament(head, "visor_rim", 0, -4.9F, -2.65F, 6, 1, 1, 0);
        plate(rightArm, "shoulder", 0, 0, -0.6F, -0.25F);
        PartDefinition shield = leftArm.addOrReplaceChild("shield", CubeListBuilder.create().texOffs(20, 23)
                .addBox(-2, -4, -1, 4, 7, 2), PartPose.offsetAndRotation(0.6F, 4.5F, -2.6F, -0.1F, 0, -0.14F));
        ornament(shield, "boss", 0, -2, -1.25F, 2, 2, 1, 0);
    }

    private static void stalker(PartDefinition body, PartDefinition head, PartDefinition leftArm, PartDefinition rightArm) {
        crystal(head, "fore_crest", 0, -6, 0.7F, 4, 0);
        crystal(body, "back_left", 2.3F, -0.1F, 1.8F, 3, 0.32F);
        crystal(body, "back_right", -2.3F, -0.1F, 1.8F, 3, -0.32F);
        for (PartDefinition arm : new PartDefinition[]{leftArm, rightArm}) {
            plate(arm, "shoulder", 0, 0, -0.4F, 0);
            arm.addOrReplaceChild("blade", CubeListBuilder.create().texOffs(23, 25).addBox(-1.5F, 0, -0.6F, 3, 6, 1)
                    .texOffs(24, 1).addBox(-0.5F, 6, -0.5F, 1, 2, 1),
                    PartPose.offsetAndRotation(0, 3.5F, -1.8F, -0.12F, 0, 0.04F));
        }
    }

    private static void sunkeeper(PartDefinition body, PartDefinition head, PartDefinition leftArm, PartDefinition rightArm) {
        PartDefinition halo = head.addOrReplaceChild("halo", CubeListBuilder.create(), PartPose.offset(0, -7.1F, 1.1F));
        for (int point = 0; point < 12; point++) {
            float angle = Mth.TWO_PI * point / 12;
            ornament(halo, "halo_" + point, 4 * Mth.cos(angle), 4 * Mth.sin(angle), 0, 2, 2, 1, angle);
        }
        ornament(halo, "sun", 0, 0, 0.2F, 3, 3, 1, Mth.PI / 4);
        ornament(body, "pendant", 0, 2.8F, -2.25F, 2, 3, 1, Mth.PI / 4);
        ornament(body, "sash", 0, 6.5F, -2.1F, 2, 5, 1, 0);
        plate(leftArm, "pauldron", 0.3F, 0.1F, -0.5F, 0.23F);
        plate(rightArm, "pauldron", -0.3F, 0.1F, -0.5F, -0.23F);
    }

    private static void glacier(PartDefinition body, PartDefinition head, PartDefinition leftArm, PartDefinition rightArm) {
        crystal(head, "long_horn", -2, -5.5F, 1.2F, 5, -0.29F);
        crystal(head, "short_horn", 2.2F, -5.2F, 0.9F, 3, 0.35F);
        crystal(body, "back_left", 3, 1.3F, 2.8F, 5, 0.32F);
        crystal(body, "back_right", -3, 0.8F, 2.7F, 6, -0.36F);
        for (PartDefinition arm : new PartDefinition[]{leftArm, rightArm}) {
            plate(arm, "ice_fist", 0, 4.5F, -1.0F, 0);
            crystal(arm, "ice_spike", 0, 1.0F, -0.9F, 3, 0.31F);
        }
    }

    private static void winterblade(PartDefinition body, PartDefinition head, PartDefinition leftArm, PartDefinition rightArm) {
        crystal(head, "left_crest", 2, -4.8F, 0, 4, 0.45F);
        crystal(head, "right_crest", -2, -4.8F, 0, 4, -0.45F);
        plate(leftArm, "silver_pauldron", 0.45F, 0, -0.65F, 0.32F);
        plate(rightArm, "silver_pauldron", -0.45F, 0, -0.65F, -0.32F);
        ornament(body, "tabard", 0, 6.4F, -2.1F, 3, 6, 1, 0);
        rightArm.addOrReplaceChild("glaive", CubeListBuilder.create().texOffs(27, 0).addBox(-0.5F, -7, -0.5F, 1, 14, 1)
                .texOffs(22, 23).addBox(-1.2F, -12, -0.45F, 3, 6, 1.2F)
                .texOffs(24, 1).addBox(-0.4F, -14, -0.4F, 1, 3, 1),
                PartPose.offsetAndRotation(-1.4F, 5.2F, -2.3F, -0.22F, 0, -0.16F));
    }

    private static void forge(PartDefinition body, PartDefinition head, PartDefinition leftArm, PartDefinition rightArm) {
        ornament(head, "chimney_left", 1.9F, -6.3F, 0.9F, 2, 3, 2, 0);
        ornament(head, "chimney_right", -1.9F, -6.3F, 0.9F, 2, 4, 2, 0);
        ornament(body, "furnace_face", 0, 2.5F, -2.25F, 3, 3, 1, 0);
        plate(leftArm, "forge_left", 0.6F, 0, -0.66F, 0.15F);
        plate(rightArm, "forge_right", -0.6F, 0, -0.66F, -0.15F);
        plate(leftArm, "left_hammer", 0.6F, 4.2F, -1.1F, 0);
        plate(rightArm, "right_hammer", -0.6F, 4.2F, -1.1F, 0);
    }

    private static void eclipse(PartDefinition body, PartDefinition head, PartDefinition leftArm, PartDefinition rightArm) {
        ornament(head, "crown_band", 0, -6.0F, -2.35F, 6, 1, 1, 0);
        crystal(head, "crown_middle", 0, -6.7F, -1.0F, 5, 0);
        crystal(head, "crown_left", 2.25F, -6.4F, -0.6F, 3.5F, 0.33F);
        crystal(head, "crown_right", -2.25F, -6.4F, -0.6F, 3.5F, -0.33F);
        ornament(body, "reliquary", 0, 1.9F, -2.7F, 3, 3, 1, Mth.PI / 4);
        crystal(leftArm, "left_spike", 1.25F, 0, 0.7F, 4, 0.48F);
        crystal(rightArm, "right_spike", -1.25F, 0, 0.7F, 4, -0.48F);
        plate(leftArm, "left_plate", 0.55F, -0.2F, -0.65F, 0.22F);
        plate(rightArm, "right_plate", -0.55F, -0.2F, -0.65F, -0.22F);
        for (int side : new int[]{-1, 1}) {
            body.addOrReplaceChild("drape_" + side, CubeListBuilder.create().texOffs(20, 23)
                    .addBox(-2, -0.5F, 0, 4, 7, 1).addBox(-2, 6.5F, 0, 4, 7, 1),
                    PartPose.offsetAndRotation(side * 2.1F, 0.2F, 1.65F, 0.16F, side * 0.16F, -side * 0.08F));
        }
    }

    private static PartDefinition limb(PartDefinition root, String name, float x, float y) {
        return root.addOrReplaceChild(name, CubeListBuilder.create().texOffs(0, 22).addBox(-1.5F, 0, -1.5F, 3, 7, 3), PartPose.offset(x, y, 0));
    }

    private static void plate(PartDefinition parent, String name, float x, float y, float z, float tilt) {
        parent.addOrReplaceChild(name, CubeListBuilder.create().texOffs(12, 22).addBox(-1.75F, -1.2F, -0.95F, 3.5F, 3.5F, 2),
                PartPose.offsetAndRotation(x, y, z, 0, 0, tilt));
    }

    private static void ornament(PartDefinition parent, String name, float x, float y, float z, float w, float h, float d, float tilt) {
        parent.addOrReplaceChild(name, CubeListBuilder.create().texOffs(w > 3 ? 12 : 24, 0).addBox(-w / 2, 0, -d / 2, w, h, d),
                PartPose.offsetAndRotation(x, y, z, 0, 0, tilt));
    }

    private static void crystal(PartDefinition parent, String name, float x, float y, float z, float height, float tilt) {
        parent.addOrReplaceChild(name, CubeListBuilder.create().texOffs(24, 7).addBox(-0.85F, -height, -0.85F, 1.7F, height, 1.7F)
                .texOffs(27, 0).addBox(-0.45F, -height - 0.8F, -0.45F, 0.9F, 1.4F, 0.9F),
                PartPose.offsetAndRotation(x, y, z, -0.18F, 0, tilt));
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(ArenaBoss boss, float limbSwing, float limbAmount, float age, float yaw, float pitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        float step = Mth.cos(limbSwing * 0.65F) * Math.min(limbAmount, 1.0F);
        float breath = Mth.sin(age * 0.08F) * 0.08F;
        head.yRot = Mth.clamp(yaw, -55, 55) * Mth.DEG_TO_RAD;
        head.xRot = Mth.clamp(pitch, -35, 35) * Mth.DEG_TO_RAD;
        body.yRot = step * 0.15F;
        leftLeg.xRot = step * 0.78F;
        rightLeg.xRot = -step * 0.78F;
        leftArm.xRot = -step * 0.5F + breath;
        rightArm.xRot = step * 0.5F - breath;
        leftArm.zRot = -0.12F + breath;
        rightArm.zRot = 0.12F - breath;
        if (boss.isCharging()) {
            float charge = Mth.sin(age * 0.43F) * 0.12F;
            rightArm.xRot = -1.68F + charge;
            leftArm.xRot = boss.kind() == BossKind.BULWARK ? -0.75F : -1.15F - charge;
            body.xRot = -0.12F;
        } else if (attackTime > 0) {
            rightArm.xRot -= Mth.sin(Mth.sqrt(attackTime) * Mth.PI) * 1.7F;
            body.xRot = attackTime * 0.22F;
        }
    }
}
