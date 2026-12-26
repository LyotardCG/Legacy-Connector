package org.kylebeep.legacyconnector.v1_20_1;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Which failures of the in-place entity test are the test's own doing. */
class SelfTestUnfinishedTest {
    private static Throwable at(RuntimeException e, String className) {
        e.setStackTrace(new StackTraceElement[] {new StackTraceElement(className, "addAdditionalSaveData", "X.java", 1)});
        return new RuntimeException("Saving entity NBT", e);
    }

    @Test
    void onlyNullsInAModsOwnSaveMethod() {
        assertTrue(SelfTest1201.unfinished(false, "saving", at(new NullPointerException(), "some.mod.Dart")));
        assertFalse(SelfTest1201.unfinished(true, "saving", at(new NullPointerException(), "some.mod.Beast")), "a creature must save as it spawns");
        assertFalse(SelfTest1201.unfinished(false, "ticking", at(new NullPointerException(), "some.mod.Dart")));
        assertFalse(SelfTest1201.unfinished(false, "saving", at(new IllegalStateException(), "some.mod.Dart")));
        assertFalse(SelfTest1201.unfinished(false, "saving", at(new NullPointerException(), "net.minecraft.nbt.CompoundTag")));
        assertFalse(SelfTest1201.unfinished(false, "saving", at(new NullPointerException(), "org.kylebeep.legacyconnector.v1_16_5.migrate.Any")));
    }
}
