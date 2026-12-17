package org.kylepitcock.legacyconnector.compat.rple;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Label;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;

/** Reads registrations out of small classes assembled here; the names follow the API, the colors and blocks are made up. */
class ColorJarsTest {
    private static final String API = "com/falsepattern/rple/api/common/";
    private static final String REGISTRY = API + "colorizer/RPLEBlockColorRegistry";
    private static final String COLORIZER = API + "colorizer/RPLEBlockColorizer";
    private static final String NAMED = API + "color/RPLENamedColor";
    private static final String DEFAULTS = "com/falsepattern/rple/internal/RPLEDefaultValues";
    private static final String DEFAULT_COLOR = API + "color/DefaultColor";
    private static final String GREY = API + "color/LightValueColor";

    @TempDir
    Path dir;

    private interface Body {
        void write(MethodVisitor mv);
    }

    private static byte[] type(String name, String superName, String method, String desc, Body body) {
        ClassWriter cw = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        cw.visit(Opcodes.V1_6, Opcodes.ACC_PUBLIC, name, null, superName, null);
        MethodVisitor mv = cw.visitMethod(Opcodes.ACC_STATIC, method, desc, null, null);
        mv.visitCode();
        body.write(mv);
        mv.visitInsn(Opcodes.RETURN);
        mv.visitMaxs(0, 0);
        mv.visitEnd();
        cw.visitEnd();
        return cw.toByteArray();
    }

    private static byte[] registrations(String name, Body body) {
        return type(name, "java/lang/Object", "register", "(L" + REGISTRY + ";)V", body);
    }

    private static void block(MethodVisitor mv, String id) {
        mv.visitVarInsn(Opcodes.ALOAD, 0);
        mv.visitLdcInsn(id);
        mv.visitMethodInsn(Opcodes.INVOKEINTERFACE, REGISTRY, "colorizeBlock", "(Ljava/lang/String;)L" + COLORIZER + ";", true);
    }

    private static void blockField(MethodVisitor mv, String owner, String field, int meta) {
        mv.visitVarInsn(Opcodes.ALOAD, 0);
        mv.visitFieldInsn(Opcodes.GETSTATIC, owner, field, "Lnet/minecraft/block/Block;");
        if (meta >= 0) mv.visitIntInsn(Opcodes.BIPUSH, meta);
        mv.visitMethodInsn(Opcodes.INVOKEINTERFACE, REGISTRY, "colorizeBlock",
                "(Lnet/minecraft/block/Block;" + (meta >= 0 ? "I" : "") + ")L" + COLORIZER + ";", true);
    }

    private static void color(MethodVisitor mv, String kind, int rgb) {
        mv.visitIntInsn(Opcodes.SIPUSH, rgb);
        mv.visitInsn(Opcodes.I2S);
        mv.visitMethodInsn(Opcodes.INVOKEINTERFACE, COLORIZER, kind, "(S)L" + COLORIZER + ";", true);
    }

    private static void named(MethodVisitor mv, String kind, String owner, String field) {
        mv.visitFieldInsn(Opcodes.GETSTATIC, owner, field, "L" + owner + ";");
        mv.visitMethodInsn(Opcodes.INVOKEINTERFACE, COLORIZER, kind, "(L" + NAMED + ";)L" + COLORIZER + ";", true);
    }

    private static void apply(MethodVisitor mv) {
        mv.visitMethodInsn(Opcodes.INVOKEINTERFACE, COLORIZER, "apply", "()V", true);
    }

    private static void constant(MethodVisitor mv, String owner, String name, int ordinal, int... ints) {
        mv.visitTypeInsn(Opcodes.NEW, owner);
        mv.visitInsn(Opcodes.DUP);
        mv.visitLdcInsn(name);
        mv.visitIntInsn(Opcodes.BIPUSH, ordinal);
        for (int i : ints) mv.visitIntInsn(Opcodes.SIPUSH, i);
        mv.visitMethodInsn(Opcodes.INVOKESPECIAL, owner, "<init>", "(Ljava/lang/String;I" + "I".repeat(ints.length) + ")V", false);
        mv.visitFieldInsn(Opcodes.PUTSTATIC, owner, name, "L" + owner + ";");
    }

    private Path jar(String name, Map<String, byte[]> classes) throws IOException {
        Path jar = dir.resolve(name);
        try (ZipOutputStream out = new ZipOutputStream(Files.newOutputStream(jar))) {
            for (var e : classes.entrySet()) {
                out.putNextEntry(new ZipEntry(e.getKey() + ".class"));
                out.write(e.getValue());
                out.closeEntry();
            }
        }
        return jar;
    }

    private void rpleJar() throws IOException {
        jar("z-rple.jar", Map.of(
                DEFAULTS, registrations(DEFAULTS, mv -> {
                    block(mv, "Mod:lamp:2");
                    color(mv, "brightness", 0x123);
                    apply(mv);
                    block(mv, "Mod:named");
                    named(mv, "brightness", DEFAULT_COLOR, "TEAL");
                    named(mv, "translucency", GREY, "LIGHT_VALUE_9");
                    apply(mv);
                    blockField(mv, "net/minecraft/init/Blocks", "field_1_a", -1);
                    color(mv, "brightness", 0xFFF);
                    apply(mv);
                }),
                DEFAULT_COLOR, type(DEFAULT_COLOR, "java/lang/Enum", "<clinit>", "()V", mv -> {
                    constant(mv, DEFAULT_COLOR, "FIRST", 0, 0xABC);
                    constant(mv, DEFAULT_COLOR, "TEAL", 1, 0x0AA);
                }),
                GREY, type(GREY, "java/lang/Enum", "<clinit>", "()V", mv -> constant(mv, GREY, "LIGHT_VALUE_9", 9))));
    }

