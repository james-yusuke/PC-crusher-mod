package com.jamesyusuke.pccrusher.boss.client;

import com.jamesyusuke.pccrusher.boss.ArenaBoss;
import com.jamesyusuke.pccrusher.boss.BossAttack;
import com.jamesyusuke.pccrusher.boss.BossKind;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

final class ArenaBossModel extends HierarchicalModel<ArenaBoss> {
    private final ModelPart root;
    private final ModelPart[] parts;
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart leftArm;
    private final ModelPart rightArm;
    private final ModelPart leftLeg;
    private final ModelPart rightLeg;

    ArenaBossModel(ModelPart root) {
        this.root = root;
        parts = root.getAllParts().toArray(ModelPart[]::new);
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
        switch (kind) {
            case BULWARK -> bulwark(root);
            case STALKER -> stalker(root);
            case SUNKEEPER -> sunkeeper(root);
            case GLACIER -> glacier(root);
            case WINTERBLADE -> winterblade(root);
            case FORGE_WARDEN -> forge(root);
            case ECLIPSE_KING -> eclipse(root);
        }
        return LayerDefinition.create(mesh, 32, 32);
    }

    private static void bulwark(PartDefinition root) {
        Rig rig = rig(root, 5.05F, 11.6F, 2.10F, 17.9F, 11.8F);
        box(rig.body, "breastplate", Tile.CHEST, 0, 2.3F, 0, 7.8F, 5.4F, 5.3F);
        box(rig.body, "waist", Tile.JOINT, 0, 5.3F, 0.1F, 6.0F, 2.5F, 4.2F);
        box(rig.body, "waist_band", Tile.TRIM, 0, 5.0F, -2.3F, 6.2F, 1.15F, 0.8F);
        box(rig.head, "helmet", Tile.HEAD, 0, -1.8F, -0.6F, 5.6F, 4.6F, 4.9F);
        box(rig.head, "bronze_brow", Tile.TRIM, 0, -3.35F, -2.85F, 5.9F, 1.0F, 0.75F);
        box(rig.head, "crest", Tile.TRIM, 0, -4.45F, -0.75F, 1.35F, 1.7F, 3.0F);
        box(rig.head, "chin_guard", Tile.STEEL, 0, 0.18F, -2.23F, 4.7F, 1.05F, 1.4F);
        visor(rig.head, -1.73F, -3.1F, 4.85F);
        box(rig.head, "nasal_guard", Tile.TRIM, 0, -1.27F, -3.57F, 0.62F, 2.78F, 0.51F);
        box(rig.head, "plume", Tile.ARMOR, 0, -5.55F, 0.4F, 1.13F, 2.5F, 4.5F, -0.29F, 0, 0);
        box(rig.head, "plume_ridge", Tile.LIGHT, 0, -6.58F, 0.74F, 1.19F, 0.44F, 4.6F, -0.29F, 0, 0);
        box(rig.head, "plume_tail", Tile.TRIM, 0, -4.45F, 2.95F, 1.02F, 2.8F, 1.42F, 0.53F, 0, 0);
        for (int side : new int[]{-1, 1}) {
            PartDefinition arm = rig.arm(side);
            box(rig.body, "tasset_" + side, Tile.ARMOR, side * 2.15F, 6.65F, -2.42F, 2.55F, 2.63F, 0.58F,
                    -0.15F, side * -0.18F, side * -0.1F);
            box(arm, "shoulder_plate", Tile.STEEL, side * 0.34F, 1.36F, -0.15F, 4.42F, 1.28F, 4.52F, 0, 0, side * 0.24F);
            box(arm, "rivet", Tile.LIGHT, side * 0.25F, 0.2F, -2.52F, 0.65F, 0.65F, 0.31F, 0, 0, Mth.PI / 4);
            box(arm, "upper_arm", Tile.ARMOR, side * 0.1F, 1.6F, 0, 3.2F, 4.3F, 3.65F);
            box(arm, "bronze_cap", Tile.TRIM, side * 0.25F, 0.1F, -0.25F, 4.3F, 2.25F, 4.3F, 0, 0, side * 0.19F);
            box(arm, "gauntlet", Tile.ARMOR, side * 0.18F, 6.15F, -0.15F, 3.5F, 4.5F, 3.95F);
            box(arm, "gauntlet_bands", Tile.TRIM, side * 0.18F, 5.7F, -0.12F, 3.65F, 1.1F, 4.08F);
            leg(rig.leg(side), 6.1F, 3.35F, Tile.ARMOR, Tile.TRIM);
        }
        PartDefinition shield = joint(rig.leftArm, "tower_shield", 0.9F, 5.35F, -3.2F, -0.06F, -0.22F, 0.08F);
        box(shield, "iron_back", Tile.JOINT, 0, 0, 0.05F, 6.35F, 11.45F, 1.15F);
        box(shield, "painted_front", Tile.PANEL, 0, 0, -0.65F, 5.95F, 10.95F, 0.55F);
        box(shield, "left_rim", Tile.TRIM, -2.94F, 0, -0.85F, 0.56F, 11.55F, 0.54F);
        box(shield, "right_rim", Tile.TRIM, 2.94F, 0, -0.85F, 0.56F, 11.55F, 0.54F);
        box(shield, "upper_rim", Tile.TRIM, 0, -5.45F, -0.9F, 6.35F, 0.7F, 0.6F);
        box(shield, "lower_rim", Tile.TRIM, 0, 5.45F, -0.9F, 6.35F, 0.7F, 0.6F);
        box(shield, "sun_axis", Tile.TRIM, 0, 0, -1.06F, 0.54F, 10.3F, 0.34F);
        box(shield, "diamond_boss", Tile.TRIM, 0, 0, -1.32F, 3.82F, 3.82F, 0.48F, 0, 0, Mth.PI / 4);
        box(shield, "iron_boss", Tile.JOINT, 0, 0, -1.61F, 2.89F, 2.89F, 0.40F, 0, 0, Mth.PI / 4);
        box(shield, "amber", Tile.ENERGY, 0, 0, -1.94F, 1.78F, 1.78F, 0.62F, 0, 0, Mth.PI / 4);
        for (int side : new int[]{-1, 1}) {
            box(shield, "wing_" + side, Tile.TRIM, side * 2.16F, -4.74F, -1.13F, 1.05F, 3.6F, 0.87F, 0, 0, side * 0.34F);
            box(shield, "corner_" + side, Tile.STEEL, side * 2.48F, 4.93F, -1.18F, 1.27F, 1.28F, 0.56F);
        }
    }

