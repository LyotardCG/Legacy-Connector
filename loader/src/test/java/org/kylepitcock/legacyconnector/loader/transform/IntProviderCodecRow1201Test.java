package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** 1.20.1's {@code IntProvider.codec(min, max, codec)} is {@code validateCodec} in 1.21.1 (same arguments and result). */
class IntProviderCodecRow1201Test implements Opcodes {
    private static final String OWNER = "net/minecraft/util/valueproviders/IntProvider";
    private static final String DESC = "(IILcom/mojang/serialization/Codec;)Lcom/mojang/serialization/Codec;";

    @Test
    void boundedCodecCallsAreRenamed() {
        ClassNode n = new ClassNode();
        n.version = V17;
        n.access = ACC_PUBLIC;
        n.name = "test/ModTrunks";
        n.superName = "java/lang/Object";
        MethodNode m = new MethodNode(ACC_PUBLIC | ACC_STATIC, "bounded", "(Lcom/mojang/serialization/Codec;)Lcom/mojang/serialization/Codec;", null, null);
        m.instructions.add(new InsnNode(ICONST_0));
        m.instructions.add(new InsnNode(ICONST_5));
        m.instructions.add(new VarInsnNode(ALOAD, 0));
        m.instructions.add(new MethodInsnNode(INVOKESTATIC, OWNER, "codec", DESC, false));
        m.instructions.add(new InsnNode(ARETURN));
        n.methods.add(m);
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(n);
        Mc1201Migration.apply(n, h);
        MethodInsnNode call = (MethodInsnNode) m.instructions.getLast().getPrevious();
        assertEquals(OWNER + ".validateCodec" + DESC, call.owner + "." + call.name + call.desc);
        assertEquals(INVOKESTATIC, call.getOpcode());
    }
}
