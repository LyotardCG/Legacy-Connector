package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.objectweb.asm.Opcodes.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** Mixins into Forge's {@code IForgePlayer} (a player's reach) apply to the layer's {@code ForgeReach1201}, through the whole translation. */
class ReachRows1201Test {
    private static final String PLAYER_API = "net/neoforged/neoforge/common/extensions/IPlayerExtension", REACH = "org/kylebeep/legacyconnector/v1_20_1/migrate/ForgeReach1201";
    private static final String MIXIN = "Lorg/spongepowered/asm/mixin/", PLAYER = "Lnet/minecraft/world/entity/player/Player;";

    private static ClassNode mixin(MethodNode... methods) {
        ClassNode node = new ClassNode();
        node.version = V17;
        node.name = "test/ReachMixin";
        node.superName = "java/lang/Object";
        node.access = ACC_PUBLIC | ACC_INTERFACE | ACC_ABSTRACT;
        AnnotationNode a = new AnnotationNode(MIXIN + "Mixin;");
        a.values = new ArrayList<>(List.of("value", new ArrayList<>(List.of(Type.getObjectType(PLAYER_API)))));
        node.invisibleAnnotations = new ArrayList<>(List.of(a));
        node.methods.addAll(List.of(methods));
        return node;
    }

    private static MethodNode annotated(MethodNode m, String annotation) {
        m.visibleAnnotations = new ArrayList<>(List.of(new AnnotationNode(MIXIN + annotation)));
        return m;
    }

    private static MethodNode range(String name) {
        MethodNode m = new MethodNode(ACC_PUBLIC, name, "()D", null, null);
        m.instructions.add(new InsnNode(DCONST_1));
        m.instructions.add(new InsnNode(DRETURN));
        m.maxStack = 2;
        m.maxLocals = 1;
        return annotated(m, "Overwrite;");
    }

    private static MethodNode shadow(String name, String desc) {
        return annotated(new MethodNode(ACC_PUBLIC | ACC_ABSTRACT, name, desc, null, null), "Shadow;");
    }

    /** A question whose new body asks the old getBlockReach() through a shadow. */
    private static MethodNode question(String name, String desc) {
        MethodNode m = new MethodNode(ACC_PUBLIC, name, desc, null, null);
        m.instructions.add(new VarInsnNode(ALOAD, 0));
        m.instructions.add(new MethodInsnNode(INVOKEINTERFACE, "test/ReachMixin", "getBlockReach", "()D", true));
        m.instructions.add(new InsnNode(POP2));
        m.instructions.add(new InsnNode(ICONST_1));
        m.instructions.add(new InsnNode(IRETURN));
        m.maxStack = 2;
        m.maxLocals = 4;
        return annotated(m, "Overwrite;");
    }

    private static void movesWhole(String version, ClassNode node) {
        List<String> before = node.methods.stream().map(m -> m.name + m.desc).toList();
        Mixin1201.Stats st = new Mixin1201.Stats();
        Mixin1201.apply(node, Map.of(), new Mc1201Hierarchy(), Mc1201Tables.forSource(version), st);
        assertEquals(List.of(), List.copyOf(st.dropped));
        assertEquals(List.of(REACH), Mixin1201.targetsOf(node));
        assertEquals(before, node.methods.stream().map(m -> m.name + m.desc).toList());
    }

    @Test
    void aScaledReachIsKept() {
        movesWhole("1.20.1", mixin(range("getEntityReach"), range("getBlockReach")));
        movesWhole("1.18.2", mixin(range("getAttackRange"), range("getReachDistance")));
    }

    @Test
    void anotherAnswerToWhatIsInReachIsKeptWithItsShadows() {
        movesWhole("1.20.1", mixin(shadow("self", "()" + PLAYER), shadow("getBlockReach", "()D"),
                question("canReach", "(Lnet/minecraft/core/BlockPos;D)Z"), question("canReachRaw", "(Lnet/minecraft/core/BlockPos;D)Z"),
                question("isCloseEnough", "(Lnet/minecraft/world/entity/Entity;D)Z")));
    }

    /** A shadow of a method that did not move keeps the mixin where it is. */
    @Test
    void anotherShadowStays() {
        ClassNode node = mixin(shadow("mayFly", "()Z"), question("isCloseEnough", "(Lnet/minecraft/world/entity/Entity;D)Z"));
        Mixin1201.retargetMovedMethod(node, node.invisibleAnnotations.get(0), PLAYER_API);
        assertEquals(List.of(PLAYER_API), Mixin1201.targetsOf(node));
    }
}
