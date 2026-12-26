package org.kylebeep.legacyconnector.loader.transform;

import java.lang.ref.WeakReference;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import org.kylebeep.legacyconnector.loader.shim.ClassInfo;

/**
 * What the mixins of the other jars of a set add to a class, asked per member. A peer map that implements this can record the question; walking all peer
 * classes for it made every cached translation depend on the whole set, and asking for all that is added to a class on every mod with a mixin on it.
 */
public interface PeerMixins {
    /**
     * The mixin classes of the other jars that add {@code member} ({@code name + descriptor}) to {@code target}; with a null member, those that add any.
     */
    Set<String> adding(String target, String member);

    /** The question as a dependency file holds it (neither part has a space in it). */
    static String question(String target, String member) {
        return member == null ? target : target + " " + member;
    }

    /** The view of a peer map: its own when it has one, else an index over its classes (kept for the last map: one set is asked by all its jars). */
    static PeerMixins of(Map<String, ClassInfo> peers) {
        if (peers instanceof PeerMixins own) return own;
        Index last = Index.last;
        if (last == null || last.of.get() != peers) Index.last = last = new Index(peers);
        return last;
    }

    /** By target class. The map must not change after the first question. */
    final class Index implements PeerMixins {
        private static volatile Index last;
        private final WeakReference<Map<String, ClassInfo>> of;
        private final Map<String, Map<String, Set<String>>> byTarget = new HashMap<>();

        Index(Map<String, ClassInfo> peers) {
            of = new WeakReference<>(peers);
            for (ClassInfo c : peers.values()) {
                if (c.mixinMethods.isEmpty()) continue;
                for (String t : c.mixinTargets) byTarget.computeIfAbsent(t, k -> new HashMap<>()).put(c.name, c.mixinMethods);
            }
        }

        @Override
        public Set<String> adding(String target, String member) {
            Set<String> out = new TreeSet<>();
            byTarget.getOrDefault(target, Map.of()).forEach((mixin, methods) -> {
                if (member == null || methods.contains(member)) out.add(mixin);
            });
            return out;
        }
    }
}
