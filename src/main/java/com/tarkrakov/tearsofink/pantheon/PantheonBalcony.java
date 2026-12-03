package com.tarkrakov.tearsofink.pantheon;

import com.tarkrakov.tearsofink.TearsOfInk;
import com.tarkrakov.tearsofink.block.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.phys.Vec3;

import java.util.LinkedHashMap;
import java.util.Map;

/** Permanent architecture shared by every scene. Local positions match the temple schematic. */
final class PantheonBalcony {
    private static final int LEFT = 49, RIGHT = 67, BACK = 43, FRONT = 46, DECK = 10;
    private static final BlockPos ARRIVAL = PantheonTemple.world(new BlockPos(58, DECK + 1, 45));
    static final BlockPos EXIT = PantheonTemple.world(new BlockPos(58, DECK + 1, BACK));
    private static final Map<BlockPos, BlockState> BLOCKS = blocks();
    private static boolean ready;

    private PantheonBalcony() {}

    private static Map<BlockPos, BlockState> blocks() {
        var blocks = new LinkedHashMap<BlockPos, BlockState>();
        for (int x = LEFT; x <= RIGHT; x++) {
            for (int z = BACK; z <= FRONT; z++) {
                blocks.put(new BlockPos(x, DECK, z),
                        (z == FRONT || x == LEFT || x == RIGHT ? ModBlocks.SANCTUM_CARVED_TILE
                                : ModBlocks.SANCTUM_FLOOR_TILE).defaultBlockState());
                if (z == FRONT || x == LEFT || x == RIGHT || z == BACK) {
                    var rail = (z == BACK ? ModBlocks.SANCTUM_BRICK_SLAB : ModBlocks.SANCTUM_CARVED_TILE_SLAB);
                    blocks.put(new BlockPos(x, DECK + 1, z), rail.defaultBlockState());
                }
            }
        }
        for (int x : new int[]{LEFT + 1, RIGHT - 1}) {
            for (int y = 2; y < DECK; y++) blocks.put(new BlockPos(x, y, 44),
                    (y % 4 == 2 ? ModBlocks.SANCTUM_CARVED_TILE : ModBlocks.SANCTUM_BRICK).defaultBlockState());
            for (Direction side : new Direction[]{Direction.EAST, Direction.WEST, Direction.SOUTH, Direction.NORTH}) {
                blocks.put(new BlockPos(x, DECK - 1, 44).relative(side),
                        ModBlocks.SANCTUM_BRICK_STAIRS.defaultBlockState()
                                .setValue(StairBlock.FACING, side.getOpposite()).setValue(StairBlock.HALF, Half.TOP));
            }
        }
        blocks.put(PantheonTemple.local(EXIT), ModBlocks.SANCTUM_CARVED_TILE.defaultBlockState());
        return blocks;
    }

    static boolean reserved(BlockPos p) {
        return p.getX() >= LEFT && p.getX() <= RIGHT && p.getZ() >= BACK && p.getZ() <= FRONT
                && p.getY() >= DECK - 1 && p.getY() <= DECK + 4;
    }

    static BlockState baseline(BlockPos local, BlockState actual) {
        return actual.equals(BLOCKS.get(local)) ? Blocks.AIR.defaultBlockState() : actual;
    }

    static boolean ready() { return ready; }
    static void reset() { ready = false; }

    static void restoreDuringEdit(ServerLevel level) {
        ready = BLOCKS.entrySet().stream().allMatch(entry ->
                level.getBlockState(PantheonTemple.world(entry.getKey())).equals(entry.getValue()));
    }

    static void install(ServerLevel level) {
        for (int x : new int[]{LEFT + 1, RIGHT - 1}) {
            BlockPos foot = PantheonTemple.world(new BlockPos(x, 1, 44));
            if (!level.getBlockState(foot).isFaceSturdy(level, foot, Direction.UP)) {
                TearsOfInk.LOGGER.warn("Pantheon balcony has no support at {}", foot);
                return;
            }
        }
        for (BlockPos p : BlockPos.betweenClosed(LEFT, DECK - 1, BACK, RIGHT, DECK + 4, FRONT)) {
            if (!available(level, p, BLOCKS.get(p))) return;
        }
        for (var entry : BLOCKS.entrySet()) {
            if (!available(level, entry.getKey(), entry.getValue())) return;
        }
        for (var entry : BLOCKS.entrySet()) {
            BlockPos world = PantheonTemple.world(entry.getKey());
            if (!level.getBlockState(world).equals(entry.getValue())
                    && !PantheonTemple.setTempleBlock(level, world, entry.getValue(),
                    Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE)) {
                TearsOfInk.LOGGER.error("Pantheon balcony placement failed at {}", world);
                return;
            }
        }
        ready = true;
    }

    private static boolean available(ServerLevel level, BlockPos p, BlockState expected) {
        BlockPos world = PantheonTemple.world(p);
        BlockState existing = level.getBlockState(world);
        if (existing.isAir() || existing.equals(expected)) return true;
        TearsOfInk.LOGGER.warn("Pantheon balcony conflicts with existing block at {}", world);
        return false;
    }

    static boolean contains(ServerPlayer player) {
        var box = player.getBoundingBox();
        return box.minX >= PantheonTemple.world(new BlockPos(LEFT, 0, 0)).getX()
                && box.maxX <= PantheonTemple.world(new BlockPos(RIGHT + 1, 0, 0)).getX()
                && box.minY >= ARRIVAL.getY() - .01 && box.maxY <= ARRIVAL.getY() + 4
                && box.minZ >= BACK && box.maxZ <= FRONT + 1;
    }

    static void arrive(ServerPlayer player) {
        Vec3 to = Vec3.atBottomCenterOf(ARRIVAL);
        player.stopRiding();
        player.stopUsingItem();
        player.connection.teleport(to.x, to.y, to.z, 0, 12);
        player.setDeltaMovement(Vec3.ZERO);
        player.resetFallDistance();
    }
}
