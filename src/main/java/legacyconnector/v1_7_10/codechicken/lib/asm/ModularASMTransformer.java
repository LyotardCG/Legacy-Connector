package legacyconnector.v1_7_10.codechicken.lib.asm;

import java.io.File;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Set;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.MethodNode;

/** CodeChickenLib's class transformer: a list of edits per class, each naming the member it works on. */
public class ModularASMTransformer {
    public HashMap<String, ClassNodeTransformerList> transformers = new HashMap<>();

    public void add(ClassNodeTransformer t) {
        this.transformers.computeIfAbsent(t.className(), k -> new ClassNodeTransformerList()).add(t);
    }

    /** The class with its edits; the same bytes for a class without any, null for none. */
    public byte[] transform(String name, byte[] bytes) {
        if (bytes == null) return null;
        ClassNodeTransformerList list = this.transformers.get(name);
        return list == null ? bytes : list.transform(bytes);
    }

    /** The edits of one class, in the order they were added. */
    public static class ClassNodeTransformerList {
        List<ClassNodeTransformer> transformers = new LinkedList<>();
        HashSet<ObfMapping> methodsToSort = new HashSet<>();

        public void add(ClassNodeTransformer t) {
            this.transformers.add(t);
            t.addMethodsToSort(this.methodsToSort);
        }

        public byte[] transform(byte[] bytes) {
            ClassNode node = new ClassNode();
            new ClassReader(bytes).accept(this.methodsToSort.isEmpty() ? node : new LocalVariablesSorterVisitor(this.methodsToSort, node), ClassReader.EXPAND_FRAMES);
            File dump = new File("asm/ccl_modular/" + node.name.replace('/', '#') + ".txt");
            try {
                int writeFlags = 0;
                for (ClassNodeTransformer t : this.transformers) {
                    t.transform(node);
                    writeFlags |= t.writeFlags;
                }
                bytes = ASMHelper.createBytes(node, writeFlags);
                if (ASMHelper.config.getTag("dump_asm").getBooleanValue(true)) ASMHelper.dump(bytes, dump, false, false);
                return bytes;
            } catch (RuntimeException e) {
                ASMHelper.dump(bytes, dump, false, false);
                throw e;
            }
        }
    }

    /** One edit of a class. */
    public abstract static class ClassNodeTransformer {
        /** The {@link ClassWriter} flags the edited class needs. */
        public int writeFlags;

        public ClassNodeTransformer(int writeFlags) {
            this.writeFlags = writeFlags;
        }

        public ClassNodeTransformer() {
            this(ClassWriter.COMPUTE_FRAMES | ClassWriter.COMPUTE_MAXS);
        }

        public abstract String className();

        public abstract void transform(ClassNode cnode);

        /** The methods whose local variables must be renumbered before the edit. */
        public void addMethodsToSort(Set<ObfMapping> set) {
        }
    }

    /** One edit of a method, which must be there. */
    public abstract static class MethodTransformer extends ClassNodeTransformer {
        public final ObfMapping method;

        public MethodTransformer(ObfMapping method) {
            this.method = method.toClassloading();
        }

        @Override
        public String className() {
            return this.method.javaClass();
        }

        @Override
        public void transform(ClassNode cnode) {
            MethodNode mv = ASMHelper.findMethod(this.method, cnode);
            if (mv == null) throw new RuntimeException("Method not found: " + this.method);
            try {
                transform(mv);
            } catch (Exception e) {
                throw new RuntimeException("Error transforming method: " + this.method, e);
            }
        }

        public abstract void transform(MethodNode mv);
    }

    /** Writes a method: a new one, or one that is there with its code thrown away. */
    public static class MethodWriter extends ClassNodeTransformer {
        public final int access;
        public final ObfMapping method;
        public final String[] exceptions;
        public InsnList list;

        public MethodWriter(int access, ObfMapping method) {
            this(access, method, null, (InsnList) null);
        }

        public MethodWriter(int access, ObfMapping method, InsnList list) {
            this(access, method, null, list);
        }

        public MethodWriter(int access, ObfMapping method, ASMBlock block) {
            this(access, method, null, block);
        }

        public MethodWriter(int access, ObfMapping method, String[] exceptions) {
            this(access, method, exceptions, (InsnList) null);
        }

