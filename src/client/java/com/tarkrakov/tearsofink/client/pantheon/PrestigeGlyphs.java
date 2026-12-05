package com.tarkrakov.tearsofink.client.pantheon;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.tarkrakov.tearsofink.TearsOfInk;
import com.tarkrakov.tearsofink.pantheon.PrestigeCosmetics;
import com.tarkrakov.tearsofink.pantheon.PrestigeReward;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;

public final class PrestigeGlyphs {
    private static final RenderType GLYPH = RenderType.entityTranslucent(
            TearsOfInk.id("textures/effect/azatoth/magic_glyph.png"));

    private PrestigeGlyphs() {}

    public static void render(AbstractClientPlayer player, float partial, PoseStack stack, MultiBufferSource buffers) {
        var client = Minecraft.getInstance();
        if (client.player == null || client.options.particles().get() == ParticleStatus.MINIMAL
                || !PrestigeCosmetics.visibleTo(player, client.player)
                || PrestigeClient.active(player, true) != PrestigeReward.AZATOTH) return;
        float age = Math.floorMod(player.level().getGameTime() + player.getId() * 19L, 108) + partial;
        if (age >= 25) return;

        int alpha = Math.round(160 * Math.min(Mth.clamp(age / 6, 0, 1), Mth.clamp((25 - age) / 8, 0, 1)));
        int count = client.options.particles().get() == ParticleStatus.DECREASED ? 1 : 2;
        var out = buffers.getBuffer(GLYPH);
        for (int i = 0; i < count; i++) {
            float angle = age * .11f + i * Mth.PI;
            stack.pushPose();
            stack.translate(Mth.cos(angle) * .65f, .95f + i * .29f + Mth.sin(angle) * .09f, Mth.sin(angle) * .65f);
            stack.mulPose(client.getEntityRenderDispatcher().cameraOrientation());
            stack.mulPose(Axis.ZP.rotation(angle * .4f));
            var pose = stack.last();
            vertex(out, pose, -.13f, .13f, 0, 0, alpha);
            vertex(out, pose, -.13f, -.13f, 0, 1, alpha);
            vertex(out, pose, .13f, -.13f, 1, 1, alpha);
            vertex(out, pose, .13f, .13f, 1, 0, alpha);
            stack.popPose();
        }
    }

    private static void vertex(VertexConsumer out, PoseStack.Pose pose, float x, float y, float u, float v, int alpha) {
        out.addVertex(pose, x, y, 0).setColor(208, 186, 239, alpha).setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0, 0, 1);
    }
}
