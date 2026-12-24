package org.kylepitcock.legacyconnector.loader.transform.mixin1201;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import org.kylepitcock.legacyconnector.loader.transform.McMembers1201;
import org.objectweb.asm.Handle;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * The {@code @Shadow} members of an {@link InjectorCopy} become plain references to the class that declares them. Mixin looks a shadow up in the
 * target class itself only, so a shadow of {@code Player.awardStat} fails in a copy that targets {@code ServerPlayer}; a call of
 * {@code Player.awardStat} on the copy's {@code this} means the same thing there, because the new targets extend the class the mixin was written for.
 * A member the 1.21.1 index does not show (or shows as private or package-private), a final field the handler writes, or one referenced from a method
 * handle is not rewritten: the copy is not used then.
 */
public final class ShadowsToSuper {
    private ShadowsToSuper() {
    }

    /** Rewrites the copy's shadows to members of {@code from} or its supertypes ({@code supers}: direct supertypes); null when done, else why not. */
    public static String rewrite(ClassNode copy, String from, Function<String, List<String>> supers) {
        return rewrite(copy, from, List.of(), supers);
    }

    /**
     * As {@link #rewrite(ClassNode, String, Function)}; a shadow that every one of the copy's new targets {@code to} declares itself (same name and
     * descriptor, at any access: Mixin finds a private member of its own target) stays a shadow (a method that moved to an unrelated class that holds
     * the same state, Forge 1.19.2 {@code Screen.tooltipStack} as 1.21.1 {@code GuiGraphics.tooltipStack}). A final field the copy writes does not.
     */
    public static String rewrite(ClassNode copy, String from, List<String> to, Function<String, List<String>> supers) {
        Map<String, String> methods = new HashMap<>();
        Map<String, String> fields = new HashMap<>();
        Set<MethodNode> shadowMethods = new HashSet<>();
        Set<FieldNode> shadowFields = new HashSet<>();
        Map<String, String> realNames = new HashMap<>();
        for (MethodNode m : copy.methods) {
            AnnotationNode s = shadow(m.visibleAnnotations, m.invisibleAnnotations);
            if (s == null) continue;
            String real = realName(m.name, s);
            if (declaredByAll(to, real + m.desc, true)) continue;
            String owner = declaring(from, real + m.desc, true, supers);
            if (owner == null) return "its shadow " + real + m.desc + " is not a public or protected member of " + from + " or its supertypes in 1.21.1";
            methods.put(m.name + m.desc, owner);
            realNames.put(m.name + m.desc, real);
            shadowMethods.add(m);
        }
        for (FieldNode f : copy.fields) {
            AnnotationNode s = shadow(f.visibleAnnotations, f.invisibleAnnotations);
            if (s == null) continue;
            String real = realName(f.name, s);
            if (declaredByAll(to, real + ":" + f.desc, false) && !(finalIn(to, real + ":" + f.desc) && writes(copy, f.name))) continue;
            String owner = declaring(from, real + ":" + f.desc, false, supers);
            if (owner == null) return "its shadow field " + real + " is not a public or protected field of " + from + " or its supertypes in 1.21.1";
            boolean finalField = (f.access & Opcodes.ACC_FINAL) != 0 || InjectorCopy.has(f.invisibleAnnotations, "Lorg/spongepowered/asm/mixin/Final;")
                    || InjectorCopy.has(f.visibleAnnotations, "Lorg/spongepowered/asm/mixin/Final;");
            fields.put(f.name, owner + (finalField ? "#final" : ""));
            realNames.put(f.name, real);
            shadowFields.add(f);
        }
        if (methods.isEmpty() && fields.isEmpty()) return dangling(copy);
        for (MethodNode m : copy.methods) {
            if (shadowMethods.contains(m)) continue;
            for (AbstractInsnNode in : m.instructions) {
                if (in instanceof FieldInsnNode f && f.owner.equals(copy.name) && fields.containsKey(f.name)) {
                    String owner = fields.get(f.name);
                    if (owner.endsWith("#final") && (f.getOpcode() == Opcodes.PUTFIELD || f.getOpcode() == Opcodes.PUTSTATIC))
                        return "it writes the final field " + realNames.get(f.name);
                }
                if (in instanceof InvokeDynamicInsnNode d) {
                    for (Object arg : d.bsmArgs) {
                        if (arg instanceof Handle h && h.getOwner().equals(copy.name) && (methods.containsKey(h.getName() + h.getDesc()) || fields.containsKey(h.getName())))
                            return "a method handle names its shadow " + h.getName();
                    }
                }
            }
        }
        for (MethodNode m : copy.methods) {
            if (shadowMethods.contains(m)) continue;
            for (AbstractInsnNode in : m.instructions) {
                if (in instanceof MethodInsnNode c && c.owner.equals(copy.name) && methods.containsKey(c.name + c.desc)) {
                    String key = c.name + c.desc;
                    c.owner = methods.get(key);
                    c.name = realNames.get(key);
                    c.itf = false;
                }
                if (in instanceof FieldInsnNode f && f.owner.equals(copy.name) && fields.containsKey(f.name)) {
                    String owner = fields.get(f.name);
                    String name = realNames.get(f.name);
                    f.owner = owner.endsWith("#final") ? owner.substring(0, owner.length() - 6) : owner;
                    f.name = name;
                }
            }
        }
        copy.methods.removeAll(shadowMethods);
        copy.fields.removeAll(shadowFields);
        return dangling(copy);
    }

