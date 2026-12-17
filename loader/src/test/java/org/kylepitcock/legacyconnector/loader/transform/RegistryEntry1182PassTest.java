package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * A former ForgeRegistryEntry subclass gets the entry's methods it lacks, so that a default {@code getRegistryName} of one of the mod's interfaces does
 * not take over (Forge 40: the inherited method won; a default that asks another object of the mod for the name looped).
 */
class RegistryEntry1182PassTest implements Opcodes {
    @Test
    void theEntryMethodsTheClassLacksAreAddedAndCallTheHelper() {
        ClassNode n = new ClassNode();
        n.version = V17;
        n.access = ACC_PUBLIC;
        n.name = "test/ModuleData";
        n.superName = "java/lang/Object";
        n.interfaces.add("test/IModuleDataProvider");
        MethodNode own = new MethodNode(ACC_PUBLIC, "getRegistryType", "()Ljava/lang/Class;", null, null);
        own.instructions.add(new InsnNode(ACONST_NULL));
        own.instructions.add(new InsnNode(ARETURN));
        n.methods.add(own);
        assertEquals(4, RegistryEntry1182Pass.apply(n));
        MethodNode name = n.methods.stream().filter(m -> m.name.equals("getRegistryName")).findFirst().orElseThrow();
        assertTrue((name.access & ACC_SYNTHETIC) != 0);
        boolean calls = false;
        for (var i : name.instructions) if (i instanceof MethodInsnNode c && c.owner.endsWith("RegistryNames1182") && c.desc.equals("(Ljava/lang/Object;)Lnet/minecraft/resources/ResourceLocation;")) calls = true;
        assertTrue(calls);
        assertEquals(1, n.methods.stream().filter(m -> m.name.equals("getRegistryType")).count()); // its own stays
        n.accept(new ClassWriter(ClassWriter.COMPUTE_MAXS));
    }
}
