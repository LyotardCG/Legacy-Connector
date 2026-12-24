package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.LocalVariableNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * A mixin moving to a subclass of its old target (C row: 1.21.1 declares Player.checkMovementStatistics on ServerPlayer): a {@code @Redirect} of a call on
 * the old target takes the receiver as the new owner, which javac named for the calls on {@code this} in the moved method (Mixin: "Found unexpected
 * argument type Player at index 0, expected ServerPlayer").
 */
class MovedRedirectReceiver1201Test {
    private static final String PLAYER = "net/minecraft/world/entity/player/Player";
    private static final String SERVER_PLAYER = "net/minecraft/server/level/ServerPlayer";

    private static MethodNode redirect(String name, String desc, String point) {
        MethodNode m = new MethodNode(Opcodes.ACC_PRIVATE, name, desc, null, null);
        AnnotationNode at = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/At;");
        at.values = new ArrayList<>(List.of("value", "INVOKE", "target", point));
        AnnotationNode r = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/Redirect;");
        r.values = new ArrayList<>(List.of("method", new ArrayList<>(List.of("checkMovementStatistics")), "at", at));
        m.visibleAnnotations = new ArrayList<>(List.of(r));
        LabelNode a = new LabelNode();
        LabelNode b = new LabelNode();
        m.instructions.add(a);
        m.instructions.add(new InsnNode(Opcodes.ICONST_0));
        m.instructions.add(new InsnNode(Opcodes.IRETURN));
        m.instructions.add(b);
        m.localVariables = new ArrayList<>(List.of(new LocalVariableNode("player", "L" + PLAYER + ";", null, a, b, 1)));
        return m;
    }

    @Test
    void aRedirectOfACallOnTheOldTargetTakesTheNewOwner() {
        ClassNode n = new ClassNode();
        n.name = "mod/PlayerMixin$Moved";
        MethodNode swim = redirect("setInWater", "(L" + PLAYER + ";)Z", "L" + PLAYER + ";isInWater()Z");
        // a call on another class, and a handler whose first parameter is not the old target: left alone
        MethodNode other = redirect("other", "(Lnet/minecraft/world/entity/Entity;)Z", "Lnet/minecraft/world/entity/Entity;isInWater()Z");
        n.methods.add(swim);
        n.methods.add(other);

        assertEquals(1, Mixin1201.narrowRedirectReceivers(n, PLAYER, SERVER_PLAYER));
        assertEquals("(L" + SERVER_PLAYER + ";)Z", swim.desc);
        assertEquals("L" + SERVER_PLAYER + ";", swim.localVariables.get(0).desc);
        assertEquals("(Lnet/minecraft/world/entity/Entity;)Z", other.desc);
    }

    @Test
    void aHandlerTheClassCallsItselfKeepsItsSignature() {
        ClassNode n = new ClassNode();
        n.name = "mod/PlayerMixin$Moved";
        MethodNode swim = redirect("setInWater", "(L" + PLAYER + ";)Z", "L" + PLAYER + ";isInWater()Z");
        MethodNode caller = new MethodNode(Opcodes.ACC_PRIVATE, "use", "()V", null, null);
        caller.instructions.add(new org.objectweb.asm.tree.MethodInsnNode(Opcodes.INVOKESPECIAL, n.name, "setInWater", swim.desc, false));
        n.methods.add(swim);
        n.methods.add(caller);

        assertEquals(0, Mixin1201.narrowRedirectReceivers(n, PLAYER, SERVER_PLAYER));
        assertEquals("(L" + PLAYER + ";)Z", swim.desc);
    }
}
