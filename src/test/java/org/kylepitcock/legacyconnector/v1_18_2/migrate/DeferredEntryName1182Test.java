package org.kylepitcock.legacyconnector.v1_18_2.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;
import testentries.OwnEntry1182;
import testentries.PlainEntry1182;

/**
 * Forge 36 to 40's deferred register named each new entry before registering it. A mod's own entry type that keeps the name in a field of its own
 * (the entry types live outside the layer's packages, as a mod's do; a tool mod's modifiers: {@code getId()} reads the field) is named through its own {@code setRegistryName}; a second name is refused as Forge did.
 */
class DeferredEntryName1182Test {
    @Test
    void anOwnEntryTypeIsNamedThroughItsSetter() {
        OwnEntry1182 e = new OwnEntry1182();
        RegistryNames1182.nameDeferredEntry(e, ResourceLocation.fromNamespaceAndPath("mod", "first"));
        assertEquals(ResourceLocation.fromNamespaceAndPath("mod", "first"), e.id());
        // a second name is refused, the first one stays
        RegistryNames1182.nameDeferredEntry(e, ResourceLocation.fromNamespaceAndPath("mod", "second"));
        assertEquals(ResourceLocation.fromNamespaceAndPath("mod", "first"), e.id());
    }

    @Test
    void anEntryWithoutASetterIsLeftAlone() {
        RegistryNames1182.nameDeferredEntry(new PlainEntry1182(), ResourceLocation.fromNamespaceAndPath("mod", "x"));
        RegistryNames1182.nameDeferredEntry(null, ResourceLocation.fromNamespaceAndPath("mod", "x"));
        assertNull(new OwnEntry1182().id());
    }
}
