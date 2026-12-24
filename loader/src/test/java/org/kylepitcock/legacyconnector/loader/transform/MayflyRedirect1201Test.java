package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodNode;

/** The survival flight toggle of mods that redirect {@code Abilities.mayfly} in {@code LocalPlayer.aiStep} (Palladium's LocalPlayerMixin). */
class MayflyRedirect1201Test implements Opcodes {
    private static ClassNode mixin(String fieldTarget) {
        ClassNode n = new ClassNode();
        n.version = V17;
        n.access = ACC_PUBLIC;
        n.name = "test/LocalPlayerMixin";
        n.superName = "java/lang/Object";
        MethodNode m = new MethodNode(ACC_PRIVATE, "canToggleFlight", "(Lnet/minecraft/world/entity/player/Abilities;)Z", null, null);
        m.instructions.add(new InsnNode(ICONST_1));
        m.instructions.add(new InsnNode(IRETURN));
        AnnotationNode at = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/At;");
        at.values = new ArrayList<>(List.of("value", "FIELD", "opcode", 180, "target", fieldTarget));
        AnnotationNode redirect = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/Redirect;");
        redirect.values = new ArrayList<>(List.of("method", List.of("aiStep"), "at", at));
        m.visibleAnnotations = new ArrayList<>(List.of(redirect));
        n.methods.add(m);
        return n;
    }

    @Test
    void redirectMovesOntoMayFlyCall() {
        ClassNode n = mixin("Lnet/minecraft/world/entity/player/Abilities;mayfly:Z");
        assertEquals(1, MayflyRedirect1201.apply(n, List.of("net/minecraft/client/player/LocalPlayer")));
        MethodNode old = n.methods.get(0);
        assertTrue(old.visibleAnnotations.isEmpty());
        MethodNode adapter = n.methods.get(1);
        assertEquals("(Lnet/minecraft/client/player/LocalPlayer;)Z", adapter.desc);
        AnnotationNode at = (AnnotationNode) ((AnnotationNode) adapter.visibleAnnotations.get(0)).values.get(3);
        assertEquals(List.of("value", "INVOKE", "target", "Lnet/minecraft/client/player/LocalPlayer;mayFly()Z"), at.values);
    }

    @Test
    void otherFieldsAndTargetsStay() {
        assertEquals(0, MayflyRedirect1201.apply(mixin("Lnet/minecraft/world/entity/player/Abilities;flying:Z"), List.of("net/minecraft/client/player/LocalPlayer")));
        assertEquals(0, MayflyRedirect1201.apply(mixin("Lnet/minecraft/world/entity/player/Abilities;mayfly:Z"), List.of("net/minecraft/world/entity/Entity")));
        assertFalse(mixin("x").methods.isEmpty());
    }
}
