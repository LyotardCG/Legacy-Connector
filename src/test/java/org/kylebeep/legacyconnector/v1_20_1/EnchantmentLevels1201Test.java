package org.kylebeep.legacyconnector.v1_20_1;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import org.junit.jupiter.api.Test;

/** An attribute whose enchantment has another level through a mod's hook: that enchantment's share is exchanged, every other modifier stays. */
class EnchantmentLevels1201Test {
    @Test
    void theShareOfTheLevelIsExchanged() {
        // respiration 1 to 3 (one per level), with another 0.5 on the attribute
        assertEquals(3.5, EnchantmentQueries1201.moved(1.5, Operation.ADD_VALUE, 0.0, 1.0, 3.0), 1e-9);
        // fire protection 0 to 2: 0.15 of the base off per level
        assertEquals(0.7, EnchantmentQueries1201.moved(1.0, Operation.ADD_MULTIPLIED_BASE, 1.0, 0.0, -0.3), 1e-9);
        // aqua affinity 0 to 1: five times a fifth
        assertEquals(1.0, EnchantmentQueries1201.moved(0.2, Operation.ADD_MULTIPLIED_TOTAL, 0.2, 0.0, 4.0), 1e-9);
        assertEquals(0.2, EnchantmentQueries1201.moved(1.0, Operation.ADD_MULTIPLIED_TOTAL, 0.2, 4.0, 0.0), 1e-9);
    }

    @Test
    void aShareThatTookEverythingCannotBeTakenOut() {
        assertEquals(0.0, EnchantmentQueries1201.moved(0.0, Operation.ADD_MULTIPLIED_TOTAL, 1.0, -1.0, 1.0));
    }
}
