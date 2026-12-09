package com.ptr5409.planetary.block;

import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.HugeMushroomBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

// 沿用蘑菇块的六面皮层状态，破开胞团后内部组织保持裸露。
public final class CavityFormBlock extends HugeMushroomBlock {
    public CavityFormBlock(Properties properties) { super(properties); }

    public static BlockState clusterState(BlockState state, BlockPos pos, Set<BlockPos> cells) {
        for (Direction direction : Direction.values()) state = state.setValue(face(direction), !cells.contains(pos.relative(direction)));
        return state;
    }

    private static BooleanProperty face(Direction direction) {
        return switch (direction) {
            case NORTH -> NORTH; case SOUTH -> SOUTH; case EAST -> EAST;
            case WEST -> WEST; case UP -> UP; case DOWN -> DOWN;
        };
    }
}
