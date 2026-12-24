package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * Forge's {@code getRegistryType()} of a class extending {@code ForgeRegistryEntry<V>}: the stage renames the superclass to Object and drops V, so the
 * pass reads V from the original signature (Astral Sorcery 1.16's {@code BaseConstellation extends ForgeRegistryEntry<IConstellation>}).
 */
class RegistryEntryType1182PassTest {
    private static final String ENTRY = RegistryEntry1182Pass.ENTRY;

    @Test
    void theTypeArgumentOfTheEntrySuperclassIsRead() {
        assertEquals("a/IConstellation", RegistryEntry1182Pass.entryTypeArgument("L" + ENTRY + "<La/IConstellation;>;La/IConstellation;"));
        assertEquals("a/Effect", RegistryEntry1182Pass.entryTypeArgument("<T:Ljava/lang/Object;>L" + ENTRY + "<La/Effect;>;"));
        assertEquals("a/Box", RegistryEntry1182Pass.entryTypeArgument("L" + ENTRY + "<La/Box<La/Inner;>;>;"));
    }

    @Test
    void aTypeVariableOrAnotherSuperclassGivesNoType() {
        assertNull(RegistryEntry1182Pass.entryTypeArgument("<T:La/IConstellation;>L" + ENTRY + "<TT;>;"));
        assertNull(RegistryEntry1182Pass.entryTypeArgument("La/Other<La/IConstellation;>;L" + ENTRY + ";"));
        assertNull(RegistryEntry1182Pass.entryTypeArgument(null));
    }

    @Test
    void theClassAnswersAndRecordsItsRegistryType() {
        ClassNode node = new ClassNode();
        node.version = Opcodes.V17;
        node.access = Opcodes.ACC_PUBLIC | Opcodes.ACC_ABSTRACT;
        node.name = "a/BaseConstellation";
        node.superName = "java/lang/Object";
        RegistryEntry1182Pass.apply(node, "a/IConstellation");
        MethodNode type = null, marker = null;
        for (MethodNode m : node.methods) {
            if (m.name.equals("getRegistryType")) type = m;
            if (m.name.equals(RegistryEntry1182Pass.TYPE_MARKER)) marker = m;
        }
        assertTrue(type != null && marker != null);
        assertTrue((marker.access & Opcodes.ACC_STATIC) != 0 && (marker.access & Opcodes.ACC_SYNTHETIC) != 0);
        assertEquals(Type.getObjectType("a/IConstellation"), ((LdcInsnNode) type.instructions.getFirst()).cst);
        assertEquals(Type.getObjectType("a/IConstellation"), ((LdcInsnNode) marker.instructions.getFirst()).cst);
    }
}