    private static void stalker(PartDefinition root) {
        Rig rig = rig(root, 4.5F, 8.8F, 1.75F, 15.05F, 9.6F);
        box(rig.body, "oblique_carapace", Tile.CHEST, 0, 2.0F, -0.5F, 6.5F, 5.4F, 4.3F, -0.16F, 0, 0);
        box(rig.body, "waist", Tile.JOINT, 0, 5.5F, 0.45F, 4.7F, 2.8F, 3.1F);
        box(rig.body, "chest_amethyst", Tile.ENERGY, 0, 2.65F, -2.78F, 1.45F, 1.65F, 0.75F, 0, 0, Mth.PI / 4);
        box(rig.head, "helmet", Tile.HEAD, 0, -1.4F, -1.55F, 5.25F, 4.75F, 4.6F, 0.13F, 0, 0);
        box(rig.head, "helmet_brow", Tile.ARMOR, 0, -2.5F, -3.76F, 5.1F, 1.15F, 0.88F, 0.05F, 0, 0);
        box(rig.head, "cheek_left", Tile.JOINT, 1.85F, 0.25F, -3.1F, 1.35F, 1.6F, 1.75F, 0, 0, -0.23F);
        box(rig.head, "cheek_right", Tile.JOINT, -1.85F, 0.25F, -3.1F, 1.35F, 1.6F, 1.75F, 0, 0, 0.23F);
        visor(rig.head, -1.23F, -4.04F, 4.6F);
        box(rig.head, "mandible", Tile.ARMOR, 0, 0.06F, -4.0F, 1.3F, 1.78F, 1.0F, 0.22F, 0, 0);
        crystal(rig.body, "spine_left", 1.85F, 0.25F, 2.15F, 1.75F, 5.8F, -0.25F, 0.21F);
        crystal(rig.body, "spine_crown", 0, -0.85F, 2.45F, 1.45F, 6.4F, -0.30F, -0.12F);
        crystal(rig.body, "spine_right", -2.25F, 0.55F, 2.0F, 1.25F, 4.9F, -0.30F, -0.40F);
        for (int side : new int[]{-1, 1}) {
            PartDefinition arm = rig.arm(side);
            box(arm, "slanted_pauldron", Tile.ARMOR, side * 0.22F, 0.3F, -0.25F, 3.5F, 2.25F, 4.25F, 0.14F, 0, side * 0.32F);
            box(rig.head, "swept_horn_" + side, Tile.ARMOR, side * 2.34F, -3.0F, -0.35F, 1.32F, 1.6F, 5.55F,
                    0.48F, side * 0.26F, 0);
            crystal(rig.head, "horn_tip_" + side, side * 2.91F, -3.84F, 1.7F, 0.87F, 2.72F, -0.93F, side * 0.40F);
            crystal(arm, "shoulder_crystal", side * 1.3F, 0.43F, 0.32F, 1.23F, 3.12F, -0.46F, side * 0.75F);
            box(rig.body, "carapace_ridge_" + side, Tile.STEEL, side * 1.69F, 1.65F, -2.92F, 3.3F, 0.62F, 0.56F,
                    0, side * -0.16F, side * -0.52F);
            box(arm, "upper_arm", Tile.JOINT, side * 0.3F, 2.95F, 0, 2.3F, 5.15F, 2.75F, 0, 0, side * -0.07F);
            box(arm, "blade_gauntlet", Tile.ARMOR, side * 0.65F, 6.75F, -0.66F, 2.85F, 4.25F, 3.25F, -0.24F, 0, 0);
            PartDefinition blade = joint(arm, "wrist_blade", side * 0.82F, 6.45F, -2.0F, -0.4F, side * 0.07F, side * 0.18F);
            box(blade, "back_edge", Tile.STEEL, 0, 2.7F, 0.23F, 2.65F, 5.9F, 0.74F);
            box(blade, "crystal_edge", Tile.ENERGY, 0, 3.77F, -0.16F, 1.95F, 7.5F, 0.56F);
            box(blade, "blade_tip", Tile.ENERGY, side * 0.22F, 7.15F, -0.18F, 0.86F, 2.45F, 0.43F, 0, 0, side * 0.3F);
            box(blade, "outer_talon", Tile.LIGHT, side * 1.54F, 2.65F, -0.13F, 0.57F, 5.9F, 0.64F, 0, 0, side * -0.11F);
            box(blade, "talon_socket", Tile.ARMOR, side * 1.19F, 0.15F, -0.27F, 1.95F, 1.54F, 1.64F, 0, 0, side * -0.27F);
            crystal(arm, "elbow_spur", side * 1.7F, 6.48F, 0.56F, 1.3F, 3.34F, -0.37F, side * 0.52F);
            PartDefinition leg = rig.leg(side);
            leg(leg, 8.95F, 2.5F, Tile.JOINT, Tile.ARMOR);
            box(leg, "shard_greave", Tile.ARMOR, side * 0.28F, 5.25F, -1.05F, 2.65F, 4.0F, 1.75F, 0.27F, 0, 0);
        }
    }

    private static void sunkeeper(PartDefinition root) {
        Rig rig = rig(root, 4.9F, 9.35F, 2.10F, 15.8F, 9.7F);
        box(rig.body, "carved_chest", Tile.CHEST, 0, 2.3F, 0, 7.8F, 5.45F, 4.85F);
        box(rig.body, "gilded_collar", Tile.TRIM, 0, 0.08F, 0, 7.35F, 1.30F, 5.05F);
        box(rig.body, "waist", Tile.ARMOR, 0, 5.7F, 0.12F, 5.9F, 2.5F, 4.05F);
        box(rig.body, "belt", Tile.TRIM, 0, 6.15F, 0, 6.55F, 1.2F, 4.65F);
        box(rig.body, "turquoise_tabard", Tile.CLOTH, 0, 10.3F, -2.45F, 3.6F, 8.2F, 0.59F, 0.05F, 0, 0);
        box(rig.body, "turquoise_seal", Tile.ENERGY, 0, 2.36F, -2.71F, 1.66F, 1.66F, 0.48F, 0, 0, Mth.PI / 4);
        box(rig.head, "golden_mask", Tile.HEAD, 0, -1.7F, 0, 4.95F, 5.1F, 4.45F);
        box(rig.head, "headdress", Tile.TRIM, 0, -3.8F, 0, 5.6F, 1.4F, 4.95F);
        visor(rig.head, -1.8F, -2.35F, 4.52F);
        box(rig.head, "beard", Tile.TRIM, 0, 0.13F, -2.47F, 1.03F, 2.8F, 0.83F, -0.23F, 0, 0);
        box(rig.head, "brow_jade", Tile.ENERGY, 0, -3.67F, -2.72F, 1.4F, 1.4F, 0.56F, 0, 0, Mth.PI / 4);
        box(rig.head, "mask_lappet_left", Tile.ARMOR, 2.15F, -0.25F, -0.38F, 1.1F, 3.1F, 2.65F, 0, 0, -0.17F);
        box(rig.head, "mask_lappet_right", Tile.ARMOR, -2.15F, -0.25F, -0.38F, 1.1F, 3.1F, 2.65F, 0, 0, 0.17F);
        PartDefinition halo = joint(rig.head, "sun_disk", 0, -6.6F, 1.36F, 0, 0, 0);
        for (int i = 0; i < 16; i++) {
            float angle = Mth.TWO_PI * i / 16;
            box(halo, "rim_" + i, Tile.TRIM, 3.72F * Mth.cos(angle), 3.72F * Mth.sin(angle), 0,
                    0.85F, 1.58F, 0.79F, 0, 0, angle);
            if (i % 2 == 0) {
                box(halo, "ray_" + i, Tile.TRIM, 4.50F * Mth.cos(angle), 4.50F * Mth.sin(angle), 0.04F,
                        i % 4 == 0 ? 1.5F : 0.80F, 0.52F, 0.58F, 0, 0, angle);
            }
        }
        box(halo, "disk_center", Tile.TRIM, 0, 0, -0.44F, 4.8F, 2.4F, 0.63F);
        box(halo, "disk_shoulders", Tile.TRIM, 0, 0, -0.45F, 4.0F, 3.8F, 0.58F);
        box(halo, "disk_ends", Tile.TRIM, 0, 0, -0.45F, 2.5F, 4.7F, 0.53F);
        box(halo, "horizontal_spoke", Tile.STEEL, 0, 0, -0.88F, 8.3F, 0.39F, 0.46F);
        box(halo, "vertical_spoke", Tile.TRIM, 0, 0, -0.98F, 0.43F, 8.75F, 0.47F);
        box(halo, "eye", Tile.ENERGY, 0, 0, -1.34F, 1.94F, 1.94F, 0.52F, 0, 0, Mth.PI / 4);
        for (int i = 0; i < 8; i++) {
            float angle = i * Mth.PI / 4;
            box(halo, "jade_" + i, Tile.LIGHT, 3.72F * Mth.cos(angle), 3.72F * Mth.sin(angle), -0.5F,
                    0.54F, 0.54F, 0.45F, 0, 0, angle + Mth.PI / 4);
        }
        for (int side : new int[]{-1, 1}) {
            PartDefinition arm = rig.arm(side);
            box(arm, "carved_shoulder", Tile.PANEL, side * 0.3F, 0.48F, 0, 4.55F, 2.7F, 4.55F, 0, 0, side * 0.12F);
            box(arm, "gilded_shoulder_rim", Tile.TRIM, side * 0.28F, -0.52F, 0, 4.73F, 0.9F, 4.72F, 0, 0, side * 0.12F);
            box(arm, "jade_cabochon", Tile.ENERGY, side * 0.33F, 0.74F, -2.44F, 1.37F, 1.37F, 0.48F, 0, 0, Mth.PI / 4);
            box(arm, "sun_wing", Tile.TRIM, side * 1.88F, -1.31F, 0.21F, 1.05F, 3.35F, 3.85F, 0, 0, side * 0.6F);
            box(rig.body, "gold_stole_" + side, Tile.TRIM, side * 1.84F, 10.2F, -2.53F, 0.38F, 8.55F, 0.72F, 0.05F, 0, 0);
            box(rig.body, "pectoral_" + side, Tile.CLOTH, side * 1.72F, 1.29F, -2.53F, 3.85F, 1.18F, 0.64F,
                    0, 0, side * -0.47F);
            box(arm, "cuff", Tile.CLOTH, 0, 4.69F, -0.12F, 3.65F, 0.8F, 3.93F);
            box(arm, "upper_arm", Tile.ARMOR, 0, 3.1F, 0.04F, 2.8F, 4.65F, 3.2F);
            box(arm, "forearm_bracer", Tile.STEEL, 0, 6.1F, -0.13F, 3.35F, 4.15F, 3.65F);
            box(arm, "bracer_band", Tile.TRIM, 0, 6.94F, -0.12F, 3.5F, 0.78F, 3.8F);
            PartDefinition leg = rig.leg(side);
            leg(leg, 8.2F, 3.05F, Tile.ARMOR, Tile.TRIM);
            box(leg, "anklet", Tile.CLOTH, 0, 5.06F, -0.9F, 2.55F, 3.3F, 1.4F);
        }
    }

