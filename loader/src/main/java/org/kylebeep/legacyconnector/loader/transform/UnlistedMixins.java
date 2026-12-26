package org.kylebeep.legacyconnector.loader.transform;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;

/**
 * Mixin classes a jar ships but no mixin config of it lists: Mixin never applies them, in the mod's own version either, so nothing is lost with what 1.21.1
 * has no place for in them. Only a class inside the package of one of the jar's configs is called unlisted: Mixin takes a mixin from its config's package
 * only, and a class outside of all of them can belong to a config of another jar.
 */
final class UnlistedMixins {
    private UnlistedMixins() {}

    /**
     * @param configs the texts of the jar's mixin configs
     * @param classes the jar's classes
     */
    static Set<String> of(Collection<byte[]> configs, Collection<ClassNode> classes) {
        Set<String> listed = new HashSet<>();
        Set<String> packages = new HashSet<>();
        Map<String, String> plugins = new HashMap<>();
        for (byte[] config : configs) {
            try {
                JsonObject root = JsonParser.parseString(new String(config, StandardCharsets.UTF_8)).getAsJsonObject();
                if (!(root.get("package") instanceof JsonPrimitive p)) continue;
                String pkg = p.getAsString().replace('.', '/') + "/";
                packages.add(pkg);
                for (String section : new String[] {"mixins", "client", "server"}) {
                    if (root.get(section) instanceof JsonArray a) for (var e : a) if (e.isJsonPrimitive()) listed.add(pkg + e.getAsString().replace('.', '/'));
                }
                if (root.get("plugin") instanceof JsonPrimitive plugin) plugins.put(pkg, plugin.getAsString().replace('.', '/'));
            } catch (RuntimeException e) {
                return Set.of();    // a config this cannot read may list anything
            }
        }
        if (packages.isEmpty()) return Set.of();
        Map<String, ClassNode> mixins = new HashMap<>();
        Set<String> supplyNone = new HashSet<>();
        for (ClassNode c : classes) {
            if (Mixin1201.isMixin(c)) mixins.put(c.name, c);
            if (plugins.containsValue(c.name) && suppliesNone(c)) supplyNone.add(c.name);
        }
        // a plugin can name more mixins at run time (Embeddium's looks for the classes itself): nothing of that package is known to be unlisted
        Set<String> open = new HashSet<>();
        plugins.forEach((pkg, plugin) -> {
            if (!supplyNone.contains(plugin)) open.add(pkg);
        });
        Set<String> out = new HashSet<>();
        for (String name : mixins.keySet()) {
            if (listed.contains(name)) continue;
            if (packages.stream().anyMatch(name::startsWith) && open.stream().noneMatch(name::startsWith)) out.add(name);
        }
        // the members of a mixin another applied mixin extends reach the game with that one
        for (ClassNode c : mixins.values()) {
            if (out.contains(c.name)) continue;
            for (ClassNode p = mixins.get(c.superName); p != null && out.remove(p.name); ) p = mixins.get(p.superName);
        }
        return out;
    }

    /** Whether the plugin's own {@code getMixins()} answers null or an empty list and nothing else. */
    private static boolean suppliesNone(ClassNode plugin) {
        for (MethodNode m : plugin.methods) {
            if (!m.name.equals("getMixins") || !m.desc.equals("()Ljava/util/List;")) continue;
            StringBuilder code = new StringBuilder();
            for (AbstractInsnNode in : m.instructions) {
                if (in.getOpcode() < 0) continue;
                code.append(in instanceof MethodInsnNode call ? call.owner + "." + call.name + call.desc : in instanceof TypeInsnNode t ? "new " + t.desc
                        : Integer.toString(in.getOpcode())).append(' ');
            }
            return NOTHING.contains(code.toString().strip());
        }
        return false;
    }

    private static final Set<String> NOTHING = Set.of(
            "1 176",    // return null
            "java/util/List.of()Ljava/util/List; 176",
            "java/util/Collections.emptyList()Ljava/util/List; 176",
            "new java/util/ArrayList 89 java/util/ArrayList.<init>()V 176");

    /** What had been counted before a class was processed; {@link #restore} takes the class's own losses out of the count again. */
    record Mark(int dropped, int repairDropped, int atDropped, int covered, int targets, int coveredTargets, int notes) {
        static Mark of(Mixin1201.Stats st) {
            return new Mark(st.dropped.size(), st.repair.dropped, st.repair.atDropped, st.repair.covered, st.repair.droppedTargets.size(),
                    st.repair.coveredTargets.size(), st.repair.notes.size());
        }

        void restore(Mixin1201.Stats st, String mixin) {
            int lost = st.dropped.size() - dropped + st.repair.dropped - repairDropped + st.repair.atDropped - atDropped;
            cut(st.dropped, dropped);
            cut(st.repair.droppedTargets, targets);
            cut(st.repair.coveredTargets, coveredTargets);
            cut(st.repair.notes, notes);
            st.repair.dropped = repairDropped;
            st.repair.atDropped = atDropped;
            st.repair.covered = covered;
            if (lost > 0) st.repair.notes.add("Mixin " + mixin + ": no mixin config of the jar lists it, so it was never applied; " + lost
                    + " part(s) of it without a 1.21.1 target are not counted as lost");
        }

        private static void cut(java.util.List<?> list, int size) {
            if (list.size() > size) list.subList(size, list.size()).clear();
        }
    }

    /** The same for the drops of a pass over all classes at once ({@link MixinMissingRefs1201}). */
    static void forget(Mixin1201.Stats st, Set<String> unlisted) {
        for (String name : unlisted) {
            st.dropped.removeIf(d -> d.startsWith(name + " ("));
            java.util.function.Predicate<String> own = l -> l.startsWith("Mixin " + name + ": ") || l.startsWith("Mixin " + name + " dropped: ");
            if (st.refDropped.removeIf(own)) st.repair.notes.removeIf(own);
        }
    }
}
