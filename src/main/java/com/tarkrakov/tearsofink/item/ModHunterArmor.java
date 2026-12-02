package com.tarkrakov.tearsofink.item;

import com.tarkrakov.tearsofink.TearsOfInk;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorItem.Type;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ArmorMaterials;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Wearable NPC-derived hunter sets. Prototype stats, no acquisition or tier rules yet. */
final class ModHunterArmor {
    private static final List<Item> ITEMS = new ArrayList<>();
    private ModHunterArmor() {}

    static void init() {
        registerSet("spire");
        registerSet("blood");
        registerSet("ink");
    }

    static List<Item> items() { return List.copyOf(ITEMS); }

    private static void registerSet(String faction) {
        ArmorMaterial fallback = ArmorMaterials.IRON.value();
        var material = Registry.registerForHolder(BuiltInRegistries.ARMOR_MATERIAL,
                TearsOfInk.id(faction + "_hunter"),
                new ArmorMaterial(Map.of(Type.HELMET, 3, Type.CHESTPLATE, 5,
                        Type.LEGGINGS, 4, Type.BOOTS, 3),
                        fallback.enchantmentValue(), fallback.equipSound(),
                        () -> Ingredient.EMPTY, fallback.layers(), 1.0f, 0));
        register(faction, "helmet", material, Type.HELMET, 185);
        register(faction, "chestplate", material, Type.CHESTPLATE, 270);
        register(faction, "leggings", material, Type.LEGGINGS, 250);
        register(faction, "boots", material, Type.BOOTS, 210);
    }

    private static void register(String faction, String piece,
                                 net.minecraft.core.Holder<ArmorMaterial> material,
                                 Type type, int durability) {
        ITEMS.add(Registry.register(BuiltInRegistries.ITEM,
                TearsOfInk.id(faction + "_hunter_" + piece),
                new ArmorItem(material, type, new Item.Properties().durability(durability))));
    }
}
