package org.kylepitcock.legacyconnector.loader.transform;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.FrameNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;
import org.objectweb.asm.tree.ClassNode;

/**
 * A "duck" mixin onto a class that mixins cannot reach: a mod's class mixin that adds its own interface to a Minecraft class, where that class is now a
 * library class loaded outside the transformable layer. Minecraft 1.18's {@code com.mojang.math.Matrix4f}/{@code Matrix3f} are JOML's classes in
 * 1.21.1 (Flywheel's {@code Matrix4fMixin implements MatrixWrite}, which writes a matrix to a GPU buffer): the mixin is never applied, the
 * object never implements the interface, and the mod's {@code ((MatrixWrite) matrix).flywheel$writeUnsafe(ptr)} threw a ClassCastException.
 * <p>
 * The interface methods the mixin implements are copied into static methods of the interface taking the target ({@code lc$duck$name}; not of the
 * mixin class, which Mixin refuses to load as a plain class), the
 * shadow field reads in them answered by the stage tables' {@code $get$} rows (JOML keeps its fields transposed and not public:
 * {@code MathFacade1192.m4Get10}). The interface gains a static dispatcher per method (an object that implements it is called as before; an
 * instance of a target goes to the copy), every interface call of the jar goes to the dispatcher, and the casts to the interface are dropped (the
 * verifier treats an interface type as Object, so the value may stay where the code holds it).
 * A mixin is only rewritten when every member it reads from the target has a row (or is a public method), and every method it implements is
 * self-contained; otherwise it is left as it was.
 */
final class DuckMixins1201 {
    /** Library classes the game loads outside the transformable layer, which mixins cannot target. */
    static final List<String> UNTRANSFORMABLE = List.of("org/joml/");
    static final String PREFIX = "lc$duck$";
    private static final String MIXIN = "Lorg/spongepowered/asm/mixin/Mixin;";
    private static final String SHADOW = "Lorg/spongepowered/asm/mixin/Shadow;";

    private DuckMixins1201() {}

    /** One rewritten mixin: its class, its single target and the methods (name + descriptor) it now offers as static copies. */
    record Duck(String mixin, String target, Set<String> methods) {}

    static boolean untransformable(String internalName) {
        for (String p : UNTRANSFORMABLE) if (internalName.startsWith(p)) return true;
        return false;
    }

    /**
     * Rewrites the jar's duck mixins onto untransformable classes. {@code calls}: the stage tables' call rows by {@code owner.name+desc}
     * ({@code $get$field()T} rows answer shadow field reads). Returns the number of call sites and casts changed plus the methods copied.
     */
    static int apply(List<ClassNode> nodes, Map<String, Mc1201Tables.Call> calls, java.util.function.Consumer<ClassNode> changed) {
        Map<String, ClassNode> byName = new HashMap<>();
        for (ClassNode c : nodes) byName.put(c.name, c);
        // interface -> its ducks
        Map<String, List<Duck>> ducks = new LinkedHashMap<>();
        int n = 0;
        for (ClassNode c : nodes) {
            if ((c.access & Opcodes.ACC_INTERFACE) != 0 || c.interfaces == null || c.interfaces.isEmpty()) continue;
            List<String> targets = targets(c);
            if (targets.size() != 1 || !untransformable(targets.get(0))) continue;
            String target = targets.get(0);
            for (String itf : c.interfaces) {
                ClassNode in = byName.get(itf);
                if (in == null || (in.access & Opcodes.ACC_INTERFACE) == 0) continue;
                List<MethodNode> copies = new ArrayList<>();
                Set<String> offered = new HashSet<>();
                boolean ok = true;
                for (MethodNode im : in.methods) {
                    if ((im.access & Opcodes.ACC_ABSTRACT) == 0) continue;
                    MethodNode body = find(c, im.name, im.desc);
                    if (body == null || (body.access & (Opcodes.ACC_ABSTRACT | Opcodes.ACC_STATIC)) != 0) { ok = false; break; }
                    MethodNode copy = staticCopy(c, body, target, calls);
                    if (copy == null) { ok = false; break; }
                    copies.add(copy);
                    offered.add(im.name + im.desc);
                }
                if (!ok || copies.isEmpty()) continue;
                // on the interface: Mixin refuses to load a mixin class (or anything in a mixin package) as a plain class
                for (MethodNode copy : copies) if (find(in, copy.name, copy.desc) == null) in.methods.add(copy);
                changed.accept(in);
                ducks.computeIfAbsent(itf, k -> new ArrayList<>()).add(new Duck(c.name, target, offered));
                n += copies.size();
            }
        }
        if (ducks.isEmpty()) return 0;
        for (var e : ducks.entrySet()) {
            ClassNode in = byName.get(e.getKey());
            for (MethodNode im : new ArrayList<>(in.methods)) {
                if ((im.access & Opcodes.ACC_ABSTRACT) == 0) continue;
                String dd = dispatcherDesc(im.desc);
                if (find(in, PREFIX + im.name, dd) == null) in.methods.add(dispatcher(in.name, im, e.getValue()));
            }
            changed.accept(in);
        }
        for (ClassNode c : nodes) {
            for (MethodNode m : c.methods) {
                if (m.instructions == null || m.name.startsWith(PREFIX)) continue;
                for (AbstractInsnNode insn : m.instructions.toArray()) {
                    if (insn instanceof MethodInsnNode call && call.getOpcode() == Opcodes.INVOKEINTERFACE && ducks.containsKey(call.owner)
                            && declaredAbstract(byName.get(call.owner), call.name, call.desc)) {
                        m.instructions.set(insn, new MethodInsnNode(Opcodes.INVOKESTATIC, call.owner, PREFIX + call.name, dispatcherDesc(call.desc), true));
                        changed.accept(c);
                        n++;
                    } else if (insn instanceof TypeInsnNode t && t.getOpcode() == Opcodes.CHECKCAST && ducks.containsKey(t.desc)) {
                        m.instructions.remove(insn);
                        changed.accept(c);
                        n++;
                    }
                }
            }
        }
        return n;
    }