    private static void glacier(PartDefinition root) {
        Rig rig = rig(root, 6.35F, 8.5F, 2.55F, 16.0F, 9.1F);
        box(rig.body, "ice_chest", Tile.CHEST, 0, 2.7F, 0.1F, 10.5F, 6.55F, 6.15F);
        box(rig.body, "ice_sternum", Tile.STEEL, 0, 3.1F, -3.28F, 4.45F, 3.4F, 0.88F, 0.12F, 0, Mth.PI / 4);
        box(rig.body, "lower_core", Tile.JOINT, 0, 6.6F, 0.44F, 7.5F, 3.15F, 4.8F);
        box(rig.head, "glacial_face", Tile.HEAD, 0, -1.45F, -2.25F, 6.65F, 4.7F, 5.35F, -0.1F, 0, 0);
        box(rig.head, "ice_brow", Tile.ARMOR, 0, -2.64F, -4.62F, 6.4F, 1.15F, 1.2F);
        box(rig.head, "jaw", Tile.STEEL, 0, 0.72F, -4.02F, 5.25F, 1.3F, 2.65F);
        visor(rig.head, -1.30F, -5.04F, 6.15F);
        box(rig.body, "frozen_heart", Tile.ENERGY, 0, 3.06F, -3.93F, 2.65F, 2.65F, 1.05F, 0, 0, Mth.PI / 4);
        crystal(rig.body, "heart_pendant", 0, 4.08F, -3.97F, 1.6F, 2.96F, Mth.PI, 0);
        crystal(rig.body, "dorsal_spire", 1.9F, 0.03F, 3.15F, 3.1F, 9.6F, -0.18F, 0.20F);
        crystal(rig.body, "rear_spire", -1.9F, 0.24F, 3.4F, 2.6F, 7.6F, -0.29F, -0.23F);
        crystal(rig.body, "middle_spire", -0.5F, 0.4F, 2.42F, 2.2F, 6.8F, -0.24F, -0.06F);
        for (int side : new int[]{-1, 1}) {
            PartDefinition arm = rig.arm(side);
            box(arm, "glacial_pauldron", Tile.STEEL, side * 0.55F, 0.8F, -0.2F, 5.15F, 3.75F, 5.1F, -0.2F, 0, side * 0.23F);
            crystal(rig.head, "tusk_" + side, side * 2.23F, 0.94F, -5.05F, 1.05F, 2.08F, 0.29F, side * 0.25F);
            box(rig.body, "ice_rib_" + side, Tile.STEEL, side * 3.24F, 3.6F, -3.1F, 4.55F, 1.25F, 1.15F,
                    0, side * -0.18F, side * -0.59F);
            box(rig.leg(side), "frost_plate", Tile.STEEL, 0, 3.55F, -1.99F, 2.38F, 2.38F, 0.97F, 0.1F, 0, Mth.PI / 4);
            box(rig.leg(side), "frost_seal", Tile.LIGHT, 0, 3.53F, -2.48F, 1.16F, 1.16F, 0.54F, 0, 0, Mth.PI / 4);
            crystal(arm, "shoulder_crown", side * 2.23F, 0.12F, -0.35F, 1.63F, 4.45F, 0.12F, side * 0.90F);
            crystal(arm, "shoulder_peak", side * -0.46F, -0.45F, 1.68F, 1.63F, 4.78F, -0.27F, side * 0.29F);
            crystal(arm, "forearm_spur", side * 2.86F, 8.53F, -1.85F, 1.62F, 3.47F, 0.3F, side * 0.71F);
            for (int finger = -1; finger <= 1; finger++) {
                box(arm, "knuckle_" + finger, Tile.STEEL, side * 0.95F + finger * 1.48F, 10.63F, -2.67F,
                        1.25F, 2.45F, 1.83F, -0.21F, 0, 0);
            }
            box(arm, "upper_arm", Tile.ARMOR, side * 0.65F, 3.8F, 0.1F, 3.7F, 5.7F, 4.0F, 0, 0, side * -0.07F);
            box(arm, "ice_fist", Tile.ARMOR, side * 0.92F, 8.25F, -0.55F, 5.1F, 5.8F, 5.45F, -0.16F, 0, side * 0.11F);
            box(arm, "knuckle_plate", Tile.STEEL, side * 1.18F, 9.45F, -2.94F, 4.32F, 1.25F, 0.85F);
            crystal(arm, "shoulder_shard", side * 1.03F, 0.32F, 0.93F, 2.15F, 5.9F, -0.13F, side * 0.55F);
            crystal(arm, "fist_shard", side * 2.9F, 8.24F, 0.55F, 1.7F, 4.1F, -0.18F, side * 0.36F);
            PartDefinition leg = rig.leg(side);
            leg(leg, 8.0F, 4.05F, Tile.ARMOR, Tile.STEEL);
            crystal(leg, "toe_shard", side * 1.28F, 7.45F, -1.9F, 1.05F, 2.75F, 0.10F, side * 0.25F);
        }
    }

