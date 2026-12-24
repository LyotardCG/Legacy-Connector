package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FrameNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * 1.18.2's {@code MutableComponent} was an interface, and javac typed the merge of a component class with it as Object; 1.19 made it a class, against
 * which such a frame fails to verify where the value is returned (FTB Quests' {@code Task.getButtonText}). A method with frames that names a type of
 * {@code mc-uninterfaces.txt} counts as changed, so the translator computes its frames again.
 */
class UninterfaceFrames1182Test {
    private static final String MUTABLE = "net/minecraft/network/chat/MutableComponent";
    private static final String TEXT = "org/kylepitcock/legacyconnector/v1_18_2/migrate/LegacyTextComponent1182";

    /** {@code return cond ? EMPTY : (MutableComponent) EMPTY2;} with the merge frame typed Object, as javac wrote it against the interface. */
    private static MethodNode buttonText(boolean frames) {
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC, "getButtonText", "()L" + MUTABLE + ";", null, null);
        LabelNode other = new LabelNode(), end = new LabelNode();
        m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        m.instructions.add(new JumpInsnNode(Opcodes.IFNULL, other));
        m.instructions.add(new FieldInsnNode(Opcodes.GETSTATIC, TEXT, "EMPTY", "Lnet/minecraft/network/chat/Component;"));
        m.instructions.add(new JumpInsnNode(Opcodes.GOTO, end));
        m.instructions.add(other);
        if (frames) m.instructions.add(new FrameNode(Opcodes.F_SAME, 0, null, 0, null));
        m.instructions.add(new FieldInsnNode(Opcodes.GETSTATIC, TEXT, "EMPTY", "Lnet/minecraft/network/chat/Component;"));
        m.instructions.add(new TypeInsnNode(Opcodes.CHECKCAST, MUTABLE));
        m.instructions.add(end);
        if (frames) m.instructions.add(new FrameNode(Opcodes.F_SAME1, 0, null, 1, new Object[] {"java/lang/Object"}));
        m.instructions.add(new InsnNode(Opcodes.ARETURN));
        return m;
    }

    @Test
    void aMethodWithFramesNamingAFormerInterfaceIsCountedSoItsFramesAreComputedAgain() {
        ClassNode node = new ClassNode();
        node.name = "example/Task";
        node.superName = "java/lang/Object";
        node.methods.add(buttonText(true));
        assertEquals(1, StageInterfaces.applyClasses(node, Set.of(MUTABLE)));
        assertTrue(StageInterfaces.classesOf("1.18.2").contains(MUTABLE), "mc-uninterfaces.txt of stage B names MutableComponent");
    }

    @Test
    void methodsWithoutFramesOrWithoutTheTypeAreLeftAlone() {
        assertFalse(StageInterfaces.namesAnyWithFrames(buttonText(false), Set.of(MUTABLE)));
        assertFalse(StageInterfaces.namesAnyWithFrames(buttonText(true), Set.of("net/minecraft/server/packs/resources/Resource")));
    }
}
