package org.kylebeep.legacyconnector.loader.transform;

import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.loader.transform.mixin1201.TargetRemap;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * A 1.19.2 mixin of {@code VibrationListener.handleGameEvent(ServerLevel, Message)} (cancelling vibrations of some sources) moves to 1.21.1's
 * {@code VibrationSystem$Listener}, so vanilla sculk sensors, shriekers and wardens get it as on 1.19.2; the M row rebuilds the message.
 */
class VibrationMixinMove1192Test {
    private static final String STAND_IN = "org/kylebeep/legacyconnector/v1_19_2/migrate/LegacyVibrationListener1192";
    private static final String MESSAGE = "Lorg/kylebeep/legacyconnector/v1_19_2/migrate/GameEventMessage1192;";
    private static final String LISTENER = "net/minecraft/world/level/gameevent/vibrations/VibrationSystem$Listener";

    @Test
    void theHandleGameEventMixinTargetsTheVanillaListenerWithTheMessageRebuilt() {
        ClassNode node = new ClassNode();
        node.name = "test/VibrationListenerMixin";
        AnnotationNode target = new AnnotationNode("Lorg/spongepowered/asm/mixin/Mixin;");
        target.values = new ArrayList<>(List.of("value", new ArrayList<>(List.of(Type.getObjectType(STAND_IN)))));
        node.invisibleAnnotations = new ArrayList<>(List.of(target));
        String handler = "(Lnet/minecraft/server/level/ServerLevel;" + MESSAGE + "Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfoReturnable;)V";
        MethodNode m = new MethodNode(Opcodes.ACC_PRIVATE, "handleGameEvent", handler, null, null);
        AnnotationNode at = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/At;");
        at.values = new ArrayList<>(List.of("value", "HEAD"));
        AnnotationNode inject = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/Inject;");
        inject.values = new ArrayList<>(List.of("method", new ArrayList<>(List.of("handleGameEvent")), "at", new ArrayList<>(List.of(at)), "cancellable", true));
        m.visibleAnnotations = new ArrayList<>(List.of(inject));
        node.methods.add(m);

        assertEquals(Mixin1201.RETARGETED, Mixin1201.retargetMovedMethod(node, node.invisibleAnnotations.get(0), STAND_IN));
        assertEquals(List.of(LISTENER), Mixin1201.targetsOf(node));
        // the row names 1.19.2's method in full: a 1.18.2 hook (level, event, entity, position) stays on the stand-in, whose first handleGameEvent is 1.18.2's
        assertEquals(List.of("handleGameEvent(Lnet/minecraft/server/level/ServerLevel;" + MESSAGE + ")Z"), inject.values.get(1));

        TargetRemap.Entry row = TargetRemap.method(LISTENER, "handleGameEvent", "(Lnet/minecraft/server/level/ServerLevel;" + MESSAGE + ")Z");
        assertNotNull(row);
        assertEquals("(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/core/Holder;Lnet/minecraft/world/level/gameevent/GameEvent$Context;Lnet/minecraft/world/phys/Vec3;)Z",
                row.newDesc());
        assertEquals(List.of("0", "org/kylebeep/legacyconnector/v1_19_2/migrate/GameEventMessage1192.sent@1+2+3"), row.argMap());
    }

    private static ClassNode hook(String handler) {
        ClassNode node = new ClassNode();
        node.name = "test/VibrationListenerMixin";
        AnnotationNode target = new AnnotationNode("Lorg/spongepowered/asm/mixin/Mixin;");
        target.values = new ArrayList<>(List.of("value", new ArrayList<>(List.of(Type.getObjectType(STAND_IN)))));
        node.invisibleAnnotations = new ArrayList<>(List.of(target));
        MethodNode m = new MethodNode(Opcodes.ACC_PRIVATE, "hook", handler, null, null);
        AnnotationNode at = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/At;");
        at.values = new ArrayList<>(List.of("value", "HEAD"));
        AnnotationNode inject = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/Inject;");
        inject.values = new ArrayList<>(List.of("method", new ArrayList<>(List.of("handleGameEvent")), "at", new ArrayList<>(List.of(at))));
        m.visibleAnnotations = new ArrayList<>(List.of(inject));
        node.methods.add(m);
        return node;
    }

    /** A handler that takes its callback alone says nothing of the parameters: it goes with the one row of the name. */
    @Test
    void aHookWithItsCallbackAloneMovesToo() {
        ClassNode node = hook("(Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfoReturnable;)V");
        assertEquals(Mixin1201.RETARGETED, Mixin1201.retargetMovedMethod(node, node.invisibleAnnotations.get(0), STAND_IN));
        assertEquals(List.of(LISTENER), Mixin1201.targetsOf(node));
    }

    /** 1.18.2's method took the level, the event, the entity and the place: its hook stays on the stand-in, which declares that method. */
    @Test
    void aHookOfTheOlderMethodStays() {
        ClassNode node = hook("(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/level/gameevent/GameEvent;Lnet/minecraft/world/entity/Entity;"
                + "Lnet/minecraft/core/BlockPos;Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfoReturnable;)V");
        Mixin1201.retargetMovedMethod(node, node.invisibleAnnotations.get(0), STAND_IN);
        assertEquals(List.of(STAND_IN), Mixin1201.targetsOf(node));
    }
}
