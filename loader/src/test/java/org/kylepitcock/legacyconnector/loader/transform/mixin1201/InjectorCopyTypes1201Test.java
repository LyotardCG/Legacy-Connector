package org.kylepitcock.legacyconnector.loader.transform.mixin1201;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FrameNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.LocalVariableNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * A copy of a mixin names itself wherever the original named the mixin: Mixin resolves the local variable table's types (first of all {@code this}) in the
 * new target's hierarchy, where only the copy is, and refuses the copy with "unable to find corresponding type ... in hierarchy of" the target otherwise.
 */
class InjectorCopyTypes1201Test {
    private static final String MIXIN = "a/TooltipMixin";
    private static final String COPY = "a/TooltipMixin$Moved";

    private static ClassNode mixin() {
        ClassNode c = new ClassNode();
        c.version = Opcodes.V17;
        c.access = Opcodes.ACC_PUBLIC;
        c.name = MIXIN;
        c.superName = "java/lang/Object";
        AnnotationNode m = new AnnotationNode("Lorg/spongepowered/asm/mixin/Mixin;");
        m.values = new ArrayList<>(List.of("value", new ArrayList<>(List.of(Type.getObjectType("a/Screen")))));
        c.invisibleAnnotations = new ArrayList<>(List.of(m));
        MethodNode h = new MethodNode(Opcodes.ACC_PRIVATE, "onTooltip", "(Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;)V", null, null);
        AnnotationNode inject = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/Inject;");
        inject.values = new ArrayList<>(List.of("method", new ArrayList<>(List.of("renderTooltipInternal"))));
        h.visibleAnnotations = new ArrayList<>(List.of(inject));
        LabelNode start = new LabelNode(), end = new LabelNode();
        h.instructions.add(start);
        h.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        h.instructions.add(new TypeInsnNode(Opcodes.CHECKCAST, MIXIN));
        h.instructions.add(new FieldInsnNode(Opcodes.GETFIELD, MIXIN, "stack", "Ljava/lang/Object;"));
        h.instructions.add(new InsnNode(Opcodes.POP));
        h.instructions.add(new FrameNode(Opcodes.F_FULL, 2, new Object[] {MIXIN, "org/spongepowered/asm/mixin/injection/callback/CallbackInfo"}, 0, new Object[0]));
        h.instructions.add(new InsnNode(Opcodes.RETURN));
        h.instructions.add(end);
        h.localVariables = new ArrayList<>(List.of(new LocalVariableNode("this", "L" + MIXIN + ";", null, start, end, 0),
                new LocalVariableNode("ci", "Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;", null, start, end, 1)));
        c.methods.add(h);
        c.visitField(Opcodes.ACC_PRIVATE, "stack", "Ljava/lang/Object;", null, null).visitAnnotation("Lorg/spongepowered/asm/mixin/Shadow;", true);
        return c;
    }

    @Test
    void theCopyNamesItselfInTheLocalTableCastsAndFrames() {
        InjectorCopy.Result r = InjectorCopy.copy(mixin(), COPY, (m, a) -> List.of("renderTooltipInternal"), List.of("a/GuiGraphics"));
        assertNotNull(r.copy(), r.refused());
        MethodNode h = r.copy().methods.get(0);
        assertEquals("L" + COPY + ";", h.localVariables.get(0).desc, "this is the copy");
        assertEquals("Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;", h.localVariables.get(1).desc, "other locals keep their type");
        boolean cast = false, frame = false, field = false;
        for (var in : h.instructions) {
            if (in instanceof TypeInsnNode t) cast = t.desc.equals(COPY);
            if (in instanceof FrameNode f) frame = COPY.equals(f.local.get(0));
            if (in instanceof FieldInsnNode f) field = f.owner.equals(COPY);
        }
        assertEquals(true, cast, "the cast names the copy");
        assertEquals(true, frame, "the frame names the copy");
        assertEquals(true, field, "the field read names the copy");
    }

    @Test
    void theOriginalIsNotChanged() {
        ClassNode original = mixin();
        InjectorCopy.copy(original, COPY, (m, a) -> List.of("renderTooltipInternal"), List.of("a/GuiGraphics"));
        assertEquals("L" + MIXIN + ";", original.methods.get(0).localVariables.get(0).desc);
    }
}
