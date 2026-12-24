package legacyconnector.v1_12_2;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import legacyconnector.v1_12_2.net.minecraft.util.registry.RegistryNamespacedDefaultedByKey;
import org.junit.jupiter.api.Test;

/** 1.12.2's check that a defaulted registry holds its default (mods call it after filling their own registries). */
class RegistryDefaultKeyTest {
    @Test
    void validateKeyFailsUntilTheDefaultIsRegistered() {
        RegistryNamespacedDefaultedByKey<String, Object> registry = new RegistryNamespacedDefaultedByKey<>("empty");
        assertThrows(NullPointerException.class, registry::validateKey);
        registry.register(0, "empty", new Object());
        assertDoesNotThrow(registry::validateKey);
    }
}
