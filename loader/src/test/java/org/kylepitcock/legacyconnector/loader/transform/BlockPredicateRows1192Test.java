package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * 1.18.2 and 1.19.2's {@code BlockPredicate.matchesTag(TagKey, Vec3i)} and friends (forward stage C): 1.19.3 put the offset first. A 1.19.2 jar's call
 * keeps going to the host method with the arguments swapped; the single block and fluid forms reach {@code BlockPredicates1192}.
 */
class BlockPredicateRows1192Test implements Opcodes {
    private static final String BP = "net/minecraft/world/level/levelgen/blockpredicates/BlockPredicate";
    private static final String V = "Lnet/minecraft/core/Vec3i;";

    private static MethodInsnNode rewrite(String name, String desc) {
        ClassNode n = new ClassNode();
        n.version = V17;
        n.access = ACC_PUBLIC;
        n.name = "test/ModFeatures";
        n.superName = "java/lang/Object";
        MethodNode m = new MethodNode(ACC_PUBLIC | ACC_STATIC, "predicate", "()L" + BP + ";", null, null);
        m.instructions.add(new InsnNode(ACONST_NULL));
        m.instructions.add(new InsnNode(ACONST_NULL));
        m.instructions.add(new MethodInsnNode(INVOKESTATIC, BP, name, desc, true));
        m.instructions.add(new InsnNode(ARETURN));
        n.methods.add(m);
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(n);
        Mc1201Migration.apply(n, h, Mc1201Tables.forSource("1.19.2"));
        return (MethodInsnNode) m.instructions.getLast().getPrevious();
    }

    @Test
    void theTagFormTakesTheOffsetFirst() {
        MethodInsnNode call = rewrite("matchesTag", "(Lnet/minecraft/tags/TagKey;" + V + ")L" + BP + ";");
        assertEquals(BP + ".matchesTag(" + V + "Lnet/minecraft/tags/TagKey;)L" + BP + ";", call.owner + "." + call.name + call.desc);
    }

    @Test
    void theSingleFluidFormGoesToTheHelper() {
        MethodInsnNode call = rewrite("matchesFluid", "(Lnet/minecraft/world/level/material/Fluid;" + V + ")L" + BP + ";");
        assertEquals("org/kylepitcock/legacyconnector/v1_19_2/migrate/BlockPredicates1192.matchesFluid", call.owner + "." + call.name);
    }
}
