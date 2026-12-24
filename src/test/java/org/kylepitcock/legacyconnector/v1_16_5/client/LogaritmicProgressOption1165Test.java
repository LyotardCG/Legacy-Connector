package org.kylepitcock.legacyconnector.v1_16_5.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** 1.16's {@code SliderMultiplierOption}: the slider position is the logarithm of the value between minimum and maximum (Physics Mod's settings). */
class LogaritmicProgressOption1165Test {
    @Test
    void theSliderPositionIsLogarithmicAndConvertsBack() {
        LogaritmicProgressOption1165 o = new LogaritmicProgressOption1165("test", 0.1, 10.0, 0.0F, opts -> 1.0, (opts, v) -> {}, (opts, opt) -> null);

        assertEquals(0.0, o.toPct(0.1), 1e-9);
        assertEquals(1.0, o.toPct(10.0), 1e-9);
        assertEquals(0.5, o.toPct(1.0), 1e-9); // the geometric middle of 0.1 and 10
        assertEquals(1.0, o.toValue(0.5), 1e-9);
        for (double v : new double[] {0.1, 0.37, 2.5, 10.0}) assertEquals(v, o.toValue(o.toPct(v)), 1e-9);
    }
}
