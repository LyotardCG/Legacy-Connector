package org.kylebeep.legacyconnector.loader.transform;

import java.util.HashSet;
import java.util.Set;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;

/**
 * A member of a shim class whose type is a library's shim type, asked for with the library's own type. NEI's API answers with CodeChickenLib types;
 * in a pack with a real CodeChickenLib the mods name those of its jar ({@code codechicken/lib/config/ConfigTag}), while the NEI shim has the
 * shim's ({@code legacyconnector/v1_7_10/codechicken/lib/config/ConfigTag}). The access links to the shim's member and its value is turned into
 * the library's type by {@code LibraryTwins}. Only values that come out: nothing sets or passes such a type in.
 */
final class LibraryTwinLink {
    static final String TWINS = "org/kylebeep/legacyconnector/v1_7_10/bridge/LibraryTwins";

    private LibraryTwinLink() {
    }

    /** Links a call; the last instruction put in, or null when the shim has no such member. */
    static AbstractInsnNode method(MethodNode method, MethodInsnNode m, Hierarchy h, LinkReport report, String from) {
        if (m.name.equals("<init>") || m.owner.startsWith("[")) return null;
        Type wanted = Type.getReturnType(m.desc);
        if (wanted.getSort() != Type.OBJECT) return null;
        String prefix = m.name + m.desc.substring(0, m.desc.indexOf(')') + 1);
        Integer[] access = new Integer[1];
        String found = shimType(m.owner, prefix, wanted.getInternalName(), h, false, access);
        if (found == null || ((access[0] & Opcodes.ACC_STATIC) != 0) != (m.getOpcode() == Opcodes.INVOKESTATIC)) return null;
        report.adapted(m.owner, m.name + m.desc + " -> " + found, from);
        m.desc = prefix.substring(m.name.length()) + "L" + found + ";";
        return convert(method, m, wanted);
    }

    /** Links a field read, likewise. */
    static AbstractInsnNode field(MethodNode method, FieldInsnNode f, Hierarchy h, LinkReport report, String from) {
        if (f.getOpcode() != Opcodes.GETFIELD && f.getOpcode() != Opcodes.GETSTATIC || !f.desc.startsWith("L")) return null;
        Type wanted = Type.getType(f.desc);
        Integer[] access = new Integer[1];
        String found = shimType(f.owner, f.name + ":", wanted.getInternalName(), h, true, access);
        if (found == null || ((access[0] & Opcodes.ACC_STATIC) != 0) != (f.getOpcode() == Opcodes.GETSTATIC)) return null;
        report.adapted(f.owner, f.name + ":" + f.desc + " -> " + found, from);
        f.desc = "L" + found + ";";
        return convert(method, f, wanted);
    }

    /** The shim's type of the member, when the nearest class of the superclass chain that has it is a shim and the type is the wanted one's twin. */
    private static String shimType(String owner, String prefix, String wanted, Hierarchy h, boolean field, Integer[] access) {
        if (wanted.startsWith("legacyconnector/") || wanted.startsWith("java/")) return null;
        Set<String> seen = new HashSet<>();
        for (String c = owner; c != null && seen.add(c); ) {
            var info = h.find(c);
            if (info == null) return null;
            for (var e : (field ? info.fields : info.methods).entrySet()) {
                if (!e.getKey().startsWith(prefix + "L")) continue;
                String type = e.getKey().substring(prefix.length() + 1, e.getKey().length() - 1);
                if (h.isShim(c) && isTwin(type, wanted)) {
                    access[0] = e.getValue();
                    return type;
                }
            }
            c = info.superName;
        }
        return null;
    }

    /** {@code legacyconnector/v1_7_10/a/B} and {@code a/B}, the latter also below a relocation prefix. */
    static boolean isTwin(String shim, String wanted) {
        if (!shim.startsWith("legacyconnector/v")) return false;
        String own = shim.substring(shim.indexOf('/', "legacyconnector/".length()) + 1);
        // the game's own classes are always the shim's: only a library can be there twice
        if (own.startsWith("net/minecraft") || own.startsWith("cpw/mods/")) return false;
        return wanted.equals(own) || wanted.endsWith("/" + own);
    }

    private static AbstractInsnNode convert(MethodNode method, AbstractInsnNode after, Type wanted) {
        InsnList fix = new InsnList();
        fix.add(new LdcInsnNode(wanted));
        fix.add(new MethodInsnNode(Opcodes.INVOKESTATIC, TWINS, "to", "(Ljava/lang/Object;Ljava/lang/Class;)Ljava/lang/Object;", false));
        AbstractInsnNode last = new TypeInsnNode(Opcodes.CHECKCAST, wanted.getInternalName());
        fix.add(last);
        method.instructions.insert(after, fix);
        method.maxStack++;
        return last;
    }
}
