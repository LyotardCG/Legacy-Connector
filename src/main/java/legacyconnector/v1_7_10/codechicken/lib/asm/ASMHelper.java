package legacyconnector.v1_7_10.codechicken.lib.asm;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import legacyconnector.v1_7_10.codechicken.lib.config.ConfigFile;
import legacyconnector.v1_7_10.net.minecraft.launchwrapper.Launch;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.LocalVariableNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TryCatchBlockNode;
import org.objectweb.asm.util.ASMifier;
import org.objectweb.asm.util.Textifier;
import org.objectweb.asm.util.TraceClassVisitor;

/** CodeChickenLib's helpers around ASM's tree classes: reading and writing classes, finding members, cloning method bodies, printing a class to a file. */
public class ASMHelper {
    public static ConfigFile config = new ConfigFile(new File(Launch.minecraftHome, "config/CodeChickenLib.cfg"));
    public static Logger logger = LogManager.getLogger("CCL ASM");

    /** Something that can describe a class to a visitor. */
    public interface Acceptor {
        void accept(ClassVisitor cv) throws IOException;
    }

    public static MethodNode findMethod(ObfMapping method, ClassNode owner) {
        for (MethodNode m : owner.methods) if (method.matches(m)) return m;
        return null;
    }

    public static FieldNode findField(ObfMapping field, ClassNode owner) {
        for (FieldNode f : owner.fields) if (field.matches(f)) return f;
        return null;
    }

    public static ClassNode createClassNode(byte[] bytes) {
        return createClassNode(bytes, 0);
    }

    /** The class the bytes hold; nothing is loaded, so a class of the other side is read like any other. */
    public static ClassNode createClassNode(byte[] bytes, int flags) {
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, flags);
        return node;
    }

    public static byte[] createBytes(ClassNode node, int flags) {
        CC_ClassWriter writer = new CC_ClassWriter(flags);
        node.accept(writer);
        return writer.toByteArray();
    }

    public static Map<LabelNode, LabelNode> cloneLabels(InsnList insns) {
        return new InsnListSection(insns).cloneLabels();
    }

    public static InsnList cloneInsnList(InsnList insns) {
        return new InsnListSection(insns).copy().list;
    }

    public static InsnList cloneInsnList(Map<LabelNode, LabelNode> labels, InsnList insns) {
        return new InsnListSection(insns).copy(labels).list;
    }

    public static List<TryCatchBlockNode> cloneTryCatchBlocks(Map<LabelNode, LabelNode> labels, List<TryCatchBlockNode> blocks) {
        List<TryCatchBlockNode> out = new ArrayList<>();
        for (TryCatchBlockNode b : blocks) out.add(new TryCatchBlockNode(labels.get(b.start), labels.get(b.end), labels.get(b.handler), b.type));
        return out;
    }

    public static List<LocalVariableNode> cloneLocals(Map<LabelNode, LabelNode> labels, List<LocalVariableNode> locals) {
        List<LocalVariableNode> out = new ArrayList<>();
        for (LocalVariableNode l : locals) out.add(new LocalVariableNode(l.name, l.desc, l.signature, labels.get(l.start), labels.get(l.end), l.index));
        return out;
    }

    /** Gives {@code dst} the body and the annotations of {@code src}; it keeps its own name, descriptor and access. */
    public static void copy(MethodNode src, MethodNode dst) {
        Map<LabelNode, LabelNode> labels = cloneLabels(src.instructions);
        dst.instructions = cloneInsnList(labels, src.instructions);
        dst.tryCatchBlocks = src.tryCatchBlocks == null ? new ArrayList<>() : cloneTryCatchBlocks(labels, src.tryCatchBlocks);
        if (src.localVariables != null) dst.localVariables = cloneLocals(labels, src.localVariables);
        dst.visibleAnnotations = src.visibleAnnotations;
        dst.invisibleAnnotations = src.invisibleAnnotations;
        dst.visitMaxs(src.maxStack, src.maxLocals);
    }

    /** Replaces the body of the method in place. */
    public static void replaceMethod(MethodNode original, MethodNode replacement) {
        original.instructions.clear();
        if (original.localVariables != null) original.localVariables.clear();
        if (original.tryCatchBlocks != null) original.tryCatchBlocks.clear();
        replacement.accept(original);
    }

    public static String toString(InsnList insns) {
        return new InsnListSection(insns).toString();
    }

    /** The slot of the local variable with this name, or -1. */
    public static int getLocal(List<LocalVariableNode> locals, String name) {
        int slot = -1;
        for (LocalVariableNode l : locals) {
            if (!l.name.equals(name)) continue;
            if (slot >= 0) throw new RuntimeException("Duplicate local variable: " + name + " not coded to handle this scenario.");
            slot = l.index;
        }
        return slot;
    }

    /** Prints the class to a file, as text or as the ASM calls that build it, optionally without the parts that do not run and with sorted locals. */
    public static void dump(Acceptor acceptor, File file, boolean filterImportant, boolean sortLocals, boolean textify) {
        try {
            ClassNode node = new ClassNode();
            acceptor.accept(node);
            for (MethodNode m : node.methods) {
                if (filterImportant) removeUnimportant(m);
                if (sortLocals && m.localVariables != null) m.localVariables.sort(Comparator.comparingInt(l -> l.index));
            }
            File dir = file.getAbsoluteFile().getParentFile();
            if (!dir.isDirectory() && !dir.mkdirs()) throw new FileNotFoundException(dir.getPath());
            try (PrintWriter out = new PrintWriter(file)) {
                node.accept(new TraceClassVisitor(null, textify ? new Textifier() : new ASMifier(), out));
            }
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    private static void removeUnimportant(MethodNode m) {
        Set<LabelNode> keep = InsnComparator.getControlFlowLabels(m.instructions);
        // labels the method's tables name must stay for them to be printed
        for (TryCatchBlockNode b : m.tryCatchBlocks) keep.addAll(List.of(b.start, b.end, b.handler));
        if (m.localVariables != null) for (LocalVariableNode l : m.localVariables) keep.addAll(List.of(l.start, l.end));
        for (AbstractInsnNode insn : m.instructions.toArray()) if (!InsnComparator.insnImportant(insn, keep)) m.instructions.remove(insn);
    }

    public static void dump(Acceptor acceptor, File file, boolean filterImportant, boolean sortLocals) {
        dump(acceptor, file, filterImportant, sortLocals, config.getTag("textify").getBooleanValue(true));
    }

    public static void dump(byte[] bytes, File file, boolean filterImportant, boolean sortLocals) {
        dump(cv -> new ClassReader(bytes).accept(cv, ClassReader.EXPAND_FRAMES), file, filterImportant, sortLocals);
    }

    public static void dump(InputStream in, File file, boolean filterImportant, boolean sortLocals) {
        dump(cv -> new ClassReader(in).accept(cv, ClassReader.EXPAND_FRAMES), file, filterImportant, sortLocals);
    }

    public static void dump(ClassNode node, File file, boolean filterImportant, boolean sortLocals) {
        dump(node::accept, file, filterImportant, sortLocals);
    }
}
