package org.kylepitcock.legacyconnector.loader.transform;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * A mixin of a class the layer hosts with a stand-in (1.19.2 {@code LootTables} is {@code LegacyLootData}) that takes its target for one of the mod's
 * accessor mixins of the class's old superclass ({@code ((JsonReloadListenerAccess) (Object) this).getGson()}: 1.18.2 LootTables extended
 * SimpleJsonResourceReloadListener; the stand-in does not). The cast failed (ClassCastException in the loot load, which then dropped the loot tables after
 * it). The stand-in keeps those old members ({@code forward/1.20.1/stand-in-old-members.tsv}), so the accessor mixin also targets the stand-in, when every
 * member the accessor reaches is one of them. An accessor of another member stays as it was (the cast fails as before).
 */
final class StandInAccessors1201 {
    private StandInAccessors1201() {}

    static final String RESOURCE = "/legacyconnector/forward/1.20.1/stand-in-old-members.tsv";
    private static final String MIXIN = "Lorg/spongepowered/asm/mixin/Mixin;";
    private static final String ACCESSOR = "Lorg/spongepowered/asm/mixin/gen/Accessor;";
    private static final String INVOKER = "Lorg/spongepowered/asm/mixin/gen/Invoker;";
    private static volatile Map<String, Map<String, Set<String>>> rows;

    /** Stand-in to old superclass to the members it keeps (fields name:desc, methods name(desc)ret). */
    static Map<String, Map<String, Set<String>>> rows() {
        Map<String, Map<String, Set<String>>> r = rows;
        if (r != null) return r;
        r = new HashMap<>();
        try (InputStream in = StandInAccessors1201.class.getResourceAsStream(RESOURCE)) {
            if (in != null) {
                BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
                for (String line; (line = reader.readLine()) != null; ) {
                    if (line.isBlank() || line.startsWith("#")) continue;
                    String[] c = line.split("\t");
                    if (c.length >= 3) r.computeIfAbsent(c[0], k -> new HashMap<>()).computeIfAbsent(c[1], k -> new HashSet<>()).add(c[2]);
                }
            }
        } catch (IOException e) {
            // no rows: nothing is added
        }
        return rows = r;
    }

    /** Adds stand-ins to the accessor mixins of the jar that its mixins of those stand-ins cast to; answers the accessors changed. */
    static int apply(Iterable<ClassNode> nodes, List<String> notes) {
        return apply(nodes, rows(), notes);
    }

    static int apply(Iterable<ClassNode> nodes, Map<String, Map<String, Set<String>>> table, List<String> notes) {
        if (table.isEmpty()) return 0;
        Map<String, ClassNode> accessors = new HashMap<>();
        for (ClassNode c : nodes) if (accessorOnly(c)) accessors.put(c.name, c);
        if (accessors.isEmpty()) return 0;
        // accessor -> stand-ins it must also target
        Map<String, Set<String>> wanted = new HashMap<>();
        for (ClassNode c : nodes) {
            if (accessors.containsKey(c.name)) continue;
            List<String> standIns = new ArrayList<>();
            for (String t : Mixin1201.targetsOf(c)) if (table.containsKey(t)) standIns.add(t);
            if (standIns.isEmpty()) continue;
            for (String cast : castsOfThis(c)) {
                if (accessors.containsKey(cast)) wanted.computeIfAbsent(cast, k -> new LinkedHashSet<>()).addAll(standIns);
            }
        }
        int n = 0;
        for (Map.Entry<String, Set<String>> e : wanted.entrySet()) {
            ClassNode acc = accessors.get(e.getKey());
            List<String> targets = Mixin1201.targetsOf(acc);
            for (String standIn : e.getValue()) {
                if (targets.contains(standIn)) continue;
                Set<String> kept = null;
                for (String old : targets) {
                    Set<String> k = table.get(standIn).get(old);
                    if (k != null) kept = k;
                }
                if (kept == null) continue;
                String missing = missing(acc, kept);
                if (missing != null) {
                    notes.add("Mixin " + acc.name + ": not added to the stand-in " + standIn + " (it does not keep " + missing + ")");
                    continue;
                }
                addTarget(acc, standIn);
                notes.add("Mixin " + acc.name + ": also targets the stand-in " + standIn + ", which a mixin of it casts to this accessor");
                n++;
            }
        }
        return n;
    }

    /** An interface mixin whose methods are all accessors or invokers. */
    static boolean accessorOnly(ClassNode c) {
        if ((c.access & Opcodes.ACC_INTERFACE) == 0 || mixin(c) == null || c.methods.isEmpty()) return false;
        for (MethodNode m : c.methods) if (find(m, ACCESSOR) == null && find(m, INVOKER) == null) return false;
        return true;
    }

