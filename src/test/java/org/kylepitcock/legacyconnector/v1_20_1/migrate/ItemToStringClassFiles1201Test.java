package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.world.item.Item;
import org.junit.jupiter.api.Test;

/**
 * {@code RoundCompat.itemName} asks whether an item class overrides {@code toString}. Reflection resolves every method signature of the class, which fails
 * on a dedicated server for an item with a client-only type in one (Immersive Engineering's arc recycling named such items at server start and the
 * server stopped). The class-file reading it falls back to answers the same without loading any other type.
 */
class ItemToStringClassFiles1201Test {
    abstract static class Named extends Item {
        Named() {
            super(null);
        }

        @Override
        public String toString() {
            return "named";
        }
    }

    abstract static class Below extends Named {
        Below() {
            super();
        }
    }

    abstract static class Plain extends Item {
        Plain() {
            super(null);
        }
    }

    abstract static class AbstractOnly extends Item {
        AbstractOnly() {
            super(null);
        }

        @Override
        public abstract String toString();
    }

    @Test
    void anOverrideAnywhereBelowItemCountsAndItemsOwnDoesNot() {
        assertTrue(RoundCompat.declaresToString(Named.class));
        assertTrue(RoundCompat.declaresToString(Below.class));
        assertFalse(RoundCompat.declaresToString(Plain.class));
        assertFalse(RoundCompat.declaresToString(AbstractOnly.class));
        assertFalse(RoundCompat.declaresToString(Item.class));
    }
}
