package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.objectweb.asm.Opcodes.*;

import java.util.Map;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.loader.LegacyVersion;
import org.kylebeep.legacyconnector.loader.shim.ShimIndex;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

/** Up to 1.10.2 {@code EntityHorse} was every kind of horse: type checks and casts in such jars ask for any of them. */
class Horses1102Test {
    private static final String HORSE = "legacyconnector/v1_12_2/net/minecraft/entity/passive/EntityHorse";

    private static ClassNode user() {
        ClassNode user = new ClassNode();
        user.version = V1_8;
        user.access = ACC_PUBLIC;
        user.name = "mod/User";
        user.superName = "java/lang/Object";
        MethodNode m = new MethodNode(ACC_PUBLIC | ACC_STATIC, "run", "(Ljava/lang/Object;)V", null, null);
        m.instructions.add(new VarInsnNode(ALOAD, 0));
        m.instructions.add(new TypeInsnNode(INSTANCEOF, HORSE));
        m.instructions.add(new InsnNode(POP));
        m.instructions.add(new VarInsnNode(ALOAD, 0));
        m.instructions.add(new TypeInsnNode(CHECKCAST, HORSE));
        m.instructions.add(new InsnNode(POP));
        m.instructions.add(new LdcInsnNode(Type.getObjectType(HORSE)));
        m.instructions.add(new InsnNode(POP));
        m.instructions.add(new InsnNode(RETURN));
        user.methods.add(m);
        return user;
    }

    private static Hierarchy hierarchy() {
        return new Hierarchy(new ShimIndex(Map.of()), null, Map.of(), LegacyVersion.V1_12_2);
    }

    @Test
    void checksAndCastsAskForAnyHorse() {
        for (LegacyVersion version : new LegacyVersion[] {LegacyVersion.V1_8_9, LegacyVersion.V1_9_4, LegacyVersion.V1_10_2}) {
            ClassNode user = user();
            assertEquals(2, Horses1102.apply(user, hierarchy(), version), version.id());
            var code = user.methods.get(0).instructions;
            assertEquals("mcc$isAnyHorse", assertInstanceOf(MethodInsnNode.class, code.get(1)).name);
            assertEquals("mcc$anyHorse", assertInstanceOf(MethodInsnNode.class, code.get(4)).name);
            assertEquals(CHECKCAST, code.get(5).getOpcode(), "the cast stays: anything else still fails it");
            assertInstanceOf(LdcInsnNode.class, code.get(7), "the class itself stays the plain horse");
        }
    }

    @Test
    void newerJarsKeepTheirOwn() {
        assertEquals(0, Horses1102.apply(user(), hierarchy(), LegacyVersion.V1_11_2));
        assertEquals(0, Horses1102.apply(user(), hierarchy(), LegacyVersion.V1_12_2));
    }
}
