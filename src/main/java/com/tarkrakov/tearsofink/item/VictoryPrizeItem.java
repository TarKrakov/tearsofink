package com.tarkrakov.tearsofink.item;

import com.tarkrakov.tearsofink.TearsOfInk;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

import java.util.List;

/** Personal Sanctuary reward. The trial is fixed by the server at award time. */
public final class VictoryPrizeItem extends Item {
    private static final String TRIAL = "VictoryTrial";
    private static final String LANG = "item.tears-of-ink.victory_prize.";

    public VictoryPrizeItem(Properties properties) { super(properties); }

    public static boolean supports(String trial) {
        return "orion_trial".equals(trial) || "berengar_trial".equals(trial) || "azatoth_trial".equals(trial);
    }

    public static ItemStack create(String trial) {
        if (!supports(trial)) throw new IllegalArgumentException("Unknown victory trial " + trial);
        ItemStack stack = new ItemStack(ModItems.VICTORY_PRIZE);
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putString(TRIAL, trial));
        return stack;
    }

    private static String trial(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data == null ? "" : data.copyTag().getString(TRIAL);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        String trial = trial(stack);
        if (!supports(trial)) return InteractionResultHolder.fail(stack);
        if (!(player instanceof ServerPlayer sp) || !(level instanceof ServerLevel server))
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        LootTable table = server.getServer().reloadableRegistries().getLootTable(
                ResourceKey.create(Registries.LOOT_TABLE, TearsOfInk.id("gameplay/victory_prize_" + trial)));
        LootParams params = new LootParams.Builder(server)
                .withParameter(LootContextParams.ORIGIN, sp.position())
                .withParameter(LootContextParams.THIS_ENTITY, sp).create(LootContextParamSets.GIFT);
        List<ItemStack> drops = table.getRandomItems(params);
        if (drops.isEmpty()) return InteractionResultHolder.fail(stack);
        stack.shrink(1);
        for (ItemStack drop : drops) {
            sp.getInventory().add(drop);
            if (!drop.isEmpty()) sp.drop(drop, false);
        }
        level.playSound(null, sp.blockPosition(), SoundEvents.BUNDLE_DROP_CONTENTS, SoundSource.PLAYERS, 1f, 0.7f);
        return InteractionResultHolder.consume(sp.getItemInHand(hand));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        String trial = trial(stack);
        if (supports(trial)) {
            tooltip.add(Component.translatable(LANG + trial).withStyle(ChatFormatting.GOLD));
            tooltip.add(Component.translatable(LANG + "open").withStyle(ChatFormatting.GRAY));
        } else tooltip.add(Component.translatable(LANG + "invalid").withStyle(ChatFormatting.GRAY));
    }
}
