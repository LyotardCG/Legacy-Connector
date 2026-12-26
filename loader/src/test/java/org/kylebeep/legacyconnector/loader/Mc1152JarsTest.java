package org.kylebeep.legacyconnector.loader;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.kylebeep.legacyconnector.loader.transform.ForwardStage;

/** Recognition of Forge 1.15.2 jars ({@link Mc1152Jars}): source version 1.15.2, hosted as 1.20.1 after forward stages A0 to C. */
class Mc1152JarsTest {
    @TempDir
    Path dir;

    @AfterEach
    void clearSwitch() {
        System.clearProperty(LoaderFlags.MC1152.property());
    }

    private static String toml(String loaderVersion, String forgeRange, String mcRange) {
        StringBuilder sb = new StringBuilder();
        sb.append("modLoader=\"javafml\"\n");
        if (loaderVersion != null) sb.append("loaderVersion=\"").append(loaderVersion).append("\"\n");
        sb.append("license=\"MIT\"\n[[mods]]\nmodId=\"examplemod\"\nversion=\"1.0\"\ndisplayName=\"Example\"\n");
        if (forgeRange != null) sb.append("[[dependencies.examplemod]]\nmodId=\"forge\"\nmandatory=true\nversionRange=\"").append(forgeRange).append("\"\n");
        if (mcRange != null) sb.append("[[dependencies.examplemod]]\nmodId=\"minecraft\"\nmandatory=true\nversionRange=\"").append(mcRange).append("\"\n");
        return sb.toString();
    }

    private Path jar(String name, String toml, String classRef) throws IOException {
        Path p = dir.resolve(name);
        Files.createDirectories(p.getParent());
        try (ZipOutputStream out = new ZipOutputStream(Files.newOutputStream(p))) {
            out.putNextEntry(new ZipEntry("META-INF/mods.toml"));
            out.write(toml.getBytes(StandardCharsets.UTF_8));
            out.closeEntry();
            out.putNextEntry(new ZipEntry("example/Example.class"));
            out.write(exampleClass(classRef == null ? "net/minecraft/item/Item" : classRef, null));
            out.closeEntry();
        }
        return p;
    }

    /** A class that references {@code classRef} (a class entry: {@code new}) and holds {@code string} only as a string constant, if given. */
    private static byte[] exampleClass(String classRef, String string) {
        org.objectweb.asm.ClassWriter cw = new org.objectweb.asm.ClassWriter(0);
        cw.visit(org.objectweb.asm.Opcodes.V1_8, org.objectweb.asm.Opcodes.ACC_PUBLIC, "example/Example", null, "java/lang/Object", null);
        org.objectweb.asm.MethodVisitor mv = cw.visitMethod(org.objectweb.asm.Opcodes.ACC_STATIC, "make", "()Ljava/lang/Object;", null, null);
        mv.visitCode();
        if (string != null) {
            mv.visitLdcInsn(string);
            mv.visitInsn(org.objectweb.asm.Opcodes.POP);
        }
        mv.visitTypeInsn(org.objectweb.asm.Opcodes.NEW, classRef);
        mv.visitInsn(org.objectweb.asm.Opcodes.ARETURN);
        mv.visitMaxs(1, 0);
        mv.visitEnd();
        cw.visitEnd();
        return cw.toByteArray();
    }

    private static LegacyJar inspect(Path p) throws IOException {
        try (ZipFile zip = new ZipFile(p.toFile())) {
            return LegacyJarInspector.inspectForge1201(zip, p);
        }
    }

    @Test
    void minecraftRangeOf1152IsA1152Jar() throws IOException {
        LegacyJar j = inspect(jar("a.jar", toml("[31,)", "[31,)", "[1.15.2,1.16)"), null));
        assertNotNull(j);
        assertEquals(LegacyVersion.V1_20_1, j.version);
        assertEquals(LegacyVersion.V1_15_2, j.sourceVersion);
        assertTrue(j.versionEvidence.startsWith("Minecraft 1.15.2, mods.toml depends on minecraft [1.15.2,1.16)"), j.versionEvidence);
        assertEquals(List.of("1.15.2", "1.16.5", "1.17.1", "1.18.2", "1.19.2", "1.20.1"),
                ForwardStage.chainFrom("1.15.2").stream().map(ForwardStage::source).toList());
    }

