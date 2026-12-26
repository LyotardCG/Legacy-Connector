package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Label;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/** An effect tick that asks for a held key on the server (SoniCraft Demons X-Tras, #726). */
class KeyQuestions1201Test {
    private static final String HELPER = "org/kylebeep/legacyconnector/v1_20_1/migrate/HeldKeys1201.";

    private static ClassNode asking(boolean key) {
        ClassNode n = new ClassNode();
        n.version = Opcodes.V17;
        n.name = "m/GrabbedProcedure";
        n.superName = "java/lang/Object";
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "execute", key ? "()Z" : "()J", null, null);
        m.visitMethodInsn(Opcodes.INVOKESTATIC, "net/minecraft/client/Minecraft", "getInstance", "()Lnet/minecraft/client/Minecraft;", false);
        Label line = new Label();
        m.visitLabel(line);
        m.visitLineNumber(20, line);
        m.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "net/minecraft/client/Minecraft", "getWindow", "()Lcom/mojang/blaze3d/platform/Window;", false);
        m.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "com/mojang/blaze3d/platform/Window", "getWindow", "()J", false);
        if (key) {
            m.visitIntInsn(Opcodes.SIPUSH, 340);
            m.visitMethodInsn(Opcodes.INVOKESTATIC, "com/mojang/blaze3d/platform/InputConstants", "isKeyDown", "(JI)Z", false);
            m.visitInsn(Opcodes.IRETURN);
        } else {
            m.visitInsn(Opcodes.LRETURN);
        }
        n.methods.add(m);
        return n;
    }

    private static List<String> calls(ClassNode n) {
        List<String> out = new ArrayList<>();
        for (var in : n.methods.get(0).instructions) if (in instanceof MethodInsnNode c) out.add(c.owner + "." + c.name + c.desc);
        return out;
    }

    @Test
    void aKeyQuestionNamesNoClientClass() {
        ClassNode n = asking(true);
        assertEquals(1, KeyQuestions1201.apply(n));
        assertEquals(List.of(HELPER + "window()J", HELPER + "isKeyDown(JI)Z"), calls(n));
    }

    @Test
    void theWindowForAnythingElseStays() {
        ClassNode n = asking(false);
        assertEquals(0, KeyQuestions1201.apply(n));
        assertEquals(3, calls(n).size());
    }
}
