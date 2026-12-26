package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** Block writes of mods made before 1.19 (whose client did not predict) go through the helper that confirms silent ones; 1.19.2's and 1.20.1's stay. */
class SilentWrites1182RowsTest {
    private static final String ARGS = "Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;";

    private static MethodInsnNode write(String source, String owner, boolean itf, String ints) {
        ClassNode node = new ClassNode();
        node.version = Opcodes.V1_8;
        node.access = Opcodes.ACC_PUBLIC;
        node.name = "mod/Door";
        node.superName = "java/lang/Object";
        MethodNode m = new MethodNode(Opcodes.ACC_STATIC, "place", "(L" + owner + ";" + ARGS + ints + ")Z", null, null);
        for (int i = 0; i < 3; i++) m.instructions.add(new VarInsnNode(Opcodes.ALOAD, i));
        for (int i = 0; i < ints.length(); i++) m.instructions.add(new VarInsnNode(Opcodes.ILOAD, 3 + i));
        m.instructions.add(new MethodInsnNode(itf ? Opcodes.INVOKEINTERFACE : Opcodes.INVOKEVIRTUAL, owner, "setBlock", "(" + ARGS + ints + ")Z", itf));
        m.instructions.add(new InsnNode(Opcodes.IRETURN));
        m.maxStack = m.maxLocals = 3 + ints.length();
        node.methods.add(m);
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(node);
        Mc1201Migration.apply(node, h, Mc1201Tables.forSource(source));
        for (AbstractInsnNode i : m.instructions) if (i instanceof MethodInsnNode c) return c;
        throw new AssertionError("the call is gone");
    }

    @Test
    void olderMods() {
        for (String source : new String[] {"1.13.2", "1.14.4", "1.15.2", "1.16.5", "1.17.1", "1.18.2"}) {
            for (String owner : new String[] {"net/minecraft/world/level/Level", "net/minecraft/server/level/ServerLevel"}) {
                MethodInsnNode c = write(source, owner, false, "I");
                assertEquals("org/kylebeep/legacyconnector/v1_18_2/migrate/WorldMembers1182.setBlock", c.owner + "." + c.name, source + " " + owner);
                assertEquals(Opcodes.INVOKESTATIC, c.getOpcode());
            }
            assertEquals("(Lnet/minecraft/world/level/LevelWriter;" + ARGS + "II)Z", write(source, "net/minecraft/world/level/LevelAccessor", true, "II").desc);
        }
    }

    @Test
    void modsWhoseOwnClientPredicted() {
        for (String source : new String[] {"1.19.2", "1.20.1"}) {
            assertEquals("net/minecraft/world/level/Level", write(source, "net/minecraft/world/level/Level", false, "I").owner, source);
        }
    }
}
