package com.ptr5409.planetary.machine;

import com.ptr5409.planetary.registry.ModItems;
import com.ptr5409.planetary.registry.ModMachineRecipes;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

public class AnalyzerBlockEntity extends MachineBlockEntity {
    public static final int SAMPLE = 0;
    public static final int BLANK_CARD = 1;
    public static final int WRITTEN_CARD = 2;
    public static final int PREVIEW_SIZE = 6;
    private boolean enabled;
    private ItemStack pendingCard = ItemStack.EMPTY;
    private List<ItemStack> products = List.of();
    private ResourceLocation activeRecipe;

    public AnalyzerBlockEntity(BlockPos pos, BlockState state) {
        super(pos, state);
    }

    public boolean isEnabled() {
        return enabled;
    }

    public List<ItemStack> products() {
        return products;
    }

    public void toggleEnabled() {
        enabled = !enabled;
        if (!enabled) {
            setProgressZero();
            setStatusMask(statusMask() & ~STATUS_WORKING);
        }
        notifyChanged();
    }

    public boolean acceptsSample(ItemStack stack) {
        return level != null && level.getRecipeManager().getAllRecipesFor(ModMachineRecipes.TYPE).stream()
                .anyMatch(recipe -> recipe.machine().equals("analyzer") && !recipe.primaryInputs().isEmpty()
                        && recipe.primaryInputs().get(0).test(stack));
    }

    @Nullable
    @Override
    public MachineRecipe findRecipe() {
        if (!enabled || !pendingCard.isEmpty() || !items().getStackInSlot(WRITTEN_CARD).isEmpty()) {
            return null;
        }
        return super.findRecipe();
    }

    @Override
    public void workOneTick(MachineRecipe recipe) {
        if (!recipe.id().equals(activeRecipe)) {
            setProgressZero();
            activeRecipe = recipe.id();
        }
        super.workOneTick(recipe);
        setChanged();
    }

    @Override
    protected void finishRecipe(MachineRecipe recipe) {
        items().extractItem(SAMPLE, 1, false);
        pendingCard = recipe.outputs().get(0).copy();
        products = findProducts(pendingCard);
        activeRecipe = null;
        setProgressZero();
        notifyChanged();
    }

    private List<ItemStack> findProducts(ItemStack card) {
        var result = new ArrayList<ItemStack>();
        var recipes = level.getRecipeManager().getAllRecipesFor(ModMachineRecipes.TYPE).stream()
                .filter(recipe -> recipe.machine().equals("crushing_separator") || recipe.machine().equals("liquid_separator"))
                .filter(recipe -> recipe.conditionInputs().stream().anyMatch(input -> input.ingredient().test(card)))
                .sorted(Comparator.comparing(MachineRecipe::id)).toList();
        for (var recipe : recipes) {
            for (var product : recipe.outputs()) {
                if (result.stream().noneMatch(existing -> ItemStack.matches(existing, product))) {
                    result.add(product.copy());
                    if (result.size() == PREVIEW_SIZE) {
                        return List.copyOf(result);
                    }
                }
            }
        }
        return List.copyOf(result);
    }

    @Override
    public void refreshLocalStatus() {
        super.refreshLocalStatus();
        if (!pendingCard.isEmpty() && items().getStackInSlot(WRITTEN_CARD).isEmpty()
                && items().getStackInSlot(BLANK_CARD).is(ModItems.DATA_CARD.get())) {
            items().extractItem(BLANK_CARD, 1, false);
            items().setStackInSlot(WRITTEN_CARD, pendingCard.copyWithCount(1));
            pendingCard = ItemStack.EMPTY;
            products = List.of();
            notifyChanged();
        }
    }

    private void notifyChanged() {
        setChanged();
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    public void saveAnalysis(CompoundTag tag) {
        tag.put("PendingCard", pendingCard.save(new CompoundTag()));
        writeProducts(tag);
    }

    private void writeProducts(CompoundTag tag) {
        var list = new ListTag();
        for (var product : products) {
            list.add(product.save(new CompoundTag()));
        }
        tag.put("AnalysisProducts", list);
    }

    private void readProducts(CompoundTag tag) {
        products = tag.getList("AnalysisProducts", Tag.TAG_COMPOUND).stream().limit(PREVIEW_SIZE)
                .map(entry -> ItemStack.of((CompoundTag) entry)).toList();
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        saveAnalysis(tag);
        tag.putBoolean("AnalyzerEnabled", enabled);
        if (activeRecipe != null) {
            tag.putString("ActiveAnalysis", activeRecipe.toString());
        }
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        pendingCard = ItemStack.of(tag.getCompound("PendingCard"));
        enabled = tag.getBoolean("AnalyzerEnabled");
        activeRecipe = tag.contains("ActiveAnalysis") ? ResourceLocation.tryParse(tag.getString("ActiveAnalysis")) : null;
        if (pendingCard.isEmpty()) {
            products = List.of();
        } else {
            readProducts(tag);
        }
    }

    @Override
    public CompoundTag getUpdateTag() {
        var tag = super.getUpdateTag();
        tag.putBoolean("AnalyzerEnabled", enabled);
        writeProducts(tag);
        return tag;
    }

    @Override
    public void handleUpdateTag(CompoundTag tag) {
        super.handleUpdateTag(tag);
        enabled = tag.getBoolean("AnalyzerEnabled");
        readProducts(tag);
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new AnalyzerMenu(id, inventory, this);
    }
}
