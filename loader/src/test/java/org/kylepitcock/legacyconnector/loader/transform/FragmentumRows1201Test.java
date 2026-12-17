package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.Type;

/** The Fragmentum 1.20.1 to 1.21.1 row: a payload's {@code new Info(class, encoder, decoder, handler)} calls the 1.21.1 constructor with converted arguments. */
class FragmentumRows1201Test implements Opcodes {
    private static final String INFO = "dev/obscuria/fragmentum/api/network/PacketPayload$Info";
    private static final String COMPAT = "org/kylepitcock/legacyconnector/v1_20_1/migrate/FragmentumCompat";

    @Test
    void theOldConstructorGetsATypeACodecAndAHandler() {
        ClassNode c = new ClassNode();
        c.version = V17;
        c.access = ACC_PUBLIC;
        c.name = "test/Payload";
        c.superName = "java/lang/Object";
        MethodNode m = new MethodNode(ACC_PUBLIC | ACC_STATIC, "info", "()L" + INFO + ";", null, null);
        m.instructions.add(new TypeInsnNode(NEW, INFO));
        m.instructions.add(new InsnNode(DUP));
        m.instructions.add(new LdcInsnNode(Type.getObjectType("test/Payload")));
        m.instructions.add(new InsnNode(ACONST_NULL));
        m.instructions.add(new InsnNode(ACONST_NULL));
        m.instructions.add(new InsnNode(ACONST_NULL));
        m.instructions.add(new MethodInsnNode(INVOKESPECIAL, INFO, "<init>",
                "(Ljava/lang/Class;Ljava/util/function/BiConsumer;Ljava/util/function/Function;Ljava/util/function/BiConsumer;)V", false));
        m.instructions.add(new InsnNode(ARETURN));
        m.maxLocals = 0;
        c.methods.add(m);
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(c);
        Mc1201Migration.apply(c, h);

        List<MethodInsnNode> calls = new ArrayList<>();
        for (AbstractInsnNode in : m.instructions) if (in instanceof MethodInsnNode mi) calls.add(mi);
        MethodInsnNode ctor = calls.get(calls.size() - 1);
        assertEquals(INVOKESPECIAL, ctor.getOpcode());
        assertEquals(INFO, ctor.owner);
        assertEquals("(Ljava/lang/Class;Lnet/minecraft/network/protocol/common/custom/CustomPacketPayload$Type;Lnet/minecraft/network/codec/StreamCodec;"
                + "Lorg/apache/logging/log4j/util/BiConsumer;)V", ctor.desc);
        assertEquals(List.of("payloadType(Ljava/lang/Class;)Lnet/minecraft/network/protocol/common/custom/CustomPacketPayload$Type;",
                "codec(Ljava/util/function/BiConsumer;Ljava/util/function/Function;)Lnet/minecraft/network/codec/StreamCodec;",
                "handler(Ljava/util/function/BiConsumer;)Lorg/apache/logging/log4j/util/BiConsumer;"),
                calls.stream().filter(mi -> mi.owner.equals(COMPAT)).map(mi -> mi.name + mi.desc).toList());
        // the NEW and its DUP stay: the object is still the library's own Info
        assertTrue(m.instructions.getFirst() instanceof TypeInsnNode t && t.desc.equals(INFO));
    }
}
