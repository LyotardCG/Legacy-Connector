package org.kylebeep.legacyconnector.loader.transform;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;
import org.kylebeep.legacyconnector.loader.LegacyVersion;
import org.kylebeep.legacyconnector.loader.shim.ClassInfo;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * The empty-stack rule of Minecraft 1.10.2 jars (docs/wiki/Legacy-1.10.2.md, "The empty-stack rule"). 1.10 had no {@code ItemStack.EMPTY}: empty was
 * {@code null}. Inside a 1.10.2 mod empty stays null; inside the 1.12.2 shim it is {@code EMPTY}. This pass converts at every crossing of the two:
 *
 * <ul>
 * <li>a call that returns an {@code ItemStack} (or an {@code ActionResult}, which carries one) gets {@code Redirects1102.out} after it: shim empties
 * and zero-size stacks become null. Applied to every call, not only calls into the shim: null passes through, and a mod helper that returns an
 * empty stack it got from the shim returns null the way 1.10 code expects.</li>
 * <li>the {@code ItemStack} arguments of a call <b>into the shim</b> (the callee resolves to a shim class, or the owner is one) get {@code in}: null
 * becomes {@code EMPTY}. Calls between the mod's own classes pass the values as they are.</li>
 * <li>a method of the mod that overrides a shim method (found through the class hierarchy): its {@code ItemStack} parameters are converted with
 * {@code out} on entry and its {@code ItemStack}/{@code ActionResult} result with {@code in} before every return.</li>
 * <li>reads of shim fields typed {@code ItemStack} get {@code out}, writes {@code in}.</li>
 * </ul>
 *
 * Runs after the bridge methods (a bridge of a 1.10 hook is a shim override like any other) and the member forwards. Arrays and lists of stacks
 * the shim hands out are not converted element by element (see the doc, limits).
 */
public final class Forward1102 {
    private Forward1102() {}

    static final String HELPERS = "org/kylebeep/legacyconnector/v1_10_2/bridge/Redirects1102";

    private static final class Names {
        final String stack, stackDesc, result, resultDesc;

        Names(Hierarchy h) {
            stack = h.relocate("net/minecraft/item/ItemStack");
            stackDesc = "L" + stack + ";";
            result = h.relocate("net/minecraft/util/ActionResult");
            resultDesc = "L" + result + ";";
        }
    }

    /** @return the number of conversions inserted */
    public static int apply(ClassNode node, Hierarchy h, LegacyVersion source) {
        if (source == null || !source.forwardTableIds().contains(LegacyVersion.V1_10_2.id())) return 0; // 1.10.2 and the older sources chained on it
        Names n = new Names(h);
        int count = 0;
        for (MethodNode m : node.methods) {
            if (m.instructions == null || m.instructions.size() == 0) continue;
            boolean override = (m.access & (Opcodes.ACC_STATIC | Opcodes.ACC_PRIVATE)) == 0 && !m.name.startsWith("<") && overridesShim(node, m, h);
            if (override) count += entry(m, n);
            SpillSlots spill = new SpillSlots(m);
            for (AbstractInsnNode insn = m.instructions.getFirst(); insn != null; insn = insn.getNext()) {
                if (insn instanceof MethodInsnNode call && !call.owner.startsWith("[")) {
                    spill.next();
                    AbstractInsnNode last = call(m, call, h, n);
                    if (last != null) {
                        insn = last;
                        count++;
                    }
                } else if (insn instanceof FieldInsnNode f && f.desc.equals(n.stackDesc) && f.owner.startsWith("legacyconnector")) {
                    AbstractInsnNode last = field(m, f);
                    if (last != null) {
                        insn = last;
                        count++;
                    }
                } else if (override && insn.getOpcode() == Opcodes.ARETURN) {
                    String ret = Type.getReturnType(m.desc).getDescriptor();
                    String helper = ret.equals(n.stackDesc) ? "in" : ret.equals(n.resultDesc) ? "inResult" : null;
                    if (helper != null) {
                        m.instructions.insertBefore(insn, convert(helper, ret));
                        m.maxStack = Math.max(m.maxStack, 2);
                        count++;
                    }
                }
            }
            spill.close();
        }
        return count;
    }

