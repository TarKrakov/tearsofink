package com.tarkrakov.tearsofink.weapon.forge;

import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;

/** Ordinary material repair, independent of sharpening and ammunition. */
public final class MaterialRepair {
    private MaterialRepair() {}

    public record Plan(ItemStack result, int[] consume) {}

    public static Plan plan(Container grid) {
        int receiverSlot = -1;
        ItemStack receiver = ItemStack.EMPTY;
        int size = grid.getContainerSize();
        for (int i = 0; i < size; i++) {
            ItemStack stack = grid.getItem(i);
            if (!stack.isDamageableItem()) continue;
            if (receiverSlot != -1 || stack.getCount() != 1 || !stack.isDamaged()) return null;
            receiverSlot = i;
            receiver = stack;
        }
        if (receiverSlot == -1) return null;

        // Validate every occupied material cell, even surplus cells.
        for (int i = 0; i < size; i++) {
            if (i == receiverSlot) continue;
            ItemStack material = grid.getItem(i);
            if (!material.isEmpty() && !receiver.getItem().isValidRepairItem(receiver, material)) return null;
        }

        int perUnit = receiver.getMaxDamage() / 4;
        if (perUnit <= 0) return null;
        int damage = receiver.getDamageValue();
        int[] consume = new int[size];
        consume[receiverSlot] = 1;
        for (int i = 0; i < size && damage > 0; i++) {
            if (i == receiverSlot) continue;
            int units = Math.min(grid.getItem(i).getCount(), 1 + (damage - 1) / perUnit);
            consume[i] = units;
            damage = Math.max(0, damage - units * perUnit);
        }
        if (damage == receiver.getDamageValue()) return null;
        ItemStack out = receiver.copyWithCount(1);
        out.setDamageValue(damage);
        return new Plan(out, consume);
    }
}
