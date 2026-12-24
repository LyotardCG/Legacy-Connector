package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** A legacy recipe unifier's {@code @Inject} into RecipeManager.apply: its handler works on the layer's legacy view of the recipe map. */
class RecipeJsonHooks1201Test implements Opcodes {
    private static final String HANDLER = "(Ljava/util/Map;Lnet/minecraft/server/packs/resources/ResourceManager;"
            + "Lnet/minecraft/util/profiling/ProfilerFiller;Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;)V";
    private static final String APPLY = "apply(Ljava/util/Map;Lnet/minecraft/server/packs/resources/ResourceManager;"
            + "Lnet/minecraft/util/profiling/ProfilerFiller;)V";

    private static MethodNode handler(ClassNode node, String annotation, String selector, boolean twoReturns) {
        MethodNode m = new MethodNode(ACC_PRIVATE, "runTransformation", HANDLER, null, null);
        AnnotationNode inject = new AnnotationNode(annotation);
        inject.values = new ArrayList<>(List.of("method", List.of(selector)));
        m.visibleAnnotations = new ArrayList<>(List.of(inject));
        if (twoReturns) {
            LabelNode skip = new LabelNode();
            m.instructions.add(new VarInsnNode(ALOAD, 1));
            m.instructions.add(new JumpInsnNode(IFNONNULL, skip));
            m.instructions.add(new InsnNode(RETURN));
            m.instructions.add(skip);
        }
        m.instructions.add(new VarInsnNode(ALOAD, 1));
        m.instructions.add(new MethodInsnNode(INVOKESTATIC, "com/example/Unifier", "onRecipeManagerReload", "(Ljava/util/Map;)V", false));
        m.instructions.add(new InsnNode(RETURN));
        m.maxLocals = 5;
        m.maxStack = 1;
        node.methods.add(m);
        return m;
    }

    private static List<String> calls(MethodNode m) {
        List<String> out = new ArrayList<>();
        for (AbstractInsnNode in : m.instructions) if (in instanceof MethodInsnNode c && c.owner.equals(RecipeJsonHooks1201.HELPER)) out.add(c.name);
        return out;
    }

    @Test
    void aRecipeMapHandlerWorksOnTheLegacyViewAndCommitsBeforeEveryReturn() {
        ClassNode node = new ClassNode();
        node.name = "com/example/mixin/RecipeManagerMixin";
        MethodNode m = handler(node, "Lorg/spongepowered/asm/mixin/injection/Inject;", APPLY, true);

        assertEquals(1, RecipeJsonHooks1201.apply(node, RecipeJsonHooks1201.TARGET));

        assertEquals(List.of("enter", "exit", "exit"), calls(m), "enter first, exit before each of the two returns");
        AbstractInsnNode first = m.instructions.getFirst();
        assertInstanceOf(VarInsnNode.class, first);
        assertEquals(1, ((VarInsnNode) first).var, "the map argument");
        AbstractInsnNode owner = first.getNext();
        assertInstanceOf(org.objectweb.asm.tree.LdcInsnNode.class, owner);
        assertEquals("com/example/mixin/RecipeManagerMixin", ((org.objectweb.asm.tree.LdcInsnNode) owner).cst, "the hook's class goes to the view");
        assertEquals("(Ljava/util/Map;Ljava/lang/String;)Ljava/util/Map;", ((MethodInsnNode) owner.getNext()).desc);
        AbstractInsnNode store = owner.getNext().getNext();
        assertEquals(ASTORE, store.getOpcode());
        assertEquals(1, ((VarInsnNode) store).var, "the view replaces the argument for the rest of the body");
        assertEquals(0, RecipeJsonHooks1201.apply(node, RecipeJsonHooks1201.TARGET), "a second pass does not wrap again");
    }

    @Test
    void otherTargetsAndOtherInjectorsAreLeftAlone() {
        ClassNode node = new ClassNode();
        node.name = "com/example/mixin/Other";
        MethodNode modify = handler(node, "Lorg/spongepowered/asm/mixin/injection/ModifyVariable;", APPLY, false);
        assertEquals(0, RecipeJsonHooks1201.apply(node, RecipeJsonHooks1201.TARGET), "a handler returning the map would return the view");
        assertTrue(calls(modify).isEmpty());

        ClassNode elsewhere = new ClassNode();
        elsewhere.name = "com/example/mixin/Elsewhere";
        handler(elsewhere, "Lorg/spongepowered/asm/mixin/injection/Inject;", APPLY, false);
        assertEquals(0, RecipeJsonHooks1201.apply(elsewhere, "net/minecraft/server/ServerAdvancementManager"));
    }

    @Test
    void selectorForms() {
        assertTrue(RecipeJsonHooks1201.selectsApply("apply"));
        assertTrue(RecipeJsonHooks1201.selectsApply("m_5787_"));
        assertTrue(RecipeJsonHooks1201.selectsApply(APPLY));
        assertTrue(RecipeJsonHooks1201.selectsApply("Lnet/minecraft/world/item/crafting/RecipeManager;" + APPLY));
        assertFalse(RecipeJsonHooks1201.selectsApply("apply(Lnet/minecraft/server/packs/resources/ResourceManager;)V"), "another overload");
        assertFalse(RecipeJsonHooks1201.selectsApply("getRecipeFor"));
    }
}
