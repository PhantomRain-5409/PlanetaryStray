package com.ptr5409.planetary.client.jei;

import com.ptr5409.planetary.PlanetaryStray;
import com.ptr5409.planetary.machine.MachineRecipe;
import com.ptr5409.planetary.registry.ModBlocks;
import com.ptr5409.planetary.registry.ModMachineRecipes;
import java.util.List;
import java.util.function.Supplier;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;

// 将各工业机器的 JSON 配方分别接入 JEI 分类。
@JeiPlugin
public final class PlanetaryStrayJeiPlugin implements IModPlugin {
    private static final List<MachineDefinition> MACHINES = List.of(
            new MachineDefinition("assembly_machine", ModBlocks.ASSEMBLY_MACHINE::get),
            new MachineDefinition("analyzer", ModBlocks.ANALYZER::get),
            new MachineDefinition("crushing_separator", ModBlocks.CRUSHING_SEPARATOR::get),
            new MachineDefinition("reduction_furnace", ModBlocks.REDUCTION_FURNACE::get),
            new MachineDefinition("arc_furnace", ModBlocks.ARC_FURNACE::get),
            new MachineDefinition("electrolysis_machine", ModBlocks.ELECTROLYSIS_MACHINE::get),
            new MachineDefinition("fiber_synthesizer", ModBlocks.FIBER_SYNTHESIZER::get),
            new MachineDefinition("liquid_separator", ModBlocks.LIQUID_SEPARATOR::get),
            new MachineDefinition("reaction_vessel", ModBlocks.REACTION_VESSEL::get)
    );
    @Override
    public ResourceLocation getPluginUid() {
        return new ResourceLocation(PlanetaryStray.MOD_ID, "jei_plugin");
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        var guiHelper = registration.getJeiHelpers().getGuiHelper();
        registration.addRecipeCategories(MACHINES.stream()
                .map(machine -> new MachineRecipeCategory(machine.id(), machine.block().get(), guiHelper))
                .toArray(MachineRecipeCategory[]::new));
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        var level = Minecraft.getInstance().level;
        if (level == null) return;
        List<MachineRecipe> recipes = level.getRecipeManager().getAllRecipesFor(ModMachineRecipes.TYPE);
        for (MachineDefinition machine : MACHINES) {
            var category = categoryType(machine.id());
            registration.addRecipes(category, recipes.stream()
                    .filter(recipe -> recipe.machine().equals(machine.id())).toList());
        }
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        for (MachineDefinition machine : MACHINES) {
            registration.addRecipeCatalyst(machine.block().get(), categoryType(machine.id()));
        }
    }

    static mezz.jei.api.recipe.RecipeType<MachineRecipe> categoryType(String machineId) {
        return mezz.jei.api.recipe.RecipeType.create(PlanetaryStray.MOD_ID, "machine/" + machineId,
                MachineRecipe.class);
    }

    private record MachineDefinition(String id, Supplier<Block> block) { }
}
