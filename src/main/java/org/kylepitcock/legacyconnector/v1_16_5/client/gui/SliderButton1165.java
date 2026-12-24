package org.kylepitcock.legacyconnector.v1_16_5.client.gui;

import net.minecraft.client.Options;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.kylepitcock.legacyconnector.v1_16_5.client.ProgressOption1165;

/**
 * Minecraft 1.16's {@code OptionSlider} (Mojang: {@code SliderButton}): the slider of a {@code SliderPercentageOption}. 1.19 dropped it with the option
 * family; forward stage A1 renames the class here, so mods that build one or extend it (a settings screen's own colour or volume slider) keep their
 * widget. The value is the option's, as a fraction of its range; moving the slider sets the option and saves the game options, as 1.16 did.
 */
public class SliderButton1165 extends AbstractSliderButton {
    protected final Options options;
    private final ProgressOption1165 option;
    /** 1.17-1.18: the slider's own tooltip lines (null: the option's, as 1.16 had). */
    private final java.util.List<net.minecraft.util.FormattedCharSequence> tooltip;

    public SliderButton1165(Options options, int x, int y, int width, int height, ProgressOption1165 option) {
        this(options, x, y, width, height, option, null);
    }

    /** 1.17-1.18 {@code SliderButton(options, x, y, width, height, option, tooltip)}. */
    public SliderButton1165(Options options, int x, int y, int width, int height, ProgressOption1165 option,
            java.util.List<net.minecraft.util.FormattedCharSequence> tooltip) {
        super(x, y, width, height, Component.empty(), option.toPct(option.get(options)));
        this.options = options;
        this.option = option;
        this.tooltip = tooltip;
        updateMessage();
    }

    @Override
    protected void applyValue() {
        option.set(options, option.toValue(value));
        options.save();
    }

    @Override
    protected void updateMessage() {
        setMessage(option.getMessage(options));
    }


    /** 1.16's {@code setValue(double)} (private there, widened by mods' access transformers): moves the slider, applies a change, relabels. */
    public void setValue(double value) {
        double old = this.value;
        this.value = Mth.clamp(value, 0.0, 1.0);
        if (old != this.value) applyValue();
        updateMessage();
    }

    /**
     * 1.16's {@code getTooltip()} of this widget ({@code TooltipAccessor}): its option's tooltip lines. 1.21.1's {@code AbstractWidget.getTooltip()}
     * has the name, so the loader renames the 1.16 calls to {@code GuiLists1165.tooltip}, which asks this.
     */
    public java.util.Optional<java.util.List<net.minecraft.util.FormattedCharSequence>> legacyTooltip() {
        if (tooltip != null) return tooltip.isEmpty() ? java.util.Optional.empty() : java.util.Optional.of(tooltip);
        return option.getTooltip();
    }
}
