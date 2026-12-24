package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.kylepitcock.legacyconnector.loader.transform.mixin1201.EffectTickOverrides;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * Legacy handlers of 1.20.1's {@code MobEffect.applyEffectTick} reach the six effects 1.21.1 ticks in their own overrides through a copy of the mixin,
 * and nothing else: the base method and other mods' handlers on it are untouched.
 */
class EffectTickOverridesTest implements Opcodes {
    private static final String CI = "Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;";
    private static final String CIR = "Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfoReturnable;";
    private static final java.util.function.Function<String, List<String>> NO_SUPERS = s -> List.of();
    private static final String TICK = "(Lnet/minecraft/world/entity/LivingEntity;I" + CI + ")V";

    private static ClassNode mixin(String name) {
        ClassNode n = new ClassNode();
        n.version = V17;
        n.access = ACC_PUBLIC;
        n.name = name;
        n.superName = "java/lang/Object";
        AnnotationNode a = new AnnotationNode("Lorg/spongepowered/asm/mixin/Mixin;");
        a.values = new ArrayList<>(List.of("value", new ArrayList<Object>(List.of(Type.getObjectType(EffectTickOverrides.BASE)))));
        n.invisibleAnnotations = new ArrayList<>(List.of(a));
        return n;
    }

    private static MethodNode method(ClassNode n, String name, String desc) {
        MethodNode m = new MethodNode(ACC_PRIVATE, name, desc, null, null);
        int slot = 1;
        for (Type t : Type.getArgumentTypes(desc)) {
            m.instructions.add(new VarInsnNode(t.getOpcode(ILOAD), slot));
            m.instructions.add(new InsnNode(t.getSize() == 2 ? POP2 : POP));
            slot += t.getSize();
        }
        m.instructions.add(new InsnNode(RETURN));
        m.maxLocals = slot;
        m.maxStack = 2;
        n.methods.add(m);
        return m;
    }

    private static void inject(MethodNode m, String selector, String at, boolean cancellable) {
        AnnotationNode a = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/Inject;");
        AnnotationNode point = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/At;");
        point.values = new ArrayList<>(List.of("value", at));
        a.values = new ArrayList<>(List.of("method", new ArrayList<Object>(List.of(selector)), "at", new ArrayList<Object>(List.of(point))));
        if (cancellable) {
            a.values.add("cancellable");
            a.values.add(true);
        }
        if (m.invisibleAnnotations == null) m.invisibleAnnotations = new ArrayList<>();
        m.invisibleAnnotations.add(a);
    }

    private static Object value(AnnotationNode a, String key) {
        for (int i = 0; a.values != null && i + 1 < a.values.size(); i += 2) if (key.equals(a.values.get(i))) return a.values.get(i + 1);
        return null;
    }

    private static AnnotationNode annotation(List<AnnotationNode> list, String desc) {
        if (list != null) for (AnnotationNode a : list) if (a.desc.equals(desc)) return a;
        return null;
    }

    /** A legacy mixin of the base method, translated as the jar's mixins are (the voidCancel row re-signs the handler). */
    private static ClassNode translated(ClassNode n) {
        Mixin1201.Stats st = new Mixin1201.Stats();
        Mixin1201.apply(n, Map.of(), new Mc1201Hierarchy(), Mc1201Tables.get(), st);
        assertEquals(0, st.repair.dropped);
        return n;
    }

    @Test
    void legacyHandlerOnTheBaseReachesTheOverridesAtTheSamePoints() {
        ClassNode n = mixin("m/TickMixin");
        MethodNode head = method(n, "onHead", TICK);
        inject(head, "applyEffectTick", "HEAD", true);
        MethodNode tail = method(n, "onTail", TICK);
        inject(tail, "applyEffectTick", "TAIL", false);
        MethodNode other = method(n, "onOther", "(" + CI + ")V");
        inject(other, "getDisplayName", "HEAD", false);
        translated(n);
        List<String> notes = new ArrayList<>();
        ClassNode copy = EffectTickOverrides.copy(n, NO_SUPERS, notes);
        assertNotNull(copy);
        assertEquals("m/TickMixin" + EffectTickOverrides.SUFFIX, copy.name);
        List<?> targets = (List<?>) value(annotation(copy.invisibleAnnotations, "Lorg/spongepowered/asm/mixin/Mixin;"), "value");
        assertEquals(EffectTickOverrides.OVERRIDES, targets.stream().map(t -> ((Type) t).getInternalName()).toList());
        assertFalse(targets.contains(Type.getObjectType(EffectTickOverrides.BASE)), "the copy never targets the base method");
        // the tick injectors keep their points; the unrelated one is not copied
        List<String> points = new ArrayList<>();
        for (MethodNode m : copy.methods) {
            AnnotationNode a = annotation(m.invisibleAnnotations, "Lorg/spongepowered/asm/mixin/injection/Inject;");
            if (a == null) continue;
            // the translated selector names the 1.21.1 descriptor, which each override declares as well
            assertEquals(List.of("applyEffectTick(Lnet/minecraft/world/entity/LivingEntity;I)Z"), value(a, "method"));
            points.add((String) value((AnnotationNode) ((List<?>) value(a, "at")).get(0), "value"));
        }
        assertEquals(Set.of("HEAD", "TAIL"), Set.copyOf(points));
        assertNull(copy.methods.stream().filter(m -> m.name.equals("onOther")).findFirst().orElse(null));
        // the original keeps its own target: the base method
        List<?> own = (List<?>) value(annotation(n.invisibleAnnotations, "Lorg/spongepowered/asm/mixin/Mixin;"), "value");
        assertEquals(List.of(Type.getObjectType(EffectTickOverrides.BASE)), own);
        assertEquals(1, notes.size());
    }

