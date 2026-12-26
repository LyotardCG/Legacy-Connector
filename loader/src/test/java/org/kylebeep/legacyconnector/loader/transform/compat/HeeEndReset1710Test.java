package org.kylebeep.legacyconnector.loader.transform.compat;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.loader.LegacyVersion;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/** The five places of the mod's End reset, in the shapes javac gave them in 1.8.6. */
class HeeEndReset1710Test implements Opcodes {
    private static ClassNode node(String name, String method, org.objectweb.asm.tree.AbstractInsnNode... code) {
        ClassNode node = new ClassNode();
        node.visit(V1_7, ACC_PUBLIC, name, null, "java/lang/Object", null);
        MethodNode m = new MethodNode(ACC_PUBLIC, method, "()V", null, null);
        for (var insn : code) m.instructions.add(insn);
        node.methods.add(m);
        return node;
    }

    private static List<String> calls(ClassNode node) {
        List<String> out = new ArrayList<>();
        for (var insn : node.methods.get(0).instructions) {
            if (insn instanceof MethodInsnNode c) out.add(c.owner.substring(c.owner.lastIndexOf('/') + 1) + "." + c.name + c.desc);
            else if (insn instanceof FieldInsnNode f) out.add(f.name);
        }
        return out;
    }

    private static List<String> changed(ClassNode node) {
        assertEquals(1, HeeEndReset1710.apply(node, LegacyVersion.V1_7_10));
        return calls(node);
    }

    @Test
    void theRequestDoesNotWaitForTickets() {
        assertEquals(List.of("EndResetHooks.unloadWorld(I)V"), changed(node("chylex/hee/mechanics/misc/TempleEvents", "onServerTick",
                new InsnNode(ICONST_1), new MethodInsnNode(INVOKESTATIC, "net/minecraftforge/common/DimensionManager", "unloadWorld", "(I)V", false))));
    }

    @Test
    void theRitualIsNotedBeforeItStarts() {
        assertEquals(List.of("EndResetHooks.started()V", "TempleEvents.destroyWorld()V"), changed(node("chylex/hee/entity/block/EntityBlockTempleDragonEgg",
                "onUpdate", new MethodInsnNode(INVOKESTATIC, "chylex/hee/mechanics/misc/TempleEvents", "destroyWorld", "()V", false))));
    }

    @Test
    void aSavedResetAsksWhetherItGoesOnAndTheMarkStays() {
        String save = "chylex/hee/system/savedata/types/DragonSavefile";
        assertEquals(List.of("shouldDestroyEnd", "EndResetHooks.resume(Z)Z"), changed(node(save, "onLoad",
                new InsnNode(DUP_X1), new FieldInsnNode(PUTFIELD, save, "shouldDestroyEnd", "Z"))));
    }

    @Test
    void theEggAndTheItemAskTheSetting() {
        assertEquals(List.of("EndResetHooks.noRitual(Ljava/util/Set;)Z"), changed(node("chylex/hee/block/BlockDragonEggCustom", "onBlockAdded",
                new MethodInsnNode(INVOKEINTERFACE, "java/util/Set", "isEmpty", "()Z", true))));
        assertEquals(List.of("isEnabled", "EndResetHooks.callerEnabled(Z)Z"), changed(node("chylex/hee/item/ItemTempleCaller", "onItemUse",
                new FieldInsnNode(GETSTATIC, "chylex/hee/item/ItemTempleCaller", "isEnabled", "Z"))));
    }

    @Test
    void otherClassesAndVersionsStay() {
        ClassNode other = node("somemod/Unloader", "tick", new InsnNode(ICONST_1),
                new MethodInsnNode(INVOKESTATIC, "net/minecraftforge/common/DimensionManager", "unloadWorld", "(I)V", false));
        assertEquals(0, HeeEndReset1710.apply(other, LegacyVersion.V1_7_10));
    }
}
