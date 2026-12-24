package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.function.Predicate;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/** Forge 36's selective reload state: all types outside a mod's own begin/end pair, the mod's types inside it. */
class SelectiveReloadState1165Test {
    private static final ResourceType1165 MODELS = new ResourceType1165() {};
    private static final ResourceType1165 SOUNDS = new ResourceType1165() {};

    private static SelectiveReloadListener1165 listenerOf(ResourceType1165 type) {
        return new SelectiveReloadListener1165() {
            @Override
            public void onResourceManagerReload(ResourceManager manager, Predicate<ResourceType1165> types) {}

            @Override
            public ResourceType1165 getResourceType() {
                return type;
            }
        };
    }

    @AfterEach
    void reset() {
        SelectiveReloadState1165.INSTANCE.endReload();
    }

    @Test
    void everythingReloadsOutsideAPair() {
        assertTrue(SelectiveReloadState1165.INSTANCE.get().test(MODELS));
        assertTrue(SelectiveReloadState1165.INSTANCE.test(listenerOf(SOUNDS)));
    }

    @Test
    void aPairNarrowsToItsTypesUntilItEnds() {
        SelectiveReloadState1165.INSTANCE.beginReload(ReloadRequirements1165.include(MODELS));
        assertTrue(SelectiveReloadState1165.INSTANCE.test(listenerOf(MODELS)));
        assertFalse(SelectiveReloadState1165.INSTANCE.test(listenerOf(SOUNDS)));
        assertTrue(SelectiveReloadState1165.INSTANCE.test(listenerOf(null)), "a listener of no type always reloads");
        assertTrue(SelectiveReloadState1165.INSTANCE.test((ResourceManagerReloadListener) manager -> {}), "so does a plain listener");
        SelectiveReloadState1165.INSTANCE.endReload();
        assertTrue(SelectiveReloadState1165.INSTANCE.test(listenerOf(SOUNDS)));
    }
}
