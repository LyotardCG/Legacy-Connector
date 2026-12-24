package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.function.Supplier;
import org.junit.jupiter.api.Test;

/** A fluid supplier of a liquid block that answers is used at once; one that does not gives the placeholder and waits for the constructor's end. */
class LiquidBlocks1201Test {
    @Test
    void anAnsweringSupplierIsUsedAtOnce() {
        assertEquals("lava", LiquidBlocks1201.resolveOr(() -> "lava", () -> "placeholder"));
        assertNull(LiquidBlocks1201.takeUnresolved());
    }

    @Test
    void aSupplierOfAFluidNotRegisteredYetWaits() {
        Supplier<String> throwing = () -> {
            throw new NullPointerException("Registry entry not present: examplemod:flowing_oil");
        };
        assertEquals("placeholder", LiquidBlocks1201.resolveOr(throwing, () -> "placeholder"));
        assertSame(throwing, LiquidBlocks1201.takeUnresolved());
        assertNull(LiquidBlocks1201.takeUnresolved()); // taken once

        Supplier<String> empty = () -> null;
        assertEquals("placeholder", LiquidBlocks1201.resolveOr(empty, () -> "placeholder"));
        assertSame(empty, LiquidBlocks1201.takeUnresolved());
    }

    /** A fluid still being built (its flowing form not set yet) waits like a missing one, and answers once it is ready. */
    @Test
    void aFluidThatIsNotReadyYetWaits() {
        StringBuilder fluid = new StringBuilder("source");
        Supplier<StringBuilder> supplier = () -> fluid;
        assertEquals("placeholder", LiquidBlocks1201.resolveReadyOr(supplier, f -> f.indexOf("flowing") >= 0, () -> new StringBuilder("placeholder")).toString());
        Supplier<?> waiting = LiquidBlocks1201.takeUnresolved();
        assertNull(waiting.get());
        fluid.append("+flowing");
        assertSame(fluid, waiting.get());
        assertSame(fluid, LiquidBlocks1201.resolveReadyOr(supplier, f -> f.indexOf("flowing") >= 0, () -> new StringBuilder("placeholder")));
        assertNull(LiquidBlocks1201.takeUnresolved());
    }
}
