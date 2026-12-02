package com.tarkrakov.tearsofink.item;

import net.minecraft.core.Holder;
import net.minecraft.world.item.ArmorMaterial;

/** Hunter equipment shares ordinary armor's tier/attribute and durability machinery. */
public final class HunterArmorItem extends OrdinaryArmorItem {
    public enum Faction {
        SPIRE("spire"), BLOOD("blood"), INK("ink");
        private final String id;
        Faction(String id) { this.id = id; }
        public String id() { return id; }
    }

    private final Faction faction;
    HunterArmorItem(Holder<ArmorMaterial> material, Type type, Faction faction) {
        super(material, type, Weight.HUNTER);
        this.faction = faction;
    }

    public Faction faction() { return faction; }
}
