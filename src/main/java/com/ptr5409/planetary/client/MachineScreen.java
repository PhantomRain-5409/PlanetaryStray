package com.ptr5409.planetary.client;

import com.ptr5409.planetary.machine.MachineMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.resources.ResourceLocation;
import java.util.ArrayList;
import java.util.List;

// 绘制机器槽位、红石能量与通电/模块状态图标。
public class MachineScreen extends AbstractContainerScreen<MachineMenu> {
    public MachineScreen(MachineMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 176;
        imageHeight = 190;
        inventoryLabelY = 92;
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int x = leftPos;
        int y = topPos;
        graphics.fill(x, y, x + imageWidth, y + imageHeight, 0xFF262A30);
        graphics.fill(x + 4, y + 4, x + imageWidth - 4, y + 26, 0xFF3A424B);
        List<StatusIcon> icons = statusIcons();
        int iconGap = 4;
        int iconWidth = 12;
        int iconGroupWidth = icons.isEmpty() ? 0 : icons.size() * iconWidth + (icons.size() - 1) * iconGap;
        int iconX = imageWidth - 7 - iconGroupWidth;
        int iconY = 7;
        for (StatusIcon icon : icons) {
            graphics.blit(icon.texture(), x + iconX, y + iconY, 0, 2, 2, 12, 12, 16, 16);
            iconX += iconWidth + iconGap;
        }
        graphics.fill(x + 4, y + 30, x + imageWidth - 4, y + 84, 0xFF1D2126);
        if (!menu.layout().generator()) {
            graphics.fill(x + 70, y + 68, x + 118, y + 76, 0xFF101317);
            int progress = Math.max(0, Math.min(100, menu.progress()));
            graphics.fill(x + 71, y + 69, x + 71 + progress * 46 / 100, y + 75, 0xFFCC713B);
        }
        graphics.fill(x + 4, y + 88, x + imageWidth - 4, y + imageHeight - 4, 0xFF333940);
        for (var slot : menu.slots) {
            graphics.fill(x + slot.x - 1, y + slot.y - 1, x + slot.x + 17, y + slot.y + 17, 0xFF101317);
            graphics.fill(x + slot.x, y + slot.y, x + slot.x + 16, y + slot.y + 16, 0xFF777D83);
        }
        if (menu.layout().generator()) {
            graphics.fill(x + 154, y + 34, x + 168, y + 82, 0xFF101317);
            int energy = Math.max(0, Math.min(1000, menu.redstoneEnergy()));
            int filled = energy * 44 / 1000;
            graphics.fill(x + 156, y + 80 - filled, x + 166, y + 80, 0xFFD74328);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        int iconCount = statusIcons().size();
        int titleWidth = iconCount == 0 ? imageWidth - 16 : imageWidth - 19 - iconCount * 16;
        graphics.drawString(font, font.plainSubstrByWidth(title.getString(), titleWidth), 8, 8, 0xFFFFFF, false);
        if (menu.layout().generator()) {
            graphics.drawString(font, Component.translatable("gui.planetary_stray.machine.redstone_energy",
                    menu.redstoneEnergy(), 1000), 8, 73, 0xF06B50, false);
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderStatusTooltip(graphics, mouseX, mouseY);
        renderTooltip(graphics, mouseX, mouseY);
    }

    private List<StatusIcon> statusIcons() {
        int status = menu.statusMask();
        List<StatusIcon> icons = new ArrayList<>(4);
        if ((status & com.ptr5409.planetary.machine.MachineBlockEntity.STATUS_POWERED) != 0)
            icons.add(new StatusIcon("powered", "gui.planetary_stray.machine.status.powered"));
        if ((status & com.ptr5409.planetary.machine.MachineBlockEntity.STATUS_HEATING) != 0)
            icons.add(new StatusIcon("heating", "gui.planetary_stray.machine.status.heating"));
        if ((status & com.ptr5409.planetary.machine.MachineBlockEntity.STATUS_COOLING) != 0)
            icons.add(new StatusIcon("cooling", "gui.planetary_stray.machine.status.cooling"));
        if ((status & com.ptr5409.planetary.machine.MachineBlockEntity.STATUS_CATALYST) != 0)
            icons.add(new StatusIcon("catalyst", "gui.planetary_stray.machine.status.catalyst"));
        return icons;
    }

    private void renderStatusTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
        List<StatusIcon> icons = statusIcons();
        int width = icons.isEmpty() ? 0 : icons.size() * 12 + (icons.size() - 1) * 4;
        int start = leftPos + imageWidth - 7 - width;
        int y = topPos + 7;
        for (int i = 0; i < icons.size(); i++) {
            int x = start + i * 16;
            if (mouseX >= x && mouseX < x + 12 && mouseY >= y && mouseY < y + 12) {
                graphics.renderTooltip(font, Component.translatable(icons.get(i).translationKey()), mouseX, mouseY);
                return;
            }
        }
    }

    private record StatusIcon(String id, String translationKey) {
        ResourceLocation texture() {
            return new ResourceLocation("planetary_stray", "textures/gui/machine_status/" + id + ".png");
        }
    }
}
