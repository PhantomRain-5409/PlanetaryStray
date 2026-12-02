package com.ptr5409.planetary.machine;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraftforge.registries.ForgeRegistries;

// JSON与网络同步共用的机器配方序列化器。
public final class MachineRecipeSerializer implements RecipeSerializer<MachineRecipe> {
    @Override
    public MachineRecipe fromJson(ResourceLocation id, JsonObject json) {
        ResourceLocation machineId = new ResourceLocation(GsonHelper.getAsString(json, "machine"));
        if (!"planetary_stray".equals(machineId.getNamespace())
                || ForgeRegistries.BLOCKS.getValue(machineId) == null) {
            throw new JsonSyntaxException("Unknown machine block: " + machineId);
        }
        List<Ingredient> primary = readIngredients(GsonHelper.getAsJsonArray(json, "primary_inputs"));
        List<Ingredient> secondary = readIngredients(GsonHelper.getAsJsonArray(json, "secondary_inputs"));
        List<MachineRecipe.ConditionInput> conditions = new ArrayList<>();
        for (var entry : GsonHelper.getAsJsonArray(json, "condition_inputs")) {
            JsonObject condition = entry.getAsJsonObject();
            conditions.add(new MachineRecipe.ConditionInput(Ingredient.fromJson(condition.get("ingredient")),
                    GsonHelper.getAsBoolean(condition, "consume", true)));
        }
        HashSet<String> required = new HashSet<>();
        for (var entry : GsonHelper.getAsJsonArray(json, "required_conditions")) required.add(entry.getAsString());
        List<ItemStack> outputs = new ArrayList<>();
        for (var entry : GsonHelper.getAsJsonArray(json, "outputs")) {
            JsonObject output = entry.getAsJsonObject();
            ResourceLocation itemId = new ResourceLocation(GsonHelper.getAsString(output, "item"));
            Item item = ForgeRegistries.ITEMS.getValue(itemId);
            if (item == null) throw new JsonSyntaxException("Unknown machine output item: " + itemId);
            outputs.add(new ItemStack(item, GsonHelper.getAsInt(output, "count", 1)));
        }
        int duration = GsonHelper.getAsInt(json, "duration", 100);
        if (duration < 1) throw new JsonSyntaxException("Machine recipe duration must be positive");
        if (primary.isEmpty() || outputs.isEmpty()) throw new JsonSyntaxException("Machine recipe needs input and output");
        return new MachineRecipe(id, machineId.getPath(), primary, secondary, conditions,
                Set.copyOf(required), outputs, duration);
    }

    private static List<Ingredient> readIngredients(JsonArray array) {
        List<Ingredient> result = new ArrayList<>();
        for (var entry : array) result.add(Ingredient.fromJson(entry));
        return List.copyOf(result);
    }

    @Override
    public MachineRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buffer) {
        String machine = buffer.readUtf();
        List<Ingredient> primary = readNetworkIngredients(buffer);
        List<Ingredient> secondary = readNetworkIngredients(buffer);
        int conditionCount = buffer.readVarInt();
        List<MachineRecipe.ConditionInput> conditions = new ArrayList<>(conditionCount);
        for (int i = 0; i < conditionCount; i++) {
            conditions.add(new MachineRecipe.ConditionInput(Ingredient.fromNetwork(buffer), buffer.readBoolean()));
        }
        int requiredCount = buffer.readVarInt();
        HashSet<String> required = new HashSet<>();
        for (int i = 0; i < requiredCount; i++) required.add(buffer.readUtf());
        int outputCount = buffer.readVarInt();
        List<ItemStack> outputs = new ArrayList<>(outputCount);
        for (int i = 0; i < outputCount; i++) outputs.add(buffer.readItem());
        return new MachineRecipe(id, machine, primary, secondary, conditions, Set.copyOf(required), outputs, buffer.readVarInt());
    }

    private static List<Ingredient> readNetworkIngredients(FriendlyByteBuf buffer) {
        int size = buffer.readVarInt();
        List<Ingredient> values = new ArrayList<>(size);
        for (int i = 0; i < size; i++) values.add(Ingredient.fromNetwork(buffer));
        return List.copyOf(values);
    }

    @Override
    public void toNetwork(FriendlyByteBuf buffer, MachineRecipe recipe) {
        buffer.writeUtf(recipe.machine());
        writeIngredients(buffer, recipe.primaryInputs());
        writeIngredients(buffer, recipe.secondaryInputs());
        buffer.writeVarInt(recipe.conditionInputs().size());
        for (var condition : recipe.conditionInputs()) {
            condition.ingredient().toNetwork(buffer);
            buffer.writeBoolean(condition.consume());
        }
        buffer.writeVarInt(recipe.requiredConditions().size());
        recipe.requiredConditions().forEach(buffer::writeUtf);
        buffer.writeVarInt(recipe.outputs().size());
        recipe.outputs().forEach(buffer::writeItem);
        buffer.writeVarInt(recipe.duration());
    }

    private static void writeIngredients(FriendlyByteBuf buffer, List<Ingredient> ingredients) {
        buffer.writeVarInt(ingredients.size());
        ingredients.forEach(ingredient -> ingredient.toNetwork(buffer));
    }
}
