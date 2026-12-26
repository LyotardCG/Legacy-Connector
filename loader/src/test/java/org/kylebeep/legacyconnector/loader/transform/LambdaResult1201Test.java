package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.MethodNode;

/** An adapter of a method reference converts the result as the metafactory did (PortalMod's int item property for a float interface). */
class LambdaResult1201Test {
    private static int[] opcodes(String from, String to) {
        MethodNode m = new MethodNode(Opcodes.ASM9, Opcodes.ACC_STATIC, "a", "()" + to, null, null);
        Mc1201Migration.adaptResult(m, Type.getType(from), Type.getType(to));
        int[] out = new int[m.instructions.size()];
        for (int i = 0; i < out.length; i++) out[i] = m.instructions.get(i).getOpcode();
        return out;
    }

    @Test
    void convertsResults() {
        assertEquals(Opcodes.I2F, opcodes("I", "F")[0]);
        assertEquals(0, opcodes("F", "F").length);
        assertEquals(Opcodes.INVOKESTATIC, opcodes("I", "Ljava/lang/Integer;")[0]);
        assertEquals(Opcodes.CHECKCAST, opcodes("Ljava/lang/Float;", "F")[0]);
        assertEquals(Opcodes.POP2, opcodes("J", "V")[0]);
    }
}
