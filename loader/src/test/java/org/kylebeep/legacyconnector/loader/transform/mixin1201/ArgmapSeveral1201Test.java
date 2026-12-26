package org.kylebeep.legacyconnector.loader.transform.mixin1201;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/** An argmap entry made of several new parameters ({@code Helper.m@0+2}) for every kind of hook: two readers took it for a number and failed the whole jar. */
class ArgmapSeveral1201Test {
    private static final TargetRemap.Entry ROW = new TargetRemap.Entry("(ILjava/lang/String;I)V", List.of("0", "1", "Helper.sum@0+2"), "");

    private static ClassNode mixin() {
        ClassNode c = new ClassNode();
        c.version = Opcodes.V17;
        c.access = Opcodes.ACC_PUBLIC;
        c.name = "mod/Mixin";
        c.superName = "java/lang/Object";
        return c;
    }

    private static String helper(MethodNode m) {
        for (var i : m.instructions) if (i instanceof MethodInsnNode c && c.name.equals("sum")) return c.desc;
        return null;
    }

    @Test
    void aCapturedHead() {
        ClassNode c = mixin();
        MethodNode h = new MethodNode(Opcodes.ACC_PRIVATE, "change", "(I)I", null, null);
        c.methods.add(h);
        MethodNode w = TargetRemap.headCaptureWrapper(c, h, ROW, 2);
        assertNotNull(w);
        assertEquals("(II)I", helper(w));
    }

    @Test
    void anOverwrite() {
        ClassNode c = mixin();
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC, "event", "(ILjava/lang/String;I)V", null, null);
        m.instructions.add(new InsnNode(Opcodes.RETURN));
        AnnotationNode a = new AnnotationNode("Lorg/spongepowered/asm/mixin/Overwrite;");
        m.visibleAnnotations = new ArrayList<>(List.of(a));
        List<MethodNode> added = new ArrayList<>();
        assertTrue(TargetRemap.overwrite(c, m, a, ROW, "now", added));
        assertEquals("(II)I", helper(added.get(0)));
    }
}
