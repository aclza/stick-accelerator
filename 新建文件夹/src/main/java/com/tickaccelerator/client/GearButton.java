package com.tickaccelerator.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

/**
 * Flat, theme-coloured toggle button used for the multiplier and duration options.
 */
public final class GearButton extends Button {
    private boolean selected;

    public GearButton(int x, int y, int width, int height, Component message, boolean selected, OnPress onPress) {
        super(x, y, width, height, message, onPress, DEFAULT_NARRATION);
        this.selected = selected;
    }

    public void setSelected(boolean selected) {
        this.selected = selected;
    }

    @Override
    protected void renderWidget(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        int background;
        if (!this.active) {
            background = 0xFF1B242E;
        } else if (this.selected) {
            background = this.isHoveredOrFocused() ? 0xFF247B58 : 0xFF1A6046;
        } else {
            background = this.isHoveredOrFocused() ? 0xFF314A61 : 0xFF223241;
        }
        guiGraphics.fill(this.getX(), this.getY(), this.getX() + this.width, this.getY() + this.height, background);
        guiGraphics.renderOutline(this.getX(), this.getY(), this.width, this.height,
                this.selected ? 0xFF66E6AC : 0xFF425C75);

        int textColor = !this.active ? 0xFF6F7E8D : this.selected ? 0xFFFFFFFF : 0xFFC6D5E3;
        int textX = this.getX() + this.width / 2;
        int textY = this.getY() + (this.height - 8) / 2;
        guiGraphics.drawCenteredString(Minecraft.getInstance().font, this.getMessage(), textX, textY, textColor);
    }
}
