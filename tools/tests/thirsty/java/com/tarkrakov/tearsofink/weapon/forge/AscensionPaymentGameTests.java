package com.tarkrakov.tearsofink.weapon.forge;

import com.mojang.authlib.GameProfile;
import com.tarkrakov.tearsofink.TearsOfInk;
import com.tarkrakov.tearsofink.item.ModItems;
import com.tarkrakov.tearsofink.item.OrdinaryArmorItem;
import com.tarkrakov.tearsofink.prologue.FateProgress;
import com.tarkrakov.tearsofink.vow.Vow;
import com.tarkrakov.tearsofink.weapon.SoulShieldItem;
import com.tarkrakov.tearsofink.weapon.shield.ShieldAscension;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Blocks;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class AscensionPaymentGameTests implements FabricGameTest {
    @GameTest(template = EMPTY_STRUCTURE)
    public void inkAnvilMaterialRepair(GameTestHelper test) {
        var level = test.getLevel();
        var player = new ServerPlayer(level.getServer(), level, new GameProfile(UUID.randomUUID(), "InkRepair"),
                ClientInformation.createDefault());
        Map<String, Item> pieces = Map.of("spire_hunter_helmet", ModItems.PALE_INGOT,
                "blood_hunter_chestplate", ModItems.BLOOD_INGOT, "ink_hunter_boots", ModItems.INK_INGOT,
                "pale_headband", ModItems.PALE_INGOT);
        for (var entry : pieces.entrySet()) {
            var armor = (OrdinaryArmorItem) BuiltInRegistries.ITEM.get(TearsOfInk.id(entry.getKey()));
            var stack = new ItemStack(armor);
            armor.setTier(stack, OrdinaryArmorItem.Tier.RUBRICS);
            stack.setDamageValue(stack.getMaxDamage() / 4 + 1);
            stack.set(DataComponents.CUSTOM_NAME, Component.literal("Named armor"));
            CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putString("owner_note", "preserve"));
            var enchantment = level.registryAccess().registryOrThrow(Registries.ENCHANTMENT).getHolderOrThrow(Enchantments.UNBREAKING);
            stack.enchant(enchantment, 1);
            var menu = new InkAnvilMenu(1, player.getInventory());
            menu.getSlot(1).set(stack);
            menu.getSlot(2).set(new ItemStack(ModItems.ASPHODA, 4));
            test.assertTrue(menu.getSlot(0).getItem().isEmpty(), "Wrong material rejected");
            menu.getSlot(2).set(new ItemStack(entry.getValue(), 5));
            var out = menu.getSlot(0).getItem().copy();
            test.assertTrue(out.is(armor) && out.getDamageValue() == 0 && out.getMaxDamage() == stack.getMaxDamage()
                    && armor.tier(out) == OrdinaryArmorItem.Tier.RUBRICS && out.isEnchanted()
                    && out.getHoverName().getString().equals("Named armor")
                    && out.get(DataComponents.CUSTOM_DATA).equals(stack.get(DataComponents.CUSTOM_DATA)),
                    "Repair preserves developed armor");
            menu.getSlot(0).onTake(player, out);
            test.assertTrue(menu.getSlot(1).getItem().isEmpty() && menu.getSlot(2).getItem().getCount() == 3,
                    "Only necessary ingots consumed");
        }
        var shield = new ItemStack(ModItems.RAM_SHIELD);
        shield.setDamageValue(150);
        var menu = new InkAnvilMenu(2, player.getInventory());
        menu.getSlot(1).set(shield);
        menu.getSlot(2).set(new ItemStack(ModItems.ASPHODA, 1));
        test.assertTrue(menu.getSlot(0).getItem().getDamageValue() == 25, "Soul shield partial repair");
        menu.getSlot(3).set(new ItemStack(ModItems.BLOOD_INGOT));
        test.assertTrue(menu.getSlot(0).getItem().isEmpty(), "Mixed invalid materials rejected");
        menu.getSlot(3).set(ItemStack.EMPTY);
        menu.getSlot(2).set(new ItemStack(ModItems.ASPHODA, 10));
        test.assertTrue(menu.getSlot(0).getItem().is(ModItems.RAM_SHIELD)
                && menu.getSlot(0).getItem().getDamageValue() == 0, "Stacked materials repair fully");
        test.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void validateArmorPayments(GameTestHelper test) {
        var level = test.getLevel();
        var player = new ServerPlayer(level.getServer(), level, new GameProfile(UUID.randomUUID(), "FontPayment"),
                ClientInformation.createDefault());
        player.getAbilities().instabuild = false;
        var inv = player.getInventory();
        Map<String, Item> pieces = Map.of("pale_headband", ModItems.VALOR_SIGIL,
                "blood_hunter_helmet", ModItems.CRIMSON_FLOWER, "ink_hunter_boots", ModItems.HOPE_MOTE);
        for (var entry : pieces.entrySet()) {
            inv.clearContent();
            var item = (OrdinaryArmorItem) BuiltInRegistries.ITEM.get(TearsOfInk.id(entry.getKey()));
            var stack = new ItemStack(item);
            inv.setItem(0, stack);
            int first = AscensionFont.ARMOR_CONTRAST_PIGMENT, second = AscensionFont.ARMOR_RUBRICS_PIGMENT;
            inv.setItem(1, new ItemStack(ModItems.PIGMENT, first - 1));
            test.assertTrue(!AscensionFont.tryUpgrade(player, stack) && inv.getItem(1).getCount() == first - 1
                    && item.tier(stack) == OrdinaryArmorItem.Tier.DIM, "Reject insufficient first payment");
            inv.setItem(1, new ItemStack(ModItems.PIGMENT, first + second + 1));
            test.assertTrue(!AscensionFont.tryUpgrade(player, stack.copy()), "Reject a substitute stack");
            test.assertTrue(AscensionFont.tryUpgrade(player, stack)
                    && item.tier(stack) == OrdinaryArmorItem.Tier.CONTRASTED
                    && inv.getItem(1).getCount() == second + 1, "First payment spends pigment only");
            inv.setItem(2, new ItemStack(ModItems.BLOOD_CRYSTAL));
            test.assertTrue(!AscensionFont.tryUpgrade(player, stack) && inv.getItem(1).getCount() == second + 1
                    && inv.getItem(2).getCount() == 1, "Wrong rare material leaves inventory unchanged");
            inv.setItem(2, new ItemStack(entry.getValue(), AscensionFont.ARMOR_RUBRICS_RESOURCE + 1));
            test.assertTrue(AscensionFont.tryUpgrade(player, stack)
                    && item.tier(stack) == OrdinaryArmorItem.Tier.RUBRICS
                    && inv.getItem(1).getCount() == 1 && inv.getItem(2).getCount() == 1, "Second payment uses its line");
            test.assertTrue(!AscensionFont.tryUpgrade(player, stack)
                    && inv.getItem(1).getCount() == 1 && inv.getItem(2).getCount() == 1, "Refuse at maximum tier");
        }
        inv.clearContent();
        var vanilla = new ItemStack(Items.DIAMOND_CHESTPLATE);
        inv.setItem(0, vanilla);
        player.getAbilities().instabuild = true;
        test.assertTrue(!AscensionFont.tryUpgrade(player, vanilla), "Creative cannot upgrade vanilla armor");
        inv.setItem(0, new ItemStack(BuiltInRegistries.ITEM.get(TearsOfInk.id("pale_headband"))));
        test.assertTrue(AscensionFont.tryUpgrade(player, player.getMainHandItem())
                && AscensionFont.tryUpgrade(player, player.getMainHandItem()), "Creative skips both payments");
        test.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void shieldPaymentsAndStackPreservation(GameTestHelper test) {
        var level = test.getLevel();
        var player = new ServerPlayer(level.getServer(), level, new GameProfile(UUID.randomUUID(), "ShieldFont"),
                ClientInformation.createDefault());
        player.getAbilities().instabuild = false;
        var inv = player.getInventory();
        var protection = level.registryAccess().registryOrThrow(Registries.ENCHANTMENT).getHolderOrThrow(Enchantments.UNBREAKING);
        var first = ShieldAscension.CONTRASTED;
        var second = ShieldAscension.RUBRICS;
        for (var item : List.of(ModItems.RAM_SHIELD, ModItems.MERCY_SHIELD, ModItems.RADIANT_SHIELD, ModItems.REPEL_SHIELD,
                ModItems.WORN_RAM_SHIELD, ModItems.WORN_MERCY_SHIELD)) {
            inv.clearContent();
            var stack = new ItemStack(item);
            var shield = (SoulShieldItem) item;
            stack.remove(ShieldAscension.TIER);
            int base = stack.getMaxDamage();
            test.assertTrue(ShieldAscension.of(stack) == ShieldAscension.DIM, "Legacy shield without component is Dim");
            stack.setDamageValue(base / 2);
            stack.set(DataComponents.CUSTOM_NAME, Component.literal("Named shield"));
            stack.set(DataComponents.BASE_COLOR, DyeColor.BLUE);
            stack.enchant(protection, 1);
            CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putString("owner_note", "preserve"));
            var modifiers = stack.get(DataComponents.ATTRIBUTE_MODIFIERS);
            var luck = new AttributeModifier(TearsOfInk.id("shield_test_luck"), 1, AttributeModifier.Operation.ADD_VALUE);
            stack.set(DataComponents.ATTRIBUTE_MODIFIERS, modifiers.withModifierAdded(Attributes.LUCK, luck, EquipmentSlotGroup.ANY));
            inv.setItem(0, stack);
            var altar = new CursedAltarMenu(1, inv);
            test.assertTrue(AscensionFont.accepts(stack) && !Gear.ours(stack) && !altar.getSlot(0).mayPlace(stack)
                    && Awakening.slots(stack) == 0 && !Awakening.allowedOn(stack, Awakening.THRIFT), "Only the Font accepts shields");
            test.assertTrue(AscensionFont.resource(stack) == ModItems.VALOR_SIGIL, "Valor is the ascension material");
            test.assertTrue(!AscensionFont.tryUpgrade(player, stack), "Insufficient Pigment");
            inv.setItem(1, new ItemStack(ModItems.PIGMENT, first.pigment + second.pigment + 1));
            test.assertTrue(!AscensionFont.tryUpgrade(player, stack.copy()), "Substitution is rejected");
            player.setShiftKeyDown(true);
            UseItemCallback.EVENT.invoker().interact(player, level, InteractionHand.OFF_HAND);
            UseItemCallback.EVENT.invoker().interact(player, level, InteractionHand.MAIN_HAND);
            test.assertTrue(ShieldAscension.of(stack) == ShieldAscension.DIM
                    && inv.getItem(1).getCount() == first.pigment + second.pigment + 1, "Inactive location does not consume payment");
            test.assertTrue(AscensionFont.tryUpgrade(player, stack) && ShieldAscension.of(stack) == first
                    && inv.getItem(1).getCount() == second.pigment + 1, "Contrast costs Pigment only");
            test.assertTrue(stack.getMaxDamage() == Math.round(base * 1.15)
                    && stack.getDamageValue() == Math.round(stack.getMaxDamage() / 2f), "Contrast durability preserves wear fraction");
            inv.setItem(2, new ItemStack(ModItems.HOPE_MOTE));
            test.assertTrue(!AscensionFont.tryUpgrade(player, stack) && inv.getItem(1).getCount() == second.pigment + 1, "Wrong rare material");
            inv.setItem(2, new ItemStack(ModItems.VALOR_SIGIL, 2));
            test.assertTrue(AscensionFont.tryUpgrade(player, stack) && ShieldAscension.of(stack) == second
                    && inv.getItem(1).getCount() == 1 && inv.getItem(2).getCount() == 1, "Rubrics consumes one Valor Sigil");
            test.assertTrue(!AscensionFont.tryUpgrade(player, stack) && inv.getItem(1).getCount() == 1, "Max tier refuses payment");
            test.assertTrue(stack.getMaxDamage() == Math.round(base * 1.30)
                    && Math.abs(stack.getDamageValue() - stack.getMaxDamage() / 2f) <= 1, "Rubrics durability preserves accumulated wear");
            var entries = stack.get(DataComponents.ATTRIBUTE_MODIFIERS).modifiers();
            var attack = entries.stream().filter(e -> e.attribute().equals(Attributes.ATTACK_DAMAGE))
                    .findFirst().orElseThrow().modifier();
            test.assertTrue(Math.abs(1 + attack.amount() - shield.bashDamage(stack)) < .00001
                    && entries.stream().anyMatch(e -> e.modifier().equals(luck)), "Tier damage and third-party modifiers");
            test.assertTrue(stack.getHoverName().getString().equals("Named shield") && stack.get(DataComponents.BASE_COLOR) == DyeColor.BLUE
                    && stack.isEnchanted() && stack.get(DataComponents.CUSTOM_DATA).copyTag().getString("owner_note").equals("preserve"),
                    "Personal and enchantment components preserved");
            var restored = ItemStack.parse(level.registryAccess(), stack.save(level.registryAccess())).orElseThrow();
            test.assertTrue(ItemStack.isSameItemSameComponents(stack, restored), "Tier survives saving and loading");
            test.assertTrue(FateProgress.qualifyingTier(stack, Vow.SOUL) == second.ordinal()
                    && FateProgress.qualifyingTier(stack, Vow.INK) == 0, "Rubrics is a weapon milestone for Soul only");
        }
        inv.clearContent();
        var creative = new ItemStack(ModItems.WORN_RAM_SHIELD);
        inv.setItem(0, creative);
        player.getAbilities().instabuild = true;
        test.assertTrue(AscensionFont.tryUpgrade(player, creative) && AscensionFont.tryUpgrade(player, creative)
                && ShieldAscension.of(creative) == second, "Creative skips cost without changing starter ID");
        test.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void repairAndStarterRestorationKeepTheOwnedTier(GameTestHelper test) {
        var level = test.getLevel();
        var p = new ServerPlayer(level.getServer(), level, new GameProfile(UUID.randomUUID(), "ShieldRepair"),
                ClientInformation.createDefault());
        p.experienceLevel = 30;
        var worn = new ItemStack(ModItems.WORN_MERCY_SHIELD);
        ShieldAscension.RUBRICS.apply(worn);
        worn.setDamageValue(180);
        worn.set(DataComponents.CUSTOM_NAME, Component.literal("Shield to repair"));
        BlockPos at = test.absolutePos(BlockPos.ZERO);
        level.setBlockAndUpdate(at, Blocks.ANVIL.defaultBlockState());
        var menu = new AnvilMenu(1, p.getInventory(), ContainerLevelAccess.create(level, at));
        menu.getSlot(0).set(worn);
        menu.getSlot(1).set(new ItemStack(ModItems.ASPHODA));
        var repaired = menu.getSlot(2).getItem();
        test.assertTrue(repaired.is(worn.getItem()) && ShieldAscension.of(repaired) == ShieldAscension.RUBRICS
                && repaired.getMaxDamage() == worn.getMaxDamage() && repaired.getDamageValue() < worn.getDamageValue(),
                "Actual Asphoda anvil repair keeps tier and capacity");
        var dim = new ItemStack(ModItems.WORN_MERCY_SHIELD);
        dim.setDamageValue(dim.getMaxDamage() - 3);
        menu.getSlot(0).set(dim);
        menu.getSlot(1).set(worn);
        test.assertTrue(!menu.getSlot(2).getItem().isEmpty() && ShieldAscension.of(menu.getSlot(2).getItem()) == ShieldAscension.DIM,
                "The anvil donor does not transfer tier to the first shield");
        var recipe = new ShieldRestorationRecipe(new ItemStack(ModItems.WORN_MERCY_SHIELD), new ItemStack(ModItems.MERCY_SHIELD));
        var restored = recipe.assemble(CraftingInput.of(2, 1, List.of(worn, new ItemStack(ModItems.PALE_INGOT))), level.registryAccess());
        test.assertTrue(restored.is(ModItems.MERCY_SHIELD) && ShieldAscension.of(restored) == ShieldAscension.RUBRICS
                && restored.getMaxDamage() == 650 && restored.getDamageValue() == 0
                && restored.getHoverName().getString().equals("Shield to repair"), "Starter restoration derives from the consumed shield");
        test.succeed();
    }
}
