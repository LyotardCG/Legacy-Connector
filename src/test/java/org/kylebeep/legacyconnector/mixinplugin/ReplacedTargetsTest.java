package org.kylebeep.legacyconnector.mixinplugin;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

/** Numbers for the mixins of a class in which a mod replaces a method the layer hooks. */
class ReplacedTargetsTest {
    private static final String INJECT = "Lorg/spongepowered/asm/mixin/injection/Inject;", OVERWRITE = "Lorg/spongepowered/asm/mixin/Overwrite;";

    @Test
    void aLayersHookStandsAboveTheOverwriteOfItsMethod() {
        ReplacedTargets.Plan plan = plan(layer(100, hook("absorb(I)F")), mod(999, method(OVERWRITE, "absorb", "(I)F")));
        assertEquals(Map.of(0, 1000), plan.priorities());
        assertEquals(1, plan.optional().size());
        assertEquals(1, plan.notes().size());
    }

    @Test
    void theSamePriorityIsNotEnoughAndAMergedMethodReplacesToo() {
        assertEquals(Map.of(1, 1001), plan(mod(1000, method(null, "absorb", "(I)F")), layer(1000, hook("absorb"))).priorities());
    }

    @Test
    void aHigherHookKeepsItsNumberButIsNoLongerRequired() {
        ReplacedTargets.Plan plan = plan(mod(999, method(OVERWRITE, "absorb", "(I)F")), layer(1100, hook("Lgame/Living;absorb(I)F")));
        assertTrue(plan.priorities().isEmpty());
        assertEquals(1, plan.optional().size());
    }

