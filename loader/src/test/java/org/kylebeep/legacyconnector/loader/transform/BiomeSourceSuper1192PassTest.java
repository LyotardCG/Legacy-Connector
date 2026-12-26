package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** A 1.18.2 / 1.19.2 biome source calling {@code super(stream)}: calls the no-argument constructor and answers collectPossibleBiomes from a field. */
class BiomeSourceSuper1192PassTest implements Opcodes {
    @Test
    void theOldSuperCallKeepsTheBiomesForCollectPossibleBiomes() {
        ClassNode n = new ClassNode();
        n.version = V17;
        n.access = ACC_PUBLIC | ACC_ABSTRACT;
        n.name = "test/SkyBiomeSource";
        n.superName = BiomeSourceSuper1192Pass.BIOME_SOURCE;
        MethodNode init = new MethodNode(ACC_PUBLIC, "<init>", "(Ljava/util/stream/Stream;)V", null, null);
        init.instructions.add(new VarInsnNode(ALOAD, 0));
        init.instructions.add(new VarInsnNode(ALOAD, 1));
        init.instructions.add(new MethodInsnNode(INVOKESPECIAL, BiomeSourceSuper1192Pass.BIOME_SOURCE, "<init>", "(Ljava/util/stream/Stream;)V", false));
        init.instructions.add(new InsnNode(RETURN));
        init.maxLocals = 2;
        init.maxStack = 2;
        n.methods.add(init);
        assertEquals(2, BiomeSourceSuper1192Pass.apply(n));
        boolean noArg = false;
        for (AbstractInsnNode i : init.instructions) if (i instanceof MethodInsnNode c && c.name.equals("<init>") && c.desc.equals("()V")) noArg = true;
        assertTrue(noArg);
        assertTrue(n.methods.stream().anyMatch(m -> m.name.equals("collectPossibleBiomes") && m.desc.equals("()Ljava/util/stream/Stream;")));
        assertEquals(1, n.fields.size());
        n.accept(new ClassWriter(ClassWriter.COMPUTE_MAXS));
    }

    /** Forge 1.19.2's lazy {@code BiomeSource(Supplier)} constructor is taken like the stream and list ones. */
    @Test
    void forgesLazySupplierConstructorIsTakenToo() {
        ClassNode n = new ClassNode();
        n.version = V17;
        n.access = ACC_PUBLIC;
        n.name = "test/LazyBiomeSource";
        n.superName = BiomeSourceSuper1192Pass.BIOME_SOURCE;
        MethodNode init = new MethodNode(ACC_PUBLIC, "<init>", "(Ljava/util/function/Supplier;)V", null, null);
        init.instructions.add(new VarInsnNode(ALOAD, 0));
        init.instructions.add(new VarInsnNode(ALOAD, 1));
        init.instructions.add(new MethodInsnNode(INVOKESPECIAL, BiomeSourceSuper1192Pass.BIOME_SOURCE, "<init>", "(Ljava/util/function/Supplier;)V", false));
        init.instructions.add(new InsnNode(RETURN));
        init.maxLocals = 2;
        init.maxStack = 2;
        n.methods.add(init);
        assertEquals(2, BiomeSourceSuper1192Pass.apply(n));
        assertTrue(n.methods.stream().anyMatch(m -> m.name.equals("collectPossibleBiomes")));
    }

    /** A multi-noise subclass's {@code super(parameters, Optional<PresetInstance>)} calls 1.21.1's {@code MultiNoiseBiomeSource(Either)} through the helper. */
    @Test
    void aMultiNoiseSubclassCallsTheEitherConstructor() {
        ClassNode n = new ClassNode();
        n.version = V17;
        n.access = ACC_PUBLIC;
        n.name = "test/DimensionBiomeSource";
        n.superName = BiomeSourceSuper1192Pass.MULTI_NOISE;
        String old = "(Lnet/minecraft/world/level/biome/Climate$ParameterList;Ljava/util/Optional;)V";
        MethodNode init = new MethodNode(ACC_PUBLIC, "<init>", old, null, null);
        init.instructions.add(new VarInsnNode(ALOAD, 0));
        init.instructions.add(new VarInsnNode(ALOAD, 1));
        init.instructions.add(new VarInsnNode(ALOAD, 2));
        init.instructions.add(new MethodInsnNode(INVOKESPECIAL, BiomeSourceSuper1192Pass.MULTI_NOISE, "<init>", old, false));
        init.instructions.add(new InsnNode(RETURN));
        init.maxLocals = 3;
        init.maxStack = 3;
        n.methods.add(init);
        assertEquals(1, BiomeSourceSuper1192Pass.apply(n));
        MethodInsnNode helper = null, superCall = null;
        for (AbstractInsnNode i : init.instructions) {
            if (i instanceof MethodInsnNode c && c.getOpcode() == INVOKESTATIC) helper = c;
            if (i instanceof MethodInsnNode c && c.getOpcode() == INVOKESPECIAL) superCall = c;
        }
        assertEquals("org/kylebeep/legacyconnector/v1_19_2/migrate/MultiNoisePresets1192", helper.owner);
        assertEquals("(Lnet/minecraft/world/level/biome/Climate$ParameterList;Ljava/util/Optional;)Lcom/mojang/datafixers/util/Either;", helper.desc);
        assertEquals("(Lcom/mojang/datafixers/util/Either;)V", superCall.desc);
        assertTrue(n.fields.isEmpty());
        n.accept(new ClassWriter(ClassWriter.COMPUTE_MAXS));
    }

    @Test
    void otherClassesStay() {
        ClassNode n = new ClassNode();
        n.name = "test/Other";
        n.superName = "java/lang/Object";
        assertEquals(0, BiomeSourceSuper1192Pass.apply(n));
    }

    /** A mixin's constructor is never merged into its target: only the call it could not link changes, and the target keeps its own answer. */
    @Test
    void aMixinOfABiomeSourceGetsNoMembers() {
        ClassNode n = new ClassNode();
        n.version = V17;
        n.access = ACC_PUBLIC | ACC_ABSTRACT;
        n.name = "test/EndBiomeSourceMixin";
        n.superName = BiomeSourceSuper1192Pass.BIOME_SOURCE;
        n.invisibleAnnotations = new java.util.ArrayList<>(java.util.List.of(new org.objectweb.asm.tree.AnnotationNode("Lorg/spongepowered/asm/mixin/Mixin;")));
        MethodNode init = new MethodNode(ACC_PROTECTED, "<init>", "(Ljava/util/List;)V", null, null);
        init.instructions.add(new VarInsnNode(ALOAD, 0));
        init.instructions.add(new VarInsnNode(ALOAD, 1));
        init.instructions.add(new MethodInsnNode(INVOKESPECIAL, BiomeSourceSuper1192Pass.BIOME_SOURCE, "<init>", "(Ljava/util/List;)V", false));
        init.instructions.add(new InsnNode(RETURN));
        init.maxLocals = 2;
        init.maxStack = 2;
        n.methods.add(init);
        assertTrue(BiomeSourceSuper1192Pass.apply(n) > 0);
        assertEquals(1, n.methods.size());
        assertEquals(0, n.fields.size());
        boolean noArg = false;
        for (AbstractInsnNode i : init.instructions) if (i instanceof MethodInsnNode c && c.name.equals("<init>") && c.desc.equals("()V")) noArg = true;
        assertTrue(noArg);
        // nothing is stored in the field the class does not get
        for (AbstractInsnNode i : init.instructions) assertTrue(!(i instanceof org.objectweb.asm.tree.FieldInsnNode));
    }
}
