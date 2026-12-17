package org.kylepitcock.legacyconnector.loader.transform.compat;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldNode;

/**
 * Balm config classes of the 1.19.2 and 1.20.1 Balm API (4.x to 7.x) under the native Balm of 1.21.1 (21.x).
 *
 * <p>The old API named a config class with Cloth AutoConfig's {@code @Config(name = "waystones")}, and the class implements {@code BalmConfigData}. Balm 21
 * still offers the old entry points ({@code registerConfig(Class, Function)}, {@code getActive}) and reads the old field annotations ({@code @Comment},
 * {@code @Synced}, {@code @ExpectedType}), but it takes the config's id only from its own {@code @Config("waystones")}. Without it, it threw
 * "missing a @Config annotation" and the mod failed to construct. This adds Balm's annotation with the same name, so Balm 21 builds the schema
 * {@code waystones:common}, the same {@code <name>-common} config the old Balm wrote. The AutoConfig annotation stays, so a translated old Balm still
 * reads it, and if the annotation class is absent the JVM skips it.
 */
public final class BalmConfigAnnotation1201 {
    static final String DATA = "net/blay09/mods/balm/api/config/BalmConfigData";
    static final String AUTOCONFIG = "Lme/shedaniel/autoconfig/annotation/Config;";
    static final String BALM = "Lnet/blay09/mods/balm/api/config/Config;";
    static final String EXPECTED = "Lnet/blay09/mods/balm/api/config/ExpectedType;";
    static final String NESTED = "Lnet/blay09/mods/balm/api/config/reflection/NestedType;";

    private BalmConfigAnnotation1201() {}

    /** Adds {@code @net.blay09.mods.balm.api.config.Config(name)} to a Balm config class named by AutoConfig; 1 when added. */
    public static int apply(ClassNode node) {
        if (node.interfaces == null || !node.interfaces.contains(DATA) || node.visibleAnnotations == null) return 0;
        String name = null;
        for (AnnotationNode a : node.visibleAnnotations) {
            if (a.desc.equals(BALM)) return 0;
            if (a.desc.equals(AUTOCONFIG) && a.values != null) {
                for (int i = 0; i + 1 < a.values.size(); i += 2) if ("name".equals(a.values.get(i)) && a.values.get(i + 1) instanceof String s) name = s;
            }
        }
        if (name == null || name.isEmpty()) return 0;
        AnnotationNode balm = new AnnotationNode(BALM);
        balm.values = new ArrayList<>(List.of("value", name));
        node.visibleAnnotations.add(balm);
        return 1;
    }

    /**
     * The list and set fields of a jar's Balm config classes (a {@code BalmConfigData} class and the category classes its fields hold, such as
     * {@code CraftingTweaksConfigData$Common}) that name no element type get {@code @ExpectedType} with the element class from their own generic signature
     * ({@code List<String>}: {@code String}). The old Balm took such a list without checking its contents; Balm 21 refuses it ("missing @NestedType
     * annotation"). The values were strings, numbers or ids of that class all along. Returns the fields annotated.
     */
    public static int annotateListFields(Iterable<ClassNode> nodes) {
        Map<String, ClassNode> byName = new HashMap<>();
        Deque<ClassNode> todo = new ArrayDeque<>();
        for (ClassNode n : nodes) {
            byName.put(n.name, n);
            if (n.interfaces != null && n.interfaces.contains(DATA)) todo.add(n);
        }
        Set<String> seen = new HashSet<>();
        int count = 0;
        while (!todo.isEmpty()) {
            ClassNode n = todo.poll();
            if (!seen.add(n.name)) continue;
            for (FieldNode f : n.fields) {
                Type t = Type.getType(f.desc);
                if (t.getSort() == Type.OBJECT && byName.containsKey(t.getInternalName())) todo.add(byName.get(t.getInternalName()));
                if (!f.desc.equals("Ljava/util/List;") && !f.desc.equals("Ljava/util/Set;")) continue;
                if (has(f.visibleAnnotations, EXPECTED) || has(f.visibleAnnotations, NESTED)) continue;
                String element = elementClass(f.signature);
                if (element == null) continue;
                AnnotationNode a = new AnnotationNode(EXPECTED);
                a.values = new ArrayList<>(List.of("value", Type.getObjectType(element)));
                if (f.visibleAnnotations == null) f.visibleAnnotations = new ArrayList<>();
                f.visibleAnnotations.add(a);
                count++;
            }
        }
        return count;
    }

    /** The class of {@code Ljava/util/List<Lpkg/Name;>;} ({@code pkg/Name}); null for a wildcard, a type variable, a nested generic or no signature. */
    static String elementClass(String signature) {
        if (signature == null) return null;
        int lt = signature.indexOf('<');
        if (lt < 0 || signature.charAt(lt + 1) != 'L') return null;
        int end = signature.indexOf(';', lt);
        String inner = signature.substring(lt + 2, end);
        if (inner.indexOf('<') >= 0 || !signature.startsWith(">;", end + 1)) return null;
        return inner;
    }

    private static boolean has(List<AnnotationNode> list, String desc) {
        if (list == null) return false;
        for (AnnotationNode a : list) if (a.desc.equals(desc)) return true;
        return false;
    }
}