    @Test
    void classesOf115SpeakWhenNothingIsDeclared() throws IOException {
        LegacyJar j = inspect(jar("b.jar", toml("[31,)", null, null), "net/minecraft/util/math/Vec3d"));
        assertEquals(LegacyVersion.V1_15_2, j.sourceVersion);
        assertTrue(j.versionEvidence.contains("net.minecraft.util.math.Vec3d"), j.versionEvidence);
        // a lax Forge range alone is a 1.16 build as often as a 1.15 one
        assertNotEquals(LegacyVersion.V1_15_2, inspect(jar("c.jar", toml("[31,)", null, null), "net/minecraft/item/Item")).sourceVersion);
    }

    @Test
    void a116ClassOrRangeKeepsTheJarOnThe1165Rule() throws IOException {
        // a 1.16 build that kept its 1.15 template's range, and a range that holds 1.16 too, are 1.16.5 jars
        assertEquals(LegacyVersion.V1_16_5, inspect(jar("t.jar", toml("[31,)", "[31,)", "[1.15.2]"), "net/minecraft/block/AbstractBlock")).sourceVersion);
        assertNotEquals(LegacyVersion.V1_15_2, inspect(jar("v.jar", toml("[36,)", null, "[1.16.5,1.17)"), null)).sourceVersion);
    }

    @Test
    void aRangeHolding116TooIsDecidedByTheClasses() throws IOException {
        // [1.15.2,1.16] includes 1.16 itself, [1.15,) everything after: 1.15 classes make it a 1.15.2 jar, none leave it to the 1.16.5 rule
        LegacyJar j = inspect(jar("r.jar", toml("[31,)", "[31,)", "[1.15.2,1.16]"), "net/minecraft/util/math/Vec3d"));
        assertEquals(LegacyVersion.V1_15_2, j.sourceVersion);
        assertTrue(j.versionEvidence.contains("allows minecraft [1.15.2,1.16]"), j.versionEvidence);
        assertNotEquals(LegacyVersion.V1_15_2, inspect(jar("s.jar", toml("[31,)", null, "[1.15,)"), "net/minecraft/item/Item")).sourceVersion);
    }

    @Test
    void aRemoved115SrgMethodIsEvidence() throws IOException {
        // a HUD mod that names no 1.15-only class but draws with FontRenderer.drawStringWithShadow(String, ...) (func_175063_a; 1.16 has another id)
        Path p = dir.resolve("hud.jar");
        try (ZipOutputStream out = new ZipOutputStream(Files.newOutputStream(p))) {
            out.putNextEntry(new ZipEntry("META-INF/mods.toml"));
            out.write(toml("[31,)", null, null).getBytes(StandardCharsets.UTF_8));
            out.closeEntry();
            org.objectweb.asm.ClassWriter cw = new org.objectweb.asm.ClassWriter(0);
            cw.visit(org.objectweb.asm.Opcodes.V1_8, org.objectweb.asm.Opcodes.ACC_PUBLIC, "example/Hud", null, "java/lang/Object", null);
            org.objectweb.asm.MethodVisitor mv = cw.visitMethod(org.objectweb.asm.Opcodes.ACC_STATIC, "draw", "(Lnet/minecraft/client/gui/FontRenderer;)V", null, null);
            mv.visitCode();
            mv.visitVarInsn(org.objectweb.asm.Opcodes.ALOAD, 0);
            mv.visitLdcInsn("hi");
            mv.visitInsn(org.objectweb.asm.Opcodes.FCONST_0);
            mv.visitInsn(org.objectweb.asm.Opcodes.FCONST_0);
            mv.visitInsn(org.objectweb.asm.Opcodes.ICONST_M1);
            mv.visitMethodInsn(org.objectweb.asm.Opcodes.INVOKEVIRTUAL, "net/minecraft/client/gui/FontRenderer", "func_175063_a", "(Ljava/lang/String;FFI)I", false);
            mv.visitInsn(org.objectweb.asm.Opcodes.POP);
            mv.visitInsn(org.objectweb.asm.Opcodes.RETURN);
            mv.visitMaxs(5, 1);
            mv.visitEnd();
            cw.visitEnd();
            out.putNextEntry(new ZipEntry("example/Hud.class"));
            out.write(cw.toByteArray());
            out.closeEntry();
        }
        LegacyJar j = inspect(p);
        assertEquals(LegacyVersion.V1_15_2, j.sourceVersion);
        assertTrue(j.versionEvidence.contains("func_175063_a"), j.versionEvidence);
    }

