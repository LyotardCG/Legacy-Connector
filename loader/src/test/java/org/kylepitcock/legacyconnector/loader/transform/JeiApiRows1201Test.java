package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/** JEI 15 (1.20.1) implementations against JEI 19: renamed IGuiProperties accessors and the abstract methods JEI 19 added ({@code lib-*.tsv}). */
class JeiApiRows1201Test implements Opcodes {
    private static final String GUI = "mezz/jei/api/gui/handlers/IGuiProperties";
    private static final String TYPED = "mezz/jei/api/ingredients/ITypedIngredient";
    private static final String BREWING = "mezz/jei/api/recipe/vanilla/IJeiBrewingRecipe";

    /** A native JEI jar holding the three interfaces as JEI 19 declares them (only what the hierarchy reads). */
    private static Path jei(Path dir) throws IOException {
        Path jar = dir.resolve("jei.jar");
        try (var out = new java.util.zip.ZipOutputStream(Files.newOutputStream(jar))) {
            for (String[] itf : new String[][] {
                    {GUI, "guiLeft", "()I"},
                    {TYPED, "normalize", "(Lmezz/jei/api/ingredients/IIngredientHelper;)L" + TYPED + ";"},
                    {BREWING, "getUid", "()Lnet/minecraft/resources/ResourceLocation;"}}) {
                ClassWriter cw = new ClassWriter(0);
                cw.visit(V17, ACC_PUBLIC | ACC_INTERFACE | ACC_ABSTRACT, itf[0], null, "java/lang/Object", null);
                cw.visitMethod(ACC_PUBLIC | ACC_ABSTRACT, itf[1], itf[2], null, null).visitEnd();
                cw.visitEnd();
                out.putNextEntry(new java.util.zip.ZipEntry(itf[0] + ".class"));
                out.write(cw.toByteArray());
                out.closeEntry();
            }
        }
        return jar;
    }

    private static ClassNode modClass(String name, String itf, String... methods) {
        ClassNode n = new ClassNode();
        n.version = V17;
        n.access = ACC_PUBLIC;
        n.name = name;
        n.superName = "java/lang/Object";
        n.interfaces.add(itf);
        for (String m : methods) {
            int p = m.indexOf('(');
            MethodNode mn = new MethodNode(ACC_PUBLIC, m.substring(0, p), m.substring(p), null, null);
            mn.instructions.add(new InsnNode(m.endsWith(")I") ? ICONST_0 : ACONST_NULL));
            mn.instructions.add(new InsnNode(m.endsWith(")I") ? IRETURN : ARETURN));
            mn.maxStack = 1;
            mn.maxLocals = 1;
            n.methods.add(mn);
        }
        return n;
    }

    private static MethodNode method(ClassNode n, String name, String desc) {
        return n.methods.stream().filter(m -> m.name.equals(name) && m.desc.equals(desc)).findFirst().orElse(null);
    }

    @Test
    void guiPropertiesAccessorsAnswerTheNewNames(@TempDir Path dir) throws IOException {
        NativeClasses1201.setJars(List.of(jei(dir)));
        try {
            ClassNode n = modClass("mod/GuiProps", GUI, "getGuiLeft()I", "getScreenClass()Ljava/lang/Class;");
            Mc1201Migration.apply(n, new Mc1201Hierarchy().add(n));
            MethodNode left = method(n, "guiLeft", "()I");
            assertNotNull(left, "guiLeft answers through the mod's getGuiLeft");
            assertTrue(java.util.stream.StreamSupport.stream(left.instructions.spliterator(), false)
                    .anyMatch(i -> i instanceof MethodInsnNode c && c.name.equals("getGuiLeft")));
            assertNotNull(method(n, "screenClass", "()Ljava/lang/Class;"));
        } finally {
            NativeClasses1201.setJars(List.of());
        }
    }

    @Test
    void newAbstractMethodsGetTheHelpers(@TempDir Path dir) throws IOException {
        NativeClasses1201.setJars(List.of(jei(dir)));
        try {
            ClassNode typed = modClass("mod/Clickable", TYPED);
            ClassNode brewing = modClass("mod/Brew", BREWING);
            Mc1201Hierarchy h = new Mc1201Hierarchy().add(typed).add(brewing);
            Mc1201Migration.apply(typed, h);
            Mc1201Migration.apply(brewing, h);
            MethodNode normalize = method(typed, "normalize", "(Lmezz/jei/api/ingredients/IIngredientHelper;)L" + TYPED + ";");
            assertNotNull(normalize);
            MethodInsnNode call = (MethodInsnNode) java.util.stream.StreamSupport.stream(normalize.instructions.spliterator(), false)
                    .filter(i -> i instanceof MethodInsnNode).findFirst().orElseThrow();
            assertEquals("org/kylepitcock/legacyconnector/v1_20_1/migrate/JeiCompat", call.owner);
            assertEquals("normalizeTyped", call.name);
            assertEquals("(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;", call.desc);
            MethodNode uid = method(brewing, "getUid", "()Lnet/minecraft/resources/ResourceLocation;");
            assertNotNull(uid);
            assertTrue(java.util.stream.StreamSupport.stream(uid.instructions.spliterator(), false)
                    .anyMatch(i -> i instanceof MethodInsnNode c && c.name.equals("brewingUid")
                            && c.desc.equals("(Ljava/lang/Object;)Lnet/minecraft/resources/ResourceLocation;")));
        } finally {
            NativeClasses1201.setJars(List.of());
        }
    }
}
