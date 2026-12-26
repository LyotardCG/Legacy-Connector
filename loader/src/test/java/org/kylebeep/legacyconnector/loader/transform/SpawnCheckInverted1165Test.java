package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.objectweb.asm.Opcodes.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * A 1.16 RETURN hook of ChunkMap.noPlayersCloseForSpawning (true: no player near enough to spawn mobs) that reads and sets the result: 1.18+ has only
 * the inverse, anyPlayerCloseEnoughForSpawning. The R/M rows move the selector and convert the value both ways through MixinTargetCompat.notBoolean.
 */
class SpawnCheckInverted1165Test {
    private static final String CIR = "Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfoReturnable;";

    @Test
    void theHookLandsOnTheInverseAndSeesTheOldMeaning() {
        ClassNode n = new ClassNode();
        n.version = V17;
        n.access = ACC_PUBLIC | ACC_ABSTRACT;
        n.name = "m/ChunkMapMixin";
        n.superName = "java/lang/Object";
        AnnotationNode mx = new AnnotationNode("Lorg/spongepowered/asm/mixin/Mixin;");
        mx.values = new ArrayList<>(List.of("value", new ArrayList<Object>(List.of(Type.getObjectType("net/minecraft/server/level/ChunkMap")))));
        n.invisibleAnnotations = new ArrayList<>(List.of(mx));
        MethodNode m = new MethodNode(ACC_PRIVATE, "keepForced", "(Lnet/minecraft/world/level/ChunkPos;" + CIR + ")V", null, null);
        m.instructions.add(new InsnNode(RETURN));
        m.maxLocals = 3;
        m.maxStack = 1;
        AnnotationNode inj = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/Inject;");
        AnnotationNode at = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/At;");
        at.values = new ArrayList<>(List.of("value", "RETURN"));
        inj.values = new ArrayList<>(List.of("method", new ArrayList<Object>(List.of("noPlayersCloseForSpawning(Lnet/minecraft/world/level/ChunkPos;)Z")),
                "at", new ArrayList<Object>(List.of(at)), "cancellable", true));
        m.invisibleAnnotations = new ArrayList<>(List.of(inj));
        n.methods.add(m);
        Mixin1201.Stats st = new Mixin1201.Stats();
        Mixin1201.apply(n, Map.of(), new Mc1201Hierarchy(), Mc1201Tables.forSource("1.16.5"), st);
        assertTrue(st.dropped.isEmpty(), st.dropped + " " + st.repair.notes);
        StringBuilder selectors = new StringBuilder();
        boolean converted = false;
        for (MethodNode x : n.methods) {
            if (x.invisibleAnnotations != null)
                for (AnnotationNode a : x.invisibleAnnotations)
                    if (a.desc.endsWith("/Inject;")) selectors.append(a.values.get(1)).append(' ');
            for (AbstractInsnNode i : x.instructions)
                if (i instanceof MethodInsnNode c && c.name.equals("notBoolean") && c.owner.endsWith("/MixinTargetCompat")) converted = true;
        }
        assertTrue(selectors.toString().contains("anyPlayerCloseEnoughForSpawning"), selectors + " " + st.repair.notes);
        assertTrue(converted, "the value passes MixinTargetCompat.notBoolean: " + st.repair.notes);
    }
}
