package com.tarkrakov.tearsofink.pantheon;

import com.tarkrakov.tearsofink.block.BattlefieldBannerBlock;
import com.tarkrakov.tearsofink.block.BattlefieldSceneBlock;
import com.tarkrakov.tearsofink.block.ModBlocks;
import com.tarkrakov.tearsofink.world.battlefield.BattlefieldPosedScenes.Scenario;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;

final class BerengarBattlefield {
    private static final Map<BlockPos, BlockState> DECOR = Map.of(
            new BlockPos(38, 2, 73), banner(BattlefieldBannerBlock.Faction.REGULAR, Direction.EAST, 0),
            new BlockPos(77, 2, 73), banner(BattlefieldBannerBlock.Faction.REGULAR, Direction.WEST, 0),
            new BlockPos(38, 2, 101), banner(BattlefieldBannerBlock.Faction.HUNTER, Direction.NORTH, 3),
            new BlockPos(78, 2, 101), banner(BattlefieldBannerBlock.Faction.SOUL, Direction.NORTH, 4),
            new BlockPos(41, 2, 77), weapons(Scenario.BLADE_FAN, 1),
            new BlockPos(75, 2, 78), weapons(Scenario.SPEAR_COLLAPSE, 2),
            new BlockPos(40, 2, 97), weapons(Scenario.INK_HUNTER_SWEEP, 2),
            new BlockPos(76, 2, 97), weapons(Scenario.FINAL_TRACE, 0));

    private BerengarBattlefield() {}

    static BlockState block(BlockPos cell, BlockState neutral) {
        if (cell.getY() == 2 && neutral.isAir()) return DECOR.getOrDefault(cell, neutral);
        int x = cell.getX() - 58;
        int z = cell.getZ() - 86;
        int radius = x * x + z * z;
        if (cell.getY() != 1 || radius > 37 * 37 || Math.abs(x) < 3) return neutral;
        int grain = Math.floorMod(x * 103 + z * 167 + x * z * 13, 17);
        if (radius >= 33 * 33 || grain == 0) return Blocks.POLISHED_DEEPSLATE.defaultBlockState();
        return grain < 4 ? Blocks.CRACKED_DEEPSLATE_TILES.defaultBlockState()
                : Blocks.DEEPSLATE_TILES.defaultBlockState();
    }

    private static BlockState banner(BattlefieldBannerBlock.Faction faction, Direction direction, int lean) {
        return ModBlocks.BATTLEFIELD_BANNER.defaultBlockState()
                .setValue(BattlefieldBannerBlock.FACTION, faction)
                .setValue(BattlefieldBannerBlock.LEAN, lean)
                .setValue(HorizontalDirectionalBlock.FACING, direction);
    }

    private static BlockState weapons(Scenario scenario, int variant) {
        return ModBlocks.BATTLEFIELD_SCENE.defaultBlockState()
                .setValue(BattlefieldSceneBlock.SCENE, scenario.ordinal())
                .setValue(BattlefieldSceneBlock.VARIANT, variant)
                .setValue(BattlefieldSceneBlock.LAYOUT, 2);
    }
}
