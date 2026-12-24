package legacyconnector.v1_20_1;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.atomic.AtomicInteger;
import legacyconnector.v1_20_1.net.minecraftforge.common.capabilities.Capability;
import legacyconnector.v1_20_1.net.minecraftforge.common.capabilities.CapabilityManager;
import legacyconnector.v1_20_1.net.minecraftforge.common.capabilities.CapabilityToken;
import legacyconnector.v1_20_1.net.minecraftforge.common.capabilities.RegisterCapabilitiesEvent;
import org.junit.jupiter.api.Test;

/**
 * Forge registered a capability when the mod owning its interface did, and ran addListener callbacks only then: a mod's integration with an optional
 * mod that is not installed never ran. A capability whose interface cannot be loaded waits; one that can runs its listeners at once.
 */
class CapabilityListenerAbsentTest {
    /** A token naming an interface that is not on the class path (an optional mod's API). */
    private static final class Absent extends CapabilityToken<Object> {
        @Override
        public String getType() {
            return "com.example.absentmod.api.IAbsentHandler";
        }
    }

    private static final class Present extends CapabilityToken<Object> {
        @Override
        public String getType() {
            return Runnable.class.getName();
        }
    }

    @Test
    void absentInterfaceListenerWaits() {
        Capability<Object> cap = CapabilityManager.get(new Absent());
        AtomicInteger runs = new AtomicInteger();
        cap.addListener(c -> runs.incrementAndGet());
        assertFalse(cap.isRegistered());
        assertEquals(0, runs.get());
    }

    @Test
    void presentInterfaceListenerRunsAtOnce() {
        Capability<Object> cap = CapabilityManager.get(new Present());
        AtomicInteger runs = new AtomicInteger();
        cap.addListener(c -> runs.incrementAndGet());
        assertTrue(cap.isRegistered());
        assertEquals(1, runs.get());
        new RegisterCapabilitiesEvent().register(Runnable.class);
        assertEquals(1, runs.get());
    }
}