    private static void winterblade(PartDefinition root) {
        Rig rig = rig(root, 4.55F, 8.5F, 1.8F, 14.6F, 8.9F);
        box(rig.body, "dark_cuirass", Tile.CHEST, 0, 2.3F, 0, 6.75F, 5.95F, 4.55F);
        box(rig.body, "waist", Tile.JOINT, 0, 5.65F, 0, 5.05F, 2.1F, 3.9F);
        box(rig.body, "blue_skirt", Tile.CLOTH, 0, 10.3F, -2.14F, 3.9F, 8.3F, 0.5F);
        box(rig.body, "belt_jewel", Tile.ENERGY, 0, 6.0F, -2.44F, 1.35F, 1.37F, 0.55F, 0, 0, Mth.PI / 4);
        box(rig.head, "silver_helm", Tile.HEAD, 0, -1.93F, 0, 4.95F, 5.2F, 4.45F);
        visor(rig.head, -1.96F, -2.28F, 4.63F);
        box(rig.head, "face_guard", Tile.STEEL, 0, -1.4F, -2.65F, 0.71F, 4.16F, 0.63F, -0.15F, 0, 0);
        box(rig.body, "heart_plate", Tile.STEEL, 0, 1.58F, -2.57F, 3.35F, 3.35F, 0.85F, 0, 0, Mth.PI / 4);
        box(rig.body, "sapphire", Tile.ENERGY, 0, 1.58F, -3.07F, 1.81F, 1.81F, 0.48F, 0, 0, Mth.PI / 4);
        box(rig.head, "crest", Tile.STEEL, 0, -4.51F, 0.36F, 1.05F, 3.15F, 3.4F, -0.29F, 0, 0);
        for (int side : new int[]{-1, 1}) {
            box(rig.head, "helm_fin_" + side, Tile.STEEL, side * 2.08F, -4.35F, -0.14F, 1.08F, 2.85F, 3.2F,
                    -0.12F, 0, side * 0.33F);
            box(rig.head, "horn_" + side, Tile.ARMOR, side * 2.91F, -5.66F, 0, 1.36F, 3.32F, 1.54F,
                    -0.12F, 0, side * 0.47F);
            crystal(rig.head, "ice_horn_" + side, side * 3.59F, -6.91F, 0.26F, 0.98F, 2.43F, -0.31F, side * -0.37F);
            PartDefinition cloak = joint(rig.body, "cloak_" + side, side * 1.86F, 0.35F, 2.1F, 0.27F, side * 0.2F, -side * 0.21F);
            box(cloak, "train", Tile.CLOTH, 0, 6.5F, 0, 4.1F, 12.9F, 0.61F);
            box(cloak, "winter_trim", Tile.STEEL, side * 1.77F, 6.86F, 0, 0.43F, 13.68F, 0.75F);
            PartDefinition arm = rig.arm(side);
            box(arm, "wing", Tile.ARMOR, side * 1.69F, 0.35F, -0.15F, 4.3F, 1.06F, 4.1F, 0.1F, 0, side * -0.44F);
            box(arm, "wing_edge", Tile.STEEL, side * 1.68F, 0.83F, -0.18F, 4.32F, 0.52F, 4.21F, 0.1F, 0, side * -0.44F);
            for (int i = 0; i < 3; i++) {
                box(arm, "ermine_" + i, Tile.STEEL, side * (i * 1.02F - 0.82F), -0.35F + i * 0.32F,
                        -2.17F, 1.16F, 1.95F, 0.85F, -0.25F, 0, side * 0.48F);
            }
            box(arm, "fur_mantle", Tile.STEEL, side * 0.45F, -0.24F, 0, 4.55F, 1.85F, 4.65F, 0.02F, 0, side * 0.33F);
            box(arm, "pauldron_layer", Tile.TRIM, side * 0.38F, 1.1F, 0.0F, 3.75F, 1.55F, 3.9F, -0.12F, 0, side * 0.24F);
            box(arm, "arm", Tile.JOINT, side * 0.18F, 3.1F, 0, 2.6F, 5.4F, 3.0F);
            box(arm, "silver_bracer", Tile.STEEL, side * 0.24F, 6.22F, -0.18F, 2.85F, 3.1F, 3.23F, -0.13F, 0, 0);
            box(rig.body, "hip_panel_" + side, Tile.CLOTH, side * 2.44F, 9.1F, 1.15F, 2.8F, 6.95F, 0.82F,
                    0.14F, side * 0.2F, side * 0.27F);
            PartDefinition leg = rig.leg(side);
            leg(leg, 9.4F, 2.48F, Tile.JOINT, Tile.STEEL);
            box(leg, "silver_greave", Tile.STEEL, 0, 6.63F, -1.16F, 2.55F, 4.4F, 1.25F, 0.10F, 0, 0);
        }
        PartDefinition glaive = joint(rig.leftArm, "glaive", 1.38F, 6.15F, -2.08F, -0.10F, 0, 0.28F);
        box(glaive, "grip", Tile.ARMOR, -0.54F, 0, 0.31F, 1.95F, 1.84F, 1.83F);
        for (int side : new int[]{-1, 1}) {
            box(glaive, "wing_" + side, Tile.STEEL, side * 1.24F, -8.81F, 0, 2.91F, 0.75F, 1.27F, 0, 0, side * -0.69F);
        }
        box(glaive, "rune", Tile.LIGHT, 0, -8.41F, -0.82F, 0.94F, 0.94F, 0.42F, 0, 0, Mth.PI / 4);
        box(glaive, "haft", Tile.JOINT, 0, -0.94F, 0, 0.92F, 16.7F, 0.92F);
        box(glaive, "tip_socket", Tile.STEEL, 0, -8.55F, 0, 1.68F, 1.85F, 1.25F);
        PartDefinition blade = joint(glaive, "upper_blade", 0, -9.4F, 0, -0.12F, 0.21F, 0.29F);
        box(blade, "ice_spine", Tile.ENERGY, 0, -2.35F, 0, 2.65F, 5.2F, 0.85F);
        box(blade, "sharpened_edge", Tile.STEEL, -0.9F, -3.17F, -0.21F, 1.55F, 4.6F, 0.52F, 0, 0, 0.14F);
        box(blade, "ice_point", Tile.ENERGY, -0.43F, -5.65F, 0, 1.18F, 2.42F, 0.57F, 0, 0, -0.28F);
        box(blade, "ice_hook", Tile.ENERGY, 1.26F, -1.03F, 0, 1.05F, 2.55F, 0.68F, 0, 0, 0.51F);
        box(glaive, "heel_socket", Tile.TRIM, 0, 6.58F, 0, 1.4F, 1.78F, 1.3F);
        crystal(glaive, "lower_ice_blade", 0, 7.18F, 0, 1.52F, 2.66F, Mth.PI, -0.20F);
    }

