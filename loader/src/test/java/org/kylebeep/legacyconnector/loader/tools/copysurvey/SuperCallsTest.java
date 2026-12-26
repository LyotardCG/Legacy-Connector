package org.kylebeep.legacyconnector.loader.tools.copysurvey;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

/** Which stubs a translated jar only reaches as {@code super.x()} from its own x. */
class SuperCallsTest {
    private static final String SHIM = "legacyconnector/v1_12_2/net/minecraft/block/Block";
    private static final String HELPER = "legacyconnector_synth/v1_12_2/net/minecraft/block/Block$$Missing";
    private static final String SYNTH = "legacyconnector_synth/v1_12_2/net/minecraft/block/BlockThing";

    @Test
    void superCallsFromTheOverrideAreToldApart(@TempDir Path dir) throws Exception {
        ClassWriter cw = new ClassWriter(0);
        cw.visit(Opcodes.V1_8, Opcodes.ACC_PUBLIC, "mod/Thing", null, SYNTH, null);
        method(cw, "onTick", "()V", Opcodes.INVOKESTATIC, HELPER, "super$onTick", "(L" + SHIM + ";)V");
        method(cw, "onFall", "()V", Opcodes.INVOKESTATIC, HELPER, "super$onFall", "(L" + SHIM + ";)V");
        method(cw, "other", "()V", Opcodes.INVOKESTATIC, HELPER, "onFall", "(L" + SHIM + ";)V");
        method(cw, "onAdded", "()V", Opcodes.INVOKESPECIAL, SYNTH, "onAdded", "()V");
        method(cw, "elsewhere", "()V", Opcodes.INVOKESPECIAL, SYNTH, "onRemoved", "()V");
        method(cw, "make", "()V", Opcodes.INVOKESTATIC, HELPER, "static$make", "()V");
        Path jar = dir.resolve("mod.jar");
        try (ZipOutputStream zip = new ZipOutputStream(Files.newOutputStream(jar))) {
            zip.putNextEntry(new ZipEntry("mod/Thing.class"));
            zip.write(cw.toByteArray());
        }
        Set<String> stubbed = Set.of(SHIM + ".onTick()V", SHIM + ".onFall()V", SHIM + ".make()V", SYNTH + ".onAdded()V", SYNTH + ".onRemoved()V");
        assertEquals(Set.of(SHIM + ".onTick()V", SYNTH + ".onAdded()V"), SuperCalls.only(jar, stubbed));
    }

    private static void method(ClassWriter cw, String name, String desc, int op, String owner, String called, String calledDesc) {
        MethodVisitor mv = cw.visitMethod(Opcodes.ACC_PUBLIC, name, desc, null, null);
        mv.visitCode();
        if (!calledDesc.startsWith("()") || op == Opcodes.INVOKESPECIAL) mv.visitVarInsn(Opcodes.ALOAD, 0);
        mv.visitMethodInsn(op, owner, called, calledDesc, false);
        mv.visitInsn(Opcodes.RETURN);
        mv.visitMaxs(1, 1);
        mv.visitEnd();
    }
}
