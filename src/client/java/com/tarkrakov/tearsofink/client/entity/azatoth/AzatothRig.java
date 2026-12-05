package com.tarkrakov.tearsofink.client.entity.azatoth;

import com.tarkrakov.tearsofink.entity.azatoth.AzatothPose;
import net.minecraft.client.model.geom.ModelPart;

import java.util.HashMap;
import java.util.Map;

/** Binds sampled poses to the authored model, with direct access to the detachable staff. */
public final class AzatothRig {
    private final Map<String, ModelPart> joints = new HashMap<>();
    private final ModelPart root;

    public AzatothRig(ModelPart root) {
        this.root = root;
        for (String name : AzatothPose.bones()) joint(name);
    }

    public ModelPart root() { return root; }
    public ModelPart staff() { return joints.get("staff"); }

    public void apply(AzatothPose pose) {
        joints.forEach((name, part) -> {
            part.setPos(pose.component(name, 0), pose.component(name, 1), pose.component(name, 2));
            part.setRotation(pose.component(name, 3), pose.component(name, 4), pose.component(name, 5));
            part.xScale = pose.component(name, 6);
            part.yScale = pose.component(name, 7);
            part.zScale = pose.component(name, 8);
        });
    }

    private ModelPart joint(String name) {
        ModelPart found = joints.get(name);
        if (found != null) return found;
        String parent = AzatothPose.parent(name);
        ModelPart part = (parent.isEmpty() ? root : joint(parent)).getChild(name);
        joints.put(name, part);
        return part;
    }
}