    private static void forge(PartDefinition root) {
        Rig rig = rig(root, 6.55F, 7.85F, 2.65F, 16.1F, 9.4F);
        box(rig.body, "furnace_housing", Tile.CHEST, 0, 3.3F, 0, 9.6F, 7.1F, 6.1F);
        box(rig.body, "furnace_inset", Tile.VENT, 0, 4.1F, -3.15F, 3.85F, 3.95F, 0.62F);
        box(rig.body, "firebox_frame", Tile.STEEL, 0, 1.87F, -3.38F, 5.0F, 0.95F, 0.8F);
        box(rig.body, "firebox_bottom", Tile.TRIM, 0, 6.18F, -3.38F, 5.0F, 0.8F, 0.8F);
        box(rig.body, "iron_belt", Tile.JOINT, 0, 7.5F, 0.1F, 8.35F, 2.2F, 5.2F);
        box(rig.body, "belt_latch", Tile.STEEL, 0, 7.4F, -2.95F, 2.15F, 2.5F, 0.85F);
        box(rig.head, "kiln_helmet", Tile.HEAD, 0, -1.45F, -0.8F, 6.05F, 4.65F, 5.3F);
        box(rig.head, "visor_arch", Tile.JOINT, 0, -3.0F, -3.26F, 6.45F, 1.25F, 1.08F);
        visor(rig.head, -1.73F, -3.54F, 5.84F);
        for (int i = -1; i <= 1; i++) {
            box(rig.body, "grate_" + i, Tile.JOINT, i * 1.13F, 4.0F, -3.58F, 0.31F, 3.76F, 0.46F);
            box(rig.head, "respirator_" + i, Tile.STEEL, i * 0.91F, -0.05F, -3.51F, 0.55F, 1.64F, 0.55F);
        }
        flue(rig.head, "main_flue", -0.2F, -3.6F, 1.10F, 5.5F);
        flue(rig.head, "secondary_flue", 2.13F, -3.25F, 1.44F, 3.15F);
        flue(rig.body, "rear_flue", -3.78F, 0.26F, 2.35F, 6.1F);
        for (int side : new int[]{-1, 1}) {
            PartDefinition arm = rig.arm(side);
            box(arm, "shoulder_furnace", Tile.VENT, side * 0.55F, 0.72F, 0.1F, 5.4F, 4.65F, 5.35F);
            box(arm, "shoulder_top", Tile.STEEL, side * 0.55F, -1.5F, 0.08F, 5.78F, 1.15F, 5.75F);
            box(arm, "kiln_roof", Tile.ARMOR, side * 0.55F, -2.29F, 0.05F, 4.73F, 0.83F, 4.79F);
            box(arm, "kiln_cap", Tile.JOINT, side * 0.55F, -2.82F, 0.05F, 3.57F, 0.73F, 3.6F);
            box(arm, "side_rib", Tile.JOINT, side * 3.18F, 0.72F, 0.08F, 0.51F, 3.67F, 0.6F);
            box(arm, "piston", Tile.STEEL, side * 2.81F, 5.15F, 0.12F, 0.82F, 4.53F, 1.67F, 0, 0, side * -0.11F);
            box(arm, "hammer_band", Tile.STEEL, side * 0.75F, 6.81F, -0.11F, 5.12F, 1.02F, 5.29F);
            box(rig.body, "brace_" + side, Tile.STEEL, side * 3.19F, 2.26F, -3.21F, 1.03F, 4.24F, 0.86F,
                    0, 0, side * 0.61F);
            for (int i = 0; i < 3; i++) {
                box(arm, "finger_" + i, Tile.JOINT, side * 0.78F + (i - 1) * 1.5F, 10.52F, -2.98F,
                        1.22F, 2.85F, 1.51F, -0.13F, 0, 0);
                box(arm, "finger_seam_" + i, Tile.LIGHT, side * 0.78F + (i - 1) * 1.5F, 10.29F, -3.76F,
                        1.18F, 0.34F, 0.31F, -0.13F, 0, 0);
            }
            box(arm, "shoulder_foot", Tile.STEEL, side * 0.55F, 2.83F, 0.08F, 5.6F, 1.00F, 5.65F);
            box(arm, "inner_vent_rib", Tile.JOINT, side * -0.75F, 0.82F, -2.63F, 0.46F, 3.45F, 0.38F);
            box(arm, "outer_vent_rib", Tile.JOINT, side * 1.95F, 0.82F, -2.65F, 0.46F, 3.45F, 0.38F);
            box(arm, "upper_arm", Tile.ARMOR, side * 0.75F, 5.0F, 0.1F, 3.55F, 5.55F, 4.25F);
            box(arm, "iron_gauntlet", Tile.ARMOR, side * 0.75F, 9.28F, -0.4F, 4.7F, 5.5F, 4.95F, -0.12F, 0, 0);
            box(arm, "gauntlet_ember_seam", Tile.VENT, side * 0.72F, 8.1F, -2.9F, 3.8F, 1.45F, 0.35F);
            PartDefinition leg = rig.leg(side);
            leg(leg, 7.9F, 4.3F, Tile.ARMOR, Tile.JOINT);
            box(leg, "knee_cap", Tile.STEEL, 0, 3.88F, -2.6F, 3.36F, 2.42F, 0.91F, 0.12F, 0, 0);
            box(leg, "knee_vent", Tile.LIGHT, 0, 3.88F, -3.07F, 2.56F, 0.48F, 0.25F);
            box(leg, "boot_vent", Tile.VENT, 0, 6.73F, -4.41F, 3.49F, 0.44F, 0.32F);
        }
    }

    private static void eclipse(PartDefinition root) {
        Rig rig = rig(root, 5.65F, 6.8F, 2.2F, 14.0F, 6.95F);
        box(rig.body, "obsidian_cuirass", Tile.CHEST, 0, 2.7F, 0.16F, 8.1F, 6.45F, 5.15F);
        box(rig.body, "collar", Tile.STEEL, 0, 0.24F, 0.32F, 8.5F, 1.5F, 5.5F, 0.16F, 0, 0);
        box(rig.body, "belt", Tile.TRIM, 0, 6.36F, 0.1F, 6.55F, 1.4F, 4.8F);
        box(rig.body, "long_burgundy_tabard", Tile.CLOTH, 0, 11.3F, -2.40F, 5.05F, 11.9F, 0.62F, 0.035F, 0, 0);
        box(rig.body, "reliquary_rim", Tile.TRIM, 0, 3.15F, -2.78F, 3.35F, 3.35F, 0.78F, 0, 0, Mth.PI / 4);
        box(rig.body, "reliquary_crystal", Tile.ENERGY, 0, 3.15F, -3.36F, 2.35F, 2.35F, 0.84F, 0, 0, Mth.PI / 4);
        box(rig.body, "reliquary_facet", Tile.ENERGY, 0, 3.15F, -3.87F, 1.53F, 1.53F, 0.31F, 0, 0, Mth.PI / 4);
        box(rig.body, "chain_left", Tile.TRIM, 1.62F, 1.05F, -2.72F, 0.45F, 2.85F, 0.48F, 0, 0, 0.62F);
        box(rig.body, "chain_right", Tile.TRIM, -1.62F, 1.05F, -2.72F, 0.45F, 2.85F, 0.48F, 0, 0, -0.62F);
        box(rig.head, "void_helmet", Tile.HEAD, 0, -1.42F, -0.28F, 5.5F, 4.9F, 4.9F);
        box(rig.head, "crown_base", Tile.TRIM, 0, -3.9F, -0.18F, 6.25F, 1.42F, 5.32F);
        box(rig.head, "visor_brow", Tile.JOINT, 0, -2.45F, -2.82F, 5.63F, 0.73F, 0.61F);
        box(rig.head, "chin_guard", Tile.ARMOR, 0, 0.10F, -2.13F, 3.6F, 1.98F, 1.19F);
        visor(rig.head, -1.36F, -2.93F, 5.2F);
        box(rig.head, "mask_spine", Tile.ARMOR, 0, -0.81F, -3.27F, 0.69F, 3.85F, 0.61F, -0.08F, 0, 0);
        box(rig.head, "diadem", Tile.STEEL, 0, -4.06F, -3.08F, 1.82F, 1.82F, 0.48F, 0, 0, Mth.PI / 4);
        box(rig.head, "diadem_stone", Tile.ENERGY, 0, -4.06F, -3.37F, 1.18F, 1.18F, 0.51F, 0, 0, Mth.PI / 4);
        crystal(rig.body, "pendant", 0, 5.27F, -3.12F, 1.08F, 3.75F, Mth.PI, 0);
        PartDefinition orbit = joint(rig.body, "eclipse", 0, -2.35F, 3.93F, 0, 0, 0);
        for (int i = 0; i < 32; i++) {
            float angle = Mth.TWO_PI * i / 32;
            float x = 7.45F * Mth.cos(angle);
            float y = 7.45F * Mth.sin(angle);
            if (i % 4 == 0) {
                box(orbit, "satellite_" + i, Tile.ENERGY, x, y, 0, 1.21F, 1.21F, 1.21F, 0, 0, angle + Mth.PI / 4);
            } else {
                box(orbit, "arc_" + i, Tile.TRIM, x, y, 0, 0.64F, 1.54F, 0.68F, 0, 0, angle);
                box(orbit, "arc_light_" + i, Tile.LIGHT, x, y, -0.38F, 0.22F, 1.53F, 0.21F, 0, 0, angle);
            }
        }
        crystal(rig.head, "crown_front", 0, -4.25F, -1.73F, 1.20F, 4.35F, 0.01F, 0);
        crystal(rig.head, "crown_left_high", -1.12F, -4.33F, 0.26F, 1.40F, 6.75F, -0.10F, -0.08F);
        crystal(rig.head, "crown_right_high", 1.29F, -4.26F, 0.16F, 1.32F, 6.95F, -0.03F, 0.08F);
        crystal(rig.head, "crown_left", -2.52F, -4.2F, 0.19F, 1.14F, 4.45F, -0.08F, -0.22F);
        crystal(rig.head, "crown_right", 2.51F, -4.15F, 0.23F, 1.18F, 4.1F, -0.08F, 0.22F);
        for (int side : new int[]{-1, 1}) {
            PartDefinition arm = rig.arm(side);
            box(arm, "outer_pauldron", Tile.ARMOR, side * 0.75F, 0.34F, 0.14F, 5.5F, 2.7F, 5.65F, 0.10F, 0, side * -0.31F);
            box(arm, "silver_pauldron_rim", Tile.STEEL, side * 1.39F, 1.8F, -0.06F, 5.18F, 0.76F, 5.45F, 0.10F, 0, side * -0.48F);
            box(arm, "pauldron_fin", Tile.PANEL, side * 2.58F, -0.85F, 1.0F, 2.03F, 3.5F, 3.4F, 0.15F, 0, side * 0.53F);
            box(arm, "pauldron_blade", Tile.ARMOR, side * 2.77F, -1.48F, -0.18F, 1.52F, 5.34F, 2.97F,
                    0.16F, 0, side * 0.79F);
            box(arm, "pauldron_edge", Tile.STEEL, side * 2.81F, -1.45F, -1.82F, 0.56F, 5.22F, 0.47F,
                    0.16F, 0, side * 0.79F);
            box(arm, "royal_seal", Tile.ENERGY, side * 0.38F, 0.45F, -2.95F, 1.43F, 1.43F, 0.63F, 0, 0, Mth.PI / 4);
            box(arm, "vambrace", Tile.PANEL, side * 0.34F, 8.2F, -2.41F, 2.59F, 3.44F, 0.64F, 0.1F, 0, side * -0.18F);
            box(arm, "sigil", Tile.LIGHT, side * 0.34F, 8.16F, -2.82F, 1.1F, 1.1F, 0.29F, 0, 0, Mth.PI / 4);
            box(rig.body, "tabard_edge_" + side, Tile.TRIM, side * 2.27F, 11.35F, -2.64F, 0.37F, 12.06F, 0.58F,
                    0.035F, 0, 0);
            box(rig.body, "coat_" + side, Tile.CLOTH, side * 3.78F, 10.98F, -1.87F, 2.89F, 9.82F, 1.01F,
                    0.08F, side * -0.28F, side * -0.19F);
            box(arm, "upper_arm", Tile.CLOTH, side * 0.32F, 3.7F, 0.12F, 3.0F, 6.65F, 3.6F);
            box(arm, "gauntlet", Tile.ARMOR, side * 0.30F, 8.2F, -0.31F, 3.6F, 4.74F, 4.17F, 0.1F, 0, 0);
            box(arm, "gauntlet_rim", Tile.STEEL, side * 0.30F, 7.34F, -0.31F, 3.85F, 0.7F, 4.35F, 0.1F, 0, side * 0.2F);
            PartDefinition cape = joint(rig.body, "cape_" + side, side * 2.65F, 0.75F, 2.3F, 0.26F, side * 0.19F, -side * 0.19F);
            box(cape, "upper_velvet", Tile.CLOTH, side * 0.5F, 5.2F, 0, 4.65F, 10.2F, 1.14F);
            box(cape, "lower_velvet", Tile.CLOTH, side * 0.68F, 12.66F, 0.08F, 4.15F, 5.85F, 0.91F);
            box(cape, "outer_edge", Tile.PANEL, side * 2.67F, 8.75F, 0.12F, 0.83F, 16.0F, 1.05F);
            box(cape, "point", Tile.CLOTH, side * 1.23F, 16.25F, 0.15F, 2.23F, 3.65F, 0.59F, 0, 0, side * 0.10F);
            leg(rig.leg(side), 10.0F, 3.25F, Tile.ARMOR, Tile.STEEL);
        }
    }

