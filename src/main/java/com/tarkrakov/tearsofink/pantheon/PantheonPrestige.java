package com.tarkrakov.tearsofink.pantheon;

import com.tarkrakov.tearsofink.TearsOfInk;
import com.tarkrakov.tearsofink.mixin.PantheonPlayerListAccessor;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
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
            var item = new Item(new Item.Properties().stacksTo(1).fireResistant().rarity(Rarity.EPIC));
            TROPHIES.put(reward, Registry.register(BuiltInRegistries.ITEM, TearsOfInk.id(reward.trophyId()), item));
        }
    }

    static void init() {
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> deliverPending(handler.player));
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTickCount() % 40 == 0) server.getPlayerList().getPlayers().forEach(PantheonPrestige::deliverPending);
        });
    }

    private static void deliverPending(ServerPlayer player) {
        if (!player.isAlive() || player.isSpectator() || player.hasDisconnected()) return;
        for (PrestigeReward reward : PrestigeReward.ALL) {
            if (player.getInventory().getFreeSlot() < 0) return;
            if (data(player).contains(reward.trophyId())) continue;
            PantheonCombat.firstAscensionVictory(player.server, player.getUUID(), reward.trial())
                    .ifPresent(win -> deliverTrophy(player, reward, win));
        }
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

    private static boolean deliver(ServerPlayer player, String id, CompoundTag receipt, ItemStack stack) {
        var inventory = player.getInventory();
        int slot = inventory.getFreeSlot();
        if (slot < 0) return false;
        CompoundTag before = player.getAttached(DATA);
        CompoundTag next = data(player).copy();
        next.put(id, receipt);
        inventory.setItem(slot, stack);
        player.setAttached(DATA, next);
        if (!save(player, next)) {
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

    private static boolean save(ServerPlayer player, CompoundTag expected) {
        var server = player.server;
        boolean host = server.isSingleplayerOwner(player.getGameProfile());
        try {
            ((PantheonPlayerListAccessor) server.getPlayerList()).tearsofink$savePantheonPlayer(player);
            if (host) server.saveAllChunks(true, true, true);
            var saved = PantheonRecovery.savedPlayerData(server, player.getUUID(), host);
            if (expected.equals(saved.getCompound(net.fabricmc.fabric.api.attachment.v1.AttachmentTarget.NBT_ATTACHMENT_KEY)
                    .getCompound(TearsOfInk.id(ATTACHMENT).toString()))) return true;
            TearsOfInk.LOGGER.warn("Missing saved prestige receipt for {}", player.getUUID());
        } catch (IOException | RuntimeException ex) {
            TearsOfInk.LOGGER.error("Cannot save prestige for {}", player.getUUID(), ex);
        }
        return false;
    }
}
