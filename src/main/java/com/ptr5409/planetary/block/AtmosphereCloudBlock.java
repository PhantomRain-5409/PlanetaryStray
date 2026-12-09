package com.ptr5409.planetary.block;

import com.ptr5409.planetary.worldgen.PlanetIx;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

// 行星 IX 高空云带方块，可穿过，并在其他维度放置时消散。
public final class AtmosphereCloudBlock extends Block {
    public AtmosphereCloudBlock(Properties properties) {
        super(properties.noCollission().noOcclusion().strength(0.0F, 100.0F));
    }

    @Override
    public boolean skipRendering(BlockState state, BlockState adjacentState, Direction direction) {
        return adjacentState.getBlock() instanceof AtmosphereCloudBlock
                || super.skipRendering(state, adjacentState, direction);
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean moving) {
        super.onPlace(state, level, pos, oldState, moving);
        if (level instanceof ServerLevel server && !PlanetIx.isDimension(level)) {
            server.scheduleTick(pos, this, 1);
        }
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, net.minecraft.util.RandomSource random) {
        if (!PlanetIx.isDimension(level)) level.removeBlock(pos, false);
    }
}
