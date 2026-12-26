package org.kylebeep.legacyconnector.loader.transform;

import java.util.Collection;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * Calls of a mod compiled with Scala 2.13 into a library whose installed build was compiled with Scala 3 (cats, which the pack's Scala language provider
 * brings). The library's source has the same methods; the two compilers write three things differently:
 * <ul>
 *   <li>a trait without fields has no {@code $init$(trait)} in Scala 3: there is nothing to set up, so the call is left out (a trait that has fields
 *       declares it as an instance method, which is called);</li>
 *   <li>Scala 3 writes no {@code @specialized} copies: {@code combine$mcI$sp$(trait, int, int)} is {@code combine(Object, Object)} with boxed numbers, which
 *       is what the copy did;</li>
 *   <li>a method that answers {@code A with B with C} returns another one of the three in its descriptor: the value is cast back to the one the mod names.</li>
 * </ul>
 * Only calls that do not link are changed, and only when the library declares the method that takes the place.
 */
final class ScalaThreeCalls1201 implements Opcodes {
    /** The packages of the libraries concerned. */
    private static final String[] LIBRARIES = {"cats/"};

    private ScalaThreeCalls1201() {
    }

    /** Rewrites {@code call}, which does not link, where it stands; null when it is none of the three, else what was done. */
    static String apply(MethodNode m, MethodInsnNode call, CallAdapter1201.Lookup lookup) {
        if (!library(call.owner)) return null;
        String self = "(L" + call.owner + ";";
        if (call.getOpcode() == INVOKESTATIC && call.name.equals("$init$") && call.desc.equals(self + ")V")) {
            if (lookup.candidates(call.owner, "$init$").contains("()V")) {
                toInterface(call, "$init$", "()V");
                return "the trait's own set-up";
            }
            m.instructions.set(call, new InsnNode(POP));
            return "a trait without fields has no set-up";
        }
        int special = call.name.indexOf("$mc");
        if (call.getOpcode() == INVOKESTATIC && special > 0 && call.name.endsWith("$sp$") && call.desc.startsWith(self)) {
            String name = call.name.substring(0, special);
            String target = general(call.desc, lookup.candidates(call.owner, name));
            if (target == null) return null;
            box(m, call, target);
            toInterface(call, name, target);
            return "the general method";
        }
        String other = null;
        String args = call.desc.substring(0, call.desc.indexOf(')') + 1);
        Type want = Type.getReturnType(call.desc);
        for (String c : lookup.candidates(call.owner, call.name)) {
            if (c.startsWith("!") != (call.getOpcode() == INVOKESTATIC)) continue;
            String desc = c.startsWith("!") ? c.substring(1) : c;
            if (!desc.startsWith(args) || !library(Type.getReturnType(desc))) continue;
            // several (the bridges of an override): one that already is what the mod names, else the first the class itself declares
            if (other == null || lookup.assignable(Type.getReturnType(desc).getInternalName(), want.getInternalName())) other = desc;
        }
        if (other == null || !library(want)) return null;
        call.desc = other;
        m.instructions.insert(call, new TypeInsnNode(CHECKCAST, want.getInternalName()));
        return "the same value under another of its types";
    }

    private static boolean library(String owner) {
        for (String l : LIBRARIES) if (owner.startsWith(l)) return true;
        return false;
    }

    private static boolean library(Type t) {
        return t.getSort() == Type.OBJECT && library(t.getInternalName());
    }

    private static void toInterface(MethodInsnNode call, String name, String desc) {
        call.setOpcode(INVOKEINTERFACE);
        call.itf = true;
        call.name = name;
        call.desc = desc;
    }

    /** The one instance method among {@code candidates} that takes the specialised copy's arguments (without the receiver), numbers boxed; null when there is none. */
    private static String general(String special, Collection<String> candidates) {
        Type[] from = Type.getArgumentTypes(special);
        String found = null;
        for (String c : candidates) {
            if (c.startsWith("!")) continue;
            Type[] to = Type.getArgumentTypes(c);
            boolean fits = to.length == from.length - 1 && fits(Type.getReturnType(c), Type.getReturnType(special));
            for (int i = 0; fits && i < to.length; i++) fits = fits(to[i], from[i + 1]);
            if (!fits) continue;
            if (found != null) return null;
            found = c;
        }
        return found;
    }

    private static boolean fits(Type general, Type special) {
        return general.equals(special) || general.getDescriptor().equals("Ljava/lang/Object;") && special.getSort() != Type.VOID;
    }

    /** Boxes the arguments of {@code call} for {@code target} and unboxes its result. */
    private static void box(MethodNode m, MethodInsnNode call, String target) {
        Type[] from = Type.getArgumentTypes(call.desc), to = Type.getArgumentTypes(target);
        int[] local = new int[from.length];
        int next = m.maxLocals;
        for (int i = 1; i < from.length; i++) {
            local[i] = next;
            next += from[i].getSize();
        }
        m.maxLocals = next;
        InsnList before = new InsnList();
        for (int i = from.length - 1; i > 0; i--) before.add(new VarInsnNode(from[i].getOpcode(ISTORE), local[i]));
        for (int i = 1; i < from.length; i++) {
            before.add(new VarInsnNode(from[i].getOpcode(ILOAD), local[i]));
            String box = to[i - 1].equals(from[i]) ? null : boxOf(from[i]);
            if (box != null) before.add(new MethodInsnNode(INVOKESTATIC, box, "valueOf", "(" + from[i].getDescriptor() + ")L" + box + ";", false));
        }
        m.instructions.insertBefore(call, before);
        Type want = Type.getReturnType(call.desc);
        if (want.equals(Type.getReturnType(target))) return;
        InsnList after = new InsnList();
        String box = boxOf(want);
        after.add(new TypeInsnNode(CHECKCAST, box == null ? want.getInternalName() : box));
        if (box != null) after.add(new MethodInsnNode(INVOKEVIRTUAL, box, want.getClassName() + "Value", "()" + want.getDescriptor(), false));
        m.instructions.insert(call, after);
        m.maxStack += 2;
    }

    private static String boxOf(Type t) {
        return switch (t.getSort()) {
            case Type.BOOLEAN -> "java/lang/Boolean";
            case Type.BYTE -> "java/lang/Byte";
            case Type.CHAR -> "java/lang/Character";
            case Type.SHORT -> "java/lang/Short";
            case Type.INT -> "java/lang/Integer";
            case Type.LONG -> "java/lang/Long";
            case Type.FLOAT -> "java/lang/Float";
            case Type.DOUBLE -> "java/lang/Double";
            default -> null;
        };
    }
}