    /** The types the class casts its own instance to ({@code ALOAD 0} then {@code CHECKCAST}, labels and frames between). */
    static Set<String> castsOfThis(ClassNode c) {
        Set<String> out = new LinkedHashSet<>();
        for (MethodNode m : c.methods) {
            if ((m.access & Opcodes.ACC_STATIC) != 0) continue;
            for (AbstractInsnNode in : m.instructions) {
                if (!(in instanceof VarInsnNode v) || v.getOpcode() != Opcodes.ALOAD || v.var != 0) continue;
                AbstractInsnNode next = in.getNext();
                while (next != null && next.getOpcode() < 0) next = next.getNext();
                // (Accessor) (Object) this compiles to one checkcast, or a checkcast to Object first
                if (next instanceof TypeInsnNode t && t.getOpcode() == Opcodes.CHECKCAST && t.desc.equals("java/lang/Object")) {
                    next = next.getNext();
                    while (next != null && next.getOpcode() < 0) next = next.getNext();
                }
                if (next instanceof TypeInsnNode t && t.getOpcode() == Opcodes.CHECKCAST) out.add(t.desc);
            }
        }
        return out;
    }

    /** The first member the accessor reaches that {@code kept} lacks, or null. */
    static String missing(ClassNode acc, Set<String> kept) {
        for (MethodNode m : acc.methods) {
            AnnotationNode a = find(m, ACCESSOR);
            if (a != null) {
                String name = value(a);
                if (name == null || name.isEmpty()) name = fieldName(m.name);
                Type[] args = Type.getArgumentTypes(m.desc);
                Type field = args.length == 0 ? Type.getReturnType(m.desc) : args[0];
                if ((m.access & Opcodes.ACC_STATIC) != 0 || name == null || !kept.contains(name + ":" + field.getDescriptor())) return "field " + name + ":" + field.getDescriptor();
                continue;
            }
            AnnotationNode inv = find(m, INVOKER);
            String name = inv == null ? null : value(inv);
            if (name == null || name.isEmpty()) name = invokedName(m.name);
            if ((m.access & Opcodes.ACC_STATIC) != 0 || name == null || !kept.contains(name + m.desc)) return "method " + name + m.desc;
        }
        return null;
    }

    private static String fieldName(String method) {
        for (String p : new String[] {"get", "set", "is"}) {
            if (method.startsWith(p) && method.length() > p.length()) return Character.toLowerCase(method.charAt(p.length())) + method.substring(p.length() + 1);
        }
        return null;
    }

    private static String invokedName(String method) {
        for (String p : new String[] {"call", "invoke"}) {
            if (method.startsWith(p) && method.length() > p.length()) return Character.toLowerCase(method.charAt(p.length())) + method.substring(p.length() + 1);
        }
        return null;
    }

    private static void addTarget(ClassNode acc, String standIn) {
        AnnotationNode mixin = mixin(acc);
        if (mixin.values == null) mixin.values = new ArrayList<>();
        for (int i = 0; i + 1 < mixin.values.size(); i += 2) {
            if ("value".equals(mixin.values.get(i)) && mixin.values.get(i + 1) instanceof List<?> l) {
                List<Object> out = new ArrayList<>(l);
                out.add(Type.getObjectType(standIn));
                mixin.values.set(i + 1, out);
                return;
            }
        }
        mixin.values.add("value");
        mixin.values.add(new ArrayList<>(List.of(Type.getObjectType(standIn))));
    }

    private static AnnotationNode mixin(ClassNode c) {
        for (List<AnnotationNode> list : java.util.Arrays.asList(c.invisibleAnnotations, c.visibleAnnotations)) {
            if (list != null) for (AnnotationNode a : list) if (MIXIN.equals(a.desc)) return a;
        }
        return null;
    }

    private static AnnotationNode find(MethodNode m, String desc) {
        for (List<AnnotationNode> list : java.util.Arrays.asList(m.visibleAnnotations, m.invisibleAnnotations)) {
            if (list != null) for (AnnotationNode a : list) if (desc.equals(a.desc)) return a;
        }
        return null;
    }

    private static String value(AnnotationNode a) {
        for (int i = 0; a.values != null && i + 1 < a.values.size(); i += 2) {
            if ("value".equals(a.values.get(i))) {
                Object v = a.values.get(i + 1);
                if (v instanceof List<?> l) return l.isEmpty() ? null : String.valueOf(l.get(0));
                return String.valueOf(v);
            }
        }
        return null;
    }
}
