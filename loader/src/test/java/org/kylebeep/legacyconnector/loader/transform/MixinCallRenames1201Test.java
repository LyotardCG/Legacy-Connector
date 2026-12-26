package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodNode;

/** Mixins into methods 1.21.1 only renamed ({@link MixinCallRenames1201}): 1.16's {@code Entity.isGlowing} is {@code isCurrentlyGlowing} (#659). */
class MixinCallRenames1201Test implements Opcodes {
    private static final String ENTITY = "net/minecraft/world/entity/Entity";
    private static final String CIR = "Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfoReturnable;";

    private static ClassNode mixin(String target) {
        ClassNode n = new ClassNode();
        n.version = V17;
        n.access = ACC_PUBLIC;
        n.name = "m/TestMixin";
        n.superName = "java/lang/Object";
        AnnotationNode a = new AnnotationNode("Lorg/spongepowered/asm/mixin/Mixin;");
        a.values = new ArrayList<>(List.of("value", new ArrayList<Object>(List.of(Type.getObjectType(target)))));
        n.invisibleAnnotations = new ArrayList<>(List.of(a));
        return n;
    }

    private static AnnotationNode inject(ClassNode n, String desc, String selector, Object... at) {
        MethodNode m = new MethodNode(ACC_PRIVATE, "onHook", desc, null, null);
        m.instructions.add(new InsnNode(RETURN));
        m.maxLocals = 3;
        AnnotationNode point = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/At;");
        point.values = new ArrayList<>(List.of(at));
        AnnotationNode a = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/Inject;");
        a.values = new ArrayList<>(List.of("method", new ArrayList<Object>(List.of(selector)), "at", new ArrayList<Object>(List.of(point))));
        m.invisibleAnnotations = new ArrayList<>(List.of(a));
        n.methods.add(m);
        return a;
    }

    private static Mixin1201.Stats run(ClassNode n, String source) {
        Mixin1201.Stats st = new Mixin1201.Stats();
        Mixin1201.apply(n, Map.of(), new Mc1201Hierarchy(), Mc1201Tables.forSource(source), st);
        return st;
    }

    @Test
    void anInjectFollowsTheRename() {
        for (String source : List.of("1.14.4", "1.15.2", "1.16.5")) {
            for (String selector : List.of("isGlowing()Z", "isGlowing", "L" + ENTITY + ";isGlowing()Z")) {
                ClassNode n = mixin(ENTITY);
                AnnotationNode a = inject(n, "(" + CIR + ")V", selector, "value", "HEAD");
                Mixin1201.Stats st = run(n, source);
                assertEquals(0, st.repair.dropped, source + " " + selector + " " + st.repair.notes);
                assertEquals(List.of(selector.replace("isGlowing", "isCurrentlyGlowing")), a.values.get(1), source);
                assertEquals(1, n.methods.size());
            }
        }
    }

    @Test
    void aMethodThatKeptItsNameIsLeftAlone() {
        ClassNode n = mixin(ENTITY);
        AnnotationNode a = inject(n, "(" + CIR + ")V", "getTeamColor()I", "value", "HEAD");
        run(n, "1.16.5");
        assertEquals(List.of("getTeamColor()I"), a.values.get(1));
    }

    @Test
    void anOverwriteFollowsTheRename() {
        ClassNode n = mixin(ENTITY);
        MethodNode m = new MethodNode(ACC_PUBLIC, "isGlowing", "()Z", null, null);
        m.instructions.add(new InsnNode(ICONST_1));
        m.instructions.add(new InsnNode(IRETURN));
        m.maxLocals = 1;
        m.maxStack = 1;
        m.visibleAnnotations = new ArrayList<>(List.of(new AnnotationNode("Lorg/spongepowered/asm/mixin/Overwrite;")));
        n.methods.add(m);
        Mixin1201.Stats st = run(n, "1.16.5");
        assertEquals(0, st.repair.dropped, st.repair.notes.toString());
        assertTrue(n.methods.stream().anyMatch(x -> x.name.equals("isCurrentlyGlowing") && x.desc.equals("()Z")));
    }

    /** A call target: the owner is a subclass of the class the row names. */
    @Test
    void aCallTargetFollowsTheRename() {
        ClassNode n = mixin("net/minecraft/client/Minecraft");
        AnnotationNode a = inject(n, "(L" + ENTITY + ";" + CIR + ")V", "shouldEntityAppearGlowing(L" + ENTITY + ";)Z",
                "value", "INVOKE", "target", "L" + ENTITY + ";isGlowing()Z");
        Mixin1201.Stats st = run(n, "1.16.5");
        assertEquals(0, st.repair.dropped + st.repair.atDropped, st.repair.notes.toString());
        AnnotationNode at = (AnnotationNode) ((List<?>) a.values.get(3)).get(0);
        assertEquals("L" + ENTITY + ";isCurrentlyGlowing()Z", at.values.get(3));
    }
}
