package legacyconnector.v1_7_10.codechicken.lib.asm;

import java.util.Set;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.commons.LocalVariablesSorter;

/** Renumbers the local variables of the given methods (of all, without a set) while a class is read. */
public class LocalVariablesSorterVisitor extends ClassVisitor {
    public Set<ObfMapping> methods;
    public String owner;

    public LocalVariablesSorterVisitor(Set<ObfMapping> methods, ClassVisitor cv) {
        super(Opcodes.ASM9, cv); // was ASM4, which refuses the classes of today
        this.methods = methods;
    }

    public LocalVariablesSorterVisitor(ClassVisitor cv) {
        this(null, cv);
    }

    @Override
    public void visit(int version, int access, String name, String signature, String superName, String[] interfaces) {
        super.visit(version, access, name, signature, superName, interfaces);
        this.owner = name;
    }

    @Override
    public MethodVisitor visitMethod(int access, String name, String desc, String signature, String[] exceptions) {
        MethodVisitor mv = this.cv.visitMethod(access, name, desc, signature, exceptions);
        boolean sort = this.methods == null || this.methods.contains(new ObfMapping(this.owner, name, desc));
        return sort ? new LocalVariablesSorter(access, desc, mv) : mv;
    }
}
