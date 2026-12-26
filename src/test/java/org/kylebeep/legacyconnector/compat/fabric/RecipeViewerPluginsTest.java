package org.kylebeep.legacyconnector.compat.fabric;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.compat.fabric.RecipeViewerPlugins.Found;

/** The recipe viewer plugins of Fabric mods: one of each class, and none the viewer found itself. */
class RecipeViewerPluginsTest {
    private static final class A {}

    private static final class B {}

    @Test
    void aClassIsAddedOnceAndNotWhenTheViewerHasIt() {
        Found first = new Found(new A(), "a"), again = new Found(new A(), "a"), other = new Found(new B(), "b");
        assertEquals(List.of(first, other), RecipeViewerPlugins.once(List.of(first, again, other), Set.of()));
        assertEquals(List.of(other), RecipeViewerPlugins.once(List.of(first, again, other), Set.of(A.class.getName())));
    }

    @Test
    void withoutTranslatedFabricModsTheListsStayAsTheyAre() {
        List<Object> plugins = List.of(new A());
        assertEquals(plugins, RecipeViewerPlugins.jei(plugins));
    }
}
