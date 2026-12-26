package legacyconnector_synth.v1_12_2;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;

import legacyconnector.v1_12_2.net.minecraft.util.BlockRenderLayer;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.v1_12_2.bridge.Vanilla1122;

/** The compiler's {@code $VALUES} of a shim enum, read by mods' class patches; in this package because the resolver only serves accessors of the 1.12.2 synth. */
class EnumValuesFieldTest {
    /** Shaped like the accessor the linker makes for a static field the shim lacks. */
    static final class Missing {
        public static BlockRenderLayer[] sget$$VALUES() {
            return null;
        }
    }

    @Test
    void theEnumsOwnConstantsAreAnswered() {
        assertArrayEquals(BlockRenderLayer.values(), (Object[]) Vanilla1122.resolveStatic("net.minecraft.util.BlockRenderLayer.$VALUES", Missing.class));
    }
}