    private static InsnList convert(String helper, String desc) {
        InsnList il = new InsnList();
        il.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HELPERS, helper, "(" + desc + ")" + desc, false));
        return il;
    }

    /** Parameters of an override: shim empties become null for the mod's code. */
    private static int entry(MethodNode m, Names n) {
        Type[] args = Type.getArgumentTypes(m.desc);
        InsnList pre = new InsnList();
        int slot = (m.access & Opcodes.ACC_STATIC) != 0 ? 0 : 1;
        int count = 0;
        for (Type a : args) {
            if (a.getDescriptor().equals(n.stackDesc)) {
                pre.add(new VarInsnNode(Opcodes.ALOAD, slot));
                pre.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HELPERS, "out", "(" + n.stackDesc + ")" + n.stackDesc, false));
                pre.add(new VarInsnNode(Opcodes.ASTORE, slot));
                count++;
            }
            slot += a.getSize();
        }
        if (count > 0) {
            m.instructions.insert(pre);
            m.maxStack = Math.max(m.maxStack, 1);
        }
        return count;
    }

    private static AbstractInsnNode field(MethodNode m, FieldInsnNode f) {
        int op = f.getOpcode();
        if (op == Opcodes.GETFIELD || op == Opcodes.GETSTATIC) {
            MethodInsnNode out = new MethodInsnNode(Opcodes.INVOKESTATIC, HELPERS, "out", "(" + f.desc + ")" + f.desc, false);
            m.instructions.insert(f, out);
            return out;
        }
        MethodInsnNode in = new MethodInsnNode(Opcodes.INVOKESTATIC, HELPERS, "in", "(" + f.desc + ")" + f.desc, false);
        m.instructions.insertBefore(f, in);
        return f;
    }

    /** @return the last instruction added after the call (to continue after it), or null when the call needed nothing */
    private static AbstractInsnNode call(MethodNode m, MethodInsnNode call, Hierarchy h, Names n) {
        if (call.owner.equals(HELPERS)) return null; // the conversions themselves (the entry code of an override sits in the method body)
        Type[] args = Type.getArgumentTypes(call.desc);
        Type ret = Type.getReturnType(call.desc);
        AbstractInsnNode last = null;
        boolean convertsArgs = false;
        for (Type a : args) convertsArgs |= a.getDescriptor().equals(n.stackDesc);
        if (convertsArgs && intoShim(call, h)) {
            argumentsIn(m, call, args, n);
        }
        String rd = ret.getDescriptor();
        String helper = rd.equals(n.stackDesc) ? "out" : rd.equals(n.resultDesc) ? "outResult" : null;
        if (helper != null) {
            MethodInsnNode out = new MethodInsnNode(Opcodes.INVOKESTATIC, HELPERS, helper, "(" + rd + ")" + rd, false);
            m.instructions.insert(call, out);
            m.maxStack = Math.max(m.maxStack, 2);
            last = out;
        }
        return convertsArgs && last == null ? call : last;
    }

    /** {@code in} on every ItemStack argument: the topmost one directly, the others through fresh locals (the receiver stays below). */
    private static void argumentsIn(MethodNode m, MethodInsnNode call, Type[] args, Names n) {
        String conv = "(" + n.stackDesc + ")" + n.stackDesc;
        int lastIndex = args.length - 1;
        int stackArgs = 0;
        for (Type a : args) if (a.getDescriptor().equals(n.stackDesc)) stackArgs++;
        if (stackArgs == 1 && args[lastIndex].getDescriptor().equals(n.stackDesc)) {
            m.instructions.insertBefore(call, new MethodInsnNode(Opcodes.INVOKESTATIC, HELPERS, "in", conv, false));
            m.maxStack = Math.max(m.maxStack, 2);
            return;
        }
        int[] slots = new int[args.length];
        int slot = m.maxLocals;
        for (int i = 0; i < args.length; i++) {
            slots[i] = slot;
            slot += args[i].getSize();
        }
        InsnList pre = new InsnList();
        for (int i = args.length - 1; i >= 0; i--) pre.add(new VarInsnNode(args[i].getOpcode(Opcodes.ISTORE), slots[i]));
        int pushed = 0;
        for (int i = 0; i < args.length; i++) {
            pre.add(new VarInsnNode(args[i].getOpcode(Opcodes.ILOAD), slots[i]));
            if (args[i].getDescriptor().equals(n.stackDesc)) pre.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HELPERS, "in", conv, false));
            pushed += args[i].getSize();
        }
        m.maxLocals = Math.max(m.maxLocals, slot);
        m.maxStack += pushed + 2;
        m.instructions.insertBefore(call, pre);
    }

    /** The call reaches a shim method: the owner is a shim class, or the first class up the hierarchy that declares the method is. */
    private static boolean intoShim(MethodInsnNode call, Hierarchy h) {
        if (call.owner.startsWith("legacyconnector")) return true;
        ArrayDeque<String> todo = new ArrayDeque<>();
        Set<String> seen = new HashSet<>();
        todo.add(call.owner);
        while (!todo.isEmpty() && seen.size() < 64) {
            String c = todo.poll();
            if (!seen.add(c)) continue;
            ClassInfo info = h.find(c);
            if (info == null) continue;
            if (info.hasMethod(call.name, call.desc)) return h.isShim(c);
            if (info.superName != null) todo.add(info.superName);
            todo.addAll(info.interfaces);
        }
        return false;
    }

    /** The method overrides one a shim class or interface above the class declares. */
    static boolean overridesShim(ClassNode node, MethodNode m, Hierarchy h) {
        ArrayDeque<String> todo = new ArrayDeque<>();
        Set<String> seen = new HashSet<>();
        if (node.superName != null) todo.add(node.superName);
        todo.addAll(node.interfaces);
        while (!todo.isEmpty() && seen.size() < 96) {
            String c = todo.poll();
            if (!seen.add(c)) continue;
            ClassInfo info = h.find(c);
            if (info == null) continue;
            if (h.isShim(c) && info.hasMethod(m.name, m.desc)) return true;
            if (info.superName != null) todo.add(info.superName);
            todo.addAll(info.interfaces);
        }
        return false;
    }
}
