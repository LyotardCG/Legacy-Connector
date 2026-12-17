package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;

class CoremodClassSwapsTest {
    private static final String CTOR = "(Lnet/minecraft/server/MinecraftServer;)V";

    private static ClassNode list(String constructed) {
        ClassNode c = new ClassNode();
        c.name = "net/minecraft/server/management/PlayerList";
        c.superName = "java/lang/Object";
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC, "createPlayerForUser", "()Lnet/minecraft/entity/player/EntityPlayerMP;", null, null);
        m.instructions.add(new TypeInsnNode(Opcodes.NEW, constructed));
        m.instructions.add(new InsnNode(Opcodes.DUP));
        m.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, constructed, "<init>", CTOR, false));
        m.instructions.add(new InsnNode(Opcodes.ARETURN));
        c.methods.add(m);
        return c;
    }

    @Test
    void aConstructedMinecraftClassReplacedByAModClassIsASwap() {
        var swaps = CoremodClassSwaps.find(list("net/minecraft/entity/player/EntityPlayerMP"), list("mod/GCEntityPlayerMP"));
        assertEquals(1, swaps.size());
        var swap = swaps.get(0);
        assertEquals("new", swap.kind());
        assertEquals("net/minecraft/entity/player/EntityPlayerMP", swap.vanilla());
        assertEquals("mod/GCEntityPlayerMP", swap.mod());
        assertEquals(CTOR, swap.ctorDesc());
        assertTrue(swap.site().startsWith("net/minecraft/server/management/PlayerList.createPlayerForUser"));
    }

    @Test
    void anUnchangedMethodAndAnAddedConstructionAreNoSwap() {
        assertEquals(List.of(), CoremodClassSwaps.find(list("net/minecraft/entity/player/EntityPlayerMP"), list("net/minecraft/entity/player/EntityPlayerMP")));
        ClassNode after = list("net/minecraft/entity/player/EntityPlayerMP");
        MethodNode m = after.methods.get(0);
        m.instructions.insert(new TypeInsnNode(Opcodes.NEW, "mod/Extra"));
        m.instructions.insert(new MethodInsnNode(Opcodes.INVOKESPECIAL, "mod/Extra", "<init>", CTOR, false));
        assertEquals(List.of(), CoremodClassSwaps.find(list("net/minecraft/entity/player/EntityPlayerMP"), after));
    }

    @Test
    void aSuperclassOutsideMinecraftIsASwap() {
        ClassNode before = new ClassNode();
        before.name = "net/minecraft/client/entity/EntityPlayerSP";
        before.superName = "net/minecraft/client/entity/AbstractClientPlayer";
        ClassNode after = new ClassNode();
        after.name = before.name;
        after.superName = "mod/MiddlePlayer";
        var swaps = CoremodClassSwaps.find(before, after);
        assertEquals(1, swaps.size());
        assertEquals("super", swaps.get(0).kind());
    }
}
