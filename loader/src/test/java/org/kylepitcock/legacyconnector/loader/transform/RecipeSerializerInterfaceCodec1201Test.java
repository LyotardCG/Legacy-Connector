package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodNode;

/** ATM7 run 76: Patchouli's serializers inherit fromJson/fromNetwork as defaults of its own RecipeSerializer interface and had no codec(). */
class RecipeSerializerInterfaceCodec1201Test {
    private static ClassNode serializerInterface(boolean defaults) {
        ClassNode node = new ClassNode();
        node.version = Opcodes.V17;
        node.access = Opcodes.ACC_PUBLIC | Opcodes.ACC_INTERFACE | Opcodes.ACC_ABSTRACT;
        node.name = "mod/BookRecipeSerializer";
        node.superName = "java/lang/Object";
        node.interfaces = new java.util.ArrayList<>(List.of("net/minecraft/world/item/crafting/RecipeSerializer"));
        int access = Opcodes.ACC_PUBLIC | (defaults ? 0 : Opcodes.ACC_ABSTRACT);
        MethodNode fromJson = new MethodNode(access, "fromJson",
                "(Lnet/minecraft/resources/ResourceLocation;Lcom/google/gson/JsonObject;)Lnet/minecraft/world/item/crafting/Recipe;", null, null);
        if (defaults) {
            fromJson.instructions.add(new InsnNode(Opcodes.ACONST_NULL));
            fromJson.instructions.add(new InsnNode(Opcodes.ARETURN));
        }
        node.methods.add(fromJson);
        return node;
    }

    @Test
    void aModInterfaceWithLegacyDefaultsGetsDefaultCodecs() {
        ClassNode node = serializerInterface(true);
        Mc1201Migration.apply(node, new Mc1201Hierarchy(), Mc1201Tables.forSource("1.18.2"));
        for (String name : List.of("codec", "streamCodec")) {
            MethodNode m = node.methods.stream().filter(x -> x.name.equals(name)).findFirst().orElseThrow();
            assertEquals(0, m.access & Opcodes.ACC_ABSTRACT, name + " is a default method");
            assertTrue(m.instructions.size() > 0);
        }
    }

    @Test
    void anInterfaceWithoutLegacyDefaultsIsLeftAlone() {
        ClassNode node = serializerInterface(false);
        Mc1201Migration.apply(node, new Mc1201Hierarchy(), Mc1201Tables.forSource("1.18.2"));
        assertTrue(node.methods.stream().noneMatch(m -> m.name.equals("codec") || m.name.equals("streamCodec")));
    }
}
