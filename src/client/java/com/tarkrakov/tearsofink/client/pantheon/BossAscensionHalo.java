package com.tarkrakov.tearsofink.client.pantheon;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.tarkrakov.tearsofink.TearsOfInk;
import com.tarkrakov.tearsofink.pantheon.TrialBoss;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class BossAscensionHalo {
    private static final RenderType GOLD = RenderType.entityTranslucentEmissive(
            TearsOfInk.id("textures/entity/aura/white.png"));
    private static final float[] RIBBON_OFFSETS = {-1, -.21f, 0, .22f, 1};
    private static final float[] RIBBON_ALPHA = {0, .55f, 1, .64f, 0};
    private static final int[] RIBBON_COLORS = {0xb16527, 0xffbe5b, 0xffe6aa, 0xffcb71, 0xc27730};
    private static final float[] GLOW_RADII = {0, .43f, .67f, .87f, 1.08f};
    private static final float[] GLOW_ALPHA = {.70f, .94f, 1, .42f, 0};
    private static final int[] GLOW_COLORS = {0xffcc79, 0xf6af4c, 0xe59230, 0xc57928, 0x99501a};

    // In degrees, viewed from the camera. Gaps keep the arcs from reading as an arena marker.
    private static final Arc[] ARCS = {
            new Arc(1, 25, 201, 1, 1, .10f, 1),
            new Arc(1, 211, 243, 1, 1, .06f, .52f),
            new Arc(2, -15, 103, 1.22f, .81f, .087f, .72f),
            new Arc(2, 134, 220, 1.22f, .81f, .076f, .70f),
            new Arc(3, 42, 151, .82f, 1.17f, .079f, .85f),
            new Arc(3, 190, 279, 1.30f, .96f, .080f, .66f)
    };
    private static final Profile[] PROFILES = {
            new Profile(.62f, .34f, 1, 7, .74f),
            new Profile(.76f, .45f, 1.05f, 13, .86f),
            new Profile(.91f, .57f, 1.10f, 22, 1)
    };
    private static final Ember[] EMBERS = createEmbers();

    private BossAscensionHalo() {}

    public static void render(Entity entity, float partialTick, PoseStack stack,
                              MultiBufferSource buffers, Quaternionf camera) {
        if (!(entity instanceof TrialBoss boss) || entity.isInvisible() || entity.isRemoved()) return;
        int stage = boss.ascensionAuraStage();
        if (stage < 1 || stage > PROFILES.length) return;
        float visibility = Mth.clamp(boss.ascensionAuraVisibility(partialTick), 0, 1);
        if (visibility <= 0) return;

        Profile profile = PROFILES[stage - 1];
        float age = entity.tickCount + partialTick;
        float phase = age * .038f + (entity.getId() & 31);
        float width = entity.getBbWidth();
        float height = entity.getBbHeight();
        float span = Math.max(width * .86f, height * .32f);
        VertexConsumer out = buffers.getBuffer(GOLD);

        // Stay vertical as the player looks up or down. The slight depth offset keeps the
        // ribbons behind the body while opaque world geometry can still hide them.
        Vector3f right = new Vector3f(1, 0, 0).rotate(camera);
        float yaw = (float) Math.atan2(-right.z, right.x);
        stack.pushPose();
        stack.translate(0, height * .53f, 0);
        stack.mulPose(Axis.YP.rotation(yaw));
        stack.translate(0, 0, -width * .71f);
        float pulse = 1 + .026f * Mth.sin(phase);
        float haloWidth = span * profile.extent() * pulse;
        float haloHeight = height * .51f * profile.extent() * pulse;
        PoseStack.Pose haloPose = stack.last();
        glow(out, haloPose, phase, haloWidth * 1.25f, haloHeight * 1.18f, visibility * profile.glowAlpha());
        for (Arc arc : ARCS) {
            if (stage < arc.stage()) continue;
            ribbon(out, haloPose, arc, phase, haloWidth, haloHeight, visibility * profile.ribbonAlpha());
        }
        stack.popPose();

        int count = switch (Minecraft.getInstance().options.particles().get()) {
            case ALL -> profile.embers();
            case DECREASED -> (profile.embers() + 1) / 2;
            case MINIMAL -> (profile.embers() + 3) / 4;
        };
        for (int i = 0; i < count; i++) {
            ember(out, stack, camera, EMBERS[i], age, entity.getId(), span * profile.extent(), height,
                    visibility * profile.emberAlpha());
        }
    }

    private static void glow(VertexConsumer out, PoseStack.Pose pose, float phase,
                             float width, float height, float opacity) {
        final int segments = 36;
        for (int i = 0; i < segments; i++) {
            float from = i * Mth.TWO_PI / segments;
            float to = (i + 1) * Mth.TWO_PI / segments;
            for (int band = 0; band < GLOW_RADII.length - 1; band++) {
                glowVertex(out, pose, from, phase, width, height, opacity, band);
                glowVertex(out, pose, from, phase, width, height, opacity, band + 1);
                glowVertex(out, pose, to, phase, width, height, opacity, band + 1);
                glowVertex(out, pose, to, phase, width, height, opacity, band);
            }
        }
    }

    private static void glowVertex(VertexConsumer out, PoseStack.Pose pose, float angle, float phase,
                                   float width, float height, float opacity, int band) {
        float variation = Mth.sin(angle * 3 - phase);
        float radius = GLOW_RADII[band] * (1 + .045f * variation);
        float alpha = opacity * GLOW_ALPHA[band] * (1 + .12f * variation * GLOW_RADII[band]);
        vertex(out, pose, width * radius * Mth.cos(angle), height * radius * Mth.sin(angle),
                GLOW_COLORS[band], alpha);
    }

    private static void ribbon(VertexConsumer out, PoseStack.Pose pose, Arc arc, float phase,
                               float width, float height, float opacity) {
        final int segments = 22;
        float turn = .09f * Mth.sin(phase * .73f + arc.start() * Mth.DEG_TO_RAD);
        for (int i = 0; i < segments; i++) {
            float from = (float) i / segments;
            float to = (float) (i + 1) / segments;
            for (int band = 0; band < RIBBON_OFFSETS.length - 1; band++) {
                ribbonVertex(out, pose, arc, phase, turn, width, height, opacity, from, band);
                ribbonVertex(out, pose, arc, phase, turn, width, height, opacity, from, band + 1);
                ribbonVertex(out, pose, arc, phase, turn, width, height, opacity, to, band + 1);
                ribbonVertex(out, pose, arc, phase, turn, width, height, opacity, to, band);
            }
        }
    }

    private static void ribbonVertex(VertexConsumer out, PoseStack.Pose pose, Arc arc, float phase,
                                     float turn, float width, float height, float opacity, float t, int band) {
        float angle = Mth.lerp(t, arc.start(), arc.end()) * Mth.DEG_TO_RAD + turn;
        float tip = Mth.sin(t * Mth.PI);
        float edge = .024f * Mth.sin(angle * 7 - phase) + .011f * Mth.sin(angle * 17 + phase);
        float thickness = arc.thickness() * (.45f + .76f * tip);
        float radius = 1 + edge + RIBBON_OFFSETS[band] * thickness;
        float alpha = opacity * arc.alpha() * tip * (.76f + .24f * Mth.sin(angle * 5 + phase));
        vertex(out, pose, Mth.cos(angle) * width * arc.width() * radius,
                Mth.sin(angle) * height * arc.height() * radius, RIBBON_COLORS[band],
                alpha * RIBBON_ALPHA[band]);
    }

    private static void ember(VertexConsumer out, PoseStack stack, Quaternionf camera, Ember ember,
                              float age, int entityId, float span, float height, float opacity) {
        float life = (float) Mth.frac((age + (entityId & 63)) / ember.period() + ember.offset());
        float angle = ember.angle() + 1.5f * life + .17f * Mth.sin(life * Mth.TWO_PI);
        float radius = span * (ember.radius() + .10f * life);
        float alpha = opacity * Math.min(1, life * 6) * Math.min(1, (1 - life) * 3);
        float size = ember.size() * Mth.clamp((float) Math.sqrt(height), .65f, 2.2f);
        size *= .8f + .2f * Mth.sin(life * Mth.PI);
        stack.pushPose();
        stack.translate(Mth.cos(angle) * radius, height * (.08f + ember.lift() + .62f * life),
                Mth.sin(angle) * radius);
        stack.mulPose(camera);
        stack.mulPose(Axis.ZP.rotation(.35f * Mth.sin(angle)));
        PoseStack.Pose pose = stack.last();
        vertex(out, pose, -size, 0, 0xc28543, alpha * .79f);
        vertex(out, pose, 0, -size * 2.5f, 0xc37932, alpha * .26f);
        vertex(out, pose, size, 0, 0xeab263, alpha * .79f);
        vertex(out, pose, 0, size * 1.45f, 0xffdda2, alpha);
        stack.popPose();
    }

    private static Ember[] createEmbers() {
        // A fixed set of phases means no entity RNG, particle packets or accumulated trails.
        var random = new Random(0x474f4c44L);
        Ember[] embers = new Ember[PROFILES[PROFILES.length - 1].embers()];
        for (int i = 0; i < embers.length; i++) {
            embers[i] = new Ember(random.nextDouble(), random.nextFloat() * Mth.TWO_PI,
                    .62f + random.nextFloat() * .49f, random.nextFloat() * .34f,
                    .013f + random.nextFloat() * .018f, 32 + random.nextInt(34));
        }
        return embers;
    }

    private static void vertex(VertexConsumer out, PoseStack.Pose pose, float x, float y,
                               int rgb, float alpha) {
        out.addVertex(pose, x, y, 0)
                .setColor(Math.round(alpha * 255) << 24 | rgb)
                .setUv(.5f, .5f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT)
                .setNormal(pose, 0, 0, 1);
    }

    private record Arc(int stage, float start, float end, float width, float height, float thickness, float alpha) {}
    private record Profile(float ribbonAlpha, float glowAlpha, float extent, int embers, float emberAlpha) {}
    private record Ember(double offset, float angle, float radius, float lift, float size, int period) {}
}
