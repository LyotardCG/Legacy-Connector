package org.kylepitcock.legacyconnector.loader.transform;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;

/**
 * Forge 1.16-1.18's {@code IRegistryDelegate} is the layer's {@code RegistryDelegate1182}. Reads of a {@code delegate} field are rewritten, but a mod
 * that reads such a field by reflection (CoFH Core's brewing helper reads {@code PotionBrewing.MixPredicate.from} / {@code to}, Forge's delegates,
 * now the mix record's {@code Holder}s) gets the modern holder and casts it to the delegate type. The cast goes through
 * {@code RegistryNames1182.asDelegate}: a delegate passes, a holder becomes its entry's delegate, anything else throws ClassCastException as the cast
 * did. One reference in, one out: the stack shape is unchanged.
 */
final class DelegateCasts1182 {
    static final String DELEGATE = "org/kylepitcock/legacyconnector/v1_18_2/migrate/RegistryDelegate1182";
    private static final String NAMES = "org/kylepitcock/legacyconnector/v1_18_2/migrate/RegistryNames1182";

    private DelegateCasts1182() {}

    static int apply(ClassNode node) {
        int count = 0;
        for (MethodNode method : node.methods) {
            if (method.instructions == null) continue;
            for (AbstractInsnNode insn = method.instructions.getFirst(); insn != null; insn = insn.getNext()) {
                if (insn.getOpcode() == Opcodes.CHECKCAST && insn instanceof TypeInsnNode t && t.desc.equals(DELEGATE)) {
                    MethodInsnNode call = new MethodInsnNode(Opcodes.INVOKESTATIC, NAMES, "asDelegate", "(Ljava/lang/Object;)L" + DELEGATE + ";", false);
                    method.instructions.set(t, call);
                    insn = call;
                    count++;
                }
            }
        }
        return count;
    }
}
