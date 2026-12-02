package com.tarkrakov.tearsofink.item;

import com.tarkrakov.tearsofink.ink.InkPowers;
import com.tarkrakov.tearsofink.ink.SoulPenalty;
import com.tarkrakov.tearsofink.world.ModDimensions;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.WeakHashMap;

/** Server-owned faction passives. No stored buffs; changing gear immediately changes eligibility. */
public final class HunterArmorEffects {
    private static final List<EquipmentSlot> SLOTS = List.of(
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET);
    // A sweep/AOE or simultaneous pellets cannot grant one reward per target.
    private static final WeakHashMap<ServerPlayer, Integer> LAST_INK_TICK = new WeakHashMap<>();
    private HunterArmorEffects() {}

    public static boolean fullSet(LivingEntity player, HunterArmorItem.Faction faction) {
        for (EquipmentSlot slot : SLOTS) {
            ItemStack stack = player.getItemBySlot(slot);
            if (!(stack.getItem() instanceof HunterArmorItem item)
                    || item.faction() != faction || item.getEquipmentSlot() != slot) return false;
        }
        return true;
    }

    private static boolean active(ServerPlayer player, HunterArmorItem.Faction faction) {
        return player.isAlive() && !player.isSpectator()
                && ModDimensions.hasLandsRules(player.level()) && InkPowers.get(player).inside()
                && fullSet(player, faction);
    }

    public static float weaponInkCost(ServerPlayer player, float cost) {
        return HunterArmorTuning.inkCost(cost, active(player, HunterArmorItem.Faction.SPIRE));
    }

    public static void tick(ServerPlayer player) {
        if (player.tickCount % HunterArmorTuning.BLOOD_INTERVAL != 0
                || player.getHealth() >= player.getMaxHealth()
                || !active(player, HunterArmorItem.Faction.BLOOD)) return;
        player.heal(HunterArmorTuning.BLOOD_HEAL * SoulPenalty.multiplier(player));
    }

    /** Called only after real weapon damage, including absorbed damage. Returns whether the set earned ink. */
    public static boolean onWeaponHit(ServerPlayer player, LivingEntity target, float healthBefore, float absorptionBefore) {
        if (target == player || target.isAlliedTo(player) || target.isSpectator()
                || (target instanceof net.minecraft.world.entity.OwnableEntity own
                    && player.getUUID().equals(own.getOwnerUUID()))
                || (target.getHealth() >= healthBefore && target.getAbsorptionAmount() >= absorptionBefore)
                || !active(player, HunterArmorItem.Faction.INK)) return false;
        var data = InkPowers.get(player);
        if (data.ink() >= data.inkMax()) return false;
        int now = player.server.getTickCount();
        if (LAST_INK_TICK.getOrDefault(player, Integer.MIN_VALUE) == now) return false;
        LAST_INK_TICK.put(player, now);
        InkPowers.update(player, data.withInk(data.ink() + HunterArmorTuning.INK_PER_HIT));
        return true;
    }
}
