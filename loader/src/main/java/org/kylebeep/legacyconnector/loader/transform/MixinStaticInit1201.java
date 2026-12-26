package org.kylebeep.legacyconnector.loader.transform;

import java.util.ArrayList;
import java.util.List;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.FrameNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.LookupSwitchInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TableSwitchInsnNode;
import org.objectweb.asm.tree.TryCatchBlockNode;
import org.objectweb.asm.tree.VarInsnNode;
import org.objectweb.asm.tree.IincInsnNode;
import org.objectweb.asm.tree.analysis.Analyzer;
import org.objectweb.asm.tree.analysis.AnalyzerException;
import org.objectweb.asm.tree.analysis.BasicInterpreter;
import org.objectweb.asm.tree.analysis.BasicValue;
import org.objectweb.asm.tree.analysis.Frame;

/**
 * A mixin's static initializer becomes part of its target's, so one statement that fails there takes the game class with it, and with that the game: a cat
 * texture put into a map 1.21.1 no longer has (the map reads as null), a screen object whose class cannot load made while the loading screen's class starts.
 * Each statement that reads a stand-in (a soft link's, or the plain null of a removed member) or runs a mod's own code (whose class may hold one) runs in a
 * guarded method of its own: a failure is reported once and leaves out that statement, the others and the game class go on. The methods stay in the mixin and are merged with it.
 */
final class MixinStaticInit1201 {
    private static final String NAME = "lc$init$";

    private MixinStaticInit1201() {}

    /** @return the number of statements guarded */
    static int contain(ClassNode node) {
        if ((node.access & Opcodes.ACC_INTERFACE) != 0) return 0; // an interface mixin may not add private static methods
        MethodNode init = null;
        for (MethodNode m : node.methods) if (m.name.equals("<clinit>")) init = m;
        if (init == null || init.instructions == null || !risky(init.instructions.getFirst(), null)) return 0;
        List<AbstractInsnNode[]> statements = statements(node.name, init);
        int made = 0;
        for (AbstractInsnNode[] s : statements) {
            if (!risky(s[0], s[1].getNext())) continue;
            guard(node, init, s[0], s[1], made++);
        }
        return made;
    }

    private static boolean risky(AbstractInsnNode from, AbstractInsnNode end) {
        for (AbstractInsnNode in = from; in != null && in != end; in = in.getNext()) {
            if (in.getOpcode() == Opcodes.ACONST_NULL || in instanceof MethodInsnNode c && (c.owner.equals(SoftLink1201.RUNTIME) || modCode(c.owner))) return true;
        }
        return false;
    }

    /** A class that is neither Java's, the game's, the loader's nor the layer's: its constructor or method may reach a stand-in that throws. */
    static boolean modCode(String owner) {
        for (String p : List.of("java/", "javax/", "net/minecraft/", "net/neoforged/", "com/mojang/", "com/google/", "it/unimi/dsi/", "org/slf4j/", "org/apache/", "org/joml/",
                "org/lwjgl/", "org/spongepowered/", "com/llamalad7/", "org/kylebeep/legacyconnector/", "legacyconnector/")) if (owner.startsWith(p)) return false;
        return !owner.startsWith("[");
    }

    /** First and last instruction of each statement (from one empty stack to the next); the whole body as one where control flow or locals join them. */
    private static List<AbstractInsnNode[]> statements(String owner, MethodNode init) {
        List<AbstractInsnNode[]> out = new ArrayList<>();
        AbstractInsnNode first = init.instructions.getFirst(), last = init.instructions.getLast();
        while (last != null && last.getOpcode() != Opcodes.RETURN) last = last.getPrevious();
        if (last == null || last == first) return out;
        List<AbstractInsnNode[]> whole = List.<AbstractInsnNode[]>of(new AbstractInsnNode[] {first, last.getPrevious()});
        if (!init.tryCatchBlocks.isEmpty()) return whole;
        for (AbstractInsnNode in : init.instructions) {
            if (in instanceof JumpInsnNode || in instanceof TableSwitchInsnNode || in instanceof LookupSwitchInsnNode || in instanceof VarInsnNode || in instanceof IincInsnNode
                    || in.getOpcode() == Opcodes.ATHROW || in.getOpcode() == Opcodes.RETURN && in != last) return whole;
        }
        Frame<BasicValue>[] frames;
        try {
            // the sizes of the frames alone are wanted: a generous bound, the real one is computed when the class is written
            int stack = init.maxStack;
            init.maxStack = stack + 16;
            try {
                frames = new Analyzer<>(new BasicInterpreter()).analyze(owner, init);
            } finally {
                init.maxStack = stack;
            }
        } catch (AnalyzerException | RuntimeException e) {
            return whole;
        }
        AbstractInsnNode start = null;
        for (int i = 0; i < init.instructions.size(); i++) {
            AbstractInsnNode in = init.instructions.get(i);
            if (in == last) break;
            if (in.getOpcode() < 0) continue;
            if (frames[i] == null) return whole;
            if (start == null) start = in;
            Frame<BasicValue> after = null;
            for (int j = i + 1; j < init.instructions.size() && after == null; j++) if (init.instructions.get(j).getOpcode() >= 0) after = frames[j];
            if (after != null && after.getStackSize() == 0) {
                out.add(new AbstractInsnNode[] {start, in});
                start = null;
            }
        }
        return out;
    }

    private static void guard(ClassNode node, MethodNode init, AbstractInsnNode from, AbstractInsnNode to, int index) {
        // the name says which mixin it is: two mixins of one target must not overwrite each other's
        String name = NAME + Integer.toHexString(node.name.hashCode()) + "$" + index;
        MethodNode m = new MethodNode(Opcodes.ACC_PRIVATE | Opcodes.ACC_STATIC | Opcodes.ACC_SYNTHETIC, name, "()V", null, null);
        init.instructions.insertBefore(from, new MethodInsnNode(Opcodes.INVOKESTATIC, node.name, name, "()V", false));
        LabelNode start = new LabelNode(), end = new LabelNode(), handler = new LabelNode();
        m.instructions.add(start);
        for (AbstractInsnNode in = from, next; in != null; in = next) {
            next = in == to ? null : in.getNext();
            init.instructions.remove(in);
            m.instructions.add(in);
            // written from a method now, not from the initializer: such a field cannot be final
            if (in instanceof FieldInsnNode f && f.getOpcode() == Opcodes.PUTSTATIC && f.owner.equals(node.name)) {
                for (FieldNode own : node.fields) if (own.name.equals(f.name) && own.desc.equals(f.desc)) own.access &= ~Opcodes.ACC_FINAL;
            }
        }
        m.instructions.add(end);
        m.instructions.add(new InsnNode(Opcodes.RETURN));
        m.instructions.add(handler);
        m.instructions.add(new FrameNode(Opcodes.F_FULL, 0, new Object[0], 1, new Object[] {"java/lang/Throwable"}));
        m.instructions.add(new LdcInsnNode(node.name));
        m.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, SoftLink1201.RUNTIME, "initFailed", "(Ljava/lang/Throwable;Ljava/lang/String;)V", false));
        m.instructions.add(new InsnNode(Opcodes.RETURN));
        m.tryCatchBlocks.addAll(init.tryCatchBlocks);
        init.tryCatchBlocks.clear();
        m.tryCatchBlocks.add(new TryCatchBlockNode(start, end, handler, "java/lang/Throwable"));
        m.maxStack = Math.max(init.maxStack, 2);
        m.maxLocals = init.maxLocals;
        node.methods.add(m);
    }
}