    /** A mod's handler may bear the name of the hooked method and name its target by {@code @Desc}; a method of another shape is only added. */
    @Test
    void aHandlerOfTheSameNameReplacesNothing() {
        MethodNode handler = method(INJECT, "absorb", "(Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;)V");
        handler.visibleAnnotations.get(0).values = List.of("target", List.of(new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/Desc;")));
        for (MethodNode m : List.of(handler, method(null, "absorb", "(J)F"))) {
            ReplacedTargets.Plan plan = plan(mod(999, m), layer(1100, hook("absorb")));
            assertTrue(plan.priorities().isEmpty());
            assertTrue(plan.optional().isEmpty());
        }
    }

    @Test
    void aHigherHookThatMayMissIsLeftAlone() {
        MethodNode m = hook("absorb");
        m.visibleAnnotations.get(0).values.addAll(List.of("require", 0));
        ReplacedTargets.Plan plan = plan(mod(999, method(OVERWRITE, "absorb", "(I)F")), layer(1100, m));
        assertTrue(plan.optional().isEmpty());
        assertTrue(plan.notes().isEmpty());
    }

    /** The layer puts a method back and hooks another, which a mod overwrites; a second mod hooks the method put back and a third overwrites that. */
    @Test
    void modsOnAMethodTheLayerAddsStayAboveIt() {
        ReplacedTargets.Plan plan = plan(layer(100, hook("absorb"), method(null, "oldArmor", "()V")), mod(999, method(OVERWRITE, "absorb", "(I)F")),
                mod(1000, hook("oldArmor")), mod(1000, method(null, "oldArmor", "()V")));
        assertEquals(1000, plan.priorities().get(0));
        assertEquals(1001, plan.priorities().get(3));
        assertTrue(plan.priorities().getOrDefault(2, 1000) >= 1000);
    }

    @Test
    void whatDoesNotMeetIsLeftAlone() {
        for (ReplacedTargets.Plan plan : List.of(plan(layer(100, hook("absorb(J)F")), mod(999, method(OVERWRITE, "absorb", "(I)F"))),
                plan(layer(100, hook("absorb")), mod(999, hook("absorb"))),
                plan(mod(100, hook("absorb")), mod(999, method(OVERWRITE, "absorb", "(I)F"))),
                plan(layer(100, hook("absorb")), mod(999, method("Lorg/spongepowered/asm/mixin/Shadow;", "absorb", "(I)F"))))) {
            assertTrue(plan.priorities().isEmpty());
            assertTrue(plan.optional().isEmpty());
        }
    }

    @Test
    void aHookAtTheHeadOrAReturnFitsAnyBody() {
        MethodNode m = hook("absorb");
        AnnotationNode at = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/At;");
        at.values = List.of("value", "RETURN");
        m.visibleAnnotations.get(0).values.addAll(List.of("at", List.of(at)));
        ReplacedTargets.Plan plan = plan(layer(100, m), mod(999, method(OVERWRITE, "absorb", "(I)F")));
        assertTrue(plan.priorities().isEmpty());
        assertTrue(plan.optional().isEmpty());
    }

    /** A mod that overwrites the hooked method and hooks the layer's own one: no numbers can hold, nothing is changed. */
    @Test
    void mixinsThatHookEachOtherKeepTheirNumbers() {
        ReplacedTargets.Plan plan = plan(layer(100, hook("absorb"), method(null, "oldArmor", "()V")), mod(999, method(OVERWRITE, "absorb", "(I)F"), hook("oldArmor")));
        assertTrue(plan.priorities().isEmpty());
        assertFalse(plan.notes().isEmpty());
    }

    /** Mixin keeps the first of two redirects of a call unless the second's number is higher: a mod's redirect that won goes on winning. */
    @Test
    void theRedirectThatWonStillWins() {
        MethodNode ours = hook("other()V"), theirs = hook("other");
        ours.visibleAnnotations.get(0).desc = theirs.visibleAnnotations.get(0).desc = "Lorg/spongepowered/asm/mixin/injection/Redirect;";
        ReplacedTargets.Plan plan = plan(layer(100, hook("absorb"), ours), mod(999, method(OVERWRITE, "absorb", "(I)F")), mod(1000, theirs));
        assertEquals(Map.of(0, 1000, 2, 1001), plan.priorities());
    }

    /** A Mixin whose own classes have other fields: one line in the log, no exception, and nothing is tried again. */
    @Test
    void anotherMixinSwitchesItOff() {
        Object info = java.lang.reflect.Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[] {IMixinInfo.class}, (proxy, m, args) -> null);
        List<Object> mixins = List.of(info, info);
        ReplacedTargets targets = new ReplacedTargets();
        PrintStream out = System.out;
        ByteArrayOutputStream log = new ByteArrayOutputStream();
        System.setOut(new PrintStream(log, true, StandardCharsets.UTF_8));
        try {
            for (int i = 0; i < 3; i++) {
                targets.prepare(new ClassNode(), mixins);
                assertFalse(targets.restore());
            }
        } finally {
            System.setOut(out);
        }
        String text = log.toString(StandardCharsets.UTF_8);
        assertEquals(1, text.lines().count(), text);
        assertTrue(text.contains("NoSuchFieldException"), text);
    }

    @Test
    void selectors() {
        assertTrue(ReplacedTargets.matches("absorb*", "absorb(I)F"));
        assertTrue(ReplacedTargets.matches("absorb (I)F", "absorb(I)F"));
        assertFalse(ReplacedTargets.matches("absorbed", "absorb(I)F"));
    }

    private static ReplacedTargets.Plan plan(ReplacedTargets.Entry... mixins) {
        return ReplacedTargets.plan(List.of(mixins), Set.of("absorb(I)F"));
    }

    private static ReplacedTargets.Entry layer(int priority, MethodNode... methods) {
        return entry("layer.Mixin", true, priority, methods);
    }

    private static ReplacedTargets.Entry mod(int priority, MethodNode... methods) {
        return entry("mod.Mixin", false, priority, methods);
    }

    private static ReplacedTargets.Entry entry(String name, boolean layer, int priority, MethodNode... methods) {
        ClassNode c = new ClassNode();
        c.name = name.replace('.', '/');
        c.methods.addAll(List.of(methods));
        return new ReplacedTargets.Entry(name, layer, priority, c);
    }

    private static MethodNode method(String annotation, String name, String desc) {
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC, name, desc, null, null);
        if (annotation != null) m.visitAnnotation(annotation, true);
        return m;
    }

    private static MethodNode hook(String selector) {
        MethodNode m = new MethodNode(Opcodes.ACC_PRIVATE, "handler", "()V", null, null);
        AnnotationNode a = new AnnotationNode(INJECT);
        a.values = new java.util.ArrayList<>(List.of("method", List.of(selector)));
        m.visibleAnnotations = List.of(a);
        return m;
    }
}
