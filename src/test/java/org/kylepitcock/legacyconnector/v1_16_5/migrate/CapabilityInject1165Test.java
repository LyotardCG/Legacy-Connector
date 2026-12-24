package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.lang.invoke.MethodHandles;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import legacyconnector.v1_20_1.net.minecraftforge.common.capabilities.Capability;
import legacyconnector.v1_20_1.net.minecraftforge.common.capabilities.CapabilityManager;
import legacyconnector.v1_20_1.net.minecraftforge.common.capabilities.RegisterCapabilitiesEvent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/** Forge 36/37 {@code @CapabilityInject}: a legacy mod's capability reaches the annotated targets when it is registered, and only then. */
class CapabilityInject1165Test {
    interface LateCap {}

    interface EventCap {}

    interface NeverCap {}

    interface ForgeOwnCap {}

    static Capability<?> late;
    static Capability<?> event;
    static Capability<?> never;
    static Capability<?> forgeOwn;
    static final List<Capability<?>> calls = new ArrayList<>();

    private static void onLate(Capability<?> cap) {
        calls.add(cap);
    }

    @AfterEach
    void reset() {
        CapabilityInject1165.testLegacyTypes = null;
    }

    @Test
    void legacyCapabilityArrivesAtRegistration() {
        CapabilityInject1165.testLegacyTypes = Set.of(LateCap.class, EventCap.class, NeverCap.class);
        MethodHandles.Lookup lookup = MethodHandles.lookup();
        late = CapabilityInject1165.injectField(LateCap.class.getName(), lookup, "late");
        CapabilityInject1165.injectMethod(LateCap.class.getName(), lookup, "onLate", "(L" + Capability.class.getName().replace('.', '/') + ";)V");
        event = CapabilityInject1165.injectField(EventCap.class.getName(), lookup, "event");
        never = CapabilityInject1165.injectField(NeverCap.class.getName(), lookup, "never");
        assertNull(late, "not registered yet: Forge left the field null");
        assertEquals(0, calls.size(), "not registered yet: Forge did not call the method");

        CapabilityManager.INSTANCE.register(LateCap.class, null, () -> null);
        assertNotNull(late);
        assertEquals(1, calls.size());
        assertSame(late, calls.get(0));
        assertEquals(LateCap.class.getName().replace('.', '/'), late.getName());

        new RegisterCapabilitiesEvent().register(EventCap.class);
        assertNotNull(event, "Forge 37 registration fills it too");
        assertNull(never, "a capability nobody registers stays null");

        // a class that initializes after the registration gets it at once
        assertSame(late, CapabilityInject1165.injectField(LateCap.class.getName(), lookup, "late"));
        CapabilityManager.INSTANCE.register(LateCap.class, null, () -> null);
        assertEquals(1, calls.size(), "a second registration does not inject again");
    }

    @Test
    void otherCapabilitiesAreThereFromTheStart() {
        CapabilityInject1165.testLegacyTypes = Set.of();
        forgeOwn = CapabilityInject1165.injectField(ForgeOwnCap.class.getName(), MethodHandles.lookup(), "forgeOwn");
        assertNotNull(forgeOwn);
        assertNull(CapabilityInject1165.injectField("absent.mod.IMissing", MethodHandles.lookup(), "never"), "an interface that cannot load");
    }
}
