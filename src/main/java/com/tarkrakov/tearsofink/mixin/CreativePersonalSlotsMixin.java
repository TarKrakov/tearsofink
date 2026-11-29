package com.tarkrakov.tearsofink.mixin;

import com.tarkrakov.tearsofink.prologue.PersonalSlots;
import com.tarkrakov.tearsofink.weapon.combat.WeaponLoadouts;
import net.minecraft.network.protocol.PacketUtils;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.network.protocol.game.ServerboundSetCreativeModeSlotPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Vanilla creative sync normally only accepts slot numbers 1..45.
 * Accept our real extra slots only in the permitted dimension, with their
 * existing server-side type, count, and immutability rules. */
@Mixin(ServerGamePacketListenerImpl.class)
public abstract class CreativePersonalSlotsMixin {
    @Shadow public ServerPlayer player;

    @Inject(method = "handleSetCreativeModeSlot", at = @At("HEAD"), cancellable = true)
    private void tearsofink$creativeExtraSlot(ServerboundSetCreativeModeSlotPacket packet, CallbackInfo ci) {
        int index = packet.slotNum();
        if (index < PersonalSlots.INVENTORY_MENU_START || index >= WeaponLoadouts.MENU_START + 2) return;
        PacketUtils.ensureRunningOnSameThread(packet, (ServerGamePacketListenerImpl)(Object)this, player.serverLevel());
        ci.cancel();
        var inventory = player.inventoryMenu;
        if (!player.isCreative() || player.containerMenu != inventory || index >= inventory.slots.size()) return;
        var slot = inventory.getSlot(index);
        ItemStack stack = packet.itemStack();
        if (!PersonalSlots.fullPanel(player) || !slot.isActive() || !slot.mayPickup(player)
                || (!stack.isEmpty() && (stack.getCount() != 1
                    || !stack.isItemEnabled(player.level().enabledFeatures()) || !slot.mayPlace(stack)))) {
            player.connection.send(new ClientboundContainerSetSlotPacket(inventory.containerId,
                    inventory.incrementStateId(), index, slot.getItem().copy()));
            return;
        }
        slot.setByPlayer(stack.copy());
        inventory.setRemoteSlot(index, slot.getItem().copy());
        inventory.broadcastChanges();
    }
}
