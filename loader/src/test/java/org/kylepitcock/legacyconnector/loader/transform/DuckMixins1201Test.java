package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.ClassNode;

/**
 * A duck mixin onto a library class mixins cannot reach (Flywheel's {@code Matrix4fMixin implements MatrixWrite} on what is JOML's Matrix4f now): the
 * mod's {@code ((Duck) matrix).value()} must run the mixin's body against the object, its shadow field read answered by the table's row.
 */
class DuckMixins1201Test {
    private static final String TARGET = "org/joml/DuckTarget";
    private static final String HELPER = "x/DuckHelper";
    private static final String ITF = "x/Duck";
    private static final String MIXIN = "x/DuckMixin";
    private static final String CALLER = "x/DuckCaller";

    private static byte[] target() {
        ClassWriter w = new ClassWriter(ClassWriter.COMPUTE_FRAMES | ClassWriter.COMPUTE_MAXS);
        w.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, TARGET, null, "java/lang/Object", null);
        w.visitField(Opcodes.ACC_PUBLIC, "a", "F", null, null).visitEnd();
        MethodVisitor c = w.visitMethod(Opcodes.ACC_PUBLIC, "<init>", "()V", null, null);
        c.visitCode();
        c.visitVarInsn(Opcodes.ALOAD, 0);
        c.visitMethodInsn(Opcodes.INVOKESPECIAL, "java/lang/Object", "<init>", "()V", false);
        c.visitInsn(Opcodes.RETURN);
        c.visitMaxs(0, 0);
        c.visitEnd();
        w.visitEnd();
        return w.toByteArray();
    }

    /** The table's helper: reads the field its own way (twice the value, so the test sees the helper ran). */
    private static byte[] helper() {
        ClassWriter w = new ClassWriter(ClassWriter.COMPUTE_FRAMES | ClassWriter.COMPUTE_MAXS);
        w.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, HELPER, null, "java/lang/Object", null);
        MethodVisitor m = w.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "getA", "(L" + TARGET + ";)F", null, null);
        m.visitCode();
        m.visitVarInsn(Opcodes.ALOAD, 0);
        m.visitFieldInsn(Opcodes.GETFIELD, TARGET, "a", "F");
        m.visitLdcInsn(2f);
        m.visitInsn(Opcodes.FMUL);
        m.visitInsn(Opcodes.FRETURN);
        m.visitMaxs(0, 0);
        m.visitEnd();
        w.visitEnd();
        return w.toByteArray();
    }

    private static byte[] itf() {
        ClassWriter w = new ClassWriter(ClassWriter.COMPUTE_FRAMES | ClassWriter.COMPUTE_MAXS);
        w.visit(Opcodes.V17, Opcodes.ACC_PUBLIC | Opcodes.ACC_INTERFACE | Opcodes.ACC_ABSTRACT, ITF, null, "java/lang/Object", null);
        w.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_ABSTRACT, "value", "(F)F", null, null).visitEnd();
        w.visitEnd();
        return w.toByteArray();
    }

    /** {@code @Mixin(DuckTarget) abstract class DuckMixin implements Duck { @Shadow float a; public float value(float add) { return add > 0 ? a + add : a; } }} */
    private static byte[] mixin() {
        ClassWriter w = new ClassWriter(ClassWriter.COMPUTE_FRAMES | ClassWriter.COMPUTE_MAXS) {
            @Override
            protected String getCommonSuperClass(String a, String b) {
                return "java/lang/Object";
            }
        };
        w.visit(Opcodes.V17, Opcodes.ACC_PUBLIC | Opcodes.ACC_ABSTRACT, MIXIN, null, "java/lang/Object", new String[] {ITF});
        var ann = w.visitAnnotation("Lorg/spongepowered/asm/mixin/Mixin;", false);
        var arr = ann.visitArray("value");
        arr.visit(null, Type.getObjectType(TARGET));
        arr.visitEnd();
        ann.visitEnd();
        var f = w.visitField(Opcodes.ACC_PROTECTED, "a", "F", null, null);
        f.visitAnnotation("Lorg/spongepowered/asm/mixin/Shadow;", false).visitEnd();
        f.visitEnd();
        MethodVisitor m = w.visitMethod(Opcodes.ACC_PUBLIC, "value", "(F)F", null, null);
        m.visitCode();
        org.objectweb.asm.Label plain = new org.objectweb.asm.Label();
        m.visitVarInsn(Opcodes.FLOAD, 1);
        m.visitInsn(Opcodes.FCONST_0);
        m.visitInsn(Opcodes.FCMPL);
        m.visitJumpInsn(Opcodes.IFLE, plain);
        m.visitVarInsn(Opcodes.ALOAD, 0);
        m.visitFieldInsn(Opcodes.GETFIELD, MIXIN, "a", "F");
        m.visitVarInsn(Opcodes.FLOAD, 1);
        m.visitInsn(Opcodes.FADD);
        m.visitInsn(Opcodes.FRETURN);
        m.visitLabel(plain);
        m.visitVarInsn(Opcodes.ALOAD, 0);
        m.visitFieldInsn(Opcodes.GETFIELD, MIXIN, "a", "F");
        m.visitInsn(Opcodes.FRETURN);
        m.visitMaxs(0, 0);
        m.visitEnd();
        w.visitEnd();
        return w.toByteArray();
    }

    /** {@code static float call(Object o, float add) { return ((Duck) o).value(add); }} */
    private static byte[] caller() {
        ClassWriter w = new ClassWriter(ClassWriter.COMPUTE_FRAMES | ClassWriter.COMPUTE_MAXS);
        w.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, CALLER, null, "java/lang/Object", null);
        MethodVisitor m = w.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "call", "(Ljava/lang/Object;F)F", null, null);
        m.visitCode();
        m.visitVarInsn(Opcodes.ALOAD, 0);
        m.visitTypeInsn(Opcodes.CHECKCAST, ITF);
        m.visitVarInsn(Opcodes.FLOAD, 1);
        m.visitMethodInsn(Opcodes.INVOKEINTERFACE, ITF, "value", "(F)F", true);
        m.visitInsn(Opcodes.FRETURN);
        m.visitMaxs(0, 0);
        m.visitEnd();
        w.visitEnd();
        return w.toByteArray();
    }

    private static ClassNode node(byte[] b) {
        ClassNode n = new ClassNode();
        new ClassReader(b).accept(n, 0);
        return n;
    }

    @Test
    void theModsInterfaceCallRunsTheMixinsBodyOnTheLibraryObject() throws Exception {
        List<ClassNode> nodes = new ArrayList<>(List.of(node(itf()), node(mixin()), node(caller())));
        Map<String, Mc1201Tables.Call> calls = new HashMap<>();
        calls.put(TARGET + ".$get$a()F", new Mc1201Tables.Call(TARGET, "$get$a", "()F", HELPER, "getA", "(L" + TARGET + ";)F"));
        List<ClassNode> changed = new ArrayList<>();
        int n = DuckMixins1201.apply(nodes, calls, changed::add);
        assertTrue(n >= 3, "a copy, a call site and a cast: " + n);
        // Mixin refuses to load a mixin class as a plain class ("... is invalid"): nothing but the mixin itself may name it
        for (ClassNode c : nodes) {
            if (c.name.equals(MIXIN)) continue;
            for (var m : c.methods) for (var insn : m.instructions) {
                if (insn instanceof org.objectweb.asm.tree.MethodInsnNode call) assertTrue(!call.owner.equals(MIXIN), c.name + "." + m.name + " calls the mixin class");
                if (insn instanceof org.objectweb.asm.tree.TypeInsnNode t) assertTrue(!t.desc.equals(MIXIN), c.name + "." + m.name + " names the mixin class");
            }
        }
        Map<String, byte[]> classes = new HashMap<>();
        classes.put(TARGET.replace('/', '.'), target());
        classes.put(HELPER.replace('/', '.'), helper());
        for (ClassNode c : nodes) {
            ClassWriter w = new ClassWriter(0); // as the transformer writes them: frames and sizes as the pass left them
            c.accept(w);
            classes.put(c.name.replace('/', '.'), w.toByteArray());
        }
        ClassLoader loader = new ClassLoader(getClass().getClassLoader()) {
            @Override
            protected Class<?> findClass(String name) throws ClassNotFoundException {
                if (name.equals(MIXIN.replace('/', '.'))) throw new NoClassDefFoundError(name + " is invalid");
                byte[] b = classes.get(name);
                if (b == null) throw new ClassNotFoundException(name);
                return defineClass(name, b, 0, b.length);
            }
        };
        Object matrix = loader.loadClass(TARGET.replace('/', '.')).getConstructor().newInstance();
        matrix.getClass().getField("a").setFloat(matrix, 3f);
        var call = loader.loadClass(CALLER.replace('/', '.')).getMethod("call", Object.class, float.class);
        assertEquals(7f, (float) call.invoke(null, matrix, 1f), "helper (3 * 2) + 1");
        assertEquals(6f, (float) call.invoke(null, matrix, 0f), "the other branch: its frame names the target now");
    }

    @Test
    void aMixinOntoATransformableClassIsLeftAlone() {
        ClassNode m = node(mixin());
        ((Type) ((List<?>) m.invisibleAnnotations.get(0).values.get(1)).get(0)).getInternalName();
        m.invisibleAnnotations.get(0).values.set(1, List.of(Type.getObjectType("net/minecraft/world/level/Level")));
        List<ClassNode> nodes = new ArrayList<>(List.of(node(itf()), m, node(caller())));
        assertEquals(0, DuckMixins1201.apply(nodes, new HashMap<>(), c -> { }));
    }
}
