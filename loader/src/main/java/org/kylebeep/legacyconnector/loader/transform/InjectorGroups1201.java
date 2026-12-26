package org.kylebeep.legacyconnector.loader.transform;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * {@code @Group(name, min = 1, max = 1)}: a mod without a refmap writes a hook twice, once with the member's Mojang name and once with its SRG id, and Mixin
 * takes the one that is there. After the names are moved both say the same: each matches, the group has two hits and Mixin refuses the whole mixin ("maximum
 * of 1 invocation(s) allowed but 2 succeeded"). The twin loses its injector. The group's counts go as {@code require} and {@code allow} do: a hook 1.21.1 has no
 * place for costs that hook, not the class.
 */
final class InjectorGroups1201 {
    private static final String GROUP = "Lorg/spongepowered/asm/mixin/injection/Group;";

    private InjectorGroups1201() {}

    /** @return the number of groups' members that were changed */
    static int apply(ClassNode node) {
        int n = 0;
        Set<String> seen = new HashSet<>();
        for (MethodNode m : node.methods) {
            AnnotationNode group = null;
            for (List<AnnotationNode> l : lists(m)) for (AnnotationNode a : l) if (a.desc.equals(GROUP)) group = a;
            if (group == null) continue;
            n++;
            String key = text(group) + m.desc;
            for (List<AnnotationNode> l : lists(m)) {
                l.remove(group);
                l.removeIf(a -> {
                    if (!a.desc.contains("/injection/") && !a.desc.contains("/injector/")) return false;
                    oneSelectorEach(a);
                    return !seen.add(key + text(a));
                });
            }
        }
        return n;
    }

    private static List<List<AnnotationNode>> lists(MethodNode m) {
        List<List<AnnotationNode>> out = new ArrayList<>();
        if (m.visibleAnnotations != null) out.add(m.visibleAnnotations);
        if (m.invisibleAnnotations != null) out.add(m.invisibleAnnotations);
        return out;
    }

    /** {@code method = {"startSleepInBed", "m_7720_"}}: the same selector twice now. */
    private static void oneSelectorEach(AnnotationNode a) {
        for (int i = 0; a.values != null && i + 1 < a.values.size(); i += 2)
            if ("method".equals(a.values.get(i)) && a.values.get(i + 1) instanceof List<?> l) a.values.set(i + 1, new ArrayList<Object>(new LinkedHashSet<>(l)));
    }

    private static String text(Object v) {
        if (v instanceof AnnotationNode a) return a.desc + text(a.values);
        if (v instanceof List<?> l) {
            StringBuilder s = new StringBuilder("[");
            for (Object o : l) s.append(text(o)).append(',');
            return s.append(']').toString();
        }
        return v instanceof Object[] o ? Arrays.toString(o) : String.valueOf(v);
    }
}
