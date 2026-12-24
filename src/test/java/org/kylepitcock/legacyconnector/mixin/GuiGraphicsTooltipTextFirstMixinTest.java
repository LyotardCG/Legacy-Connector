package org.kylepitcock.legacyconnector.mixin;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * The tooltip's queued text must be drawn before an image component can end the shared GUI buffer source under its own transform: the hook sits on
 * the {@code renderImage} call of {@code GuiGraphics.renderTooltipInternal}, which must exist and come after every {@code renderText} call.
 */
class GuiGraphicsTooltipTextFirstMixinTest {
    private static ClassNode read(String resource, Class<?> anchor) throws Exception {
        ClassNode node = new ClassNode();
        try (InputStream in = anchor.getResourceAsStream(resource)) {
            new ClassReader(in).accept(node, 0);
        }
        return node;
    }

    @Test
    void theHookTargetsTheImagePassAfterTheText() throws Exception {
        ClassNode mixin = read("GuiGraphicsTooltipTextFirstMixin.class", GuiGraphicsTooltipTextFirstMixinTest.class);
        String target = null;
        for (MethodNode m : mixin.methods) {
            if (!m.name.equals("legacyconnector$textBeforeImage") || m.visibleAnnotations == null) continue;
            for (AnnotationNode a : m.visibleAnnotations) target = targetOf(a);
        }
        assertTrue(target != null, "the hook names its injection point");

        ClassNode graphics = read("/net/minecraft/client/gui/GuiGraphics.class", GuiGraphicsTooltipTextFirstMixinTest.class);
        MethodNode render = null;
        for (MethodNode m : graphics.methods) if (m.name.equals("renderTooltipInternal")) render = m;
        assertTrue(render != null, "GuiGraphics.renderTooltipInternal exists");
        List<Integer> text = new ArrayList<>();
        List<Integer> image = new ArrayList<>();
        int index = 0;
        for (AbstractInsnNode insn : render.instructions) {
            index++;
            if (!(insn instanceof MethodInsnNode call)) continue;
            String ref = "L" + call.owner + ";" + call.name + call.desc;
            if (ref.equals(target)) image.add(index);
            if (call.name.equals("renderText") && call.owner.endsWith("ClientTooltipComponent")) text.add(index);
        }
        assertEquals(1, image.size(), "one image call in the tooltip: the hook's target");
        assertTrue(!text.isEmpty() && text.get(text.size() - 1) < image.get(0), "the text pass comes before the image pass");
    }

    private static String targetOf(AnnotationNode inject) {
        if (inject.values == null) return null;
        for (int i = 0; i < inject.values.size(); i += 2) {
            if (!"at".equals(inject.values.get(i))) continue;
            Object at = inject.values.get(i + 1);
            AnnotationNode node = at instanceof List<?> list ? (AnnotationNode) list.get(0) : (AnnotationNode) at;
            for (int j = 0; j < node.values.size(); j += 2) if ("target".equals(node.values.get(j))) return (String) node.values.get(j + 1);
        }
        return null;
    }
}
