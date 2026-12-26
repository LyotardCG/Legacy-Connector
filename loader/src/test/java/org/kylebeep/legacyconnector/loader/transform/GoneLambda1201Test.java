package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.loader.transform.mixin1201.InjectionRepair;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * An injection into a lambda 1.21.1 does not have applies nowhere, and Mixin says nothing unless the mod asks for a count: the report names it. Found through hooks
 * into the stages of chunk generation, which were lambdas of {@code ChunkStatus}. The real index of 1.21.1's members is asked, which must hold the lambdas.
 */
class GoneLambda1201Test {
    private static final String STATUS = "net/minecraft/world/level/chunk/status/ChunkStatus", TASKS = "net/minecraft/world/level/chunk/status/ChunkStatusTasks";
    private static final String CHUNK = "Lnet/minecraft/world/level/chunk/ChunkAccess;";
    private static final String STAGE = "(Lnet/minecraft/world/level/chunk/status/ChunkStatus;Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/level/chunk/ChunkGenerator;Ljava/util/List;"
            + CHUNK + ")V";

    private static List<String> report(String host, String... selectors) {
        MethodNode h = new MethodNode(Opcodes.ACC_PRIVATE | Opcodes.ACC_STATIC, "hook", "(Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;)V", null, null);
        h.instructions.add(new InsnNode(Opcodes.RETURN));
        h.maxLocals = 1;
        AnnotationNode at = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/At;");
        at.values = new ArrayList<>(List.of("value", "HEAD"));
        AnnotationNode a = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/Inject;");
        a.values = new ArrayList<>(List.of("method", new ArrayList<>(List.of(selectors)), "at", new ArrayList<>(List.of(at))));
        h.visibleAnnotations = new ArrayList<>(List.of(a));
        ClassNode node = new ClassNode();
        node.name = "mod/mixin/StageMixin";
        node.methods.add(h);
        InjectionRepair.Counts counts = new InjectionRepair.Counts();
        InjectionRepair.run(node, List.of(host), new McHostIndex1201(new Mc1201Hierarchy()), Map.of(), counts);
        assertEquals(List.of(selectors), a.values.get(1), "the selectors stay as they are");
        return counts.notes.stream().filter(n -> n.contains("applies nowhere in 1.21.1")).toList();
    }

    @Test
    void aLambdaTheGameNoLongerHasIsReported() {
        List<String> lines = report(STATUS, "lambda$static$1" + STAGE, "lambda$static$99");
        assertEquals(2, lines.size(), lines.toString());
        assertTrue(lines.get(0).contains("ChunkStatus has no method lambda$static$1(") && lines.get(1).contains("lambda$static$99 (a lambda"), lines.toString());
    }

    @Test
    void aLambdaThatIsThereIsNot() {
        // put back by the layer
        assertEquals(List.of(), report(STATUS, "lambda$static$9" + STAGE));
        // 1.21.1's own, in the terrain task
        assertEquals(List.of(), report(TASKS, "lambda$generateNoise$0(" + CHUNK + ")" + CHUNK, "lambda$generateNoise$0"));
        // another class than the game's: nothing is known
        assertEquals(List.of(), report("othermod/Thing", "lambda$tick$0()V"));
    }
}
