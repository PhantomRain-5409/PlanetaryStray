package com.ptr5409.planetary.block;

import com.ptr5409.planetary.registry.ModBlocks;
import com.ptr5409.planetary.worldgen.PlanetIx;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

// 行星冰岩在其他维度放置后风化为碎裂冰岩。
public final class PlanetaryIceBlock extends Block {
    public PlanetaryIceBlock(Properties properties) {
        super(properties);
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
        if (!PlanetIx.isDimension(level)) {
            level.setBlockAndUpdate(pos, ModBlocks.FRACTURED_ICE_MATRIX.get().defaultBlockState());
        }
    }
}
