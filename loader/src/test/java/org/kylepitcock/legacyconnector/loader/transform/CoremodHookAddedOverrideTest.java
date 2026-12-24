package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Label;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

/** A game method a transformer adds as an override that asks the mod's hook first (a player renderer's renderModel): a head place of its own. */
class CoremodHookAddedOverrideTest {
    private static final String DESC = "(Lnet/minecraft/entity/EntityLivingBase;FFFFFF)V";

    private static ClassNode plain() {
        ClassNode n = new ClassNode();
        n.visit(Opcodes.V1_6, Opcodes.ACC_PUBLIC, "net/minecraft/client/renderer/entity/RenderPlayer", null,
                "net/minecraft/client/renderer/entity/RendererLivingEntity", null);
        return n;
    }

    /** {@code if (Hooks.onModel(this, e, f...)) return; super.func_77036_a(e, f...);} plus a mod-named added method with a hook call. */
    private static ClassNode patched() {
        ClassNode n = plain();
        MethodNode m = (MethodNode) n.visitMethod(Opcodes.ACC_PROTECTED, "func_77036_a", DESC, null, null);
        m.visitCode();
        m.visitVarInsn(Opcodes.ALOAD, 0);
        m.visitVarInsn(Opcodes.ALOAD, 1);
        for (int i = 2; i <= 7; i++) m.visitVarInsn(Opcodes.FLOAD, i);
        m.visitMethodInsn(Opcodes.INVOKESTATIC, "mod/Hooks", "onModel",
                "(Lnet/minecraft/client/renderer/entity/RenderPlayer;Lnet/minecraft/entity/EntityLivingBase;FFFFFF)Z", false);
        Label go = new Label();
        m.visitJumpInsn(Opcodes.IFEQ, go);
        m.visitInsn(Opcodes.RETURN);
        m.visitLabel(go);
        m.visitVarInsn(Opcodes.ALOAD, 0);
        m.visitVarInsn(Opcodes.ALOAD, 1);
        for (int i = 2; i <= 7; i++) m.visitVarInsn(Opcodes.FLOAD, i);
        m.visitMethodInsn(Opcodes.INVOKESPECIAL, "net/minecraft/client/renderer/entity/RendererLivingEntity", "func_77036_a", DESC, false);
        m.visitInsn(Opcodes.RETURN);
        m.visitEnd();
        MethodNode own = (MethodNode) n.visitMethod(Opcodes.ACC_PUBLIC, "mod$extra", "()V", null, null);
        own.visitCode();
        own.visitMethodInsn(Opcodes.INVOKESTATIC, "mod/Hooks", "extra", "()V", false);
        own.visitInsn(Opcodes.RETURN);
        own.visitEnd();
        return n;
    }

    @Test
    void addedOverrideIsAHeadPlace() {
        List<CoremodHookDiscovery.Hook> hooks = CoremodHookDiscovery.hooks(plain(), patched());
        assertEquals(1, hooks.size(), hooks.toString());
        CoremodHookDiscovery.Hook h = hooks.getFirst();
        assertEquals("onModel", h.name());
        assertEquals("net/minecraft/client/renderer/entity/RenderPlayer.func_77036_a" + DESC + "#head", h.site());
    }
}
