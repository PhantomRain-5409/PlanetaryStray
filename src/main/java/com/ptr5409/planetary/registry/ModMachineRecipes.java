package com.ptr5409.planetary.registry;

import com.ptr5409.planetary.PlanetaryStray;
import com.ptr5409.planetary.machine.MachineRecipe;
import com.ptr5409.planetary.machine.MachineRecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

// 注册机器配方序列化器；配方通过 planetary_stray:machine 类型的 JSON 数据加载。
public final class ModMachineRecipes {
    public static final DeferredRegister<net.minecraft.world.item.crafting.RecipeSerializer<?>> SERIALIZERS =
            DeferredRegister.create(ForgeRegistries.RECIPE_SERIALIZERS, PlanetaryStray.MOD_ID);
    public static final RegistryObject<MachineRecipeSerializer> SERIALIZER =
            SERIALIZERS.register("machine", MachineRecipeSerializer::new);
    public static final RecipeType<MachineRecipe> TYPE = new RecipeType<>() {
        @Override public String toString() { return PlanetaryStray.MOD_ID + ":machine"; }
    };

    private ModMachineRecipes() {
    }
}
