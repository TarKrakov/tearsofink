package com.tarkrakov.tearsofink.client.entity.berengar;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.tarkrakov.tearsofink.TearsOfInk;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Textures and world-space drawing for Berengar's second phase. */
public final class BerengarPhaseTwoVisuals {
    public static final ResourceLocation PHASE_TWO_TEXTURE = texture("entity/berengar_phase2");

    private static final ResourceLocation SLASH = texture("effect/berengar/ink_slash");
    private static final ResourceLocation RING = texture("effect/berengar/ink_burst_ring");
    private static final ResourceLocation SPATTER = texture("effect/berengar/ink_burst_spatter");
    private static final Vec3 WORLD_UP = new Vec3(0, 1, 0);
    private static final int SLASH_STRIPS = 6;
    private static final int BURST_FRAMES = 4;
    private static final int SPLASHES = 7;

    private BerengarPhaseTwoVisuals() {}

    public enum Strike {
        RIGHT, LEFT, DOUBLE_DOWN
    }

    /**
     * Draws at the travelling effect's interpolated center in the current pose.
     * Direction is in world axes, size is the sprite height in blocks, and progress runs from 0 to 1.
     */
    public static void renderSlash(PoseStack pose, MultiBufferSource buffers, Vec3 direction,
                                   Strike strike, float size, float progress, int light) {
        Vec3 forward = direction.normalize();
        float age = Mth.clamp(progress, 0, 1);
        if (forward.lengthSqr() == 0 || size <= 0 || age >= 1) return;

        Vec3 referenceUp = Math.abs(forward.y) > 0.99 ? new Vec3(0, 0, 1) : WORLD_UP;
        Vec3 right = referenceUp.cross(forward).normalize();
        Vec3 up = forward.cross(right);
        float extent = size * Mth.lerp(age, 0.76f, 1.06f) / 2;
        float width = extent * (strike == Strike.DOUBLE_DOWN ? 1.14f : 0.94f);
        int alpha = fade(age, 0.59f);
        AtlasFrame frame = new AtlasFrame(strike == Strike.DOUBLE_DOWN ? 1 : 0, 2);
        boolean mirror = strike == Strike.LEFT;

        PoseStack.Pose matrix = pose.last();
        VertexConsumer out = buffers.getBuffer(RenderType.entityTranslucent(SLASH));
        for (int i = 0; i < SLASH_STRIPS; i++) {
            float a = i / (float) SLASH_STRIPS;
            float b = (i + 1) / (float) SLASH_STRIPS;
            Vec3 from = slashColumn(right, forward, width, a);
            Vec3 to = slashColumn(right, forward, width, b);
            Vec3 normal = to.subtract(from).cross(up).normalize();
            float u = frame.u(mirror ? 1 - a : a);
            float nextU = frame.u(mirror ? 1 - b : b);
            Vec3 height = up.scale(extent);
            quad(out, matrix, from.add(height), from.subtract(height), to.subtract(height), to.add(height),
                    normal, u, nextU, alpha, light);
        }
    }

    /**
     * Draws from the transition's fixed ground origin in the current pose.
     * Radius is the visual spread in blocks and progress runs from 0 to 1.
     */
    public static void renderBurst(PoseStack pose, MultiBufferSource buffers, float radius,
                                   float progress, int light) {
        float age = Mth.clamp(progress, 0, 1);
        if (radius <= 0 || age >= 1) return;

        float spread = 1 - (1 - age) * (1 - age);
        float edge = radius * Mth.lerp(spread, 0.31f, 1);
        // The painted ring stops short of the sprite's edges.
        float extent = edge * 1.28f;
        int alpha = fade(age, 0.48f);
        int index = Math.min(BURST_FRAMES - 1, (int) (age * BURST_FRAMES));
        AtlasFrame frame = new AtlasFrame(index, BURST_FRAMES);
        float lift = 0.025f;
        PoseStack.Pose matrix = pose.last();

        quad(buffers.getBuffer(RenderType.entityTranslucent(RING)), matrix,
                new Vec3(-extent, lift, -extent), new Vec3(-extent, lift, extent),
                new Vec3(extent, lift, extent), new Vec3(extent, lift, -extent),
                WORLD_UP, frame.u(0), frame.u(1), alpha, light);

        VertexConsumer out = buffers.getBuffer(RenderType.entityTranslucent(SPATTER));
        for (int i = 0; i < SPLASHES; i++) {
            double angle = ((i + 0.27 * (i % 3)) / SPLASHES) * (2 * Math.PI);
            Vec3 outward = new Vec3(Math.cos(angle), 0, Math.sin(angle));
            float reach = edge * (0.63f + 0.08f * (i % 3));
            float height = radius * (0.29f + 0.055f * (i % 3)) * Mth.lerp(spread, 0.8f, 1.32f);
            Vec3 side = WORLD_UP.cross(outward).scale(height * 0.49f);
            Vec3 bottom = outward.scale(reach).add(0, lift + radius * age * 0.085f, 0);
            Vec3 top = bottom.add(outward.scale(height * 0.35f)).add(0, height, 0);
            Vec3 normal = side.cross(top.subtract(bottom)).normalize();
            boolean mirror = i % 2 == 1;
            quad(out, matrix, top.subtract(side), bottom.subtract(side), bottom.add(side), top.add(side),
                    normal, frame.u(mirror ? 1 : 0), frame.u(mirror ? 0 : 1), alpha, light);
        }
    }

    private static Vec3 slashColumn(Vec3 right, Vec3 forward, float width, float column) {
        float across = 2 * column - 1;
        return right.scale(width * across).add(forward.scale(width * 0.43f * (1 - across * across)));
    }

    private static int fade(float progress, float start) {
        return Math.round(255 * (1 - Mth.clamp((progress - start) / (1 - start), 0, 1)));
    }

    private static void quad(VertexConsumer out, PoseStack.Pose pose, Vec3 topLeft, Vec3 bottomLeft,
                             Vec3 bottomRight, Vec3 topRight, Vec3 normal, float u, float nextU,
                             int alpha, int light) {
        vertex(out, pose, topLeft, normal, u, AtlasFrame.INSET, alpha, light);
        vertex(out, pose, bottomLeft, normal, u, 1 - AtlasFrame.INSET, alpha, light);
        vertex(out, pose, bottomRight, normal, nextU, 1 - AtlasFrame.INSET, alpha, light);
        vertex(out, pose, topRight, normal, nextU, AtlasFrame.INSET, alpha, light);
    }

    private static void vertex(VertexConsumer out, PoseStack.Pose pose, Vec3 p, Vec3 normal,
                               float u, float v, int alpha, int light) {
        out.addVertex(pose, (float) p.x, (float) p.y, (float) p.z).setColor(255, 255, 255, alpha)
                .setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light)
                .setNormal(pose, (float) normal.x, (float) normal.y, (float) normal.z);
    }

    private static ResourceLocation texture(String name) {
        return TearsOfInk.id("textures/" + name + ".png");
    }

    private record AtlasFrame(int index, int count) {
        private static final float INSET = 0.5f / 128;

        float u(float column) {
            return (index + Mth.lerp(column, INSET, 1 - INSET)) / count;
        }
    }
}
