package org.kylebeep.legacyconnector.loader.transform;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;
import org.objectweb.asm.tree.analysis.Analyzer;
import org.objectweb.asm.tree.analysis.AnalyzerException;
import org.objectweb.asm.tree.analysis.Frame;
import org.objectweb.asm.tree.analysis.SourceInterpreter;
import org.objectweb.asm.tree.analysis.SourceValue;

/**
 * Forward stage B, after {@link Random1182Pass}: in 1.18.2 {@code WorldgenRandom} extended {@code java.util.Random}, so a mod passed the random of a
 * structure piece context ({@code context.random()}) straight to its own methods, fields and lambdas typed {@code Random} (which keep that type: they
 * are the mod's). On 1.21.1 {@code WorldgenRandom} is only a {@code RandomSource}, and the verifier rejects the class. Where a value that comes from
 * a {@code WorldgenRandom} (a call result, a field, a cast, a new instance, through locals and stack copies) reaches a {@code Random} slot (an argument,
 * a field store, a return), it is converted there to the {@code Random} view of that source ({@code Random1182.random}, which draws from it).
 */
final class WorldgenRandom1182Pass {
    static final String WORLDGEN = "net/minecraft/world/level/levelgen/WorldgenRandom";
    private static final String RANDOM = "java/util/Random";
    private static final String TO_RANDOM = "(Lnet/minecraft/util/RandomSource;)Ljava/util/Random;";

    private WorldgenRandom1182Pass() {}

    /** Converts one class; returns the number of conversions added. */
    static int apply(ClassNode node) {
        int n = 0;
        for (MethodNode m : node.methods) {
            if (m.instructions == null || m.instructions.size() == 0 || !mentions(m)) continue;
            n += casts(m) + apply(node.name, m);
        }
        return n;
    }

    /**
     * {@code (WorldgenRandom) random}, where the random is one the game handed out typed {@code Random} (a 1.14/1.15 structure's chunk check, a
     * feature's): the view of a {@code RandomSource} is no {@code WorldgenRandom}, so the cast becomes a conversion ({@code Random1182.worldgen}).
     */
    private static int casts(MethodNode m) {
        int n = 0;
        for (AbstractInsnNode in : m.instructions.toArray()) {
            if (in.getOpcode() != Opcodes.CHECKCAST || !((TypeInsnNode) in).desc.equals(WORLDGEN)) continue;
            m.instructions.set(in, new MethodInsnNode(Opcodes.INVOKESTATIC, Random1182Pass.HELPER, "worldgen", "(Ljava/lang/Object;)L" + WORLDGEN + ";", false));
            n++;
        }
        return n;
    }

    private static boolean mentions(MethodNode m) {
        if (m.desc.contains("L" + WORLDGEN + ";")) return true;
        for (AbstractInsnNode in : m.instructions) {
            if (in instanceof MethodInsnNode c && (c.desc.contains(WORLDGEN) || c.owner.equals(WORLDGEN))) return true;
            if (in instanceof FieldInsnNode f && f.desc.contains(WORLDGEN)) return true;
            if (in instanceof TypeInsnNode t && t.desc.equals(WORLDGEN)) return true;
            if (in instanceof InvokeDynamicInsnNode d && d.desc.contains(WORLDGEN)) return true;
        }
        return false;
    }

    /** A consumer slot to convert: the instruction and how many stack values lie above the value (0 = top). */
    private record Slot(AbstractInsnNode insn, int depth, int[] above) {}

    private static int apply(String owner, MethodNode m) {
        Frame<SourceValue>[] frames;
        try {
            frames = new Analyzer<>(new SourceInterpreter()).analyze(owner, m);
        } catch (AnalyzerException e) {
            return 0;
        }
        AbstractInsnNode[] insns = m.instructions.toArray();
        List<Slot> slots = new ArrayList<>();
        Type[] params = Type.getArgumentTypes(m.desc);
        int firstParam = (m.access & Opcodes.ACC_STATIC) != 0 ? 0 : 1;
        for (int i = 0; i < insns.length; i++) {
            AbstractInsnNode in = insns[i];
            Frame<SourceValue> f = frames[i];
            if (f == null) continue;
            String desc = null;
            if (in instanceof MethodInsnNode c) {
                desc = c.desc;
                if (c.owner.equals(RANDOM) && c.getOpcode() != Opcodes.INVOKESTATIC && !c.name.equals("<init>")) {
                    // a java.util.Random method called on the value (a local 1.18.2 code typed Random)
                    Type[] args = Type.getArgumentTypes(c.desc);
                    int depth = 0;
                    for (Type t : args) depth++;
                    if (fromWorldgen(f.getStack(f.getStackSize() - 1 - depth), frames, insns, m, params, firstParam, new HashSet<>())) {
                        int[] above = new int[args.length];
                        for (int k = 0; k < args.length; k++) above[k] = args[k].getSort();
                        slots.add(new Slot(in, depth, above));
                    }
                }
            } else if (in instanceof InvokeDynamicInsnNode d) {
                desc = d.desc;
            }
            if (desc != null) {
                Type[] args = Type.getArgumentTypes(desc);
                int top = f.getStackSize() - 1;
                for (int a = 0; a < args.length; a++) {
                    if (!args[a].getDescriptor().equals("L" + RANDOM + ";")) continue;
                    int depth = args.length - 1 - a;
                    if (fromWorldgen(f.getStack(top - depth), frames, insns, m, params, firstParam, new HashSet<>())) {
                        int[] above = new int[depth];
                        for (int k = 0; k < depth; k++) above[k] = args[a + 1 + k].getSort();
                        slots.add(new Slot(in, depth, above));
                    }
                }
                continue;
            }
            if (in instanceof FieldInsnNode fi && (in.getOpcode() == Opcodes.PUTFIELD || in.getOpcode() == Opcodes.PUTSTATIC)
                    && fi.desc.equals("L" + RANDOM + ";")) {
                if (fromWorldgen(f.getStack(f.getStackSize() - 1), frames, insns, m, params, firstParam, new HashSet<>())) slots.add(new Slot(in, 0, new int[0]));
            } else if (in.getOpcode() == Opcodes.ARETURN && Type.getReturnType(m.desc).getDescriptor().equals("L" + RANDOM + ";")) {
                if (fromWorldgen(f.getStack(f.getStackSize() - 1), frames, insns, m, params, firstParam, new HashSet<>())) slots.add(new Slot(in, 0, new int[0]));
            }
        }
        for (Slot s : slots) convert(m, s);
        if (!slots.isEmpty()) m.maxStack += 2;
        return slots.size();
    }

