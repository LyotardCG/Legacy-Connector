package org.kylepitcock.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Every hand-written legacy class that stands for a vanilla item ({@code ItemBridge.RUNTIME_CLASSES}) needs the {@code VanillaInfo} constructor:
 * without it {@code ItemBridge.vanilla} used to build a plain Item, and a mod's {@code instanceof ItemDye} (Traincraft painting) was false.
 */
class VanillaItemWrapperConstructorTest {
    @Test
    void everyHandWrittenVanillaItemClassHasTheWrapperConstructor() {
        List<String> missing = new ArrayList<>();
        for (String simple : new java.util.TreeSet<>(ItemBridge.RUNTIME_CLASSES.values())) {
            Class<?> c;
            try {
                c = Class.forName("legacyconnector.v1_7_10.net.minecraft.item." + simple, false, getClass().getClassLoader());
            } catch (ClassNotFoundException | LinkageError e) {
                continue; // synthesized at load time
            }
            if (Modifier.isAbstract(c.getModifiers())) continue;
            try {
                c.getConstructor(VanillaInfo.class);
            } catch (NoSuchMethodException e) {
                missing.add(simple);
            }
        }
        assertTrue(missing.isEmpty(), "hand-written classes without a VanillaInfo constructor (vanilla wrappers would be plain Items): " + missing);
    }
}