    private static Rig rig(PartDefinition root, float shoulderX, float shoulderY, float hipX, float hipY, float headY) {
        return new Rig(
                joint(root, "body", 0, shoulderY, 0, 0, 0, 0),
                joint(root, "head", 0, headY, 0, 0, 0, 0),
                joint(root, "left_arm", shoulderX, shoulderY, 0, 0, 0, 0),
                joint(root, "right_arm", -shoulderX, shoulderY, 0, 0, 0, 0),
                joint(root, "left_leg", hipX, hipY, 0, 0, 0, 0),
                joint(root, "right_leg", -hipX, hipY, 0, 0, 0, 0));
    }

    private static void visor(PartDefinition head, float y, float z, float width) {
        box(head, "visor", Tile.JOINT, 0, y, z, width, 1.33F, 0.46F);
        for (int side : new int[]{-1, 1}) {
            box(head, "eye_" + side, Tile.LIGHT, side * width * 0.24F, y, z - 0.29F,
                    width * 0.30F, 0.46F, 0.18F, 0, 0, side * -0.21F);
            box(head, "brow_" + side, Tile.ARMOR, side * width * 0.26F, y - 0.56F, z - 0.31F,
                    width * 0.51F, 0.48F, 0.48F, 0, 0, side * -0.24F);
        }
    }

    private static void leg(PartDefinition parent, float length, float width, Tile material, Tile boot) {
        box(parent, "leg", material, 0, length * 0.46F, 0, width * 0.82F, length * 0.92F, width * 0.88F);
        box(parent, "knee_plate", material, 0, length * 0.49F, -width * 0.34F, width, length * 0.29F, width * 0.55F);
        box(parent, "boot", boot, 0, length - 0.95F, -width * 0.30F, width, 1.9F, width * 1.45F);
    }

    private static void flue(PartDefinition parent, String name, float x, float y, float z, float length) {
        PartDefinition pipe = joint(parent, name, x, y, z, 0, 0, 0);
        box(pipe, "vent", Tile.VENT, 0, -length / 2, 0, 1.72F, length, 1.8F);
        box(pipe, "collar", Tile.STEEL, 0, -length + 0.28F, 0, 2.12F, 0.85F, 2.18F);
        box(pipe, "foot", Tile.JOINT, 0, -0.28F, 0, 1.98F, 0.76F, 1.98F);
    }

    private static void crystal(PartDefinition parent, String name, float x, float y, float z,
                                float width, float height, float pitch, float tilt) {
        PartDefinition jewel = joint(parent, name, x, y, z, pitch, 0.42F, tilt);
        box(jewel, "prism", Tile.ENERGY, 0, -height * 0.34F, 0, width, height * 0.68F, width * 0.88F);
        box(jewel, "vein", Tile.LIGHT, -width * 0.49F, -height * 0.39F, -width * 0.12F,
                width * 0.11F, height * 0.54F, width * 0.36F);
        box(jewel, "bevel", Tile.ENERGY, 0, -height * 0.74F, 0, width * 0.78F, height * 0.18F, width * 0.68F);
        box(jewel, "facet", Tile.ENERGY, 0, -height * 0.87F, 0, width * 0.53F, height * 0.14F, width * 0.47F);
        box(jewel, "tip", Tile.STEEL, 0, -height * 0.96F, 0, width * 0.25F, height * 0.09F, width * 0.25F);
    }

    private static PartDefinition joint(PartDefinition parent, String name, float x, float y, float z, float pitch, float yaw, float roll) {
        return parent.addOrReplaceChild(name, CubeListBuilder.create(), PartPose.offsetAndRotation(x, y, z, pitch, yaw, roll));
    }

    private static void box(PartDefinition parent, String name, Tile tile, float x, float y, float z, float width, float height, float depth) {
        box(parent, name, tile, x, y, z, width, height, depth, 0, 0, 0);
    }

    private static void box(PartDefinition parent, String name, Tile tile, float x, float y, float z,
                            float width, float height, float depth, float pitch, float yaw, float roll) {
        // Deformation changes the mesh dimensions while keeping each material's UV rectangle fixed.
        var deformation = new CubeDeformation((width - tile.width) / 2, (height - tile.height) / 2, (depth - tile.depth) / 2);
        var cube = CubeListBuilder.create().texOffs(tile.u, tile.v).addBox(name,
                -tile.width / 2.0F, -tile.height / 2.0F, -tile.depth / 2.0F, tile.width, tile.height, tile.depth, deformation);
        parent.addOrReplaceChild(name, cube, PartPose.offsetAndRotation(x, y, z, pitch, yaw, roll));
    }

    private enum Tile {
        HEAD(0, 0, 5, 5, 3),
        CHEST(16, 0, 5, 5, 3),
        ARMOR(0, 8, 4, 3, 2),
        JOINT(12, 8, 4, 3, 2),
        TRIM(24, 8, 2, 3, 2),
        PANEL(0, 13, 6, 7, 2),
        CLOTH(16, 13, 5, 7, 3),
        STEEL(0, 23, 4, 4, 2),
        ENERGY(12, 23, 4, 4, 2),
        LIGHT(15, 25, 1, 1, 1),
        VENT(24, 23, 2, 5, 2);

