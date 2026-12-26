package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

/** {@code new ParticleType<>(false, deserializer)} of 1.14 and 1.15 mods is built by the layer; a mod's subclass still calls the game's constructor. */
class ParticleType1152RowTest implements Opcodes {
    private static final String TYPE = "net/minecraft/core/particles/ParticleType",
            CTOR = "(ZLorg/kylebeep/legacyconnector/v1_20_1/migrate/LegacyParticleDeserializer;)V";

    private static List<String> calls(String source, MethodNode m) {
        ClassNode node = new ClassNode();
        node.version = V1_8;
        node.access = ACC_PUBLIC;
        node.name = "mod/OwnType";
        node.superName = TYPE;
        m.maxStack = m.maxLocals = 6;
        node.methods.add(m);
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(node);
        Mc1201Migration.apply(node, h, Mc1201Tables.forSource(source));
        return Arrays.stream(m.instructions.toArray()).filter(i -> i instanceof MethodInsnNode).map(i -> (MethodInsnNode) i)
                .map(i -> i.owner.replaceAll(".*/", "") + "." + i.name + (i.name.equals("<init>") ? i.desc : "")).toList();
    }

    @Test
    void madeByTheLayerButExtendedAsBefore() {
        for (String source : List.of("1.14.4", "1.15.2")) {
            MethodNode made = new MethodNode(ACC_PUBLIC | ACC_STATIC, "make", "(L" + "org/kylebeep/legacyconnector/v1_20_1/migrate/LegacyParticleDeserializer;)L" + TYPE + ";", null, null);
            made.instructions.add(new TypeInsnNode(NEW, TYPE));
            made.instructions.add(new InsnNode(DUP));
            made.instructions.add(new InsnNode(ICONST_1));
            made.instructions.add(new VarInsnNode(ALOAD, 0));
            made.instructions.add(new MethodInsnNode(INVOKESPECIAL, TYPE, "<init>", CTOR, false));
            made.instructions.add(new InsnNode(ARETURN));
            assertEquals(List.of("LegacyParticle1152.of"), calls(source, made), source);

            MethodNode own = new MethodNode(ACC_PUBLIC, "<init>", CTOR, null, null);
            own.instructions.add(new VarInsnNode(ALOAD, 0));
            own.instructions.add(new VarInsnNode(ILOAD, 1));
            own.instructions.add(new VarInsnNode(ALOAD, 2));
            own.instructions.add(new MethodInsnNode(INVOKESPECIAL, TYPE, "<init>", CTOR, false));
            own.instructions.add(new InsnNode(RETURN));
            assertEquals(List.of("ParticleType.<init>(Z)V", "ApiCompat.rememberParticleDeserializer"), calls(source, own), source);
        }
    }
}
