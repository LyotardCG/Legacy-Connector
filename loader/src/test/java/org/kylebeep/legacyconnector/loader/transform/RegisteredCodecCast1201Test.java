package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

/** ATM8 server: a biome modifier registered in code whose codec() casts its registry object's value, a map codec in 1.21.1, to Codec. */
class RegisteredCodecCast1201Test {
    private static final String CODEC = "com/mojang/serialization/Codec";

    private static MethodNode translated(MethodInsnNode source) {
        ClassNode node = new ClassNode();
        node.version = Opcodes.V17;
        node.access = Opcodes.ACC_PUBLIC;
        node.name = "mod/Modifier";
        node.superName = "java/lang/Object";
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "read", "(Ljava/util/function/Supplier;)L" + CODEC + ";", null, null);
        m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        if (source != null) m.instructions.add(source);
        m.instructions.add(new TypeInsnNode(Opcodes.CHECKCAST, CODEC));
        m.instructions.add(new InsnNode(Opcodes.ARETURN));
        m.maxStack = 1;
        m.maxLocals = 1;
        node.methods.add(m);
        Mc1201Migration.apply(node, new Mc1201Hierarchy(), Mc1201Tables.forSource("1.19.2"));
        return node.methods.stream().filter(x -> x.name.equals("read")).findFirst().orElseThrow();
    }

    private static boolean casts(MethodNode m) {
        return Arrays.stream(m.instructions.toArray()).anyMatch(in -> in instanceof TypeInsnNode t && t.getOpcode() == Opcodes.CHECKCAST && t.desc.equals(CODEC));
    }

    @Test
    void aSuppliedValueIsTakenAsACodec() {
        MethodNode m = translated(new MethodInsnNode(Opcodes.INVOKEINTERFACE, "java/util/function/Supplier", "get", "()Ljava/lang/Object;", true));
        assertTrue(!casts(m), "the plain cast is gone");
        assertEquals(1, Arrays.stream(m.instructions.toArray()).filter(in -> in instanceof MethodInsnNode c && c.name.equals("asCodec")).count());
    }

    @Test
    void anyOtherCastStays() {
        assertTrue(casts(translated(null)));
    }
}
