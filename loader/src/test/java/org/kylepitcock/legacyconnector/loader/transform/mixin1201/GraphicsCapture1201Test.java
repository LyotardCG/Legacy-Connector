package org.kylepitcock.legacyconnector.loader.transform.mixin1201;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;
import org.objectweb.asm.tree.InsnNode;

/**
 * A 1.19.2 {@code @ModifyVariable} of a local of {@code AbstractContainerScreen.renderSlot(PoseStack, Slot)} (a STORE point picked by index) whose handler
 * also captures the target's parameters: 1.20.1+ declares {@code renderSlot(GuiGraphics, Slot)}, and Mixin rejected the handler's PoseStack ("invalid
 * signature"), so the slot hook of a container screen did not apply. The handler now takes the GuiGraphics and reads its pose on entry.
 */
class GraphicsCapture1201Test {
    private static final String HOST = "net/minecraft/client/gui/screens/inventory/AbstractContainerScreen";
    private static final String STACK = "Lnet/minecraft/world/item/ItemStack;";
    private static final String SLOT = "Lnet/minecraft/world/inventory/Slot;";
    private static final String PS = "Lcom/mojang/blaze3d/vertex/PoseStack;";
    private static final String GG = "Lnet/minecraft/client/gui/GuiGraphics;";
    private static final String MODIFY_VARIABLE = "Lorg/spongepowered/asm/mixin/injection/ModifyVariable;";
    private static final String NEW_TARGET = "(" + GG + SLOT + ")V";

    private static HostIndex index(List<String> overloads) {
        return new HostIndex() {
            public boolean hasClass(String owner) { return HOST.equals(owner); }
            public Lookup methods(String owner, String name) {
                if (!HOST.equals(owner)) return null;
                return "renderSlot".equals(name) ? new Lookup(overloads, overloads, true) : new Lookup(List.of(), List.of(), true);
            }
            public Boolean isStatic(String owner, String name, String desc) { return HOST.equals(owner) ? Boolean.FALSE : null; }
            public Boolean hasField(String owner, String name) { return null; }
        };
    }

    private static MethodNode handler(String selector) {
        MethodNode m = new MethodNode(Opcodes.ACC_PRIVATE, "changeStackForDisplay", "(" + STACK + PS + SLOT + ")" + STACK, null, null);
        AnnotationNode at = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/At;");
        at.values = new ArrayList<>(List.of("value", "STORE", "ordinal", 0));
        AnnotationNode a = new AnnotationNode(MODIFY_VARIABLE);
        a.values = new ArrayList<>(List.of("method", new ArrayList<>(List.of(selector)), "index", 5, "at", at));
        m.visibleAnnotations = new ArrayList<>(List.of(a));
        m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
        m.instructions.add(new InsnNode(Opcodes.ARETURN));
        m.maxLocals = 4;
        m.maxStack = 1;
        return m;
    }

    private static ClassNode mixin(MethodNode handler) {
        ClassNode node = new ClassNode();
        node.name = "mod/mixin/AbstractContainerScreenMixin";
        node.methods.add(handler);
        return node;
    }

    @SuppressWarnings("unchecked")
    private static String selector(MethodNode h) {
        List<Object> v = h.visibleAnnotations.get(0).values;
        return (String) ((List<Object>) v.get(v.indexOf("method") + 1)).get(0);
    }

    @Test
    void aCapturedPoseStackIsTakenAsTheGraphicsObject() {
        MethodNode h = handler("renderSlot");
        InjectionRepair.Counts counts = new InjectionRepair.Counts();
        assertTrue(InjectionRepair.run(mixin(h), List.of(HOST), index(List.of(NEW_TARGET)), java.util.Map.of(), counts));
        assertEquals("(" + STACK + GG + SLOT + ")" + STACK, h.desc, "the handler takes what 1.21.1 passes");
        assertEquals("renderSlot" + NEW_TARGET, selector(h), "the selector is pinned to the one overload");
        AbstractInsnNode first = h.instructions.getFirst();
        assertEquals(2, ((VarInsnNode) first).var, "the captured graphics (slot 2, after this and the value) is read");
        MethodInsnNode pose = (MethodInsnNode) first.getNext();
        assertEquals("org/kylepitcock/legacyconnector/v1_19_2/migrate/Gui1192.pose", pose.owner + "." + pose.name);
        assertEquals(Opcodes.ASTORE, first.getNext().getNext().getOpcode(), "the pose goes back into the slot the body reads");
        assertTrue(counts.notes.stream().anyMatch(n -> n.contains("captured PoseStack")), counts.notes.toString());
    }

    @Test
    void anotherChangeIsNotThisRule() {
        // the slot parameter changed as well: not only PoseStack -> GuiGraphics, so the handler stays as it was
        MethodNode h = handler("renderSlot");
        InjectionRepair.Counts counts = new InjectionRepair.Counts();
        InjectionRepair.run(mixin(h), List.of(HOST), index(List.of("(" + GG + "I)V")), java.util.Map.of(), counts);
        assertEquals("(" + STACK + PS + SLOT + ")" + STACK, h.desc);
        // two overloads: nothing proves which one the mod meant
        MethodNode h2 = handler("renderSlot");
        InjectionRepair.run(mixin(h2), List.of(HOST), index(List.of(NEW_TARGET, "(" + GG + SLOT + "I)V")), java.util.Map.of(), new InjectionRepair.Counts());
        assertEquals("(" + STACK + PS + SLOT + ")" + STACK, h2.desc);
    }
}
