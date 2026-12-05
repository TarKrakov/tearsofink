package com.tarkrakov.tearsofink.client.entity;

import net.minecraft.client.animation.AnimationChannel;
import net.minecraft.client.animation.AnimationDefinition;
import net.minecraft.client.animation.Keyframe;
import net.minecraft.client.animation.KeyframeAnimations;

/** Generated from blockbench/sretenie.bbmodel by tools/sretenie/build_art.py. */
final class SretenieAnimations {
    static final AnimationDefinition IDLE = idle();
    static final AnimationDefinition WALK = walk();
    static final AnimationDefinition COMBAT_WALK = combat_walk();
    static final AnimationDefinition NOTICE = notice();
    static final AnimationDefinition SIT_DOWN = sit_down();
    static final AnimationDefinition SEATED_IDLE = seated_idle();
    static final AnimationDefinition OFFER = offer();
    static final AnimationDefinition STAND_UP = stand_up();
    static final AnimationDefinition HOWL = howl();
    static final AnimationDefinition WARNING = warning();
    static final AnimationDefinition SWEEP_LEFT = sweep_left();
    static final AnimationDefinition SWEEP_RIGHT = sweep_right();
    static final AnimationDefinition HEAVY_SMASH = heavy_smash();
    static final AnimationDefinition SCREAM = scream();
    static final AnimationDefinition HURT = hurt();
    static final AnimationDefinition DEATH = death();

