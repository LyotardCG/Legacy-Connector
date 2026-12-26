package org.kylebeep.legacyconnector.loader.transform.mixin1201;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * An {@code @Inject} of {@code Entity.updateFluidHeightAndDoFluidPushing(Predicate)} (no parameter in 1.21.1) that captures a map as
 * {@code @Local LocalRef<Object2ObjectArrayMap>} (Valkyrien Skies): the wrapper had no generic signature, MixinExtras refused it ("LocalRef must have a
 * concrete type argument") and every hook of the mixin into Entity was lost.
 */
class SugarSignature1201Test {
    private static final String REF = "Lcom/llamalad7/mixinextras/sugar/ref/LocalRef;";
    private static final String REF_MAP = "Lcom/llamalad7/mixinextras/sugar/ref/LocalRef<Ljava/util/Map<Ljava/lang/String;[I>;>;";
    private static final String REF_LIST = "Lcom/llamalad7/mixinextras/sugar/ref/LocalRef<Ljava/util/List;>;";
    private static final String CI = "Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;";
    private static final String PREDICATE = "Ljava/util/function/Predicate;";

    @Test
    @SuppressWarnings("unchecked")
    void aWrapperKeepsTheTypeArgumentOfACapturedLocal() {
        MethodNode h = new MethodNode(Opcodes.ACC_PRIVATE, "capture", "(" + PREDICATE + CI + REF + ")V",
                "(Ljava/util/function/Predicate<Ljava/lang/String;>;" + CI + REF_MAP + ")V", null);
        h.instructions.add(new InsnNode(Opcodes.RETURN));
        h.maxLocals = 4;
        AnnotationNode at = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/At;");
        at.values = new ArrayList<>(List.of("value", "HEAD"));
        AnnotationNode a = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/Inject;");
        a.values = new ArrayList<>(List.of("method", new ArrayList<>(List.of("updateFluidHeightAndDoFluidPushing()V")), "at", at));
        h.visibleAnnotations = new ArrayList<>(List.of(a));
        h.invisibleParameterAnnotations = (List<AnnotationNode>[]) new List<?>[] {null, null,
                new ArrayList<>(List.of(new AnnotationNode("Lcom/llamalad7/mixinextras/sugar/Local;")))};
        ClassNode node = new ClassNode();
        node.name = "mod/mixin/EntityMixin";
        node.methods.add(h);
        assertTrue(TargetRemap.wrap(node, h, a, new TargetRemap.Entry("()V", List.of("MixinTargetCompat.anyFluid@"), "", List.of())));
        MethodNode w = node.methods.stream().filter(m -> m.name.equals("capture$mcc1201")).findFirst().orElseThrow();
        assertEquals("(" + CI + REF + ")V", w.desc);
        assertEquals("(" + CI + REF_MAP + ")V", w.signature);
    }

    @Test
    void insertedAndDroppedParametersKeepTheRefsInOrder() {
        String old = "(I" + CI + REF + REF + ")V", sig = "(I" + CI + REF_MAP + REF_LIST + ")V";
        assertEquals("(I" + PREDICATE + CI + REF_MAP + REF_LIST + ")V", SugarSignature.carry(sig, old, "(I" + PREDICATE + CI + REF + REF + ")V"));
        assertEquals("(I" + CI + REF_MAP + ")V", SugarSignature.carry(sig, old, "(I" + CI + REF + ")V"));
        assertNull(SugarSignature.carry(sig, old, "(I" + CI + ")V"), "no captured reference left: no signature");
        assertNull(SugarSignature.carry(null, old, old));
        assertNull(SugarSignature.carry("<T:Ljava/lang/Object;>(Lcom/llamalad7/mixinextras/sugar/ref/LocalRef<TT;>;)V", "(" + REF + ")V", "(I" + REF + ")V"));
    }

    @Test
    void resigningAHandlerKeepsTheTypeArgument() {
        MethodNode h = new MethodNode(Opcodes.ACC_PRIVATE, "capture", "(I" + CI + REF + ")V", "(I" + CI + REF_MAP + ")V", null);
        h.instructions.add(new InsnNode(Opcodes.RETURN));
        h.maxLocals = 4;
        assertTrue(HandlerResigner.resign(h, List.of(new ParamAlignment.Insert(1, "J"))));
        assertEquals("(IJ" + CI + REF + ")V", h.desc);
        assertEquals("(IJ" + CI + REF_MAP + ")V", h.signature);
    }
}