    /** A member of the copy that its code uses but it does not declare (a shadow the translation removed as unresolvable), or null. */
    private static String dangling(ClassNode copy) {
        Set<String> declared = new HashSet<>();
        for (MethodNode m : copy.methods) declared.add(m.name + m.desc);
        for (FieldNode f : copy.fields) declared.add(f.name);
        for (MethodNode m : copy.methods) {
            for (AbstractInsnNode in : m.instructions) {
                if (in instanceof MethodInsnNode c && c.owner.equals(copy.name) && !declared.contains(c.name + c.desc)) return "it calls " + c.name + c.desc + ", which 1.21.1 does not have";
                if (in instanceof FieldInsnNode f && f.owner.equals(copy.name) && !declared.contains(f.name)) return "it uses the field " + f.name + ", which 1.21.1 does not have";
            }
        }
        return null;
    }

    private static AnnotationNode shadow(List<AnnotationNode> visible, List<AnnotationNode> invisible) {
        AnnotationNode a = InjectorCopy.find(invisible, InjectorCopy.SHADOW);
        return a != null ? a : InjectorCopy.find(visible, InjectorCopy.SHADOW);
    }

    /** The shadowed member's name: the declared name without the shadow prefix ({@code shadow$} unless the annotation names another). */
    private static String realName(String name, AnnotationNode shadow) {
        Object p = InjectorCopy.value(shadow, "prefix");
        String prefix = p instanceof String s ? s : "shadow$";
        return name.startsWith(prefix) ? name.substring(prefix.length()) : name;
    }

    /** Whether every class of {@code to} (at least one) declares the member itself. */
    private static boolean declaredByAll(List<String> to, String member, boolean method) {
        if (to.isEmpty()) return false;
        for (String t : to) {
            McMembers1201.Members m = McMembers1201.get(t);
            if (m == null || !(method ? m.methods() : m.fields()).contains(member)) return false;
        }
        return true;
    }

    /** Whether some class of {@code to} declares the field final. */
    private static boolean finalIn(List<String> to, String field) {
        for (String t : to) {
            McMembers1201.Members hidden = McMembers1201.hidden(t);
            if (hidden != null && hidden.fields().contains(field + "#f")) return true;
            if (McMembers1201.publicFinalFields(t).contains(field)) return true;
        }
        return false;
    }

    private static boolean writes(ClassNode copy, String field) {
        for (MethodNode m : copy.methods) for (AbstractInsnNode in : m.instructions) {
            if (in instanceof FieldInsnNode f && f.owner.equals(copy.name) && f.name.equals(field) && (f.getOpcode() == Opcodes.PUTFIELD || f.getOpcode() == Opcodes.PUTSTATIC)) return true;
        }
        return false;
    }

    /** The class among {@code from} and its supertypes that declares the member, when a subclass may use it; null otherwise. */
    private static String declaring(String from, String member, boolean method, Function<String, List<String>> supers) {
        Deque<String> work = new ArrayDeque<>(List.of(from));
        Set<String> seen = new HashSet<>();
        while (!work.isEmpty()) {
            String c = work.poll();
            if (!seen.add(c)) continue;
            McMembers1201.Members m = McMembers1201.get(c);
            if (m != null && (method ? m.methods() : m.fields()).contains(member)) {
                McMembers1201.Members hidden = McMembers1201.hidden(c);
                if (hidden != null && (method ? hidden.methods().contains(member) : hidden.fields().contains(member) || hidden.fields().contains(member + "#f"))) return null;
                return c;
            }
            List<String> up = supers.apply(c);
            if (up != null && !up.isEmpty()) work.add(up.get(0));
        }
        return null;
    }
}
