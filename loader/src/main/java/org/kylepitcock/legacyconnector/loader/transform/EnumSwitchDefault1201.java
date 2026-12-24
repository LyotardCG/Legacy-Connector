package org.kylepitcock.legacyconnector.loader.transform;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * Exhaustive switches over a game enum that gained constants since the mod was built. javac compiles a switch expression that names every constant
 * of an enum with a default that throws {@code IncompatibleClassChangeError}: a constant added later (1.20.5's {@code EquipmentSlot.BODY}, whose type
 * {@code ANIMAL_ARMOR} is new) reaches it, and the game asks every constant (a server pairing an entity asks {@code getItemBySlot} for each slot), so a
 * mod entity overriding {@code getItemBySlot} with such a switch crashed the server as soon as it was spawned.
 * <p>
 * In a method that overrides a game method, the constant the mod never knew is answered the way the game answers it: the default calls the
 * overridden method ({@code super}) instead of throwing. Methods that override nothing of the game keep the throw (no answer would be faithful).
 */
final class EnumSwitchDefault1201 implements Opcodes {
    private static final String ICCE = "java/lang/IncompatibleClassChangeError";

    private EnumSwitchDefault1201() {}

    /** Rewrites the throwing defaults of {@code node}; answers how many. {@code mod} holds the jar's classes, by internal name. */
    static int apply(ClassNode node, Map<String, ClassNode> mod, Mc1201Hierarchy hierarchy) {
        if ((node.access & ACC_INTERFACE) != 0 || node.superName == null) return 0;
        int changes = 0;
        for (MethodNode m : node.methods) {
            if ((m.access & (ACC_STATIC | ACC_PRIVATE | ACC_ABSTRACT)) != 0 || m.name.startsWith("<") || m.instructions == null) continue;
            if (!switchesOverGameEnum(m)) continue;
            List<AbstractInsnNode> throwsAt = throwingDefaults(m);
            if (throwsAt.isEmpty() || !overridesGameMethod(node, m, mod, hierarchy)) continue;
            for (AbstractInsnNode start : throwsAt) {
                InsnList call = superCall(node.superName, m);
                AbstractInsnNode dup = start.getNext(), init = dup.getNext(), athrow = init.getNext();
                m.instructions.insertBefore(start, call);
                m.instructions.remove(start);
                m.instructions.remove(dup);
                m.instructions.remove(init);
                m.instructions.remove(athrow);
                changes++;
            }
            m.maxStack = Math.max(m.maxStack, (Type.getArgumentsAndReturnSizes(m.desc) >> 2) + 2);
        }
        return changes;
    }

    /** The method reads a javac switch map of a Minecraft or NeoForge enum ({@code $SwitchMap$net$minecraft$...}). */
    private static boolean switchesOverGameEnum(MethodNode m) {
        for (AbstractInsnNode in : m.instructions) {
            if (in instanceof FieldInsnNode f && f.getOpcode() == GETSTATIC
                    && (f.name.startsWith("$SwitchMap$net$minecraft$") || f.name.startsWith("$SwitchMap$net$neoforged$")
                            || f.name.startsWith("$SwitchMap$com$mojang$"))) return true;
        }
        return false;
    }

    /** {@code new IncompatibleClassChangeError(); dup; invokespecial <init>()V; athrow}: the default javac adds to an exhaustive enum switch. */
    private static List<AbstractInsnNode> throwingDefaults(MethodNode m) {
        List<AbstractInsnNode> out = new java.util.ArrayList<>();
        for (AbstractInsnNode in : m.instructions) {
            if (!(in instanceof TypeInsnNode t) || t.getOpcode() != NEW || !t.desc.equals(ICCE)) continue;
            AbstractInsnNode dup = in.getNext();
            AbstractInsnNode init = dup == null ? null : dup.getNext();
            AbstractInsnNode athrow = init == null ? null : init.getNext();
            if (dup != null && dup.getOpcode() == DUP && init instanceof MethodInsnNode mi && mi.getOpcode() == INVOKESPECIAL && mi.owner.equals(ICCE)
                    && mi.name.equals("<init>") && mi.desc.equals("()V") && athrow != null && athrow.getOpcode() == ATHROW) out.add(in);
        }
        return out;
    }

    /** A superclass of {@code node} (through the jar's own classes) that is a game class declaring the method with the same descriptor. */
    static boolean overridesGameMethod(ClassNode node, MethodNode m, Map<String, ClassNode> mod, Mc1201Hierarchy hierarchy) {
        String key = m.name + m.desc;
        Set<String> seen = new HashSet<>();
        String owner = node.superName;
        while (owner != null && seen.add(owner) && !owner.equals("java/lang/Object")) {
            ClassNode own = mod.get(owner);
            if (own != null) {
                for (MethodNode x : own.methods) {
                    if ((x.name + x.desc).equals(key)) return false;   // a mod class in between declares it: its super is the mod's, not the game's
                }
                owner = own.superName;
                continue;
            }
            McMembers1201.Members mm = McMembers1201.get(owner);
            if (mm == null) return false;   // a class of another jar or library: unknown
            if (mm.methods().contains(key)) return true;
            List<String> supers = hierarchy.supers(owner);
            owner = supers.isEmpty() ? null : supers.get(0);
        }
        return false;
    }

    /** {@code return super.m(args)}. */
    private static InsnList superCall(String superName, MethodNode m) {
        InsnList l = new InsnList();
        l.add(new VarInsnNode(ALOAD, 0));
        int slot = 1;
        for (Type t : Type.getArgumentTypes(m.desc)) {
            l.add(new VarInsnNode(t.getOpcode(ILOAD), slot));
            slot += t.getSize();
        }
        l.add(new MethodInsnNode(INVOKESPECIAL, superName, m.name, m.desc, false));
        l.add(new InsnNode(Type.getReturnType(m.desc).getOpcode(IRETURN)));
        return l;
    }
}
