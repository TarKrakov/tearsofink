package com.tarkrakov.tearsofink.world.blackwood;

import java.util.Arrays;
import java.util.Random;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

public final class BlackwoodElevationsGameTests implements FabricGameTest {
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 400)
    public void extremeRoadHeightsNeverCancelWall(GameTestHelper test) {
        int n = 160;
        int[] preferred = new int[n];
        Arrays.fill(preferred, 80);
        int[][] joins = new int[n][];
        joins[0] = new int[]{40, -40, -74};
        joins[4] = new int[]{40, 240, -74};
        joins[35] = new int[]{40, 160, -100};
        joins[75] = new int[]{40, 20, -74};
        joins[120] = new int[]{40, 90, -74};
        check(test, preferred, joins);
        Random random = new Random(642);
        for (int k = 0; k < 100; k++) {
            for (int i = 0; i < n; i++) preferred[i] = random.nextInt(300) - 50;
            for (int[] join : joins) if (join != null) join[1] = random.nextInt(360) - 50;
            check(test, preferred, joins);
        }
        test.succeed();
    }

    private static void check(GameTestHelper test, int[] preferred, int[][] joins) {
        int[] height = BlackwoodPlan.smooth(preferred, joins, -56, 265);
        test.assertTrue(Arrays.equals(height, BlackwoodPlan.smooth(preferred, joins, -56, 265)),
                "deterministic wall elevation");
        for (int i = 0; i < height.length; i++) {
            test.assertTrue(height[i] >= -56 && height[i] <= 265, "valid world build height");
            test.assertTrue(Math.abs(height[i] - height[(i+1)%height.length]) <= 1, "continuous closed wall");
        }
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void compatibleRoadHeightsPreserveOriginalWall(GameTestHelper test) {
        int[] preferred = new int[160];
        Arrays.fill(preferred, 80);
        int[][] joins = new int[160][];
        for (int i : new int[]{0,32,64,96,128}) joins[i] = new int[]{40,79,-74};
        int[] height = BlackwoodPlan.smooth(preferred,joins,-56,265);
        test.assertTrue(Arrays.equals(preferred,height), "ordinary flat wall retains height");
        test.succeed();
    }
}
