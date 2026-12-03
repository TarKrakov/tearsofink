package com.tarkrakov.tearsofink.pantheon;

import com.tarkrakov.tearsofink.world.blackwood.BlackwoodTemplates;
import com.tarkrakov.tearsofink.world.blackwood.BlackwoodTemplates.Kind;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.LinkedHashMap;
import java.util.Map;

/** The front arch and adjoining wall courses, fitted between the rear rows of pillars. */
final class BerengarGate {
    static final BlockPos SPAWN = PantheonTemple.world(new BlockPos(58, 18, 118));
    static final BlockPos LANDING = PantheonTemple.world(new BlockPos(58, 2, 104));
    static final AABB UPPER_MASONRY = new AABB(
            Vec3.atLowerCornerOf(PantheonTemple.world(new BlockPos(35, 14, 115))),
            Vec3.atLowerCornerOf(PantheonTemple.world(new BlockPos(82, 20, 121))));

    private BerengarGate() {}

    static Map<BlockPos, BlockState> blocks() {
        Map<BlockPos, BlockState> blocks = new LinkedHashMap<>();
        copy(blocks, Kind.GATE, new BlockPos(25, 0, 5), new BlockPos(55, 14, 10), new BlockPos(18, 2, 110));
        // Straight modules line up three blocks forward in normalized template coordinates.
        wings(blocks, 0, 14, 2);
        wings(blocks, 30, 32, -13);
        // Span the arch with the solid course of the original wall walk.
        copy(blocks, Kind.WALL, new BlockPos(0, 29, 5), new BlockPos(16, 29, 8), new BlockPos(50, -12, 112));
        return blocks;
    }

    private static void wings(Map<BlockPos, BlockState> blocks, int low, int high, int yOffset) {
        copy(blocks, Kind.WALL, new BlockPos(24, low, 2), new BlockPos(31, high, 7), new BlockPos(11, yOffset, 113));
        copy(blocks, Kind.WALL, new BlockPos(0, low, 2), new BlockPos(7, high, 7), new BlockPos(74, yOffset, 113));
    }

    private static void copy(Map<BlockPos, BlockState> blocks, Kind kind, BlockPos min, BlockPos max, BlockPos offset) {
        BlackwoodTemplates.visitSlice(kind, min, max, (pos, state) -> blocks.put(pos.offset(offset), state));
    }

    static boolean entrance(Vec3 at) {
        return Math.abs(at.x - (SPAWN.getX() + .5)) <= 1
                && at.z >= LANDING.getZ() && at.z <= SPAWN.getZ() + 1
                && at.y >= LANDING.getY() && at.y <= SPAWN.getY() + 2;
    }
}
