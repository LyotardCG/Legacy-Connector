package org.kylepitcock.legacyconnector.v1_16_5.client;

import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.Function;
import net.minecraft.client.Options;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/** Minecraft 1.16's {@code SliderPercentageOption} (Mojang: {@code ProgressOption}): a slider between a minimum and a maximum (see {@link Option1165}). */
public class ProgressOption1165 extends Option1165 {
    protected final float steps;
    protected final double minValue;
    protected double maxValue;
    private final Function<Options, Double> getter;
    private final BiConsumer<Options, Double> setter;
    private final BiFunction<Options, ProgressOption1165, Component> toString;
    /** 1.17+: the tooltip lines of the option's slider, asked when the slider is made (null: none given). */
    private final Function<net.minecraft.client.Minecraft, java.util.List<net.minecraft.util.FormattedCharSequence>> tooltipSupplier;

    /** 1.17-1.18 {@code ProgressOption(key, min, max, steps, getter, setter, toString, tooltipSupplier)}. */
    public ProgressOption1165(String key, double minValue, double maxValue, float steps, Function<Options, Double> getter, BiConsumer<Options, Double> setter,
            BiFunction<Options, ProgressOption1165, Component> toString,
            Function<net.minecraft.client.Minecraft, java.util.List<net.minecraft.util.FormattedCharSequence>> tooltipSupplier) {
        super(key);
        this.minValue = minValue;
        this.maxValue = maxValue;
        this.steps = steps;
        this.getter = getter;
        this.setter = setter;
        this.toString = toString;
        this.tooltipSupplier = tooltipSupplier;
    }

    public ProgressOption1165(String key, double minValue, double maxValue, float steps, Function<Options, Double> getter, BiConsumer<Options, Double> setter,
            BiFunction<Options, ProgressOption1165, Component> toString) {
        super(key);
        this.minValue = minValue;
        this.maxValue = maxValue;
        this.steps = steps;
        this.getter = getter;
        this.setter = setter;
        this.toString = toString;
        this.tooltipSupplier = null;
    }

    @Override
    public AbstractWidget createButton(Options options, int x, int y, int width) {
        // 1.17-1.18: the slider carries the supplier's lines as its tooltip
        if (tooltipSupplier != null) return new org.kylepitcock.legacyconnector.v1_16_5.client.gui.SliderButton1165(options, x, y, width, 20, this,
                tooltipSupplier.apply(net.minecraft.client.Minecraft.getInstance()));
        ProgressOption1165 option = this;
        return new AbstractSliderButton(x, y, width, 20, Component.empty(), toPct(get(options))) {
            {
                updateMessage();
            }

            @Override
            protected void updateMessage() {
                setMessage(option.getMessage(options));
            }

            @Override
            protected void applyValue() {
                option.set(options, option.toValue(value));
                value = option.toPct(option.get(options));
            }
        };
    }

    public double toPct(double value) {
        return Mth.clamp((clamp(value) - minValue) / (maxValue - minValue), 0.0, 1.0);
    }

    public double toValue(double pct) {
        return clamp(Mth.lerp(Mth.clamp(pct, 0.0, 1.0), minValue, maxValue));
    }

    private double snap(double value) {
        if (steps > 0.0F) value = steps * (float) Math.round(value / steps);
        return value;
    }

    public double clamp(double value) {
        return Mth.clamp(snap(value), minValue, maxValue);
    }

    public double getMinValue() {
        return minValue;
    }

    public double getMaxValue() {
        return maxValue;
    }

    public void setMaxValue(float maxValue) {
        this.maxValue = maxValue;
    }

    public void set(Options options, double value) {
        setter.accept(options, value);
    }

    public double get(Options options) {
        return getter.apply(options);
    }

    public Component getMessage(Options options) {
        return toString.apply(options, this);
    }
}
