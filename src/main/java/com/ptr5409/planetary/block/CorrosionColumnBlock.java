package com.ptr5409.planetary.block;

import com.ptr5409.planetary.registry.ModFluids;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

// 排泄柱主体为完整柱块，独立石锥末端收尖且保留尖端周围液氨。
public final class CorrosionColumnBlock extends Block {
    public static final BooleanProperty TIP = BooleanProperty.create("tip");
    public static final BooleanProperty AMMONIA_LOGGED = BooleanProperty.create("ammonia_logged");
    private final boolean defaultTip;
    public CorrosionColumnBlock(Properties properties) { this(properties, false); }
    public CorrosionColumnBlock(Properties properties, boolean defaultTip) {
        // 主体必须参与遮挡，否则相邻液氨的流动侧面会盖到整个柱身上；尖顶单独返回空遮挡形状。
        super(properties.dynamicShape());
        this.defaultTip = defaultTip;
        registerDefaultState(defaultBlockState().setValue(TIP, defaultTip).setValue(AMMONIA_LOGGED, false));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(TIP, AMMONIA_LOGGED); }
    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(AMMONIA_LOGGED, defaultTip
                && context.getLevel().getFluidState(context.getClickedPos()).getType().isSame(ModFluids.SOURCE.get()));
    }
    @Override public VoxelShape getOcclusionShape(BlockState state, BlockGetter level, BlockPos pos) {
        return state.getValue(TIP) ? Shapes.empty() : Shapes.block();
    }
    @Override public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(TIP) ? Shapes.or(Block.box(1,0,1,15,5,15), Block.box(4,5,4,12,11,12), Block.box(6,11,6,10,16,10)) : Shapes.block();
    }
    @Override public FluidState getFluidState(BlockState state) {
        return state.getValue(TIP) && state.getValue(AMMONIA_LOGGED)
                ? ModFluids.SOURCE.get().defaultFluidState() : super.getFluidState(state);
    }
    @Override public BlockState updateShape(BlockState state, Direction side, BlockState adjacent, LevelAccessor level, BlockPos pos, BlockPos adjacentPos) {
        if (state.getValue(AMMONIA_LOGGED)) level.scheduleTick(pos, ModFluids.SOURCE.get(), ModFluids.SOURCE.get().getTickDelay(level));
        return super.updateShape(state, side, adjacent, level, pos, adjacentPos);
    }
}
