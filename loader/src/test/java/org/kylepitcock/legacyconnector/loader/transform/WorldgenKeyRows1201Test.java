package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/** The vanilla worldgen {@code createKey(String)} helpers parsed a namespace in 1.20.1: a mod's calls go to helpers that still do. */
class WorldgenKeyRows1201Test implements Opcodes {
    private static final String DESC = "(Ljava/lang/String;)Lnet/minecraft/resources/ResourceKey;";

    @Test
    void createKeyCallsGoToTheHelpers() {
        List<String[]> cases = List.of(new String[] {"net/minecraft/data/worldgen/features/FeatureUtils", "configuredFeature"},
                new String[] {"net/minecraft/data/worldgen/placement/PlacementUtils", "placedFeature"},
                new String[] {"net/minecraft/data/worldgen/Pools", "templatePool"});
        for (String[] c : cases) {
            ClassNode n = new ClassNode();
            n.version = V17;
            n.access = ACC_PUBLIC;
            n.name = "test/ModFeatures";
            n.superName = "java/lang/Object";
            MethodNode m = new MethodNode(ACC_PUBLIC | ACC_STATIC, "key", "()Lnet/minecraft/resources/ResourceKey;", null, null);
            m.instructions.add(new LdcInsnNode("mymod:ore/gem"));
            m.instructions.add(new MethodInsnNode(INVOKESTATIC, c[0], "createKey", DESC, false));
            m.instructions.add(new InsnNode(ARETURN));
            n.methods.add(m);
            Mc1201Hierarchy h = new Mc1201Hierarchy();
            h.add(n);
            Mc1201Migration.apply(n, h);
            MethodInsnNode call = (MethodInsnNode) m.instructions.getLast().getPrevious();
            assertEquals("org/kylepitcock/legacyconnector/v1_20_1/migrate/WorldgenKeys1201." + c[1] + DESC, call.owner + "." + call.name + call.desc, c[0]);
            assertEquals(INVOKESTATIC, call.getOpcode());
        }
    }
}
