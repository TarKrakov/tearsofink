package com.tarkrakov.tearsofink.world.blackwood;

import com.tarkrakov.tearsofink.block.BattlefieldSceneBlock;
import com.tarkrakov.tearsofink.block.ModBlocks;
import com.tarkrakov.tearsofink.world.battlefield.BattlefieldPosedScenes.Scenario;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;

final class BlackwoodArenaDecor {
    private BlackwoodArenaDecor() {}

    static BlockState at(BlockPos local) {
        return switch (local.getX()) {
            case 19 -> local.getZ() == -9 ? banner(Direction.EAST) : local.getZ() == -27 ? weapons(Scenario.BLADE_FAN, 1) : null;
            case 61 -> local.getZ() == -10 ? banner(Direction.WEST) : local.getZ() == -28 ? weapons(Scenario.FINAL_TRACE, 0) : null;
            default -> null;
        };
    }

    private static BlockState banner(Direction facing) {
        return ModBlocks.BATTLEFIELD_BANNER.defaultBlockState()
                .setValue(HorizontalDirectionalBlock.FACING, facing);
    }

    private static BlockState weapons(Scenario scenario, int variant) {
        return ModBlocks.BATTLEFIELD_SCENE.defaultBlockState().setValue(BattlefieldSceneBlock.SCENE, scenario.ordinal())
                .setValue(BattlefieldSceneBlock.VARIANT, variant).setValue(BattlefieldSceneBlock.LAYOUT, 2);
    }
}
