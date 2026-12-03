package com.tarkrakov.tearsofink.item;

import com.mojang.authlib.GameProfile;
import com.tarkrakov.tearsofink.TearsOfInk;
import com.tarkrakov.tearsofink.block.ModBlocks;
import com.tarkrakov.tearsofink.effect.ModEffects;
import com.tarkrakov.tearsofink.ink.InkPowers;
import com.tarkrakov.tearsofink.weapon.blood.Bleeding;
import com.tarkrakov.tearsofink.weapon.blood.BloodTuning;
import com.tarkrakov.tearsofink.weapon.forge.AscensionFont;
import com.tarkrakov.tearsofink.weapon.forge.Awakening;
import com.tarkrakov.tearsofink.weapon.forge.CursedAltarMenu;
import com.tarkrakov.tearsofink.weapon.forge.Gear;
import com.tarkrakov.tearsofink.world.ModDimensions;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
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
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.inventory.ContainerLevelAccess;

import java.util.UUID;

public final class ArmorProgressionGameTests implements FabricGameTest {
    private static ServerLevel landsFixture;

    public static boolean isLandsFixture(Object level) { return level == landsFixture; }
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
                double before = armorValue(stack);
                armor.setTier(stack, tier);
                test.assertTrue(armor.tier(stack) == tier && stack.getMaxDamage() > oldMax, "Tier and durability increase");
                test.assertTrue(armorValue(stack) > before, "Fractional armor increases");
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
            var restored = ItemStack.parse(test.getLevel().registryAccess(), stack.save(test.getLevel().registryAccess())).orElseThrow();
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
        var outside = new ArmorPlayer(overworld);
        var attacker = test.spawn(EntityType.ZOMBIE, new BlockPos(1, 1, 1));
        ItemStack outsideArmor = bloodPiece();
        Awakening.set(outsideArmor, 0, new Awakening.Slot(Awakening.GUARD, 3));
        outside.setItemSlot(EquipmentSlot.HEAD, outsideArmor);
        outside.setAttached(InkPowers.DATA, InkPowers.get(outside).withInside(true));
        near(test, outside.magicDamage(overworld.damageSources().mobAttack(attacker), 8), 8,
                "Stale inside flag outside Lands does not enable properties");

