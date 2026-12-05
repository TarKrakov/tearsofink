package com.tarkrakov.tearsofink.client.entity;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** Generated from blockbench/sretenie.bbmodel by tools/sretenie/build_art.py. */
final class SretenieGeometry {
    static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition bone_body = mesh.getRoot().addOrReplaceChild("body",
                CubeListBuilder.create(), PartPose.offsetAndRotation(0f, 24f, 0f, 0f, 0f, 0f));
        PartDefinition bone_hips = bone_body.addOrReplaceChild("hips",
                CubeListBuilder.create(), PartPose.offsetAndRotation(0f, -23f, 1f, 0f, 0f, 0f));
        bone_hips.addOrReplaceChild("bound_pelvis", CubeListBuilder.create().texOffs(39, 98)
                .addBox(-10f, -5f, -7f, 20f, 10f, 14f),
                PartPose.offsetAndRotation(-0f, -1f, 0f, 0f, 0f, 0f));
        PartDefinition bone_torso = bone_hips.addOrReplaceChild("torso",
                CubeListBuilder.create(), PartPose.offsetAndRotation(0f, -6f, 0f, 0f, 0f, 0f));
        bone_torso.addOrReplaceChild("gathered_mantle", CubeListBuilder.create().texOffs(1, 1)
                .addBox(-12f, -10f, -8f, 24f, 20f, 16f),
                PartPose.offsetAndRotation(-0f, -11f, 0f, -0.069813f, 0f, -0.05236f));
        bone_torso.addOrReplaceChild("spine_under_cloth", CubeListBuilder.create().texOffs(131, 39)
                .addBox(-9f, -9.5f, -3.5f, 18f, 19f, 7f),
                PartPose.offsetAndRotation(-0f, -13.5f, 8.5f, 0.20944f, 0f, -0.139626f));
        bone_torso.addOrReplaceChild("overlapping_lapel", CubeListBuilder.create().texOffs(177, 1)
                .addBox(-5f, -12f, -2.5f, 10f, 24f, 5f),
                PartPose.offsetAndRotation(7f, -9f, -8.5f, -0.069813f, 0.087266f, -0.20944f));
        bone_torso.addOrReplaceChild("torn_lapel", CubeListBuilder.create().texOffs(183, 39)
                .addBox(-3.5f, -11f, -2f, 7f, 22f, 4f),
                PartPose.offsetAndRotation(-9.5f, -9f, -9f, -0.10472f, -0.122173f, 0.279253f));
        bone_torso.addOrReplaceChild("ink_held_in_the_tear", CubeListBuilder.create().texOffs(179, 70)
                .addBox(-6f, -10f, -2.5f, 12f, 20f, 5f),
                PartPose.offsetAndRotation(-2f, -8f, -7.5f, 0f, 0f, 0f));
        bone_torso.addOrReplaceChild("embedded_collarbone", CubeListBuilder.create().texOffs(201, 170)
                .addBox(-5.5f, -1.5f, -1.5f, 11f, 3f, 3f),
                PartPose.offsetAndRotation(-4.5f, -11.5f, -10.5f, 0f, 0f, 0.471239f));
        bone_torso.addOrReplaceChild("trapped_upper_arm", CubeListBuilder.create().texOffs(95, 149)
                .addBox(-2f, -6.5f, -2f, 4f, 13f, 4f),
                PartPose.offsetAndRotation(-6f, -4.5f, -9f, -0.034907f, 0f, -0.401426f));
        bone_torso.addOrReplaceChild("trapped_wrist", CubeListBuilder.create().texOffs(1, 186)
                .addBox(-5.5f, -1.5f, -1.5f, 11f, 3f, 3f),
                PartPose.offsetAndRotation(-1.5f, -2.5f, -12.5f, 0f, 0.174533f, -0.261799f));
        bone_torso.addOrReplaceChild("folded_fingers", CubeListBuilder.create().texOffs(31, 186)
                .addBox(-1.5f, -2f, -1f, 3f, 4f, 2f),
                PartPose.offsetAndRotation(3.5f, -3f, -13f, 0.20944f, 0f, -0.296706f));
        PartDefinition bone_hood = bone_torso.addOrReplaceChild("hood",
                CubeListBuilder.create(), PartPose.offsetAndRotation(1f, -20f, -3f, 0f, 0f, 0f));
        bone_hood.addOrReplaceChild("hood_shell", CubeListBuilder.create().texOffs(1, 39)
                .addBox(-10f, -6f, -8.5f, 20f, 12f, 17f),
                PartPose.offsetAndRotation(-0f, -6f, 3.5f, -0.087266f, 0f, -0.10472f));
        bone_hood.addOrReplaceChild("high_bent_crown", CubeListBuilder.create().texOffs(39, 125)
                .addBox(-8f, -4f, -6f, 16f, 8f, 12f),
                PartPose.offsetAndRotation(-0f, -11f, 9f, 0.314159f, 0.122173f, -0.226893f));
        bone_hood.addOrReplaceChild("pleat_over_the_crown", CubeListBuilder.create().texOffs(1, 170)
                .addBox(-4.5f, -2.5f, -4.5f, 9f, 5f, 9f),
                PartPose.offsetAndRotation(4.5f, -11.5f, 8.5f, 0.453786f, -0.069813f, -0.279253f));
        bone_hood.addOrReplaceChild("fold_at_the_nape", CubeListBuilder.create().texOffs(97, 125)
                .addBox(-5.5f, -6f, -4f, 11f, 12f, 8f),
                PartPose.offsetAndRotation(-1.5f, -3f, 11f, 0.383972f, 0.15708f, 0.034907f));
        bone_hood.addOrReplaceChild("cowl_above_eyes", CubeListBuilder.create().texOffs(113, 149)
                .addBox(-9.5f, -3f, -4.5f, 19f, 6f, 9f),
                PartPose.offsetAndRotation(-0.5f, -9f, -6.5f, -0.174533f, 0.087266f, -0.20944f));
        bone_hood.addOrReplaceChild("frayed_left_cowl", CubeListBuilder.create().texOffs(225, 98)
                .addBox(-2.5f, -6.5f, -4.5f, 5f, 13f, 9f),
                PartPose.offsetAndRotation(-8.5f, -3.5f, -4.5f, -0.139626f, 0.087266f, 0.139626f));
        bone_hood.addOrReplaceChild("low_hanging_cowl", CubeListBuilder.create().texOffs(109, 98)
                .addBox(-2.5f, -7.5f, -4.5f, 5f, 15f, 9f),
                PartPose.offsetAndRotation(7.5f, -2.5f, -5.5f, -0.05236f, -0.087266f, -0.191986f));
        bone_hood.addOrReplaceChild("sunken_face", CubeListBuilder.create().texOffs(171, 149)
                .addBox(-5.5f, -4.5f, -3f, 11f, 9f, 6f),
                PartPose.offsetAndRotation(-0.5f, -5.5f, -5f, -0.087266f, 0f, -0.122173f));
        PartDefinition bone_jaw = bone_hood.addOrReplaceChild("jaw",
                CubeListBuilder.create(), PartPose.offsetAndRotation(0f, -4f, -6f, 0f, 0f, 0f));
        bone_jaw.addOrReplaceChild("hanging_lower_face", CubeListBuilder.create().texOffs(67, 170)
                .addBox(-4f, -2.5f, -3f, 8f, 5f, 6f),
                PartPose.offsetAndRotation(-0f, 3.5f, 1f, -0.087266f, 0.139626f, -0.122173f));
        PartDefinition bone_captive = bone_torso.addOrReplaceChild("captive",
                CubeListBuilder.create(), PartPose.offsetAndRotation(-5f, -8f, -9f, 0f, 0f, 0f));
        bone_captive.addOrReplaceChild("second_face", CubeListBuilder.create().texOffs(207, 149)
                .addBox(-3.5f, -4f, -3f, 7f, 8f, 6f),
                PartPose.offsetAndRotation(-0.5f, -1f, -2f, -0.10472f, 0.418879f, 0.453786f));
        PartDefinition bone_sleeve_right = bone_torso.addOrReplaceChild("sleeve_right",
                CubeListBuilder.create(), PartPose.offsetAndRotation(12f, -16f, -1f, 0f, 0f, 0f));
        bone_sleeve_right.addOrReplaceChild("heavy_shoulder", CubeListBuilder.create().texOffs(1, 70)
                .addBox(-5f, -6f, -7f, 10f, 12f, 14f),
                PartPose.offsetAndRotation(-0f, -0f, 1f, 0f, 0f, -0.174533f));
        bone_sleeve_right.addOrReplaceChild("gathered_upper_sleeve", CubeListBuilder.create().texOffs(51, 70)
                .addBox(-4.5f, -7.5f, -5.5f, 9f, 15f, 11f),
                PartPose.offsetAndRotation(1.5f, 9.5f, -0.5f, 0.069813f, 0f, -0.122173f));
        PartDefinition bone_forearm_right = bone_sleeve_right.addOrReplaceChild("forearm_right",
                CubeListBuilder.create(), PartPose.offsetAndRotation(1f, 15f, -1f, 0f, 0f, 0f));
        bone_forearm_right.addOrReplaceChild("loose_cuff_of_giving_arm", CubeListBuilder.create().texOffs(139, 98)
                .addBox(-5f, -6.5f, -5.5f, 10f, 13f, 11f),
                PartPose.offsetAndRotation(1f, 3.5f, -1.5f, -0.034907f, 0f, -0.087266f));
        PartDefinition bone_palm = bone_forearm_right.addOrReplaceChild("palm",
                CubeListBuilder.create(), PartPose.offsetAndRotation(1f, 10f, -2f, 0f, 0f, 0f));
        bone_palm.addOrReplaceChild("broad_open_palm", CubeListBuilder.create().texOffs(97, 170)
                .addBox(-4f, -3.5f, -2f, 8f, 7f, 4f),
                PartPose.offsetAndRotation(-0f, 1.5f, -1f, 0f, 0.139626f, -0.05236f));
        PartDefinition bone_fingers = bone_palm.addOrReplaceChild("fingers",
                CubeListBuilder.create(), PartPose.offsetAndRotation(0f, 4f, -1f, 0f, 0f, 0f));
        bone_fingers.addOrReplaceChild("index", CubeListBuilder.create().texOffs(135, 170)
                .addBox(-1f, -3.5f, -1.5f, 2f, 7f, 3f),
                PartPose.offsetAndRotation(-3f, 2.5f, -0.5f, 0.10472f, 0f, 0.122173f));
        bone_fingers.addOrReplaceChild("middle", CubeListBuilder.create().texOffs(123, 170)
                .addBox(-1f, -4f, -1.5f, 2f, 8f, 3f),
                PartPose.offsetAndRotation(-1f, 3f, -0.5f, 0.05236f, 0f, 0.034907f));
        bone_fingers.addOrReplaceChild("ring", CubeListBuilder.create().texOffs(147, 170)
                .addBox(-1f, -3.5f, -1.5f, 2f, 7f, 3f),
                PartPose.offsetAndRotation(1f, 2.5f, -0.5f, -0.034907f, 0f, -0.069813f));
        bone_fingers.addOrReplaceChild("little", CubeListBuilder.create().texOffs(171, 170)
                .addBox(-1f, -2.5f, -1f, 2f, 5f, 2f),
                PartPose.offsetAndRotation(3f, 1.5f, -1f, -0.139626f, 0f, -0.15708f));
        PartDefinition bone_thumb = bone_palm.addOrReplaceChild("thumb",
                CubeListBuilder.create(), PartPose.offsetAndRotation(-3f, 1f, -2f, 0f, 0f, 0f));
        bone_thumb.addOrReplaceChild("opposed_thumb", CubeListBuilder.create().texOffs(159, 170)
                .addBox(-1f, -3f, -1.5f, 2f, 6f, 3f),
                PartPose.offsetAndRotation(-1f, 1f, -2.5f, 0.296706f, 0f, 0.453786f));
        PartDefinition bone_sleeve_left = bone_torso.addOrReplaceChild("sleeve_left",
                CubeListBuilder.create(), PartPose.offsetAndRotation(-12f, -17f, 0f, 0f, 0f, 0f));
        bone_sleeve_left.addOrReplaceChild("high_shoulder_bundle", CubeListBuilder.create().texOffs(77, 39)
                .addBox(-5.5f, -6.5f, -7.5f, 11f, 13f, 15f),
                PartPose.offsetAndRotation(-0.5f, 0.5f, 1.5f, -0.034907f, 0f, 0.226893f));
        bone_sleeve_left.addOrReplaceChild("binding_sleeve", CubeListBuilder.create().texOffs(183, 98)
                .addBox(-5f, -7f, -5f, 10f, 14f, 10f),
                PartPose.offsetAndRotation(-3f, 10f, -1f, -0.087266f, 0f, 0.122173f));
        PartDefinition bone_forearm_left = bone_sleeve_left.addOrReplaceChild("forearm_left",
                CubeListBuilder.create(), PartPose.offsetAndRotation(-2f, 14f, -1f, 0f, 0f, 0f));
        bone_forearm_left.addOrReplaceChild("clotted_wrist", CubeListBuilder.create().texOffs(1, 125)
                .addBox(-4.5f, -6.5f, -4.5f, 9f, 13f, 9f),
                PartPose.offsetAndRotation(-0.5f, 5.5f, -0.5f, 0.10472f, 0f, -0.15708f));
        bone_forearm_left.addOrReplaceChild("closed_hand", CubeListBuilder.create().texOffs(39, 170)
                .addBox(-3.5f, -3f, -3f, 7f, 6f, 6f),
                PartPose.offsetAndRotation(-0.5f, 12f, -3f, 0.191986f, 0f, 0.087266f));
        bone_forearm_left.addOrReplaceChild("folded_knuckles", CubeListBuilder.create().texOffs(181, 170)
                .addBox(-3f, -2f, -1.5f, 6f, 4f, 3f),
                PartPose.offsetAndRotation(1f, 13f, -6.5f, 0.296706f, 0f, -0.15708f));
        PartDefinition bone_hem_left = bone_hips.addOrReplaceChild("hem_left",
                CubeListBuilder.create(), PartPose.offsetAndRotation(-8f, -1f, 0f, 0f, 0f, 0f));
        bone_hem_left.addOrReplaceChild("outer_drape", CubeListBuilder.create().texOffs(129, 1)
                .addBox(-4f, -9f, -7.5f, 8f, 18f, 15f),
                PartPose.offsetAndRotation(-0f, 6f, -0.5f, 0f, 0f, 0.15708f));
        bone_hem_left.addOrReplaceChild("cut_front_corner", CubeListBuilder.create().texOffs(137, 125)
                .addBox(-3.5f, -8f, -2f, 7f, 16f, 4f),
                PartPose.offsetAndRotation(3.5f, 5f, -8f, -0.139626f, -0.10472f, 0.226893f));
        PartDefinition bone_hem_right = bone_hips.addOrReplaceChild("hem_right",
                CubeListBuilder.create(), PartPose.offsetAndRotation(8f, 0f, -1f, 0f, 0f, 0f));
        bone_hem_right.addOrReplaceChild("low_outer_drape", CubeListBuilder.create().texOffs(83, 1)
                .addBox(-4f, -10.5f, -7f, 8f, 21f, 14f),
                PartPose.offsetAndRotation(1f, 6.5f, 1f, 0.10472f, 0f, -0.139626f));
        bone_hem_right.addOrReplaceChild("ragged_overlap", CubeListBuilder.create().texOffs(93, 70)
                .addBox(-3f, -8.5f, -4.5f, 6f, 17f, 9f),
                PartPose.offsetAndRotation(-0f, 10.5f, 1.5f, 0.15708f, 0f, -0.191986f));
        PartDefinition bone_train = bone_hips.addOrReplaceChild("train",
                CubeListBuilder.create(), PartPose.offsetAndRotation(0f, -2f, 6f, 0f, 0f, 0f));
        bone_train.addOrReplaceChild("lower_back_drape", CubeListBuilder.create().texOffs(125, 70)
                .addBox(-9.5f, -9.5f, -3.5f, 19f, 19f, 7f),
                PartPose.offsetAndRotation(0.5f, 7.5f, 1.5f, 0.087266f, 0f, -0.069813f));
        bone_train.addOrReplaceChild("end_of_the_train", CubeListBuilder.create().texOffs(225, 125)
                .addBox(-5f, -7.5f, -2f, 10f, 15f, 4f),
                PartPose.offsetAndRotation(3f, 14.5f, 3f, 0.15708f, -0.087266f, -0.226893f));
        PartDefinition bone_thigh_right = bone_hips.addOrReplaceChild("thigh_right",
                CubeListBuilder.create(), PartPose.offsetAndRotation(5f, 0f, -1f, 0f, 0f, 0f));
        bone_thigh_right.addOrReplaceChild("right_thigh", CubeListBuilder.create().texOffs(215, 70)
                .addBox(-4.5f, -7.5f, -5f, 9f, 15f, 10f),
                PartPose.offsetAndRotation(0.5f, 5.5f, 0f, 0f, 0f, 0f));
        PartDefinition bone_shin_right = bone_thigh_right.addOrReplaceChild("shin_right",
                CubeListBuilder.create(), PartPose.offsetAndRotation(0f, 11f, 0f, 0f, 0f, 0f));
        bone_shin_right.addOrReplaceChild("right_shin", CubeListBuilder.create().texOffs(161, 125)
                .addBox(-3.5f, -6f, -4f, 7f, 12f, 8f),
                PartPose.offsetAndRotation(0.5f, 3f, 0f, 0f, 0f, 0f));
        bone_shin_right.addOrReplaceChild("right_toes", CubeListBuilder.create().texOffs(1, 149)
                .addBox(-4.5f, -2.5f, -7f, 9f, 5f, 14f),
                PartPose.offsetAndRotation(0.5f, 9.5f, -3f, 0f, 0f, 0f));
        PartDefinition bone_thigh_left = bone_hips.addOrReplaceChild("thigh_left",
                CubeListBuilder.create(), PartPose.offsetAndRotation(-5f, 0f, 0f, 0f, 0f, 0f));
        bone_thigh_left.addOrReplaceChild("left_thigh", CubeListBuilder.create().texOffs(1, 98)
                .addBox(-4f, -7.5f, -5f, 8f, 15f, 10f),
                PartPose.offsetAndRotation(-0f, 5.5f, 0f, 0f, 0f, 0f));
        PartDefinition bone_shin_left = bone_thigh_left.addOrReplaceChild("shin_left",
                CubeListBuilder.create(), PartPose.offsetAndRotation(0f, 11f, 0f, 0f, 0f, 0f));
        bone_shin_left.addOrReplaceChild("left_shin", CubeListBuilder.create().texOffs(193, 125)
                .addBox(-3.5f, -6f, -4f, 7f, 12f, 8f),
                PartPose.offsetAndRotation(-0.5f, 3f, -1f, 0f, 0f, 0f));
        bone_shin_left.addOrReplaceChild("left_toes", CubeListBuilder.create().texOffs(49, 149)
                .addBox(-4.5f, -2.5f, -6.5f, 9f, 5f, 13f),
                PartPose.offsetAndRotation(-0.5f, 9.5f, -2.5f, 0f, 0f, 0f));
        return LayerDefinition.create(mesh, 256, 256);
    }
}