    private static boolean declaredAbstract(ClassNode itf, String name, String desc) {
        MethodNode m = itf == null ? null : find(itf, name, desc);
        return m != null && (m.access & Opcodes.ACC_ABSTRACT) != 0;
    }

    static String dispatcherDesc(String desc) {
        return "(Ljava/lang/Object;" + desc.substring(1);
    }

    /** The classes named by the mixin's {@code @Mixin} (value classes and target strings), or an empty list when it is not a mixin. */
    static List<String> targets(ClassNode c) {
        List<String> out = new ArrayList<>();
        for (List<AnnotationNode> list : java.util.Arrays.asList(c.invisibleAnnotations, c.visibleAnnotations)) {
            if (list == null) continue;
            for (AnnotationNode a : list) {
                if (!MIXIN.equals(a.desc) || a.values == null) continue;
                for (int i = 0; i + 1 < a.values.size(); i += 2) {
                    Object v = a.values.get(i + 1);
                    if (!(v instanceof List<?> l)) continue;
                    for (Object o : l) {
                        if (o instanceof Type t) out.add(t.getInternalName());
                        else if (o instanceof String s) out.add(s.replace('.', '/'));
                    }
                }
            }
        }
        return out;
    }

    private static MethodNode find(ClassNode c, String name, String desc) {
        for (MethodNode m : c.methods) if (m.name.equals(name) && m.desc.equals(desc)) return m;
        return null;
    }

    private static boolean shadowField(ClassNode c, String name, String desc) {
        if (c.fields == null) return false;
        for (FieldNode f : c.fields) {
            if (!f.name.equals(name) || !f.desc.equals(desc)) continue;
            for (List<AnnotationNode> list : java.util.Arrays.asList(f.invisibleAnnotations, f.visibleAnnotations)) {
                if (list != null) for (AnnotationNode a : list) if (SHADOW.equals(a.desc)) return true;
            }
            // a mixin field without annotations is the mixin's own: only an annotated shadow is the target's
            return false;
        }
        return false;
    }