    @Test
    void aFireworkMadeInAnyWorldIsEvidence() throws IOException {
        for (String world : new String[] {"net/minecraft/world/World", "net/minecraft/client/world/ClientWorld"}) {
            Path p = dir.resolve(world.substring(world.lastIndexOf('/') + 1) + ".jar");
            try (ZipOutputStream out = new ZipOutputStream(Files.newOutputStream(p))) {
                out.putNextEntry(new ZipEntry("META-INF/mods.toml"));
                out.write(toml("[31,)", null, null).getBytes(StandardCharsets.UTF_8));
                out.closeEntry();
                org.objectweb.asm.ClassWriter cw = new org.objectweb.asm.ClassWriter(0);
                cw.visit(org.objectweb.asm.Opcodes.V1_8, org.objectweb.asm.Opcodes.ACC_PUBLIC, "example/Confetti", null, "java/lang/Object", null);
                org.objectweb.asm.MethodVisitor mv = cw.visitMethod(org.objectweb.asm.Opcodes.ACC_STATIC, "f", "()V", null, null);
                mv.visitCode();
                mv.visitMethodInsn(org.objectweb.asm.Opcodes.INVOKESPECIAL, "net/minecraft/client/particle/FireworkParticle$Starter", "<init>",
                        "(L" + world + ";DDDDDDLnet/minecraft/client/particle/ParticleManager;Lnet/minecraft/nbt/CompoundNBT;)V", false);
                mv.visitInsn(org.objectweb.asm.Opcodes.RETURN);
                mv.visitMaxs(20, 0);
                mv.visitEnd();
                cw.visitEnd();
                out.putNextEntry(new ZipEntry("example/Confetti.class"));
                out.write(cw.toByteArray());
                out.closeEntry();
            }
            assertEquals(world.endsWith("/World"), inspect(p).sourceVersion == LegacyVersion.V1_15_2, world);
        }
    }

    @Test
    void switchedOffHandsTheJarToThe1165Rule() throws IOException {
        System.setProperty(LoaderFlags.MC1152.property(), "false");
        LegacyJar j = inspect(jar("w.jar", toml("[31,)", "[31,)", "[1.15.2,1.16)"), "net/minecraft/item/Item"));
        assertTrue(j == null || j.sourceVersion != LegacyVersion.V1_15_2);
    }

    /** A range open to 1.16 and classes 1.16 kept: asking the server starting event for the commands is Forge 31 and older. */
    @Test
    void theOldCommandDispatcherIsEvidence() throws IOException {
        for (boolean own : new boolean[] {false, true}) {
            Path p = dir.resolve(own + ".jar");
            try (ZipOutputStream out = new ZipOutputStream(Files.newOutputStream(p))) {
                out.putNextEntry(new ZipEntry("META-INF/mods.toml"));
                out.write(toml("[29,)", null, "[1.15,)").getBytes(StandardCharsets.UTF_8));
                out.closeEntry();
                org.objectweb.asm.ClassWriter cw = new org.objectweb.asm.ClassWriter(0);
                cw.visit(org.objectweb.asm.Opcodes.V1_8, org.objectweb.asm.Opcodes.ACC_PUBLIC, "example/Own", null, "java/lang/Object", null);
                org.objectweb.asm.MethodVisitor mv = cw.visitMethod(org.objectweb.asm.Opcodes.ACC_STATIC, "f", "()V", null, null);
                mv.visitCode();
                mv.visitInsn(org.objectweb.asm.Opcodes.ACONST_NULL);
                mv.visitMethodInsn(org.objectweb.asm.Opcodes.INVOKEVIRTUAL, own ? "example/Commands" : "net/minecraftforge/fml/event/server/FMLServerStartingEvent",
                        "getCommandDispatcher", "()Lcom/mojang/brigadier/CommandDispatcher;", false);
                mv.visitInsn(org.objectweb.asm.Opcodes.POP);
                mv.visitInsn(org.objectweb.asm.Opcodes.RETURN);
                mv.visitMaxs(1, 0);
                mv.visitEnd();
                cw.visitEnd();
                out.putNextEntry(new ZipEntry("example/Own.class"));
                out.write(cw.toByteArray());
                out.closeEntry();
            }
            if (own) assertNotEquals(LegacyVersion.V1_15_2, inspect(p).sourceVersion);
            else assertEquals(LegacyVersion.V1_15_2, inspect(p).sourceVersion);
        }
    }
}
