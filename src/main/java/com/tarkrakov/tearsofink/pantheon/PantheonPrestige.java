package com.tarkrakov.tearsofink.pantheon;

import com.tarkrakov.tearsofink.TearsOfInk;
import com.tarkrakov.tearsofink.mixin.PantheonPlayerListAccessor;
import com.tarkrakov.tearsofink.prologue.DiaryEntries;
import com.tarkrakov.tearsofink.world.ModDimensions;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.world.InteractionHand;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.attachment.v1.AttachmentTarget;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.component.CustomData;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Awards are derived from the combat journal. The inventory and receipts share a player save. */
public final class PantheonPrestige {
    private static final String ATTACHMENT = "pantheon_prestige";
    private static final String TOKEN = "TearsOfInkTrophy";
    private static final AttachmentType<CompoundTag> DATA = AttachmentRegistry.<CompoundTag>builder()
            .persistent(CompoundTag.CODEC).copyOnDeath().buildAndRegister(TearsOfInk.id(ATTACHMENT));
    private static final Map<PrestigeReward, Item> TROPHIES = new HashMap<>();

    private PantheonPrestige() {}

    public static void registerItems() {
        for (PrestigeReward reward : PrestigeReward.ALL) {
            var item = new PrestigeTrophyItem(reward, new Item.Properties().stacksTo(1).fireResistant().rarity(Rarity.EPIC));
            TROPHIES.put(reward, Registry.register(BuiltInRegistries.ITEM, TearsOfInk.id(reward.trophyId()), item));
        }
    }

