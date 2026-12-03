package com.tarkrakov.tearsofink.item;

import net.minecraft.core.Holder;
import net.minecraft.world.item.ArmorMaterial;

/** Hunter equipment shares ordinary armor's tier/attribute and durability machinery. */
public final class HunterArmorItem extends OrdinaryArmorItem {
    public enum Faction {
        SPIRE("spire", Line.SPIRE), BLOOD("blood", Line.BLOOD), INK("ink", Line.INK);
        private final String id;
        final Line line;
        Faction(String id, Line line) { this.id = id; this.line = line; }
        public String id() { return id; }
    }

    private final Faction faction;
    HunterArmorItem(Holder<ArmorMaterial> material, Type type, Faction faction) {
        super(material, type, Weight.HUNTER, faction.line);
        this.faction = faction;
    }

    public Faction faction() { return faction; }
}