        final int u;
        final int v;
        final int width;
        final int height;
        final int depth;

        Tile(int u, int v, int width, int height, int depth) {
            this.u = u;
            this.v = v;
            this.width = width;
            this.height = height;
            this.depth = depth;
        }
    }

    private record Rig(PartDefinition body, PartDefinition head, PartDefinition leftArm, PartDefinition rightArm,
                       PartDefinition leftLeg, PartDefinition rightLeg) {
        PartDefinition arm(int side) {
            return side > 0 ? leftArm : rightArm;
        }

        PartDefinition leg(int side) {
            return side > 0 ? leftLeg : rightLeg;
        }
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(ArenaBoss boss, float limbSwing, float limbAmount, float age, float yaw, float pitch) {
        for (ModelPart part : parts) {
            part.resetPose();
        }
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

        if (boss.deathTime > 0) {
            defeat(boss.kind(), Mth.clamp((boss.deathTime + age - boss.tickCount - 1) / 19, 0, 1));
            return;
        }
        float movement = boss.movementProgress(age);
        if (movement > 0) {
            maneuver(boss.kind(), movement, age);
            return;
        }

        float charge = (float) Mth.smoothstep(boss.chargeProgress(age));
        BossAttack cast = boss.animatedAttack();
        if (cast != null && signature(cast, boss.isCharging(), charge, boss.strikeProgress(age), age)) {
            return;
        }
        float swing = Mth.sin(Mth.sqrt(attackTime) * Mth.PI);
        float followThrough = Mth.sin(attackTime * Mth.TWO_PI);
        head.xRot += 0.12F * swing - charge * 0.07F;
        body.xRot = swing * 0.16F - charge * 0.1F;
        switch (boss.kind()) {
            case BULWARK -> {
                leftArm.xRot = -0.15F - charge * 0.63F;
                leftArm.yRot = 0.25F + charge * 0.43F;
                leftArm.getChild("tower_shield").xRot += charge * 0.67F;
                rightArm.xRot -= charge * 2.1F + swing * 1.36F;
                body.yRot += 0.27F * (charge - swing);
                rightArm.yRot -= 0.58F * followThrough;
            }
            case STALKER -> {
                body.xRot += 0.22F;
                body.yRot += followThrough * 0.52F;
                rightArm.zRot += swing * 0.68F;
                leftArm.zRot -= swing * 0.68F;
                rightArm.xRot -= 0.32F + charge * 1.41F + swing * 0.37F;
                leftArm.xRot -= 0.15F + charge * 1.04F + swing * 0.93F;
                leftArm.yRot += swing * 0.38F - charge * 0.85F;
                rightArm.yRot -= swing * 0.39F - charge * 0.85F;
            }
            case SUNKEEPER -> {
                head.getChild("sun_disk").zRot = age * 0.018F + charge * 0.77F + attackTime * Mth.HALF_PI;
                raiseArms(charge * 1.93F + swing * 1.31F, charge * 0.64F);
                leftArm.zRot -= swing * 0.88F;
                rightArm.zRot += swing * 0.88F;
            }
            case GLACIER -> {
                raiseArms(0.14F + charge * 2.46F + swing * 1.47F, 0.15F + charge * 0.26F);
                body.xRot += swing * 0.21F;
                body.y += 1.8F * swing;
                head.y += 1.6F * swing;
            }
            case WINTERBLADE -> {
                flutter("cloak_", age, charge);
                leftArm.xRot = -0.18F - charge * 1.12F - swing * 1.58F;
                leftArm.getChild("glaive").zRot += 0.12F + charge * 0.87F - swing * 0.93F;
                leftArm.yRot += followThrough * 0.79F;
                rightArm.xRot -= charge * 1.56F;
                body.yRot += (charge - swing) * 0.32F;
            }
            case FORGE_WARDEN -> {
                rightArm.xRot -= charge * 2.31F + swing * 1.48F;
                leftArm.xRot -= charge * 0.92F + swing * 1.27F;
                body.yRot += 0.3F * (swing - charge);
                rightArm.z -= swing * 3.5F;
                leftArm.z += followThrough * 1.36F;
            }
            case ECLIPSE_KING -> {
                flutter("cape_", age, charge);
                ModelPart halo = body.getChild("eclipse");
                halo.zRot = -age * 0.014F;
                halo.y += breath * 6 - charge * 1.3F;
                halo.zRot -= Mth.PI * 0.5F * attackTime;
                body.yRot += followThrough * 0.33F;
                raiseArms(0.2F + charge * 1.90F + swing * 1.26F, 0.12F + charge * 0.74F);
            }
        }
    }

    // Wind up, strike in the first third of the swing, then settle back into the walking pose.
    private boolean signature(BossAttack cast, boolean charging, float charge, float time, float age) {
        float ready = charging ? charge : 1 - (float) Mth.smoothstep(Math.min(1, time * 2.8F));
        float strike = Mth.sin(Mth.sqrt(time) * Mth.PI);
        float spin = (float) Mth.smoothstep(time) * Mth.TWO_PI;
        float pulse = Mth.sin(age * 0.55F) * ready;
        switch (cast) {
            case SHIELD_WAVE -> {
                // Keep the shield vertical as the elbow rises. Turn the entire stance into the bash.
                root.yRot = 0.48F * ready - 0.67F * strike;
                head.yRot -= root.yRot;
                leftArm.xRot = -1.05F * ready - 1.56F * strike;
                leftArm.getChild("tower_shield").xRot -= leftArm.xRot;
                leftArm.yRot = 0.83F * ready - 0.18F * strike;
                leftArm.z -= 3.2F * strike;
                rightArm.xRot += 0.78F * strike - 0.54F * ready;
                leftLeg.xRot = -0.48F * strike;
                rightLeg.xRot = 0.48F * strike;
                body.xRot = 0.33F * strike;
                body.y += ready;
                head.y += ready;
            }
            case SHIELD_DISC -> {
                root.yRot = -0.84F * ready + 0.72F * strike;
                head.yRot -= root.yRot;
                leftArm.xRot = -1.23F * ready - 1.6F * strike;
                leftArm.yRot = -0.98F * ready + 0.32F * strike;
                leftArm.getChild("tower_shield").zRot += 1.46F * ready + spin;
                rightArm.xRot -= 0.66F * ready;
                rightArm.zRot += 0.77F * strike;
                rightLeg.xRot = -0.35F * strike;
            }
            case TRIPLE_CUT -> {
                root.yRot = -0.46F * ready + spin;
                body.xRot = 0.41F * ready - 0.18F * strike;
                head.z -= 1.7F * ready;
                leftArm.xRot = -1.3F * ready - 0.63F * strike;
                rightArm.xRot = -1.62F * ready - 1.23F * strike;
                leftArm.yRot = 0.87F * ready - 1.32F * strike;
                rightArm.yRot = -0.87F * ready + 1.32F * strike;
                leftArm.getChild("wrist_blade").zRot += 0.71F * ready;
                rightArm.getChild("wrist_blade").zRot -= 0.71F * ready;
                leftLeg.xRot = -0.64F * strike;
                rightLeg.xRot = 0.72F * strike;
            }
            case SUNBURST -> {
                ModelPart disk = head.getChild("sun_disk");
                disk.y -= 2.5F * ready + 0.38F * pulse;
                disk.zRot = age * 0.018F + ready * (1.35F + 0.28F * Mth.sin(age * 0.21F)) + spin;
                root.y -= 3.1F * ready + 0.38F * pulse;
                head.xRot -= 0.36F * ready;
                raiseArms(2.5F * ready, -0.42F * ready);
                leftArm.zRot -= 1.52F * strike;
                rightArm.zRot += 1.52F * strike;
                leftLeg.xRot = -0.26F * ready;
                rightLeg.xRot = 0.26F * ready;
            }
            case ICE_RIFT -> {
                body.getChild("dorsal_spire").zRot += 0.4F * ready;
                body.getChild("rear_spire").zRot -= 0.4F * ready;
                body.xRot = -0.22F * ready + 0.52F * strike;
                rightArm.xRot = -2.94F * ready - 0.44F * strike;
                leftArm.xRot = -0.51F * ready + 0.48F * strike;
                root.yRot = -0.49F * ready + 0.41F * strike;
                rightArm.y += 3.18F * strike;
                rightArm.z -= 3.5F * strike;
                head.y += 2.46F * strike;
                head.z -= 1.71F * strike;
                leftLeg.xRot = -0.48F * ready;
            }
            case WINTER_WALTZ -> {
                root.yRot = 0.96F * ready - spin;
                head.yRot -= 0.83F * ready;
                flutter("cloak_", age, ready + strike * 2);
                leftArm.xRot = -1.25F * ready - 1.46F * strike;
                leftArm.yRot = -1.28F * ready + 1.31F * strike;
                leftArm.getChild("glaive").zRot += 1.24F * ready + spin;
                rightArm.zRot += 1.44F * strike;
                rightArm.xRot = -0.95F * ready;
                rightLeg.xRot = 0.86F * strike;
                leftLeg.xRot = -0.42F * ready;
            }
            case ERUPTION -> {
                float pump = Mth.sin(age * 1.24F) * ready;
                head.getChild("main_flue").y -= ready + pump * 0.48F;
                body.getChild("rear_flue").y -= ready - pump * 0.61F;
                leftArm.getChild("piston").y += pump;
                rightArm.getChild("piston").y -= pump;
                body.xRot = -0.29F * ready + 0.47F * strike;
                raiseArms(2.6F * ready + 0.34F * strike, ready * 0.87F);
                leftArm.y += 2.94F * strike;
                rightArm.y += 2.94F * strike;
                head.y += 2.5F * strike;
                leftArm.z -= strike * 2.7F;
                rightArm.z -= strike * 2.7F;
            }
            case VOID_STAR, SINGULARITY -> {
                boolean collapse = cast == BossAttack.SINGULARITY;
                flutter("cape_", age, ready * 2 + strike);
                ModelPart halo = body.getChild("eclipse");
                halo.zRot = -age * 0.014F - spin - ready * Mth.PI;
                halo.y -= 2.48F * ready;
                root.y -= (collapse ? 4.2F : 2.7F) * ready + 0.45F * pulse;
                head.xRot += (collapse ? 0.46F : -0.33F) * ready;
                if (collapse) {
                    raiseArms(1.43F * (ready + strike), 1.44F * ready - 0.62F * strike);
                    body.xRot += 0.38F * strike;
                } else {
                    rightArm.xRot = -2.86F * ready - 1.45F * strike;
                    leftArm.zRot -= 1.24F * ready;
                    leftArm.xRot = -1.53F * strike;
                    body.yRot = 0.37F * ready - 0.52F * strike;
                }
            }
            default -> {
                return false;
            }
        }
        return true;
    }

    private void maneuver(BossKind kind, float progress, float age) {
        float pose = Mth.sin(progress * Mth.PI);
        float turn = Mth.sin(progress * Mth.TWO_PI);
        switch (kind) {
            case BULWARK -> {
                leftArm.xRot = -0.93F * pose;
                leftArm.yRot = 0.73F * pose;
                leftArm.getChild("tower_shield").xRot += 0.8F * pose;
                rightArm.xRot = pose * 0.92F;
                body.xRot = 0.36F * pose;
                head.y += pose;
            }
            case STALKER -> {
                body.yRot = turn * 0.74F;
                body.xRot = pose * 0.48F;
                leftArm.zRot -= pose * 0.84F;
                rightArm.zRot += pose * 0.84F;
                leftArm.xRot = pose * 0.96F;
                rightArm.xRot = -pose * 0.9F;
                head.z -= pose * 2.3F;
            }
            case SUNKEEPER -> {
                head.getChild("sun_disk").zRot = age * 0.018F + progress * Mth.TWO_PI;
                raiseArms(pose * 1.7F, pose * 1.18F);
                leftLeg.xRot = -0.32F * pose;
                rightLeg.xRot = 0.32F * pose;
            }
            case GLACIER -> {
                raiseArms(pose * 2.66F, 0.46F);
                head.xRot -= 0.39F * pose;
                leftLeg.xRot = -0.83F * pose;
                rightLeg.xRot = 0.72F * pose;
            }
            case WINTERBLADE -> {
                flutter("cloak_", age, pose * 2);
                body.yRot = 0.69F * pose;
                leftArm.xRot = -1.43F * pose;
                leftArm.getChild("glaive").zRot += 1.07F * pose;
                rightArm.xRot = 1.09F * pose;
                leftLeg.xRot = -0.52F * pose;
                rightLeg.xRot = 0.98F * pose;
            }
            case FORGE_WARDEN -> {
                body.xRot = 0.41F * pose;
                leftArm.xRot = rightArm.xRot = pose * 1.1F;
                leftArm.zRot -= 0.42F * pose;
                rightArm.zRot += 0.42F * pose;
                leftLeg.xRot = rightLeg.xRot = 0.58F * pose;
            }
            case ECLIPSE_KING -> {
                flutter("cape_", age, pose * 2);
                body.getChild("eclipse").zRot = -age * 0.014F - progress * Mth.TWO_PI;
                raiseArms(1.32F * pose, -0.68F * pose);
                head.xRot += pose * 0.44F;
            }
        }
    }

    private void defeat(BossKind kind, float progress) {
        float fall = (float) Mth.smoothstep(progress);
        float burst = Mth.clamp((progress - 0.4F) / 0.6F, 0, 1);
        head.xRot = 0.64F * fall;
        switch (kind) {
            case BULWARK -> {
                leftArm.zRot -= fall * 1.3F;
                leftArm.getChild("tower_shield").zRot += fall * 2.4F;
                rightArm.xRot = -fall * 0.7F;
                head.y += 2.4F * fall;
            }
            case STALKER -> {
                leftArm.x += 9 * burst;
                rightArm.x -= 9 * burst;
                leftArm.zRot -= 2.8F * burst;
                rightArm.zRot += 2.8F * burst;
                head.y -= 5 * burst;
            }
            case SUNKEEPER -> {
                head.getChild("sun_disk").zRot = progress * Mth.TWO_PI;
                head.getChild("sun_disk").y -= 6 * fall;
                raiseArms(fall * 1.8F, fall * 1.1F);
            }
            case GLACIER -> {
                body.x += Mth.sin(progress * 57) * fall;
                head.y += 6 * burst;
                leftArm.x += 6 * burst;
                rightArm.x -= 6 * burst;
                leftArm.y += 8 * burst;
                rightArm.y += 8 * burst;
                body.getChild("dorsal_spire").zRot += 1.8F * burst;
                body.getChild("rear_spire").zRot -= 1.6F * burst;
            }
            case WINTERBLADE -> {
                flutter("cloak_", progress * 42, fall);
                leftArm.getChild("glaive").zRot += fall * 1.48F;
                leftLeg.xRot = -1.32F * fall;
                rightLeg.xRot = 1.24F * fall;
                rightArm.xRot = -1.14F * fall;
            }
            case FORGE_WARDEN -> {
                body.zRot = Mth.sin(progress * 60) * 0.16F;
                head.y += fall * 4;
                raiseArms(burst * 2.2F, burst * 1.25F);
            }
            case ECLIPSE_KING -> {
                body.getChild("eclipse").zRot = -fall * Mth.TWO_PI;
                head.y -= fall * 4;
                raiseArms(fall * 2.26F, 0.8F);
                flutter("cape_", progress * 64, fall);
            }
        }
    }

    private void raiseArms(float lift, float spread) {
        leftArm.xRot -= lift;
        rightArm.xRot -= lift;
        leftArm.yRot -= spread;
        rightArm.yRot += spread;
    }

    private void flutter(String name, float age, float charge) {
        body.getChild(name + "1").xRot += 0.09F * Mth.sin(age * 0.13F) + charge * 0.27F;
        body.getChild(name + "-1").xRot += 0.09F * Mth.sin(age * 0.13F + 1.2F) + charge * 0.27F;
    }
}
