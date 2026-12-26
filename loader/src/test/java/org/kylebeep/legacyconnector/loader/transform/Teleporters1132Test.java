package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/** Forge 25 teleporters: the class says which old method it has, and the travel calls go to the helper that calls it. */
class Teleporters1132Test {
    private static final String MC = "net/minecraft/", ENTITY = MC + "world/entity/Entity", HELPER = "org/kylebeep/legacyconnector/v1_13_2/migrate/Teleporters1132";
    private static final String TELEPORTER = "legacyconnector/v1_20_1/net/minecraftforge/common/util/ITeleporter";
    private static final String TYPE = "org/kylebeep/legacyconnector/v1_15_2/migrate/LegacyDimensionType1152";

    private static ClassNode migrate(String source, String superName, List<String> interfaces, MethodNode m) {
        ClassNode node = new ClassNode();
        node.version = Opcodes.V1_8;
        node.access = Opcodes.ACC_PUBLIC;
        node.name = "mod/Own";
        node.superName = superName;
        node.interfaces.addAll(interfaces);
        m.maxStack = 12;
        m.maxLocals = 12;
        node.methods.add(m);
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(node);
        Mc1201Migration.apply(node, h, Mc1201Tables.forSource(source));
        return node;
    }

    private static MethodNode method(String name, String desc) {
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC, name, desc, null, null);
        m.instructions.add(new InsnNode(Opcodes.RETURN));
        return m;
    }

    @Test
    void aTeleporterIsMarked() {
        String desc = "(L" + MC + "world/level/Level;L" + ENTITY + ";F)V";
        ClassNode node = migrate("1.13.2", "java/lang/Object", List.of(TELEPORTER), method("placeEntity", desc));
        assertTrue(node.interfaces.contains(HELPER + "$Placer"), node.interfaces.toString());
        assertEquals(List.of(TELEPORTER), migrate("1.14.4", "java/lang/Object", List.of(TELEPORTER), method("placeEntity", desc)).interfaces);
        node = migrate("1.13.2", MC + "world/level/portal/PortalForcer", List.of(), method("func_180266_a", "(L" + ENTITY + ";F)V"));
        assertTrue(node.interfaces.contains(HELPER + "$PortalPlacer"), node.interfaces.toString());
    }

    @Test
    void theTravelCalls() {
        String player = MC + "server/level/ServerPlayer";
        for (String source : List.of("1.13.2", "1.14.4")) {
            MethodNode m = method("f", "()V");
            m.instructions.insert(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, player, "changeDimension", "(L" + TYPE + ";L" + TELEPORTER + ";)L" + ENTITY + ";", false));
            migrate(source, "java/lang/Object", List.of(), m);
            assertEquals(List.of(source.equals("1.13.2") ? HELPER : "org/kylebeep/legacyconnector/v1_15_2/migrate/Dims1152"), owners(m));
        }
        MethodNode m = method("f", "()V");
        m.instructions.insert(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, MC + "server/players/PlayerList", "changePlayerDimension",
                "(L" + player + ";L" + TYPE + ";L" + TELEPORTER + ";)V", false));
        migrate("1.13.2", "java/lang/Object", List.of(), m);
        assertEquals(List.of(HELPER), owners(m));
    }

    private static List<String> owners(MethodNode m) {
        return Arrays.stream(m.instructions.toArray()).filter(i -> i instanceof MethodInsnNode).map(i -> ((MethodInsnNode) i).owner).toList();
    }
}
