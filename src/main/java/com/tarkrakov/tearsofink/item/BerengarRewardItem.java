package com.tarkrakov.tearsofink.item;

import com.mojang.serialization.Codec;
import com.tarkrakov.tearsofink.TearsOfInk;
import com.tarkrakov.tearsofink.ink.InkData;
import com.tarkrakov.tearsofink.ink.InkPowers;
import com.tarkrakov.tearsofink.mixin.PantheonPlayerListAccessor;
import com.tarkrakov.tearsofink.vow.Vow;
import com.tarkrakov.tearsofink.vow.Vows;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;

import java.util.List;

/** Personal, once-per-character story reward. The repeatable victory bag is independent. */
public final class BerengarRewardItem extends Item {
    public static final int SOUL_REWARD = 10, INK_REWARD = 15, SOUL_STEPS = 1;
    private static final String BOSS = "berengar";
    private static final String OWNER = "BerengarRewardOwner";
    private static final String MSG = "message.tears-of-ink.berengar_reward.";
    private static final AttachmentType<Boolean> ISSUED = AttachmentRegistry.<Boolean>builder()
            .persistent(Codec.BOOL).copyOnDeath().initializer(() -> false)
            .buildAndRegister(TearsOfInk.id("berengar_reward_issued"));
    private final Vow path;

    public BerengarRewardItem(Vow path, Properties properties) {
        super(properties);
        this.path = path;
    }

    /** True when delivered/already issued; false means retry (offline/full inventory). */
    public static boolean deliver(ServerPlayer player) {
        if (player.getAttachedOrCreate(ISSUED)) return true;
        if (!player.isAlive() || player.hasDisconnected() || player.isSpectator() || player.isCreative()) return false;
        Vow vow = Vows.vow(player);
        if (vow != Vow.SOUL && vow != Vow.INK) return false;
        ItemStack reward = new ItemStack(vow == Vow.SOUL ? ModItems.SEAL_OF_RESOLVE : ModItems.INK_HEART);
        CustomData.update(DataComponents.CUSTOM_DATA, reward, tag -> tag.putUUID(OWNER, player.getUUID()));
        if (player.getInventory().getFreeSlot() < 0) return false;
        if (!player.getInventory().add(reward) || !reward.isEmpty()) return false;
        player.setAttached(ISSUED, true);
        savePlayer(player);
        player.sendSystemMessage(Component.translatable(MSG + "received").withStyle(ChatFormatting.GOLD));
        return true;
    }

    private static void savePlayer(ServerPlayer player) {
        ((PantheonPlayerListAccessor) player.serverLevel().getServer().getPlayerList()).tearsofink$savePantheonPlayer(player);
    }

    private static InteractionResultHolder<ItemStack> reject(ServerPlayer player, ItemStack stack, String reason) {
        player.sendSystemMessage(Component.translatable(MSG + reason).withStyle(ChatFormatting.GRAY));
        return InteractionResultHolder.fail(stack);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!(player instanceof ServerPlayer sp)) return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        if (!sp.isAlive() || sp.isSpectator() || sp.isCreative()) return InteractionResultHolder.fail(stack);
        if (!InkPowers.get(sp).inside()) return reject(sp, stack, "outside");
        if (Vows.vow(sp) != path) return reject(sp, stack, "wrong_vow");
        CustomData custom = stack.get(DataComponents.CUSTOM_DATA);
        var owner = custom == null ? null : custom.copyTag();
        if (owner == null || !owner.hasUUID(OWNER) || !sp.getUUID().equals(owner.getUUID(OWNER))
                || !sp.getAttachedOrCreate(ISSUED)) return reject(sp, stack, "not_owner");
        String key = path == Vow.SOUL ? BOSS : "heart:" + BOSS;
        if (Vows.get(sp).awakenings().contains(key)) return reject(sp, stack, "used");

        InkData before = InkPowers.get(sp);
        boolean applied;
        if (path == Vow.SOUL) {
            int amount = Math.min(SOUL_REWARD, InkData.SOUL_CAP - InkData.SOUL_START - before.extra());
            if (amount <= 0) return reject(sp, stack, "full");
            applied = Vows.awaken(sp, BOSS, amount);
        } else {
            int amount = Math.min(INK_REWARD, InkData.INK_CAP - before.inkMax());
            if (amount <= 0) return reject(sp, stack, "full");
            if (before.sold() + before.taint() + SOUL_STEPS > (InkData.SOUL_START - InkData.SOUL_MIN) / InkData.SOUL_STEP)
                return reject(sp, stack, "soul_floor");
            applied = Vows.heart(sp, BOSS, amount, SOUL_STEPS);
        }
        if (!applied) return reject(sp, stack, "used");
        stack.shrink(1);
        savePlayer(sp);
        return InteractionResultHolder.consume(sp.getItemInHand(hand));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(MSG + (path == Vow.SOUL ? "seal_hint" : "heart_hint"))
                .withStyle(path == Vow.SOUL ? ChatFormatting.AQUA : ChatFormatting.DARK_PURPLE));
        tooltip.add(Component.translatable(MSG + "personal").withStyle(ChatFormatting.GRAY));
    }
}
