package org.kylepitcock.legacyconnector.loader.transform;

import org.junit.jupiter.api.Test;
import org.kylepitcock.legacyconnector.loader.transform.mixin1201.ShadowsToSuper;
import org.kylepitcock.legacyconnector.loader.transform.mixin1201.TargetRemap;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Forge 1.19.2 {@code Screen.renderTooltipInternal} is 1.21.1 {@code GuiGraphics.renderTooltipInternal} (a tooltip library's mixin of the old screen
 * method): the pieces that let such a mixin move whole. A shadow only the field initializers set goes, a split copy drops a parent it does not use, the
 * handlers that moved leave the original, a shadow the new target declares itself stays one, and an S row's capture map hands a locals-capturing
 * handler the locals it captured in 1.19.2.
 */
class MovedScreenTooltip1201Test {
    private static final String MIXIN = "test/ScreenMixin";
    private static final String STACK = "Lnet/minecraft/world/item/ItemStack;";
    private static final String GRAPHICS = "net/minecraft/client/gui/GuiGraphics";
    private static final String SHADOW = "Lorg/spongepowered/asm/mixin/Shadow;";

    private static MethodNode ctor(String parent, String field, String desc) {
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC, "<init>", "()V", null, null);
        InsnList il = new InsnList();
        il.add(new VarInsnNode(Opcodes.ALOAD, 0));
        il.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, parent, "<init>", "()V", false));
        il.add(new VarInsnNode(Opcodes.ALOAD, 0));
        il.add(new InsnNode(Opcodes.ACONST_NULL));
        il.add(new FieldInsnNode(Opcodes.PUTFIELD, MIXIN, field, desc));
        il.add(new InsnNode(Opcodes.RETURN));
        m.instructions = il;
        return m;
    }

    private static MethodNode reader(String name, String field, String desc, int access) {
        MethodNode m = new MethodNode(access, name, "()V", null, null);
        InsnList il = new InsnList();
        il.add(new VarInsnNode(Opcodes.ALOAD, 0));
        il.add(new FieldInsnNode(Opcodes.GETFIELD, MIXIN, field, desc));
        il.add(new InsnNode(Opcodes.POP));
        il.add(new InsnNode(Opcodes.RETURN));
        m.instructions = il;
        return m;
    }

    @Test
    void aShadowOnlyTheFieldInitializersSetIsRemovedWithTheWrites() {
        MethodNode init = ctor("java/lang/Object", "tooltipFont", "Lnet/minecraft/client/gui/Font;");
        FieldNode f = new FieldNode(Opcodes.ACC_PRIVATE, "tooltipFont", "Lnet/minecraft/client/gui/Font;", null, null);
        assertTrue(Mixin1201.dropConstructorOnlyShadow(f, Set.of(init), MIXIN));
        for (AbstractInsnNode in : init.instructions) assertFalse(in instanceof FieldInsnNode, "no write is left");
        // the value and the receiver are popped: the constructor's stack still balances
        long pops = java.util.stream.StreamSupport.stream(init.instructions.spliterator(), false).filter(i -> i.getOpcode() == Opcodes.POP).count();
        assertEquals(2, pops);
        // a read anywhere keeps the field (and the mixin's own checks then decide)
        MethodNode init2 = ctor("java/lang/Object", "tooltipFont", "Lnet/minecraft/client/gui/Font;");
        assertFalse(Mixin1201.dropConstructorOnlyShadow(f, Set.of(init2, reader("use", "tooltipFont", "Lnet/minecraft/client/gui/Font;", Opcodes.ACC_PRIVATE)), MIXIN));
    }

    @Test
    void aSplitCopyThatUsesNothingOfItsParentExtendsObject() {
        ClassNode copy = new ClassNode();
        copy.name = MIXIN + "$Moved";
        copy.superName = "net/minecraft/client/gui/components/events/AbstractContainerEventHandler";
        MethodNode init = new MethodNode(Opcodes.ACC_PUBLIC, "<init>", "()V", null, null);
        init.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        init.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, copy.superName, "<init>", "()V", false));
        init.instructions.add(new InsnNode(Opcodes.RETURN));
        copy.methods.add(init);
        assertTrue(Mixin1201.reparentSplitCopy(copy));
        assertEquals("java/lang/Object", copy.superName);
        assertEquals("java/lang/Object", ((MethodInsnNode) init.instructions.get(1)).owner);

        // a call of an inherited method keeps the parent
        ClassNode uses = new ClassNode();
        uses.name = MIXIN + "$Moved";
        uses.superName = "net/minecraft/client/gui/components/events/AbstractContainerEventHandler";
        MethodNode m = new MethodNode(Opcodes.ACC_PRIVATE, "handler", "()V", null, null);
        m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        m.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, uses.name, "isDragging", "()Z", false));
        m.instructions.add(new InsnNode(Opcodes.POP));
        m.instructions.add(new InsnNode(Opcodes.RETURN));
        uses.methods.add(m);
        assertFalse(Mixin1201.reparentSplitCopy(uses));
        assertEquals("net/minecraft/client/gui/components/events/AbstractContainerEventHandler", uses.superName);
    }

    @Test
    void movedHandlersLeaveTheOriginalUnlessSomethingCallsThem() {
        ClassNode node = new ClassNode();
        node.name = MIXIN;
        MethodNode dead = reader("head", "tooltipStack", STACK, Opcodes.ACC_PRIVATE);
        MethodNode called = reader("tail", "tooltipStack", STACK, Opcodes.ACC_PRIVATE);
        MethodNode open = reader("post", "tooltipStack", STACK, Opcodes.ACC_PUBLIC);
        MethodNode caller = new MethodNode(Opcodes.ACC_PUBLIC, "other", "()V", null, null);
        caller.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        caller.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, MIXIN, "tail", "()V", false));
        caller.instructions.add(new InsnNode(Opcodes.RETURN));
        node.methods.addAll(List.of(dead, called, open, caller));
        assertEquals(1, Mixin1201.removeUncalled(node, List.of(dead, called, open)));
        assertFalse(node.methods.contains(dead));
        assertTrue(node.methods.contains(called), "another method calls it");
        assertTrue(node.methods.contains(open), "a public method may be called from outside");
    }

    @Test
    void aShadowTheNewTargetDeclaresItselfStaysAShadow() {
        ClassNode copy = new ClassNode();
        copy.name = MIXIN + "$Moved";
        copy.superName = "java/lang/Object";
        FieldNode f = new FieldNode(Opcodes.ACC_PRIVATE, "tooltipStack", STACK, null, null);
        f.visibleAnnotations = new ArrayList<>(List.of(new AnnotationNode(SHADOW)));
        copy.fields.add(f);
        MethodNode head = reader("head", "tooltipStack", STACK, Opcodes.ACC_PRIVATE);
        ((FieldInsnNode) head.instructions.get(1)).owner = copy.name;
        copy.methods.add(head);
        McMembers1201.setForTests(java.util.Map.of(GRAPHICS, new McMembers1201.Members(Set.of(), Set.of("tooltipStack:" + STACK)),
                "net/minecraft/client/gui/screens/Screen", new McMembers1201.Members(Set.of(), Set.of("font:Lnet/minecraft/client/gui/Font;"))));
        try {
            // Screen (the old target) has no such field: only the new target's own field lets the copy keep it
            assertNotNull(ShadowsToSuper.rewrite(copy, "net/minecraft/client/gui/screens/Screen", List.of(), s -> List.of()));
            assertNull(ShadowsToSuper.rewrite(copy, "net/minecraft/client/gui/screens/Screen", List.of(GRAPHICS), s -> List.of()));
        } finally {
            McMembers1201.setForTests(null);
        }
        assertTrue(copy.fields.contains(f));
        FieldInsnNode read = (FieldInsnNode) copy.methods.get(0).instructions.get(1);
        assertEquals(copy.name, read.owner, "the read is left on the mixin (not rewritten to a super class)");
    }

    @Test
    void anSRowsCaptureMapHandsTheOldHandlerItsLocals() {
        String oldDesc = "(Lcom/mojang/blaze3d/vertex/PoseStack;Ljava/util/List;II)V";
        TargetRemap.Scoped s = TargetRemap.scoped(GRAPHICS, "renderTooltipInternal", oldDesc, "Lnet/minecraft/client/renderer/entity/ItemRenderer;blitOffset:F");
        assertNotNull(s);
        assertEquals("Lcom/mojang/blaze3d/vertex/PoseStack;popPose()V", s.atNew());
        assertEquals("-", s.ordinal());
        assertArrayEquals(new int[] {0, 1, 2, 6, 7}, s.captureMap());

        String pre = "Lnet/neoforged/neoforge/client/event/RenderTooltipEvent$Pre;";
        ClassNode node = new ClassNode();
        node.name = MIXIN + "$Moved";
        node.superName = "java/lang/Object";
        MethodNode handler = new MethodNode(Opcodes.ACC_PRIVATE, "post", "(Lcom/mojang/blaze3d/vertex/PoseStack;Ljava/util/List;IILorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;"
                + pre + "IIII)V", null, null);
        handler.instructions.add(new InsnNode(Opcodes.RETURN));
        AnnotationNode inject = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/Inject;");
        inject.values = new ArrayList<>(List.of("method", new ArrayList<>(List.of("renderTooltipInternal"))));
        handler.visibleAnnotations = new ArrayList<>(List.of(inject));
        node.methods.add(handler);
        TargetRemap.Entry e = TargetRemap.method(GRAPHICS, "renderTooltipInternal", oldDesc);
        assertNotNull(e);
        assertTrue(e.keepsLocals());
        TargetRemap.captureAt(inject, s);
        assertTrue(TargetRemap.wrap(node, handler, inject, e));
        MethodNode w = node.methods.stream().filter(m -> m.name.equals("post$mcc1201")).findFirst().orElseThrow();
        assertEquals("(Lnet/minecraft/client/gui/Font;Ljava/util/List;IILnet/minecraft/client/gui/screens/inventory/tooltip/ClientTooltipPositioner;"
                + "Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;" + pre + "IIIILorg/joml/Vector2ic;II)V", w.desc);
        // this, pose of this, components, x, y, callback, then pre event, width, height and the drawn position (slots 13 and 14), not the positioner sizes
        List<Integer> loads = new ArrayList<>();
        for (AbstractInsnNode in : w.instructions) if (in instanceof VarInsnNode v) loads.add(v.var);
        assertEquals(List.of(0, 0, 2, 3, 4, 6, 7, 8, 9, 13, 14), loads);
    }
}