    @Test
    void rplesDefaultsThenTheModsCalls() throws IOException {
        rpleJar();
        jar("a-mod.jar", Map.of(
                "mod/Colors", registrations("mod/Colors", mv -> {
                    block(mv, "Mod:lamp:2");
                    color(mv, "brightness", 0xF00);
                    apply(mv);
                    blockField(mv, "mod/Blocks", "glass", 5);
                    named(mv, "translucency", "mod/Tint", "ROSE");
                    apply(mv);
                    block(mv, "Mod:api");
                    named(mv, "brightness", DEFAULT_COLOR, "FIRST"); // a color of RPLE's jar
                    apply(mv);
                }),
                "mod/Tint", type("mod/Tint", "java/lang/Enum", "<clinit>", "()V", mv -> constant(mv, "mod/Tint", "ROSE", 0, 15, 2, 7))));
        ColorJars jars = ColorJars.scan(List.of(dir, dir.resolve("absent")), null);
        assertEquals("z-rple.jar", jars.rple.getFileName().toString());
        assertEquals(List.of("a-mod.jar"), jars.registering);
        assertEquals(0, jars.unreadable);
        assertEquals(Map.of("FIRST", 0xABC, "TEAL", 0x0AA), jars.palette); // RPLE's named colors, for the hosted API

        BlockColors.Table t = LightColors.table(jars.calls, (owner, field) -> owner.equals("mod/Blocks") && field.equals("glass") ? "Mod:glass" : null);
        assertEquals(0xF00, t.brightness.get("Mod:lamp").at(2)); // the mod's call comes after the defaults
        assertEquals(0x0AA, t.brightness.get("Mod:named").base());
        assertEquals(0x999, t.translucency.get("Mod:named").base());
        assertEquals(0xF27, t.translucency.get("Mod:glass").at(5));
        assertEquals(0xABC, t.brightness.get("Mod:api").base());
        assertEquals(1, t.unreadable); // vanilla's field
    }

    @Test
    void valuesMadeAtRunTimeAreLeftOut() throws IOException {
        jar("mod.jar", Map.of("mod/Colors", registrations("mod/Colors", mv -> {
            block(mv, "Mod:choice"); // brightness(x ? 1 : 2)
            Label other = new Label();
            Label end = new Label();
            mv.visitVarInsn(Opcodes.ALOAD, 0);
            mv.visitJumpInsn(Opcodes.IFNULL, other);
            mv.visitInsn(Opcodes.ICONST_1);
            mv.visitJumpInsn(Opcodes.GOTO, end);
            mv.visitLabel(other);
            mv.visitInsn(Opcodes.ICONST_2);
            mv.visitLabel(end);
            mv.visitMethodInsn(Opcodes.INVOKEINTERFACE, COLORIZER, "brightness", "(I)L" + COLORIZER + ";", true);
            apply(mv);
            block(mv, "Mod:unknown"); // a color class that is nowhere
            named(mv, "brightness", "other/Colors", "RED");
            apply(mv);
            block(mv, "Mod:never applied");
            block(mv, "Mod:good");
            color(mv, "brightness", 0x00F);
            apply(mv);
        })));
        ColorJars jars = ColorJars.scan(List.of(dir), null);
        assertNull(jars.rple);
        assertEquals(3, jars.unreadable);
        assertEquals(1, jars.calls.size());
        assertEquals("Mod:good", jars.calls.get(0).id().name());
    }

    @Test
    void jarsWithoutRegistrationsAreRemembered() throws IOException {
        Path cache = dir.resolve("state").resolve("jars.txt");
        rpleJar();
        Path plain = jar("plain.jar", Map.of("mod/Plain", type("mod/Plain", "java/lang/Object", "run", "()V", mv -> { })));
        Files.writeString(dir.resolve("broken.jar"), "no zip");
        int calls = ColorJars.scan(List.of(dir), cache).calls.size();
        String remembered = Files.readString(cache);
        assertTrue(remembered.contains("plain.jar|" + Files.size(plain)));
        assertTrue(remembered.contains("broken.jar|"));
        assertFalse(remembered.contains("rple.jar"));
        assertEquals(calls, ColorJars.scan(List.of(dir), cache).calls.size());
        assertEquals(remembered, Files.readString(cache));
        // an updated jar is read again
        jar("plain.jar", Map.of("mod/Plain", registrations("mod/Plain", mv -> {
            block(mv, "Mod:new");
            color(mv, "brightness", 0x111);
            apply(mv);
        })));
        assertEquals(calls + 1, ColorJars.scan(List.of(dir), cache).calls.size());
        assertFalse(Files.readString(cache).contains("plain.jar"));
    }

    /** With a real jar given ({@code RPLE_JAR}): its table can be read. */
    @Test
    void realJar() {
        String real = System.getenv("RPLE_JAR");
        org.junit.jupiter.api.Assumptions.assumeTrue(real != null && Files.isRegularFile(Path.of(real)));
        ColorJars jars = ColorJars.scan(List.of(Path.of(real).getParent()), null);
        BlockColors.Table t = LightColors.table(jars.calls, (owner, field) -> null);
        System.out.println("RPLE jar: " + jars.calls.size() + " calls, " + jars.unreadable + " unreadable, " + t.unreadable + " vanilla fields, "
                + t.brightness.size() + " blocks with brightness, " + t.translucency.size() + " with translucency");
        assertTrue(t.brightness.size() > 50);
        assertTrue(jars.unreadable <= 2, "only the two loops over vanilla's registry are computed");
    }
}
