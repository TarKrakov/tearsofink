package com.tarkrakov.tearsofink.weapon.forge;

import com.mojang.authlib.GameProfile;
import com.tarkrakov.tearsofink.TearsOfInk;
import com.tarkrakov.tearsofink.item.ModItems;
import com.tarkrakov.tearsofink.item.OrdinaryArmorItem;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.Map;
import java.util.UUID;

public final class AscensionPaymentGameTests implements FabricGameTest {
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
}
