package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Transformers a plugin hands to Launch.classLoader itself (CodeChickenCore's tweaks, from injectData): each is taken once, by the plugin that registered it. */
class CoremodSelfRegisteredTest {
    /** The class loader's side: an unmodifiable view of a growing list. */
    public static final class Loader {
        final List<Object> transformers = new ArrayList<>();

        public List<Object> getTransformers() {
            return Collections.unmodifiableList(transformers);
        }
    }

    @Test
    void eachRegistrationIsTakenOnceAndInOrder() throws Exception {
        var loader = new Loader();
        var get = Loader.class.getMethod("getTransformers");
        var collected = Collections.<Object>newSetFromMap(new IdentityHashMap<>());
        assertEquals(List.of(), LegacyCoreModTransformers.newlyRegistered(get, loader, collected));
        loader.transformers.add("a");
        loader.transformers.add("b");
        assertEquals(List.of("a", "b"), LegacyCoreModTransformers.newlyRegistered(get, loader, collected));
        assertEquals(List.of(), LegacyCoreModTransformers.newlyRegistered(get, loader, collected));
        // two instances of one class are two registrations, as in the game
        loader.transformers.add(new String("a"));
        assertEquals(1, LegacyCoreModTransformers.newlyRegistered(get, loader, collected).size());
    }
}
