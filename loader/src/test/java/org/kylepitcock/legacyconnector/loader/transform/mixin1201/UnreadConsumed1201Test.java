package org.kylepitcock.legacyconnector.loader.transform.mixin1201;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * 1.20.1 {@code EnchantmentHelper.getAvailableEnchantmentResults(level, stack, treasure)} takes the candidate enchantments as a {@code Stream} in 1.21:
 * the M row rebuilds the treasure flag by reading the stream, which only an {@code @Overwrite} may do. An injector at its return whose handler captures
 * the parameters but never reads the flag (a scripting mod's filter event: level, stack and the list) is wrapped all the same, handed a constant flag,
 * and the stream stays the original's. A handler that reads the flag is still not wrapped.
 */
class UnreadConsumed1201Test {
    private static final String STACK = "Lnet/minecraft/world/item/ItemStack;";
    private static final String CIR = "Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfoReturnable;";
    private static final String NEW = "(I" + STACK + "Ljava/util/stream/Stream;)Ljava/util/List;";
    private static final TargetRemap.Entry ROW = new TargetRemap.Entry(NEW, List.of("0", "1", "MixinTargetCompat.treasureOf@2"), "", List.of("overwriteOnly"));

    private static MethodNode handler(boolean readsFlag) {
        MethodNode m = new MethodNode(Opcodes.ACC_PRIVATE | Opcodes.ACC_STATIC, "onResults", "(I" + STACK + "Z" + CIR + ")V", null, null);
        if (readsFlag) {
            m.instructions.add(new VarInsnNode(Opcodes.ILOAD, 2));
            m.instructions.add(new InsnNode(Opcodes.POP));
        }
        m.instructions.add(new VarInsnNode(Opcodes.ILOAD, 0));
        m.instructions.add(new InsnNode(Opcodes.POP));
        m.instructions.add(new InsnNode(Opcodes.RETURN));
        m.maxLocals = 4;
        m.maxStack = 1;
        return m;
    }

    private static AnnotationNode inject(MethodNode h) {
        AnnotationNode at = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/At;");
        at.values = new ArrayList<>(List.of("value", "RETURN"));
        AnnotationNode a = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/Inject;");
        a.values = new ArrayList<>(List.of("method", new ArrayList<>(List.of("getAvailableEnchantmentResults" + NEW)), "at", at));
        h.visibleAnnotations = new ArrayList<>(List.of(a));
        return a;
    }

    @Test
    void anUnreadFlagIsHandedAConstantAndTheStreamStaysTheOriginals() {
        MethodNode h = handler(false);
        AnnotationNode a = inject(h);
        ClassNode node = new ClassNode();
        node.name = "mod/mixin/EnchantmentHelperMixin";
        node.methods.add(h);
        assertTrue(TargetRemap.wrap(node, h, a, ROW));
        MethodNode w = node.methods.stream().filter(m -> m.name.equals("onResults$mcc1201")).findFirst().orElseThrow();
        assertEquals("(I" + STACK + "Ljava/util/stream/Stream;" + CIR + ")V", w.desc);
        boolean constant = false;
        boolean readStream = false;
        for (AbstractInsnNode insn : w.instructions) {
            if (insn instanceof MethodInsnNode c && c.name.equals("noFlag")) constant = true;
            if (insn instanceof MethodInsnNode c && c.name.equals("treasureOf")) readStream = true;
        }
        assertTrue(constant, "the handler gets the constant flag");
        assertFalse(readStream, "the wrapper does not use up the candidates");
    }

    @Test
    void aHandlerThatReadsTheFlagIsNotWrapped() {
        MethodNode h = handler(true);
        AnnotationNode a = inject(h);
        ClassNode node = new ClassNode();
        node.name = "mod/mixin/EnchantmentHelperMixin";
        node.methods.add(h);
        assertFalse(TargetRemap.wrap(node, h, a, ROW));
        assertEquals(1, node.methods.size());
    }
}
