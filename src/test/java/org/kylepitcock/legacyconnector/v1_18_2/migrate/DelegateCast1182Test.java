package org.kylepitcock.legacyconnector.v1_18_2.migrate;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

/** A cast to Forge's delegate type of a value read by reflection (RegistryNames1182.asDelegate). */
class DelegateCast1182Test {
    @Test
    void aHolderBecomesItsEntrysDelegate() {
        Object entry = new Object();
        RegistryDelegate1182<?> d = RegistryNames1182.asDelegate(net.minecraft.core.Holder.direct(entry));
        assertSame(entry, d.get());
        assertSame(d, RegistryNames1182.delegate(entry), "one delegate per entry");
        assertSame(d, RegistryNames1182.asDelegate(d));
        assertNull(RegistryNames1182.asDelegate(null));
        assertThrows(ClassCastException.class, () -> RegistryNames1182.asDelegate("not a delegate"));
    }
}
