package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * The NeoForge event bus is part of the known class tree: an event's chain ends in a known {@code Event}, so a rule for "a class we cannot see"
 * (an mc-bridges row of an unrelated interface) does not reach a mod's own event class.
 */
class EventBusHierarchy1201Test implements Opcodes {
    private static ClassNode withGetLevel(String name, String superName, String... interfaces) {
        ClassNode n = new ClassNode();
        n.version = V17;
        n.access = ACC_PUBLIC;
        n.name = name;
        n.superName = superName;
        n.interfaces.addAll(java.util.List.of(interfaces));
        MethodNode m = new MethodNode(ACC_PUBLIC, "getLevel", "()I", null, null);
        m.instructions.add(new InsnNode(ICONST_0));
        m.instructions.add(new InsnNode(IRETURN));
        m.maxStack = 1;
        m.maxLocals = 1;
        n.methods.add(m);
        return n;
    }

    private static MethodNode incorrectBlocks(ClassNode n) {
        return n.methods.stream().filter(m -> m.name.equals("getIncorrectBlocksForDrops")).findFirst().orElse(null);
    }

    @Test
    void theBusIsKnown() {
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        assertTrue(h.knows("net/neoforged/bus/api/Event"));
        assertTrue(Boolean.TRUE.equals(h.isInterface("net/neoforged/bus/api/IEventBus")), "implemented by EventBus in the tree");
        ClassNode event = withGetLevel("mod/SpellLevelEvent", "net/neoforged/bus/api/Event");
        assertFalse(new Mc1201Hierarchy().add(event).reachesUnknown(event.name));
    }

    @Test
    void anEventWithGetLevelIsNotATier() {
        ClassNode event = withGetLevel("mod/SpellLevelEvent", "net/neoforged/bus/api/Event");
        Mc1201Migration.apply(event, new Mc1201Hierarchy().add(event));
        assertNull(incorrectBlocks(event), "an event is no Tier: no getIncorrectBlocksForDrops bridge");

        ClassNode tier = withGetLevel("mod/GemTier", "java/lang/Object", "net/minecraft/world/item/Tier");
        Mc1201Migration.apply(tier, new Mc1201Hierarchy().add(tier));
        assertNotNull(incorrectBlocks(tier), "a Tier still answers getIncorrectBlocksForDrops from its level");
    }
}
