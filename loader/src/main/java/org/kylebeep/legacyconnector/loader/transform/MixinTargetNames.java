package org.kylebeep.legacyconnector.loader.transform;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;

/**
 * The classes a mixin names as text ({@code @Mixin(targets = "...")}) get the names the mod's refmap gives them, as Mixin itself does before
 * it looks for a target. A mod written against other names (Yarn's {@code AbstractNbtNumber} for {@code NBTPrimitive}) otherwise seems to
 * aim at a class that does not exist. Class literals ({@code @Mixin(X.class)}) were renamed when the mod was built and need nothing.
 */
final class MixinTargetNames {
    private MixinTargetNames() {}

    /** Rewrites the mixin classes in place; returns the notes for the report. */
    static List<String> apply(Map<String, byte[]> classes, Map<String, byte[]> resources) {
        Map<String, Map<String, String>> refmaps = null;
        Map<String, byte[]> changed = new HashMap<>();
        for (var e : classes.entrySet()) {
            if (e.getKey().startsWith("META-INF/") || !AccessorCalls.mentionsMixin(e.getValue())) continue;
            ClassNode n = AccessorCalls.read(e.getValue());
            if (n == null) continue;
            boolean renamed = false;
            for (List<AnnotationNode> annotations : java.util.Arrays.asList(n.invisibleAnnotations, n.visibleAnnotations)) {
                if (annotations == null) continue;
                for (AnnotationNode a : annotations) {
                    if (!AccessorCalls.MIXIN_DESC.equals(a.desc) || a.values == null) continue;
                    for (int i = 0; i + 1 < a.values.size(); i += 2) {
                        if (!"targets".equals(a.values.get(i)) || !(a.values.get(i + 1) instanceof List<?> targets)) continue;
                        if (refmaps == null) refmaps = AccessorCalls.refmaps(resources);
                        Map<String, String> refs = refmaps.get(n.name);
                        if (refs == null) continue;
                        List<Object> out = new ArrayList<>();
                        for (Object t : targets) out.add(t instanceof String s ? name(refs, s) : t);
                        if (out.equals(targets)) continue;
                        a.values.set(i + 1, out);
                        renamed = true;
                    }
                }
            }
            if (!renamed) continue;
            ClassWriter w = new ClassWriter(0);
            n.accept(w);
            changed.put(e.getKey(), w.toByteArray());
        }
        if (changed.isEmpty()) return List.of();
        classes.putAll(changed);
        return List.of("The targets " + changed.size() + " mixin(s) name as text have the names the mod's refmap gives them");
    }

    private static String name(Map<String, String> refs, String target) {
        String ref = refs.get(target);
        if (ref == null || ref.isEmpty() || ref.indexOf('(') >= 0 || ref.indexOf(':') >= 0) return target;
        if (ref.startsWith("L") && ref.endsWith(";")) ref = ref.substring(1, ref.length() - 1);
        return ref.replace('/', '.');
    }
}
