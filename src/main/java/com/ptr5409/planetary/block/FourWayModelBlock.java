package com.ptr5409.planetary.block;

import com.ptr5409.planetary.registry.ModFluids;
import com.ptr5409.planetary.registry.ModItems;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BucketPickup;
import net.minecraft.world.level.block.LiquidBlockContainer;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

// 四向器官模型保留镂空与液氨，避免挡掉邻块面或在水下制造空气腔。
public final class FourWayModelBlock extends Block implements LiquidBlockContainer, BucketPickup {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty AMMONIA_LOGGED = BooleanProperty.create("ammonia_logged");
    public enum Form { BONE, SIEVE, VALVE }
    private final Form form;

    public FourWayModelBlock(Properties properties, Form form) {
        super(properties.noOcclusion());
        this.form = form;
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH).setValue(AMMONIA_LOGGED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, AMMONIA_LOGGED);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite())
                .setValue(AMMONIA_LOGGED, context.getLevel().getFluidState(context.getClickedPos()).getType()
                        .isSame(ModFluids.SOURCE.get()));
    }

    @Override public BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }
    @Override public BlockState mirror(BlockState state, Mirror mirror) { return rotate(state, mirror.getRotation(state.getValue(FACING))); }
    @Override public VoxelShape getOcclusionShape(BlockState state, BlockGetter level, BlockPos pos) { return Shapes.empty(); }
    @Override public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        if (form == Form.SIEVE) return Block.box(0, 0, 0, 16, 4, 16);
        if (form == Form.VALVE) return Shapes.or(Block.box(0, 0, 0, 16, 8, 16), Block.box(2, 8, 2, 14, 23, 14));
        return switch (state.getValue(FACING)) {
            case SOUTH -> Block.box(0, 0, 0, 16, 16, 10);
            case EAST -> Block.box(0, 0, 0, 10, 16, 16);
            case WEST -> Block.box(6, 0, 0, 16, 16, 16);
            default -> Block.box(0, 0, 6, 16, 16, 16);
        };
    }
    @Override public FluidState getFluidState(BlockState state) {
        return state.getValue(AMMONIA_LOGGED) ? ModFluids.SOURCE.get().defaultFluidState() : super.getFluidState(state);
    }
    @Override public BlockState updateShape(BlockState state, Direction direction, BlockState adjacent,
                                            LevelAccessor level, BlockPos pos, BlockPos adjacentPos) {
        if (state.getValue(AMMONIA_LOGGED)) level.scheduleTick(pos, ModFluids.SOURCE.get(), ModFluids.SOURCE.get().getTickDelay(level));
        return super.updateShape(state, direction, adjacent, level, pos, adjacentPos);
    }
    @Override public boolean canPlaceLiquid(BlockGetter level, BlockPos pos, BlockState state, Fluid fluid) {
        return !state.getValue(AMMONIA_LOGGED) && fluid.isSame(ModFluids.SOURCE.get());
    }
    @Override public boolean placeLiquid(LevelAccessor level, BlockPos pos, BlockState state, FluidState fluid) {
        if (!canPlaceLiquid(level, pos, state, fluid.getType())) return false;
        if (!level.isClientSide()) {
            level.setBlock(pos, state.setValue(AMMONIA_LOGGED, true), 3);
            level.scheduleTick(pos, ModFluids.SOURCE.get(), ModFluids.SOURCE.get().getTickDelay(level));
        }
        return true;
    }
    @Override public ItemStack pickupBlock(LevelAccessor level, BlockPos pos, BlockState state) {
        if (!state.getValue(AMMONIA_LOGGED)) return ItemStack.EMPTY;
        level.setBlock(pos, state.setValue(AMMONIA_LOGGED, false), 3);
        return new ItemStack(ModItems.LIQUID_AMMONIA_BUCKET.get());
    }
    @Override public Optional<SoundEvent> getPickupSound() { return Optional.of(SoundEvents.BUCKET_FILL); }
}
