package org.kylepitcock.legacyconnector.loader.transform;

import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.MethodNode;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * A mixin into a 1.20.1 class that the layer hosts with one of its own stand-ins (mc-classes.tsv: {@code Checkbox} is {@code LegacyCheckbox}, {@code BowlFoodItem}
 * is {@code LegacyBowlFoodItem}). For a class stand-in every object of the legacy class is an object of the stand-in, and the stand-in keeps the old class's
 * members, so the mixin applies to the stand-in as written when every member it reaches is declared there: shadows, accessors, invokers, overwrites and the
 * methods its injectors select. The stand-ins that qualify, and their declared members, are listed in {@code forward/1.20.1/stand-in-mixin-targets.tsv}
 * (kept equal to the classes by {@code StandInMixinTargets1201Test}); a mixin that reaches a member the stand-in lacks is still dropped, with that member as
 * the reason. Stand-ins of static helpers or interfaces (book access) are not listed when 1.21.1 does their work elsewhere: a mixin there would only change
 * the mods' own calls. The potion utilities are listed: their put-back tooltip method takes the potion items' tooltips when a mixin hooks it.
 */
final class StandInTargets1201 {
    private StandInTargets1201() {}

    static final String RESOURCE = "/legacyconnector/forward/1.20.1/stand-in-mixin-targets.tsv";
    private static final String SHADOW = "Lorg/spongepowered/asm/mixin/Shadow;";
    private static final String OVERWRITE = "Lorg/spongepowered/asm/mixin/Overwrite;";
    private static final String ACCESSOR = "Lorg/spongepowered/asm/mixin/gen/Accessor;";
    private static final String INVOKER = "Lorg/spongepowered/asm/mixin/gen/Invoker;";
    private static volatile Map<String, Set<String>> rows;

    /** Stand-in class to its declared members: methods as {@code name(desc)ret}, fields as {@code name:desc}. */
    static Map<String, Set<String>> rows() {
        Map<String, Set<String>> r = rows;
        if (r != null) return r;
        r = new HashMap<>();
        try (InputStream in = StandInTargets1201.class.getResourceAsStream(RESOURCE)) {
            if (in != null) {
                BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
                for (String line; (line = reader.readLine()) != null; ) {
                    if (line.isBlank() || line.startsWith("#")) continue;
                    String[] c = line.split("\t");
                    if (c.length >= 2) r.computeIfAbsent(c[0], k -> new HashSet<>()).add(c[1]);
                }
            }
        } catch (IOException e) {
            // no rows: every stand-in target stays missing
        }
        return rows = r;
    }

    static boolean listed(String target) {
        return rows().containsKey(target);
    }

    /**
     * Whether the mixin, whose only target is the listed stand-in {@code target}, can apply to it: null when it can, else the first member it reaches that
     * the stand-in does not declare.
     */
    static String unmet(ClassNode node, String target, Mc1201Hierarchy h) {
        Set<String> members = rows().get(target);
        if (members == null) return "no stand-in rows";
        // a class mixin extends a class above its target (to call super methods); Mixin refuses one whose parent is not above the stand-in
        if ((node.access & org.objectweb.asm.Opcodes.ACC_INTERFACE) == 0 && node.superName != null && !node.superName.equals("java/lang/Object")
                && !above(target, node.superName, h)) return "super class " + node.superName;
        for (FieldNode f : node.fields) {
            // an enum's compiler-made $VALUES is not a declared member, but an enum that declares values() has it (the enum-extension idiom shadows it)
            if (has(f.visibleAnnotations, f.invisibleAnnotations, SHADOW) && !members.contains(f.name + ":" + f.desc)
                    && !(f.name.equals("$VALUES") && f.desc.equals("[L" + target + ";") && members.contains("values()[L" + target + ";"))) return "@Shadow " + f.name + ":" + f.desc;
        }
        for (MethodNode m : node.methods) {
            if ((has(m.visibleAnnotations, m.invisibleAnnotations, SHADOW) || has(m.visibleAnnotations, m.invisibleAnnotations, OVERWRITE))
                    && !members.contains(m.name + m.desc)) return "method " + m.name + m.desc;
            AnnotationNode acc = find(m, ACCESSOR);
            if (acc != null) {
                Type[] args = Type.getArgumentTypes(m.desc);
                String desc = args.length == 0 ? Type.getReturnType(m.desc).getDescriptor() : args[args.length - 1].getDescriptor();
                if (!anyMember(members, names(value(acc), m.name, "get", "set", "is"), ":" + desc)) return "accessor " + m.name + m.desc;
            }
            AnnotationNode inv = find(m, INVOKER);
            // a constructor invoker answers the constructed object: its parameters name the constructor (the enum-extension idiom)
            String invokerDesc = inv != null && "<init>".equals(value(inv)) ? Type.getMethodDescriptor(Type.VOID_TYPE, Type.getArgumentTypes(m.desc)) : m.desc;
            if (inv != null && !anyMember(members, names(value(inv), m.name, "call", "invoke"), invokerDesc)) return "invoker " + m.name + m.desc;
            for (List<AnnotationNode> list : java.util.Arrays.asList(m.visibleAnnotations, m.invisibleAnnotations)) {
                if (list == null) continue;
                for (AnnotationNode a : list) {
                    List<String> selectors = selectors(a);
                    for (String s : selectors) if (!selects(members, s)) return "injector target " + s;
                }
            }
        }
        return null;
    }

