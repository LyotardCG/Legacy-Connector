package org.kylebeep.legacyconnector.v1_16_5.client.gui;

import net.minecraft.client.gui.components.AbstractWidget;

/** Forge's {@code fml.client.gui.HoverChecker} (gone since 1.17): whether the mouse has rested on a rectangle or a widget for a time (in milliseconds). */
public class HoverChecker1165 {
    private int top;
    private int bottom;
    private int left;
    private int right;
    private final int threshold;
    private final AbstractWidget button;
    private long hoverStart = -1;

    public HoverChecker1165(int top, int bottom, int left, int right, int threshold) {
        this.top = top;
        this.bottom = bottom;
        this.left = left;
        this.right = right;
        this.threshold = threshold;
        this.button = null;
    }

    public HoverChecker1165(AbstractWidget button, int threshold) {
        this.button = button;
        this.threshold = threshold;
    }

    public void updateBounds(int top, int bottom, int left, int right) {
        this.top = top;
        this.bottom = bottom;
        this.left = left;
        this.right = right;
    }

    public boolean checkHover(int mouseX, int mouseY) {
        return checkHover(mouseX, mouseY, true);
    }

    public boolean checkHover(int mouseX, int mouseY, boolean canHover) {
        if (button != null) {
            top = button.getY();
            bottom = button.getY() + button.getHeight();
            left = button.getX();
            right = button.getX() + button.getWidth();
            canHover = canHover && button.visible;
        }
        boolean over = canHover && mouseY >= top && mouseY <= bottom && mouseX >= left && mouseX <= right;
        if (!over) {
            resetHoverTimer();
            return false;
        }
        if (hoverStart == -1) hoverStart = System.currentTimeMillis();
        return System.currentTimeMillis() - hoverStart >= threshold;
    }

    public void resetHoverTimer() {
        hoverStart = -1;
    }
}
