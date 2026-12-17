package org.kylepitcock.legacyconnector.loader;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;

/** A coremod's DummyModContainer is a mod id of its own; CodeChickenCore's takes it from a ".info" file, not from {@code ModMetadata.modId}. */
class CoreModContainerIdTest {

    @Test
    void idPassedToGetMetadataForIdCountsAsInstalled(@TempDir Path dir) throws Exception {
        ClassWriter cw = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        cw.visit(Opcodes.V1_8, Opcodes.ACC_PUBLIC, "example/CoreContainer", null, "cpw/mods/fml/common/DummyModContainer", null);
        var mv = cw.visitMethod(Opcodes.ACC_PUBLIC, "<init>", "()V", null, null);
        mv.visitCode();
        mv.visitLdcInsn("/example.info");
        mv.visitLdcInsn("ExampleCore");
        mv.visitInsn(Opcodes.ACONST_NULL);
        mv.visitMethodInsn(Opcodes.INVOKESTATIC, "cpw/mods/fml/common/MetadataCollection", "getMetadataForId", "(Ljava/lang/String;Ljava/util/Map;)V", false);
        mv.visitInsn(Opcodes.RETURN);
        mv.visitMaxs(0, 0);
        mv.visitEnd();
        var id = cw.visitMethod(Opcodes.ACC_PUBLIC, "getModId", "()Ljava/lang/String;", null, null);
        id.visitCode();
        id.visitLdcInsn("ExampleCore-2");
        id.visitInsn(Opcodes.ARETURN);
        id.visitMaxs(0, 0);
        id.visitEnd();
        cw.visitEnd();
        Path path = dir.resolve("core.jar");
        try (ZipOutputStream out = new ZipOutputStream(Files.newOutputStream(path))) {
            out.putNextEntry(new ZipEntry("example/CoreContainer.class"));
            out.write(cw.toByteArray());
            out.closeEntry();
        }
        LegacyJar jar = new LegacyJar(path);
        jar.coreModClass = "example.Plugin";
        try (ZipFile zip = new ZipFile(path.toFile())) {
            LegacyJarInspector.addCoreModContainerIds(zip, jar);
        }
        assertEquals(List.of("ExampleCore", "ExampleCore-2"), jar.containerModIds);
    }
}
