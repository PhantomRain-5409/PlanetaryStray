package com.ptr5409.planetary.client.jei;

import com.ptr5409.planetary.PlanetaryStray;
import com.ptr5409.planetary.machine.MachineRecipe;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.drawable.IDrawableAnimated;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

// 以熔炉式紧凑布局展示加工槽、流程箭头、耗能和反应条件。
final class MachineRecipeCategory implements IRecipeCategory<MachineRecipe> {
    private static final int WIDTH = 144;
    private static final int HEIGHT = 56;
    private static final int INPUT_X = 6;
    private static final int INPUT_Y = 18;
    private static final int ARROW_X = 74;
    private static final int ARROW_Y = 18;
    private static final int OUTPUT_X = 113;
    private static final int OUTPUT_Y = 18;

    private final String machineId;
    private final Block machine;
    private final RecipeType<MachineRecipe> recipeType;
    private final IDrawable icon;
    private final IDrawable background;
    private final Map<Integer, IDrawableAnimated> animatedArrows = new HashMap<>();

    MachineRecipeCategory(String machineId, Block machine, IGuiHelper guiHelper) {
        this.machineId = machineId;
        this.machine = machine;
        this.recipeType = PlanetaryStrayJeiPlugin.categoryType(machineId);
        this.icon = guiHelper.createDrawableIngredient(mezz.jei.api.constants.VanillaTypes.ITEM_STACK,
                new ItemStack(machine));
        this.background = guiHelper.createBlankDrawable(WIDTH, HEIGHT);
        this.guiHelper = guiHelper;
    }

    private final IGuiHelper guiHelper;

    @Override public RecipeType<MachineRecipe> getRecipeType() { return recipeType; }
    @Override public Component getTitle() { return Component.translatable("jei.planetary_stray.operation." + machineId); }
    @Override public IDrawable getBackground() { return background; }
    @Override public IDrawable getIcon() { return icon; }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, MachineRecipe recipe, IFocusGroup focuses) {
        List<net.minecraft.world.item.crafting.Ingredient> inputs = new ArrayList<>();
        inputs.addAll(recipe.primaryInputs());
        inputs.addAll(recipe.secondaryInputs());
        if (machineId.equals("assembly_machine") && inputs.size() == 5) {
            addInput(builder, inputs.get(0), INPUT_X, INPUT_Y);
            int[][] auxiliaryPositions = {{24, 9}, {42, 9}, {24, 27}, {42, 27}};
            for (int i = 0; i < 4; i++) {
                addInput(builder, inputs.get(i + 1), auxiliaryPositions[i][0], auxiliaryPositions[i][1]);
            }
        } else {
            for (int i = 0; i < inputs.size(); i++) {
                int x = INPUT_X + (i % 3) * 18;
                int y = INPUT_Y + (i / 3) * 18;
                addInput(builder, inputs.get(i), x, y);
            }
        }
        int conditionX = INPUT_X + inputs.size() * 18 + 2;
        int conditionY = INPUT_Y;
        if (conditionX + 16 > ARROW_X) {
            conditionX = INPUT_X;
            conditionY += 18;
        }
        for (int i = 0; i < recipe.conditionInputs().size(); i++) {
            builder.addSlot(RecipeIngredientRole.INPUT, conditionX, conditionY + i * 18)
                    .setStandardSlotBackground()
                    .addIngredients(recipe.conditionInputs().get(i).ingredient());
        }
        for (int i = 0; i < recipe.outputs().size(); i++) {
            int outputX;
            if (recipe.outputs().size() == 2) {
                // 两个同尺寸输出槽以输入槽相同间距紧邻排布，主产物在左。
                outputX = OUTPUT_X - 9 + i * 18;
            } else {
                outputX = OUTPUT_X;
            }
            builder.addSlot(RecipeIngredientRole.OUTPUT, outputX, OUTPUT_Y)
                    .setStandardSlotBackground()
                    .addItemStack(recipe.outputs().get(i));
        }
    }

    private static void addInput(IRecipeLayoutBuilder builder,
                                 net.minecraft.world.item.crafting.Ingredient ingredient, int x, int y) {
        builder.addSlot(RecipeIngredientRole.INPUT, x, y)
                .setStandardSlotBackground()
                .addIngredients(ingredient);
    }

    @Override
    public void draw(MachineRecipe recipe, IRecipeSlotsView slots, GuiGraphics graphics, double mouseX, double mouseY) {
        IDrawableAnimated progressArrow = animatedArrows.computeIfAbsent(recipe.duration(),
                guiHelper::createAnimatedRecipeArrow);
        progressArrow.draw(graphics, ARROW_X, ARROW_Y);

        int iconIndex = 0;
        drawIcon(graphics, iconIndex++, "powered");
        for (String condition : List.of("heating_enabled", "cooling_enabled", "catalyst_enabled")) {
            if (recipe.requiredConditions().contains(condition)) {
                drawIcon(graphics, iconIndex++, condition.substring(0, condition.indexOf('_')));
            }
        }

        int seconds = (recipe.duration() + 19) / 20;
        Component duration = Component.translatable("jei.planetary_stray.machine.duration_short", seconds);
        int textX = ARROW_X + (24 - Minecraft.getInstance().font.width(duration)) / 2;
        graphics.drawString(Minecraft.getInstance().font, duration, textX, ARROW_Y + 19, 0x404040, false);
    }

    @Override
    public void getTooltip(ITooltipBuilder tooltip, MachineRecipe recipe, IRecipeSlotsView slots,
                           double mouseX, double mouseY) {
        if (mouseY >= 0 && mouseY < 14) {
            int iconIndex = 0;
            if (overIcon(mouseX, iconIndex++)) {
                tooltip.add(Component.translatable("jei.planetary_stray.machine.energy_cost",
                        energyPerTick() * recipe.duration()));
                return;
            }
            for (String condition : List.of("heating_enabled", "cooling_enabled", "catalyst_enabled")) {
                if (!recipe.requiredConditions().contains(condition)) continue;
                if (overIcon(mouseX, iconIndex)) {
                    tooltip.add(conditionLabel(condition));
                    return;
                }
                iconIndex++;
            }
        }
    }

    private void drawIcon(GuiGraphics graphics, int index, String iconName) {
        ResourceLocation texture = new ResourceLocation(PlanetaryStray.MOD_ID,
                "textures/gui/machine_status/" + iconName + ".png");
        graphics.blit(texture, iconX(index), 0, 2, 2, 12, 12, 16, 16);
    }

    private int iconX(int index) {
        return ARROW_X + index * 14;
    }

    private boolean overIcon(double mouseX, int index) {
        int x = iconX(index);
        return mouseX >= x && mouseX < x + 12;
    }

    private Component conditionLabel(String condition) {
        return switch (condition) {
            case "heating_enabled" -> Component.translatable("jei.planetary_stray.machine.heating");
            case "cooling_enabled" -> Component.translatable("jei.planetary_stray.machine.cooling");
            case "catalyst_enabled" -> Component.translatable("jei.planetary_stray.machine.catalyst");
            default -> Component.literal(condition);
        };
    }

    private int energyPerTick() {
        return switch (machineId) {
            case "arc_furnace", "alloy_smelter", "fiber_synthesizer", "electrolysis_machine" -> 3;
            case "analyzer", "liquid_separator", "gas_compressor" -> 1;
            default -> 2;
        };
    }
}
