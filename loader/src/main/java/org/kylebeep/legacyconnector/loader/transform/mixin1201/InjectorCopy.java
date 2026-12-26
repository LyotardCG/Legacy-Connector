package org.kylebeep.legacyconnector.loader.transform.mixin1201;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.function.BiFunction;
import org.objectweb.asm.Handle;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * A copy of a mixin class that holds only some of its injectors, and the methods they reach, for other target classes: the injectors 1.21.1 runs elsewhere
 * than 1.20.1 did while the rest of the class stays on its own target ({@code MobEffect.applyEffectTick} ticked in six overrides, a method that moved to
 * a subclass). The copy keeps the {@code @Shadow} members the handlers reach (made into plain references on a superclass of the new targets by
 * {@link ShadowsToSuper}); it is not made when they reach an accessor, invoker, overwrite, a field of the mixin itself or a super call, which would not
 * mean the same in the copy. When the new targets extend the old one, an instance field of the mixin is the same field there ({@link #shareFields}).
 */
public final class InjectorCopy {
    static final String MIXIN = "Lorg/spongepowered/asm/mixin/Mixin;";
    private static final String UNIQUE = "Lorg/spongepowered/asm/mixin/Unique;";
    static final String SHADOW = "Lorg/spongepowered/asm/mixin/Shadow;";

    private InjectorCopy() {
    }

    /** What the copy could not take, or null when it was made. */
    public record Result(ClassNode copy, String refused) {
    }

    /** Prefix of a mixin's own field that a split-off copy reads on the original's target ({@link #shareFields}). */
    public static final String SHARED = "lc$shared$";

    /** Whether a copy for subclasses of the mixin's target may share the field: a private one, which only the mixin's own code names. */
    private static boolean shareable(ClassNode node, String name) {
        for (FieldNode f : node.fields) {
            if (f.name.equals(name)) return (f.access & Opcodes.ACC_PRIVATE) != 0 && (f.access & (Opcodes.ACC_STATIC | Opcodes.ACC_FINAL)) == 0;
        }
        return false;
    }

    /**
     * The mixin's own fields the copy's handlers use live in the class the original mixin is merged into ({@code owner}, a superclass of the copy's
     * targets): the copy names them there, and the original's become public under a name of their own (Mixin may rename a {@code @Unique} field that
     * meets another one, which the copy would not learn).
     */
    public static int shareFields(ClassNode original, ClassNode copy, String owner) {
        Set<String> shared = new HashSet<>();
        for (Iterator<FieldNode> it = copy.fields.iterator(); it.hasNext(); ) {
            FieldNode f = it.next();
            if (has(f.visibleAnnotations, SHADOW) || has(f.invisibleAnnotations, SHADOW)) continue;
            it.remove();
            shared.add(f.name);
        }
        if (shared.isEmpty()) return 0;
        String prefix = SHARED + original.name.replace('/', '_') + "$";
        for (ClassNode node : List.of(original, copy)) {
            for (MethodNode m : node.methods) {
                for (AbstractInsnNode in : m.instructions) {
                    if (!(in instanceof FieldInsnNode f) || !f.owner.equals(node.name) || !shared.contains(f.name)) continue;
                    f.name = prefix + f.name;
                    if (node == copy) f.owner = owner;
                }
            }
        }
        for (FieldNode f : original.fields) {
            if (!shared.contains(f.name)) continue;
            f.name = prefix + f.name;
            f.access = f.access & ~Opcodes.ACC_PRIVATE | Opcodes.ACC_PUBLIC;
            for (List<AnnotationNode> l : Arrays.asList(f.visibleAnnotations, f.invisibleAnnotations)) if (l != null) l.removeIf(a -> a.desc.equals(UNIQUE));
        }
        return shared.size();
    }

    /**
     * The copy of {@code node} named {@code name}: an injector keeps the selectors {@code selectors} answers for it and its handler (null or empty: the
     * injector is not copied; it is handed the copy's annotation, so it must judge by content), and the class targets {@code targets} (internal names).
     * The original is not changed.
     */
    public static Result copy(ClassNode node, String name, BiFunction<MethodNode, AnnotationNode, List<String>> selectors, List<String> targets) {
        return copy(node, name, selectors, targets, false);
    }

    /** {@code share}: the copy's targets will extend the mixin's, so handlers may use its own fields; the caller then calls {@link #shareFields}. */
    public static Result copy(ClassNode node, String name, BiFunction<MethodNode, AnnotationNode, List<String>> selectors, List<String> targets, boolean share) {
        ClassNode copy = new ClassNode();
        node.accept(copy);
        copy.name = name;
        Set<String> roots = new HashSet<>();
        for (MethodNode m : copy.methods) {
            for (List<AnnotationNode> list : Arrays.asList(m.visibleAnnotations, m.invisibleAnnotations)) {
                if (list == null) continue;
                for (Iterator<AnnotationNode> it = list.iterator(); it.hasNext(); ) {
                    AnnotationNode a = it.next();
                    if (!isInjector(a)) continue;
                    List<String> kept = selectors.apply(m, a);
                    if (kept == null || kept.isEmpty()) {
                        it.remove();
                        continue;
                    }
                    set(a, "method", new ArrayList<Object>(kept));
                    roots.add(m.name + m.desc);
                }
            }
        }
        if (roots.isEmpty()) return new Result(null, "no injector to copy");
        Set<String> shadowFields = new HashSet<>();
        for (FieldNode f : copy.fields) if (has(f.visibleAnnotations, SHADOW) || has(f.invisibleAnnotations, SHADOW)) shadowFields.add(f.name);
        // what the handlers reach of the mixin class itself
        Set<String> reached = new HashSet<>(roots);
        Set<String> fieldsReached = new HashSet<>();
        Deque<String> work = new ArrayDeque<>(roots);
        while (!work.isEmpty()) {
            MethodNode m = method(copy, work.pop());
            if (m == null) continue;
            String member = memberAnnotation(m);
            if (member != null) return new Result(null, "uses the " + member + " " + m.name);
            for (AbstractInsnNode in : m.instructions) {
                if (in instanceof FieldInsnNode f && f.owner.equals(node.name)) {
                    if (!shadowFields.contains(f.name) && !(share && shareable(node, f.name))) return new Result(null, "uses the mixin's own field " + f.name);
                    fieldsReached.add(f.name);
                }
                if (in instanceof MethodInsnNode c) {
                    if (c.getOpcode() == Opcodes.INVOKESPECIAL && !c.name.equals("<init>") && !c.owner.equals(node.name)) return new Result(null, "makes the super call " + c.owner + "." + c.name);
                    if (c.owner.equals(node.name) && reached.add(c.name + c.desc)) work.push(c.name + c.desc);
                }
                if (in instanceof InvokeDynamicInsnNode d) {
                    for (Object arg : d.bsmArgs) {
                        if (arg instanceof Handle h && h.getOwner().equals(node.name) && reached.add(h.getName() + h.getDesc())) work.push(h.getName() + h.getDesc());
                    }
                }
            }
        }
        // only the handlers, what they call and the shadows they use: no constructor or initializer (Mixin would merge their field writes into the targets)
        copy.methods.removeIf(m -> !reached.contains(m.name + m.desc));
        copy.fields.removeIf(f -> !fieldsReached.contains(f.name));
        for (MethodNode m : copy.methods) {
            for (AbstractInsnNode in : m.instructions) {
                if (in instanceof MethodInsnNode c && c.owner.equals(node.name)) c.owner = name;
                if (in instanceof FieldInsnNode f && f.owner.equals(node.name)) f.owner = name;
                if (in instanceof org.objectweb.asm.tree.TypeInsnNode ti && ti.desc.equals(node.name)) ti.desc = name;
                if (in instanceof org.objectweb.asm.tree.FrameNode fr) {
                    renameIn(fr.local, node.name, name);
                    renameIn(fr.stack, node.name, name);
                }
                if (in instanceof org.objectweb.asm.tree.LdcInsnNode l && l.cst instanceof Type t && t.getSort() == Type.OBJECT && t.getInternalName().equals(node.name))
                    l.cst = Type.getObjectType(name);
                if (in instanceof InvokeDynamicInsnNode d) {
                    for (int i = 0; i < d.bsmArgs.length; i++) {
                        if (d.bsmArgs[i] instanceof Handle h && h.getOwner().equals(node.name))
                            d.bsmArgs[i] = new Handle(h.getTag(), name, h.getName(), h.getDesc(), h.isInterface());
                    }
                }
            }
        }
        // the local variable table types this (and any other local of the mixin's own type) as the original class: Mixin resolves those types in the
        // target's hierarchy, where only the copy is ("unable to find corresponding type ... in hierarchy of" the new target)
        String oldDesc = "L" + node.name + ";";
        for (MethodNode m : copy.methods) {
            if (m.localVariables == null) continue;
            for (org.objectweb.asm.tree.LocalVariableNode v : m.localVariables) {
                if (v.desc.equals(oldDesc)) v.desc = "L" + name + ";";
                if (v.signature != null && v.signature.contains(oldDesc)) v.signature = v.signature.replace(oldDesc, "L" + name + ";");
            }
        }
        copy.interfaces.clear();
        copy.innerClasses.clear();
        copy.outerClass = null;
        copy.outerMethod = null;
        copy.outerMethodDesc = null;
        copy.nestHostClass = null;
        copy.nestMembers = null;
        copy.permittedSubclasses = null;
        AnnotationNode mixin = mixinAnnotation(copy);
        remove(mixin, "targets");
        List<Object> types = new ArrayList<>();
        for (String o : targets) types.add(Type.getObjectType(o));
        set(mixin, "value", types);
        return new Result(copy, null);
    }

    /** The mixin's targets (class values and string targets, internal names). */
    public static List<String> targets(ClassNode node) {
        List<String> out = new ArrayList<>();
        AnnotationNode mixin = mixinAnnotation(node);
        for (int i = 0; mixin != null && mixin.values != null && i + 1 < mixin.values.size(); i += 2) {
            if (!(mixin.values.get(i + 1) instanceof List<?> list)) continue;
            if (!mixin.values.get(i).equals("value") && !mixin.values.get(i).equals("targets")) continue;
            for (Object o : list) out.add(o instanceof Type t ? t.getInternalName() : String.valueOf(o).replace('.', '/'));
        }
        return out;
    }

    static AnnotationNode mixinAnnotation(ClassNode node) {
        for (List<AnnotationNode> list : Arrays.asList(node.invisibleAnnotations, node.visibleAnnotations)) {
            if (list == null) continue;
            for (AnnotationNode a : list) if (a.desc.equals(MIXIN)) return a;
        }
        return null;
    }

    /** An injector annotation of Mixin or MixinExtras (not {@code @At} or {@code @Slice}). */
    public static boolean isInjector(AnnotationNode a) {
        return a.desc.startsWith("Lorg/spongepowered/asm/mixin/injection/") && !a.desc.endsWith("/At;") && !a.desc.endsWith("/Slice;")
                && !a.desc.endsWith("/Desc;") && !a.desc.endsWith("/Coerce;") && !a.desc.endsWith("/Constant;")
                || a.desc.startsWith("Lcom/llamalad7/mixinextras/injector/");
    }

    /** The injector's selectors. */
    public static List<String> selectors(AnnotationNode a) {
        Object v = value(a, "method");
        List<String> out = new ArrayList<>();
        if (v instanceof List<?> list) for (Object o : list) out.add(String.valueOf(o));
        return out;
    }

    /** An accessor, invoker or overwrite: a member that the class it was written for must declare. */
    private static String memberAnnotation(MethodNode m) {
        for (List<AnnotationNode> list : Arrays.asList(m.visibleAnnotations, m.invisibleAnnotations)) {
            if (list == null) continue;
            for (AnnotationNode a : list) {
                if (a.desc.equals("Lorg/spongepowered/asm/mixin/Overwrite;")) return "overwrite";
                if (a.desc.equals("Lorg/spongepowered/asm/mixin/gen/Accessor;")) return "accessor";
                if (a.desc.equals("Lorg/spongepowered/asm/mixin/gen/Invoker;")) return "invoker";
            }
        }
        return null;
    }

    static boolean has(List<AnnotationNode> list, String desc) {
        if (list != null) for (AnnotationNode a : list) if (a.desc.equals(desc)) return true;
        return false;
    }

    static AnnotationNode find(List<AnnotationNode> list, String desc) {
        if (list != null) for (AnnotationNode a : list) if (a.desc.equals(desc)) return a;
        return null;
    }

    private static MethodNode method(ClassNode node, String nameDesc) {
        for (MethodNode m : node.methods) if ((m.name + m.desc).equals(nameDesc)) return m;
        return null;
    }

    static Object value(AnnotationNode a, String key) {
        for (int i = 0; a.values != null && i + 1 < a.values.size(); i += 2) if (key.equals(a.values.get(i))) return a.values.get(i + 1);
        return null;
    }

    static void remove(AnnotationNode a, String key) {
        for (int i = 0; a.values != null && i + 1 < a.values.size(); i += 2) {
            if (key.equals(a.values.get(i))) {
                a.values.remove(i + 1);
                a.values.remove(i);
                return;
            }
        }
    }

    static void set(AnnotationNode a, String key, Object value) {
        if (a.values == null) a.values = new ArrayList<>();
        for (int i = 0; i + 1 < a.values.size(); i += 2) {
            if (key.equals(a.values.get(i))) {
                a.values.set(i + 1, value);
                return;
            }
        }
        a.values.add(key);
        a.values.add(value);
    }

    private static void renameIn(java.util.List<Object> types, String from, String to) {
        if (types == null) return;
        for (int i = 0; i < types.size(); i++) if (from.equals(types.get(i))) types.set(i, to);
    }
}
