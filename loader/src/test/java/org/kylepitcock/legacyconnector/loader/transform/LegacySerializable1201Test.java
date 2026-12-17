package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;

/** A mod subclass of a NeoForge class that saves to NBT also implements Forge 1.20.1's {@code INBTSerializable} (casts to it work). */
class LegacySerializable1201Test {
    private static final String LEGACY = "legacyconnector/v1_20_1/net/minecraftforge/common/util/INBTSerializable";

    private static ClassNode node(String name, String superName, int access) {
        ClassNode n = new ClassNode();
        n.version = Opcodes.V17;
        n.access = access;
        n.name = name;
        n.superName = superName;
        return n;
    }

    @Test
    void subclassOfItemStackHandlerGetsTheForgeInterface() {
        ClassNode handler = node("mod/Table$1", "net/neoforged/neoforge/items/ItemStackHandler", Opcodes.ACC_PUBLIC);
        ClassNode plain = node("mod/Table", "java/lang/Object", Opcodes.ACC_PUBLIC);
        ClassNode iface = node("mod/Api", "java/lang/Object", Opcodes.ACC_PUBLIC | Opcodes.ACC_INTERFACE | Opcodes.ACC_ABSTRACT);
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        for (ClassNode n : List.of(handler, plain, iface)) h.add(n);
        assertEquals(1, Forge1201Transformer.addLegacySerializable(List.of(handler, plain, iface), h));
        assertTrue(handler.interfaces.contains(LEGACY));
        assertFalse(plain.interfaces.contains(LEGACY));
        assertFalse(iface.interfaces.contains(LEGACY));
        assertEquals(0, Forge1201Transformer.addLegacySerializable(List.of(handler), h), "added once");
    }
}
