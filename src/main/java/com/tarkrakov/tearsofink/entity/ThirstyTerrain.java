package com.tarkrakov.tearsofink.entity;

import com.tarkrakov.tearsofink.entity.patrol.ForestCamps;
import com.tarkrakov.tearsofink.world.InkLandsLayout;
import com.tarkrakov.tearsofink.world.ModBiomes;
import com.tarkrakov.tearsofink.world.ModDimensions;
import com.tarkrakov.tearsofink.world.battlefield.BattlefieldFaunaBoundary;
import com.tarkrakov.tearsofink.world.herald.BloodSettlements;
import com.tarkrakov.tearsofink.world.ruins.Ruins;
import com.tarkrakov.tearsofink.world.sanctuary.Sanctuary;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

final class ThirstyTerrain {
    record Climb(BlockPos foot, BlockPos crown, Direction towardTrunk) {}

    private ThirstyTerrain() {}

    public static boolean leaves(BlockState state) {
        return state.getBlock() instanceof LeavesBlock || state.is(BlockTags.LEAVES);
    }

    static boolean allowed(ServerLevel level, BlockPos pos) {
        if (!level.getWorldBorder().isWithinBounds(pos)) return false;
        if (!ModDimensions.isLands(level)) return true; // command/egg testing in other dimensions
        InkLandsLayout layout = InkLandsLayout.of(level);
        int x = pos.getX(), z = pos.getZ();
        return layout != null && layout.depthInside(x, z) >= 8 && !layout.nearRoad(x, z, 2)
                && !Sanctuary.near(layout, x, z, 2) && !Ruins.nearStart(layout, x, z)
                && !layout.nearHerald(x, z, 22) && !ForestCamps.near(level, pos, 12)
                && !BattlefieldFaunaBoundary.inside(level, x, z) && !BloodSettlements.contains(level, pos);
    }

    static boolean forest(ServerLevel level, BlockPos pos) {
        var biome = level.getBiome(pos);
        return biome.is(ModBiomes.PALE_FOREST) || biome.is(ModBiomes.INKWOOD);
    }

    static AABB body(Vec3 feet) {
        double half = ThirstyEntity.WIDTH / 2;
        return new AABB(feet.x - half, feet.y, feet.z - half, feet.x + half,
                feet.y + ThirstyEntity.HEIGHT, feet.z + half);
    }

    static boolean space(ServerLevel level, AABB box) {
        if (!LoadedFaunaTerrain.free(level, null, box)) return false;
        for (BlockPos p : BlockPos.betweenClosed(BlockPos.containing(box.minX, box.minY, box.minZ),
                BlockPos.containing(box.maxX, box.maxY, box.maxZ))) {
            if (!level.getFluidState(p).isEmpty()) return false;
        }
        return true;
    }

    static boolean supported(ServerLevel level, BlockPos feet) {
        var chunk = LoadedFaunaTerrain.chunk(level, feet);
        if (chunk == null) return false;
        BlockPos below = feet.below();
        BlockState floor = chunk.getBlockState(below);
        return floor.getFluidState().isEmpty()
                && (leaves(floor) || floor.isFaceSturdy(level, below, Direction.UP))
                && space(level, body(Vec3.atBottomCenterOf(feet)));
    }

    static BlockPos surface(ServerLevel level, int x, int z, boolean crown) {
        var chunk = level.getChunkSource().getChunkNow(x >> 4, z >> 4);
        if (chunk == null) return null;
        var heightmap = crown ? Heightmap.Types.MOTION_BLOCKING : Heightmap.Types.MOTION_BLOCKING_NO_LEAVES;
        BlockPos at = new BlockPos(x, LoadedFaunaTerrain.surface(chunk, heightmap, x, z), z);
        if (crown && !leaves(chunk.getBlockState(at.below()))) return null;
        return supported(level, at) && allowed(level, at) ? at : null;
    }

    static boolean overLeaves(ServerLevel level, ThirstyEntity mob) {
        BlockPos below = BlockPos.containing(mob.getX(), mob.getY() - .06, mob.getZ());
        var chunk = LoadedFaunaTerrain.chunk(level, below);
        return chunk != null && leaves(chunk.getBlockState(below));
    }

    static boolean inLeaves(ServerLevel level, AABB box) {
        AABB inner = box.deflate(.001);
        for (BlockPos p : BlockPos.betweenClosed(BlockPos.containing(inner.minX, inner.minY, inner.minZ),
                BlockPos.containing(inner.maxX, inner.maxY, inner.maxZ))) {
            var chunk = LoadedFaunaTerrain.chunk(level, p);
            if (chunk != null && leaves(chunk.getBlockState(p))) return true;
        }
        return false;
    }

    /** Finds a straight strip of trunk or branches, with a clear stance above the leaves. */
    static Climb climbAt(ServerLevel level, int x, int z) {
        BlockPos crown = surface(level, x, z, true);
        if (crown == null) return null;
        BlockPos foot = surface(level, x, z, false);
        if (foot == null) return null;
        int height = crown.getY() - foot.getY();
        if (height < 2 || height > 16) return null;
        var chunk = LoadedFaunaTerrain.chunk(level, foot);
        if (chunk == null) return null;
        for (Direction side : Direction.Plane.HORIZONTAL) {
            var trunk = LoadedFaunaTerrain.chunk(level, foot.relative(side));
            if (trunk == null || !trunk.getBlockState(foot.relative(side)).is(BlockTags.LOGS)) continue;
            boolean shaft = true;
            int logs = 0;
            for (int y = 0; y < height; y++) {
                BlockPos at = foot.above(y);
                BlockState state = chunk.getBlockState(at);
                if (!state.getFluidState().isEmpty()
                        || !leaves(state) && !state.getCollisionShape(level, at).isEmpty()) {
                    shaft = false;
                    break;
                }
                if (trunk.getBlockState(at.relative(side)).is(BlockTags.LOGS)) logs++;
            }
            if (shaft && logs >= Math.max(2, height / 2)) return new Climb(foot, crown, side);
        }
        return null;
    }

    static boolean sight(ServerLevel level, Vec3 from, Vec3 to, ThirstyEntity mob) {
        if (!LoadedFaunaTerrain.loaded(level, new AABB(from, to), 1)) return false;
        // Foliage can obscure the hunter visually. Solid geometry always stops its attack.
        ClipContext ray = new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mob) {
            @Override public VoxelShape getBlockShape(BlockState state, BlockGetter world, BlockPos pos) {
                return leaves(state) ? Shapes.empty() : super.getBlockShape(state, world, pos);
            }
        };
        return level.clip(ray).getType() == HitResult.Type.MISS;
    }

    static boolean movementAllowed(ServerLevel level, ThirstyEntity mob, Vec3 delta) {
        AABB current = mob.getBoundingBox();
        AABB swept = current.expandTowards(delta);
        if (!LoadedFaunaTerrain.loaded(level, swept, 2) || !level.getWorldBorder().isWithinBounds(swept)) return false;
        if (!ModDimensions.isLands(level)) return true;
        // An externally placed mob may leave a protected area. It cannot enter it or attack there.
        if (!allowed(level, mob.blockPosition())) return true;
        for (BlockPos p : BlockPos.betweenClosed(BlockPos.containing(swept.minX, current.minY, swept.minZ),
                BlockPos.containing(swept.maxX, current.minY, swept.maxZ))) {
            if (!allowed(level, p)) return false;
        }
        return true;
    }
}
