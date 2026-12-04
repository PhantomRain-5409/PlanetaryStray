package com.ptr5409.planetary.machine;

import com.ptr5409.planetary.registry.ModBlockEntities;
import com.ptr5409.planetary.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.network.NetworkHooks;
import net.minecraft.world.level.Level;
import net.minecraft.core.Direction;
import org.jetbrains.annotations.Nullable;
import net.minecraft.world.item.ItemStack;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.particles.DustParticleOptions;
import org.joml.Vector3f;

// 保存机器红石能量、加工进度和库存，并提供共享机器菜单。
public class MachineBlockEntity extends BlockEntity implements MenuProvider {
    public static final int STATUS_POWERED = 1;
    public static final int STATUS_HEATING = 1 << 1;
    public static final int STATUS_COOLING = 1 << 2;
    public static final int STATUS_CATALYST = 1 << 3;
    public static final int STATUS_WORKING = 1 << 4;
    private final ItemStackHandler items;
    private int redstoneEnergy;
    private int progress;
    private int statusMask;

    public static MachineBlockEntity create(BlockPos pos, BlockState state) {
        if (state.is(ModBlocks.ANALYZER.get())) {
            return new AnalyzerBlockEntity(pos, state);
        }
        return new MachineBlockEntity(pos, state);
    }

