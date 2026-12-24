package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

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
import org.objectweb.asm.tree.VarInsnNode;

/** The loader finds {@code ArgumentTypes.register(name, Class, serializer)} calls with constant name and class. */
class ArgumentTypes1182Test {
    private static final String SER = "mod/ThingArgument$Serializer";

    private static void call(MethodNode m, Object name, String type) {
        if (name instanceof String s) m.instructions.add(new LdcInsnNode(s));
        else m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        m.instructions.add(new LdcInsnNode(Type.getObjectType(type)));
        m.instructions.add(new TypeInsnNode(Opcodes.NEW, SER));
        m.instructions.add(new InsnNode(Opcodes.DUP));
        m.instructions.add(new LdcInsnNode("a constant the serializer takes"));
        m.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, SER, "<init>", "(Ljava/lang/String;)V", false));
        m.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, ArgumentTypes1182.OWNER, "register", ArgumentTypes1182.DESC, false));
    }

    @Test
    void constantCallsGiveTheirIds() {
        MethodNode m = new MethodNode(Opcodes.ACC_STATIC, "setup", "(Ljava/lang/String;)V", null, null);
        call(m, "mod:thing", "mod/ThingArgument");
        call(m, "plain", "mod/PlainArgument");
        call(m, null, "mod/DynamicArgument"); // a name from a parameter: left to the late path
        call(m, "Bad Name", "mod/BadArgument");
        m.instructions.add(new InsnNode(Opcodes.RETURN));
        m.maxStack = 6;
        m.maxLocals = 1;
        Map<String, String> ids = new TreeMap<>();
        ArgumentTypes1182.scan("mod/Setup", m, ids);
        assertEquals(Map.of("mod:thing", "mod.ThingArgument", "minecraft:plain", "mod.PlainArgument"), ids);
    }
}
