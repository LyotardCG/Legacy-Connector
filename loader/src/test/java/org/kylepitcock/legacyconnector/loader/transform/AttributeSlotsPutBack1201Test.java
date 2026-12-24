package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * 1.16-1.20.1's per-slot {@code ItemStack.getAttributeModifiers(EquipmentSlot)} is put back by the layer ({@code E} row), so a 1.16.5 jar's and a 1.20.1
 * jar's injection at its return (an infusion's or a set's bonus) stay instead of being dropped.
 */
class AttributeSlotsPutBack1201Test implements Opcodes {
    private static final String CIR = "Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfoReturnable;";
    private static final String SELECTOR = "getAttributeModifiers(Lnet/minecraft/world/entity/EquipmentSlot;)Lcom/google/common/collect/Multimap;";

    private static Mixin1201.Stats injectAtReturn(String source) {
        ClassNode n = new ClassNode();
        n.version = V1_8;
        n.access = ACC_PUBLIC;
        n.name = "m/ItemStackMixin";
        n.superName = "java/lang/Object";
        AnnotationNode mixin = new AnnotationNode("Lorg/spongepowered/asm/mixin/Mixin;");
        mixin.values = new ArrayList<>(List.of("value", new ArrayList<Object>(List.of(Type.getObjectType("net/minecraft/world/item/ItemStack")))));
        n.invisibleAnnotations = new ArrayList<>(List.of(mixin));
        MethodNode h = new MethodNode(ACC_PRIVATE, "getAttributeModifiersReturn", "(Lnet/minecraft/world/entity/EquipmentSlot;" + CIR + ")V", null, null);
        h.instructions.add(new InsnNode(RETURN));
        h.maxLocals = 3;
        AnnotationNode at = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/At;");
        at.values = new ArrayList<>(List.of("value", "RETURN"));
        AnnotationNode inject = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/Inject;");
        inject.values = new ArrayList<>(List.of("method", new ArrayList<Object>(List.of(SELECTOR)), "at", new ArrayList<Object>(List.of(at))));
        h.invisibleAnnotations = new ArrayList<>(List.of(inject));
        n.methods.add(h);
        Mixin1201.Stats st = new Mixin1201.Stats();
        Mixin1201.apply(n, Map.of(), new Mc1201Hierarchy(), Mc1201Tables.forSource(source), st);
        return st;
    }

    @Test
    void a1165InjectionAtTheReturnIsKept() {
        Mixin1201.Stats st = injectAtReturn("1.16.5");
        assertEquals(0, st.repair.dropped, st.repair.notes.toString());
    }

    @Test
    void a1201InjectionAtTheReturnIsKept() {
        Mixin1201.Stats st = injectAtReturn("1.20.1");
        assertEquals(0, st.repair.dropped, st.repair.notes.toString());
    }
}
