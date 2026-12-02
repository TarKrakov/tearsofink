package com.tarkrakov.tearsofink.world.blackwood;

import com.mojang.serialization.MapCodec;
import com.tarkrakov.tearsofink.TearsOfInk;
import com.tarkrakov.tearsofink.world.InkLandsLayout;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.placement.PlacementContext;
import net.minecraft.world.level.levelgen.placement.PlacementFilter;
import net.minecraft.world.level.levelgen.placement.PlacementModifierType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.Heightmap;

/** Affects natural tree attempts only. Positions or random choices of other features are unaffected. */
public final class BlackwoodTrees extends PlacementFilter {
    private static final MapCodec<BlackwoodTrees> CODEC = MapCodec.unit(new BlackwoodTrees());
    private static final PlacementModifierType<BlackwoodTrees> TYPE = Registry.register(BuiltInRegistries.PLACEMENT_MODIFIER_TYPE,
            TearsOfInk.id("blackwood_canopy"), () -> CODEC);

    static void init() {}

    @Override protected boolean shouldPlace(PlacementContext context, RandomSource random, BlockPos pos) {
        var level = context.getLevel().getLevel();
        var plan = BlackwoodWall.plan(level);
        if (plan == null) return true;
        double distance = Math.abs(plan.distance(pos.getX(), pos.getZ()));
        if (distance > 280) return true;
        if (BlackwoodWall.reserves(InkLandsLayout.of(level), pos.getX(), pos.getZ(), 7, false)) return false;
        if (plan.graded()) {
            for (var gate : plan.approaches(ChunkPos.asLong(pos.getX() >> 4, pos.getZ() >> 4))) {
                var local = gate.piece().local(pos.getX(), pos.getZ());
                int ground = context.getLevel().getHeight(Heightmap.Types.OCEAN_FLOOR_WG, pos.getX(), pos.getZ()) - 1;
                var slope = BlackwoodTerrain.shoulder(gate, local.getX(), local.getZ(), ground);
                if (slope != null && Math.abs(slope.height(ground) - ground) > 2) return false;
            }
        }
        if (distance >= 60) return true;
        double t = Mth.clamp((distance - 23) / 37, 0, 1);
        long hash = Mth.getSeed(pos.getX(), 71, pos.getZ()) ^ level.getSeed();
        return RandomSource.create(hash).nextDouble() < t * t * (3 - 2 * t);
    }

    @Override public PlacementModifierType<?> type() { return TYPE; }
}
