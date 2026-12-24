package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;

/** {@link OptiFineShaderProbes}: only a class that asks whether OptiFine shaders are on is routed to the layer's answer. */
class OptiFineShaderProbesTest {
    /** A class whose one method pushes the given strings (each popped) and then calls {@code Class.forName(last)} or {@code Package.getPackage}. */
    private static ClassNode jarClass(boolean forName, boolean getPackage, String... strings) {
        return jarClass(forName ? "net.optifine.Config" : null, "java/lang/Class", "forName", getPackage, strings);
    }

    private static ClassNode jarClass(String forNameOf, String forNameOwner, String forNameName, boolean getPackage, String... strings) {
        ClassWriter cw = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        cw.visit(Opcodes.V1_8, Opcodes.ACC_PUBLIC, "m/Probe", null, "java/lang/Object", null);
        MethodVisitor mv = cw.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "probe", "()V", null, null);
        mv.visitCode();
        for (String s : strings) {
            mv.visitLdcInsn(s);
            mv.visitInsn(Opcodes.POP);
        }
        if (forNameOf != null) {
            mv.visitLdcInsn(forNameOf);
            mv.visitMethodInsn(Opcodes.INVOKESTATIC, forNameOwner, forNameName, "(Ljava/lang/String;)Ljava/lang/Class;", false);
            mv.visitInsn(Opcodes.POP);
        }
        if (getPackage) {
            mv.visitLdcInsn("net.optifine");
            mv.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/Package", "getPackage", "(Ljava/lang/String;)Ljava/lang/Package;", false);
            mv.visitInsn(Opcodes.POP);
        }
        mv.visitInsn(Opcodes.RETURN);
        mv.visitMaxs(0, 0);
        mv.visitEnd();
        cw.visitEnd();
        ClassNode node = new ClassNode();
        new ClassReader(cw.toByteArray()).accept(node, 0);
        return node;
    }

    private static List<String> calls(ClassNode node) {
        List<String> out = new ArrayList<>();
        for (AbstractInsnNode in : node.methods.stream().filter(m -> m.name.equals("probe")).findFirst().orElseThrow().instructions) {
            if (in instanceof MethodInsnNode c) out.add(c.owner.substring(c.owner.lastIndexOf('/') + 1) + "." + c.name + c.desc);
            if (in instanceof LdcInsnNode l && l.cst instanceof String s && s.endsWith(".txt")) out.add("ldc " + s);
        }
        return out;
    }

    @Test
    void aShaderProbeGetsTheLayersAnswer() {
        ClassNode node = jarClass(true, false, "isShaders");
        assertEquals(1, OptiFineShaderProbes.apply(node));
        assertEquals(List.of("OptiFineShaderProbe.forName(Ljava/lang/String;Ljava/lang/Class;Z)Ljava/lang/Class;"), calls(node));
    }

    @Test
    void aShadersPresenceCheckGetsTheLayersAnswerAfterTheLayersOwnLookup() {
        // Class.forName the 1.20.1 call table had already sent to Early1201.classForName
        ClassNode node = jarClass("net.optifine.shaders.Shaders", "legacyconnector/v1_20_1/Early1201", "classForName", false);
        assertEquals(1, OptiFineShaderProbes.apply(node));
        assertEquals(List.of("OptiFineShaderProbe.layerForName(Ljava/lang/String;Ljava/lang/Class;Z)Ljava/lang/Class;"), calls(node));
    }

    @Test
    void aDefinedPackageLookupGoesToTheProbe() {
        ClassWriter cw = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        cw.visit(Opcodes.V1_8, Opcodes.ACC_PUBLIC, "m/Probe", null, "java/lang/Object", null);
        MethodVisitor mv = cw.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "probe", "(Ljava/lang/ClassLoader;)V", null, null);
        mv.visitCode();
        mv.visitVarInsn(Opcodes.ALOAD, 0);
        mv.visitLdcInsn("net.optifine");
        mv.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/lang/ClassLoader", "getDefinedPackage", "(Ljava/lang/String;)Ljava/lang/Package;", false);
        mv.visitInsn(Opcodes.POP);
        mv.visitInsn(Opcodes.RETURN);
        mv.visitMaxs(0, 0);
        mv.visitEnd();
        ClassNode node = new ClassNode();
        new ClassReader(cw.toByteArray()).accept(node, 0);
        assertEquals(1, OptiFineShaderProbes.apply(node));
        assertEquals(List.of("OptiFineShaderProbe.getDefinedPackage(Ljava/lang/ClassLoader;Ljava/lang/String;Ljava/lang/Class;)Ljava/lang/Package;"),
                calls(node));
    }

    @Test
    void aPresenceCheckIsLeftAlone() {
        // forName("net.optifine.Config") without asking isShaders / shaderPackLoaded: "is OptiFine installed?", which stays no
        ClassNode node = jarClass(true, false);
        assertEquals(0, OptiFineShaderProbes.apply(node));
        assertEquals(List.of("Class.forName(Ljava/lang/String;)Ljava/lang/Class;"), calls(node));
    }

    @Test
    void theSettingsFileAndPackageGoToTheProbe() {
        ClassNode node = jarClass(false, true, "optionsshaders.txt");
        assertEquals(2, OptiFineShaderProbes.apply(node)); // "net.optifine" is a probe constant too
        assertEquals(List.of("OptiFineShaderProbe.optionsShadersFile(Ljava/lang/Class;)Ljava/lang/String;",
                "OptiFineShaderProbe.getPackage(Ljava/lang/String;Ljava/lang/Class;)Ljava/lang/Package;"), calls(node));
    }

    @Test
    void aPackageLookupOfAnotherPackageIsLeftAlone() {
        ClassNode node = jarClass(null, null, null, false, "x");
        assertEquals(0, OptiFineShaderProbes.apply(node));
    }
}