        var lands = ModDimensions.lands(overworld.getServer());
        // Vanilla GameTest can boot only the Overworld. Use the same server combat path
        // with the Lands key on this level just for the synchronous test.
        if (lands == null) landsFixture = lands = overworld;
        try {
            checkLandsDamage(test, lands, attacker);
        } finally {
            landsFixture = null;
        }
        test.succeed();
    }

    private static void checkLandsDamage(GameTestHelper test, ServerLevel lands, LivingEntity attacker) {
        test.assertTrue(ModDimensions.hasLandsRules(lands), "Lands rules fixture");
        var player = new ArmorPlayer(lands);
        var direct = lands.damageSources().mobAttack(attacker);
        ItemStack armor = bloodPiece();
        Awakening.set(armor, 0, new Awakening.Slot(Awakening.GUARD, 3));
        player.setItemSlot(EquipmentSlot.HEAD, armor);
        var stats = armor.getItem().getDefaultAttributeModifiers();
        stats.forEach(EquipmentSlot.HEAD, (attribute, modifier) -> player.getAttribute(attribute).addTransientModifier(modifier));

        float afterArmor = CombatRules.getDamageAfterAbsorb(player, 8, direct,
                (float) player.getAttributeValue(Attributes.ARMOR), (float) player.getAttributeValue(Attributes.ARMOR_TOUGHNESS));
        near(test, player.armorDamage(direct, 8), afterArmor, "Fractional armor is used in vanilla combat");
        near(test, player.magicDamage(direct, afterArmor), afterArmor, "Awakenings require inside");
        player.setAttached(InkPowers.DATA, InkPowers.get(player).withInside(true));
        near(test, player.magicDamage(direct, afterArmor), afterArmor * (1 - Awakening.GUARD.value(armor, 3)), "Direct melee reduced");
        near(test, player.magicDamage(lands.damageSources().fall(), 8), 8, "Falls are not melee");
        near(test, player.magicDamage(lands.damageSources().fellOutOfWorld(), 8), 8, "Bypass damage unchanged");

        for (String id : new String[] {"blood_robe", "blood_skirt", "blood_sandals"}) {
            ItemStack part = piece(id);
            Awakening.set(part, 0, new Awakening.Slot(Awakening.GUARD, 3));
            player.setItemSlot(((OrdinaryArmorItem) part.getItem()).getEquipmentSlot(), part);
        }
        near(test, player.magicDamage(direct, 8), 8 * (1 - Awakening.GUARD.armorCap()), "Set cap");

        ItemStack hood = piece("pale_headband");
        player.setItemSlot(EquipmentSlot.HEAD, hood);
        Awakening.set(hood, 0, new Awakening.Slot(Awakening.DEFLECTION, 3));
        var arrow = EntityType.ARROW.create(lands);
        var projectile = lands.damageSources().arrow(arrow, attacker);
        near(test, player.magicDamage(projectile, 8), 8 * (1 - Awakening.DEFLECTION.value(hood, 3)), "Only ranged property reduces projectile hit");

        Awakening.set(hood, 0, new Awakening.Slot(Awakening.UNYIELDING, 3));
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 45, 1), attacker);
        var slow = player.getEffect(MobEffects.MOVEMENT_SLOWDOWN);
        test.assertTrue(slow.getAmplifier() == 1 && slow.getDuration() == Math.round(45 * (1 - Awakening.UNYIELDING.value(hood, 3))),
                "Shorten Slowness on application and preserve amplifier");

        player.setItemSlot(EquipmentSlot.HEAD, armor);
        Awakening.set(armor, 0, new Awakening.Slot(Awakening.CLOTTING, 3));
        Bleeding.apply(player, attacker, 2);
        var bleed = player.getEffect(ModEffects.BLEEDING);
        test.assertTrue(bleed != null && bleed.getAmplifier() == 1
                && bleed.getDuration() == Math.round(BloodTuning.BLEED_TICKS * (1 - Awakening.CLOTTING.value(armor, 3))),
                "Bleeding application uses reduced duration and original stacks");
        Awakening.set(armor, 0, new Awakening.Slot(Awakening.BRACING, 3));
        near(test, ArmorAwakeningEffects.strength(player, Awakening.BRACING), Awakening.BRACING.value(armor, 3), "Bracing contribution");

        player.setItemSlot(EquipmentSlot.HEAD, hood);
        Awakening.set(hood, 0, new Awakening.Slot(Awakening.PRESERVATION, 3));
        player.getRandom().setSeed(71041);
        int wear = 0;
        for (int i = 0; i < 128; i++) {
            hood.setDamageValue(0);
            player.armorDamage(direct, 4);
            wear += hood.getDamageValue();
        }
        test.assertTrue(wear > 64 && wear < 128, "Preservation saves ordinary wear in the real armor damage path");
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void altarRejectsStalePreviewAndInvalidSlots(GameTestHelper test) {
        BlockPos at = test.absolutePos(new BlockPos(1, 1, 1));
        ServerLevel level = test.getLevel();
        level.setBlockAndUpdate(at, ModBlocks.CURSED_ALTAR.defaultBlockState());
        var first = new ArmorPlayer(level);
        var second = new ArmorPlayer(level);
        first.setPos(at.getX() + .5, at.getY(), at.getZ() + .5);
        second.setPos(at.getX() + .5, at.getY(), at.getZ() + .5);
        var menu = new CursedAltarMenu(1, first.getInventory(), ContainerLevelAccess.create(level, at));
        var other = new CursedAltarMenu(2, second.getInventory(), ContainerLevelAccess.create(level, at));
        ItemStack original = bloodPiece();
        Awakening.set(original, 0, new Awakening.Slot(Awakening.GUARD, 2));
        ItemStack reagent = new ItemStack(ModItems.BLOOD_CLOT, 32);
        menu.getSlot(0).setByPlayer(original);
        menu.getSlot(1).setByPlayer(reagent);
        test.assertTrue(!menu.clickMenuButton(first, 1) && !menu.clickMenuButton(first, 2), "Armor slot bounds");
        test.assertTrue(menu.clickMenuButton(first, CursedAltarMenu.BTN_AWAKEN), "Real roll accepted");
        test.assertTrue(reagent.getCount() == 32 - Awakening.rollCost(0) && Awakening.rolls(original) == 1,
                "Exactly one charge and saved roll");
        test.assertTrue(Awakening.get(original, 0).awakening() == Awakening.GUARD, "Unkept roll cannot erase installed property");
        test.assertTrue(other.pending() == -2, "Another player's menu has separate preview");
        menu.getSlot(0).setByPlayer(original.copy());
        test.assertTrue(menu.pending() == -2 && !menu.clickMenuButton(first, CursedAltarMenu.BTN_KEEP), "Identical replacement invalidates pending");
        var wrong = new ItemStack(ModItems.INK_ECHO);
        menu.getSlot(2).setByPlayer(wrong);
        test.assertTrue(!menu.clickMenuButton(first, CursedAltarMenu.BTN_EMPOWER) && wrong.getCount() == 1, "Wrong catalyst is not spent");
        var crystal = new ItemStack(ModItems.BLOOD_CRYSTAL, 2);
        menu.getSlot(2).setByPlayer(crystal);
        test.assertTrue(menu.clickMenuButton(first, CursedAltarMenu.BTN_EMPOWER)
                && Awakening.get(menu.weapon(), 0).level() == 3 && crystal.getCount() == 1, "Matching catalyst raises II to III once");
        test.assertTrue(!menu.clickMenuButton(first, CursedAltarMenu.BTN_EMPOWER) && crystal.getCount() == 1, "III is the ceiling");
        level.removeBlock(at, false);
        test.assertTrue(!menu.clickMenuButton(first, CursedAltarMenu.BTN_AWAKEN), "Destroyed altar rejects a late packet");
        test.succeed();
    }

    private static double armorValue(ItemStack stack) {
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

        @Override
        protected void onEffectAdded(MobEffectInstance effect, Entity source) {
            // The test player has no network connection. The real addEffect path still runs.
        }

        float armorDamage(DamageSource source, float damage) {
            return getDamageAfterArmorAbsorb(source, damage);
        }

        float magicDamage(DamageSource source, float damage) {
            return getDamageAfterMagicAbsorb(source, damage);
        }
    }
}
