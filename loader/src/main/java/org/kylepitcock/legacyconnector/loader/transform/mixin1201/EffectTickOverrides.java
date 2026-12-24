package org.kylepitcock.legacyconnector.loader.transform.mixin1201;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * 1.20.1 ticked poison, wither, regeneration, hunger, saturation and instant health/damage inside {@code MobEffect.applyEffectTick}; a legacy mod's
 * injection there saw (and could cancel) those ticks. 1.21.1 moved each into an override that does not call the base, so the injection never runs for
 * them. For a legacy mixin of the base method, this makes an {@link InjectorCopy} that holds only its {@code applyEffectTick} injectors and what they
 * reach, targeting the six overriding classes: the handlers land in each override at the same point (head before the effect's action, tail after it, a
 * cancel skips the action and keeps the effect through the row's {@code voidCancel} helper). The base method and every other mod's injection into it stay
 * as they are, so native 1.21.1 mods' handlers never see these effects' ticks, as in 1.21.1. Bad omen overrode the method in 1.20.1 too; absorption and
 * raid omen never ticked through it: not targeted.
 * <p>
 * Shadows of {@code MobEffect} members become plain references ({@link ShadowsToSuper}: the overrides extend {@code MobEffect}). A handler that reaches an
 * accessor, invoker, overwrite, super call or a field of the mixin itself gets no copy and keeps running for the base method only; the note says so.
 */
public final class EffectTickOverrides {
    public static final String BASE = "net/minecraft/world/effect/MobEffect";
    public static final String METHOD = "applyEffectTick";
    public static final List<String> OVERRIDES = List.of(
            "net/minecraft/world/effect/PoisonMobEffect",
            "net/minecraft/world/effect/WitherMobEffect",
            "net/minecraft/world/effect/RegenerationMobEffect",
            "net/minecraft/world/effect/HungerMobEffect",
            "net/minecraft/world/effect/SaturationMobEffect",
            "net/minecraft/world/effect/HealOrHarmMobEffect");
    /** The copy's name: the original's, with this suffix (same package, so the mixin config names it). */
    public static final String SUFFIX = "$LegacyEffectTick";

    private EffectTickOverrides() {
    }

    /**
     * The copy of {@code node} for the overriding effects, or null (not a mixin of the base method, or its handlers need the mixin class itself: noted).
     * {@code supers}: direct supertypes of a class, for the shadows.
     */
    public static ClassNode copy(ClassNode node, Function<String, List<String>> supers, List<String> notes) {
        if (!InjectorCopy.targets(node).equals(List.of(BASE)) || !hasTickInjector(node)) return null;
        InjectorCopy.Result r = InjectorCopy.copy(node, node.name + SUFFIX, (m, a) -> tickSelectors(a), OVERRIDES);
        String refused = r.refused();
        if (refused == null) refused = ShadowsToSuper.rewrite(r.copy(), BASE, supers);
        if (refused != null) {
            if (notes != null) notes.add("Mixin " + node.name + ": its MobEffect.applyEffectTick handler " + refused + ", which a copy for the six effects 1.21.1 ticks"
                    + " in their own overrides cannot take; it runs for the base method only");
            return null;
        }
        ClassNode copy = r.copy();
        for (MethodNode m : copy.methods) {
            for (List<AnnotationNode> list : java.util.Arrays.asList(m.visibleAnnotations, m.invisibleAnnotations)) {
                if (list == null) continue;
                for (AnnotationNode a : list) {
                    if (!InjectorCopy.isInjector(a)) continue;
                    // each override has its own body: a point the base method had may be missing in some of them
                    InjectorCopy.remove(a, "expect");
                    InjectorCopy.remove(a, "allow");
                    InjectorCopy.set(a, "require", 0);
                }
            }
        }
        if (notes != null) notes.add("Mixin " + node.name + ": its MobEffect.applyEffectTick injector(s) also run in the six effects 1.21.1 ticks in their own"
                + " overrides (poison, wither, regeneration, hunger, saturation, instant health/damage), through the copy " + copy.name);
        return copy;
    }

    private static boolean hasTickInjector(ClassNode node) {
        for (MethodNode m : node.methods) {
            for (List<AnnotationNode> list : java.util.Arrays.asList(m.visibleAnnotations, m.invisibleAnnotations)) {
                if (list == null) continue;
                for (AnnotationNode a : list) if (InjectorCopy.isInjector(a) && !tickSelectors(a).isEmpty()) return true;
            }
        }
        return false;
    }

    /** The injector's selectors of {@code applyEffectTick}, without an owner (the copy's targets are the subclasses). */
    private static List<String> tickSelectors(AnnotationNode a) {
        List<String> out = new ArrayList<>();
        for (String s : InjectorCopy.selectors(a)) {
            if (s.startsWith("L") && s.indexOf(';') > 0) {
                if (!s.substring(1, s.indexOf(';')).equals(BASE)) continue;
                s = s.substring(s.indexOf(';') + 1);
            }
            int paren = s.indexOf('(');
            if ((paren < 0 ? s : s.substring(0, paren)).equals(METHOD)) out.add(s);
        }
        return out;
    }
}
