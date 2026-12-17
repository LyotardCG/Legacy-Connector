package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * The fields NeoForge turns into getters must stay private, so a mod's own reads and writes of them (a mixin merged into another game class runs its
 * code there, where a private field cannot be reached) go to {@code GetterFieldCompat}.
 */
class GetterFieldRows1201Test implements Opcodes {
    private static final String BIOME = "net/minecraft/world/level/biome/Biome";
    private static final String CLIMATE = "L" + BIOME + "$ClimateSettings;";

    @Test
    void aReadAndAWriteOfTheClimateGoToTheHelpers() {
        ClassNode c = new ClassNode();
        c.version = V17;
        c.access = ACC_PUBLIC;
        c.name = "test/LevelHooks";
        c.superName = "java/lang/Object";
        MethodNode m = new MethodNode(ACC_PUBLIC | ACC_STATIC, "freeze", "(L" + BIOME + ";)V", null, null);
        m.instructions.add(new VarInsnNode(ALOAD, 0));
        m.instructions.add(new VarInsnNode(ALOAD, 0));
        m.instructions.add(new FieldInsnNode(GETFIELD, BIOME, "climateSettings", CLIMATE));
        m.instructions.add(new FieldInsnNode(PUTFIELD, BIOME, "climateSettings", CLIMATE));
        m.instructions.add(new InsnNode(RETURN));
        c.methods.add(m);
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(c);
        Mc1201Migration.apply(c, h);

        List<String> calls = new ArrayList<>();
        for (AbstractInsnNode in : m.instructions) {
            assertTrue(!(in instanceof FieldInsnNode), "no field access is left");
            if (in instanceof MethodInsnNode mi) calls.add(mi.getOpcode() + " " + mi.owner + "." + mi.name + mi.desc);
        }
        String compat = "org/kylepitcock/legacyconnector/v1_20_1/migrate/GetterFieldCompat";
        assertEquals(List.of(INVOKESTATIC + " " + compat + ".climateSettings(L" + BIOME + ";)" + CLIMATE,
                INVOKESTATIC + " " + compat + ".setClimateSettings(L" + BIOME + ";" + CLIMATE + ")V"), calls);
    }
}
