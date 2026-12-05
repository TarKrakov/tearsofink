package com.tarkrakov.tearsofink.client.pantheon;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.tarkrakov.tearsofink.TearsOfInk;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import org.joml.Quaternionf;

/** Soft, depth-tested external halo. No second opaque body pass or additive white light. */
public final class BossAscensionHalo {
    private static final ResourceLocation WHITE = TearsOfInk.id("textures/entity/aura/white.png");
    private static final int SEGMENTS = 40;
    private static final float[] OPACITY = {0, .16f, .26f, .42f};
    private static final float[] EXTENT = {0, 1, 1.10f, 1.23f};
    private static final float[] RADII = {0, .38f, .67f, .86f, 1};
    private static final float[] ALPHAS = {0, .10f, 1, .40f, 0};

    private BossAscensionHalo() {}

    public static void render(Mob boss, int stage, float strength, float partial, PoseStack stack,
                              MultiBufferSource buffers, Quaternionf camera) {
        if (stage < 1 || stage > 3 || boss.isInvisible() || boss.isRemoved() || strength <= 0) return;
        float pulse = 0.94f + 0.06f * Mth.sin((boss.tickCount + partial) * .09f);
        float opacity = OPACITY[stage] * Mth.clamp(strength, 0, 1) * pulse;
        float width = boss.getBbWidth() * .94f * EXTENT[stage];
        float height = boss.getBbHeight() * .65f * EXTENT[stage];
        stack.pushPose();
        stack.translate(0, boss.getBbHeight() * .50f, 0);
        stack.mulPose(camera);
        // Behind the body from this camera, so its original textures and effects stay readable.
        stack.translate(0, 0, -boss.getBbWidth() * .65f);
        VertexConsumer out = buffers.getBuffer(RenderType.entityTranslucentEmissive(WHITE));
        PoseStack.Pose pose = stack.last();
        for (int ring = 0; ring < RADII.length - 1; ring++) {
            for (int i = 0; i < SEGMENTS; i++) {
                float a = (float) (i * 2 * Math.PI / SEGMENTS);
                float b = (float) ((i + 1) * 2 * Math.PI / SEGMENTS);
                vertex(out, pose, width, height, ring, a, opacity);
                vertex(out, pose, width, height, ring + 1, a, opacity);
                vertex(out, pose, width, height, ring + 1, b, opacity);
                vertex(out, pose, width, height, ring, b, opacity);
            }
        }
        stack.popPose();
    }

    private static void vertex(VertexConsumer out, PoseStack.Pose pose, float width, float height,
                               int ring, float angle, float opacity) {
        float radius = RADII[ring];
        out.addVertex(pose, width * radius * Mth.cos(angle), height * radius * Mth.sin(angle), 0)
                .setColor(255, 174, 36, Math.round(255 * opacity * ALPHAS[ring]))
                .setUv(.5f, .5f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0)
                .setNormal(pose, 0, 0, 1);
    }
}
