package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Label;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** A coremod's call inserted at the end of a constructor (Player API's afterLocalConstructing) runs at the end of the shim class's constructors. */
class CoremodConstructorTailsTest {
    private static final String OWNER = "net/minecraft/client/entity/EntityPlayerSP";
    private static final String DESC = "(Lnet/minecraft/client/Minecraft;I)V";

    /** {@code <init>(Minecraft, int)}: super(), this.x = dim, [inserted], return. */
    private static ClassNode player(boolean inserted, boolean branch) {
        ClassNode c = new ClassNode();
        c.visit(Opcodes.V1_6, Opcodes.ACC_PUBLIC, OWNER, null, "java/lang/Object", null);
        MethodNode init = (MethodNode) c.visitMethod(Opcodes.ACC_PUBLIC, "<init>", DESC, null, null);
        init.visitVarInsn(Opcodes.ALOAD, 0);
        init.visitMethodInsn(Opcodes.INVOKESPECIAL, "java/lang/Object", "<init>", "()V", false);
        init.visitVarInsn(Opcodes.ALOAD, 0);
        init.visitVarInsn(Opcodes.ILOAD, 2);
        init.visitFieldInsn(Opcodes.PUTFIELD, OWNER, "dimension", "I");
        if (inserted) {
            Label skip = new Label();
            if (branch) {
                init.visitVarInsn(Opcodes.ILOAD, 2);
                init.visitJumpInsn(Opcodes.IFEQ, skip);
            }
            init.visitVarInsn(Opcodes.ALOAD, 0);
            init.visitVarInsn(Opcodes.ALOAD, 1);
            init.visitVarInsn(Opcodes.ILOAD, 2);
            init.visitMethodInsn(Opcodes.INVOKESTATIC, "api/Api", "afterLocalConstructing", "(Ljava/lang/Object;Lnet/minecraft/client/Minecraft;I)V", false);
            if (branch) init.visitLabel(skip);
        }
        init.visitInsn(Opcodes.RETURN);
        init.visitMaxs(4, 3);
        return c;
    }

    @Test
    void aStraightLineCallBeforeTheReturnIsATail() {
        List<String> why = new ArrayList<>();
        var tails = CoremodConstructorTails.find(player(false, false), player(true, false), why);
        assertEquals(1, tails.size(), why.toString());
        assertEquals(DESC, tails.get(0).desc());
        assertEquals(4, tails.get(0).code().size());

        ClassNode mixin = new ClassNode();
        mixin.name = "mcc_coremod/jx/EntityPlayerSPAdditions";
        CoremodConstructorTails.apply(mixin, OWNER, tails.get(0), 0, code -> { });
        MethodNode body = mixin.methods.stream().filter(m -> m.name.equals("mcc$ctorTail$0")).findFirst().orElseThrow();
        assertEquals(DESC, body.desc);
        MethodNode handler = mixin.methods.stream().filter(m -> m.name.equals("mcc$ctorTail$0$inject")).findFirst().orElseThrow();
        assertEquals("Lorg/spongepowered/asm/mixin/injection/Inject;", handler.visibleAnnotations.get(0).desc);
        assertTrue(handler.visibleAnnotations.get(0).values.toString().contains("<init>"));
        boolean takes = false, calls = false;
        for (var i : handler.instructions) {
            if (i instanceof MethodInsnNode m && m.name.equals(CoremodConstructorTails.TAKE) && m.owner.equals(OWNER)
                    && m.desc.equals("(Ljava/lang/String;)[Ljava/lang/Object;") && m.getPrevious() instanceof org.objectweb.asm.tree.LdcInsnNode ldc && DESC.equals(ldc.cst)) takes = true;
            if (i instanceof MethodInsnNode m && m.name.equals("mcc$ctorTail$0") && m.owner.equals(mixin.name)) calls = true;
        }
        assertTrue(takes && calls, "the handler takes the legacy arguments from the shim object and runs the tail");
    }

    @Test
    void codeAfterTheSuperCallRunsFirst() {
        // Player API: this.api = create(this) right after super(), afterLocalConstructing(...) before the return
        ClassNode after = player(true, false);
        var init = after.methods.get(0);
        AbstractInsnNode superCall = null;
        for (var i : init.instructions) if (i instanceof MethodInsnNode m && m.name.equals("<init>")) superCall = i;
        InsnList head = new InsnList();
        head.add(new VarInsnNode(Opcodes.ALOAD, 0));
        head.add(new VarInsnNode(Opcodes.ALOAD, 0));
        head.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "api/Api", "create", "(Ljava/lang/Object;)Lapi/Api;", false));
        head.add(new FieldInsnNode(Opcodes.PUTFIELD, OWNER, "api", "Lapi/Api;"));
        init.instructions.insert(superCall, head);
        List<String> why = new ArrayList<>();
        var tails = CoremodConstructorTails.find(player(false, false), after, why);
        assertEquals(1, tails.size(), why.toString());
        List<String> calls = new ArrayList<>();
        for (var i : tails.get(0).code()) if (i instanceof MethodInsnNode m) calls.add(m.name);
        assertEquals(List.of("create", "afterLocalConstructing"), calls);
        assertEquals(8, tails.get(0).code().size());
    }

    @Test
    void anythingElseIsLeftAlone() {
        List<String> why = new ArrayList<>();
        assertTrue(CoremodConstructorTails.find(player(false, false), player(true, true), why).isEmpty());
        assertTrue(why.get(0).contains("branches"), why.toString());

        // a change before the end
        ClassNode after = player(false, false);
        var init = after.methods.get(0);
        init.instructions.insert(init.instructions.getFirst(), new org.objectweb.asm.tree.InsnNode(Opcodes.NOP));
        why.clear();
        assertTrue(CoremodConstructorTails.find(player(false, false), after, why).isEmpty());
        assertTrue(why.get(0).contains("changed before its end"), why.toString());

        // an unchanged constructor says nothing
        why.clear();
        assertTrue(CoremodConstructorTails.find(player(false, false), player(false, false), why).isEmpty());
        assertTrue(why.isEmpty());
    }
}
