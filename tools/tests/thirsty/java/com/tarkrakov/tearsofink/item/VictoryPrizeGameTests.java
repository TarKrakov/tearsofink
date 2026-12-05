package com.tarkrakov.tearsofink.item;

import com.tarkrakov.tearsofink.pantheon.PantheonMode;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

import java.util.List;

public final class VictoryPrizeGameTests implements FabricGameTest {
    @GameTest(template = EMPTY_STRUCTURE)
    public void scaleOnlyMatchingResources(GameTestHelper test) {
        var relic = new ItemStack(ModItems.AZATOTH_TEST_RELIC);
        var rare = new ItemStack(ModItems.INK_ECHO);
        var drops = List.of(new ItemStack(ModItems.PIGMENT, 7), new ItemStack(ModItems.INK, 3), relic,
                new ItemStack(ModItems.INK, 3), new ItemStack(ModItems.BLOOD_CLOT, 5), rare);
        int[][] expected = {{7, 6, 5}, {7, 6, 9}, {7, 11, 5}, {11, 8, 6}, {14, 9, 8}, {18, 11, 9}};
        for (int i = 0; i < expected.length; i++) {
            var mode = PantheonMode.MENU_ORDER.get(i);
            var result = VictoryPrizeItem.applyMode(drops, mode);
            test.assertTrue(count(result, ModItems.PIGMENT) == expected[i][0] && count(result, ModItems.INK) == expected[i][1]
                    && count(result, ModItems.BLOOD_CLOT) == expected[i][2], "Scaled roll for " + mode);
            test.assertTrue(result.contains(relic) && result.contains(rare) && relic.getCount() == 1 && rare.getCount() == 1,
                    "Unchanged unique and rare rolls");
        }
        test.assertTrue(VictoryPrizeItem.applyMode(drops, PantheonMode.NORMAL) == drops, "Preserve the original Normal roll");
        var split = VictoryPrizeItem.applyMode(List.of(new ItemStack(ModItems.RAW_BLOOD_METAL, 64),
                new ItemStack(ModItems.RAW_BLOOD_METAL, 15)), PantheonMode.ASCENSION_3);
        test.assertTrue(split.stream().map(ItemStack::getCount).toList().equals(List.of(64, 64, 10)), "Cap each split stack");
        test.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void prizeModeSurvivesItsOwnSerialization(GameTestHelper test) {
        for (var mode : PantheonMode.MENU_ORDER) {
            var bag = VictoryPrizeItem.create("orion_trial", mode);
            var encoded = bag.save(test.getLevel().registryAccess());
            var loaded = ItemStack.parse(test.getLevel().registryAccess(), encoded).orElseThrow();
            test.assertTrue(ItemStack.isSameItemSameComponents(bag, loaded) && VictoryPrizeItem.mode(loaded) == mode,
                    "Restored prize mode");
        }
        var legacy = VictoryPrizeItem.create("azatoth_trial");
        test.assertTrue(VictoryPrizeItem.mode(legacy) == PantheonMode.NORMAL, "Legacy bag is Normal");
        CustomData.update(DataComponents.CUSTOM_DATA, legacy, tag -> tag.putString("VictoryMode", "future"));
        test.assertTrue(VictoryPrizeItem.mode(legacy) == null, "Reject unknown prize data");
        test.succeed();
    }

    private static int count(List<ItemStack> drops, Item item) {
        return drops.stream().filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
    }
}