    /**
     * {@code static R lc$duck$name(Target self, args)}: the body with {@code this} as the target. Shadow field reads go through the table's {@code $get$}
     * rows; calls on {@code this} of the mixin's own methods go to the target (shadowed public methods). Null when the body does what a static copy
     * cannot answer (writes a shadow field, reads a field of the mixin's own, calls a method of the mixin that is not on the target).
     */
    static MethodNode staticCopy(ClassNode mixin, MethodNode body, String target, Map<String, Mc1201Tables.Call> calls) {
        MethodNode copy = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC | Opcodes.ACC_SYNTHETIC, PREFIX + body.name,
                "(L" + target + ";" + body.desc.substring(1), null, body.exceptions == null ? null : body.exceptions.toArray(new String[0]));
        body.accept(copy);
        copy.access = Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC | Opcodes.ACC_SYNTHETIC;
        copy.name = PREFIX + body.name;
        copy.desc = "(L" + target + ";" + body.desc.substring(1);
        copy.invisibleAnnotations = null;
        copy.visibleAnnotations = null;
        copy.invisibleParameterAnnotations = null;
        copy.visibleParameterAnnotations = null;
        copy.localVariables = null;
        for (AbstractInsnNode insn : copy.instructions.toArray()) {
            if (insn instanceof FieldInsnNode f && f.owner.equals(mixin.name)) {
                if (f.getOpcode() != Opcodes.GETFIELD || !shadowField(mixin, f.name, f.desc)) return null;
                Mc1201Tables.Call rule = calls.get(target + ".$get$" + f.name + "()" + f.desc);
                if (rule == null || rule.helper().startsWith("=")) return null;
                String hd = rule.helperDesc() != null ? rule.helperDesc() : "(L" + target + ";)" + f.desc;
                copy.instructions.set(insn, new MethodInsnNode(Opcodes.INVOKESTATIC, rule.helper(), rule.helperName(), hd, false));
            } else if (insn instanceof MethodInsnNode call && call.owner.equals(mixin.name)) {
                // a shadowed method of the target, called on this
                if (call.getOpcode() == Opcodes.INVOKESTATIC) return null;
                MethodNode own = find(mixin, call.name, call.desc);
                if (own == null || (own.access & Opcodes.ACC_ABSTRACT) == 0) return null;
                copy.instructions.set(insn, new MethodInsnNode(Opcodes.INVOKEVIRTUAL, target, call.name, call.desc, false));
            } else if (insn instanceof FrameNode frame) {
                retype(frame.local, mixin.name, target);
                retype(frame.stack, mixin.name, target);
            } else if (insn instanceof TypeInsnNode t && t.desc.equals(mixin.name)) {
                return null;
            }
        }
        return copy;
    }

    private static void retype(List<Object> types, String from, String to) {
        if (types == null) return;
        for (int i = 0; i < types.size(); i++) if (from.equals(types.get(i))) types.set(i, to);
    }

    /**
     * {@code static R lc$duck$name(Object self, args)} on the interface: an object implementing the interface is called through it; an instance of a
     * duck's target goes to that duck's static copy; anything else is cast to the interface (the ClassCastException the mod's own cast gave).
     */
    static MethodNode dispatcher(String itf, MethodNode im, List<Duck> ducks) {
        String dd = dispatcherDesc(im.desc);
        MethodNode d = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC | Opcodes.ACC_SYNTHETIC, PREFIX + im.name, dd, null, null);
        Type[] args = Type.getArgumentTypes(im.desc);
        Type ret = Type.getReturnType(im.desc);
        List<Duck> routes = new ArrayList<>();
        routes.add(null); // the interface itself first
        for (Duck duck : ducks) if (duck.methods().contains(im.name + im.desc)) routes.add(duck);
        int slots = 1;
        for (Type a : args) slots += a.getSize();
        for (Duck route : routes) {
            String type = route == null ? itf : route.target();
            LabelNode next = new LabelNode();
            d.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
            d.instructions.add(new TypeInsnNode(Opcodes.INSTANCEOF, type));
            d.instructions.add(new JumpInsnNode(Opcodes.IFEQ, next));
            d.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
            d.instructions.add(new TypeInsnNode(Opcodes.CHECKCAST, type));
            loadArgs(d, args);
            if (route == null) d.instructions.add(new MethodInsnNode(Opcodes.INVOKEINTERFACE, itf, im.name, im.desc, true));
            else d.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, itf, PREFIX + im.name, "(L" + route.target() + ";" + im.desc.substring(1), true));
            d.instructions.add(new InsnNode(ret.getOpcode(Opcodes.IRETURN)));
            d.instructions.add(next);
            d.instructions.add(new FrameNode(Opcodes.F_SAME, 0, null, 0, null));
        }
        d.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        d.instructions.add(new TypeInsnNode(Opcodes.CHECKCAST, itf));
        loadArgs(d, args);
        d.instructions.add(new MethodInsnNode(Opcodes.INVOKEINTERFACE, itf, im.name, im.desc, true));
        d.instructions.add(new InsnNode(ret.getOpcode(Opcodes.IRETURN)));
        d.maxLocals = slots;
        d.maxStack = slots + 1;
        return d;
    }

    private static void loadArgs(MethodNode d, Type[] args) {
        int slot = 1;
        for (Type a : args) {
            d.instructions.add(new VarInsnNode(a.getOpcode(Opcodes.ILOAD), slot));
            slot += a.getSize();
        }
    }
}