        public MethodWriter(int access, ObfMapping method, String[] exceptions, InsnList list) {
            this.access = access;
            this.method = method.toClassloading();
            this.exceptions = exceptions;
            this.list = list;
        }

        public MethodWriter(int access, ObfMapping method, String[] exceptions, ASMBlock block) {
            this(access, method, exceptions, block.rawListCopy());
        }

        @Override
        public String className() {
            return this.method.javaClass();
        }

        @Override
        public void transform(ClassNode cnode) {
            MethodNode mv = ASMHelper.findMethod(this.method, cnode);
            if (mv == null) {
                mv = (MethodNode) this.method.visitMethod(cnode, this.access, this.exceptions);
            } else {
                mv.access = this.access;
                mv.instructions.clear();
                if (mv.localVariables != null) mv.localVariables.clear();
                if (mv.tryCatchBlocks != null) mv.tryCatchBlocks.clear();
            }
            write(mv);
        }

        public void write(MethodNode mv) {
            ASMHelper.logger.debug("Writing method {}", this.method);
            this.list.accept(mv);
        }
    }

    /** Inserts code before or behind every place of a method that matches; without a needle at its start or its end. */
    public static class MethodInjector extends MethodTransformer {
        public ASMBlock needle;
        public ASMBlock injection;
        public boolean before;

        public MethodInjector(ObfMapping method, ASMBlock needle, ASMBlock injection, boolean before) {
            super(method);
            this.needle = needle;
            this.injection = injection;
            this.before = before;
        }

        public MethodInjector(ObfMapping method, ASMBlock injection, boolean before) {
            this(method, null, injection, before);
        }

        public MethodInjector(ObfMapping method, InsnList needle, InsnList injection, boolean before) {
            this(method, new ASMBlock(needle), new ASMBlock(injection), before);
        }

        public MethodInjector(ObfMapping method, InsnList injection, boolean before) {
            this(method, null, new ASMBlock(injection), before);
        }

        @Override
        public void addMethodsToSort(Set<ObfMapping> set) {
            set.add(this.method);
        }

        @Override
        public void transform(MethodNode mv) {
            String where = this.before ? "before" : "after";
            if (this.needle == null) {
                ASMHelper.logger.debug("Injecting {} method {}", where, this.method);
                if (this.before) mv.instructions.insert(this.injection.rawListCopy());
                else mv.instructions.add(this.injection.rawListCopy());
                return;
            }
            for (InsnListSection key : InsnComparator.findN(mv.instructions, this.needle.list)) {
                ASMHelper.logger.debug("Injecting {} method {} @ {} - {}", where, this.method, key.start, key.end);
                ASMBlock inject = this.injection.copy().mergeLabels(this.needle.applyLabels(key));
                if (this.before) key.insertBefore(inject.list.list);
                else key.insert(inject.list.list);
            }
        }
    }

    /** Puts other code in every place of a method that matches. */
    public static class MethodReplacer extends MethodTransformer {
        public ASMBlock needle;
        public ASMBlock replacement;

        public MethodReplacer(ObfMapping method, ASMBlock needle, ASMBlock replacement) {
            super(method);
            this.needle = needle;
            this.replacement = replacement;
        }

        public MethodReplacer(ObfMapping method, InsnList needle, InsnList replacement) {
            this(method, new ASMBlock(needle), new ASMBlock(replacement));
        }

        @Override
        public void addMethodsToSort(Set<ObfMapping> set) {
            set.add(this.method);
        }

        @Override
        public void transform(MethodNode mv) {
            for (InsnListSection key : InsnComparator.findN(mv.instructions, this.needle.list)) {
                ASMHelper.logger.debug("Replacing method {} @ {} - {}", this.method, key.start, key.end);
                key.insert(this.replacement.copy().pullLabels(this.needle.applyLabels(key)).list.list);
            }
        }
    }

    /** Adds a field. */
    public static class FieldWriter extends ClassNodeTransformer {
        public final ObfMapping field;
        public final int access;
        public final Object value;

        public FieldWriter(int access, ObfMapping field, Object value) {
            this.field = field.toClassloading();
            this.access = access;
            this.value = value;
        }

        public FieldWriter(int access, ObfMapping field) {
            this(access, field, null);
        }

        @Override
        public String className() {
            return this.field.javaClass();
        }

        @Override
        public void transform(ClassNode cnode) {
            this.field.visitField(cnode, this.access, this.value);
        }
    }
}
