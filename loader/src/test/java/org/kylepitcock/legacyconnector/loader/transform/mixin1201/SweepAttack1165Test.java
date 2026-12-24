package org.kylepitcock.legacyconnector.loader.transform.mixin1201;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * 1.16 Player.attack: a staff mod's @Redirect of the sweep test (instanceof SwordItem after stack.getItem()) and of target.getBoundingBox() move to
 * 1.21.1's stack.canPerformAction(SWORD_SWEEP) and stack.getSweepHitBox(player, target).
 */
class SweepAttack1165Test {
    private static final String GET_ITEM = "Lnet/minecraft/world/item/ItemStack;getItem()Lnet/minecraft/world/item/Item;";

    private static AnnotationNode redirect(String target, boolean shiftAfter) {
        AnnotationNode at = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/At;");
        at.values = new ArrayList<>(List.of("value", "INVOKE", "target", target));
        if (shiftAfter) at.values.addAll(List.of("shift", new String[] {"Lorg/spongepowered/asm/mixin/injection/At$Shift;", "AFTER"}));
        AnnotationNode r = new AnnotationNode(CallShape1201.REDIRECT);
        r.values = new ArrayList<>(List.of("method", List.of("attack(Lnet/minecraft/world/entity/Entity;)V"), "at", at));
        return r;
    }

    @Test
    void theRedirectedSwordTestAsksTheHandlerFromTheSweepAbilityCall() {
        CallShape1201.InstanceofRow row = TargetRemap.instanceofCall("attack", GET_ITEM);
        assertNotNull(row);
        ClassNode node = new ClassNode();
        node.name = "mod/MixinPlayerEntity";
        MethodNode h = new MethodNode(Opcodes.ACC_PRIVATE, "isHoldingStaff$attack", "(Ljava/lang/Object;Ljava/lang/Class;)Z", null, null);
        AnnotationNode r = redirect(GET_ITEM, true);
        h.visibleAnnotations = new ArrayList<>(List.of(r));
        node.methods.add(h);
        assertTrue(CallShape1201.wrapInstanceof(node, h, r, row));
        assertFalse(h.visibleAnnotations.contains(r));
        MethodNode w = node.methods.get(1);
        assertEquals("(Lnet/minecraft/world/item/ItemStack;Lnet/neoforged/neoforge/common/ItemAbility;)Z", w.desc);
        assertTrue(w.visibleAnnotations.contains(r));
        AnnotationNode at = (AnnotationNode) r.values.get(3);
        assertEquals(List.of("value", "INVOKE", "target", "Lnet/minecraft/world/item/ItemStack;canPerformAction(Lnet/neoforged/neoforge/common/ItemAbility;)Z"), at.values,
                "aimed at the new call, the shift dropped");
        List<String> calls = new ArrayList<>();
        Type tested = null;
        for (var in : w.instructions) {
            if (in instanceof MethodInsnNode mi) calls.add(mi.name);
            if (in instanceof LdcInsnNode l && l.cst instanceof Type t) tested = t;
        }
        assertEquals(List.of("itemOf", "isHoldingStaff$attack", "swordSweep"), calls);
        assertEquals("net/minecraft/world/item/SwordItem", tested.getInternalName());
    }

    @Test
    void theRedirectedTargetBoxIsTheSweepBoxBeforeItsInflation() {
        CallShape1201.Row row = TargetRemap.callShape("net/minecraft/world/entity/Entity", "getBoundingBox", "()Lnet/minecraft/world/phys/AABB;");
        assertNotNull(row);
        assertEquals("attack", row.scope());
        ClassNode node = new ClassNode();
        node.name = "mod/MixinPlayerEntity";
        MethodNode h = new MethodNode(Opcodes.ACC_PUBLIC, "getBoundingBoxStaff$attack", "(Lnet/minecraft/world/entity/Entity;)Lnet/minecraft/world/phys/AABB;", null, null);
        AnnotationNode r = redirect("Lnet/minecraft/world/entity/Entity;getBoundingBox()Lnet/minecraft/world/phys/AABB;", false);
        h.visibleAnnotations = new ArrayList<>(List.of(r));
        node.methods.add(h);
        assertTrue(CallShape1201.wrap(node, h, r, "net/minecraft/world/entity/Entity", "()Lnet/minecraft/world/phys/AABB;", row));
        MethodNode w = node.methods.get(1);
        assertEquals("(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/entity/Entity;)Lnet/minecraft/world/phys/AABB;", w.desc);
        List<String> calls = new ArrayList<>();
        for (var in : w.instructions) if (in instanceof MethodInsnNode mi) calls.add(mi.name);
        assertEquals(List.of("getBoundingBoxStaff$attack", "sweepBox"), calls);
    }
}
