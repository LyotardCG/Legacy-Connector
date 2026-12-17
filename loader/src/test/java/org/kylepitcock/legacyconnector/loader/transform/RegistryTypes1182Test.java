package org.kylepitcock.legacyconnector.loader.transform;

import java.util.Map;
import java.util.TreeMap;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RegistryTypes1182Test {
    private static final String B = "legacyconnector/v1_20_1/net/minecraftforge/registries/RegistryBuilder";

    /** {@code new RegistryBuilder().setName(new ResourceLocation("mod", "plants")).setIDRange(1, 2).setType(Plant.class)}, twice. */
    @Test
    void builderChainsGiveTheirEntryClasses() {
        MethodNode m = new MethodNode(Opcodes.ACC_STATIC, "onNewRegistry", "()V", null, null);
        for (String[] r : new String[][] {{"plants", "mod/Plant"}, {"straws", "mod/Straw"}}) {
            m.instructions.add(new TypeInsnNode(Opcodes.NEW, B));
            m.instructions.add(new InsnNode(Opcodes.DUP));
            m.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, B, "<init>", "()V", false));
            m.instructions.add(new LdcInsnNode("mod"));
            m.instructions.add(new LdcInsnNode(r[0]));
            m.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "net/minecraft/resources/ResourceLocation", "fromNamespaceAndPath",
                    "(Ljava/lang/String;Ljava/lang/String;)Lnet/minecraft/resources/ResourceLocation;", false));
            m.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, B, "setName", "(Lnet/minecraft/resources/ResourceLocation;)L" + B + ";", false));
            m.instructions.add(new InsnNode(Opcodes.ICONST_1));
            m.instructions.add(new InsnNode(Opcodes.ICONST_2));
            m.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, B, "setIDRange", "(II)L" + B + ";", false));
            m.instructions.add(new LdcInsnNode(Type.getObjectType(r[1])));
            m.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, B, "setType", "(Ljava/lang/Class;)L" + B + ";", false));
            m.instructions.add(new InsnNode(Opcodes.POP));
        }
        Map<String, String> pairs = new TreeMap<>();
        RegistryTypes1182.scan(m, pairs);
        assertEquals(Map.of("mod/Plant", "mod:plants", "mod/Straw", "mod:straws"), pairs);
    }
}