    private static AnimationDefinition idle() {
        return AnimationDefinition.Builder.withLength(5.2f).looping()
                .addAnimation("torso", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.25f, KeyframeAnimations.degreeVec(2f, -0f, -2f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2.65f, KeyframeAnimations.degreeVec(-2f, -1f, -1f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3.8f, KeyframeAnimations.degreeVec(-1f, 1f, 1f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(5.2f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("hood", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.25f, KeyframeAnimations.degreeVec(-3f, -1f, -3f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2.65f, KeyframeAnimations.degreeVec(2f, 4f, -4f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3.8f, KeyframeAnimations.degreeVec(2f, 3f, 1f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(5.2f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("sleeve_right", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.25f, KeyframeAnimations.degreeVec(-3f, -0f, -2f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2.65f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3.8f, KeyframeAnimations.degreeVec(3f, -0f, -1f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(5.2f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("palm", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.25f, KeyframeAnimations.degreeVec(-3f, -0f, 5f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2.65f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3.8f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(5.2f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("body", new AnimationChannel(AnimationChannel.Targets.POSITION,
                        new Keyframe(0f, KeyframeAnimations.posVec(-0f, 0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.25f, KeyframeAnimations.posVec(-0f, 0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2.65f, KeyframeAnimations.posVec(-0f, 0.5f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3.8f, KeyframeAnimations.posVec(-0f, 0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(5.2f, KeyframeAnimations.posVec(-0f, 0f, 0f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("captive", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.25f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2.65f, KeyframeAnimations.degreeVec(-3f, -2f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3.8f, KeyframeAnimations.degreeVec(-1f, -1f, -3f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(5.2f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("sleeve_left", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.25f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2.65f, KeyframeAnimations.degreeVec(2f, -0f, 1f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3.8f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(5.2f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("train", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.25f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2.65f, KeyframeAnimations.degreeVec(2f, -0f, 1f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3.8f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(5.2f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("jaw", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.25f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2.65f, KeyframeAnimations.degreeVec(4f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3.8f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(5.2f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR)))
                .build();
    }

    private static AnimationDefinition walk() {
        return AnimationDefinition.Builder.withLength(3.6f).looping()
                .addAnimation("body", new AnimationChannel(AnimationChannel.Targets.POSITION,
                        new Keyframe(0f, KeyframeAnimations.posVec(-0f, -0.17f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.65f, KeyframeAnimations.posVec(0.87f, -1.17f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.2f, KeyframeAnimations.posVec(0.61f, 0.13f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.8f, KeyframeAnimations.posVec(-0f, -0.17f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2.45f, KeyframeAnimations.posVec(-0.7f, -1.04f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3f, KeyframeAnimations.posVec(-0.61f, 0.22f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3.6f, KeyframeAnimations.posVec(-0f, -0.17f, 0f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("hips", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-0f, 5.22f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.65f, KeyframeAnimations.degreeVec(-0.87f, 3.48f, -3.48f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.2f, KeyframeAnimations.degreeVec(-0f, -0f, -1.74f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.8f, KeyframeAnimations.degreeVec(-0f, -5.22f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2.45f, KeyframeAnimations.degreeVec(-1.74f, -4.35f, 3.48f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3f, KeyframeAnimations.degreeVec(-0.87f, -0f, 1.74f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3.6f, KeyframeAnimations.degreeVec(-0f, 5.22f, 0f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("torso", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(3.48f, -6.09f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.65f, KeyframeAnimations.degreeVec(5.22f, -3.48f, 2.61f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.2f, KeyframeAnimations.degreeVec(3.48f, 1.74f, 1.74f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.8f, KeyframeAnimations.degreeVec(2.61f, 6.96f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2.45f, KeyframeAnimations.degreeVec(5.22f, 3.48f, -2.61f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3f, KeyframeAnimations.degreeVec(3.48f, -1.74f, -1.74f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3.6f, KeyframeAnimations.degreeVec(3.48f, -6.09f, 0f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("thigh_right", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-20.88f, -0f, -0.87f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.65f, KeyframeAnimations.degreeVec(-6.09f, -0f, -1.74f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.2f, KeyframeAnimations.degreeVec(11.31f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.8f, KeyframeAnimations.degreeVec(20.01f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2.45f, KeyframeAnimations.degreeVec(-6.96f, -0f, -1.74f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3f, KeyframeAnimations.degreeVec(-25.23f, -0f, -0.87f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3.6f, KeyframeAnimations.degreeVec(-20.88f, -0f, -0.87f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("shin_right", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(7.83f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.65f, KeyframeAnimations.degreeVec(8.7f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.2f, KeyframeAnimations.degreeVec(3.48f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.8f, KeyframeAnimations.degreeVec(-5.22f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2.45f, KeyframeAnimations.degreeVec(40.89f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3f, KeyframeAnimations.degreeVec(25.23f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3.6f, KeyframeAnimations.degreeVec(7.83f, -0f, 0f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("thigh_left", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(20.01f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.65f, KeyframeAnimations.degreeVec(-6.09f, -0f, 0.87f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.2f, KeyframeAnimations.degreeVec(-25.23f, -0f, 1.74f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.8f, KeyframeAnimations.degreeVec(-20.88f, -0f, 0.87f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2.45f, KeyframeAnimations.degreeVec(-6.96f, -0f, 0.87f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3f, KeyframeAnimations.degreeVec(11.31f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3.6f, KeyframeAnimations.degreeVec(20.01f, -0f, 0f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("shin_left", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-5.22f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.65f, KeyframeAnimations.degreeVec(40.89f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.2f, KeyframeAnimations.degreeVec(25.23f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.8f, KeyframeAnimations.degreeVec(7.83f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2.45f, KeyframeAnimations.degreeVec(8.7f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3f, KeyframeAnimations.degreeVec(3.48f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3.6f, KeyframeAnimations.degreeVec(-5.22f, -0f, 0f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("hood", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-1.74f, 2.61f, -4.35f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.65f, KeyframeAnimations.degreeVec(-2.61f, 0.87f, -4.35f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.2f, KeyframeAnimations.degreeVec(-0.87f, -0.87f, -1.74f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.8f, KeyframeAnimations.degreeVec(-1.74f, -2.61f, -3.48f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2.45f, KeyframeAnimations.degreeVec(-5.22f, -1.74f, -4.35f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3f, KeyframeAnimations.degreeVec(-3.48f, -0f, -5.22f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3.6f, KeyframeAnimations.degreeVec(-1.74f, 2.61f, -4.35f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("sleeve_right", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(14.79f, -0f, -2.61f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.65f, KeyframeAnimations.degreeVec(12.18f, -0f, -3.48f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.2f, KeyframeAnimations.degreeVec(3.48f, -0f, -3.48f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.8f, KeyframeAnimations.degreeVec(-11.31f, -0f, -4.35f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2.45f, KeyframeAnimations.degreeVec(-13.05f, -0f, -4.35f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3f, KeyframeAnimations.degreeVec(0.87f, -0f, -3.48f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3.6f, KeyframeAnimations.degreeVec(14.79f, -0f, -2.61f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("sleeve_left", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-10.44f, -0f, 2.61f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.65f, KeyframeAnimations.degreeVec(-13.05f, -0f, 3.48f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.2f, KeyframeAnimations.degreeVec(-4.35f, -0f, 5.22f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.8f, KeyframeAnimations.degreeVec(13.92f, -0f, 4.35f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2.45f, KeyframeAnimations.degreeVec(11.31f, -0f, 3.48f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3f, KeyframeAnimations.degreeVec(1.74f, -0f, 2.61f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3.6f, KeyframeAnimations.degreeVec(-10.44f, -0f, 2.61f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("forearm_right", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-10.44f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.65f, KeyframeAnimations.degreeVec(-13.05f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.2f, KeyframeAnimations.degreeVec(-6.09f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.8f, KeyframeAnimations.degreeVec(-2.61f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2.45f, KeyframeAnimations.degreeVec(-10.44f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3f, KeyframeAnimations.degreeVec(-13.92f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3.6f, KeyframeAnimations.degreeVec(-10.44f, -0f, 0f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("hem_right", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-14.79f, -0.87f, -5.22f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.65f, KeyframeAnimations.degreeVec(-13.92f, -0f, -5.22f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.2f, KeyframeAnimations.degreeVec(-4.35f, -0f, -2.61f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.8f, KeyframeAnimations.degreeVec(6.96f, -0f, -1.74f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2.45f, KeyframeAnimations.degreeVec(3.48f, -0f, -3.48f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3f, KeyframeAnimations.degreeVec(-15.66f, -0.87f, -6.09f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3.6f, KeyframeAnimations.degreeVec(-14.79f, -0.87f, -5.22f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("hem_left", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(6.09f, -0f, 1.74f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.65f, KeyframeAnimations.degreeVec(4.35f, -0.87f, 5.22f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.2f, KeyframeAnimations.degreeVec(-13.05f, -1.74f, 6.09f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.8f, KeyframeAnimations.degreeVec(-15.66f, -0.87f, 4.35f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2.45f, KeyframeAnimations.degreeVec(-13.92f, -0.87f, 3.48f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3f, KeyframeAnimations.degreeVec(-2.61f, -0f, 2.61f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3.6f, KeyframeAnimations.degreeVec(6.09f, -0f, 1.74f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("train", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(6.96f, 2.61f, 2.61f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.65f, KeyframeAnimations.degreeVec(8.7f, 4.35f, 1.74f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.2f, KeyframeAnimations.degreeVec(11.31f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.8f, KeyframeAnimations.degreeVec(7.83f, -1.74f, -1.74f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2.45f, KeyframeAnimations.degreeVec(8.7f, -4.35f, -3.48f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3f, KeyframeAnimations.degreeVec(9.57f, -0.87f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3.6f, KeyframeAnimations.degreeVec(6.96f, 2.61f, 2.61f), AnimationChannel.Interpolations.LINEAR)))
                .build();
    }

    private static AnimationDefinition combat_walk() {
        return AnimationDefinition.Builder.withLength(2.05f).looping()
                .addAnimation("body", new AnimationChannel(AnimationChannel.Targets.POSITION,
                        new Keyframe(0f, KeyframeAnimations.posVec(-0f, -0.24f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.35f, KeyframeAnimations.posVec(1.18f, -1.59f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.7f, KeyframeAnimations.posVec(0.83f, 0.18f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1f, KeyframeAnimations.posVec(-0f, -0.24f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.4f, KeyframeAnimations.posVec(-0.94f, -1.42f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.7f, KeyframeAnimations.posVec(-0.83f, 0.29f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2.05f, KeyframeAnimations.posVec(-0f, -0.24f, 0f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("hips", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-0f, 7.08f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.35f, KeyframeAnimations.degreeVec(-1.18f, 4.72f, -4.72f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.7f, KeyframeAnimations.degreeVec(-0f, -0f, -2.36f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1f, KeyframeAnimations.degreeVec(-0f, -7.08f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.4f, KeyframeAnimations.degreeVec(-2.36f, -5.9f, 4.72f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.7f, KeyframeAnimations.degreeVec(-1.18f, -0f, 2.36f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2.05f, KeyframeAnimations.degreeVec(-0f, 7.08f, 0f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("torso", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(4.72f, -8.26f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.35f, KeyframeAnimations.degreeVec(7.08f, -4.72f, 3.54f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.7f, KeyframeAnimations.degreeVec(4.72f, 2.36f, 2.36f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1f, KeyframeAnimations.degreeVec(3.54f, 9.44f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.4f, KeyframeAnimations.degreeVec(7.08f, 4.72f, -3.54f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.7f, KeyframeAnimations.degreeVec(4.72f, -2.36f, -2.36f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2.05f, KeyframeAnimations.degreeVec(4.72f, -8.26f, 0f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("thigh_right", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-28.32f, -0f, -1.18f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.35f, KeyframeAnimations.degreeVec(-8.26f, -0f, -2.36f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.7f, KeyframeAnimations.degreeVec(15.34f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1f, KeyframeAnimations.degreeVec(27.14f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.4f, KeyframeAnimations.degreeVec(-9.44f, -0f, -2.36f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.7f, KeyframeAnimations.degreeVec(-34.22f, -0f, -1.18f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2.05f, KeyframeAnimations.degreeVec(-28.32f, -0f, -1.18f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("shin_right", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(10.62f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.35f, KeyframeAnimations.degreeVec(11.8f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.7f, KeyframeAnimations.degreeVec(4.72f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1f, KeyframeAnimations.degreeVec(-7.08f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.4f, KeyframeAnimations.degreeVec(55.46f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.7f, KeyframeAnimations.degreeVec(34.22f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2.05f, KeyframeAnimations.degreeVec(10.62f, -0f, 0f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("thigh_left", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(27.14f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.35f, KeyframeAnimations.degreeVec(-8.26f, -0f, 1.18f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.7f, KeyframeAnimations.degreeVec(-34.22f, -0f, 2.36f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1f, KeyframeAnimations.degreeVec(-28.32f, -0f, 1.18f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.4f, KeyframeAnimations.degreeVec(-9.44f, -0f, 1.18f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.7f, KeyframeAnimations.degreeVec(15.34f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2.05f, KeyframeAnimations.degreeVec(27.14f, -0f, 0f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("shin_left", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-7.08f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.35f, KeyframeAnimations.degreeVec(55.46f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.7f, KeyframeAnimations.degreeVec(34.22f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1f, KeyframeAnimations.degreeVec(10.62f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.4f, KeyframeAnimations.degreeVec(11.8f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.7f, KeyframeAnimations.degreeVec(4.72f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2.05f, KeyframeAnimations.degreeVec(-7.08f, -0f, 0f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("hood", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-2.36f, 3.54f, -5.9f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.35f, KeyframeAnimations.degreeVec(-3.54f, 1.18f, -5.9f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.7f, KeyframeAnimations.degreeVec(-1.18f, -1.18f, -2.36f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1f, KeyframeAnimations.degreeVec(-2.36f, -3.54f, -4.72f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.4f, KeyframeAnimations.degreeVec(-7.08f, -2.36f, -5.9f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.7f, KeyframeAnimations.degreeVec(-4.72f, -0f, -7.08f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2.05f, KeyframeAnimations.degreeVec(-2.36f, 3.54f, -5.9f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("sleeve_right", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(20.06f, -0f, -3.54f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.35f, KeyframeAnimations.degreeVec(16.52f, -0f, -4.72f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.7f, KeyframeAnimations.degreeVec(4.72f, -0f, -4.72f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1f, KeyframeAnimations.degreeVec(-15.34f, -0f, -5.9f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.4f, KeyframeAnimations.degreeVec(-17.7f, -0f, -5.9f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.7f, KeyframeAnimations.degreeVec(1.18f, -0f, -4.72f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2.05f, KeyframeAnimations.degreeVec(20.06f, -0f, -3.54f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("sleeve_left", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-14.16f, -0f, 3.54f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.35f, KeyframeAnimations.degreeVec(-17.7f, -0f, 4.72f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.7f, KeyframeAnimations.degreeVec(-5.9f, -0f, 7.08f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1f, KeyframeAnimations.degreeVec(18.88f, -0f, 5.9f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.4f, KeyframeAnimations.degreeVec(15.34f, -0f, 4.72f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.7f, KeyframeAnimations.degreeVec(2.36f, -0f, 3.54f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2.05f, KeyframeAnimations.degreeVec(-14.16f, -0f, 3.54f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("forearm_right", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-14.16f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.35f, KeyframeAnimations.degreeVec(-17.7f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.7f, KeyframeAnimations.degreeVec(-8.26f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1f, KeyframeAnimations.degreeVec(-3.54f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.4f, KeyframeAnimations.degreeVec(-14.16f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.7f, KeyframeAnimations.degreeVec(-18.88f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2.05f, KeyframeAnimations.degreeVec(-14.16f, -0f, 0f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("hem_right", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-20.06f, -1.18f, -7.08f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.35f, KeyframeAnimations.degreeVec(-18.88f, -0f, -7.08f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.7f, KeyframeAnimations.degreeVec(-5.9f, -0f, -3.54f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1f, KeyframeAnimations.degreeVec(9.44f, -0f, -2.36f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.4f, KeyframeAnimations.degreeVec(4.72f, -0f, -4.72f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.7f, KeyframeAnimations.degreeVec(-21.24f, -1.18f, -8.26f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2.05f, KeyframeAnimations.degreeVec(-20.06f, -1.18f, -7.08f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("hem_left", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(8.26f, -0f, 2.36f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.35f, KeyframeAnimations.degreeVec(5.9f, -1.18f, 7.08f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.7f, KeyframeAnimations.degreeVec(-17.7f, -2.36f, 8.26f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1f, KeyframeAnimations.degreeVec(-21.24f, -1.18f, 5.9f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.4f, KeyframeAnimations.degreeVec(-18.88f, -1.18f, 4.72f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.7f, KeyframeAnimations.degreeVec(-3.54f, -0f, 3.54f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2.05f, KeyframeAnimations.degreeVec(8.26f, -0f, 2.36f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("train", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(9.44f, 3.54f, 3.54f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.35f, KeyframeAnimations.degreeVec(11.8f, 5.9f, 2.36f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.7f, KeyframeAnimations.degreeVec(15.34f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1f, KeyframeAnimations.degreeVec(10.62f, -2.36f, -2.36f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.4f, KeyframeAnimations.degreeVec(11.8f, -5.9f, -4.72f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.7f, KeyframeAnimations.degreeVec(12.98f, -1.18f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2.05f, KeyframeAnimations.degreeVec(9.44f, 3.54f, 3.54f), AnimationChannel.Interpolations.LINEAR)))
                .build();
    }

    private static AnimationDefinition notice() {
        return AnimationDefinition.Builder.withLength(3.1f)
                .addAnimation("hood", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.4f, KeyframeAnimations.degreeVec(-3f, -10f, -7f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.1f, KeyframeAnimations.degreeVec(6f, -13f, -13f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2.15f, KeyframeAnimations.degreeVec(-6f, 6f, -13f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3.1f, KeyframeAnimations.degreeVec(-2f, -0f, -7f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("sleeve_right", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.4f, KeyframeAnimations.degreeVec(-3f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.1f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2.15f, KeyframeAnimations.degreeVec(-6f, -0f, -5f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3.1f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("torso", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.4f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.1f, KeyframeAnimations.degreeVec(2f, -5f, 1f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2.15f, KeyframeAnimations.degreeVec(4f, -4f, 4f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3.1f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("captive", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.4f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.1f, KeyframeAnimations.degreeVec(-5f, -3f, -3f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2.15f, KeyframeAnimations.degreeVec(-6f, -3f, -4f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3.1f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR)))
                .build();
    }

    private static AnimationDefinition sit_down() {
        return AnimationDefinition.Builder.withLength(2f)
                .addAnimation("torso", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.35f, KeyframeAnimations.degreeVec(16f, 4f, 4f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.1f, KeyframeAnimations.degreeVec(27f, 2f, 6f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.7f, KeyframeAnimations.degreeVec(14f, -3f, 6f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2f, KeyframeAnimations.degreeVec(12f, -4f, 4f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("hood", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.35f, KeyframeAnimations.degreeVec(-15f, -0f, -5f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.1f, KeyframeAnimations.degreeVec(-21f, -0f, -8f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.7f, KeyframeAnimations.degreeVec(-12f, 3f, -8f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2f, KeyframeAnimations.degreeVec(-10f, 5f, -9f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("sleeve_left", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.35f, KeyframeAnimations.degreeVec(-16f, -0f, 12f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.1f, KeyframeAnimations.degreeVec(-34f, 9f, 8f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.7f, KeyframeAnimations.degreeVec(-34f, 9f, 8f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2f, KeyframeAnimations.degreeVec(-34f, 9f, 8f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("thigh_left", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.35f, KeyframeAnimations.degreeVec(-13f, -0f, 3f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.1f, KeyframeAnimations.degreeVec(-65f, -0f, 10f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.7f, KeyframeAnimations.degreeVec(-87f, 5f, 9f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2f, KeyframeAnimations.degreeVec(-87f, 5f, 9f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("body", new AnimationChannel(AnimationChannel.Targets.POSITION,
                        new Keyframe(0f, KeyframeAnimations.posVec(-0f, 0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.35f, KeyframeAnimations.posVec(-0f, 0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.1f, KeyframeAnimations.posVec(-0f, -6.8f, 1.3f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.7f, KeyframeAnimations.posVec(-0f, -11.2f, 2.4f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2f, KeyframeAnimations.posVec(-0f, -10.7f, 2.4f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("thigh_right", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.35f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.1f, KeyframeAnimations.degreeVec(-53f, -0f, -9f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.7f, KeyframeAnimations.degreeVec(-82f, -2f, -8f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2f, KeyframeAnimations.degreeVec(-82f, -2f, -8f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("shin_right", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.35f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.1f, KeyframeAnimations.degreeVec(63f, -0f, 3f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.7f, KeyframeAnimations.degreeVec(84f, -0f, 4f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2f, KeyframeAnimations.degreeVec(84f, -0f, 4f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("shin_left", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.35f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.1f, KeyframeAnimations.degreeVec(76f, -0f, -5f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.7f, KeyframeAnimations.degreeVec(87f, -0f, -5f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2f, KeyframeAnimations.degreeVec(87f, -0f, -5f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("hem_left", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.35f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.1f, KeyframeAnimations.degreeVec(-42f, -0f, 7f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.7f, KeyframeAnimations.degreeVec(-61f, 8f, 8f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2f, KeyframeAnimations.degreeVec(-61f, 8f, 8f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("hem_right", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.35f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.1f, KeyframeAnimations.degreeVec(-48f, -0f, -7f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.7f, KeyframeAnimations.degreeVec(-67f, -4f, -10f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2f, KeyframeAnimations.degreeVec(-67f, -4f, -10f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("train", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.35f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.1f, KeyframeAnimations.degreeVec(45f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.7f, KeyframeAnimations.degreeVec(83f, -0f, 2f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2f, KeyframeAnimations.degreeVec(83f, -0f, 2f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("sleeve_right", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.35f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.1f, KeyframeAnimations.degreeVec(-19f, -3f, -9f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.7f, KeyframeAnimations.degreeVec(-19f, -3f, -9f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2f, KeyframeAnimations.degreeVec(-19f, -3f, -9f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("forearm_right", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.35f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.1f, KeyframeAnimations.degreeVec(-32f, -0f, -4f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.7f, KeyframeAnimations.degreeVec(-61f, -0f, -2f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2f, KeyframeAnimations.degreeVec(-61f, -0f, -2f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("forearm_left", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.35f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.1f, KeyframeAnimations.degreeVec(-42f, -0f, 5f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.7f, KeyframeAnimations.degreeVec(-42f, -0f, 5f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2f, KeyframeAnimations.degreeVec(-42f, -0f, 5f), AnimationChannel.Interpolations.LINEAR)))
                .build();
    }

    private static AnimationDefinition seated_idle() {
        return AnimationDefinition.Builder.withLength(8.2f).looping()
                .addAnimation("body", new AnimationChannel(AnimationChannel.Targets.POSITION,
                        new Keyframe(0f, KeyframeAnimations.posVec(-0f, -10.7f, 2.4f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.65f, KeyframeAnimations.posVec(-0f, -10.7f, 2.4f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3.65f, KeyframeAnimations.posVec(-0f, -10.7f, 2.4f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(5.55f, KeyframeAnimations.posVec(-0f, -10.7f, 2.4f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(7.15f, KeyframeAnimations.posVec(-0f, -10.7f, 2.4f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(8.2f, KeyframeAnimations.posVec(-0f, -10.7f, 2.4f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("torso", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(12f, -4f, 4f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.65f, KeyframeAnimations.degreeVec(13f, -3f, 4f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3.65f, KeyframeAnimations.degreeVec(10f, -5f, 1f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(5.55f, KeyframeAnimations.degreeVec(12f, -4f, 5f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(7.15f, KeyframeAnimations.degreeVec(12f, -4f, 4f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(8.2f, KeyframeAnimations.degreeVec(12f, -4f, 4f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("hood", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-10f, 5f, -9f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.65f, KeyframeAnimations.degreeVec(-6f, 17f, -10f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3.65f, KeyframeAnimations.degreeVec(-13f, -9f, 3f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(5.55f, KeyframeAnimations.degreeVec(-9f, -4f, -10f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(7.15f, KeyframeAnimations.degreeVec(-12f, 8f, -11f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(8.2f, KeyframeAnimations.degreeVec(-10f, 5f, -9f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("thigh_right", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-82f, -2f, -8f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.65f, KeyframeAnimations.degreeVec(-82f, -2f, -8f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3.65f, KeyframeAnimations.degreeVec(-82f, -2f, -8f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(5.55f, KeyframeAnimations.degreeVec(-82f, -2f, -8f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(7.15f, KeyframeAnimations.degreeVec(-82f, -2f, -8f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(8.2f, KeyframeAnimations.degreeVec(-82f, -2f, -8f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("shin_right", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(84f, -0f, 4f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.65f, KeyframeAnimations.degreeVec(84f, -0f, 4f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3.65f, KeyframeAnimations.degreeVec(84f, -0f, 4f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(5.55f, KeyframeAnimations.degreeVec(84f, -0f, 4f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(7.15f, KeyframeAnimations.degreeVec(84f, -0f, 4f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(8.2f, KeyframeAnimations.degreeVec(84f, -0f, 4f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("thigh_left", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-87f, 5f, 9f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.65f, KeyframeAnimations.degreeVec(-87f, 5f, 9f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3.65f, KeyframeAnimations.degreeVec(-87f, 5f, 9f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(5.55f, KeyframeAnimations.degreeVec(-87f, 5f, 9f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(7.15f, KeyframeAnimations.degreeVec(-87f, 5f, 9f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(8.2f, KeyframeAnimations.degreeVec(-87f, 5f, 9f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("shin_left", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(87f, -0f, -5f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.65f, KeyframeAnimations.degreeVec(87f, -0f, -5f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3.65f, KeyframeAnimations.degreeVec(87f, -0f, -5f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(5.55f, KeyframeAnimations.degreeVec(87f, -0f, -5f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(7.15f, KeyframeAnimations.degreeVec(87f, -0f, -5f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(8.2f, KeyframeAnimations.degreeVec(87f, -0f, -5f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("hem_left", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-61f, 8f, 8f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.65f, KeyframeAnimations.degreeVec(-61f, 8f, 8f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3.65f, KeyframeAnimations.degreeVec(-61f, 8f, 8f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(5.55f, KeyframeAnimations.degreeVec(-61f, 8f, 8f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(7.15f, KeyframeAnimations.degreeVec(-61f, 8f, 8f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(8.2f, KeyframeAnimations.degreeVec(-61f, 8f, 8f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("hem_right", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-67f, -4f, -10f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.65f, KeyframeAnimations.degreeVec(-67f, -4f, -10f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3.65f, KeyframeAnimations.degreeVec(-67f, -4f, -10f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(5.55f, KeyframeAnimations.degreeVec(-67f, -4f, -10f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(7.15f, KeyframeAnimations.degreeVec(-67f, -4f, -10f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(8.2f, KeyframeAnimations.degreeVec(-67f, -4f, -10f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("train", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(83f, -0f, 2f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.65f, KeyframeAnimations.degreeVec(83f, -0f, 2f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3.65f, KeyframeAnimations.degreeVec(83f, -0f, 2f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(5.55f, KeyframeAnimations.degreeVec(83f, -0f, 2f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(7.15f, KeyframeAnimations.degreeVec(83f, -0f, 2f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(8.2f, KeyframeAnimations.degreeVec(83f, -0f, 2f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("sleeve_right", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-19f, -3f, -9f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.65f, KeyframeAnimations.degreeVec(-19f, -3f, -9f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3.65f, KeyframeAnimations.degreeVec(-19f, -3f, -9f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(5.55f, KeyframeAnimations.degreeVec(-19f, -3f, -9f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(7.15f, KeyframeAnimations.degreeVec(-19f, -3f, -9f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(8.2f, KeyframeAnimations.degreeVec(-19f, -3f, -9f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("forearm_right", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-61f, -0f, -2f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.65f, KeyframeAnimations.degreeVec(-61f, -0f, -2f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3.65f, KeyframeAnimations.degreeVec(-57f, -3f, 2f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(5.55f, KeyframeAnimations.degreeVec(-61f, -0f, -2f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(7.15f, KeyframeAnimations.degreeVec(-61f, -0f, -2f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(8.2f, KeyframeAnimations.degreeVec(-61f, -0f, -2f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("sleeve_left", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-34f, 9f, 8f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.65f, KeyframeAnimations.degreeVec(-34f, 9f, 8f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3.65f, KeyframeAnimations.degreeVec(-34f, 9f, 8f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(5.55f, KeyframeAnimations.degreeVec(-34f, 9f, 8f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(7.15f, KeyframeAnimations.degreeVec(-34f, 9f, 8f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(8.2f, KeyframeAnimations.degreeVec(-34f, 9f, 8f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("forearm_left", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-42f, -0f, 5f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.65f, KeyframeAnimations.degreeVec(-42f, -0f, 5f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3.65f, KeyframeAnimations.degreeVec(-42f, -0f, 5f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(5.55f, KeyframeAnimations.degreeVec(-42f, -0f, 5f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(7.15f, KeyframeAnimations.degreeVec(-42f, -0f, 5f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(8.2f, KeyframeAnimations.degreeVec(-42f, -0f, 5f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("jaw", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.65f, KeyframeAnimations.degreeVec(5f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3.65f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(5.55f, KeyframeAnimations.degreeVec(5f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(7.15f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(8.2f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("captive", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.65f, KeyframeAnimations.degreeVec(-6f, 3f, 2f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3.65f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(5.55f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(7.15f, KeyframeAnimations.degreeVec(-4f, -0f, -4f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(8.2f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("palm", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.65f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3.65f, KeyframeAnimations.degreeVec(5f, -0f, 2f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(5.55f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(7.15f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(8.2f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR)))
                .build();
    }

    private static AnimationDefinition offer() {
        return AnimationDefinition.Builder.withLength(3.45f)
                .addAnimation("body", new AnimationChannel(AnimationChannel.Targets.POSITION,
                        new Keyframe(0f, KeyframeAnimations.posVec(-0f, -10.7f, 2.4f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.45f, KeyframeAnimations.posVec(-0f, -10.7f, 2.4f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.45f, KeyframeAnimations.posVec(-0f, -10.7f, 2.4f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.75f, KeyframeAnimations.posVec(-0f, -10.7f, 2.4f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2.45f, KeyframeAnimations.posVec(-0f, -10.7f, 2.4f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3.45f, KeyframeAnimations.posVec(-0f, -10.7f, 2.4f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("torso", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(12f, -4f, 4f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.45f, KeyframeAnimations.degreeVec(19f, 2f, 4f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.45f, KeyframeAnimations.degreeVec(20f, 12f, 1f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.75f, KeyframeAnimations.degreeVec(21f, 11f, 1f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2.45f, KeyframeAnimations.degreeVec(19f, 8f, 3f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3.45f, KeyframeAnimations.degreeVec(12f, -4f, 4f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("hood", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-10f, 5f, -9f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.45f, KeyframeAnimations.degreeVec(-21f, 7f, -13f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.45f, KeyframeAnimations.degreeVec(-9f, -11f, -7f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.75f, KeyframeAnimations.degreeVec(-11f, -9f, -7f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2.45f, KeyframeAnimations.degreeVec(-12f, -6f, -9f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3.45f, KeyframeAnimations.degreeVec(-10f, 5f, -9f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("thigh_right", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-82f, -2f, -8f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.45f, KeyframeAnimations.degreeVec(-82f, -2f, -8f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.45f, KeyframeAnimations.degreeVec(-82f, -2f, -8f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.75f, KeyframeAnimations.degreeVec(-82f, -2f, -8f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2.45f, KeyframeAnimations.degreeVec(-82f, -2f, -8f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3.45f, KeyframeAnimations.degreeVec(-82f, -2f, -8f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("shin_right", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(84f, -0f, 4f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.45f, KeyframeAnimations.degreeVec(84f, -0f, 4f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.45f, KeyframeAnimations.degreeVec(84f, -0f, 4f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.75f, KeyframeAnimations.degreeVec(84f, -0f, 4f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2.45f, KeyframeAnimations.degreeVec(84f, -0f, 4f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3.45f, KeyframeAnimations.degreeVec(84f, -0f, 4f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("thigh_left", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-87f, 5f, 9f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.45f, KeyframeAnimations.degreeVec(-87f, 5f, 9f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.45f, KeyframeAnimations.degreeVec(-87f, 5f, 9f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.75f, KeyframeAnimations.degreeVec(-87f, 5f, 9f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2.45f, KeyframeAnimations.degreeVec(-87f, 5f, 9f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3.45f, KeyframeAnimations.degreeVec(-87f, 5f, 9f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("shin_left", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(87f, -0f, -5f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.45f, KeyframeAnimations.degreeVec(87f, -0f, -5f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.45f, KeyframeAnimations.degreeVec(87f, -0f, -5f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.75f, KeyframeAnimations.degreeVec(87f, -0f, -5f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2.45f, KeyframeAnimations.degreeVec(87f, -0f, -5f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3.45f, KeyframeAnimations.degreeVec(87f, -0f, -5f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("hem_left", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-61f, 8f, 8f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.45f, KeyframeAnimations.degreeVec(-61f, 8f, 8f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.45f, KeyframeAnimations.degreeVec(-61f, 8f, 8f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.75f, KeyframeAnimations.degreeVec(-61f, 8f, 8f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2.45f, KeyframeAnimations.degreeVec(-61f, 8f, 8f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3.45f, KeyframeAnimations.degreeVec(-61f, 8f, 8f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("hem_right", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-67f, -4f, -10f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.45f, KeyframeAnimations.degreeVec(-67f, -4f, -10f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.45f, KeyframeAnimations.degreeVec(-67f, -4f, -10f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.75f, KeyframeAnimations.degreeVec(-67f, -4f, -10f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2.45f, KeyframeAnimations.degreeVec(-67f, -4f, -10f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3.45f, KeyframeAnimations.degreeVec(-67f, -4f, -10f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("train", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(83f, -0f, 2f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.45f, KeyframeAnimations.degreeVec(83f, -0f, 2f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.45f, KeyframeAnimations.degreeVec(83f, -0f, 2f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.75f, KeyframeAnimations.degreeVec(83f, -0f, 2f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2.45f, KeyframeAnimations.degreeVec(83f, -0f, 2f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3.45f, KeyframeAnimations.degreeVec(83f, -0f, 2f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("sleeve_right", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-19f, -3f, -9f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.45f, KeyframeAnimations.degreeVec(-20f, 14f, -13f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.45f, KeyframeAnimations.degreeVec(-71f, 16f, -11f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.75f, KeyframeAnimations.degreeVec(-74f, 12f, -12f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2.45f, KeyframeAnimations.degreeVec(-57f, 9f, -9f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3.45f, KeyframeAnimations.degreeVec(-19f, -3f, -9f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("forearm_right", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-61f, -0f, -2f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.45f, KeyframeAnimations.degreeVec(-59f, 11f, -4f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.45f, KeyframeAnimations.degreeVec(-24f, 5f, 1f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.75f, KeyframeAnimations.degreeVec(-22f, 4f, 1f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2.45f, KeyframeAnimations.degreeVec(-42f, -0f, 1f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3.45f, KeyframeAnimations.degreeVec(-61f, -0f, -2f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("sleeve_left", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-34f, 9f, 8f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.45f, KeyframeAnimations.degreeVec(-34f, 9f, 8f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.45f, KeyframeAnimations.degreeVec(-34f, 9f, 8f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.75f, KeyframeAnimations.degreeVec(-34f, 9f, 8f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2.45f, KeyframeAnimations.degreeVec(-34f, 9f, 8f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3.45f, KeyframeAnimations.degreeVec(-34f, 9f, 8f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("forearm_left", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-42f, -0f, 5f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.45f, KeyframeAnimations.degreeVec(-42f, -0f, 5f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.45f, KeyframeAnimations.degreeVec(-42f, -0f, 5f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.75f, KeyframeAnimations.degreeVec(-42f, -0f, 5f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2.45f, KeyframeAnimations.degreeVec(-42f, -0f, 5f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3.45f, KeyframeAnimations.degreeVec(-42f, -0f, 5f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("palm", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.45f, KeyframeAnimations.degreeVec(-7f, 14f, 5f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.45f, KeyframeAnimations.degreeVec(3f, -9f, -2f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.75f, KeyframeAnimations.degreeVec(-3f, -8f, -2f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2.45f, KeyframeAnimations.degreeVec(-9f, -0f, -4f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3.45f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("fingers", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.45f, KeyframeAnimations.degreeVec(31f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.45f, KeyframeAnimations.degreeVec(6f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.75f, KeyframeAnimations.degreeVec(-5f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2.45f, KeyframeAnimations.degreeVec(14f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3.45f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("thumb", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.45f, KeyframeAnimations.degreeVec(12f, -0f, 17f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.45f, KeyframeAnimations.degreeVec(-8f, -0f, 4f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.75f, KeyframeAnimations.degreeVec(-9f, -0f, 6f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2.45f, KeyframeAnimations.degreeVec(5f, -0f, 3f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3.45f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR)))
                .build();
    }

    private static AnimationDefinition stand_up() {
        return AnimationDefinition.Builder.withLength(2f)
                .addAnimation("torso", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(12f, -4f, 4f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.3f, KeyframeAnimations.degreeVec(14f, -3f, 6f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.9f, KeyframeAnimations.degreeVec(27f, 2f, 6f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.65f, KeyframeAnimations.degreeVec(16f, 4f, 4f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("hood", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-10f, 5f, -9f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.35f, KeyframeAnimations.degreeVec(-18f, 2f, -9f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1f, KeyframeAnimations.degreeVec(-24f, -0f, -10f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.6f, KeyframeAnimations.degreeVec(-8f, -0f, -6f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("sleeve_left", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-34f, 9f, 8f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.3f, KeyframeAnimations.degreeVec(-34f, 9f, 8f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.9f, KeyframeAnimations.degreeVec(-34f, 9f, 8f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.65f, KeyframeAnimations.degreeVec(-16f, -0f, 12f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("thigh_left", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-87f, 5f, 9f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.3f, KeyframeAnimations.degreeVec(-87f, 5f, 9f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.9f, KeyframeAnimations.degreeVec(-65f, -0f, 10f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.65f, KeyframeAnimations.degreeVec(-13f, -0f, 3f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("body", new AnimationChannel(AnimationChannel.Targets.POSITION,
                        new Keyframe(0f, KeyframeAnimations.posVec(-0f, -10.7f, 2.4f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.3f, KeyframeAnimations.posVec(-0f, -11.2f, 2.4f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.9f, KeyframeAnimations.posVec(-0f, -6.8f, 1.3f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.65f, KeyframeAnimations.posVec(-0f, 0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2f, KeyframeAnimations.posVec(-0f, 0f, 0f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("thigh_right", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-82f, -2f, -8f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.3f, KeyframeAnimations.degreeVec(-82f, -2f, -8f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.9f, KeyframeAnimations.degreeVec(-53f, -0f, -9f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.65f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("shin_right", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(84f, -0f, 4f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.3f, KeyframeAnimations.degreeVec(84f, -0f, 4f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.9f, KeyframeAnimations.degreeVec(63f, -0f, 3f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.65f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("shin_left", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(87f, -0f, -5f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.3f, KeyframeAnimations.degreeVec(87f, -0f, -5f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.9f, KeyframeAnimations.degreeVec(76f, -0f, -5f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.65f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("hem_left", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-61f, 8f, 8f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.3f, KeyframeAnimations.degreeVec(-61f, 8f, 8f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.9f, KeyframeAnimations.degreeVec(-42f, -0f, 7f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.65f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("hem_right", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-67f, -4f, -10f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.3f, KeyframeAnimations.degreeVec(-67f, -4f, -10f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.9f, KeyframeAnimations.degreeVec(-48f, -0f, -7f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.65f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("train", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(83f, -0f, 2f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.3f, KeyframeAnimations.degreeVec(83f, -0f, 2f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.9f, KeyframeAnimations.degreeVec(45f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.65f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("sleeve_right", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-19f, -3f, -9f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.3f, KeyframeAnimations.degreeVec(-19f, -3f, -9f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.9f, KeyframeAnimations.degreeVec(-19f, -3f, -9f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.65f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("forearm_right", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-61f, -0f, -2f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.3f, KeyframeAnimations.degreeVec(-61f, -0f, -2f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.9f, KeyframeAnimations.degreeVec(-32f, -0f, -4f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.65f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("forearm_left", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-42f, -0f, 5f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.3f, KeyframeAnimations.degreeVec(-42f, -0f, 5f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.9f, KeyframeAnimations.degreeVec(-42f, -0f, 5f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.65f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR)))
                .build();
    }

    private static AnimationDefinition howl() {
        return AnimationDefinition.Builder.withLength(5.6f)
                .addAnimation("torso", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.8f, KeyframeAnimations.degreeVec(12f, -4f, -3f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.6f, KeyframeAnimations.degreeVec(-16f, 3f, 4f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2.45f, KeyframeAnimations.degreeVec(-14f, 4f, 6f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3.7f, KeyframeAnimations.degreeVec(-13f, -3f, 2f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(4.75f, KeyframeAnimations.degreeVec(4f, -2f, 4f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(5.6f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("hood", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.8f, KeyframeAnimations.degreeVec(-15f, -1f, -11f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.6f, KeyframeAnimations.degreeVec(42f, -5f, -11f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2.45f, KeyframeAnimations.degreeVec(34f, 8f, -10f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3.7f, KeyframeAnimations.degreeVec(39f, -3f, -7f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(4.75f, KeyframeAnimations.degreeVec(-4f, 2f, -9f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(5.6f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("jaw", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.8f, KeyframeAnimations.degreeVec(13f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.6f, KeyframeAnimations.degreeVec(-41f, -0f, 4f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2.45f, KeyframeAnimations.degreeVec(-30f, -0f, -1f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3.7f, KeyframeAnimations.degreeVec(-37f, -0f, 3f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(4.75f, KeyframeAnimations.degreeVec(-9f, -0f, 1f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(5.6f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("captive", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.8f, KeyframeAnimations.degreeVec(-15f, -0f, -8f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.6f, KeyframeAnimations.degreeVec(12f, -3f, 3f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2.45f, KeyframeAnimations.degreeVec(17f, 2f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3.7f, KeyframeAnimations.degreeVec(9f, 5f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(4.75f, KeyframeAnimations.degreeVec(-12f, -0f, -5f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(5.6f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("palm", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.8f, KeyframeAnimations.degreeVec(-6f, -0f, 7f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.6f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2.45f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3.7f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(4.75f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(5.6f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("sleeve_right", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.8f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.6f, KeyframeAnimations.degreeVec(15f, -0f, -15f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2.45f, KeyframeAnimations.degreeVec(13f, -0f, -13f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3.7f, KeyframeAnimations.degreeVec(12f, -0f, -12f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(4.75f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(5.6f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("sleeve_left", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.8f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.6f, KeyframeAnimations.degreeVec(10f, -0f, 12f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2.45f, KeyframeAnimations.degreeVec(8f, -0f, 12f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3.7f, KeyframeAnimations.degreeVec(8f, -0f, 14f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(4.75f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(5.6f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR)))
                .build();
    }

    private static AnimationDefinition warning() {
        return AnimationDefinition.Builder.withLength(1.35f)
                .addAnimation("torso", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.4f, KeyframeAnimations.degreeVec(9f, 5f, -3f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.8f, KeyframeAnimations.degreeVec(8f, -4f, 2f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.35f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("hood", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.4f, KeyframeAnimations.degreeVec(-10f, -4f, -11f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.8f, KeyframeAnimations.degreeVec(-9f, 4f, 4f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.35f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("sleeve_left", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.4f, KeyframeAnimations.degreeVec(-18f, -0f, 13f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.8f, KeyframeAnimations.degreeVec(-24f, -0f, 19f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.35f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("forearm_left", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.4f, KeyframeAnimations.degreeVec(-26f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.8f, KeyframeAnimations.degreeVec(-16f, -0f, 5f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.35f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("jaw", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.4f, KeyframeAnimations.degreeVec(-17f, -0f, 3f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.8f, KeyframeAnimations.degreeVec(-22f, -0f, -3f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.35f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR)))
                .build();
    }

    private static AnimationDefinition sweep_left() {
        return AnimationDefinition.Builder.withLength(2.15f)
                .addAnimation("torso", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.4f, KeyframeAnimations.degreeVec(-4f, -13f, 7f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.8f, KeyframeAnimations.degreeVec(-10f, -31f, 12f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1f, KeyframeAnimations.degreeVec(18f, 19f, -9f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.15f, KeyframeAnimations.degreeVec(22f, 38f, -14f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.5f, KeyframeAnimations.degreeVec(12f, 27f, -6f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2.15f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("hood", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.4f, KeyframeAnimations.degreeVec(2f, 8f, -8f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.8f, KeyframeAnimations.degreeVec(3f, 18f, -9f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1f, KeyframeAnimations.degreeVec(-13f, -12f, 4f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.15f, KeyframeAnimations.degreeVec(-13f, -23f, 3f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.5f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2.15f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("sleeve_left", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.4f, KeyframeAnimations.degreeVec(19f, -19f, 24f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.8f, KeyframeAnimations.degreeVec(-47f, -37f, 60f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1f, KeyframeAnimations.degreeVec(-83f, 17f, 28f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.15f, KeyframeAnimations.degreeVec(-84f, 24f, -19f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.5f, KeyframeAnimations.degreeVec(-55f, 11f, -17f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2.15f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("hips", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.4f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.8f, KeyframeAnimations.degreeVec(-0f, -11f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1f, KeyframeAnimations.degreeVec(4f, 8f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.15f, KeyframeAnimations.degreeVec(5f, 14f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.5f, KeyframeAnimations.degreeVec(1f, 10f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2.15f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("forearm_left", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.4f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.8f, KeyframeAnimations.degreeVec(-34f, -0f, -13f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1f, KeyframeAnimations.degreeVec(-17f, 5f, -25f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.15f, KeyframeAnimations.degreeVec(-31f, 13f, -23f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.5f, KeyframeAnimations.degreeVec(-48f, -0f, -9f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2.15f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("train", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.4f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.8f, KeyframeAnimations.degreeVec(6f, -12f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1f, KeyframeAnimations.degreeVec(12f, -15f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.15f, KeyframeAnimations.degreeVec(14f, -2f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.5f, KeyframeAnimations.degreeVec(7f, 10f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2.15f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR)))
                .build();
    }

    private static AnimationDefinition sweep_right() {
        return AnimationDefinition.Builder.withLength(2.15f)
                .addAnimation("torso", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.4f, KeyframeAnimations.degreeVec(-4f, 13f, -7f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.8f, KeyframeAnimations.degreeVec(-10f, 31f, -12f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1f, KeyframeAnimations.degreeVec(18f, -19f, 9f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.15f, KeyframeAnimations.degreeVec(22f, -38f, 14f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.5f, KeyframeAnimations.degreeVec(12f, -27f, 6f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2.15f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("hood", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.4f, KeyframeAnimations.degreeVec(2f, -8f, 8f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.8f, KeyframeAnimations.degreeVec(3f, -18f, 9f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1f, KeyframeAnimations.degreeVec(-13f, 12f, -4f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.15f, KeyframeAnimations.degreeVec(-13f, 23f, -3f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.5f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2.15f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("sleeve_right", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.4f, KeyframeAnimations.degreeVec(19f, 19f, -24f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.8f, KeyframeAnimations.degreeVec(-47f, 37f, -60f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1f, KeyframeAnimations.degreeVec(-83f, -17f, -28f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.15f, KeyframeAnimations.degreeVec(-84f, -24f, 19f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.5f, KeyframeAnimations.degreeVec(-55f, -11f, 17f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2.15f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("hips", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.4f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.8f, KeyframeAnimations.degreeVec(-0f, 11f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1f, KeyframeAnimations.degreeVec(4f, -8f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.15f, KeyframeAnimations.degreeVec(5f, -14f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.5f, KeyframeAnimations.degreeVec(1f, -10f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2.15f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("forearm_right", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.4f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.8f, KeyframeAnimations.degreeVec(-34f, -0f, 13f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1f, KeyframeAnimations.degreeVec(-17f, -5f, 25f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.15f, KeyframeAnimations.degreeVec(-31f, -13f, 23f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.5f, KeyframeAnimations.degreeVec(-48f, -0f, 9f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2.15f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("train", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.4f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.8f, KeyframeAnimations.degreeVec(6f, 12f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1f, KeyframeAnimations.degreeVec(12f, 15f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.15f, KeyframeAnimations.degreeVec(14f, 2f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.5f, KeyframeAnimations.degreeVec(7f, -10f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2.15f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR)))
                .build();
    }

    private static AnimationDefinition heavy_smash() {
        return AnimationDefinition.Builder.withLength(3.1f)
                .addAnimation("body", new AnimationChannel(AnimationChannel.Targets.POSITION,
                        new Keyframe(0f, KeyframeAnimations.posVec(-0f, 0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.5f, KeyframeAnimations.posVec(-0f, -1.7f, -0.5f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.2f, KeyframeAnimations.posVec(-0f, 0.35f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.4f, KeyframeAnimations.posVec(-0f, -2.8f, -1f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.6f, KeyframeAnimations.posVec(-0f, -5.7f, -1f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2f, KeyframeAnimations.posVec(-0f, -3.3f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2.55f, KeyframeAnimations.posVec(-0f, 0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3.1f, KeyframeAnimations.posVec(-0f, 0f, 0f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("torso", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.5f, KeyframeAnimations.degreeVec(8f, -4f, -5f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.2f, KeyframeAnimations.degreeVec(-14f, 3f, 3f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.4f, KeyframeAnimations.degreeVec(25f, 4f, 1f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.6f, KeyframeAnimations.degreeVec(65f, -4f, 3f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2f, KeyframeAnimations.degreeVec(43f, -2f, 3f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2.55f, KeyframeAnimations.degreeVec(15f, -0f, -4f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3.1f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("hood", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.5f, KeyframeAnimations.degreeVec(-8f, 5f, -6f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.2f, KeyframeAnimations.degreeVec(15f, -0f, -6f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.4f, KeyframeAnimations.degreeVec(-16f, -2f, -2f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.6f, KeyframeAnimations.degreeVec(-44f, 5f, -8f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2f, KeyframeAnimations.degreeVec(-33f, 5f, -8f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2.55f, KeyframeAnimations.degreeVec(-9f, -0f, -3f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3.1f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("sleeve_right", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.5f, KeyframeAnimations.degreeVec(-84f, 9f, -18f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.2f, KeyframeAnimations.degreeVec(-153f, 9f, -9f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.4f, KeyframeAnimations.degreeVec(-107f, 5f, -6f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.6f, KeyframeAnimations.degreeVec(-80f, -0f, -14f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2f, KeyframeAnimations.degreeVec(-74f, -0f, -15f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2.55f, KeyframeAnimations.degreeVec(-38f, -0f, -9f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3.1f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("sleeve_left", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.5f, KeyframeAnimations.degreeVec(-64f, -8f, 17f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.2f, KeyframeAnimations.degreeVec(-145f, -9f, 14f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.4f, KeyframeAnimations.degreeVec(-101f, -6f, 8f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.6f, KeyframeAnimations.degreeVec(-77f, -1f, 10f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2f, KeyframeAnimations.degreeVec(-59f, -1f, 11f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2.55f, KeyframeAnimations.degreeVec(-24f, -1f, 9f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3.1f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("forearm_right", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.5f, KeyframeAnimations.degreeVec(-28f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.2f, KeyframeAnimations.degreeVec(-21f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.4f, KeyframeAnimations.degreeVec(-6f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.6f, KeyframeAnimations.degreeVec(-4f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2.55f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3.1f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("forearm_left", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.5f, KeyframeAnimations.degreeVec(-40f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.2f, KeyframeAnimations.degreeVec(-14f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.4f, KeyframeAnimations.degreeVec(-7f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.6f, KeyframeAnimations.degreeVec(-5f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2f, KeyframeAnimations.degreeVec(-12f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2.55f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3.1f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("train", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.5f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.2f, KeyframeAnimations.degreeVec(12f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.4f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.6f, KeyframeAnimations.degreeVec(21f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2f, KeyframeAnimations.degreeVec(15f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2.55f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3.1f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("thigh_left", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.5f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.2f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.4f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.6f, KeyframeAnimations.degreeVec(-19f, -1f, 4f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2.55f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3.1f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("thigh_right", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.5f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.2f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.4f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.6f, KeyframeAnimations.degreeVec(-19f, -0f, -4f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2.55f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3.1f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("shin_left", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.5f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.2f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.4f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.6f, KeyframeAnimations.degreeVec(25f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2.55f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3.1f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("shin_right", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.5f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.2f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.4f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.6f, KeyframeAnimations.degreeVec(28f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2.55f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3.1f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("hem_right", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.5f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.2f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.4f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.6f, KeyframeAnimations.degreeVec(-23f, -0f, -7f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2.55f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3.1f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("hem_left", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.5f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.2f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.4f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.6f, KeyframeAnimations.degreeVec(-22f, -0f, 7f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2.55f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3.1f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR)))
                .build();
    }

    private static AnimationDefinition scream() {
        return AnimationDefinition.Builder.withLength(2.45f)
                .addAnimation("torso", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.6f, KeyframeAnimations.degreeVec(-13f, -2f, -5f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.9f, KeyframeAnimations.degreeVec(21f, -2f, 3f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.3f, KeyframeAnimations.degreeVec(22f, -2f, 3f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.9f, KeyframeAnimations.degreeVec(8f, 3f, -4f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2.45f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("hood", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.6f, KeyframeAnimations.degreeVec(24f, -4f, -7f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.9f, KeyframeAnimations.degreeVec(-12f, 5f, -1f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.3f, KeyframeAnimations.degreeVec(-14f, -3f, -7f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.9f, KeyframeAnimations.degreeVec(-8f, -3f, -9f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2.45f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("jaw", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.6f, KeyframeAnimations.degreeVec(-9f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.9f, KeyframeAnimations.degreeVec(-42f, -0f, 6f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.3f, KeyframeAnimations.degreeVec(-39f, -0f, -5f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.9f, KeyframeAnimations.degreeVec(-13f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2.45f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("sleeve_right", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.6f, KeyframeAnimations.degreeVec(-15f, -0f, -24f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.9f, KeyframeAnimations.degreeVec(16f, -0f, -38f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.3f, KeyframeAnimations.degreeVec(12f, -0f, -33f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.9f, KeyframeAnimations.degreeVec(5f, -0f, -12f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2.45f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("sleeve_left", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.6f, KeyframeAnimations.degreeVec(-19f, -0f, 31f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.9f, KeyframeAnimations.degreeVec(12f, -0f, 31f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.3f, KeyframeAnimations.degreeVec(9f, -0f, 33f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.9f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2.45f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("captive", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.6f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.9f, KeyframeAnimations.degreeVec(13f, -0f, -10f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.3f, KeyframeAnimations.degreeVec(-12f, -0f, 9f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.9f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2.45f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("fingers", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.6f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.9f, KeyframeAnimations.degreeVec(-11f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.3f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.9f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2.45f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR)))
                .build();
    }

    private static AnimationDefinition hurt() {
        return AnimationDefinition.Builder.withLength(0.8f)
                .addAnimation("hood", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.15f, KeyframeAnimations.degreeVec(12f, 7f, 8f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.4f, KeyframeAnimations.degreeVec(6f, 5f, 4f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.8f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("torso", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.15f, KeyframeAnimations.degreeVec(-5f, 9f, -8f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.4f, KeyframeAnimations.degreeVec(-4f, 4f, -4f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.8f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("sleeve_right", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.15f, KeyframeAnimations.degreeVec(9f, -0f, -7f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.4f, KeyframeAnimations.degreeVec(5f, -0f, -3f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.8f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("captive", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.15f, KeyframeAnimations.degreeVec(-7f, -1f, 7f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.4f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.8f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR)))
                .build();
    }

    private static AnimationDefinition death() {
        return AnimationDefinition.Builder.withLength(3.8f)
                .addAnimation("torso", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.5f, KeyframeAnimations.degreeVec(-8f, 11f, -7f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.35f, KeyframeAnimations.degreeVec(29f, 7f, 8f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2.25f, KeyframeAnimations.degreeVec(44f, 5f, 13f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3.1f, KeyframeAnimations.degreeVec(47f, 6f, 19f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3.8f, KeyframeAnimations.degreeVec(47f, 6f, 19f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("hood", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.5f, KeyframeAnimations.degreeVec(9f, -9f, 13f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.35f, KeyframeAnimations.degreeVec(-25f, -2f, -11f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2.25f, KeyframeAnimations.degreeVec(-19f, -7f, -11f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3.1f, KeyframeAnimations.degreeVec(-24f, -4f, -15f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3.8f, KeyframeAnimations.degreeVec(-24f, -4f, -15f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("sleeve_right", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.5f, KeyframeAnimations.degreeVec(-9f, -0f, -17f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.35f, KeyframeAnimations.degreeVec(-55f, -0f, -24f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2.25f, KeyframeAnimations.degreeVec(-45f, 1f, -27f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3.1f, KeyframeAnimations.degreeVec(-40f, 6f, -29f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3.8f, KeyframeAnimations.degreeVec(-40f, 6f, -29f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("jaw", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.5f, KeyframeAnimations.degreeVec(-16f, -0f, -3f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.35f, KeyframeAnimations.degreeVec(-15f, -0f, 1f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2.25f, KeyframeAnimations.degreeVec(-14f, -0f, 1f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3.1f, KeyframeAnimations.degreeVec(-11f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3.8f, KeyframeAnimations.degreeVec(-11f, -0f, 0f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("body", new AnimationChannel(AnimationChannel.Targets.POSITION,
                        new Keyframe(0f, KeyframeAnimations.posVec(-0f, 0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.5f, KeyframeAnimations.posVec(-0f, 0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.35f, KeyframeAnimations.posVec(1f, -10f, 1f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2.25f, KeyframeAnimations.posVec(2f, -14f, 1f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3.1f, KeyframeAnimations.posVec(2f, -16f, 1f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3.8f, KeyframeAnimations.posVec(2f, -16f, 1f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("thigh_right", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.5f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.35f, KeyframeAnimations.degreeVec(-82f, -2f, -8f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2.25f, KeyframeAnimations.degreeVec(-82f, -2f, -8f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3.1f, KeyframeAnimations.degreeVec(-82f, -2f, -8f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3.8f, KeyframeAnimations.degreeVec(-82f, -2f, -8f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("shin_right", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.5f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.35f, KeyframeAnimations.degreeVec(84f, -0f, 4f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2.25f, KeyframeAnimations.degreeVec(84f, -0f, 4f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3.1f, KeyframeAnimations.degreeVec(84f, -0f, 4f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3.8f, KeyframeAnimations.degreeVec(84f, -0f, 4f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("thigh_left", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.5f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.35f, KeyframeAnimations.degreeVec(-87f, 5f, 9f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2.25f, KeyframeAnimations.degreeVec(-87f, 5f, 9f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3.1f, KeyframeAnimations.degreeVec(-87f, 5f, 9f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3.8f, KeyframeAnimations.degreeVec(-87f, 5f, 9f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("shin_left", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.5f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.35f, KeyframeAnimations.degreeVec(87f, -0f, -5f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2.25f, KeyframeAnimations.degreeVec(87f, -0f, -5f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3.1f, KeyframeAnimations.degreeVec(87f, -0f, -5f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3.8f, KeyframeAnimations.degreeVec(87f, -0f, -5f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("hem_left", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.5f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.35f, KeyframeAnimations.degreeVec(-61f, 8f, 8f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2.25f, KeyframeAnimations.degreeVec(-61f, 8f, 8f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3.1f, KeyframeAnimations.degreeVec(-61f, 8f, 8f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3.8f, KeyframeAnimations.degreeVec(-61f, 8f, 8f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("hem_right", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.5f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.35f, KeyframeAnimations.degreeVec(-67f, -4f, -10f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2.25f, KeyframeAnimations.degreeVec(-67f, -4f, -10f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3.1f, KeyframeAnimations.degreeVec(-67f, -4f, -10f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3.8f, KeyframeAnimations.degreeVec(-67f, -4f, -10f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("train", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.5f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.35f, KeyframeAnimations.degreeVec(83f, -0f, 2f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2.25f, KeyframeAnimations.degreeVec(83f, -0f, 2f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3.1f, KeyframeAnimations.degreeVec(83f, -0f, 2f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3.8f, KeyframeAnimations.degreeVec(83f, -0f, 2f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("forearm_right", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.5f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.35f, KeyframeAnimations.degreeVec(-12f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2.25f, KeyframeAnimations.degreeVec(-16f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3.1f, KeyframeAnimations.degreeVec(-18f, -0f, 2f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3.8f, KeyframeAnimations.degreeVec(-18f, -0f, 2f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("sleeve_left", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.5f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.35f, KeyframeAnimations.degreeVec(-30f, -0f, 13f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2.25f, KeyframeAnimations.degreeVec(-50f, -0f, 17f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3.1f, KeyframeAnimations.degreeVec(-53f, -0f, 15f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3.8f, KeyframeAnimations.degreeVec(-53f, -0f, 15f), AnimationChannel.Interpolations.LINEAR)))
                .addAnimation("forearm_left", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                        new Keyframe(0f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(0.5f, KeyframeAnimations.degreeVec(-0f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(1.35f, KeyframeAnimations.degreeVec(-42f, -0f, 5f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(2.25f, KeyframeAnimations.degreeVec(-6f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3.1f, KeyframeAnimations.degreeVec(-2f, -0f, 0f), AnimationChannel.Interpolations.LINEAR),
                        new Keyframe(3.8f, KeyframeAnimations.degreeVec(-2f, -0f, 0f), AnimationChannel.Interpolations.LINEAR)))
                .build();
    }
}
