package com.tarkrakov.tearsofink.world.battlefield;

import com.tarkrakov.tearsofink.world.InkLandsLayout;
import com.tarkrakov.tearsofink.world.ModBiomes;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.biome.Climate;

public final class BattlefieldPlanGameTests implements FabricGameTest {
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 400)
    public void fiveFieldsEvenWhenRoadsideSitesAreBlocked(GameTestHelper test) {
        try {
            var constructor = InkLandsLayout.class.getDeclaredConstructor(Climate.Sampler.class, long.class, int.class);
            constructor.setAccessible(true);
            for (long seed : new long[]{42L, 777L, 12345L}) {
                var layout = constructor.newInstance(null, seed, 1);
                // Artificially reserve every normal roadside center and a
                // generous central square. Real biome and legacy temples remain.
                BattlefieldWorldPlan.Boundary boundary = (x,z) ->
                        Math.max(Math.abs(x),Math.abs(z)) >= 1250
                        && layout.roadNear(x,z,140) == null;
                var fields = BattlefieldWorldPlan.build(layout,boundary).fields();
                test.assertTrue(fields.size() == 5, "five fields for layout seed " + seed);
                test.assertTrue(fields.equals(BattlefieldWorldPlan.build(layout,boundary).fields()), "deterministic recovery");
                for (int i = 0; i < fields.size(); i++) {
                    var field = fields.get(i);
                    test.assertTrue(field.road() == -1, "forest recovery does not require roadside space");
                    test.assertTrue(boundary.clears(field.x(),field.z()), "protected reservation");
                    test.assertTrue(layout.pick(field.x(),field.z(),null) == ModBiomes.PALE_FOREST, "Pale Forest");
                    test.assertTrue(field.placements().size() >= 27, "original scene slots preserved");
                    for (int j = 0; j < i; j++) {
                        var other = fields.get(j);
                        test.assertTrue(field.distance(other.x(),other.z()) >= 420, "separated discovery envelopes");
                    }
                }
            }
            test.succeed();
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Cannot instantiate deterministic battlefield test layout", e);
        }
    }
}
