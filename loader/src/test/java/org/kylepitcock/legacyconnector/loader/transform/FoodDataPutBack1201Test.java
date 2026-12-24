package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.kylepitcock.legacyconnector.loader.transform.mixin1201.InjectionRepair;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * A mod's {@code @Inject} into Forge 1.20.1's {@code FoodData.eat(Item, ItemStack, LivingEntity)}, a method 1.21.1 does not have: the layer puts it back (E row),
 * so the injector stays (it was dropped as "signature changed and is not the old one with parameters added").
 */
class FoodDataPutBack1201Test {
    private static final String FOOD = "net/minecraft/world/food/FoodData";
    private static final String OLD = "(Lnet/minecraft/world/item/Item;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/LivingEntity;)V";

    @Test
    void anInjectorIntoThePutBackEatIsKept() {
        assertTrue(org.kylepitcock.legacyconnector.loader.transform.mixin1201.TargetRemap.emulated(FOOD, "eat").contains(OLD), "the E row this test relies on");
        MethodNode h = new MethodNode(Opcodes.ACC_PRIVATE, "ac_eat",
                "(Lnet/minecraft/world/item/Item;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/LivingEntity;Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;)V", null, null);
        AnnotationNode at = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/At;");
        at.values = new ArrayList<>(List.of("value", "HEAD"));
        AnnotationNode a = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/Inject;");
        a.values = new ArrayList<>(List.of("method", new ArrayList<>(List.of("eat(Lnet/minecraft/world/item/Item;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/LivingEntity;)V")),
                "at", new ArrayList<>(List.of(at)), "cancellable", Boolean.TRUE));
        h.visibleAnnotations = new ArrayList<>(List.of(a));
        h.instructions.add(new InsnNode(Opcodes.RETURN));
        h.maxLocals = 5;
        ClassNode node = new ClassNode();
        node.name = "mod/mixin/FoodDataMixin";
        node.methods.add(h);
        InjectionRepair.Counts counts = new InjectionRepair.Counts();
        InjectionRepair.run(node, List.of(FOOD), new McHostIndex1201(new Mc1201Hierarchy()), java.util.Map.of(), counts);
        assertTrue(node.methods.contains(h), "the injector is kept");
        assertEquals(OLD, ((String) ((List<?>) a.values.get(1)).get(0)).substring("eat".length()));
    }
}