    /** Whether {@code wanted} is on the super class chain of the stand-in (its parent from {@link Mc1201Hierarchy#standInSuper}, then the 1.21.1 classes). */
    private static boolean above(String standIn, String wanted, Mc1201Hierarchy h) {
        Set<String> seen = new HashSet<>();
        String c = Mc1201Hierarchy.standInSuper(standIn);
        while (c != null && seen.add(c)) {
            if (c.equals(wanted)) return true;
            String next = Mc1201Hierarchy.standInSuper(c);
            if (next == null && h != null) {
                List<String> supers = h.supers(c);
                next = supers.isEmpty() ? null : supers.get(0);
            }
            c = next;
        }
        return false;
    }

    /** The method selectors of an injector annotation ({@code method = {...}}), empty for any other annotation. */
    private static List<String> selectors(AnnotationNode a) {
        List<String> out = new ArrayList<>();
        if (a.values == null) return out;
        for (int i = 0; i + 1 < a.values.size(); i += 2) {
            if (!"method".equals(a.values.get(i))) continue;
            Object v = a.values.get(i + 1);
            if (v instanceof String s) out.add(s);
            else if (v instanceof List<?> l) for (Object o : l) if (o instanceof String s) out.add(s);
        }
        return out;
    }

    /** Whether a selector ({@code name}, {@code name*}, {@code name(desc)ret}, {@code Lowner;name(desc)ret}) names a method the stand-in declares. */
    static boolean selects(Set<String> members, String selector) {
        String s = selector;
        if (s.startsWith("L") && s.indexOf(';') > 0) s = s.substring(s.indexOf(';') + 1);
        boolean wildcard = s.endsWith("*");
        if (wildcard) s = s.substring(0, s.length() - 1);
        int paren = s.indexOf('(');
        String name = paren < 0 ? s : s.substring(0, paren);
        String desc = paren < 0 ? null : s.substring(paren);
        for (String m : members) {
            int p = m.indexOf('(');
            if (p < 0) continue;
            if (!m.substring(0, p).equals(name)) continue;
            if (desc == null || m.substring(p).equals(desc) || wildcard && m.substring(p).startsWith(desc)) return true;
        }
        return false;
    }

    /** The member names an accessor or invoker may mean: its explicit value, else its own name without the prefix (Mixin tries both spellings of the first letter). */
    private static List<String> names(String value, String method, String... prefixes) {
        if (value != null && !value.isEmpty()) return List.of(value);
        for (String p : prefixes) {
            if (method.length() > p.length() && method.startsWith(p) && Character.isUpperCase(method.charAt(p.length()))) {
                String rest = method.substring(p.length());
                return List.of(Character.toLowerCase(rest.charAt(0)) + rest.substring(1), rest);
            }
        }
        return List.of(method);
    }

    private static boolean anyMember(Set<String> members, List<String> names, String suffix) {
        for (String n : names) if (members.contains(n + suffix)) return true;
        return false;
    }

    private static String value(AnnotationNode a) {
        if (a.values == null) return null;
        for (int i = 0; i + 1 < a.values.size(); i += 2) if ("value".equals(a.values.get(i)) && a.values.get(i + 1) instanceof String v) return v;
        return null;
    }

    private static AnnotationNode find(MethodNode m, String desc) {
        for (List<AnnotationNode> list : java.util.Arrays.asList(m.visibleAnnotations, m.invisibleAnnotations)) {
            if (list != null) for (AnnotationNode a : list) if (a.desc.equals(desc)) return a;
        }
        return null;
    }

    private static boolean has(List<AnnotationNode> visible, List<AnnotationNode> invisible, String desc) {
        if (visible != null) for (AnnotationNode a : visible) if (a.desc.equals(desc)) return true;
        if (invisible != null) for (AnnotationNode a : invisible) if (a.desc.equals(desc)) return true;
        return false;
    }
}
