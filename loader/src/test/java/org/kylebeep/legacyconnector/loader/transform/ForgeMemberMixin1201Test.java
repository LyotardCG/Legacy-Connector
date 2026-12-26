package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.jar.JarOutputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.kylebeep.legacyconnector.loader.LegacyJar;
import org.kylebeep.legacyconnector.loader.LegacyVersion;
import org.kylebeep.legacyconnector.loader.shim.ShimIndex;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * A mixin into a Forge interface whose method a later Forge renamed (Apotheosis' {@code @Overwrite} of {@code IForgeItemStack.getItemEnchantability()}:
 * Forge 41 named it {@code getEnchantmentValue}, NeoForge 1.21.1 keeps it on {@code IItemStackExtension}, and {@code ItemStack.getEnchantmentValue()}
 * asks it). The forge-members rename reaches the mixin's own method, so the overwrite applies instead of being dropped as a missing target.
 */
class ForgeMemberMixin1201Test {
    private static final String STACK = "net/minecraftforge/common/extensions/IForgeItemStack";

    private static AnnotationNode annotation(String name, Object... values) {
        AnnotationNode a = new AnnotationNode("Lorg/spongepowered/asm/mixin/" + name + ";");
        if (values.length > 0) a.values = new ArrayList<>(List.of(values));
        return a;
    }

    private static ClassNode mixin(String target) {
        ClassNode n = new ClassNode();
        n.version = Opcodes.V1_8;
        n.access = Opcodes.ACC_PUBLIC | Opcodes.ACC_INTERFACE | Opcodes.ACC_ABSTRACT;
        n.name = "x/mixin/MixinTarget";
        n.superName = "java/lang/Object";
        n.invisibleAnnotations = new ArrayList<>(List.of(annotation("Mixin", "value", new ArrayList<Object>(List.of(Type.getObjectType(target))))));
        return n;
    }

    private static MethodNode returning(String name, int constant) {
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC, name, "()I", null, null);
        m.instructions.add(new InsnNode(constant));
        m.instructions.add(new InsnNode(Opcodes.IRETURN));
        return m;
    }

    /** The mixin class as the translation of a jar of {@code source} holding only it writes it. */
    private static ClassNode translate(ClassNode n, LegacyVersion source, Path dir) throws Exception {
        ClassWriter w = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        n.accept(w);
        Path input = dir.resolve("in.jar");
        try (var out = new JarOutputStream(Files.newOutputStream(input))) {
            out.putNextEntry(new JarEntry(n.name + ".class"));
            out.write(w.toByteArray());
            out.putNextEntry(new JarEntry("x.mixins.json"));
            out.write("{\"package\": \"x.mixin\", \"mixins\": [\"MixinTarget\"]}".getBytes(java.nio.charset.StandardCharsets.UTF_8));
        }
        LegacyJar legacy = new LegacyJar(input);
        legacy.version = LegacyVersion.V1_20_1;
        legacy.sourceVersion = source;
        Forge1201Transformer t = new Forge1201Transformer(ShimIndex.empty());
        t.useSourceOf(legacy);
        Path output = dir.resolve("out.jar");
        var result = t.transform(legacy, output, Map.of());
        try (var jar = new JarFile(output.toFile())) {
            JarEntry e = jar.getJarEntry(n.name + ".class");
            assertTrue(e != null, result.notes.toString());
            ClassNode out = new ClassNode();
            try (var in = jar.getInputStream(e)) {
                new ClassReader(in.readAllBytes()).accept(out, 0);
            }
            return out;
        }
    }

    private static List<String> names(ClassNode n) {
        return n.methods.stream().map(x -> x.name + x.desc).toList();
    }

    @ParameterizedTest
    @EnumSource(value = LegacyVersion.class, names = {"V1_16_5", "V1_18_2"})
    void anOverwriteOfARenamedForgeInterfaceMethodFollowsTheRename(LegacyVersion source, @TempDir Path dir) throws Exception {
        ClassNode n = mixin(STACK);
        MethodNode m = returning("getItemEnchantability", Opcodes.ICONST_5);
        m.invisibleAnnotations = new ArrayList<>(List.of(annotation("Overwrite")));
        n.methods.add(m);
        ClassNode out = translate(n, source, dir);
        String target = out.invisibleAnnotations.get(0).values.toString();
        assertTrue(target.contains("net/neoforged/neoforge/common/extensions/IItemStackExtension"), target);
        assertEquals(List.of("getEnchantmentValue()I"), names(out));
    }

    @Test
    void aShadowAndItsCallsFollowTheRenameAndTheModsOwnMethodDoesNot(@TempDir Path dir) throws Exception {
        ClassNode n = mixin(STACK);
        MethodNode shadow = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_ABSTRACT, "getItemEnchantability", "()I", null, null);
        shadow.visibleAnnotations = new ArrayList<>(List.of(annotation("Shadow")));
        n.methods.add(shadow);
        // no annotation: the mod's own method, whatever its name
        n.methods.add(returning("hasContainerItem", Opcodes.ICONST_1));
        n.methods.get(1).desc = "()Z";
        MethodNode user = new MethodNode(Opcodes.ACC_PUBLIC, "x$twice", "()I", null, null);
        user.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        user.instructions.add(new MethodInsnNode(Opcodes.INVOKEINTERFACE, n.name, "getItemEnchantability", "()I", true));
        user.instructions.add(new InsnNode(Opcodes.IRETURN));
        n.methods.add(user);
        ClassNode out = translate(n, LegacyVersion.V1_18_2, dir);
        assertTrue(names(out).containsAll(List.of("getEnchantmentValue()I", "hasContainerItem()Z", "x$twice()I")), names(out).toString());
        for (MethodNode m : out.methods) {
            if (!m.name.equals("x$twice")) continue;
            for (AbstractInsnNode in : m.instructions) if (in instanceof MethodInsnNode c) assertEquals("getEnchantmentValue", c.name);
        }
    }

    @Test
    void selectorsFollowTheRenameWithAndWithoutDescriptor() {
        Forge1201Transformer t = new Forge1201Transformer(ShimIndex.empty());
        LegacyJar jar = new LegacyJar(Path.of("x.jar"));
        jar.version = LegacyVersion.V1_20_1;
        jar.sourceVersion = LegacyVersion.V1_18_2;
        t.useSourceOf(jar);
        String hooks = "net/minecraftforge/client/ForgeHooksClient";
        assertEquals("onKeyInput", t.forgeSelectorMember(hooks, "fireKeyInput", "(IIII)V"));
        assertEquals("onKeyInput", t.forgeSelectorMember(hooks, "fireKeyInput", ""));
        assertEquals("onKeyInput", t.forgeSelectorMember(t.mapClass(hooks), "fireKeyInput", ""));
        assertEquals("getEnchantmentValue", t.forgeSelectorMember(t.mapClass(STACK), "getItemEnchantability", "()I"));
        assertEquals(null, t.forgeSelectorMember(hooks, "fireKeyInput", "(I)V"));
        assertEquals(null, t.forgeSelectorMember("net/minecraft/world/item/ItemStack", "getItemEnchantability", "()I"));
    }
}
