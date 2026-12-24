package org.kylepitcock.legacyconnector.loader.transform;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.TreeSet;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * Handlers of mixins into 1.20.1's loot {@code Serializer} classes ({@code serialize(JsonObject, T, JsonSerializationContext)},
 * {@code deserialize(JsonObject, JsonDeserializationContext[, LootItemCondition[]])}). 1.21.1 has no such class, so the mixin is dropped from its config
 * and left a plain class; this lists its handlers ({@link #RESOURCE}: class TAB handler name TAB descriptor TAB save|read TAB loot class, binary names)
 * and the runtime's loot codecs call them ({@code LootSerializerHooks1201}). A handler whose loot class neither its selector nor its own descriptor
 * names is not listed. Mixin refuses to load any class of a mod's mixin package, dropped or not, so the list names a copy of the class
 * ({@link #COPY_SUFFIX}: the same class in a sibling package, every reference to itself renamed) that {@link #apply} adds to the jar.
 */
public final class LootSerializerMixins1201 {
    public static final String RESOURCE = "META-INF/legacyconnector/loot-serializer-hooks.txt";

    static final String MIXIN = "Lorg/spongepowered/asm/mixin/Mixin;";
    static final String LOOT = "net/minecraft/world/level/storage/loot/";
    private static final List<String> INJECTORS = List.of("Lorg/spongepowered/asm/mixin/injection/Inject;",
            "Lcom/llamalad7/mixinextras/injector/ModifyReturnValue;");
    private static final String JSON_OBJECT = "Lcom/google/gson/JsonObject;";
    private static final String SAVE_CONTEXT = "Lcom/google/gson/JsonSerializationContext;";
    private static final String READ_CONTEXT = "Lcom/google/gson/JsonDeserializationContext;";

    private LootSerializerMixins1201() {}

    /** Suffix of the package that holds the callable copy of a handler class (outside the mod's mixin package). */
    static final String COPY_SUFFIX = "_lchooks";

    /** The copy's internal name: the same simple name in a sibling package of the original. */
    static String copyName(String internalName) {
        int slash = internalName.lastIndexOf('/');
        return slash < 0 ? "lchooks/" + internalName : internalName.substring(0, slash) + COPY_SUFFIX + internalName.substring(slash);
    }

    /**
     * Adds a callable copy of every class with such a handler to {@code classes} (keys "internal/Name.class") and answers the list, or null when no
     * class has such a handler.
     */
    public static byte[] apply(java.util.Map<String, byte[]> classes) {
        TreeSet<String> out = new TreeSet<>();
        java.util.Map<String, byte[]> copies = new java.util.LinkedHashMap<>();
        for (byte[] bytes : classes.values()) {
            ClassNode node = new ClassNode();
            try {
                new ClassReader(bytes).accept(node, ClassReader.SKIP_CODE | ClassReader.SKIP_FRAMES | ClassReader.SKIP_DEBUG);
            } catch (RuntimeException e) {
                continue;
            }
            List<String> rows = rows(node);
            if (rows.isEmpty()) continue;
            String copy = copyName(node.name);
            if (classes.containsKey(copy + ".class")) continue;
            ClassReader reader = new ClassReader(bytes);
            org.objectweb.asm.ClassWriter writer = new org.objectweb.asm.ClassWriter(0);
            reader.accept(new org.objectweb.asm.commons.ClassRemapper(writer, new org.objectweb.asm.commons.SimpleRemapper(node.name, copy)), 0);
            copies.put(copy + ".class", writer.toByteArray());
            for (String row : rows) out.add(copy.replace('/', '.') + row.substring(row.indexOf('\t')).replace(node.name, copy));
        }
        classes.putAll(copies);
        if (out.isEmpty()) return null;
        return (String.join("\n", out) + "\n").getBytes(StandardCharsets.UTF_8);
    }

    /** The rows of one class: only a class that is no mixin any more (dropped from its config) can be called as a plain class. */
    static List<String> rows(ClassNode node) {
        if (has(node.visibleAnnotations, MIXIN) || has(node.invisibleAnnotations, MIXIN)) return List.of();
        java.util.ArrayList<String> rows = new java.util.ArrayList<>();
        for (MethodNode m : node.methods) {
            if (m.visibleAnnotations == null) continue;
            for (AnnotationNode a : m.visibleAnnotations) {
                if (!INJECTORS.contains(a.desc)) continue;
                for (String selector : selectors(a)) {
                    String row = row(node.name, m, selector);
                    if (row != null) rows.add(row);
                }
            }
        }
        return rows;
    }

    static String row(String owner, MethodNode m, String selector) {
        int paren = selector.indexOf('(');
        String name = paren < 0 ? selector : selector.substring(0, paren);
        String desc = paren < 0 ? null : selector.substring(paren);
        int colon = name.lastIndexOf(';');
        if (colon >= 0) name = name.substring(colon + 1); // an owner-qualified selector
        Type[] handler = Type.getArgumentTypes(m.desc);
        String loot;
        String kind;
        if (name.equals("serialize")) {
            // (JsonObject, T, JsonSerializationContext[, CallbackInfo])
            if (desc != null && !desc.startsWith("(" + JSON_OBJECT)) return null;
            loot = desc != null ? argument(desc, 1) : handler.length > 1 ? handler[1].getInternalName() : null;
            if (desc != null && !desc.contains(SAVE_CONTEXT)) return null;
            kind = "save";
        } else if (name.equals("deserialize")) {
            // (JsonObject, JsonDeserializationContext[, LootItemCondition[]])T
            if (desc != null && !desc.startsWith("(" + JSON_OBJECT + READ_CONTEXT)) return null;
            Type ret = Type.getReturnType(m.desc);
            loot = desc != null ? Type.getReturnType(desc).getInternalName() : ret.getSort() == Type.OBJECT ? ret.getInternalName() : null;
            kind = "read";
        } else {
            return null;
        }
        if (loot == null || !loot.startsWith(LOOT)) return null;
        return owner.replace('/', '.') + "\t" + m.name + "\t" + m.desc + "\t" + kind + "\t" + loot.replace('/', '.');
    }

    private static String argument(String desc, int index) {
        Type[] args = Type.getArgumentTypes(desc);
        return index < args.length && args[index].getSort() == Type.OBJECT ? args[index].getInternalName() : null;
    }

    private static List<String> selectors(AnnotationNode a) {
        java.util.ArrayList<String> out = new java.util.ArrayList<>();
        if (a.values == null) return out;
        for (int i = 0; i + 1 < a.values.size(); i += 2) {
            if (!"method".equals(a.values.get(i))) continue;
            Object v = a.values.get(i + 1);
            if (v instanceof List<?> list) {
                for (Object o : list) if (o instanceof String s) out.add(s);
            } else if (v instanceof String s) {
                out.add(s);
            }
        }
        return out;
    }

    private static boolean has(List<AnnotationNode> list, String desc) {
        if (list == null) return false;
        for (AnnotationNode a : list) if (desc.equals(a.desc)) return true;
        return false;
    }
}