    /** Whether some source of {@code value} is a {@code WorldgenRandom}. */
    private static boolean fromWorldgen(SourceValue value, Frame<SourceValue>[] frames, AbstractInsnNode[] insns, MethodNode m, Type[] params, int firstParam,
            Set<AbstractInsnNode> seen) {
        if (value.insns.isEmpty()) return false; // a parameter or the receiver at entry: typed by the method, handled by its own callers
        ArrayDeque<AbstractInsnNode> work = new ArrayDeque<>(value.insns);
        while (!work.isEmpty()) {
            AbstractInsnNode p = work.pop();
            if (!seen.add(p)) continue;
            String type = producedType(p);
            if (type != null) {
                if (type.equals(WORLDGEN)) return true;
                continue;
            }
            int index = m.instructions.indexOf(p);
            Frame<SourceValue> f = frames[index];
            if (f == null) continue;
            switch (p.getOpcode()) {
                case Opcodes.ALOAD -> {
                    int var = ((VarInsnNode) p).var;
                    SourceValue local = f.getLocal(var);
                    if (local.insns.isEmpty()) {
                        // the method's own parameter
                        int slot = firstParam;
                        for (Type t : params) {
                            if (slot == var && t.getDescriptor().equals("L" + WORLDGEN + ";")) return true;
                            slot += t.getSize();
                        }
                    } else {
                        work.addAll(local.insns);
                    }
                }
                case Opcodes.ASTORE, Opcodes.DUP, Opcodes.DUP_X1, Opcodes.DUP_X2 -> work.addAll(f.getStack(f.getStackSize() - 1).insns);
                default -> {
                }
            }
        }
        return false;
    }

    /** The class an instruction pushes, when the instruction tells it; null for copies (loads, stores, dups) that are followed. */
    private static String producedType(AbstractInsnNode p) {
        if (p instanceof MethodInsnNode c) return Type.getReturnType(c.desc).getSort() == Type.OBJECT ? Type.getReturnType(c.desc).getInternalName() : "";
        if (p instanceof InvokeDynamicInsnNode d) return Type.getReturnType(d.desc).getInternalName();
        if (p instanceof FieldInsnNode f) return Type.getType(f.desc).getSort() == Type.OBJECT ? Type.getType(f.desc).getInternalName() : "";
        if (p instanceof TypeInsnNode t && (t.getOpcode() == Opcodes.NEW || t.getOpcode() == Opcodes.CHECKCAST)) return t.desc;
        int op = p.getOpcode();
        if (op == Opcodes.ALOAD || op == Opcodes.ASTORE || op == Opcodes.DUP || op == Opcodes.DUP_X1 || op == Opcodes.DUP_X2) return null;
        return "";
    }

    /** Converts the value {@code depth} values below the top of the stack before {@code s.insn}, spilling the values above it into new locals. */
    private static void convert(MethodNode m, Slot s) {
        InsnList before = new InsnList();
        int[] locals = new int[s.depth];
        // spill from the top down: above[k] is the k-th value after the converted one, the top is the last
        for (int k = s.depth - 1; k >= 0; k--) {
            locals[k] = m.maxLocals;
            int size = s.above[k] == Type.LONG || s.above[k] == Type.DOUBLE ? 2 : 1;
            m.maxLocals += size;
            before.add(new VarInsnNode(storeOp(s.above[k]), locals[k]));
        }
        before.add(new TypeInsnNode(Opcodes.CHECKCAST, "net/minecraft/util/RandomSource"));
        before.add(new MethodInsnNode(Opcodes.INVOKESTATIC, Random1182Pass.HELPER, "random", TO_RANDOM, false));
        for (int k = 0; k < s.depth; k++) before.add(new VarInsnNode(loadOp(s.above[k]), locals[k]));
        m.instructions.insertBefore(s.insn, before);
    }

    private static int storeOp(int sort) {
        return switch (sort) {
            case Type.BOOLEAN, Type.BYTE, Type.CHAR, Type.SHORT, Type.INT -> Opcodes.ISTORE;
            case Type.LONG -> Opcodes.LSTORE;
            case Type.FLOAT -> Opcodes.FSTORE;
            case Type.DOUBLE -> Opcodes.DSTORE;
            default -> Opcodes.ASTORE;
        };
    }

    private static int loadOp(int sort) {
        return storeOp(sort) - (Opcodes.ISTORE - Opcodes.ILOAD);
    }
}
