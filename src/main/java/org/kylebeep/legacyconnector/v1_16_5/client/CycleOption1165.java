package org.kylebeep.legacyconnector.v1_16_5.client;

import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.BooleanSupplier;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import org.kylebeep.legacyconnector.v1_18_2.client.gui.CycleTooltips1182;

/**
 * Minecraft 1.16's {@code IteratableOption} (Mojang: {@code CycleOption}): a button that steps through values (see {@link Option1165}). 1.17 and 1.18 built
 * the option from its list of values instead ({@code create}, {@code createOnOff}, {@code createBinaryOption}); such an option is the game's cycle button.
 */
@SuppressWarnings({"unchecked", "rawtypes"}) // 1.17's class was generic, 1.16's was not
public class CycleOption1165 extends Option1165 {
    private final BiConsumer<Options, Integer> setter;
    private final BiFunction<Options, CycleOption1165, Component> toString;

    public CycleOption1165(String key, BiConsumer<Options, Integer> setter, BiFunction<Options, CycleOption1165, Component> toString) {
        super(key);
        this.setter = setter;
        this.toString = toString;
    }

    /** 1.17's {@code CycleOption.OptionSetter}. */
    @FunctionalInterface
    public interface OptionSetter<T> {
        void accept(Options options, Option1165 option, T value);
    }

    /** 1.17's shape: the button's values, how the value is read and set; null for a 1.16 option. */
    private Supplier<CycleButton.Builder> button;
    private Function<Options, Object> value;
    private OptionSetter<Object> valueSetter;
    private Function<Minecraft, Function> tooltip = mc -> null;

    private CycleOption1165(String key, Function getter, OptionSetter setter, Supplier<CycleButton.Builder> button) {
        super(key);
        this.setter = (options, step) -> {
        };
        this.toString = (options, option) -> option.getCaption();
        this.button = button;
        this.value = getter;
        this.valueSetter = setter;
    }

    public static CycleOption1165 create(String key, List values, Function name, Function getter, OptionSetter setter) {
        return new CycleOption1165(key, getter, setter, () -> CycleButton.builder(name).withValues(values));
    }

    public static CycleOption1165 create(String key, Supplier<List> values, Function name, Function getter, OptionSetter setter) {
        return new CycleOption1165(key, getter, setter, () -> CycleButton.builder(name).withValues(values.get()));
    }

    /** Two lists: the second one while the test answers true. */
    public static CycleOption1165 create(String key, List values, List others, BooleanSupplier useOthers, Function name, Function getter, OptionSetter setter) {
        return new CycleOption1165(key, getter, setter, () -> CycleButton.builder(name).withValues(useOthers, values, others));
    }

    public static CycleOption1165 create(String key, Object[] values, Function name, Function getter, OptionSetter setter) {
        return new CycleOption1165(key, getter, setter, () -> CycleButton.builder(name).withValues(values));
    }

    public static CycleOption1165 createBinaryOption(String key, Component on, Component off, Function getter, OptionSetter setter) {
        return new CycleOption1165(key, getter, setter, () -> CycleButton.booleanBuilder(on, off));
    }

    public static CycleOption1165 createOnOff(String key, Function getter, OptionSetter setter) {
        return new CycleOption1165(key, getter, setter, CycleButton::onOffBuilder);
    }

    public static CycleOption1165 createOnOff(String key, Component tooltip, Function getter, OptionSetter setter) {
        return createOnOff(key, getter, setter).setTooltip(mc -> {
            List<FormattedCharSequence> lines = ((Minecraft) mc).font.split(tooltip, 200);
            return (Function) v -> lines;
        });
    }

    /** The function answers the button's tooltip supplier (value to lines) for the running client. */
    public CycleOption1165 setTooltip(Function tooltip) {
        this.tooltip = tooltip;
        return this;
    }

    public void toggle(Options options, int step) {
        setter.accept(options, step);
        options.save();
    }

    public Component getMessage(Options options) {
        return toString.apply(options, this);
    }

    @Override
    public AbstractWidget createButton(Options options, int x, int y, int width) {
        if (button != null) {
            CycleButton.Builder builder = CycleTooltips1182.withTooltip(button.get(), tooltip.apply(Minecraft.getInstance()));
            return builder.withInitialValue(value.apply(options)).create(x, y, width, 20, getCaption(), (b, v) -> {
                valueSetter.accept(options, this, v);
                options.save();
            });
        }
        return Button.builder(getMessage(options), button -> {
            toggle(options, 1);
            button.setMessage(getMessage(options));
        }).bounds(x, y, width, 20).build();
    }
}
