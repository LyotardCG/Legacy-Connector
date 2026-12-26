package org.kylebeep.legacyconnector.loader.transform.mixin1201;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Matcher;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * Injection points that depend on what a method body looks like inside, where 1.21.1's body differs: the locals an {@code @Inject} handler captures
 * ({@code Y} rows of mixin-targets.tsv) and the count of a {@code JUMP} point ({@code J} rows). Mixin compares the captured types with the locals in scope and
 * skips a handler that does not fit ("LVT has incompatible changes", a warning only), so the hook was lost without an error. Last step of the repair: the
 * selectors and target parameters are 1.21.1's by then.
 */
final class CapturedLocals1201 {
    private CapturedLocals1201() {}

    static boolean apply(ClassNode node, List<String> hosts, InjectionRepair.Counts counts) {
        boolean changed = false;
        for (MethodNode handler : new ArrayList<>(node.methods)) {
            List<String> hooks = InjectionRepair.hookLines(handler);
            List<MethodNode> before = new ArrayList<>(node.methods);
            try {
                for (AnnotationNode a : InjectionRepair.injectorAnnotations(handler)) {
                    changed |= jumps(a, hosts, node.name + "." + handler.name, counts);
                    if (a.desc.endsWith("/injection/Inject;") && InjectionRepair.hasLocalsCapture(a)) changed |= locals(node, handler, a, hosts, counts);
                }
            } catch (RuntimeException e) {
                changed = true;
                InjectionRepair.dropBroken(node, handler, hooks, before, e, counts);
            }
        }
        return changed;
    }

    private static List<Matcher> selectors(AnnotationNode a) {
        List<Matcher> out = new ArrayList<>();
        List<Object> methods = InjectionRepair.stringList(a, "method");
        if (methods != null) for (Object o : methods) {
            Matcher m = InjectionRepair.SELECTOR.matcher(String.valueOf(o));
            if (m.matches()) out.add(m);
        }
        return out;
    }

    /** {@code @At(value = "JUMP", opcode, ordinal)}: 1.21.1's body makes another jump of that kind before the one meant. */
    private static boolean jumps(AnnotationNode a, List<String> hosts, String id, InjectionRepair.Counts counts) {
        AnnotationNode at = InjectionRepair.singleAt(a);
        if (at == null || at.values == null || !at.values.contains("JUMP")) return false;
        Integer opcode = InjectionRepair.intValue(at, "opcode"), ordinal = InjectionRepair.intValue(at, "ordinal");
        List<Matcher> selectors = selectors(a);
        if (opcode == null || ordinal == null || selectors.size() != 1) return false;
        for (String host : hosts) {
            Integer now = TargetRemap.jumpOrdinal(host, selectors.get(0).group(2), selectors.get(0).group(3), opcode, ordinal);
            if (now == null) continue;
            at.values.set(at.values.indexOf("ordinal") + 1, now);
            counts.repaired++;
            counts.notes.add("Mixin " + id + ": jump " + ordinal + " of " + selectors.get(0).group(2) + " is jump " + now + " in 1.21.1");
            return true;
        }
        return false;
    }

    /** The injector moves to a wrapper that captures 1.21.1's locals and hands the mod's handler its own. */
    private static boolean locals(ClassNode node, MethodNode handler, AnnotationNode a, List<String> hosts, InjectionRepair.Counts counts) {
        List<Matcher> selectors = selectors(a);
        if (selectors.size() != 1) return false;
        Type[] ha = Type.getArgumentTypes(handler.desc);
        int cb = HandlerResigner.callbackIndex(ha);
        if (cb < 0 || cb == ha.length - 1) return false;
        List<Type> captured = Arrays.asList(ha).subList(cb + 1, ha.length);
        for (String host : hosts) {
            for (TargetRemap.LocalsMove row : TargetRemap.localsMoves(host, selectors.get(0).group(2))) {
                if (!Arrays.asList(ha).subList(0, cb).equals(Arrays.asList(Type.getArgumentTypes(row.desc())))) continue;
                if (captured.size() > row.olds().size() || !row.olds().subList(0, captured.size()).equals(captured)) continue;
                MethodNode w = wrapper(node, handler, a, ha, cb, captured, row);
                if (w == null) continue;
                node.methods.add(w);
                counts.repaired++;
                counts.handlersChanged++;
                counts.notes.add("Mixin " + node.name + "." + handler.name + ": the locals captured in " + row.name() + " are taken from where 1.21.1 holds them");
                return true;
            }
        }
        return false;
    }

    private static MethodNode wrapper(ClassNode node, MethodNode handler, AnnotationNode a, Type[] ha, int cb, List<Type> captured, TargetRemap.LocalsMove row) {
        int width = 0;
        for (int i = 0; i < captured.size(); i++) for (int n : row.reads(i)) width = Math.max(width, n + 1);
        List<Type> args = new ArrayList<>(Arrays.asList(ha).subList(0, cb + 1));
        args.addAll(row.news().subList(0, width));
        if (args.equals(Arrays.asList(ha)) && row.sources().subList(0, captured.size()).stream().noneMatch(s -> s.contains("@"))) return null; // as it was
        boolean isStatic = (handler.access & Opcodes.ACC_STATIC) != 0;
        MethodNode w = new MethodNode(Opcodes.ACC_PRIVATE | (isStatic ? Opcodes.ACC_STATIC : 0), handler.name + "$mcc1201l",
                Type.getMethodDescriptor(Type.VOID_TYPE, args.toArray(new Type[0])), null, null);
        for (MethodNode m : node.methods) if (m.name.equals(w.name) && m.desc.equals(w.desc)) return null;
        int[] slots = new int[args.size()];
        int slot = isStatic ? 0 : 1;
        for (int i = 0; i < slots.length; i++) {
            slots[i] = slot;
            slot += args.get(i).getSize();
        }
        if (!isStatic) w.visitVarInsn(Opcodes.ALOAD, 0);
        for (int i = 0; i <= cb; i++) w.visitVarInsn(ha[i].getOpcode(Opcodes.ILOAD), slots[i]);
        for (int i = 0; i < captured.size(); i++) {
            List<Type> read = new ArrayList<>();
            for (int n : row.reads(i)) {
                int at = n < 0 ? -1 - n : cb + 1 + n;
                read.add(args.get(at));
                w.instructions.add(new VarInsnNode(args.get(at).getOpcode(Opcodes.ILOAD), slots[at]));
            }
            String helper = row.helper(i);
            if (helper != null) {
                int dot = helper.lastIndexOf('.');
                w.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, helper.substring(0, dot), helper.substring(dot + 1),
                        Type.getMethodDescriptor(captured.get(i), read.toArray(new Type[0])), false));
            } else if (!read.equals(List.of(captured.get(i)))) {
                return null;
            }
        }
        w.instructions.add(new MethodInsnNode(isStatic ? Opcodes.INVOKESTATIC : Opcodes.INVOKESPECIAL, node.name, handler.name, handler.desc,
                (node.access & Opcodes.ACC_INTERFACE) != 0));
        w.instructions.add(new InsnNode(Opcodes.RETURN));
        w.maxLocals = slot;
        w.maxStack = slot + 2 * ha.length + 1;
        if (handler.visibleAnnotations != null && handler.visibleAnnotations.remove(a)) w.visibleAnnotations = new ArrayList<>(List.of(a));
        else if (handler.invisibleAnnotations != null && handler.invisibleAnnotations.remove(a)) w.invisibleAnnotations = new ArrayList<>(List.of(a));
        else return null;
        TargetRemap.retire(handler);
        return w;
    }
}
