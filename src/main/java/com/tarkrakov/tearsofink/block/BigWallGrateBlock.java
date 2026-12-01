package com.tarkrakov.tearsofink.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;

/** A thin, waterloggable connected grate using vanilla iron-bars collision and connections. */
public final class BigWallGrateBlock extends IronBarsBlock {
    public static final MapCodec<BigWallGrateBlock> CODEC = simpleCodec(BigWallGrateBlock::new);

    public BigWallGrateBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    @Override
    public MapCodec<? extends IronBarsBlock> codec() {
        return CODEC;
    }
}
