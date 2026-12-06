package com.tarkrakov.tearsofink.world;

import com.tarkrakov.tearsofink.world.battlefield.BattlefieldWorldPlan;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.biome.Climate;
import java.util.List;

public final class BattlefieldPlanGameTests implements FabricGameTest {
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 400)
    public void fiveSeparatedDeterministicFields(GameTestHelper test) {
        try {
            var constructor = InkLandsLayout.class.getDeclaredConstructor(Climate.Sampler.class, long.class, int.class);
            constructor.setAccessible(true);
            var network = InkLandsLayout.class.getDeclaredField("templeNetwork");
            network.setAccessible(true);
            for (long seed : new long[]{0, 1, 42, -7, 1234567, Long.MAX_VALUE}) {
                for (int version : new int[]{1, 3}) {
                    var layout = constructor.newInstance(null, seed, version);
                    var replay = constructor.newInstance(null, seed, version);
                    // Modern layout: an immutable synthetic empty temple plan;
                    // legacy layout uses its actual deterministic temple points.
                    if (version == 3) {
                        network.set(layout, new TempleNetwork(List.of(), List.of()));
                        network.set(replay, new TempleNetwork(List.of(), List.of()));
                    }
                    var fields = BattlefieldWorldPlan.of(layout).fields();
                    test.assertTrue(fields.size() == 5, "five fields for seed " + seed + " version " + version + ": " + fields.size());
                    test.assertTrue(fields.equals(BattlefieldWorldPlan.of(replay).fields()), "deterministic plan");
                    for (int i = 0; i < fields.size(); i++) {
                        var field = fields.get(i);
                        test.assertTrue(field.index() == i, "stable field index");
                        for (int j = 0; j < i; j++) {
                            var other = fields.get(j);
                            test.assertTrue(field.distance(other.x(), other.z()) >= BattlefieldWorldPlan.MIN_FIELD_GAP,
                                    "nonoverlapping field envelopes");
                        }
                    }
                }
            }
            test.succeed();
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Cannot construct deterministic battlefield test layouts", e);
        }
    }
}
