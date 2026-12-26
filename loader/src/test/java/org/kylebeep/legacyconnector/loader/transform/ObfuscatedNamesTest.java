package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.loader.LegacyJar;
import org.kylebeep.legacyconnector.loader.LegacyVersion;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;

/** A jar of 1.7.10 to 1.12.2 that was never reobfuscated to SRG gets the names Forge gave it at run time, by the table of its own version. */
class ObfuscatedNamesTest {
    private static LegacyJar jar(LegacyVersion host, LegacyVersion source) {
        LegacyJar jar = new LegacyJar(Path.of("test.jar"));
        jar.version = host;
        jar.sourceVersion = source;
        return jar;
    }

    /** {@code class Renderer extends biv} (1.8.9's Render) with an override of doRender and uses of members of the game and of the mod. */
    private static Map<String, byte[]> renderer() {
        ClassWriter w = new ClassWriter(0);
        w.visit(Opcodes.V1_8, Opcodes.ACC_PUBLIC, "a/Renderer", null, "biv", null);
        w.visitField(0, "own", "Lzx;", null, null).visitEnd();
        MethodVisitor m = w.visitMethod(Opcodes.ACC_PUBLIC, "a", "(Lpk;DDDFF)V", null, null);
        m.visitCode();
        m.visitMethodInsn(Opcodes.INVOKESTATIC, "ave", "A", "()Lave;", false);
        m.visitInsn(Opcodes.POP);
        // the renderer's own field and the superclass's, both through the mod's class
        m.visitVarInsn(Opcodes.ALOAD, 0);
        m.visitFieldInsn(Opcodes.GETFIELD, "a/Renderer", "own", "Lzx;");
        m.visitInsn(Opcodes.POP);
        m.visitVarInsn(Opcodes.ALOAD, 0);
        m.visitFieldInsn(Opcodes.GETFIELD, "a/Renderer", "b", "Lbiu;");
        m.visitInsn(Opcodes.POP);
        m.visitInsn(Opcodes.RETURN);
        m.visitMaxs(1, 10);
        m.visitEnd();
        w.visitEnd();
        Map<String, byte[]> classes = new HashMap<>();
        classes.put("a/Renderer", w.toByteArray());
        return classes;
    }

    private static ClassNode node(byte[] bytes) {
        ClassNode n = new ClassNode();
        new ClassReader(bytes).accept(n, 0);
        return n;
    }

    @Test
    void theNamesOfTheVersionTheJarWasBuiltFor() {
        Map<String, byte[]> classes = renderer();
        List<String> notes = ObfuscatedNames.apply(jar(LegacyVersion.V1_12_2, LegacyVersion.V1_8_9), classes, Set.of());
        assertEquals(1, notes.size());
        assertTrue(notes.get(0).contains("1.8.9"), notes.get(0));

        ClassNode n = node(classes.get("a/Renderer"));
        assertEquals("net/minecraft/client/renderer/entity/Render", n.superName);
        assertEquals("Lnet/minecraft/item/ItemStack;", n.fields.get(0).desc);
        assertEquals("func_76986_a", n.methods.get(0).name);
        assertEquals("(Lnet/minecraft/entity/Entity;DDDFF)V", n.methods.get(0).desc);
        List<String> used = new ArrayList<>();
        n.methods.get(0).instructions.forEach(i -> {
            if (i instanceof MethodInsnNode m) used.add(m.owner + "." + m.name + m.desc);
            if (i instanceof FieldInsnNode f) used.add(f.owner + "." + f.name + ":" + f.desc);
        });
        assertEquals(List.of("net/minecraft/client/Minecraft.func_71410_x()Lnet/minecraft/client/Minecraft;",
                "a/Renderer.own:Lnet/minecraft/item/ItemStack;",
                "a/Renderer.field_76990_c:Lnet/minecraft/client/renderer/entity/RenderManager;"), used);
    }

