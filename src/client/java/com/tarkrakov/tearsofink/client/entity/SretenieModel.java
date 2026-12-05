package com.tarkrakov.tearsofink.client.entity;

import com.tarkrakov.tearsofink.TearsOfInk;
import com.tarkrakov.tearsofink.entity.SretenieClip;
import com.tarkrakov.tearsofink.entity.SretenieEntity;
import net.minecraft.client.animation.AnimationDefinition;
import net.minecraft.client.animation.KeyframeAnimations;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

import java.util.List;

public final class SretenieModel extends HierarchicalModel<SretenieEntity> {
    static final ModelLayerLocation LAYER = new ModelLayerLocation(TearsOfInk.id("sretenie"), "main");
    private final ModelPart root;
    private final List<ModelPart> parts;
    private final PartPose[] previous;
    private final Vector3f scratch = new Vector3f();

    SretenieModel(ModelPart root) {
        this.root = root;
        parts = root.getAllParts().toList();
        previous = new PartPose[parts.size()];
    }

    @Override public ModelPart root() { return root; }

    @Override
    public void setupAnim(SretenieEntity mob, float limb, float stride, float age, float yaw, float pitch) {
        float elapsed = Math.max(0, mob.level().getGameTime() - mob.clipStart() + Mth.clamp(age - mob.tickCount, 0, 1));
        float mix = Mth.clamp(elapsed / 5, 0, 1);
        if (mix < 1) {
            apply(mob.previousClip(), mob.previousTicks());
            for (int i = 0; i < parts.size(); i++) previous[i] = parts.get(i).storePose();
        }
        apply(mob.clip(), elapsed);
        if (mix < 1) {
            mix = mix * mix * (3 - 2 * mix);
            for (int i = 0; i < parts.size(); i++) {
                ModelPart part = parts.get(i);
                PartPose old = previous[i];
                part.setPos(Mth.lerp(mix, old.x, part.x), Mth.lerp(mix, old.y, part.y), Mth.lerp(mix, old.z, part.z));
                part.setRotation(angle(mix, old.xRot, part.xRot), angle(mix, old.yRot, part.yRot), angle(mix, old.zRot, part.zRot));
            }
        }
    }

    private void apply(SretenieClip clip, float elapsed) {
        parts.forEach(ModelPart::resetPose);
        AnimationDefinition animation = switch (clip) {
            case IDLE -> SretenieAnimations.IDLE;
            case WALK -> SretenieAnimations.WALK;
            case COMBAT_WALK -> SretenieAnimations.COMBAT_WALK;
            case NOTICE -> SretenieAnimations.NOTICE;
            case SIT_DOWN -> SretenieAnimations.SIT_DOWN;
            case SEATED_IDLE -> SretenieAnimations.SEATED_IDLE;
            case OFFER -> SretenieAnimations.OFFER;
            case STAND_UP -> SretenieAnimations.STAND_UP;
            case HOWL -> SretenieAnimations.HOWL;
            case WARNING -> SretenieAnimations.WARNING;
            case SWEEP_LEFT -> SretenieAnimations.SWEEP_LEFT;
            case SWEEP_RIGHT -> SretenieAnimations.SWEEP_RIGHT;
            case HEAVY_SMASH -> SretenieAnimations.HEAVY_SMASH;
            case SCREAM -> SretenieAnimations.SCREAM;
            case HURT -> SretenieAnimations.HURT;
            case DEATH -> SretenieAnimations.DEATH;
        };
        float ticks = animation.looping() ? elapsed % clip.duration : Math.min(elapsed, clip.duration);
        KeyframeAnimations.animate(this, animation, (long) (ticks * 50), 1, scratch);
    }

    private static float angle(float mix, float from, float to) {
        return from + mix * Mth.wrapDegrees((to - from) * Mth.RAD_TO_DEG) * Mth.DEG_TO_RAD;
    }
}
