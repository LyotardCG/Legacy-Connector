package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.objectweb.asm.Opcodes.*;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** The distance at which a mod's menu closes is asked of the layer (8 blocks from the block's centre), also through the mod's own menu class. */
class StillValidRows1201Test {
    private static final String MENU = "net/minecraft/world/inventory/AbstractContainerMenu", CONTAINER = "net/minecraft/world/Container", PLAYER = "Lnet/minecraft/world/entity/player/Player;";
    private static final String MENU_DESC = "(Lnet/minecraft/world/inventory/ContainerLevelAccess;" + PLAYER + "Lnet/minecraft/world/level/block/Block;)Z";
    private static final String BLOCK_ENTITY_DESC = "(Lnet/minecraft/world/level/block/entity/BlockEntity;" + PLAYER + ")Z";

    private static String asked(String owner, String name, String desc, int args, boolean itf) {
        ClassNode node = new ClassNode();
        node.version = V17;
        node.access = ACC_PUBLIC;
        node.name = "test/Menu";
        node.superName = MENU;
        MethodNode m = new MethodNode(ACC_STATIC, "ask", desc, null, null);
        for (int i = 0; i < args; i++) m.instructions.add(new VarInsnNode(ALOAD, i));
        m.instructions.add(new MethodInsnNode(INVOKESTATIC, owner, name, desc, itf));
        m.instructions.add(new InsnNode(IRETURN));
        m.maxStack = m.maxLocals = args;
        node.methods.add(m);
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(node);
        Mc1201Migration.apply(node, h);
        MethodInsnNode call = (MethodInsnNode) m.instructions.get(args);
        assertEquals(desc, call.desc);
        return call.owner.substring(call.owner.lastIndexOf('/') + 1) + "." + call.name + (call.itf ? " itf" : "");
    }

    @Test
    void aMenusCallAsksTheOldDistance() {
        assertEquals("MenuDistance1201.stillValid", asked(MENU, "stillValid", MENU_DESC, 3, false));
    }

    @Test
    void aCallThroughTheModsOwnMenuClassToo() {
        assertEquals("MenuDistance1201.stillValid", asked("test/Menu", "stillValid", MENU_DESC, 3, false));
    }

    @Test
    void aBlockEntitysCallAsksTheOldDistance() {
        assertEquals("GameObjectCompat.stillValidBlockEntity", asked(CONTAINER, "stillValidBlockEntity", BLOCK_ENTITY_DESC, 2, true));
    }
}