    @Test
    void aJarInSrgNamesIsLeftAlone() {
        ClassWriter w = new ClassWriter(0);
        w.visit(Opcodes.V1_8, Opcodes.ACC_PUBLIC, "a/Mod", null, "net/minecraft/item/Item", null);
        MethodVisitor m = w.visitMethod(Opcodes.ACC_STATIC, "a", "()V", null, null);
        m.visitCode();
        m.visitLdcInsn(5L);
        m.visitInsn(Opcodes.POP2);
        m.visitLdcInsn(Type.getObjectType("helper"));   // a class without a package of another mod
        m.visitInsn(Opcodes.POP);
        m.visitInsn(Opcodes.RETURN);
        m.visitMaxs(2, 0);
        m.visitEnd();
        w.visitEnd();
        byte[] before = w.toByteArray();
        for (LegacyVersion host : List.of(LegacyVersion.V1_7_10, LegacyVersion.V1_12_2)) {
            Map<String, byte[]> classes = new HashMap<>(Map.of("a/Mod", before));
            assertEquals(List.of(), ObfuscatedNames.apply(jar(host, null), classes, Set.of()));
            assertArrayEquals(before, classes.get("a/Mod"));
        }
    }

    @Test
    void aClassTheJarHasItselfKeepsItsName() {
        Map<String, byte[]> classes = renderer();
        ClassWriter w = new ClassWriter(0);
        w.visit(Opcodes.V1_8, Opcodes.ACC_PUBLIC, "zx", null, "java/lang/Object", null);
        w.visitEnd();
        classes.put("zx", w.toByteArray());
        ObfuscatedNames.apply(jar(LegacyVersion.V1_12_2, LegacyVersion.V1_8_9), classes, Set.of());
        assertEquals("Lzx;", node(classes.get("a/Renderer")).fields.get(0).desc);
        assertEquals("zx", node(classes.get("zx")).name);
    }

    /** A mod's class in the default package of another jar of the set is that class, whatever the game calls so. */
    @Test
    void aClassAnotherJarHasKeepsItsName() {
        Map<String, byte[]> classes = renderer();
        ObfuscatedNames.apply(jar(LegacyVersion.V1_12_2, LegacyVersion.V1_8_9), classes, Set.of("zx", "x/Other"));
        assertEquals("Lzx;", node(classes.get("a/Renderer")).fields.get(0).desc);
        assertEquals("net/minecraft/client/renderer/entity/Render", node(classes.get("a/Renderer")).superName);
    }

    /** macOS leaves "._X.class" files in a zip; an empty entry is as little a class. */
    @Test
    void whatIsNoClassFileStaysAsItIs() {
        byte[] mac = {0, 5, 22, 7, 0, 2, 0, 0, 77, 97, 99}, none = {};
        for (LegacyVersion source : java.util.Arrays.asList(LegacyVersion.V1_8_9, null)) {
            Map<String, byte[]> classes = source == null ? new HashMap<>() : renderer();
            classes.put("__MACOSX/a/._Renderer", mac);
            classes.put("a/Empty", none);
            ObfuscatedNames.apply(jar(LegacyVersion.V1_12_2, source), classes, Set.of());
            assertArrayEquals(mac, classes.get("__MACOSX/a/._Renderer"));
            assertArrayEquals(none, classes.get("a/Empty"));
            if (source != null) assertEquals("net/minecraft/client/renderer/entity/Render", node(classes.get("a/Renderer")).superName);
        }
    }

    /** The letters of another release: the class names mean other classes, and the members do not fit. */
    @Test
    void theLettersOfAnotherReleaseAreLeftAlone() {
        Map<String, byte[]> classes = renderer();
        byte[] before = classes.get("a/Renderer");
        List<String> notes = ObfuscatedNames.apply(jar(LegacyVersion.V1_12_2, null), classes, Set.of());
        assertArrayEquals(before, classes.get("a/Renderer"));
        assertTrue(notes.size() == 1 && notes.get(0).contains("not those of 1.12.2"), notes.toString());
        // nor does the step after it read them by 1.12.2's table
        boolean[] told = {false};
        ObfuscatedNames.apply(jar(LegacyVersion.V1_12_2, null), classes, Set.of(), () -> told[0] = true);
        assertTrue(told[0]);
        LegacyRemapper remapper = new LegacyRemapper(LegacyVersion.V1_12_2, org.kylebeep.legacyconnector.loader.mapping.McpMappings.forVersion(LegacyVersion.V1_12_2),
                new org.kylebeep.legacyconnector.loader.shim.ShimIndex(Map.of()), null);
        assertTrue(remapper.map("bmg").endsWith("GuiContainer"), remapper.map("bmg"));
        remapper.foreignLetters();
        assertEquals("bmg", remapper.map("bmg"));
    }