    public MachineBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.MACHINE.get(), pos, state);
        items = new ItemStackHandler(MachineLayout.forBlock(state.getBlock()).inventorySlots()) {
            @Override
            public int getSlotLimit(int slot) {
                if (state.is(ModBlocks.ANALYZER.get())
                        && (slot == AnalyzerBlockEntity.BLANK_CARD || slot == AnalyzerBlockEntity.WRITTEN_CARD)) {
                    return 1;
                }
                return super.getSlotLimit(slot);
            }

            @Override
            protected void onContentsChanged(int slot) {
                setChanged();
            }
        };
    }

    public ItemStackHandler items() {
        return items;
    }

    public MachineLayout layout() {
        return MachineLayout.forBlock(getBlockState().getBlock());
    }

    public int redstoneEnergy() {
        return redstoneEnergy;
    }

    public void setRedstoneEnergy(int value) {
        int capped = Math.max(0, Math.min(1000, value));
        if (redstoneEnergy != capped) {
            redstoneEnergy = capped;
            setChanged();
            if (level != null && !level.isClientSide) {
                level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
            }
        }
    }

    public String machineId() {
        return net.minecraftforge.registries.ForgeRegistries.BLOCKS.getKey(getBlockState().getBlock()).getPath();
    }

    public int energyRate() {
        return switch (machineId()) {
            case "arc_furnace", "alloy_smelter", "fiber_synthesizer", "electrolysis_machine" -> 3;
            case "analyzer", "liquid_separator", "gas_compressor" -> 1;
            default -> 2;
        };
    }

    public int progress() { return progress; }
    public void setProgress(int value) { progress = Math.max(0, Math.min(99, value)); setChanged(); }
    public void setProgressZero() { if (progress != 0) { progress = 0; setChanged(); } }

    public int statusMask() { return statusMask; }
    public boolean isWorking() { return (statusMask & STATUS_WORKING) != 0; }

    public void setStatusMask(int value) {
        int bounded = value & (STATUS_POWERED | STATUS_HEATING | STATUS_COOLING | STATUS_CATALYST | STATUS_WORKING);
        if (statusMask != bounded) {
            statusMask = bounded;
            if (level != null && !level.isClientSide) {
                level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
            }
        }
    }

    public void refreshLocalStatus() {
        if (level == null || level.isClientSide) return;
        int modules = moduleStatusMask();
        // 容许发电机在本机器之后更新；断开连接最多延迟一刻清除状态。
        if (lastNetworkTick == Long.MIN_VALUE || level.getGameTime() - lastNetworkTick > 1) setStatusMask(modules);
        else setStatusMask((statusMask & (STATUS_POWERED | STATUS_WORKING)) | modules);
    }

    private long lastNetworkTick = Long.MIN_VALUE;

    public void setNetworkStatus(int value) {
        lastNetworkTick = level == null ? Long.MIN_VALUE : level.getGameTime();
        setStatusMask(value | moduleStatusMask());
    }

    private int moduleStatusMask() {
        Set<String> conditions = activeConditions();
        int result = 0;
        if (conditions.contains("heating_enabled")) result |= STATUS_HEATING;
        if (conditions.contains("cooling_enabled")) result |= STATUS_COOLING;
        if (conditions.contains("catalyst_enabled")) result |= STATUS_CATALYST;
        return result;
    }

    public static void serverTick(Level tickLevel, BlockPos pos, BlockState state, MachineBlockEntity machine) {
        if (!(tickLevel instanceof ServerLevel level)) return;
        if (machine.machineId().equals("redstone_generator")) {
            RedstoneEnergyNetwork.tick(machine);
        } else {
            machine.refreshLocalStatus();
        }
        if ((machine.statusMask & STATUS_POWERED) != 0
                && Math.floorMod(level.getGameTime() + pos.asLong(), 5L) == 0L) {
            Direction face = Direction.from2DDataValue(level.random.nextInt(4));
            double x = pos.getX() + 0.5 + face.getStepX() * 0.56 + face.getStepZ() * (level.random.nextDouble() - 0.5) * 0.8;
            double y = pos.getY() + 0.15 + level.random.nextDouble() * 0.7;
            double z = pos.getZ() + 0.5 + face.getStepZ() * 0.56 + face.getStepX() * (level.random.nextDouble() - 0.5) * 0.8;
            DustParticleOptions redstone = new DustParticleOptions(new Vector3f(0.62F, 0.11F, 0.07F), 0.45F);
            level.sendParticles(redstone, x, y, z, 1, 0.015, 0.025, 0.015, 0.002);
        }
    }

    public Set<String> activeConditions() {
        if (level == null) return Set.of();
        Set<String> conditions = new HashSet<>();
        for (Direction direction : Direction.values()) {
            BlockState adjacent = level.getBlockState(worldPosition.relative(direction));
            switch (net.minecraftforge.registries.ForgeRegistries.BLOCKS.getKey(adjacent.getBlock()).getPath()) {
                case "catalyst_module" -> conditions.add("catalyst_enabled");
                case "heating_module" -> conditions.add("heating_enabled");
                case "cooling_module" -> conditions.add("cooling_enabled");
            }
        }
        return conditions;
    }

    @Nullable
    public MachineRecipe findRecipe() {
        if (level == null) return null;
        for (MachineRecipe recipe : level.getRecipeManager().getAllRecipesFor(com.ptr5409.planetary.registry.ModMachineRecipes.TYPE)) {
            if (recipe.matchesMachine(this, activeConditions())) return recipe;
        }
        return null;
    }

    public boolean canWork() { return findRecipe() != null; }

    public void workOneTick(MachineRecipe recipe) {
        progress++;
        if (progress >= recipe.duration()) {
            finishRecipe(recipe);
        }
    }

    protected void finishRecipe(MachineRecipe recipe) {
        recipe.craft(this);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.put("Items", items.serializeNBT());
        tag.putInt("RedstoneEnergy", redstoneEnergy);
        tag.putInt("Progress", progress);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        if (tag.contains("Items")) {
            items.deserializeNBT(tag.getCompound("Items"));
        }
        redstoneEnergy = Math.max(0, Math.min(1000, tag.getInt("RedstoneEnergy")));
        progress = Math.max(0, Math.min(99, tag.getInt("Progress")));
        statusMask = 0;
    }

    @Override
    public CompoundTag getUpdateTag() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("Status", statusMask);
        tag.putInt("RedstoneEnergy", redstoneEnergy);
        tag.putInt("Progress", progress);
        return tag;
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public void handleUpdateTag(CompoundTag tag) {
        statusMask = tag.getInt("Status");
        redstoneEnergy = tag.getInt("RedstoneEnergy");
        progress = tag.getInt("Progress");
    }

    @Override
    public void onDataPacket(net.minecraft.network.Connection connection, ClientboundBlockEntityDataPacket packet) {
        if (packet.getTag() != null) {
            handleUpdateTag(packet.getTag());
        }
    }

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new MachineMenu(id, inventory, this);
    }

    public void openMenu(Player player) {
        if (player instanceof ServerPlayer serverPlayer) {
            NetworkHooks.openScreen(serverPlayer, this, buffer -> buffer.writeBlockPos(worldPosition));
        }
    }
}
