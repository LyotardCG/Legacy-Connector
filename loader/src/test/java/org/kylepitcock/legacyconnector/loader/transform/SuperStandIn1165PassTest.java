package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** A mod's subclass calling a 1.16 constructor 1.17 removed extends the class below that has it; its super calls follow. */
class SuperStandIn1165PassTest {
    private static final String TARGET = "com/mojang/blaze3d/pipeline/RenderTarget";

    private static ClassNode framebuffer(String superDesc) {
        ClassNode c = new ClassNode();
        c.version = Opcodes.V17;
        c.access = Opcodes.ACC_PUBLIC;
        c.name = "mod/Fbo";
        c.superName = TARGET;
        MethodNode init = new MethodNode(Opcodes.ACC_PUBLIC, "<init>", "()V", null, null);
        init.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        init.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, TARGET, "<init>", superDesc, false));
        init.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        init.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, TARGET, "clear", "(Z)V", false));
        init.instructions.add(new InsnNode(Opcodes.RETURN));
        c.methods.add(init);
        return c;
    }

    @Test
    void aSubclassOfTheOldFramebufferConstructorExtendsTextureTarget() {
        ClassNode fbo = framebuffer("(IIZZ)V");
        assertEquals(3, SuperStandIn1165Pass.apply(fbo));
        assertEquals("com/mojang/blaze3d/pipeline/TextureTarget", fbo.superName);
        for (int i : new int[] {1, 3}) assertEquals("com/mojang/blaze3d/pipeline/TextureTarget", ((MethodInsnNode) fbo.methods.get(0).instructions.get(i)).owner);
    }

    @Test
    void aSubclassUsingAConstructorThatStillExistsStays() {
        ClassNode fbo = framebuffer("(Z)V");
        assertEquals(0, SuperStandIn1165Pass.apply(fbo));
        assertEquals(TARGET, fbo.superName);
    }
    /** A library's subclass of Forge 36's scan annotation (a final record now) extends the layer's copy of the old class; its super calls follow. */
    @Test
    void aSubclassOfTheScanAnnotationExtendsTheLayersCopy() {
        String desc = "(Lorg/objectweb/asm/Type;Ljava/lang/annotation/ElementType;Lorg/objectweb/asm/Type;Ljava/lang/String;Ljava/util/Map;)V";
        ClassNode c = new ClassNode();
        c.version = Opcodes.V17;
        c.access = Opcodes.ACC_PUBLIC;
        c.name = "mod/ModAwareAnnotationData";
        c.superName = SuperStandIn1165Pass.ANNOTATION_DATA;
        MethodNode init = new MethodNode(Opcodes.ACC_PUBLIC, "<init>", desc, null, null);
        init.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        init.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, SuperStandIn1165Pass.ANNOTATION_DATA, "<init>", desc, false));
        init.instructions.add(new InsnNode(Opcodes.RETURN));
        c.methods.add(init);
        assertEquals(2, SuperStandIn1165Pass.apply(c));
        assertEquals("org/kylepitcock/legacyconnector/v1_16_5/migrate/AnnotationData1165", c.superName);
        assertEquals("org/kylepitcock/legacyconnector/v1_16_5/migrate/AnnotationData1165", ((MethodInsnNode) init.instructions.get(1)).owner);
    }

    /** A 1.16 mod's cauldron block extends the layer's cauldron, which keeps 1.16's level 0..3 in its states; vanilla's class stays elsewhere. */
    @Test
    void aSubclassOfTheCauldronExtendsTheLayersCauldron() {
        String cauldron = "net/minecraft/world/level/block/CauldronBlock";
        String desc = "(Lnet/minecraft/world/level/block/state/BlockBehaviour$Properties;)V";
        ClassNode c = new ClassNode();
        c.version = Opcodes.V17;
        c.access = Opcodes.ACC_PUBLIC;
        c.name = "mod/Cauldron";
        c.superName = cauldron;
        MethodNode init = new MethodNode(Opcodes.ACC_PUBLIC, "<init>", "()V", null, null);
        init.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        init.instructions.add(new InsnNode(Opcodes.ACONST_NULL));
        init.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, cauldron, "<init>", desc, false));
        init.instructions.add(new InsnNode(Opcodes.RETURN));
        c.methods.add(init);
        SuperStandIn1165Pass.apply(c);
        assertEquals("org/kylepitcock/legacyconnector/v1_16_5/migrate/Cauldron1165", c.superName);
        assertEquals("org/kylepitcock/legacyconnector/v1_16_5/migrate/Cauldron1165", ((MethodInsnNode) init.instructions.get(2)).owner);
    }
}
