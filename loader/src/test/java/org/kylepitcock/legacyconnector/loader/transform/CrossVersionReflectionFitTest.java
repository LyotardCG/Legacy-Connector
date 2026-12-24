package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * A class name in a string is a reference only when a class-loading call takes it: a 1.12.2 coremod tweak naming its target class (Botania
 * Tweaks' Spectrolus tweak) does not keep another version's Botania from counting as loaded; a class that loads classes by computed names does.
 */
class CrossVersionReflectionFitTest {
    private static final String TARGET = "vazkii.botania.common.block.subtile.generating.SubTileSpectrolus";

    private static ClassReader classWith(MethodNode... methods) {
        ClassNode c = new ClassNode();
        c.visit(Opcodes.V1_8, Opcodes.ACC_PUBLIC, "addon/asm/SpectrolusTweak", null, "java/lang/Object", null);
        for (MethodNode m : methods) c.methods.add(m);
        ClassWriter w = new ClassWriter(0);
        c.accept(w);
        return new ClassReader(w.toByteArray());
    }

    private static MethodNode targetName() {
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC, "getTargetClass", "()Ljava/lang/String;", null, null);
        m.instructions.add(new LdcInsnNode(TARGET));
        m.instructions.add(new InsnNode(Opcodes.ARETURN));
        m.maxStack = 1;
        m.maxLocals = 1;
        return m;
    }

    private static MethodNode loadsComputed() {
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "load", "(Ljava/lang/String;)Ljava/lang/Class;", null, null);
        m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        m.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "java/lang/Class", "forName", "(Ljava/lang/String;)Ljava/lang/Class;", false));
        m.instructions.add(new InsnNode(Opcodes.ARETURN));
        m.maxStack = 1;
        m.maxLocals = 1;
        return m;
    }

    private static final CrossVersionFit.Classes NONE = new CrossVersionFit.Classes(Map.of());

    @Test
    void aTargetNameNoCallLoadsFits() {
        assertTrue(CrossVersionFit.reflectionFits(classWith(targetName()), TARGET.replace('.', '/'), NONE));
    }

    @Test
    void aClassLoadingComputedNamesStaysUnproven() {
        assertFalse(CrossVersionFit.reflectionFits(classWith(targetName(), loadsComputed()), TARGET.replace('.', '/'), NONE));
    }
}