    /** {@code () -> ...} for the game's ItemMeshDefinition (bfp, whose method is a): Forge named the method in the invokedynamic too. */
    @Test
    void aLambdaImplementsTheNamedMethod() {
        ClassWriter w = new ClassWriter(0);
        w.visit(Opcodes.V1_8, Opcodes.ACC_PUBLIC, "a/Meshes", null, "java/lang/Object", null);
        MethodVisitor m = w.visitMethod(Opcodes.ACC_STATIC, "mesh", "()Lbfp;", null, null);
        m.visitCode();
        var maker = new org.objectweb.asm.Handle(Opcodes.H_INVOKESTATIC, "java/lang/invoke/LambdaMetafactory", "metafactory",
                "(Ljava/lang/invoke/MethodHandles$Lookup;Ljava/lang/String;Ljava/lang/invoke/MethodType;Ljava/lang/invoke/MethodType;Ljava/lang/invoke/MethodHandle;"
                        + "Ljava/lang/invoke/MethodType;)Ljava/lang/invoke/CallSite;", false);
        Type shape = Type.getMethodType("(Lzx;)Lbov;");
        m.visitInvokeDynamicInsn("a", "()Lbfp;", maker, shape,
                new org.objectweb.asm.Handle(Opcodes.H_INVOKESTATIC, "a/Meshes", "of", "(Lzx;)Lbov;", false), shape);
        m.visitInsn(Opcodes.ARETURN);
        m.visitMaxs(1, 0);
        m.visitEnd();
        w.visitEnd();
        Map<String, byte[]> classes = new HashMap<>(Map.of("a/Meshes", w.toByteArray()));
        ObfuscatedNames.apply(jar(LegacyVersion.V1_12_2, LegacyVersion.V1_8_9), classes, Set.of());
        var dynamic = (org.objectweb.asm.tree.InvokeDynamicInsnNode) node(classes.get("a/Meshes")).methods.get(0).instructions.getFirst();
        assertEquals("func_178113_a", dynamic.name);
        assertEquals("()Lnet/minecraft/client/renderer/ItemMeshDefinition;", dynamic.desc);
    }

    /** A mod's own field b of another type under a game class that has a field b. */
    @Test
    void anOwnFieldWithTheLetterOfAGameFieldKeepsItsName() {
        Map<String, byte[]> classes = renderer();
        ClassWriter w = new ClassWriter(0);
        w.visit(Opcodes.V1_8, Opcodes.ACC_PUBLIC, "a/Other", null, "biv", null);
        w.visitField(0, "b", "Ljava/lang/String;", null, null).visitEnd();
        w.visitEnd();
        classes.put("a/Other", w.toByteArray());
        ObfuscatedNames.apply(jar(LegacyVersion.V1_12_2, LegacyVersion.V1_8_9), classes, Set.of());
        assertEquals("b", node(classes.get("a/Other")).fields.get(0).name);
    }

    /** A mod's fluid block reaches the game through Forge's class: its overrides are the game's methods. */
    @Test
    void theWayUpLeadsThroughForgesClasses() {
        ClassWriter w = new ClassWriter(0);
        w.visit(Opcodes.V1_8, Opcodes.ACC_PUBLIC, "a/Fluid", null, "net/minecraftforge/fluids/BlockFluidClassic", null);
        MethodVisitor m = w.visitMethod(Opcodes.ACC_PUBLIC, "b", "(Ladm;Lcj;Lalz;Ljava/util/Random;)V", null, null);
        m.visitCode();
        m.visitMethodInsn(Opcodes.INVOKESTATIC, "ave", "A", "()Lave;", false);
        m.visitInsn(Opcodes.POP);
        m.visitInsn(Opcodes.RETURN);
        m.visitMaxs(1, 5);
        m.visitEnd();
        w.visitEnd();
        Map<String, byte[]> classes = new HashMap<>(Map.of("a/Fluid", w.toByteArray()));
        ObfuscatedNames.apply(jar(LegacyVersion.V1_12_2, LegacyVersion.V1_8_9), classes, Set.of());
        assertEquals("func_180650_b", node(classes.get("a/Fluid")).methods.get(0).name);
    }

    @Test
    void aVersionWithoutATableSaysSo() {
        Map<String, byte[]> classes = renderer();
        byte[] before = classes.get("a/Renderer");
        List<String> notes = ObfuscatedNames.apply(jar(LegacyVersion.V1_12_2, LegacyVersion.V1_10_2), classes, Set.of());
        assertTrue(notes.size() == 1 && notes.get(0).contains("no table"), notes.toString());
        assertArrayEquals(before, classes.get("a/Renderer"));
    }
}
