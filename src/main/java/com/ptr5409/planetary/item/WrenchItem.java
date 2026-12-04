package com.ptr5409.planetary.item;

import com.ptr5409.planetary.machine.AnalyzerBlockEntity;
import com.ptr5409.planetary.machine.MachineBlock;
import com.ptr5409.planetary.machine.MachineBlockEntity;
import com.ptr5409.planetary.machine.MachineModuleBlock;
import com.ptr5409.planetary.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.sounds.SoundSource;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;

// 潜行右键收回机器方块及其物品库存，清除运行状态。
public class WrenchItem extends Item {
    public WrenchItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (!context.isSecondaryUseActive()) return InteractionResult.PASS;
        BlockPos pos = context.getClickedPos();
        BlockState state = context.getLevel().getBlockState(pos);
        Block block = state.getBlock();
        if (!(block instanceof MachineBlock) && !(block instanceof MachineModuleBlock)
                && block != ModBlocks.MACHINE_FRAME.get() && block != ModBlocks.ENERGY_BRIDGE.get()) {
            return InteractionResult.PASS;
        }
        if (context.getLevel().isClientSide) return InteractionResult.SUCCESS;
        if (context.getPlayer() == null) return InteractionResult.PASS;

        ItemStack recovered = new ItemStack(block.asItem());
        if (context.getLevel().getBlockEntity(pos) instanceof MachineBlockEntity machine) {
            // 仅回存物品库存；能量、进度等机器运行状态随拆除清空。
            recovered.getOrCreateTagElement("BlockEntityTag").put("Items", machine.items().serializeNBT());
            if (machine instanceof AnalyzerBlockEntity analyzer) {
                analyzer.saveAnalysis(recovered.getOrCreateTagElement("BlockEntityTag"));
            }
            for (int slot = 0; slot < machine.items().getSlots(); slot++) {
                machine.items().setStackInSlot(slot, ItemStack.EMPTY);
            }
        }

        if (!context.getPlayer().getAbilities().instabuild) {
            context.getItemInHand().hurtAndBreak(1, context.getPlayer(),
                    player -> player.broadcastBreakEvent(context.getHand()));
        }
        if (!context.getPlayer().getInventory().add(recovered)) {
            Block.popResource(context.getLevel(), pos, recovered);
        }
        var sound = state.getSoundType(context.getLevel(), pos, context.getPlayer());
        context.getLevel().playSound(null, pos, sound.getBreakSound(), SoundSource.BLOCKS,
                (sound.getVolume() + 1.0F) * 0.5F, sound.getPitch() * 0.8F);
        if (context.getLevel() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state),
                    pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                    32, 0.35, 0.35, 0.35, 0.12);
        }
        context.getLevel().removeBlock(pos, false);
        return InteractionResult.CONSUME;
    }
}
