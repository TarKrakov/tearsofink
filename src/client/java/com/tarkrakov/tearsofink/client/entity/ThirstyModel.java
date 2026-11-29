package com.tarkrakov.tearsofink.client.entity;

import com.tarkrakov.tearsofink.TearsOfInk;
import com.tarkrakov.tearsofink.entity.ThirstyEntity;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.util.Mth;

import java.util.List;

public final class ThirstyModel extends HierarchicalModel<ThirstyEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(TearsOfInk.id("thirsty"), "main");
    private final ModelPart root;
    private final List<ModelPart> parts;
    private final ThirstyAnimation animation;
    private final PartPose[] previous;

    ThirstyModel(ModelPart root) {
        this.root = root;
        parts = root.getAllParts().toList();
        previous = new PartPose[parts.size()];
        animation = new ThirstyAnimation(this);
    }

    @Override public ModelPart root() { return root; }

    @Override public void setupAnim(ThirstyEntity mob, float limb, float amount, float age, float yaw, float pitch) {
        float partial = Mth.clamp(age - mob.tickCount, 0, 1);
        long now = mob.level().getGameTime();
        float elapsed = Math.max(0, now - mob.clipStart() + partial);
        float blend = Mth.clamp(elapsed / 2, 0, 1);
        if (blend < 1 && mob.previousStart() != 0) {
            pose(mob.previousClip(), Math.max(0, mob.clipStart() - mob.previousStart()));
            for (int i = 0; i < parts.size(); i++) previous[i] = parts.get(i).storePose();
        } else blend = 1;
        pose(mob.clip(), elapsed);
        if (blend == 1) return;
        for (int i = 0; i < parts.size(); i++) {
            ModelPart part = parts.get(i);
            PartPose from = previous[i];
            part.setPos(Mth.lerp(blend, from.x, part.x), Mth.lerp(blend, from.y, part.y), Mth.lerp(blend, from.z, part.z));
            part.setRotation(angle(blend, from.xRot, part.xRot), angle(blend, from.yRot, part.yRot),
                    angle(blend, from.zRot, part.zRot));
        }
    }

    private void pose(ThirstyEntity.Clip clip, float ticks) {
        parts.forEach(ModelPart::resetPose);
        float time = clip.ticks > 0 ? ticks / clip.ticks * clip.seconds : ticks / 20;
        animation.apply(clip, time);
    }

    private static float angle(float blend, float from, float to) {
        return from + blend * Mth.wrapDegrees((to - from) * Mth.RAD_TO_DEG) * Mth.DEG_TO_RAD;
    }
}
