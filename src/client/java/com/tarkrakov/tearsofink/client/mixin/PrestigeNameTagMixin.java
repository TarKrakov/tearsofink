package com.tarkrakov.tearsofink.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.tarkrakov.tearsofink.client.pantheon.PrestigeClient;
import com.tarkrakov.tearsofink.client.pantheon.PrestigeGlyphs;
import com.tarkrakov.tearsofink.world.ModDimensions;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityAttachment;
import net.minecraft.world.scores.DisplaySlot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerRenderer.class)
abstract class PrestigeNameTagMixin extends LivingEntityRenderer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    protected PrestigeNameTagMixin(EntityRendererProvider.Context context, PlayerModel<AbstractClientPlayer> model, float shadow) {
        super(context, model, shadow);
    }

    @Inject(method = "render(Lnet/minecraft/client/player/AbstractClientPlayer;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At("TAIL"))
    private void tearsofink$prestigeGlyphs(AbstractClientPlayer player, float yaw, float partial, PoseStack stack,
                                          MultiBufferSource buffers, int light, CallbackInfo ci) {
        PrestigeGlyphs.render(player, partial, stack, buffers);
    }

    @Inject(method = "renderNameTag(Lnet/minecraft/client/player/AbstractClientPlayer;Lnet/minecraft/network/chat/Component;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;IF)V",
            at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;popPose()V"))
    private void tearsofink$prestigeNameTag(AbstractClientPlayer player, Component name, PoseStack stack,
                                           MultiBufferSource buffers, int light, float partial, CallbackInfo ci) {
        var client = Minecraft.getInstance();
        if (client.player == null || player == client.player || player.isInvisible() || player.isSpectator()
                || !ModDimensions.hasLandsRules(player.level()) || !shouldShowName(player)) return;
        var reward = PrestigeClient.active(player, false);
        if (reward == null) return;
        var anchor = player.getAttachments().getNullable(EntityAttachment.NAME_TAG, 0, player.getViewYRot(partial));
        if (anchor == null) return;
        double distance = entityRenderDispatcher.distanceToSqr(player);
        if (distance > 4096) return;
        boolean score = distance < 100 && player.getScoreboard().getDisplayObjective(DisplaySlot.BELOW_NAME) != null;
        float offset = score ? 0.53f : .27f;
        if ("deadmau5".equals(name.getString()) && !score) offset -= .25f;

        var title = Component.translatable(reward.titleKey());
        var font = getFont();
        int background = (int) (client.options.getBackgroundOpacity(.25f) * 255) << 24;
        stack.pushPose();
        stack.translate(anchor.x, anchor.y + .5, anchor.z);
        stack.mulPose(entityRenderDispatcher.cameraOrientation());
        stack.translate(0, -offset, 0);
        stack.scale(.019f, -.019f, .019f);
        font.drawInBatch(title, -font.width(title) / 2f, 0, 0xFFEAC977, false, stack.last().pose(),
                buffers, Font.DisplayMode.NORMAL, background, light);
        stack.popPose();
    }
}
