package org.kylepitcock.legacyconnector.v1_16_5.client;

import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.Function;
import net.minecraft.client.Options;
import net.minecraft.network.chat.Component;

/**
 * Minecraft 1.16's {@code SliderMultiplierOption} (Mojang: {@code LogaritmicProgressOption}): a {@link ProgressOption1165} whose slider position is
 * the logarithm of the value between the minimum and the maximum (1.19 dropped it with the option family). Only the conversion between slider
 * position and value differs, as in 1.16.
 */
public class LogaritmicProgressOption1165 extends ProgressOption1165 {
    public LogaritmicProgressOption1165(String key, double minValue, double maxValue, float steps, Function<Options, Double> getter,
            BiConsumer<Options, Double> setter, BiFunction<Options, ProgressOption1165, Component> toString) {
        super(key, minValue, maxValue, steps, getter, setter, toString);
    }

    @Override
    public double toPct(double value) {
        return Math.log(value / minValue) / Math.log(maxValue / minValue);
    }

    @Override
    public double toValue(double pct) {
        return minValue * Math.pow(Math.E, Math.log(maxValue / minValue) * pct);
    }
}
