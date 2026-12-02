package com.ptr5409.planetary.machine;

import java.util.List;
import java.util.Set;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import com.ptr5409.planetary.registry.ModMachineRecipes;

// 配方声明机器、三组物品输入、邻接模块条件、加工时长与多路产物。
public record MachineRecipe(ResourceLocation id, String machine, List<Ingredient> primaryInputs,
                            List<Ingredient> secondaryInputs, List<ConditionInput> conditionInputs,
                            Set<String> requiredConditions, List<ItemStack> outputs, int duration)
        implements Recipe<Container> {

    public record ConditionInput(Ingredient ingredient, boolean consume) {
    }

    @Override
    public boolean matches(Container container, Level level) {
        int slot = 0;
        for (Ingredient ingredient : primaryInputs) {
            if (slot >= container.getContainerSize() || !ingredient.test(container.getItem(slot++))) return false;
        }
        for (Ingredient ingredient : secondaryInputs) {
            if (slot >= container.getContainerSize() || !ingredient.test(container.getItem(slot++))) return false;
        }
        for (ConditionInput condition : conditionInputs) {
            if (slot >= container.getContainerSize() || !condition.ingredient().test(container.getItem(slot++))) return false;
        }
        return true;
    }

    public boolean matchesMachine(MachineBlockEntity machineEntity, Set<String> activeConditions) {
        if (!machine.equals(machineEntity.machineId()) || !activeConditions.containsAll(requiredConditions)) return false;
        int slot = 0;
        for (Ingredient ingredient : primaryInputs) {
            if (slot >= machineEntity.layout().inputs() || !ingredient.test(machineEntity.items().getStackInSlot(slot++))) return false;
        }
        for (Ingredient ingredient : secondaryInputs) {
            if (slot >= machineEntity.layout().inputs() || !ingredient.test(machineEntity.items().getStackInSlot(slot++))) return false;
        }
        slot = machineEntity.layout().inputs();
        for (ConditionInput condition : conditionInputs) {
            if (slot >= machineEntity.layout().inputs() + machineEntity.layout().conditions()
                    || !condition.ingredient().test(machineEntity.items().getStackInSlot(slot++))) return false;
        }
        return outputFits(machineEntity);
    }

    private boolean outputFits(MachineBlockEntity machineEntity) {
        int start = machineEntity.layout().inputs() + machineEntity.layout().conditions();
        boolean[] used = new boolean[machineEntity.layout().outputs()];
        for (ItemStack output : outputs) {
            boolean placed = false;
            for (int i = 0; i < used.length; i++) {
                int index = start + i;
                ItemStack present = machineEntity.items().getStackInSlot(index);
                if (!used[i] && (present.isEmpty() || ItemStack.isSameItemSameTags(present, output))
                        && present.getCount() + output.getCount() <= Math.min(present.getMaxStackSize(), output.getMaxStackSize())) {
                    used[i] = true;
                    placed = true;
                    break;
                }
            }
            if (!placed) return false;
        }
        return true;
    }

    public void craft(MachineBlockEntity machineEntity) {
        int slot = 0;
        for (Ingredient ingredient : primaryInputs) machineEntity.items().extractItem(slot++, 1, false);
        for (Ingredient ingredient : secondaryInputs) machineEntity.items().extractItem(slot++, 1, false);
        slot = machineEntity.layout().inputs();
        for (ConditionInput condition : conditionInputs) {
            if (condition.consume()) machineEntity.items().extractItem(slot, 1, false);
            slot++;
        }
        int outputStart = machineEntity.layout().inputs() + machineEntity.layout().conditions();
        for (ItemStack output : outputs) {
            ItemStack remainder = output.copy();
            for (int i = 0; i < machineEntity.layout().outputs() && !remainder.isEmpty(); i++) {
                remainder = machineEntity.items().insertItem(outputStart + i, remainder, false);
            }
            if (!remainder.isEmpty()) throw new IllegalStateException("Machine output changed during craft: " + id);
        }
        machineEntity.setProgress(0);
    }

    @Override public ItemStack assemble(Container container, RegistryAccess registryAccess) {
        return outputs.isEmpty() ? ItemStack.EMPTY : outputs.get(0).copy();
    }
    @Override public boolean canCraftInDimensions(int width, int height) { return true; }
    @Override public ItemStack getResultItem(RegistryAccess registryAccess) {
        return outputs.isEmpty() ? ItemStack.EMPTY : outputs.get(0).copy();
    }
    @Override public ResourceLocation getId() { return id; }
    @Override public RecipeSerializer<?> getSerializer() { return com.ptr5409.planetary.registry.ModMachineRecipes.SERIALIZER.get(); }
    @Override public RecipeType<?> getType() { return ModMachineRecipes.TYPE; }
    @Override public NonNullList<Ingredient> getIngredients() {
        NonNullList<Ingredient> result = NonNullList.create();
        result.addAll(primaryInputs);
        result.addAll(secondaryInputs);
        conditionInputs.forEach(input -> result.add(input.ingredient()));
        return result;
    }
}
