package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * 1.19.2 {@code ServerPlayer.getLevel()} is {@code level()} under the 1.20.1 names and {@code serverLevel()} in 1.21.1: a call row renames it in place
 * ({@code forward/1.19.2/mc-calls.tsv}). A mixin's {@code @Shadow} of it, and the mixin's own calls of the shadow, follow that row like any call does.
 */
class ShadowCallRename1192Test {
    private static final String PLAYER = "net/minecraft/server/level/ServerPlayer";
    private static final String DESC = "()Lnet/minecraft/server/level/ServerLevel;";

    @Test
    void aShadowOfAMethodACallRowRenamesInPlaceTakesTheNewName() {
        ClassNode n = new ClassNode();
        n.name = "test/PlayerTickMixin";
        n.superName = "java/lang/Object";
        MethodNode shadow = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_ABSTRACT, "level", DESC, null, null);
        shadow.visibleAnnotations = new ArrayList<>(List.of(new AnnotationNode("Lorg/spongepowered/asm/mixin/Shadow;")));
        n.methods.add(shadow);
        MethodNode use = new MethodNode(Opcodes.ACC_PRIVATE, "tick", "()V", null, null);
        MethodInsnNode call = new MethodInsnNode(Opcodes.INVOKEVIRTUAL, n.name, "level", DESC);
        use.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        use.instructions.add(call);
        use.instructions.add(new InsnNode(Opcodes.POP));
        use.instructions.add(new InsnNode(Opcodes.RETURN));
        n.methods.add(use);

        assertEquals(1, Mixin1201.renameShadowMembers(n, List.of(PLAYER), Mc1201Tables.forSource("1.19.2")));
        assertEquals("serverLevel", shadow.name);
        assertEquals("serverLevel", call.name);
    }

    @Test
    void javacsBridgeOfTheCovariantShadowLeavesTheMixin() {
        // javac's bridge Level getLevel() of the shadow, with the @Shadow copied: ServerPlayer declares no level() in 1.21.1 (Entity does)
        ClassNode n = new ClassNode();
        n.name = "test/PlayerTickBridgeMixin";
        n.superName = "net/minecraft/world/entity/player/Player";
        MethodNode shadow = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_ABSTRACT, "level", DESC, null, null);
        shadow.visibleAnnotations = new ArrayList<>(List.of(new AnnotationNode("Lorg/spongepowered/asm/mixin/Shadow;")));
        n.methods.add(shadow);
        MethodNode bridge = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_BRIDGE | Opcodes.ACC_SYNTHETIC, "level", "()Lnet/minecraft/world/level/Level;", null, null);
        bridge.visibleAnnotations = new ArrayList<>(List.of(new AnnotationNode("Lorg/spongepowered/asm/mixin/Shadow;")));
        bridge.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        bridge.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, n.name, "level", DESC));
        bridge.instructions.add(new InsnNode(Opcodes.ARETURN));
        n.methods.add(bridge);

        Mixin1201.renameShadowMembers(n, List.of(PLAYER), Mc1201Tables.forSource("1.19.2"));
        assertEquals(1, Mixin1201.retargetInheritedShadowMethods(n, List.of(PLAYER), new Mc1201Hierarchy()));
        assertEquals(List.of("serverLevel" + DESC), n.methods.stream().map(m -> m.name + m.desc).toList());
    }
}
