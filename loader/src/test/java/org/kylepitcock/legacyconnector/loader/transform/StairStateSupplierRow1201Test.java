package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * Forge's stairs (1.18.2 to 1.20.1) kept a supplier of their base block in the private field {@code stateSupplier}; mods set it by reflection
 * ({@code ObfuscationReflectionHelper.setPrivateValue}). A translated jar's call goes to {@code StairBases1201.setPrivateValue}, which holds the supplier
 * and passes every other field on to NeoForge's helper.
 */
class StairStateSupplierRow1201Test implements Opcodes {
    private static final String OWNER = "net/neoforged/fml/util/ObfuscationReflectionHelper";
    private static final String DESC = "(Ljava/lang/Class;Ljava/lang/Object;Ljava/lang/Object;Ljava/lang/String;)V";

    @Test
    void setPrivateValueGoesToTheHelper() {
        ClassNode n = new ClassNode();
        n.version = V17;
        n.access = ACC_PUBLIC;
        n.name = "test/ModStairs";
        n.superName = "java/lang/Object";
        MethodNode m = new MethodNode(ACC_PUBLIC | ACC_STATIC, "base", "(Ljava/lang/Object;Ljava/lang/Object;)V", null, null);
        m.instructions.add(new LdcInsnNode(org.objectweb.asm.Type.getObjectType("net/minecraft/world/level/block/StairBlock")));
        m.instructions.add(new VarInsnNode(ALOAD, 0));
        m.instructions.add(new VarInsnNode(ALOAD, 1));
        m.instructions.add(new LdcInsnNode("stateSupplier"));
        m.instructions.add(new MethodInsnNode(INVOKESTATIC, OWNER, "setPrivateValue", DESC, false));
        m.instructions.add(new InsnNode(RETURN));
        n.methods.add(m);
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(n);
        Mc1201Migration.apply(n, h);
        MethodInsnNode call = (MethodInsnNode) m.instructions.getLast().getPrevious();
        assertEquals("org/kylepitcock/legacyconnector/v1_20_1/migrate/StairBases1201.setPrivateValue" + DESC, call.owner + "." + call.name + call.desc);
        assertEquals(INVOKESTATIC, call.getOpcode());
    }
}
