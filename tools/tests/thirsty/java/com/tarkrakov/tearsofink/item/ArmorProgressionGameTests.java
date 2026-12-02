package com.tarkrakov.tearsofink.item;

import com.mojang.authlib.GameProfile;
import com.tarkrakov.tearsofink.TearsOfInk;
import com.tarkrakov.tearsofink.ink.InkPowers;
import com.tarkrakov.tearsofink.weapon.forge.AscensionFont;
import com.tarkrakov.tearsofink.weapon.forge.Awakening;
import com.tarkrakov.tearsofink.weapon.forge.Gear;
import com.tarkrakov.tearsofink.world.ModDimensions;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.CombatRules;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.UUID;

public final class ArmorProgressionGameTests implements FabricGameTest {
    @GameTest(template = EMPTY_STRUCTURE)
    public void armorStacksAndPools(GameTestHelper test) {
        int count = 0;
        for (var item : BuiltInRegistries.ITEM) {
            if (!(item instanceof OrdinaryArmorItem armor)) continue;
            count++;
            ItemStack stack = new ItemStack(armor);
            test.assertTrue(AscensionFont.accepts(stack) && !Gear.ours(stack), "Independent station eligibility");
            test.assertTrue(AscensionFont.resource(stack) == armor.line().ascensionResource(), "Typed resource");
            int base = stack.getMaxDamage();
            stack.setDamageValue(base / 2);
            stack.set(DataComponents.CUSTOM_NAME, Component.literal("Test armor"));
            var custom = new AttributeModifier(TearsOfInk.id("armor_test_luck"), 1, AttributeModifier.Operation.ADD_VALUE);
            stack.set(DataComponents.ATTRIBUTE_MODIFIERS, armor.getDefaultAttributeModifiers()
                    .withModifierAdded(Attributes.LUCK, custom, EquipmentSlotGroup.ANY));
            var installed = new Awakening.Slot(Awakening.GUARD, 2);
            Awakening.set(stack, 0, installed);
            Awakening.addRoll(stack);
            Awakening.addRoll(stack);
            for (var tier : new OrdinaryArmorItem.Tier[] {OrdinaryArmorItem.Tier.CONTRASTED, OrdinaryArmorItem.Tier.RUBRICS}) {
                int oldMax = stack.getMaxDamage(), oldDamage = stack.getDamageValue();
                double before = armorValue(stack, armor.getEquipmentSlot());
                armor.setTier(stack, tier);
                test.assertTrue(armor.tier(stack) == tier && stack.getMaxDamage() > oldMax, "Tier and durability increase");
                test.assertTrue(armorValue(stack, armor.getEquipmentSlot()) > before, "Fractional armor increases");
                test.assertTrue(Math.abs(stack.getDamageValue() - (double) oldDamage * stack.getMaxDamage() / oldMax) <= .51,
                        "Wear fraction preserved to nearest durability point");
                test.assertTrue(stack.getHoverName().getString().equals("Test armor")
                        && stack.get(DataComponents.ATTRIBUTE_MODIFIERS).modifiers().stream().anyMatch(e -> e.modifier().equals(custom)),
                        "Custom name and modifier preserved");
                test.assertTrue(Awakening.slots(stack) == 1 && Awakening.rolls(stack) == 2, "One slot and saved history");
                Awakening.set(stack, 1, installed);
                Awakening.set(stack, 0, new Awakening.Slot(Awakening.THRIFT, 3));
                test.assertTrue(installed.equals(Awakening.get(stack, 0)) && Awakening.get(stack, 1) == null, "Reject foreign pool and slot");
                test.assertTrue(Awakening.power(stack, Awakening.GUARD) == 0, "Weapon consumers cannot read armor");
                double expected = armor.line() == OrdinaryArmorItem.Line.BLOOD ? 1 : Awakening.CROSS_LINE;
                test.assertTrue(Math.abs(Awakening.GUARD.value(stack, 2)
                        - Awakening.GUARD.value(bloodPiece(), 2) * expected) < .00001, "Affinity follows the item");
            }
            var restored = ItemStack.parseOptional(test.getLevel().registryAccess(), stack.save(test.getLevel().registryAccess()));
            test.assertTrue(ItemStack.isSameItemSameComponents(stack, restored), "Stack survives serialization");
        }
        test.assertTrue(count == 48, "Active and legacy armor");
        test.assertTrue(!AscensionFont.accepts(new ItemStack(Items.DIAMOND_CHESTPLATE)), "Vanilla armor rejected");
        test.assertTrue(AscensionFont.resource(bloodPiece()) == ModItems.CRIMSON_FLOWER, "Blood resource");
        test.assertTrue(AscensionFont.resource(piece("pale_headband")) == ModItems.VALOR_SIGIL, "Pale resource");
        test.assertTrue(AscensionFont.resource(piece("ink_hunter_helmet")) == ModItems.HOPE_MOTE, "Ink resource");
        test.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void damageHooksAndLandsContext(GameTestHelper test) {
        var overworld = test.getLevel();
        var lands = ModDimensions.lands(overworld.getServer());
        test.assertTrue(lands != null, "Ink Lands exists");
        var player = new ArmorPlayer(lands);
        var outside = new ArmorPlayer(overworld);
        var attacker = test.spawn(net.minecraft.world.entity.EntityType.ZOMBIE, new net.minecraft.core.BlockPos(1, 1, 1));
        var direct = lands.damageSources().mobAttack(attacker);
        ItemStack armor = bloodPiece();
        Awakening.set(armor, 0, new Awakening.Slot(Awakening.GUARD, 3));
        player.setItemSlot(EquipmentSlot.HEAD, armor);
        var stats = armor.getItem().getDefaultAttributeModifiers();
        stats.forEach(EquipmentSlot.HEAD, (attribute, modifier) -> player.getAttribute(attribute).addTransientModifier(modifier));
        outside.setItemSlot(EquipmentSlot.HEAD, armor.copy());

        float afterArmor = CombatRules.getDamageAfterAbsorb(player, 8, direct,
                (float) player.getAttributeValue(Attributes.ARMOR), (float) player.getAttributeValue(Attributes.ARMOR_TOUGHNESS));
        near(test, player.armorDamage(direct, 8), afterArmor, "Fractional armor is used in vanilla combat");
        near(test, player.magicDamage(direct, afterArmor), afterArmor, "Awakenings require inside");
        player.setAttached(InkPowers.DATA, InkPowers.get(player).withInside(true));
        outside.setAttached(InkPowers.DATA, InkPowers.get(outside).withInside(true));
        near(test, player.magicDamage(direct, afterArmor), afterArmor * (1 - Awakening.GUARD.value(armor, 3)), "Direct melee reduced");
        near(test, outside.magicDamage(direct, 8), 8, "Stale inside flag outside Lands does not enable properties");
        near(test, player.magicDamage(lands.damageSources().fall(), 8), 8, "Falls are not melee");
        near(test, player.magicDamage(lands.damageSources().fellOutOfWorld(), 8), 8, "Bypass damage unchanged");

        for (String id : new String[] {"blood_robe", "blood_skirt", "blood_sandals"}) {
            ItemStack part = piece(id);
            Awakening.set(part, 0, new Awakening.Slot(Awakening.GUARD, 3));
            player.setItemSlot(((OrdinaryArmorItem) part.getItem()).getEquipmentSlot(), part);
        }
        near(test, player.magicDamage(direct, 8), 8 * (1 - Awakening.GUARD.armorCap()), "Set cap");
        test.succeed();
    }

    private static double armorValue(ItemStack stack, EquipmentSlot slot) {
        return stack.get(DataComponents.ATTRIBUTE_MODIFIERS).modifiers().stream()
                .filter(e -> e.attribute().equals(Attributes.ARMOR))
                .mapToDouble(e -> e.modifier().amount()).sum();
    }

    private static void near(GameTestHelper test, float actual, float expected, String message) {
        test.assertTrue(Math.abs(actual - expected) < .0001f, message + " (" + actual + " vs " + expected + ")");
    }

    private static ItemStack bloodPiece() {
        return piece("blood_veil");
    }

    private static ItemStack piece(String id) {
        return new ItemStack(BuiltInRegistries.ITEM.get(TearsOfInk.id(id)));
    }

    private static final class ArmorPlayer extends ServerPlayer {
        ArmorPlayer(ServerLevel level) {
            super(level.getServer(), level, new GameProfile(UUID.randomUUID(), "ArmorGameTest"), ClientInformation.createDefault());
        }

        float armorDamage(DamageSource source, float damage) {
            return getDamageAfterArmorAbsorb(source, damage);
        }

        float magicDamage(DamageSource source, float damage) {
            return getDamageAfterMagicAbsorb(source, damage);
        }
    }
}
