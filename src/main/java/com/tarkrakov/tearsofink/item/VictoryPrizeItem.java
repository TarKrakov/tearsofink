package com.tarkrakov.tearsofink.item;

import com.tarkrakov.tearsofink.TearsOfInk;
import com.tarkrakov.tearsofink.pantheon.PantheonMode;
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

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** Personal Sanctuary reward. The trial is fixed by the server at award time. */
public final class VictoryPrizeItem extends Item {
    private static final String TRIAL = "VictoryTrial";
    private static final String MODE = "VictoryMode";
    private static final String LANG = "item.tears-of-ink.victory_prize.";

    public VictoryPrizeItem(Properties properties) { super(properties); }

    public static boolean supports(String trial) {
        return "orion_trial".equals(trial) || "berengar_trial".equals(trial) || "azatoth_trial".equals(trial);
    }

    public static ItemStack create(String trial) {
        return create(trial, PantheonMode.NORMAL);
    }

    public static ItemStack create(String trial, PantheonMode mode) {
        Objects.requireNonNull(mode);
        if (!supports(trial)) throw new IllegalArgumentException("Unknown victory trial " + trial);
        ItemStack stack = new ItemStack(ModItems.VICTORY_PRIZE);
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> {
            tag.putString(TRIAL, trial);
            // Keep Normal prizes stackable with existing bags.
            if (mode != PantheonMode.NORMAL) tag.putString(MODE, mode.id());
        });
        return stack;
    }

    private static String trial(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data == null ? "" : data.copyTag().getString(TRIAL);
    }

    static PantheonMode mode(ItemStack stack) {
        return mode(stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag());
    }

    private static PantheonMode mode(net.minecraft.nbt.CompoundTag data) {
        return data.contains(MODE) ? PantheonMode.byId(data.getString(MODE)) : PantheonMode.NORMAL;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        String trial = trial(stack);
        if (!supports(trial)) return InteractionResultHolder.fail(stack);
        if (!(player instanceof ServerPlayer sp) || !(level instanceof ServerLevel server))
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        var data = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        PantheonMode mode = mode(data);
        if (mode == null) {
            TearsOfInk.LOGGER.warn("Invalid victory prize mode {} for {}", data.get(MODE), trial);
            sp.displayClientMessage(Component.translatable(LANG + "invalid_mode"), true);
            return InteractionResultHolder.fail(stack);
        }
        LootTable table = server.getServer().reloadableRegistries().getLootTable(
                ResourceKey.create(Registries.LOOT_TABLE, TearsOfInk.id("gameplay/victory_prize_" + trial)));
        LootParams params = new LootParams.Builder(server)
                .withParameter(LootContextParams.ORIGIN, sp.position())
                .withParameter(LootContextParams.THIS_ENTITY, sp).create(LootContextParamSets.GIFT);
        List<ItemStack> drops = table.getRandomItems(params);
        if (drops.isEmpty()) return InteractionResultHolder.fail(stack);
        drops = applyMode(drops, mode);
        stack.shrink(1);
        for (ItemStack drop : drops) {
            sp.getInventory().add(drop);
            if (!drop.isEmpty()) sp.drop(drop, false);
        }
        level.playSound(null, sp.blockPosition(), SoundEvents.BUNDLE_DROP_CONTENTS, SoundSource.PLAYERS, 1f, 0.7f);
        return InteractionResultHolder.consume(sp.getItemInHand(hand));
    }

    private static final class ResourceRoll {
        final ItemStack stack;
        final int index, percent;
        int count;

        ResourceRoll(ItemStack stack, int index, int percent) {
            this.stack = stack;
            this.index = index;
            this.percent = percent;
        }
    }

    static List<ItemStack> applyMode(List<ItemStack> drops, PantheonMode mode) {
        if (mode == PantheonMode.NORMAL) return drops;
        List<ItemStack> result = new ArrayList<>();
        List<ResourceRoll> resources = new ArrayList<>();
        for (ItemStack drop : drops) {
            int percent = rewardPercent(drop.getItem(), mode);
            if (percent == 100 || drop.isEmpty()) {
                result.add(drop);
                continue;
            }
            ResourceRoll roll = resources.stream()
                    .filter(resource -> ItemStack.isSameItemSameComponents(resource.stack, drop))
                    .findFirst().orElse(null);
            if (roll == null) {
                roll = new ResourceRoll(drop, result.size(), percent);
                resources.add(roll);
                result.add(drop);
            }
            roll.count += drop.getCount();
        }
        // Replace the first occurrence of each resource, starting with the last result index.
        for (ResourceRoll roll : resources.reversed()) {
            int count = PantheonMode.scaledCount(roll.count, roll.percent);
            int index = roll.index;
            result.remove(index);
            while (count > 0) {
                int size = Math.min(count, roll.stack.getMaxStackSize());
                result.add(index++, roll.stack.copyWithCount(size));
                count -= size;
            }
        }
        return result;
    }

    private static int rewardPercent(Item item, PantheonMode mode) {
        if (item == ModItems.PIGMENT) return mode.pigmentPercent();
        if (item == ModItems.INK) return mode.inkPercent();
        if (item == ModItems.BLOOD_CLOT) return mode.bloodPercent();
        if (item == ModItems.ASPHODA || item == ModItems.RAW_PALE_METAL || item == ModItems.RAW_BLOOD_METAL
                || item == ModItems.RAW_INK_METAL) return mode.resourcePercent();
        return 100;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        String trial = trial(stack);
        if (supports(trial)) {
            tooltip.add(Component.translatable(LANG + trial).withStyle(ChatFormatting.GOLD));
            PantheonMode mode = mode(stack);
            tooltip.add(Component.translatable(mode == null ? LANG + "invalid_mode" : mode.translationKey())
                    .withStyle(mode == null ? ChatFormatting.RED : ChatFormatting.GRAY));
            if (mode != null) tooltip.add(Component.translatable(LANG + "open").withStyle(ChatFormatting.GRAY));
        } else tooltip.add(Component.translatable(LANG + "invalid").withStyle(ChatFormatting.GRAY));
    }
}
