package com.tarkrakov.tearsofink.entity;

import com.tarkrakov.tearsofink.block.ModBlocks;
import com.tarkrakov.tearsofink.entity.patrol.BarricadeGates;
import com.tarkrakov.tearsofink.entity.patrol.ForestCamps;
import com.tarkrakov.tearsofink.world.InkLandsLayout;
import com.tarkrakov.tearsofink.world.blackwood.BlackwoodWall;
import com.tarkrakov.tearsofink.world.battlefield.BattlefieldFaunaBoundary;
import com.tarkrakov.tearsofink.world.herald.BloodSettlements;
import com.tarkrakov.tearsofink.world.ruins.Ruins;
import com.tarkrakov.tearsofink.world.sanctuary.Sanctuary;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

final class SretenieTrees {
    private SretenieTrees() {}

    static void strike(ServerLevel level, SretenieEntity mob, Vec3 forward) {
        if (!level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)
                || SretenieProtection.fullBox(mob)) return;
        InkLandsLayout layout = InkLandsLayout.of(level);
        if (layout == null) return;

        Vec3 center = mob.position().add(forward.scale(2.4));
        AABB reach = AABB.ofSize(center.add(0, 1, 0), 4, 3, 4);
        if (!LoadedFaunaTerrain.loaded(level, reach, 4)) return;
        for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(reach.minX, reach.minY, reach.minZ),
                BlockPos.containing(reach.maxX, reach.maxY, reach.maxZ))) {
            if (pos.distToCenterSqr(center.x, center.y, center.z) > 7 || !isRegionalTrunk(level.getBlockState(pos))) continue;
            if (!allowed(level, layout, pos) || !wildTree(level, pos)) continue;
            // Keep the crown's support. Remove only two reachable trunk segments
            // from one tree per impact, with no block drops or follow-up work.
            level.destroyBlock(pos, false, mob);
            BlockPos above = pos.above();
            if (above.getY() <= reach.maxY && isRegionalTrunk(level.getBlockState(above))
                    && allowed(level, layout, above)) level.destroyBlock(above, false, mob);
            return;
        }
    }

    static boolean isRegionalLog(BlockState state) {
        return state.is(ModBlocks.PALE_LOG) || state.is(ModBlocks.SCARLET.log()) || state.is(ModBlocks.INK.log());
    }

    private static boolean isRegionalTrunk(BlockState state) {
        return isRegionalLog(state) && state.getValue(RotatedPillarBlock.AXIS) == Direction.Axis.Y;
    }

    private static boolean wildTree(ServerLevel level, BlockPos trunk) {
        BlockPos base = trunk;
        for (int i = 0; i < 5 && isRegionalTrunk(level.getBlockState(base.below())); i++) base = base.below();
        if (!level.getBlockState(base.below()).is(BlockTags.DIRT)) return false;
        for (int i = 1; i <= 8; i++) {
            BlockPos stem = trunk.above(i);
            if (i >= 3 && !isRegionalTrunk(level.getBlockState(stem))) return false;
            if (i < 3) continue;
            int crown = 0;
            for (Direction side : Direction.Plane.HORIZONTAL) {
                BlockState leaf = level.getBlockState(stem.relative(side));
                if (leaf.is(BlockTags.LEAVES) && leaf.hasProperty(LeavesBlock.PERSISTENT)
                        && !leaf.getValue(LeavesBlock.PERSISTENT)) crown++;
            }
            if (crown >= 2) return true;
        }
        return false;
    }

    private static boolean allowed(ServerLevel level, InkLandsLayout layout, BlockPos p) {
        int x = p.getX(), z = p.getZ();
        BlockState state = level.getBlockState(p);
        var network = layout.templeNetwork();
        return level.getWorldBorder().isWithinBounds(p) && !state.hasBlockEntity() && state.getFluidState().isEmpty()
                && layout.depthInside(x, z) >= 20 && !layout.nearRoad(x, z, 8)
                && !Sanctuary.near(layout, x, z, 10) && !Ruins.nearStart(layout, x, z)
                && !layout.nearHerald(x, z, 40) && (network == null || !network.overlapsPath(x, z, 8))
                && !ForestCamps.near(level, p, 30) && !BloodSettlements.contains(level, p)
                && !BattlefieldFaunaBoundary.inside(level, x, z) && !BlackwoodWall.protectedAt(level, p)
                && !BarricadeGates.protectedAt(level, p) && !SreteniePlacedLogs.contains(level, p)
                && TrollCave.clearOfStructures(level, p);
    }
}
