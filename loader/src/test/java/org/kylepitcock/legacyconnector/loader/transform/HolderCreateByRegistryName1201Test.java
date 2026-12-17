package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** {@code RegistryObject.create/createOptional(name, registryName, modid)} (renamed to DeferredHolder, which has no such method) go to the helper. */
class HolderCreateByRegistryName1201Test implements Opcodes {
    private static final String HOLDER = "net/neoforged/neoforge/registries/DeferredHolder";
    private static final String DESC = "(Lnet/minecraft/resources/ResourceLocation;Lnet/minecraft/resources/ResourceLocation;Ljava/lang/String;)L" + HOLDER + ";";

    private static MethodInsnNode rewrite(String name) {
        ClassNode n = new ClassNode();
        n.version = V17;
        n.access = ACC_PUBLIC;
        n.name = "test/Registrations";
        n.superName = "java/lang/Object";
        MethodNode m = new MethodNode(ACC_PUBLIC | ACC_STATIC, "of", DESC, null, null);
        for (int i = 0; i < 3; i++) m.instructions.add(new VarInsnNode(ALOAD, i));
        m.instructions.add(new MethodInsnNode(INVOKESTATIC, HOLDER, name, DESC, false));
        m.instructions.add(new InsnNode(ARETURN));
        n.methods.add(m);
        assertEquals(1, ForgeApiRewrites1201.apply(n));
        return (MethodInsnNode) m.instructions.getLast().getPrevious();
    }

    @Test
    void bothFactoriesGoToTheHelper() {
        for (String name : new String[] {"create", "createOptional"}) {
            MethodInsnNode c = rewrite(name);
            assertEquals("legacyconnector/v1_20_1/ForgeApiTail1201.holderCreateWithRegistryName" + DESC, c.owner + "." + c.name + c.desc);
            assertEquals(INVOKESTATIC, c.getOpcode());
        }
    }
}
