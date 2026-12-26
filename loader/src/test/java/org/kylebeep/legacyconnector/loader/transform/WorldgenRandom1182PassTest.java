package org.kylebeep.legacyconnector.loader.transform;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WorldgenRandom1182PassTest {
    private static final String CTX = "org/kylebeep/legacyconnector/v1_18_2/world/structure/PieceGenerator1182$Context";
    private static final String WG = "L" + WorldgenRandom1182Pass.WORLDGEN + ";";

    /** {@code Random r = context.random(); take(r, 3); r.nextInt(5);} as 1.18.2 code compiled it. */
    @Test
    void aWorldgenRandomReachingRandomSlotsIsConverted() {
        ClassNode c = new ClassNode();
        c.version = Opcodes.V17;
        c.access = Opcodes.ACC_PUBLIC;
        c.name = "m/Piece";
        c.superName = "java/lang/Object";
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "gen", "(L" + CTX + ";)V", null, null);
        m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        m.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, CTX, "random", "()" + WG, false));
        m.instructions.add(new VarInsnNode(Opcodes.ASTORE, 1));
        m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
        m.instructions.add(new InsnNode(Opcodes.ICONST_3));
        m.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "m/Piece", "take", "(Ljava/util/Random;I)V", false));
        m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
        m.instructions.add(new InsnNode(Opcodes.ICONST_5));
        m.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, "java/util/Random", "nextInt", "(I)I", false));
        m.instructions.add(new InsnNode(Opcodes.POP));
        m.instructions.add(new InsnNode(Opcodes.RETURN));
        m.maxLocals = 2;
        m.maxStack = 2;
        c.methods.add(m);

        assertEquals(2, WorldgenRandom1182Pass.apply(c));
        int conversions = 0;
        for (AbstractInsnNode in : m.instructions) {
            if (in instanceof MethodInsnNode call && call.name.equals("random") && call.owner.equals(Random1182Pass.HELPER)) conversions++;
        }
        assertEquals(2, conversions);
        // the int argument above the converted value was spilled to a new local and reloaded
        assertTrue(m.maxLocals > 2);
    }

    /** {@code ((WorldgenRandom) random).nextInt()} on a parameter typed Random: the view the game hands out is converted, not cast. */
    @Test
    void aCastOfARandomBecomesAConversion() {
        ClassNode c = new ClassNode();
        c.name = "m/Tower";
        MethodNode m = new MethodNode(Opcodes.ACC_STATIC, "check", "(Ljava/util/Random;)V", null, null);
        m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        m.instructions.add(new org.objectweb.asm.tree.TypeInsnNode(Opcodes.CHECKCAST, WorldgenRandom1182Pass.WORLDGEN));
        m.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, WorldgenRandom1182Pass.WORLDGEN, "nextInt", "()I", false));
        m.instructions.add(new InsnNode(Opcodes.POP));
        m.instructions.add(new InsnNode(Opcodes.RETURN));
        m.maxLocals = 1;
        m.maxStack = 1;
        c.methods.add(m);

        assertEquals(1, WorldgenRandom1182Pass.apply(c));
        assertTrue(m.instructions.get(1) instanceof MethodInsnNode call && call.name.equals("worldgen") && call.owner.equals(Random1182Pass.HELPER));
    }
}
