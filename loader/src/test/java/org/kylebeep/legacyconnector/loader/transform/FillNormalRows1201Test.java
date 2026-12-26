package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** A 1.20.1 mod's own calls of {@code ForgeHooksClient.fillNormal} reach the layer's: NeoForge's method of that name calculates the normal. */
class FillNormalRows1201Test implements Opcodes {
    @Test
    void bothFormsReachTheLayer() {
        for (String desc : new String[] {"([ILnet/minecraft/core/Direction;)V", "([ILnet/minecraft/core/Direction;Z)V"}) {
            ClassNode n = new ClassNode();
            n.version = V17;
            n.access = ACC_PUBLIC;
            n.name = "addon/Baker";
            n.superName = "java/lang/Object";
            MethodNode m = new MethodNode(ACC_PUBLIC | ACC_STATIC, "bake", desc, null, null);
            n.methods.add(m);
            m.instructions.add(new VarInsnNode(ALOAD, 0));
            m.instructions.add(new VarInsnNode(ALOAD, 1));
            if (desc.contains("Z")) m.instructions.add(new VarInsnNode(ILOAD, 2));
            m.instructions.add(new MethodInsnNode(INVOKESTATIC, "net/neoforged/neoforge/client/ClientHooks", "fillNormal", desc, false));
            m.instructions.add(new InsnNode(RETURN));
            m.maxStack = m.maxLocals = 3;
            Mc1201Hierarchy h = new Mc1201Hierarchy();
            h.add(n);
            Mc1201Migration.apply(n, h);
            MethodInsnNode call = null;
            for (var in : m.instructions) if (in instanceof MethodInsnNode c) call = c;
            assertEquals("org/kylebeep/legacyconnector/v1_20_1/client/FaceNormals1201.fillNormal" + desc, call.owner + "." + call.name + call.desc);
        }
    }
}
