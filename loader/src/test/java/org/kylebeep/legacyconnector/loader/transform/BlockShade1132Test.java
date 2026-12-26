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
import org.objectweb.asm.tree.VarInsnNode;

/** A 1.13.2 block's isFullCube and getAmbientOcclusionLightValue decide the smooth light beside it (1.21.1: getShadeBrightness). */
class BlockShade1132Test {
    private static final String BLOCK = "net/minecraft/world/level/block/Block", STATE = "Lnet/minecraft/world/level/block/state/BlockState;";
    private static final String HELPER = "org/kylebeep/legacyconnector/v1_13_2/migrate/Blocks1132";

    private static ClassNode migrate(String source, MethodNode... methods) {
        ClassNode node = new ClassNode();
        node.version = Opcodes.V1_8;
        node.access = Opcodes.ACC_PUBLIC;
        node.name = "mod/Own";
        node.superName = BLOCK;
        node.methods.addAll(List.of(methods));
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(node);
        Mc1201Migration.apply(node, h, Mc1201Tables.forSource(source));
        return node;
    }

    private static MethodNode method(String name, String desc, boolean callsSuper) {
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC, name, desc, null, null);
        if (callsSuper) {
            m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
            m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
            m.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, BLOCK, name, desc, false));
        } else {
            m.instructions.add(new InsnNode(desc.endsWith("F") ? Opcodes.FCONST_1 : Opcodes.ICONST_0));
        }
        m.instructions.add(new InsnNode(desc.endsWith("F") ? Opcodes.FRETURN : Opcodes.IRETURN));
        m.maxStack = 4;
        m.maxLocals = 2;
        return m;
    }

    private static List<String> calls(MethodNode m) {
        return Arrays.stream(m.instructions.toArray()).filter(i -> i instanceof MethodInsnNode).map(i -> ((MethodInsnNode) i).owner + "." + ((MethodInsnNode) i).name).toList();
    }

    @Test
    void bothMethodsAreAsked() {
        MethodNode light = method("func_185485_f", "(" + STATE + ")F", true);
        ClassNode node = migrate("1.13.2", method("func_149686_d", "(" + STATE + ")Z", false), light);
        assertTrue(node.interfaces.containsAll(List.of(HELPER + "$FullCube", HELPER + "$LightValue")), node.interfaces.toString());
        var shade = node.methods.stream().filter(m -> m.name.equals("getShadeBrightness")).toList();
        assertEquals(1, shade.size());
        assertTrue(calls(shade.get(0)).contains(HELPER + ".shade"), calls(shade.get(0)).toString());
        assertTrue(calls(light).contains(HELPER + ".superShade"), calls(light).toString());
        assertEquals(1, node.methods.stream().filter(m -> m.name.equals("isCollisionShapeFullBlock")).count());
    }
}
