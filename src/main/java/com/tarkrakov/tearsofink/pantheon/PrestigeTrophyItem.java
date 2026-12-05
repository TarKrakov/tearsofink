package com.tarkrakov.tearsofink.pantheon;

import com.tarkrakov.tearsofink.prologue.DiaryCollectibleItem;
import com.tarkrakov.tearsofink.world.ModDimensions;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

final class PrestigeTrophyItem extends DiaryCollectibleItem {
    private final PrestigeReward reward;

    PrestigeTrophyItem(PrestigeReward reward, Properties properties) {
        super(reward.page(), properties);
        this.reward = reward;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!ModDimensions.hasLandsRules(level)) return InteractionResultHolder.pass(stack);
        if (player instanceof ServerPlayer serverPlayer && !PantheonPrestige.redeem(serverPlayer, hand, reward)) {
            return InteractionResultHolder.fail(stack);
        }
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("message.tears-of-ink.prestige.personal").withStyle(ChatFormatting.GRAY));
    }
}
