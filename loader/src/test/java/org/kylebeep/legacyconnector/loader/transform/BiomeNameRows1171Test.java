package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * {@code VillagerType.byBiome} and {@code Fox.Type.byBiome} took the biome's name up to 1.17.1 and take its holder since: the calls go to helpers,
 * never through a cast of the name.
 */
class BiomeNameRows1171Test implements Opcodes {
    @Test
    void theClothesAndTheCoatOfANamedBiomeAreAskedOfTheHelpers() {
        assertEquals("villagerType", helper("net/minecraft/world/entity/npc/VillagerType"));
        assertEquals("foxType", helper("net/minecraft/world/entity/animal/Fox$Type"));
    }

    private static String helper(String type) {
        String desc = "(Ljava/util/Optional;)L" + type + ";";
        ClassNode n = new ClassNode();
        n.version = V1_8;
        n.access = ACC_PUBLIC;
        n.name = "test/Villagers";
        n.superName = "java/lang/Object";
        MethodNode m = new MethodNode(ACC_PUBLIC | ACC_STATIC, "of", desc, null, null);
        m.instructions.add(new org.objectweb.asm.tree.VarInsnNode(ALOAD, 0));
        MethodInsnNode call = new MethodInsnNode(INVOKESTATIC, type, "byBiome", desc, false);
        m.instructions.add(call);
        m.instructions.add(new InsnNode(ARETURN));
        n.methods.add(m);
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(n);
        Mc1201Migration.apply(n, h, Mc1201Tables.forSource("1.17.1"));
        MethodInsnNode now = (MethodInsnNode) m.instructions.get(1);
        assertEquals("org/kylebeep/legacyconnector/v1_16_5/world/Biomes1165", now.owner);
        assertEquals(desc, now.desc);
        return now.name;
    }
}
