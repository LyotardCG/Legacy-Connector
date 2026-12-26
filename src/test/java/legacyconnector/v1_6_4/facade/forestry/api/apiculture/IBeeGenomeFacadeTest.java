package legacyconnector.v1_6_4.facade.forestry.api.apiculture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import legacyconnector.v1_7_10.forestry.api.apiculture.IAlleleBeeSpecies;
import org.junit.jupiter.api.Test;

/** The two species getters 1.4.7 mods call on a bee genome answer with the bridge's active and inactive species. */
class IBeeGenomeFacadeTest {
    @SuppressWarnings("unchecked")
    private static <T> T proxy(Class<T> type, InvocationHandler handler) {
        return (T) Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[] {type}, handler);
    }

    /** By name: the linker finds a facade method by its name and descriptor. */
    private static Object call(String name, Object genome) throws Exception {
        Class<?> shim = legacyconnector.v1_7_10.forestry.api.apiculture.IBeeGenome.class;
        Method m = Class.forName("legacyconnector.v1_6_4.facade.forestry.api.apiculture.IBeeGenome").getMethod(name, shim);
        assertEquals(IAlleleBeeSpecies.class, m.getReturnType());
        return m.invoke(null, genome);
    }

    @Test
    void theOldGettersAreTheActiveAndTheInactiveSpecies() throws Exception {
        IAlleleBeeSpecies active = proxy(IAlleleBeeSpecies.class, (p, m, a) -> null);
        IAlleleBeeSpecies inactive = proxy(IAlleleBeeSpecies.class, (p, m, a) -> null);
        var genome = proxy(legacyconnector.v1_7_10.forestry.api.apiculture.IBeeGenome.class, (p, m, a) -> switch (m.getName()) {
            case "getPrimary" -> active;
            case "getSecondary" -> inactive;
            default -> throw new AssertionError("asked for " + m.getName());
        });
        assertNotNull(genome);
        assertSame(active, call("getPrimaryAsBee", genome));
        assertSame(inactive, call("getSecondaryAsBee", genome));
    }

    @Test
    void anEmptySlotStaysNull() throws Exception {
        var genome = proxy(legacyconnector.v1_7_10.forestry.api.apiculture.IBeeGenome.class, (p, m, a) -> null);
        assertNull(call("getPrimaryAsBee", genome));
        assertNull(call("getSecondaryAsBee", genome));
    }
}
