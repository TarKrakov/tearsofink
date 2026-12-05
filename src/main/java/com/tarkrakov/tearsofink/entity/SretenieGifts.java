package com.tarkrakov.tearsofink.entity;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.tarkrakov.tearsofink.TearsOfInk;
import com.tarkrakov.tearsofink.item.ModItems;
import com.tarkrakov.tearsofink.prologue.DiaryEntries;
import com.tarkrakov.tearsofink.world.InkLandsLayout;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Receipt and pending inventory insertion live in the same player save as the item. */
final class SretenieGifts {
    private static final long RECOVERY_TICKS = 72_000;
    private static final Claim EMPTY = new Claim(-1, false, false);
    private static final List<Claim> INITIAL = Collections.nCopies(InkLandsLayout.ROADS, EMPTY);

    record Claim(long awardedAt, boolean restored, boolean pending) {
        static final Codec<Claim> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.LONG.fieldOf("awarded_at").forGetter(Claim::awardedAt),
                Codec.BOOL.fieldOf("restored").forGetter(Claim::restored),
                Codec.BOOL.fieldOf("pending").forGetter(Claim::pending)
        ).apply(instance, Claim::new));

        boolean eligible(long time) {
            return !pending && (awardedAt < 0 || !restored && time - awardedAt >= RECOVERY_TICKS);
        }

        Claim award(long time) {
            return new Claim(time, awardedAt >= 0, true);
        }

        Claim delivered() { return new Claim(awardedAt, restored, false); }
    }

    private static final AttachmentType<List<Claim>> RECEIPTS = AttachmentRegistry.<List<Claim>>builder()
            .persistent(Claim.CODEC.listOf()).initializer(() -> INITIAL).copyOnDeath()
            .buildAndRegister(TearsOfInk.id("sretenie_shard_receipts"));

    private SretenieGifts() {}

    static void init() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTickCount() % 20 != 0) return;
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                if (!player.isAlive() || player.isSpectator()) continue;
                List<Claim> receipts = player.getAttachedOrElse(RECEIPTS, INITIAL);
                for (int id = 0; id < INITIAL.size(); id++) {
                    if (get(receipts, id).pending()) deliver(player, id);
                }
            }
        });
    }

    private static Claim get(List<Claim> receipts, int id) {
        return id < receipts.size() ? receipts.get(id) : EMPTY;
    }

    private static void write(ServerPlayer player, List<Claim> before, int id, Claim record) {
        List<Claim> after = new ArrayList<>(INITIAL);
        for (int i = 0; i < Math.min(before.size(), after.size()); i++) after.set(i, before.get(i));
        after.set(id, record);
        player.setAttached(RECEIPTS, List.copyOf(after));
    }

    private static boolean owns(ServerPlayer player, Item item) {
        if (player.getInventory().contains(new ItemStack(item))) return true;
        var ender = player.getEnderChestInventory();
        for (int i = 0; i < ender.getContainerSize(); i++) {
            if (ender.getItem(i).is(item)) return true;
        }
        // A carried crafting grid/cursor must not count as a loss.
        var menu = player.containerMenu;
        return menu.getCarried().is(item) || menu.slots.stream().anyMatch(slot -> slot.getItem().is(item));
    }

    static boolean eligible(ServerPlayer player, int id) {
        if (id < 0 || id >= INITIAL.size() || !player.isAlive() || player.isSpectator()) return false;
        Claim claim = get(player.getAttachedOrElse(RECEIPTS, INITIAL), id);
        return claim.eligible(player.level().getGameTime())
                && !owns(player, ModItems.SRETENIE_SHARDS.get(id)) && !owns(player, ModItems.HOWLING_AMULET);
    }

    static boolean offer(ServerPlayer player, int id) {
        if (!eligible(player, id)) return false;
        List<Claim> receipts = player.getAttachedOrElse(RECEIPTS, INITIAL);
        write(player, receipts, id, get(receipts, id).award(player.level().getGameTime()));
        if (!deliver(player, id)) {
            player.displayClientMessage(Component.translatable("message.tears-of-ink.sretenie_gift_pending"), true);
        }
        return true;
    }

    private static boolean deliver(ServerPlayer player, int id) {
        List<Claim> before = player.getAttachedOrElse(RECEIPTS, INITIAL);
        Claim claim = get(before, id);
        if (!claim.pending() || !player.isAlive() || player.isSpectator()) return false;
        ItemStack shard = new ItemStack(ModItems.SRETENIE_SHARDS.get(id));
        if (player.getInventory().getFreeSlot() < 0) return false;
        // Never drop or assign the stack to a second player. A full inventory
        // leaves it in the server receipt and it survives deaths, travel and logout.
        if (!player.getInventory().add(shard) || !shard.isEmpty() && !player.isCreative()) return false;
        write(player, before, id, claim.delivered());
        DiaryEntries.unlock(player, page(id));
        player.displayClientMessage(Component.translatable("message.tears-of-ink.sretenie_gift", shardName(id)), true);
        return true;
    }

    static String page(int id) { return "collection_howling_shard_" + (id + 1); }

    private static Component shardName(int id) { return ModItems.SRETENIE_SHARDS.get(id).getDefaultInstance().getHoverName(); }
}
