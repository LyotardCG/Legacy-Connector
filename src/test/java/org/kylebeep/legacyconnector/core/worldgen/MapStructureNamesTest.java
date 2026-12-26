package org.kylebeep.legacyconnector.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

/** A structure has the name the mod's map generator gives it, and the pieces it builds with are found from the generator's code. */
class MapStructureNamesTest {
    private static final String GAME = "legacyconnector/v1_7_10/net/minecraft/world/gen/structure/";
    private final Map<String, String> parents = new HashMap<>();
    private final Map<String, byte[]> code = new HashMap<>();

    private void type(String name, String parent, String structureName, String... makes) {
        parents.put(name, parent);
        ClassWriter w = new ClassWriter(0);
        w.visit(Opcodes.V1_8, Opcodes.ACC_PUBLIC, name, null, parent, null);
        MethodVisitor m = w.visitMethod(Opcodes.ACC_PUBLIC, "build", "()V", null, null);
        for (String made : makes) {
            m.visitTypeInsn(Opcodes.NEW, made);
            m.visitInsn(Opcodes.POP);
        }
        m.visitInsn(Opcodes.RETURN);
        m.visitMaxs(1, 1);
        if (structureName != null) {
            m = w.visitMethod(Opcodes.ACC_PUBLIC, "func_143025_a", "()Ljava/lang/String;", null, null);
            m.visitLdcInsn(structureName);
            m.visitInsn(Opcodes.ARETURN);
            m.visitMaxs(1, 1);
        }
        w.visitEnd();
        code.put(name, w.toByteArray());
    }

    @Test
    void thePiecesHaveTheGeneratorsName() {
        type("m/MapGenMine", GAME + "MapGenStructure", "Deep Mineshaft", "m/MineStart");
        type("m/MapGenSmallMine", "m/MapGenMine", null, "m/Hut");
        type("m/MineStart", GAME + "StructureStart", null, "m/MinePieces$Room", "m/Other");
        type("m/MinePieces$Room", GAME + "StructureComponent", null, "m/MinePieces$Corridor", "m/Shared");
        type("m/MinePieces$Corridor", GAME + "StructureComponent", null);
        type("m/MapGenTower", GAME + "MapGenStructure", "Tower", "m/Shared");
        type("m/Shared", GAME + "StructureComponent", null);
        type("m/Hut", GAME + "StructureComponent", null);
        type("m/Ruin", GAME + "StructureComponent", null);
        type("m/Other", "java/lang/Object", null, "m/Ruin");
        var out = MapStructureNames.read(parents, code::get);
        assertEquals(new MapStructureNames.Building("m/MapGenMine", "Deep Mineshaft", true), out.get("m/MinePieces$Room"));
        assertEquals(new MapStructureNames.Building("m/MapGenMine", "Deep Mineshaft", false), out.get("m/MinePieces$Corridor"));
        assertEquals("Deep Mineshaft", out.get("m/Hut").name(), "the name is inherited");
        assertEquals(3, out.size(), "a piece of two buildings or of none keeps its class name: " + out);
        assertEquals("deep_mineshaft", LegacyStructureNames.own("m", "Deep Mineshaft"));
        assertEquals("dwarven_mine", LegacyStructureNames.own("lotr", "LOTR.DwarvenMine"));
    }
}
