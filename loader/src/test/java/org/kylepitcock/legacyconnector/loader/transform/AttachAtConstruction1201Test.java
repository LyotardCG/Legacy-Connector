package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

/** Forge capabilities are attached right after the superclass constructor of a mod block entity, as Forge's BlockEntity constructor did. */
class AttachAtConstruction1201Test {
    private static final String BE = "net/minecraft/world/level/block/entity/BlockEntity";
    private static final String CTOR = "(Lnet/minecraft/world/level/block/entity/BlockEntityType;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)V";

    private static ClassNode blockEntity(String name, String superName) {
        ClassNode n = new ClassNode();
        n.version = Opcodes.V17;
        n.access = Opcodes.ACC_PUBLIC;
        n.name = name;
        n.superName = superName;
        MethodNode init = new MethodNode(Opcodes.ACC_PUBLIC, "<init>", CTOR, null, null);
        // a new instance of the superclass type before the super call must not be taken for it
        init.instructions.add(new TypeInsnNode(Opcodes.NEW, superName));
        init.instructions.add(new InsnNode(Opcodes.DUP));
        init.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
        init.instructions.add(new VarInsnNode(Opcodes.ALOAD, 2));
        init.instructions.add(new VarInsnNode(Opcodes.ALOAD, 3));
        init.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, superName, "<init>", CTOR, false));
        init.instructions.add(new InsnNode(Opcodes.POP));
        init.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        init.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
        init.instructions.add(new VarInsnNode(Opcodes.ALOAD, 2));
        init.instructions.add(new VarInsnNode(Opcodes.ALOAD, 3));
        init.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, superName, "<init>", CTOR, false));
        init.instructions.add(new InsnNode(Opcodes.RETURN));
        init.maxStack = 5;
        init.maxLocals = 4;
        n.methods.add(init);
        return n;
    }

    @Test
    void attachFollowsTheSuperConstructorOnly() {
        ClassNode base = blockEntity("mod/MachineBE", BE);
        ClassNode sub = blockEntity("mod/FurnaceBE", "mod/MachineBE");
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(base);
        h.add(sub);
        assertEquals(1, Forge1201Transformer.attachCapabilitiesAtConstruction(List.of(base, sub), h), "the subclass of a mod class is left alone");
        AbstractInsnNode[] code = base.methods.get(0).instructions.toArray();
        int superCalls = 0;
        for (int i = 0; i < code.length; i++) {
            if (code[i] instanceof MethodInsnNode m && m.getOpcode() == Opcodes.INVOKESPECIAL && ++superCalls == 2) {
                assertTrue(code[i + 1] instanceof VarInsnNode v && v.var == 0, "this loaded after the super call");
                assertTrue(code[i + 2] instanceof MethodInsnNode a && a.name.equals("attach") && a.owner.equals("legacyconnector/v1_20_1/Caps1201"));
            }
        }
        assertEquals(2, superCalls);
        long attaches = java.util.Arrays.stream(code).filter(i -> i instanceof MethodInsnNode m && m.name.equals("attach")).count();
        assertEquals(1, attaches);
    }
}