    static void init() {
        PrestigeSelection.init();
        PrestigeCosmetics.init();
        CommandRegistrationCallback.EVENT.register((dispatcher, access, environment) ->
                dispatcher.register(Commands.literal("pantheon").then(Commands.literal("recover_trophy")
                        .requires(source -> source.hasPermission(2))
                        .then(Commands.argument("player", EntityArgument.player())
                                .then(Commands.argument("boss", StringArgumentType.word())
                                        .suggests((ctx, builder) -> net.minecraft.commands.SharedSuggestionProvider.suggest(
                                                PrestigeReward.ALL.stream().map(PrestigeReward::id), builder))
                                        .executes(ctx -> {
                                            var player = EntityArgument.getPlayer(ctx, "player");
                                            var reward = PrestigeReward.find(StringArgumentType.getString(ctx, "boss"));
                                            if (reward != null && recover(player, reward)) return 1;
                                            ctx.getSource().sendFailure(Component.translatable(
                                                    "message.tears-of-ink.prestige.recovery_failed"));
                                            return 0;
                                        }))))));
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> deliverPending(handler.player));
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTickCount() % 40 == 0) server.getPlayerList().getPlayers().forEach(PantheonPrestige::deliverPending);
        });
    }

    private static void deliverPending(ServerPlayer player) {
        if (!player.isAlive() || player.isSpectator() || player.hasDisconnected()) return;
        for (PrestigeReward reward : PrestigeReward.ALL) {
            if (player.getInventory().getFreeSlot() < 0) return;
            String memory = reward.id() + "_legend_memory";
            boolean trophyOwed = !data(player).contains(reward.trophyId());
            Item projection = LegendMemories.item(reward);
            boolean memoryOwed = projection != null && !data(player).getBoolean(memory);
            if (!trophyOwed && !memoryOwed) continue;
            PantheonCombat.firstAscensionVictory(player.server, player.getUUID(), reward.trial()).ifPresent(win -> {
                if (trophyOwed) deliverTrophy(player, reward, win);
                if (memoryOwed) deliver(player, memory, net.minecraft.nbt.ByteTag.ONE, new ItemStack(projection));
            });
        }
    }

    private static boolean recover(ServerPlayer player, PrestigeReward reward) {
        if (!player.isAlive() || player.isSpectator() || opened(player, reward)
                || !data(player).contains(reward.trophyId())) return false;
        return PantheonCombat.firstAscensionVictory(player.server, player.getUUID(), reward.trial())
                .map(win -> deliverTrophy(player, reward, win)).orElse(false);
    }

    static boolean opened(ServerPlayer player, PrestigeReward reward) {
        return player.getAttachedOrElse(DiaryEntries.DATA, java.util.List.of()).contains(reward.page())
                && data(player).getCompound(reward.trophyId()).getBoolean("redeemed");
    }

    static boolean redeem(ServerPlayer player, InteractionHand hand, PrestigeReward reward) {
        if (!player.isAlive() || player.isSpectator() || PantheonCombat.observing(player)
                || !ModDimensions.hasLandsRules(player.level())) return false;
        ItemStack stack = player.getItemInHand(hand);
        CompoundTag receipt = data(player).getCompound(reward.trophyId());
        var custom = stack.get(DataComponents.CUSTOM_DATA);
        var win = PantheonCombat.firstAscensionVictory(player.server, player.getUUID(), reward.trial());
        if (!stack.is(TROPHIES.get(reward)) || receipt.getBoolean("redeemed") || custom == null || win.isEmpty()
                || !receipt.hasUUID("generation") || !receipt.hasUUID("owner") || !receipt.hasUUID("session")
                || !receipt.getUUID("owner").equals(player.getUUID())
                || !receipt.getUUID("session").equals(win.get().session())
                || !receipt.getString("trial").equals(win.get().trial().toString())
                || !receipt.equals(custom.copyTag().getCompound(TOKEN))) {
            player.sendSystemMessage(Component.translatable("message.tears-of-ink.prestige.invalid")
                    .withStyle(ChatFormatting.GRAY));
            return false;
        }
        CompoundTag before = player.getAttached(DATA);
        CompoundTag next = data(player).copy();
        next.getCompound(reward.trophyId()).putBoolean("redeemed", true);
        player.setAttached(DATA, next);
        ItemStack remainder = stack.copy();
        remainder.shrink(1);
        player.setItemInHand(hand, remainder);
        if (!DiaryEntries.unlockAndSave(player, true, () -> save(player, next, reward.page()), reward.page())) {
            player.setItemInHand(hand, stack);
            player.setAttached(DATA, before);
            return false;
        }
        player.sendSystemMessage(Component.translatable("message.tears-of-ink.prestige.opened",
                Component.translatable(reward.titleKey()), Component.translatable(reward.effectKey()))
                .withStyle(ChatFormatting.GOLD));
        return true;
    }

    static String selected(ServerPlayer player, String field) {
        String id = data(player).getString(field);
        PrestigeReward reward = PrestigeReward.find(id);
        return reward != null && opened(player, reward) ? id : "";
    }

    static boolean select(ServerPlayer player, String field, String id) {
        if (selected(player, field).equals(id)) return true;
        CompoundTag before = player.getAttached(DATA);
        CompoundTag next = data(player).copy();
        next.putString(field, id);
        player.setAttached(DATA, next);
        if (save(player, next, "")) return true;
        player.setAttached(DATA, before);
        return false;
    }

    private static boolean deliverTrophy(ServerPlayer player, PrestigeReward reward,
                                         PantheonCombat.FirstAscensionVictory win) {
        var stack = new ItemStack(TROPHIES.get(reward));
        var token = new CompoundTag();
        token.putUUID("owner", win.player());
        token.putString("trial", win.trial().toString());
        token.putUUID("session", win.session());
        token.putUUID("generation", UUID.randomUUID());
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.put(TOKEN, token));
        return deliver(player, reward.trophyId(), token, stack);
    }

    private static boolean deliver(ServerPlayer player, String id, net.minecraft.nbt.Tag receipt, ItemStack stack) {
        var inventory = player.getInventory();
        int slot = inventory.getFreeSlot();
        if (slot < 0) return false;
        CompoundTag before = player.getAttached(DATA);
        CompoundTag next = data(player).copy();
        next.put(id, receipt);
        inventory.setItem(slot, stack);
        player.setAttached(DATA, next);
        if (!save(player, next, "")) {
            inventory.setItem(slot, ItemStack.EMPTY);
            player.setAttached(DATA, before);
            return false;
        }
        inventory.setChanged();
        player.sendSystemMessage(Component.translatable("message.tears-of-ink.prestige.received", stack.getHoverName())
                .withStyle(ChatFormatting.GOLD));
        return true;
    }

    private static CompoundTag data(ServerPlayer player) {
        var data = player.getAttached(DATA);
        return data == null ? new CompoundTag() : data;
    }

    private static boolean save(ServerPlayer player, CompoundTag expected, String page) {
        var server = player.server;
        boolean host = server.isSingleplayerOwner(player.getGameProfile());
        try {
            ((PantheonPlayerListAccessor) server.getPlayerList()).tearsofink$savePantheonPlayer(player);
            if (host) server.saveAllChunks(true, true, true);
            var saved = PantheonRecovery.savedPlayerData(server, player.getUUID(), host);
            var attachments = saved.getCompound(AttachmentTarget.NBT_ATTACHMENT_KEY);
            if (expected.equals(attachments.getCompound(TearsOfInk.id(ATTACHMENT).toString()))
                    && (page.isEmpty() || attachments.getList(TearsOfInk.id("diary").toString(), net.minecraft.nbt.Tag.TAG_STRING)
                    .contains(net.minecraft.nbt.StringTag.valueOf(page)))) return true;
            TearsOfInk.LOGGER.warn("Missing saved prestige receipt for {}", player.getUUID());
        } catch (IOException | RuntimeException ex) {
            TearsOfInk.LOGGER.error("Cannot save prestige for {}", player.getUUID(), ex);
        }
        return false;
    }
}
