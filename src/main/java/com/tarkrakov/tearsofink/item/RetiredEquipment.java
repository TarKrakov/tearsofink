package com.tarkrakov.tearsofink.item;

import com.tarkrakov.tearsofink.TearsOfInk;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;

import java.util.Set;

/** Reserved ordinary Ink equipment. Registry IDs remain readable in old saves. */
public final class RetiredEquipment {
    private static final Set<String> IDS = Set.of(
            "ink_seax",
            "ink_falchion",
            "ink_kriegsmesser",
            "ink_woven_hood",
            "ink_leather_jerkin",
            "ink_cloth_pants",
            "ink_travel_boots",
            "ink_kettle_hat",
            "ink_scale_armor",
            "ink_padded_leggings",
            "ink_high_boots",
            "ink_bascinet",
            "ink_plate_cuirass",
            "ink_plate_leggings",
            "ink_armored_boots",
            "ink_sword",
            "ink_greatsword");

    private RetiredEquipment() {}

    public static boolean contains(Item item) {
        var id = BuiltInRegistries.ITEM.getKey(item);
        return TearsOfInk.MOD_ID.equals(id.getNamespace()) && IDS.contains(id.getPath());
    }
}
