package org.kylebeep.legacyconnector.v1_20_1.migrate;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;

/**
 * Hooks of 1.18.2's option fields ({@code options.sensitivity}, {@code gamma}, {@code bobView}): 1.21.1 unboxes the value of an {@code OptionInstance} at
 * the same place ({@code W} rows of {@code mixin-targets.tsv}). The read there is always one of the game's own options.
 */
public final class OptionReads1201 {
    private OptionReads1201() {}

    public static Options options(Boolean value) {
        return Minecraft.getInstance().options;
    }

    public static Options options(Double value) {
        return Minecraft.getInstance().options;
    }

    public static Operation<Boolean> bobView(Operation<Boolean> original, Boolean value) {
        return args -> args[0] == Minecraft.getInstance().options ? original.call(value) : ((Options) args[0]).bobView().get();
    }

    public static Operation<Double> sensitivity(Operation<Double> original, Double value) {
        return args -> args[0] == Minecraft.getInstance().options ? original.call(value) : ((Options) args[0]).sensitivity().get();
    }

    /** The option's value as the old field held it. */
    public static double number(Object value) {
        return ((Number) value).doubleValue();
    }

    /** The hook's answer, boxed as {@code OptionInstance.get()} answers it. */
    public static Object boxed(double answer, Object value) {
        return answer;
    }
}
