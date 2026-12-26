package org.kylebeep.legacyconnector.core;

import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;

/**
 * Entity searches by legacy class ({@code World.getEntitiesWithinAABB(EntitySentry.class, box)}) without a view of every entity in the box. Since
 * 1.8 the game kept its entities per class in each chunk section, so asking for a class nothing in the box has cost nothing; making or looking up the
 * legacy view of each entity first and testing its class afterwards cost every entity in the box, for each search of each mob.
 *
 * <p>A hosted mod entity has its legacy object at hand. Any other entity is only viewed when its view can be of the asked class at all.</p>
 */
public final class EntityViewSearch {
    private EntityViewSearch() {}

    /** How a shim reaches the legacy side of a modern entity. */
    public interface Views<M, L> {
        /** The legacy object the modern entity runs, or null when it is no host (or a host without one yet). */
        L hosted(M modern);

        /** The legacy view of any modern entity (made when there is none yet). */
        L view(M modern);
    }

    /**
     * What a legacy class asks of an entity that hosts nothing.
     *
     * @param modern    the modern class such an entity must have for its view to be of the legacy class
     * @param hostsOnly whether only hosted entities can be of the legacy class (a mod's own class)
     */
    public record Wanted(Class<?> modern, boolean hostsOnly) {}

    /**
     * Turns the modern entities in {@code found} into the legacy ones that are of {@code type} and pass the filter, in place and in order (the
     * filter sees them one by one, as the game's own loop did).
     */
    @SuppressWarnings("unchecked")
    public static <M, L> void keep(List<Object> found, Class<?> type, Wanted wanted, Views<M, L> views, L except, Predicate<Object> filter) {
        int write = 0;
        for (int read = 0; read < found.size(); read++) {
            M modern = (M) found.get(read);
            L legacy = views.hosted(modern);
            if (legacy == null) {
                if (wanted.hostsOnly() || !wanted.modern().isInstance(modern)) continue;
                legacy = views.view(modern);
            }
            if (legacy == null || legacy == except || !type.isInstance(legacy) || filter != null && !filter.test(legacy)) continue;
            found.set(write++, legacy);
        }
        if (write < found.size()) found.subList(write, found.size()).clear();
    }

    /**
     * The mod classes one shim's views of entities that host nothing have: a player a mod constructed itself, a coremod's subclass of a vanilla
     * entity, a view a compat module bound. Usually none or a handful.
     */
    public static final class OwnViews {
        private final Set<Class<?>> classes = ConcurrentHashMap.newKeySet();

        /** Remembers the class of a view; called before the view can be found. */
        public void note(Class<?> view) {
            if (ofMod(view)) classes.add(view);
        }

        /** Whether {@code type} is a mod's class none of these views is an instance of (an interface may be mixed into any view). */
        public boolean none(Class<?> type) {
            if (type.isInterface() || !ofMod(type)) return false;
            for (Class<?> c : classes) if (type.isAssignableFrom(c)) return false;
            return true;
        }

        private static boolean ofMod(Class<?> cls) {
            String name = cls.getName();
            // the shims, the synthesized classes (legacyconnector_synth) and the layer's own view classes; Object and the like are nobody's entity
            return !name.startsWith("legacyconnector") && !name.startsWith("org.kylebeep.legacyconnector.") && !name.startsWith("java.");
        }
    }
}
