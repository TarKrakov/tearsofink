package com.tarkrakov.tearsofink.client.entity.berengar;

import com.tarkrakov.tearsofink.entity.berengar.BerengarPose;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;

public final class BerengarModel {
    private record Joint(String name, ModelPart part) {}

    private final ModelPart root;
    private final List<Joint> joints = new ArrayList<>();
    private final ModelPart rightSword;
    private final ModelPart leftSword;

    public BerengarModel(ModelPart root) {
        this.root = root;
        ModelPart main = root.getChild("main");
        joints.add(new Joint("main", main));
        collect(main, "head_with_neck", "head");
        collect(main, "body_main", "body_1");
        ModelPart body = main.getChild("body_main");
        add(body, "body_3");
        add(body, "body_2");
        for (String side : List.of("r", "l")) {
            ModelPart leg = add(main, "leg_" + side);
            add(leg, "leg_" + side + "_1");
            add(leg, "leg_" + side + "_2");
            ModelPart arm = add(main, "hand_" + side);
            add(arm, "hand_" + side + "_1");
            ModelPart wrist = add(arm, "hand_" + side + "_2");
            add(wrist, side + "_sword");
        }
        rightSword = main.getChild("hand_r").getChild("hand_r_2").getChild("r_sword");
        leftSword = main.getChild("hand_l").getChild("hand_l_2").getChild("l_sword");
    }

    static LayerDefinition layer() {
        return BerengarGeometry.createBodyLayer();
    }

    public ModelPart root() {
        return root;
    }

    public void apply(BerengarPose pose, boolean swordsReleased) {
        for (Joint joint : joints) {
            BerengarPose.Part target = pose.part(joint.name);
            ModelPart part = joint.part;
            part.setPos(target.x(), target.y(), target.z());
            part.setRotation(target.pitch(), target.yaw(), target.roll());
            part.xScale = target.scaleX();
            part.yScale = target.scaleY();
            part.zScale = target.scaleZ();
        }
        rightSword.visible = !swordsReleased;
        leftSword.visible = !swordsReleased;
    }

    void renderSword(boolean left, com.mojang.blaze3d.vertex.PoseStack stack,
                     com.mojang.blaze3d.vertex.VertexConsumer vertices, int light) {
        ModelPart blade = left ? leftSword : rightSword;
        blade.visible = true;
        blade.setPos(0, 0, 0);
        blade.setRotation(0, 0, 0);
        blade.xScale = blade.yScale = blade.zScale = 1;
        blade.render(stack, vertices, light, net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY);
        blade.visible = false;
    }

    private ModelPart add(ModelPart parent, String name) {
        ModelPart part = parent.getChild(name);
        joints.add(new Joint(name, part));
        return part;
    }

    private void collect(ModelPart parent, String child, String grandchild) {
        add(add(parent, child), grandchild);
    }
}
