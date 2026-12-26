package legacyconnector.v1_7_10.codechicken.lib.asm;

import java.util.Objects;
import legacyconnector.v1_7_10.cpw.mods.fml.common.asm.transformers.deobf.FMLDeobfuscatingRemapper;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.FieldVisitor;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.commons.Remapper;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;

/**
 * CodeChickenLib's name of a class, field or method (owner with slashes, name, descriptor; the last two empty for a class). The library translates it
 * between the names of a development and an obfuscated game; translated classes carry one set of names only, so both directions answer the same mapping.
 */
public class ObfMapping {
    /** A remapper to the obfuscated names, which is the identity here (as {@link FMLDeobfuscatingRemapper} is). */
    public static class ObfRemapper extends Remapper {
        @Override
        public String map(String typeName) {
            return FMLDeobfuscatingRemapper.INSTANCE.unmap(typeName);
        }

        public String unmap(String typeName) {
            return FMLDeobfuscatingRemapper.INSTANCE.map(typeName);
        }

        public boolean isObf(String typeName) {
            return !typeName.equals(map(typeName)) || !typeName.equals(unmap(typeName));
        }
    }

    public static ObfRemapper obfMapper = new ObfRemapper();
    /** Only set in a development environment, which a translated mod is never told it runs in. */
    public static Remapper mcpMapper;
    /** The production answer, as {@code LaunchClassLoader.getClassBytes("net.minecraft.world.World")} gives it. */
    public static final boolean obfuscated = true;

    public String s_owner;
    public String s_name;
    public String s_desc;

    public ObfMapping(String owner) {
        this(owner, "", "");
    }

    public ObfMapping(String owner, String name, String desc) {
        if (owner.indexOf('.') >= 0) throw new IllegalArgumentException(owner);
        s_owner = owner;
        s_name = name;
        s_desc = desc;
    }

    /** The same member in another owner. */
    public ObfMapping(ObfMapping member, String owner) {
        this(owner, member.s_name, member.s_desc);
    }

    public static void loadMCPRemapper() {
        // no MCP tables to load: names are never translated between a development and a production game here
    }

    /** Reads {@code owner}, {@code owner.name(desc)}, {@code owner.name desc} or {@code owner.name:desc}. */
    public static ObfMapping fromDesc(String s) {
        int dot = s.lastIndexOf('.');
        if (dot < 0) return new ObfMapping(s);
        String owner = s.substring(0, dot);
        String member = s.substring(dot + 1);
        int paren = member.indexOf('(');
        if (paren >= 0) return new ObfMapping(owner, member.substring(0, paren), member.substring(paren));
        int sep = member.indexOf(' ') >= 0 ? member.indexOf(' ') : member.indexOf(':');
        return sep < 0 ? new ObfMapping(owner, member, "") : new ObfMapping(owner, member.substring(0, sep), member.substring(sep + 1));
    }

    public ObfMapping subclass(String owner) {
        return new ObfMapping(this, owner);
    }

    public ObfMapping copy() {
        return new ObfMapping(s_owner, s_name, s_desc);
    }

    public boolean isClass() {
        return s_name.isEmpty();
    }

    public boolean isMethod() {
        return s_desc.indexOf('(') >= 0;
    }

    public boolean isField() {
        return !isClass() && !isMethod();
    }

    public boolean isClass(String name) {
        return s_owner.equals(name.replace('.', '/'));
    }

    public boolean matches(String name, String desc) {
        return s_name.equals(name) && s_desc.equals(desc);
    }

    public boolean matches(MethodNode node) {
        return matches(node.name, node.desc);
    }

    public boolean matches(FieldNode node) {
        return matches(node.name, node.desc);
    }

    public boolean matches(MethodInsnNode insn) {
        return s_owner.equals(insn.owner) && matches(insn.name, insn.desc);
    }

    public boolean matches(FieldInsnNode insn) {
        return s_owner.equals(insn.owner) && matches(insn.name, insn.desc);
    }

    public AbstractInsnNode toInsn(int opcode) {
        if (isClass()) return new TypeInsnNode(opcode, s_owner);
        if (isMethod()) return new MethodInsnNode(opcode, s_owner, s_name, s_desc, opcode == Opcodes.INVOKEINTERFACE);
        return new FieldInsnNode(opcode, s_owner, s_name, s_desc);
    }

    public void visitTypeInsn(MethodVisitor mv, int opcode) {
        mv.visitTypeInsn(opcode, s_owner);
    }

    public void visitMethodInsn(MethodVisitor mv, int opcode) {
        mv.visitMethodInsn(opcode, s_owner, s_name, s_desc, opcode == Opcodes.INVOKEINTERFACE);
    }

    public void visitFieldInsn(MethodVisitor mv, int opcode) {
        mv.visitFieldInsn(opcode, s_owner, s_name, s_desc);
    }

    public MethodVisitor visitMethod(ClassVisitor visitor, int access, String[] exceptions) {
        return visitor.visitMethod(access, s_name, s_desc, null, exceptions);
    }

    public FieldVisitor visitField(ClassVisitor visitor, int access, Object value) {
        return visitor.visitField(access, s_name, s_desc, null, value);
    }

    /** Renames this mapping in place with the remapper (null leaves it). */
    public ObfMapping map(Remapper mapper) {
        if (mapper == null) return this;
        boolean method = isMethod();
        String name = isClass() ? s_name : method ? mapper.mapMethodName(s_owner, s_name, s_desc) : mapper.mapFieldName(s_owner, s_name, s_desc);
        if (!s_desc.isEmpty()) s_desc = method ? mapper.mapMethodDesc(s_desc) : mapper.mapDesc(s_desc);
        s_owner = mapper.mapType(s_owner);
        s_name = name;
        return this;
    }

    /** To the names of the running game. */
    public ObfMapping toRuntime() {
        return map(mcpMapper);
    }

    /** To the names classes have while they are loaded. */
    public ObfMapping toClassloading() {
        return obfMapper.isObf(s_owner) ? map(obfMapper) : this;
    }

    public String javaClass() {
        return s_owner.replace('/', '.');
    }

    public String methodDesc() {
        return s_owner + "." + s_name + s_desc;
    }

    public String fieldDesc() {
        return s_owner + "." + s_name + ":" + s_desc;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof ObfMapping m && s_owner.equals(m.s_owner) && s_name.equals(m.s_name) && s_desc.equals(m.s_desc);
    }

    @Override
    public int hashCode() {
        return Objects.hash(s_owner, s_name, s_desc);
    }

    @Override
    public String toString() {
        String text = isClass() ? s_owner : s_desc.isEmpty() ? s_owner + "." + s_name : isMethod() ? methodDesc() : fieldDesc();
        return "[" + text + "]";
    }
}