    @Test
    void cancelSkipsTheEffectsActionAndKeepsTheEffect() {
        ClassNode n = mixin("m/CancelMixin");
        inject(method(n, "onTick", TICK), "applyEffectTick", "HEAD", true);
        ClassNode copy = EffectTickOverrides.copy(translated(n), NO_SUPERS, null);
        assertNotNull(copy);
        MethodNode wrapper = copy.methods.stream().filter(m -> m.desc.equals("(Lnet/minecraft/world/entity/LivingEntity;I" + CIR + ")V")).findFirst().orElse(null);
        assertNotNull(wrapper, "the injector in the copy takes the override's CallbackInfoReturnable");
        AnnotationNode a = annotation(wrapper.invisibleAnnotations, "Lorg/spongepowered/asm/mixin/injection/Inject;");
        assertEquals(Boolean.TRUE, value(a, "cancellable"), "a cancel returns from the override before its action");
        List<String> calls = new ArrayList<>();
        for (AbstractInsnNode in : wrapper.instructions) {
            if (in instanceof MethodInsnNode mi) {
                calls.add(mi.name);
                if (mi.name.equals("onTick")) assertEquals(copy.name, mi.owner, "the handler is called on the copy");
            }
        }
        assertEquals(List.of("onTick", "keepEffect"), calls, "after a cancel the override answers true: the effect stays");
        assertTrue(copy.methods.stream().anyMatch(m -> m.name.equals("onTick")));
    }

    @Test
    void onlyLegacyMixinsOfTheBaseMethodAreCopied() {
        // a mixin of another class, or with no tick injector, gets no copy: what is not a translated legacy mixin of the base never reaches the overrides
        ClassNode other = mixin("m/OtherMixin");
        ((List<Object>) value(other.invisibleAnnotations.get(0), "value")).set(0, Type.getObjectType("net/minecraft/world/effect/PoisonMobEffect"));
        inject(method(other, "onTick", "(Lnet/minecraft/world/entity/LivingEntity;I" + CIR + ")V"), "applyEffectTick", "HEAD", false);
        assertNull(EffectTickOverrides.copy(other, NO_SUPERS, null));
        ClassNode noTick = mixin("m/NameMixin");
        inject(method(noTick, "onName", "(" + CI + ")V"), "getDisplayName", "HEAD", false);
        assertNull(EffectTickOverrides.copy(noTick, NO_SUPERS, null));
    }

    @Test
    void handlerThatNeedsTheBaseClassStaysOnTheBase() {
        // a field of the mixin would not be shared with a copy: no copy, a note says why
        ClassNode n = mixin("m/FieldMixin");
        MethodNode h = method(n, "onTick", TICK);
        h.instructions.insert(new InsnNode(POP));
        h.instructions.insert(new FieldInsnNode(GETSTATIC, "m/FieldMixin", "count", "I"));
        inject(h, "applyEffectTick", "HEAD", false);
        List<String> notes = new ArrayList<>();
        assertNull(EffectTickOverrides.copy(translated(n), NO_SUPERS, notes));
        assertEquals(1, notes.size());
        assertTrue(notes.get(0).contains("base method only"));
    }

    @Test
    void shadowOfAMobEffectMemberBecomesAPlainCallInTheCopy() {
        // the overrides extend MobEffect: a shadow of its public getCategory() is called on MobEffect itself, the shadow leaves the copy
        ClassNode n = mixin("m/ShadowMixin");
        MethodNode shadow = new MethodNode(ACC_PUBLIC | ACC_ABSTRACT, "getCategory", "()Lnet/minecraft/world/effect/MobEffectCategory;", null, null);
        shadow.invisibleAnnotations = new ArrayList<>(List.of(new AnnotationNode("Lorg/spongepowered/asm/mixin/Shadow;")));
        n.methods.add(shadow);
        MethodNode h = method(n, "onTick", TICK);
        h.instructions.insert(new InsnNode(POP));
        h.instructions.insert(new MethodInsnNode(INVOKEVIRTUAL, "m/ShadowMixin", "getCategory", "()Lnet/minecraft/world/effect/MobEffectCategory;", false));
        h.instructions.insert(new VarInsnNode(ALOAD, 0));
        inject(h, "applyEffectTick", "HEAD", false);
        ClassNode copy = EffectTickOverrides.copy(translated(n), NO_SUPERS, null);
        assertNotNull(copy);
        assertTrue(copy.methods.stream().noneMatch(m -> m.name.equals("getCategory")), "the shadow is not in the copy");
        MethodInsnNode call = null;
        for (MethodNode m : copy.methods) for (AbstractInsnNode in : m.instructions) if (in instanceof MethodInsnNode c && c.name.equals("getCategory")) call = c;
        assertNotNull(call);
        assertEquals(EffectTickOverrides.BASE, call.owner);
    }

    @Test
    void configListsTheCopyBesideItsOriginal() {
        String json = "{\"package\":\"m\",\"mixins\":[\"TickMixin\",\"Other\"]}";
        String out = Mixin1201.config(json, Set.of(), Map.of("m/TickMixin", List.of("m/TickMixin" + EffectTickOverrides.SUFFIX)), null);
        assertEquals(List.of("TickMixin", "TickMixin" + EffectTickOverrides.SUFFIX, "Other"),
                JsonParser.parseString(out).getAsJsonObject().getAsJsonArray("mixins").asList().stream().map(e -> e.getAsString()).toList());
    }
}
