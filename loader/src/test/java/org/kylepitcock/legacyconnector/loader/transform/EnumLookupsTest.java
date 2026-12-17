package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.LinkedHashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

class EnumLookupsTest {
    private static ClassNode cls(String name) {
        ClassNode n = new ClassNode();
        n.version = Opcodes.V1_8;
        n.access = Opcodes.ACC_PUBLIC;
        n.name = name;
        n.superName = "java/lang/Object";
        return n;
    }

    @Test
    void genericLookupGetsObjectTwinForCastingCallers() {
        ClassNode utils = cls("example/Utils");
        MethodNode getEnum = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "getEnum", "(Ljava/lang/String;Ljava/lang/Class;)Ljava/lang/Enum;", null, null);
        getEnum.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
        getEnum.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        getEnum.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "java/lang/Enum", "valueOf", "(Ljava/lang/Class;Ljava/lang/String;)Ljava/lang/Enum;", false));
        getEnum.instructions.add(new InsnNode(Opcodes.ARETURN));
        utils.methods.add(getEnum);

        ClassNode user = cls("example/User");
        MethodNode use = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "rarity", "()Ljava/lang/Object;", null, null);
        use.instructions.add(new LdcInsnNode("rare"));
        use.instructions.add(new LdcInsnNode(org.objectweb.asm.Type.getObjectType("legacyconnector/v1_12_2/net/minecraft/item/EnumRarity")));
        use.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "example/Utils", "getEnum", "(Ljava/lang/String;Ljava/lang/Class;)Ljava/lang/Enum;", false));
        use.instructions.add(new TypeInsnNode(Opcodes.CHECKCAST, "legacyconnector/v1_12_2/net/minecraft/item/EnumRarity"));
        use.instructions.add(new InsnNode(Opcodes.ARETURN));
        user.methods.add(use);

        Map<String, ClassNode> nodes = new LinkedHashMap<>();
        nodes.put(utils.name, utils);
        nodes.put(user.name, user);
        assertEquals(1, EnumLookups.apply(nodes));

        MethodInsnNode call = (MethodInsnNode) use.instructions.get(2);
        assertEquals("mcc$obj$getEnum", call.name);
        assertEquals("(Ljava/lang/String;Ljava/lang/Class;)Ljava/lang/Object;", call.desc);
        MethodNode twin = utils.methods.stream().filter(m -> m.name.equals("mcc$obj$getEnum")).findFirst().orElseThrow();
        boolean helper = false;
        for (var insn : twin.instructions) if (insn instanceof MethodInsnNode m && m.owner.endsWith("EnumCompat")) helper = true;
        assertTrue(helper);
        // the original keeps its descriptor and body for callers outside the jar set
        MethodInsnNode original = (MethodInsnNode) getEnum.instructions.get(2);
        assertEquals("java/lang/Enum", original.owner);
    }

    @Test
    void directValueOfWithCastUsesHelperAndUncastStaysAsIs() {
        ClassNode user = cls("example/Direct");
        MethodNode cast = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "a", "(Ljava/lang/Class;Ljava/lang/String;)Ljava/lang/Object;", null, null);
        cast.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        cast.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
        cast.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "java/lang/Enum", "valueOf", "(Ljava/lang/Class;Ljava/lang/String;)Ljava/lang/Enum;", false));
        cast.instructions.add(new TypeInsnNode(Opcodes.CHECKCAST, "example/Kind"));
        cast.instructions.add(new InsnNode(Opcodes.ARETURN));
        MethodNode plain = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "b", "(Ljava/lang/Class;Ljava/lang/String;)Ljava/lang/Enum;", null, null);
        plain.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        plain.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
        plain.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "java/lang/Enum", "valueOf", "(Ljava/lang/Class;Ljava/lang/String;)Ljava/lang/Enum;", false));
        plain.instructions.add(new InsnNode(Opcodes.ARETURN));
        user.methods.add(cast);
        user.methods.add(plain);
        Map<String, ClassNode> nodes = new LinkedHashMap<>();
        nodes.put(user.name, user);
        EnumLookups.apply(nodes);
        assertEquals("org/kylepitcock/legacyconnector/compat/jdk/EnumCompat", ((MethodInsnNode) cast.instructions.get(2)).owner);
        assertEquals("java/lang/Enum", ((MethodInsnNode) plain.instructions.get(2)).owner);
    }
}
