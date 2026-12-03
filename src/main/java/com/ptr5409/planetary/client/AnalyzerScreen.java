package com.ptr5409.planetary.client;

import com.ptr5409.planetary.PlanetaryStray;
import com.ptr5409.planetary.machine.AnalyzerMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;

public class AnalyzerScreen extends AbstractContainerScreen<AnalyzerMenu> {
    private static final ResourceLocation TEXTURE =
            new ResourceLocation(PlanetaryStray.MOD_ID, "textures/gui/container/analyzer_gui.png");

    public AnalyzerScreen(AnalyzerMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, leftPos, topPos, 0, 0, imageWidth, imageHeight);
        var machine = menu.machine();
        if (machine.isEnabled()) {
            graphics.blit(TEXTURE, leftPos + 7, topPos + 16, 1, 167, 20, 20);
        }
        if (machine.isEnabled() && machine.isWorking()) {
            float phase = ((machine.getLevel().getGameTime() % 24) + partialTick) * Mth.TWO_PI / 24;
            int offsetX = Math.round(2 * Mth.cos(phase));
            int offsetY = Math.round(2 * Mth.sin(phase));
            graphics.blit(TEXTURE, leftPos + 40 + offsetX, topPos + 52 + offsetY, 177, 1, 21, 21);
        }
        var products = machine.products();
        for (int index = 0; index < products.size(); index++) {
            int itemX = leftPos + previewX(index);
            int itemY = topPos + previewY(index);
            var product = products.get(index);
            graphics.renderItem(product, itemX, itemY);
            graphics.renderItemDecorations(font, product, itemX, itemY);
        }
    }

    private static int previewX(int index) {
        return 85 + index % 2 * 18;
    }

    private static int previewY(int index) {
        return 17 + index / 2 * 18;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && mouseX >= leftPos + 7 && mouseX < leftPos + 27
                && mouseY >= topPos + 16 && mouseY < topPos + 36) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, 0);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
        var products = menu.machine().products();
        for (int index = 0; index < products.size(); index++) {
            if (isHovering(previewX(index), previewY(index), 16, 16, mouseX, mouseY)) {
                graphics.renderTooltip(font, products.get(index), mouseX, mouseY);
                break;
            }
        }
    }
}
