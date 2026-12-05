package com.tarkrakov.tearsofink.item;

import com.tarkrakov.tearsofink.prologue.DiaryEntries;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

final class HowlingShardItem extends Item {
    private final String page;

    HowlingShardItem(int number, Properties properties) {
        super(properties);
        page = "collection_howling_shard_" + number;
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity wearer, int slot, boolean selected) {
        if (wearer instanceof ServerPlayer player && player.tickCount % 20 == 0 && player.isAlive()
                && !player.isSpectator() && !player.getAttachedOrElse(DiaryEntries.DATA, List.of()).contains(page))
            DiaryEntries.unlock(player, page);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("item.tears-of-ink.howling_shard.diary").withStyle(ChatFormatting.GRAY));
    }
}
