package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;

class ErasedRegistryEntry1182PassTest {
    @Test void erasedSuperclassSignatureBecomesPlainObject() {
        assertEquals("<M::La/I<TM;>;>Ljava/lang/Object;La/J;",
                ErasedRegistryEntry1182Pass.erasedSuperSignature("<M::La/I<TM;>;>Ljava/lang/Object<La/D<*>;>;La/J;"));
        assertEquals("Ljava/lang/Object;", ErasedRegistryEntry1182Pass.erasedSuperSignature("Ljava/lang/Object<La/D;>;"));
        assertNull(ErasedRegistryEntry1182Pass.erasedSuperSignature("Ljava/lang/Object;La/J<La/D;>;"));
        assertNull(ErasedRegistryEntry1182Pass.erasedSuperSignature(null));
    }

    @Test void formerRegistryEntryGetsItsOwnRegistryName() {
        ClassNode node = new ClassNode();
        node.access = Opcodes.ACC_PUBLIC;
        node.name = "a/Data";
        node.superName = "java/lang/Object";
        node.signature = "Ljava/lang/Object<La/Data;>;La/Provider;";
        node.interfaces.add("a/Provider");
        assertTrue(ErasedRegistryEntry1182Pass.apply(node) > 0);
        assertEquals("Ljava/lang/Object;La/Provider;", node.signature);
        MethodNode get = node.methods.stream().filter(m -> m.name.equals("getRegistryName")).findFirst().orElseThrow();
        assertEquals("()Lnet/minecraft/resources/ResourceLocation;", get.desc);
        assertTrue(get.instructions.get(1) instanceof MethodInsnNode call && call.owner.equals(ErasedRegistryEntry1182Pass.NAMES));
    }

    /** ATM7 run 26: Construction Wand's IWandUpgrade.getRegistryName() was implemented by Forge 40's Item for its item subclasses. */
    @Test void itemSubclassImplementsItsInterfacesAbstractRegistryName() {
        ClassNode upgrade = new ClassNode();
        upgrade.access = Opcodes.ACC_PUBLIC | Opcodes.ACC_INTERFACE | Opcodes.ACC_ABSTRACT;
        upgrade.name = "a/Upgrade";
        upgrade.superName = "java/lang/Object";
        upgrade.methods.add(new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_ABSTRACT, "getRegistryName", "()Lnet/minecraft/resources/ResourceLocation;", null, null));
        ClassNode core = new ClassNode();
        core.access = Opcodes.ACC_PUBLIC | Opcodes.ACC_ABSTRACT;
        core.name = "a/Core";
        core.superName = "net/minecraft/world/item/Item";
        core.interfaces.add("a/Upgrade");
        ClassNode angel = new ClassNode();
        angel.access = Opcodes.ACC_PUBLIC;
        angel.name = "a/Angel";
        angel.superName = "a/Core";
        Mc1201Hierarchy.setMinecraftForTests(java.util.Map.of("net/minecraft/world/item/Item", new String[] {"java/lang/Object"}));
        try {
            Mc1201Hierarchy h = new Mc1201Hierarchy().add(upgrade).add(core).add(angel);
            assertEquals(1, ErasedRegistryEntry1182Pass.implementInterfaceEntryMethods(core, h));
            assertEquals(0, ErasedRegistryEntry1182Pass.implementInterfaceEntryMethods(angel, h), "inherits the one its super class got");
            assertEquals(0, ErasedRegistryEntry1182Pass.implementInterfaceEntryMethods(core, h), "declared now");
            MethodNode get = core.methods.stream().filter(m -> m.name.equals("getRegistryName")).findFirst().orElseThrow();
            assertTrue(get.instructions.get(1) instanceof MethodInsnNode call && call.owner.equals(ErasedRegistryEntry1182Pass.NAMES)
                    && call.desc.equals("(Ljava/lang/Object;)Lnet/minecraft/resources/ResourceLocation;"));
        } finally {
            Mc1201Hierarchy.setMinecraftForTests(null);
        }
    }

    @Test void instanceofObjectAsksTheRegistries() {
        ClassNode node = new ClassNode();
        node.name = "a/User";
        node.superName = "java/lang/Object";
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "test", "(Ljava/lang/Object;)Z", null, null);
        InsnList in = m.instructions;
        in.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ALOAD, 0));
        in.add(new TypeInsnNode(Opcodes.INSTANCEOF, "java/lang/Object"));
        in.add(new InsnNode(Opcodes.IRETURN));
        node.methods.add(m);
        assertEquals(1, ErasedRegistryEntry1182Pass.apply(node));
        assertTrue(m.instructions.get(1) instanceof MethodInsnNode call && call.name.equals("isRegistryEntry"));
        assertTrue(node.methods.stream().noneMatch(x -> x.name.equals("getRegistryName")));
    }
}
