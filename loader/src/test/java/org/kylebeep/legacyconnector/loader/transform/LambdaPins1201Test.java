package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.loader.transform.mixin1201.LambdaPrints;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

/** The last step of a mixin's translation: a hook into a numbered lambda carries what that lambda of 1.21.1 does, for the runtime to find it by. */
class LambdaPins1201Test {
    private static final String RENDERER = "net/minecraft/client/renderer/GameRenderer", PICK = "(Lnet/minecraft/world/entity/Entity;)Z";

    private static Object pinned(List<String> targets, String selector) {
        AnnotationNode a = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/Inject;");
        a.values = new ArrayList<>(List.of("method", new ArrayList<>(List.of(selector))));
        MethodNode h = new MethodNode(Opcodes.ACC_PRIVATE, "hook", "()V", null, null);
        h.visibleAnnotations = new ArrayList<>(List.of(a));
        ClassNode node = new ClassNode();
        node.name = "mod/mixin/Hook";
        node.methods.add(h);
        int n = LambdaPrints.pin(node, targets);
        Object now = ((List<?>) a.values.get(1)).get(0);
        assertEquals(n == 0, now.equals(selector));
        return now;
    }

    @Test
    void aLambdaOfTheTargetIsNamedByItsWork() {
        String now = String.valueOf(pinned(List.of(RENDERER), "lambda$pick$57" + PICK));
        assertTrue(now.matches("@legacyconnector:lambda\\(lambda\\$pick\\$57\\|\\(Lnet/minecraft/world/entity/Entity;\\)Z\\|[0-9a-f]+\\|0\\|1\\)"), now);
        assertEquals(now, pinned(List.of(RENDERER), "lambda$pick$57"), "the descriptor comes from the index");
        assertEquals(now, pinned(List.of(RENDERER), "L" + RENDERER + ";lambda$pick$57" + PICK));
    }

    @Test
    void whatCannotBeJudgedStaysAsItIs() {
        for (String s : List.of("pick(F)V", "lambda$pick$999" + PICK, "lambda$pick$57()V", "name=/^lambda\\$pick\\$\\d+$/"))
            assertEquals(s, pinned(List.of(RENDERER), s));
        assertEquals("lambda$pick$57", pinned(List.of(RENDERER, "net/minecraft/client/Minecraft"), "lambda$pick$57"), "a mixin of two classes");
        assertEquals("lambda$run$0", pinned(List.of("some/mod/Library"), "lambda$run$0"));
    }
}
