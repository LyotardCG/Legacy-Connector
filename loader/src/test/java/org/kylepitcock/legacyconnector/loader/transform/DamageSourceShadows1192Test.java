package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * A 1.19.2 mixin into DamageSource that copies another source's flags (shadows of bypassArmor, exhaustion...; 1.19.4 moved them into the type): its reads and
 * writes go to the helpers over the layer's legacy source, so the mixin applies instead of its copy answering nothing.
 */
class DamageSourceShadows1192Test {
    private static final String SOURCE = "net/minecraft/world/damagesource/DamageSource";

    @Test
    void flagShadowsReadAndWriteThroughTheHelpers() {
        Mc1201Tables t = Mc1201Tables.forSource("1.19.2");
        for (String[] f : new String[][] {{"exhaustion", "F"}, {"bypassArmor", "Z"}, {"isFireSource", "Z"}, {"noAggro", "Z"}, {"damageHelmet", "Z"}}) {
            ClassNode node = new ClassNode();
            node.name = "mod/DamageSourceMixin";
            FieldNode shadow = new FieldNode(Opcodes.ACC_PRIVATE, f[0], f[1], null, null);
            node.fields.add(shadow);
            // copyFrom(other): this.f = ((Mixin) other).f
            MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC, "copyFrom", "(L" + SOURCE + ";)V", null, null);
            m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
            m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
            m.instructions.add(new FieldInsnNode(Opcodes.GETFIELD, node.name, f[0], f[1]));
            m.instructions.add(new FieldInsnNode(Opcodes.PUTFIELD, node.name, f[0], f[1]));
            m.instructions.add(new InsnNode(Opcodes.RETURN));
            node.methods.add(m);
            assertTrue(Mixin1201.rerouteShadowedField(node, shadow, SOURCE, t), f[0]);
            List<String> calls = new ArrayList<>();
            for (var in : m.instructions) {
                if (in instanceof MethodInsnNode mi) calls.add(mi.owner.substring(mi.owner.lastIndexOf('/') + 1) + "." + mi.name + mi.desc);
                assertTrue(!(in instanceof FieldInsnNode), "no access to the shadow is left: " + f[0]);
            }
            assertEquals(List.of("DamageFields1192." + f[0] + "(L" + SOURCE + ";)" + f[1], "DamageFields1192." + f[0] + "(L" + SOURCE + ";" + f[1] + ")V"),
                    calls, f[0]);
        }
    }
}
