package com.tarkrakov.tearsofink.item;

import com.tarkrakov.tearsofink.TearsOfInk;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ArmorItem.Type;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ArmorMaterials;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.ArrayList;
import java.util.List;

/** Wearable NPC-derived hunter sets. Acquisition is a separate design decision. */
final class ModHunterArmor {
    private static final List<Item> ITEMS = new ArrayList<>();
    private ModHunterArmor() {}

    static void init() {
        for (HunterArmorItem.Faction faction : HunterArmorItem.Faction.values()) registerSet(faction);
    }

    static List<Item> items() { return List.copyOf(ITEMS); }

    private static void registerSet(HunterArmorItem.Faction faction) {
        ArmorMaterial fallback = ArmorMaterials.IRON.value();
        var weight = OrdinaryArmorItem.Weight.HUNTER;
        var material = Registry.registerForHolder(BuiltInRegistries.ARMOR_MATERIAL,
                TearsOfInk.id(faction.id() + "_hunter"),
                new ArmorMaterial(weight.defense(), fallback.enchantmentValue(), fallback.equipSound(),
                        () -> Ingredient.of(faction.line.repairIngot()), fallback.layers(), weight.toughness(), 0));
        register(faction, "helmet", material, Type.HELMET);
        register(faction, "chestplate", material, Type.CHESTPLATE);
        register(faction, "leggings", material, Type.LEGGINGS);
        register(faction, "boots", material, Type.BOOTS);
    }

    private static void register(HunterArmorItem.Faction faction, String piece,
                                 Holder<ArmorMaterial> material, Type type) {
        ITEMS.add(Registry.register(BuiltInRegistries.ITEM,
                TearsOfInk.id(faction.id() + "_hunter_" + piece),
                new HunterArmorItem(material, type, faction)));
    }
}
