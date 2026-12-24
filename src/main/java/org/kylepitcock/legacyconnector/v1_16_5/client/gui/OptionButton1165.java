package org.kylepitcock.legacyconnector.v1_16_5.client.gui;

import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import org.kylepitcock.legacyconnector.v1_16_5.client.Option1165;

/**
 * Minecraft 1.16's {@code OptionButton}: a button that belongs to an {@code AbstractOption} (a boolean or cycling setting). 1.19 dropped it with the
 * option family; forward stage A1 renames the class here, so mods that build one or extend it keep their button and its {@code getOption()}.
 */
public class OptionButton1165 extends Button {
    private final Option1165 option;

    public OptionButton1165(int x, int y, int width, int height, Option1165 option, Component message, Button.OnPress onPress) {
        super(x, y, width, height, message, onPress, DEFAULT_NARRATION);
        this.option = option;
    }

    public Option1165 getOption() {
        return option;
    }

    /**
     * 1.16's {@code getTooltip()} of this widget ({@code TooltipAccessor}): its option's tooltip lines. 1.21.1's {@code AbstractWidget.getTooltip()}
     * has the name, so the loader renames the 1.16 calls to {@code GuiLists1165.tooltip}, which asks this.
     */
    public java.util.Optional<java.util.List<net.minecraft.util.FormattedCharSequence>> legacyTooltip() {
        return option.getTooltip();
    }
}
