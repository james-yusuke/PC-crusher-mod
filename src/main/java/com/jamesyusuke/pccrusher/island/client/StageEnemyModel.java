package com.jamesyusuke.pccrusher.island.client;

import com.jamesyusuke.pccrusher.island.StageEnemy;
import com.jamesyusuke.pccrusher.island.StageEnemyKind;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

final class StageEnemyModel extends HierarchicalModel<StageEnemy> {
    private final ModelPart root;
    private final ModelPart head;
    private final ModelPart leftArm;
    private final ModelPart rightArm;
    private final ModelPart leftLeg;
    private final ModelPart rightLeg;

    StageEnemyModel(ModelPart root) {
        this.root = root;
        head = root.getChild("head");
        leftArm = root.getChild("left_arm");
        rightArm = root.getChild("right_arm");
        leftLeg = root.getChild("left_leg");
        rightLeg = root.getChild("right_leg");
    }

    static LayerDefinition layer(StageEnemyKind kind) {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        if (kind == StageEnemyKind.MAZE_CRAWLER) {
            crawler(root);
            return LayerDefinition.create(mesh, 32, 32);
        }

        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-2.5F, -5, -2, 5, 5, 4), PartPose.offset(0, 10, 0));
        PartDefinition chest = root.addOrReplaceChild("chest", CubeListBuilder.create().texOffs(0, 9)
                .addBox(-3, 0, -2, 6, 7, 4), PartPose.offset(0, 10, 0));
        PartDefinition leftArm = limb(root, "left_arm", 4.25F, 10.4F, 0, 7, -0.10F);
        PartDefinition rightArm = limb(root, "right_arm", -4.25F, 10.4F, 0, 7, 0.10F);
        PartDefinition leftLeg = limb(root, "left_leg", 1.6F, 17, 0, 7, 0);
        PartDefinition rightLeg = limb(root, "right_leg", -1.6F, 17, 0, 7, 0);

        switch (kind) {
            case COPPER_SENTRY -> {
                trim(head, "front_rivet", 0, -5.5F, -2.2F, 0);
                plate(leftArm, "shield", 0.5F, 2.0F, -2.1F, 0.12F);
                trim(chest, "latch", 0, 2.4F, -2.4F, Mth.PI / 4);
            }
            case SUN_GUARD -> {
                trim(head, "gold_brow", 0, -6, -2, 0);
                trim(head, "left_mandible", 1.85F, -1.1F, -2.2F, 0.32F);
                trim(head, "right_mandible", -1.85F, -1.1F, -2.2F, -0.32F);
                plate(chest, "tablet", 0, 2.3F, 1.7F, 0);
                trim(chest, "sun_inlay", 0, 1.8F, -2.3F, Mth.PI / 4);
            }
            case ICE_SHARD -> {
                spike(head, "left_splinter", -1.3F, -4.5F, 0.5F, 3.1F, -0.24F);
                spike(head, "right_splinter", 1.5F, -4.1F, 0.9F, 2.7F, 0.36F);
                spike(chest, "spine", 1.2F, 1.3F, 2.1F, 4.4F, 0.24F);
                plate(leftArm, "frozen_fist", 0.35F, 3.3F, -1.1F, 0.17F);
                plate(rightArm, "frozen_fist", -0.35F, 3.3F, -1.1F, -0.17F);
            }
            case RIME_LANCER -> {
                spike(head, "crest", 0, -4.6F, 0.7F, 3.4F, 0);
                trim(leftArm, "silver_trim", 0.3F, 0.5F, -1.35F, 0.4F);
                trim(rightArm, "silver_trim", -0.3F, 0.5F, -1.35F, -0.4F);
                PartDefinition lance = rightArm.addOrReplaceChild("fork", CubeListBuilder.create().texOffs(27, 0)
                        .addBox(-0.4F, -5, -0.4F, 0.8F, 11, 0.8F), PartPose.offsetAndRotation(0, 4.1F, -1.9F, -0.24F, 0, -0.14F));
                spike(lance, "prong_left", -0.62F, -4.8F, 0, 3.4F, -0.24F);
                spike(lance, "prong_right", 0.62F, -4.8F, 0, 3.4F, 0.24F);
            }
            case EMBER_WORKER -> {
                spike(chest, "smokestack", 1.65F, 0.25F, 1.65F, 4.4F, 0);
                trim(chest, "vent", 0, 2.3F, -2.45F, 0);
                plate(rightArm, "hammer", -0.3F, 3.4F, -0.7F, -0.16F);
                trim(leftLeg, "boot_band", 0, 4.55F, -1.4F, 0);
                trim(rightLeg, "boot_band", 0, 4.55F, -1.4F, 0);
            }
            case ECLIPSE_PAGE -> {
                spike(head, "left_crescent", -1.45F, -4.8F, 0.22F, 3.3F, -0.48F);
                spike(head, "right_crescent", 1.45F, -4.8F, 0.22F, 3.3F, 0.48F);
                trim(leftArm, "left_fin", 0.5F, -0.35F, -0.8F, -0.5F);
                trim(rightArm, "right_fin", -0.5F, -0.35F, -0.8F, 0.5F);
                plate(chest, "mantle", 0, 4.1F, 1.85F, 0);
            }
            case MAZE_CRAWLER -> throw new IllegalStateException("Crawler uses its own body geometry");
        }
        return LayerDefinition.create(mesh, 32, 32);
    }

    private static void crawler(PartDefinition root) {
        PartDefinition chest = root.addOrReplaceChild("chest", CubeListBuilder.create().texOffs(0, 9)
                .addBox(-3, 0, -2, 6, 7, 4), PartPose.offsetAndRotation(0, 17.8F, -2.4F, Mth.HALF_PI, 0, 0));
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-2.5F, -2.75F, -2, 5, 5, 4), PartPose.offset(0, 18, -4));
        spike(head, "left_feeler", -1.5F, -1.4F, -0.8F, 3.6F, -0.46F);
        spike(head, "right_feeler", 1.5F, -1.4F, -0.8F, 2.8F, 0.46F);
        spike(chest, "back_crystal", 0, 3, 0.65F, 2.4F, 0.25F);
        limb(root, "left_arm", 3.25F, 18.5F, -3.0F, 6, -0.56F);
        limb(root, "right_arm", -3.25F, 18.5F, -3.0F, 6, 0.56F);
        limb(root, "left_leg", 3.25F, 18.5F, 2.0F, 6, -0.56F);
        limb(root, "right_leg", -3.25F, 18.5F, 2.0F, 6, 0.56F);
    }

    private static PartDefinition limb(PartDefinition parent, String name, float x, float y, float z, float length, float tilt) {
        return parent.addOrReplaceChild(name, CubeListBuilder.create().texOffs(0, 21).addBox(-1.35F, 0, -1.35F, 2.7F, length, 2.7F),
                PartPose.offsetAndRotation(x, y, z, 0, 0, tilt));
    }

    private static void trim(PartDefinition parent, String name, float x, float y, float z, float tilt) {
        parent.addOrReplaceChild(name, CubeListBuilder.create().texOffs(13, 21).addBox(-1.2F, -0.6F, -0.55F, 2.4F, 2, 1.2F),
                PartPose.offsetAndRotation(x, y, z, 0, 0, tilt));
    }

    private static void plate(PartDefinition parent, String name, float x, float y, float z, float tilt) {
        parent.addOrReplaceChild(name, CubeListBuilder.create().texOffs(20, 22).addBox(-2, -1.4F, -0.8F, 4, 5, 1.8F),
                PartPose.offsetAndRotation(x, y, z, -0.13F, 0, tilt));
    }

    private static void spike(PartDefinition parent, String name, float x, float y, float z, float height, float tilt) {
        parent.addOrReplaceChild(name, CubeListBuilder.create().texOffs(24, 8)
                .addBox(-0.75F, -height, -0.75F, 1.5F, height, 1.5F)
                .texOffs(27, 0).addBox(-0.35F, -height - 0.65F, -0.35F, 0.7F, 1.2F, 0.7F),
                PartPose.offsetAndRotation(x, y, z, -0.14F, 0, tilt));
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(StageEnemy enemy, float stride, float amount, float time, float yaw, float pitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        float step = Mth.cos(stride * 0.68F) * Math.min(amount, 1.0F);
        float breath = Mth.sin(time * 0.12F) * 0.055F;
        head.yRot = Mth.clamp(yaw, -48, 48) * Mth.DEG_TO_RAD;
        head.xRot = Mth.clamp(pitch, -24, 30) * Mth.DEG_TO_RAD;
        leftLeg.xRot = step * 0.78F;
        rightLeg.xRot = -step * 0.78F;
        leftArm.xRot = -step * 0.62F + breath;
        rightArm.xRot = step * 0.62F - breath;
        if (attackTime > 0) {
            rightArm.xRot -= Mth.sin(Mth.sqrt(attackTime) * Mth.PI) * 1.6F;
        }
    }
}
