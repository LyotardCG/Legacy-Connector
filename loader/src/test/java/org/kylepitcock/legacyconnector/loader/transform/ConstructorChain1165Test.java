package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * A constructor an in-place row of an early stage retypes, and a later stage builds through a factory: Forge 36's {@code new ModConfig(type,
 * ForgeConfigSpec, container, file)} (Astral Sorcery 1.16's configs) is 1.20.1's {@code ModConfig(type, IConfigSpec, ...)} after stage A1, and stage D
 * builds that with {@code RoundCompat.newModConfig} (1.21.1 has no such constructor; it used to stay and fail with NoSuchMethodError).
 */
class ConstructorChain1165Test {
    private static final String MOD_CONFIG = "net/neoforged/fml/config/ModConfig";
    private static final String TYPE = "Lnet/neoforged/fml/config/ModConfig$Type;";
    private static final String CONTAINER = "Lnet/neoforged/fml/ModContainer;";

    @Test
    void anInPlaceRowThenALaterFactoryRowBuildsTheObjectThroughTheFactory() {
        String oldDesc = "(" + TYPE + "Lnet/neoforged/neoforge/common/ModConfigSpec;" + CONTAINER + "Ljava/lang/String;)V";
        ClassNode node = new ClassNode();
        node.version = Opcodes.V17;
        node.access = Opcodes.ACC_PUBLIC;
        node.name = "x/Configs";
        node.superName = "java/lang/Object";
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "build",
                "(" + TYPE + "Lnet/neoforged/neoforge/common/ModConfigSpec;" + CONTAINER + "Ljava/lang/String;)Ljava/lang/Object;", null, null);
        m.instructions.add(new TypeInsnNode(Opcodes.NEW, MOD_CONFIG));
        m.instructions.add(new InsnNode(Opcodes.DUP));
        for (int i = 0; i < 4; i++) m.instructions.add(new VarInsnNode(Opcodes.ALOAD, i));
        m.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, MOD_CONFIG, "<init>", oldDesc, false));
        m.instructions.add(new InsnNode(Opcodes.ARETURN));
        m.maxLocals = 4;
        m.maxStack = 6;
        node.methods.add(m);
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(node);
        Mc1201Migration.apply(node, h, Mc1201Tables.forSource("1.16.5"));
        List<String> calls = new ArrayList<>();
        boolean newConfig = false;
        for (var insn : node.methods.get(0).instructions) {
            if (insn instanceof MethodInsnNode c) calls.add(c.owner + "." + c.name + c.desc);
            if (insn instanceof TypeInsnNode t && t.getOpcode() == Opcodes.NEW && t.desc.equals(MOD_CONFIG)) newConfig = true;
        }
        String factory = "org/kylepitcock/legacyconnector/v1_20_1/migrate/RoundCompat.newModConfig(" + TYPE + "Lnet/neoforged/fml/config/IConfigSpec;" + CONTAINER
                + "Ljava/lang/String;)L" + MOD_CONFIG + ";";
        assertTrue(calls.contains(factory), calls.toString());
        assertFalse(newConfig, "the NEW of ModConfig is gone");
        assertFalse(calls.stream().anyMatch(c -> c.startsWith(MOD_CONFIG + ".<init>")), calls.toString());
    }
}
