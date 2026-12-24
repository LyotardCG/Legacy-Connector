package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** 1.16's create-world screen world type part: WorldPreset and WorldGenSettingsComponent stand-ins and their field rows (stage A1). */
class WorldPresetScreen1165RowsTest {
    private static final String O = "net/minecraft/client/gui/screens/worldselection/";
    private static final String WP = "org/kylepitcock/legacyconnector/v1_16_5/client/WorldPreset1165";
    private static final String WC = "org/kylepitcock/legacyconnector/v1_16_5/client/WorldGenSettingsComponent1165";

    @Test
    void theClassesAreRenamedToTheStandIns() {
        Mc1201Tables t = Mc1201Tables.forSource("1.16.5");
        assertEquals(WP, t.classes.get(O + "WorldPreset"));
        assertEquals(WC, t.classes.get(O + "WorldGenSettingsComponent"));
    }

    /** {@code screen.worldGenSettingsComponent.preset = screen.worldGenSettingsComponent.preset} (names as the class remapper leaves them). */
    @Test
    void theComponentFieldsAreReadAndWrittenThroughTheStandIn() {
        ClassNode node = new ClassNode();
        node.version = Opcodes.V17;
        node.access = Opcodes.ACC_PUBLIC;
        node.name = "mod/client/GuiHandler";
        node.superName = "java/lang/Object";
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "opened", "(L" + O + "CreateWorldScreen;)V", null, null);
        m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        m.instructions.add(new FieldInsnNode(Opcodes.GETFIELD, O + "CreateWorldScreen", "worldGenSettingsComponent", "L" + WC + ";"));
        m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        m.instructions.add(new FieldInsnNode(Opcodes.GETFIELD, O + "CreateWorldScreen", "worldGenSettingsComponent", "L" + WC + ";"));
        m.instructions.add(new FieldInsnNode(Opcodes.GETFIELD, WC, "preset", "Ljava/util/Optional;"));
        m.instructions.add(new FieldInsnNode(Opcodes.PUTFIELD, WC, "preset", "Ljava/util/Optional;"));
        m.instructions.add(new InsnNode(Opcodes.RETURN));
        m.maxStack = 3;
        m.maxLocals = 1;
        node.methods.add(m);
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(node);
        Mc1201Migration.apply(node, h, Mc1201Tables.load(ForwardStage.A1_1165));
        List<String> calls = Arrays.stream(m.instructions.toArray()).filter(i -> i instanceof MethodInsnNode).map(i -> (MethodInsnNode) i)
                .map(c -> c.owner.substring(c.owner.lastIndexOf('/') + 1) + "." + c.name).toList();
        assertEquals(List.of("WorldGenSettingsComponent1165.of", "WorldGenSettingsComponent1165.of", "WorldGenSettingsComponent1165.preset",
                "WorldGenSettingsComponent1165.setPreset"), calls);
        assertEquals(0, Arrays.stream(m.instructions.toArray()).filter(i -> i instanceof FieldInsnNode).count(), "no field access is left");
    }
}
