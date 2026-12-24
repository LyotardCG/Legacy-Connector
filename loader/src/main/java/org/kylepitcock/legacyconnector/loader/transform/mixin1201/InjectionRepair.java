package org.kylepitcock.legacyconnector.loader.transform.mixin1201;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.objectweb.asm.Handle;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.VarInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * Proves every injector of a mixin class against the 1.21.1 classes and repairs or removes the ones that cannot apply.
 *
 * <p>For each {@code method} selector (and each {@code @At(target)}) of an {@code @Inject}, {@code @Redirect}, {@code @ModifyArg(s)}, {@code @ModifyVariable},
 * {@code @ModifyConstant} or MixinExtras injector, the target is looked up in the {@link HostIndex}:
 * <ul>
 *   <li><b>exact</b>: the method exists as written, or (name only) the handler's captured parameters are a prefix of one overload: untouched;</li>
 *   <li><b>signature changed</b>: the name exists but not with that signature. When the old parameters reappear in order among the new ones, in one way only
 *       and with the return type unchanged (parameters were added), the selector gets the new descriptor and the {@code @Inject} handler gets the added
 *       parameters (ignored), see {@link HandlerResigner}. Anything else (removed, reordered or retyped parameters) cannot be repaired;</li>
 *   <li><b>gone</b>: the member (or its class) does not exist in 1.21.1, proven by a complete chain of indexed classes.</li>
 * </ul>
 * A gone or unrepairable selector is removed from its annotation, an annotation without selectors is removed from its handler and a handler without
 * injectors is removed from the class, each with one line in the report; the rest of the mixin and of the mod stays.
 *
 * <p>Portions adapted from Retromod (https://github.com/Bownlux/Retromod), MIT License, Copyright (c) 2026 Bownlux
 * ({@code AutomaticMixinTranslator}: unique same-name target, ordered-subsequence parameter addition, handler layout checks, coupled selector and handler repair).
 */
public final class InjectionRepair {
    private static final String INJECT = "Lorg/spongepowered/asm/mixin/injection/Inject;";
    private static final String REDIRECT = "Lorg/spongepowered/asm/mixin/injection/Redirect;";
    private static final String MODIFY_VARIABLE = "Lorg/spongepowered/asm/mixin/injection/ModifyVariable;";
    private static final String MODIFY_RETURN = "Lcom/llamalad7/mixinextras/injector/ModifyReturnValue;";
    private static final String AT = "Lorg/spongepowered/asm/mixin/injection/At;";
    /** Injectors whose handler does not mirror the parameters of the call an {@code @At(target)} names: the target descriptor can change alone. */
    private static final Set<String> AT_SELECTOR_ONLY = Set.of(INJECT, "Lcom/llamalad7/mixinextras/injector/ModifyReturnValue;",
            "Lcom/llamalad7/mixinextras/injector/ModifyExpressionValue;", MODIFY_VARIABLE);
    /**
     * Injectors that may follow a call to a layer stand-in's static copy of it ({@code T} rows of {@link TargetRemap#standInCall}): they see the
     * arguments or the result, not the receiver (a {@code @Redirect} or {@code @WrapOperation} handler takes the receiver and cannot).
     */
    private static final Set<String> STAND_IN_CALL_OK = Set.of(INJECT, "Lorg/spongepowered/asm/mixin/injection/ModifyArg;",
            "Lorg/spongepowered/asm/mixin/injection/ModifyArgs;", "Lcom/llamalad7/mixinextras/injector/ModifyExpressionValue;");
    private static final Set<String> INJECTORS = Set.of(INJECT, REDIRECT, "Lorg/spongepowered/asm/mixin/injection/ModifyArg;", "Lorg/spongepowered/asm/mixin/injection/ModifyArgs;",
            MODIFY_VARIABLE, "Lorg/spongepowered/asm/mixin/injection/ModifyConstant;", "Lcom/llamalad7/mixinextras/injector/ModifyReturnValue;",
            "Lcom/llamalad7/mixinextras/injector/ModifyExpressionValue;", "Lcom/llamalad7/mixinextras/injector/ModifyReceiver;",
            "Lcom/llamalad7/mixinextras/injector/WrapWithCondition;", "Lcom/llamalad7/mixinextras/injector/v2/WrapWithCondition;",
            "Lcom/llamalad7/mixinextras/injector/wrapmethod/WrapMethod;", "Lcom/llamalad7/mixinextras/injector/wrapoperation/WrapOperation;");
    private static final Pattern SELECTOR = Pattern.compile("^(L[^;]+;)?([A-Za-z0-9_$<>]+)(\\(.*)?$");
    private static final Pattern AT_TARGET = Pattern.compile("^L([^;]+);([A-Za-z0-9_$<>]+)(\\(.*|:.*)?$");

    /** What the proof found, summed over the mod. */
    public static final class Counts {
        public int exact;
        public int repaired;
        public int dropped;
        public int unproven;
        public int atExact;
        public int atRepaired;
        public int atDropped;
        /** Handlers that got parameters inserted (their class needs its frames recomputed). */
        public int handlersChanged;
        /** One line per repaired or dropped injection, for the compatibility report. */
        public final List<String> notes = new ArrayList<>();
        /** One entry per dropped injection or injection point: {@code kind TAB owner.name+descriptor TAB reason} (kind: method, at), for the census tool. */
        public final List<String> droppedTargets = new ArrayList<>();

        public String summary() {
            return exact + " injection selector(s) exact in 1.21.1, " + repaired + " re-signed for added parameters, " + dropped + " dropped (target gone or not repairable), "
                    + unproven + " not provable (kept); @At targets: " + atExact + " exact, " + atRepaired + " repaired, " + atDropped + " dropped";
        }
    }

    private enum Kind { EXACT, REPAIR, DEAD, KEEP, REMAP }

    private record Outcome(Kind kind, String selector, List<ParamAlignment.Insert> inserts, String reason, TargetRemap.Entry entry, String target) {
        Outcome(Kind kind, String selector, List<ParamAlignment.Insert> inserts, String reason) {
            this(kind, selector, inserts, reason, null, null);
        }

        /** The same outcome, remembering the 1.20.1 member ({@code owner.name+descriptor}) it concerns (census of dropped targets). */
        Outcome at(String member) {
            return new Outcome(kind, selector, inserts, reason, entry, member);
        }

        static Outcome remap(String selector, TargetRemap.Entry entry) {
            return new Outcome(Kind.REMAP, selector, List.of(), null, entry, null);
        }

        static final Outcome EXACT = new Outcome(Kind.EXACT, null, List.of(), null);
        static final Outcome KEEP = new Outcome(Kind.KEEP, null, List.of(), null);

        static Outcome dead(String why) {
            return new Outcome(Kind.DEAD, null, List.of(), why);
        }

        /** Kept, but proven to apply nowhere unless another mixin supplies the target (the reason goes to the report). */
        static Outcome silent(String why) {
            return new Outcome(Kind.KEEP, null, List.of(), why);
        }

        static Outcome repair(String selector, List<ParamAlignment.Insert> inserts) {
            return new Outcome(Kind.REPAIR, selector, inserts, null);
        }
    }

    private InjectionRepair() {}

    public static boolean isInjector(String desc) {
        return INJECTORS.contains(desc);
    }

    /**
     * The 1.20.1 descriptors the refmap gives for the {@code method} selectors of this class, by annotation (read before the annotation strings are rewritten).
     *
     * @param refmap annotation string to old descriptor (from {@link Refmaps}); may be null
     * @param mapDesc moves class names of a descriptor to their 1.21.1 names
     */
    public static Map<AnnotationNode, List<String>> refmapHints(ClassNode node, Map<String, String> refmap, java.util.function.UnaryOperator<String> mapDesc) {
        Map<AnnotationNode, List<String>> out = new IdentityHashMap<>();
        if (refmap == null || refmap.isEmpty()) return out;
        for (MethodNode m : node.methods) {
            for (AnnotationNode a : injectorAnnotations(m)) {
                List<Object> methods = stringList(a, "method");
                if (methods == null) continue;
                List<String> hints = new ArrayList<>();
                for (Object o : methods) {
                    String h = o instanceof String s ? refmap.get(s) : null;
                    hints.add(h == null ? null : mapDesc.apply(h));
                }
                out.put(a, hints);
            }
        }
        return out;
    }

    /**
     * Proves and repairs the injectors of {@code node}. {@code targets} are the (already renamed) mixin target classes. Returns true when something changed.
     */
    public static boolean run(ClassNode node, List<String> targets, HostIndex idx, Map<AnnotationNode, List<String>> hints, Counts counts) {
        List<String> hosts = new ArrayList<>();
        for (String t : targets) if (idx.hasClass(t)) hosts.add(t);
        if (hosts.isEmpty()) return standInSelectors(node, targets, hints, counts) | standInCalls(node, targets, counts) | libraryCallShapes(node, counts);
        boolean changed = false;
        for (MethodNode handler : new ArrayList<>(node.methods)) {
            List<AnnotationNode> injectors = injectorAnnotations(handler);
            if (injectors.isEmpty()) continue;
            if (headCaptures(node, handler, injectors, hosts, idx, hints, counts)) {
                changed = true;
                injectors = injectorAnnotations(handler);
                if (injectors.isEmpty()) continue;
            }
            changed |= repairHandler(node, handler, injectors, hosts, idx, hints, counts);
        }
        return changed;
    }

    /**
     * A mixin into a class the host index does not hold (a library the pack runs as its NeoForge 1.21.1 build: TerraBlender's {@code TerraBlenderConfig}):
     * nothing about the target method is proven, but a {@code W} row names the exact old call and the new one, whichever class makes it, so a wrapped or
     * redirected call of the old shape still gets the wrapper of the new shape ({@link #callShape}). Only rows over a library's own API: the class may
     * also be another hosted mod's, whose Minecraft calls the layer rewrites its own way.
     */
    private static boolean libraryCallShapes(ClassNode node, Counts counts) {
        boolean changed = false;
        for (MethodNode handler : new ArrayList<>(node.methods)) {
            for (AnnotationNode injector : injectorAnnotations(handler)) {
                String owner = atTargetOwner(injector);
                if (owner == null || owner.startsWith("net/minecraft/") || owner.startsWith("com/mojang/") || owner.startsWith("net/neoforged/")
                        || owner.startsWith("net/minecraftforge/")) continue;
                changed |= callShape(node, handler, injector, node.name + "." + handler.name + simple(handler.desc), counts);
            }
        }
        return changed;
    }

    /** The owner class of an injector's single {@code @At(target)} call, or null. */
    private static String atTargetOwner(AnnotationNode injector) {
        if (injector.values == null) return null;
        for (int i = 0; i + 1 < injector.values.size(); i += 2) {
            if (!"at".equals(injector.values.get(i))) continue;
            Object v = injector.values.get(i + 1);
            AnnotationNode at = v instanceof AnnotationNode a ? a : v instanceof List<?> l && l.size() == 1 && l.get(0) instanceof AnnotationNode a ? a : null;
            String target = at == null ? null : string(at, "target");
            Matcher m = target == null ? null : AT_TARGET.matcher(target);
            return m != null && m.matches() ? m.group(1) : null;
        }
        return null;
    }

    /**
     * A mixin whose targets are only the layer's stand-ins of removed classes (1.19.2 {@code LootTables} is {@code LegacyLootData}): a stand-in keeps the
     * old methods beside the new ones under one name (1.19.2's {@code apply(json, resources, profiler)} and 1.20.1's {@code apply(collected)}), so a
     * name-only {@code @Inject} takes Mixin's first overload and fails "Invalid descriptor". The refmap's descriptor, when the arguments the handler
     * captures before its callback are exactly its parameters, is the overload meant: the selector takes it. (The stand-in is outside the 1.21.1 index,
     * so the descriptor is not proven: a translated injector applies where it exists.)
     *
     * <p>A name-only {@code @Inject} into a constructor has no refmap descriptor (refmaps list obfuscated names only): Forge 36's
     * {@code ModFileResourcePack(ModFile)} is the layer's {@code PathPackResources}, which also has {@code (String, Path)} constructors. A callback
     * captures all target arguments or none, so the arguments it captures name the constructor meant; one that captures none fits every constructor.
     */
    private static boolean standInSelectors(ClassNode node, List<String> targets, Map<AnnotationNode, List<String>> hints, Counts counts) {
        boolean layer = false;
        for (String t : targets) layer |= t.startsWith("org/kylepitcock/legacyconnector/") || t.startsWith("legacyconnector/");
        if (!layer) return false;
        boolean changed = false;
        for (MethodNode handler : node.methods) {
            for (AnnotationNode a : injectorAnnotations(handler)) {
                if (!INJECT.equals(a.desc)) continue;
                List<Object> methods = stringList(a, "method");
                List<String> hs = hints.getOrDefault(a, List.of());
                if (methods == null) continue;
                List<Object> out = new ArrayList<>(methods);
                boolean pinned = false;
                for (int i = 0; i < methods.size(); i++) {
                    if ("<init>".equals(methods.get(i))) {
                        String captured = capturedVoidDesc(handler);
                        if (captured == null || captured.startsWith("()")) continue;
                        out.set(i, "<init>" + captured);
                        pinned = true;
                        counts.notes.add("Mixin " + node.name + "." + handler.name + ": @Inject <init> pinned to the constructor it captures <init>" + captured);
                        continue;
                    }
                    String hint = i < hs.size() ? hs.get(i) : null;
                    if (!(methods.get(i) instanceof String sel) || hint == null || !SIMPLE_NAME.matcher(sel).matches()) continue;
                    if (overloadOfCallback(handler, List.of(hint)) == null) continue;
                    out.set(i, sel + hint);
                    pinned = true;
                    counts.notes.add("Mixin " + node.name + "." + handler.name + ": @Inject " + sel + " pinned to the stand-in's overload " + sel + hint);
                }
                if (!pinned) continue;
                for (int i = 0; i + 1 < a.values.size(); i += 2) if ("method".equals(a.values.get(i))) a.values.set(i + 1, out);
                changed = true;
            }
        }
        return changed;
    }

    private static final Pattern SIMPLE_NAME = Pattern.compile("[A-Za-z_$][A-Za-z0-9_$]*");

    /**
     * A mixin whose targets are only the layer's stand-ins of removed classes (1.16 {@code DataPackRegistries} is {@code ServerResources1165}): the
     * stand-in has the old shape, so nothing is proven against 1.21.1; only the calls a {@code T} row moves into it ({@link TargetRemap#standInCall})
     * are followed, by the injectors that may ({@link #STAND_IN_CALL_OK}).
     */
    private static boolean standInCalls(ClassNode node, List<String> targets, Counts counts) {
        boolean layer = false;
        for (String t : targets) layer |= t.startsWith("org/kylepitcock/legacyconnector/");
        if (!layer) return false;
        boolean changed = false;
        for (MethodNode handler : node.methods) {
            for (AnnotationNode injector : injectorAnnotations(handler)) {
                if (injector.values == null || !STAND_IN_CALL_OK.contains(injector.desc)) continue;
                for (int i = 0; i + 1 < injector.values.size(); i += 2) {
                    if (!"at".equals(injector.values.get(i))) continue;
                    Object v = injector.values.get(i + 1);
                    List<Object> ats = v instanceof AnnotationNode single ? List.of(single) : v instanceof List<?> l ? castList(l) : List.of();
                    for (Object o : ats) {
                        if (!(o instanceof AnnotationNode at) || !AT.equals(at.desc)) continue;
                        String kind = string(at, "value");
                        String target = string(at, "target");
                        if (target == null || !("INVOKE".equals(kind) || "INVOKE_ASSIGN".equals(kind))) continue;
                        Matcher m = AT_TARGET.matcher(target);
                        if (!m.matches() || m.group(3) == null || !m.group(3).startsWith("(")) continue;
                        String moved = TargetRemap.standInCall(m.group(1), m.group(2), m.group(3));
                        if (moved == null) continue;
                        setString(at, "target", moved);
                        counts.atRepaired++;
                        counts.notes.add("Mixin " + node.name + "." + handler.name + ": @At " + target + " follows the call to the stand-in: " + moved);
                        changed = true;
                    }
                }
            }
        }
        return changed;
    }

    private static boolean repairHandler(ClassNode node, MethodNode handler, List<AnnotationNode> injectors, List<String> hosts, HostIndex idx,
            Map<AnnotationNode, List<String>> hints, Counts counts) {
        String id = node.name + "." + handler.name + simple(handler.desc);
        boolean trimmed = scopedRetarget(handler, injectors, hosts, hints, id, counts);
        trimmed |= trimUnreadCaptures(handler, injectors, hosts, idx, id, counts);
        trimmed |= retypedOverload(handler, injectors, hosts, idx, id, counts);
        trimmed |= graphicsCaptures(handler, injectors, hosts, idx, id, counts);
        trimmed |= restoreLostLocals(handler, injectors, hosts, idx, id, counts);
        if (retypedLocal(node, handler, injectors, hosts, idx, id, counts)) return true;
        // pass 1: judge every selector and @At; the handler is re-signed once, so all repairs of it must agree on the inserted parameters
        record Item(AnnotationNode a, List<Object> methods, List<Outcome> outcomes) {}
        List<Item> items = new ArrayList<>();
        List<ParamAlignment.Insert> handlerInserts = null;
        boolean conflict = false;
        for (AnnotationNode a : injectors) {
            List<Object> methods = stringList(a, "method");
            if (methods == null) continue;
            List<String> hs = hints.getOrDefault(a, List.of());
            List<Outcome> outs = new ArrayList<>();
            for (int i = 0; i < methods.size(); i++) {
                Outcome o = methods.get(i) instanceof String s ? selectorOutcome(a, handler, s, i < hs.size() ? hs.get(i) : null, hosts, idx, MOVED_INTO_HOST.containsKey(a)) : Outcome.KEEP;
                outs.add(o);
                if (o.kind == Kind.REPAIR && !o.inserts.isEmpty()) {
                    if (handlerInserts == null) handlerInserts = o.inserts;
                    else if (!handlerInserts.equals(o.inserts)) conflict = true;
                }
            }
            items.add(new Item(a, methods, outs));
        }
        if (handlerInserts != null) {
            // a handler that also serves a selector that stays as it is cannot take the new parameters
            for (Item it : items) for (Outcome o : it.outcomes) if (o.kind == Kind.EXACT || o.kind == Kind.KEEP || o.kind == Kind.REPAIR && o.inserts.isEmpty()) conflict = true;
        }
        // a target that 1.21.1 made static (calculateState of the trip wire hook) needs a static handler: one that never reads the mixin instance
        // (local 0) becomes static; one that does cannot be served without faking an instance, so that injection is dropped
        // an M row's new target may be static where the old one was not (Screen.getTooltipFromItem(ItemStack) is the static
        // getTooltipFromItem(Minecraft, ItemStack)): the same rule, applied before the wrapper is built, as the wrapper takes the handler's modifier
        boolean makeStatic = false;
        boolean remapStatic = false;
        if ((handler.access & Opcodes.ACC_STATIC) == 0) {
            boolean usesThis = readsThis(handler);
            for (Item it : items) {
                for (int i = 0; i < it.outcomes.size(); i++) {
                    Outcome o = it.outcomes.get(i);
                    if (o.kind == Kind.DEAD) continue;
                    String sel = o.kind == Kind.REPAIR || o.kind == Kind.REMAP ? o.selector : it.methods.get(i) instanceof String s ? s : null;
                    if (sel == null || !staticTarget(sel, hosts, idx)) continue;
                    if (usesThis) it.outcomes.set(i, Outcome.dead("target " + sel + " is static in 1.21.1 and the handler " + handler.name + " reads the mixin instance"));
                    else {
                        makeStatic = true;
                        remapStatic |= o.kind == Kind.REMAP;
                    }
                }
            }
        }
        if (makeStatic && remapStatic) {
            makeStatic(handler);
            makeStatic = false;
            counts.handlersChanged++;
            counts.notes.add("Mixin " + id + ": handler made static, as its target is static in 1.21.1 (the handler never reads the mixin instance)");
        }
        boolean resign = handlerInserts != null && !conflict;
        if (resign && !HandlerResigner.canResign(handler, handlerInserts)) {
            resign = false;
            conflict = true;
        }
        boolean changed = false;
        List<AnnotationNode> dead = new ArrayList<>();
        Map<AnnotationNode, TargetRemap.Entry> remaps = new IdentityHashMap<>();
        for (Item it : items) {
            List<Object> kept = new ArrayList<>();
            for (int i = 0; i < it.methods.size(); i++) {
                Outcome o = it.outcomes.get(i);
                Object sel = it.methods.get(i);
                Outcome eff = o.kind == Kind.REPAIR && !o.inserts.isEmpty() && conflict
                        ? (hasLocalsCapture(it.a) ? Outcome.KEEP : Outcome.dead("signature changed and the handler " + handler.name + " cannot be re-signed (position-bound parameter annotations or conflicting repairs)")) : o;
                switch (eff.kind) {
                    case EXACT -> {
                        counts.exact++;
                        kept.add(sel);
                    }
                    case KEEP -> {
                        counts.unproven++;
                        kept.add(sel);
                        if (eff.reason != null) {
                            // a silent drop: Mixin finds no such method in the class and the mod's config asks for no injection count
                            counts.notes.add("Mixin " + id + ": injection into " + sel + " applies nowhere in 1.21.1: " + eff.reason);
                            counts.droppedTargets.add("silent\t" + (eff.target != null ? eff.target : sel) + "\t" + eff.reason + "\t" + it.a.desc.substring(it.a.desc.lastIndexOf('/') + 1));
                        }
                    }
                    case REPAIR -> {
                        counts.repaired++;
                        counts.notes.add("Mixin " + id + ": injection into " + sel + " re-signed for 1.21.1: " + (eff.inserts.isEmpty() ? "" : "parameter(s) " + describe(eff.inserts) + " inserted into the handler, ")
                                + "target is now " + eff.selector);
                        kept.add(eff.selector);
                        changed = true;
                    }
                    case REMAP -> {
                        counts.repaired++;
                        counts.notes.add("Mixin " + id + ": injection into " + sel + " moved to " + eff.selector + " through a wrapper handler (parameters of 1.21.1 rebuilt for the old handler)");
                        kept.add(eff.selector);
                        remaps.put(it.a, eff.entry);
                        changed = true;
                    }
                    case DEAD -> {
                        counts.dropped++;
                        counts.notes.add("Mixin " + id + ": injection into " + sel + " dropped: " + eff.reason);
                        counts.droppedTargets.add("method	" + (eff.target != null ? eff.target : String.valueOf(sel)) + "	" + eff.reason + "	" + it.a.desc.substring(it.a.desc.lastIndexOf('/') + 1));
                        changed = true;
                    }
                }
            }
            if (kept.isEmpty() && !it.methods.isEmpty()) {
                dead.add(it.a);
                continue;
            }
            if (kept.size() != it.methods.size() || changed) setList(it.a, "method", kept);
            // a wrapped or redirected call 1.21.1 makes on another receiver (W rows): a wrapper of the new call's shape takes the annotation
            if (!dead.contains(it.a) && callShape(node, handler, it.a, id, counts)) changed = true;
            // the injection points
            if (atProof(it.a, handler, id, idx, counts, hosts)) changed = true;
            if (isDeadByAt(it.a)) dead.add(it.a);
            TargetRemap.Entry re = remaps.get(it.a);
            if (re != null && !dead.contains(it.a) && (it.methods.size() != 1
                    || !TargetRemap.wrap(node, handler, it.a, re))) {
                // the selector moved but no wrapper fits the handler (parameters after the callback the row does not carry): say so, never drop silently
                String reason = "the handler " + handler.name + " cannot be wrapped for " + re.newDesc() + " (its parameters after the callback do not fit the change)";
                counts.repaired--;
                counts.dropped++;
                counts.notes.add("Mixin " + id + ": injection dropped: " + reason);
                counts.droppedTargets.add("method\t" + (kept.isEmpty() ? String.valueOf(it.methods.get(0)) : String.valueOf(kept.get(0))) + "\t" + reason + "\t" + it.a.desc.substring(it.a.desc.lastIndexOf('/') + 1));
                dead.add(it.a);
            }
            List<TargetRemap.Entry> extraHeads = EXTRA_HEADS.remove(it.a);
            if (extraHeads != null && re != null && !dead.contains(it.a)) wrapExtraHeads(node, handler, it.a, re, extraHeads, id, counts);
        }
        if (resign && changed && HandlerResigner.resign(handler, handlerInserts)) counts.handlersChanged++;
        // the mirror case: a static handler of a target 1.21.1 made an instance method (DamageSource.playerAttack is DamageSources.playerAttack):
        // a static handler never reads an instance, so it becomes an instance method of the same body (callback injectors need the same modifier)
        if ((handler.access & Opcodes.ACC_STATIC) != 0 && !makeStatic && !remapStatic) {
            boolean instance = false;
            for (Item it : items) {
                if (!INJECT.equals(it.a.desc)) continue;
                for (int i = 0; i < it.outcomes.size(); i++) {
                    Outcome o = it.outcomes.get(i);
                    if (o.kind == Kind.DEAD || o.kind == Kind.REMAP) continue;
                    String sel = o.kind == Kind.REPAIR ? o.selector : it.methods.get(i) instanceof String s ? s : null;
                    if (sel != null && instanceTarget(sel, hosts, idx)) instance = true;
                }
            }
            if (instance) {
                makeInstance(handler);
                counts.handlersChanged++;
                counts.repaired++;
                counts.notes.add("Mixin " + id + ": handler made an instance method, as its target is an instance method in 1.21.1 (a static handler reads no instance)");
                changed = true;
            }
        }
        if (makeStatic) {
            makeStatic(handler);
            counts.handlersChanged++;
            counts.repaired++;
            counts.notes.add("Mixin " + id + ": handler made static, as its target is static in 1.21.1 (the handler never reads the mixin instance)");
            changed = true;
        }
        for (AnnotationNode d : dead) {
            if (handler.invisibleAnnotations != null) handler.invisibleAnnotations.remove(d);
            if (handler.visibleAnnotations != null) handler.visibleAnnotations.remove(d);
            changed = true;
        }
        if (!dead.isEmpty() && !hasMixinAnnotation(handler) && !referenced(node, handler)) node.methods.remove(handler);
        return changed || trimmed;
    }

    // ---- a @ModifyVariable at HEAD of a parameter of a reshaped method ------------------------------------------------------------

    /**
     * A {@code @ModifyVariable} at {@code HEAD} that selects a parameter by its type (implicitly, or by {@code ordinal}; no index or name) of a method whose
     * parameters 1.21.1 changed ({@code M} row of mixin-targets.tsv). The one path for this case of every version that ends at stage D.
     * <ul>
     * <li>The row keeps the parameter, and the new parameters hold its type in the same order: the same selection picks it, so only the selector moves.</li>
     * <li>The row rebuilds it from the new parameters (a fresh PoseStack, the partial tick of a DeltaTracker; libraries keep the render pose and partial
     * tick of {@code LevelRenderer.renderLevel} that way): Mixin would fail the whole class ("implicit variable modifier injection failed"), so the
     * injection becomes an {@code @Inject} at the head of the new method. Its added handler ({@link TargetRemap#headCaptureWrapper}) calls the mod's
     * handler with the old value rebuilt by the row; the answer replaces nothing (the variable is gone), which the report notes, unless the row's
     * {@code answer} flag names a helper that applies it where 1.21.1 uses the value ({@link TargetRemap.Entry#answer}). The {@code @Inject}
     * keeps the injector's {@code require} and is visible or invisible as the injector was.</li>
     * <li>The row names the expression the new method takes the value from instead ({@code expr} flag, {@link TargetRemap.Entry#expression}): the
     * injector becomes a MixinExtras {@code @ModifyExpressionValue} of that expression (the handler's {@code (T)T} shape is the same), so the handler
     * replaces the value again.</li>
     * <li>The row says how a replaced value goes back into the new parameter it is rebuilt from ({@code rewrap} flag, {@link TargetRemap.Entry#rewrap}):
     * the injector becomes a {@code @ModifyVariable} of that new parameter on an added method ({@link TargetRemap#rewrapWrapper}), so the answer reaches
     * every use of the value.</li>
     * </ul>
     */
    static boolean headCaptures(ClassNode node, MethodNode handler, List<AnnotationNode> injectors, List<String> hosts, HostIndex idx,
            Map<AnnotationNode, List<String>> hints, Counts counts) {
        Type[] ha = Type.getArgumentTypes(handler.desc);
        Type ret = Type.getReturnType(handler.desc);
        if (ha.length != 1 || !ha[0].equals(ret)) return false;
        boolean changed = false;
        for (AnnotationNode a : injectors) {
            if (!MODIFY_VARIABLE.equals(a.desc) || has(a, "index") || has(a, "name")) continue;
            List<Object> methods = stringList(a, "method");
            AnnotationNode at = singleAt(a);
            if (methods == null || methods.size() != 1 || !(methods.get(0) instanceof String sel) || at == null) continue;
            // a parameter-only selection (argsOnly) picks the same parameter at any point of the method: the kept-parameter case below applies to it too
            boolean head = "HEAD".equals(string(at, "value"));
            if (!head && !Boolean.TRUE.equals(value(a, "argsOnly"))) continue;
            Matcher m = SELECTOR.matcher(sel);
            if (!m.matches()) continue;
            Integer ordinal = intValue(a, "ordinal");
            int ord = ordinal == null ? -1 : ordinal;
            List<String> owners = m.group(1) != null ? List.of(m.group(1).substring(1, m.group(1).length() - 1)) : hosts;
            List<String> hs = hints.getOrDefault(a, List.of());
            for (String owner : owners) {
                List<String> supers = idx.allSupers(owner);
                String old = m.group(3) != null ? m.group(3) : !hs.isEmpty() && hs.get(0) != null ? hs.get(0) : TargetRemap.uniqueOldDescriptor(owner, m.group(2), List.of(), supers);
                TargetRemap.Entry e = old == null ? null : TargetRemap.method(owner, m.group(2), old, supers);
                if (e == null) continue;
                String newName = TargetRemap.renamed(owner, m.group(2), supers);
                HostIndex.Lookup lk = idx.methods(owner, newName);
                if (lk.gone() || !lk.declared().contains(e.newDesc())) continue;
                Type[] oldArgs = Type.getArgumentTypes(old);
                if (e.argMap().size() != oldArgs.length) continue;
                int p = nthOfType(oldArgs, ret, ord);
                if (p < 0) continue;
                // a row that also converts the return value (Camera.getMaxZoom: double -> float) leaves the parameter to its rewrap flag; without one the
                // @ModifyVariable is not repaired here
                if ((e.valueAdapted() || e.returnConverted()) && e.rewrap(p) == null && e.rewrapSelf(p) == null) continue;
                String prefix = m.group(1) == null ? "" : m.group(1);
                String newSel = prefix + newName + e.newDesc();
                String tok = e.argMap().get(p).trim();
                String id = "Mixin " + node.name + "." + handler.name + ": @ModifyVariable " + (head ? "at the head of " : "of a parameter of ") + sel;
                if (tok.equals(TargetRemap.THIS)) continue;
                if (tok.indexOf('@') < 0) {
                    // the parameter is still there: the same selection picks it when the new parameters hold the type in the same order; where 1.21.1 put
                    // parameters of that type before it (AnimatedTexture.uploadFrame(frame) -> (x, y, frame)), the ordinal follows it
                    Type[] na = Type.getArgumentTypes(e.newDesc());
                    int i = Integer.parseInt(tok);
                    if (i < 0 || i >= na.length || !na[i].equals(ret)) continue;
                    int newOrd = 0;
                    for (int j = 0; j < i; j++) if (na[j].equals(ret)) newOrd++;
                    boolean reordinal = nthOfType(na, ret, ord) != i;
                    // only a parameter-only selection (argsOnly) is re-counted; a plain one also sees locals, so it stays unmoved (as before)
                    if (reordinal && !Boolean.TRUE.equals(value(a, "argsOnly"))) continue;
                    setList(a, "method", new ArrayList<>(List.of(newSel)));
                    if (reordinal) setValue(a, "ordinal", newOrd);
                    counts.repaired++;
                    counts.notes.add(id + " reads parameter " + p + " (" + ret.getClassName() + "), which 1.21.1 keeps as parameter " + i + "; it follows to " + newSel
                            + (reordinal ? " (ordinal " + newOrd + ")" : ""));
                    changed = true;
                    break;
                }
                if (!head) continue;
                String[] expr = e.expression(p);
                // (an instance handler: the targets with such rows are instance methods, and a static handler keeps the wrapper of its own)
                if (expr != null && !e.instance() && (handler.access & Opcodes.ACC_STATIC) == 0 && ret.equals(TargetRemap.Entry.expressionType(expr))) {
                    // the new method takes the old value at one expression: the handler modifies that value, so its answer is what the method uses
                    AnnotationNode point = new AnnotationNode(AT);
                    point.values = new ArrayList<>(List.of("value", expr[0], "target", expr[1], "ordinal", Integer.parseInt(expr[2])));
                    List<Object> values = new ArrayList<>(List.of("method", new ArrayList<>(List.of(newSel)), "at", point));
                    Object require = value(a, "require");
                    if (require != null) values.addAll(List.of("require", require));
                    a.desc = MODIFY_EXPRESSION;
                    a.values = values;
                    counts.repaired++;
                    counts.notes.add(id + " read parameter " + p + " (" + ret.getClassName() + "), which 1.21.1 takes from " + expr[1] + " instead; it modifies that value in "
                            + newSel + " (@ModifyExpressionValue), so its answer is what the method goes on with");
                    changed = true;
                    break;
                }
                MethodNode rw = TargetRemap.rewrapWrapper(node, handler, e, p);
                if (rw != null) {
                    // the new parameter carries the value on: the handler's answer goes back into it, so every use sees it as with the old parameter
                    Type[] na = Type.getArgumentTypes(e.newDesc());
                    int n = e.source(p);
                    int newOrdinal = 0;
                    for (int j = 0; j < n; j++) if (na[j].equals(na[n])) newOrdinal++;
                    AnnotationNode mv = new AnnotationNode(MODIFY_VARIABLE);
                    mv.values = new ArrayList<>(List.of("method", new ArrayList<>(List.of(newSel)), "at", atHead(), "argsOnly", true, "ordinal", newOrdinal));
                    Object require = value(a, "require");
                    if (require != null) mv.values.addAll(List.of("require", require));
                    moveAnnotation(handler, a, rw, mv);
                    counts.repaired++;
                    counts.notes.add(id + " read parameter " + p + " (" + ret.getClassName() + "), which 1.21.1 carries in parameter " + n + " (" + na[n].getClassName()
                            + "); it modifies that parameter of " + newSel + ", so its answer reaches every use of the value");
                    changed = true;
                    break;
                }
                MethodNode w = TargetRemap.headCaptureWrapper(node, handler, e, p);
                if (w == null) continue;
                AnnotationNode inject = new AnnotationNode(INJECT);
                inject.values = new ArrayList<>(List.of("method", new ArrayList<>(List.of(newSel)), "at", new ArrayList<>(List.of(atHead()))));
                Object require = value(a, "require");
                if (require != null) inject.values.addAll(List.of("require", require));
                moveAnnotation(handler, a, w, inject);
                counts.repaired++;
                counts.notes.add(id + " read parameter " + p + " (" + ret.getClassName() + "), which 1.21.1 removed; it runs at the head of " + newSel
                        + " with the value rebuilt for it, and its answer " + (e.answer(p) != null ? "goes to " + e.answer(p) + ", which applies it where 1.21.1 uses the value"
                                : "replaces nothing"));
                changed = true;
                break;
            }
        }
        return changed;
    }

    /** Takes the injector {@code from} off the handler and puts {@code to} on the added method, visible or invisible as the injector was. */
    private static void moveAnnotation(MethodNode handler, AnnotationNode from, MethodNode added, AnnotationNode to) {
        boolean visible = handler.visibleAnnotations != null && handler.visibleAnnotations.remove(from);
        if (!visible && handler.invisibleAnnotations != null) handler.invisibleAnnotations.remove(from);
        if (visible) added.visibleAnnotations = new ArrayList<>(List.of(to));
        else added.invisibleAnnotations = new ArrayList<>(List.of(to));
    }

    private static AnnotationNode atHead() {
        AnnotationNode at = new AnnotationNode(AT);
        at.values = new ArrayList<>(List.of("value", "HEAD"));
        return at;
    }

    private static Object value(AnnotationNode a, String key) {
        if (a.values == null) return null;
        for (int i = 0; i + 1 < a.values.size(); i += 2) if (key.equals(a.values.get(i))) return a.values.get(i + 1);
        return null;
    }

    // ---- S rows: a @ModifyArg whose method and call both moved -----------------------------------------------------------------

    private static final String MODIFY_ARG = "Lorg/spongepowered/asm/mixin/injection/ModifyArg;";

    /**
     * A {@code @ModifyArg} into a method that 1.21.1 replaced by an overload of another name doing the same call ({@code S} rows of mixin-targets.tsv):
     * the selector and the {@code @At} target move together. Only with an explicit {@code index} whose argument in the new call has the handler's type,
     * so the handler still modifies the same value.
     */
    static boolean scopedRetarget(MethodNode handler, List<AnnotationNode> injectors, List<String> hosts, String id, Counts counts) {
        return scopedRetarget(handler, injectors, hosts, Map.of(), id, counts);
    }

    /** {@code hints}: the refmap's descriptors of the selectors ({@link #refmapHints}), for a name-only selector. */
    static boolean scopedRetarget(MethodNode handler, List<AnnotationNode> injectors, List<String> hosts, Map<AnnotationNode, List<String>> hints, String id,
            Counts counts) {
        boolean changed = false;
        Type modified = Type.getReturnType(handler.desc);
        for (AnnotationNode a : injectors) {
            if (INJECT.equals(a.desc)) {
                List<String> hs = hints.getOrDefault(a, List.of());
                changed |= scopedInject(a, hosts, hs.size() == 1 ? hs.get(0) : null, id, counts);
                continue;
            }
            if (REDIRECT.equals(a.desc) || MODIFY_EXPRESSION.equals(a.desc) || WRAP_OPERATION.equals(a.desc)) {
                List<String> hs = hints.getOrDefault(a, List.of());
                String hint = hs.size() == 1 ? hs.get(0) : null;
                // into a method the layer puts back (scopedCall), else a @Redirect into another method 1.21.1 itself makes the call in (scopedRedirect)
                changed |= scopedCall(a, hosts, hint, id, counts) || REDIRECT.equals(a.desc) && scopedRedirect(a, hosts, hint, id, counts)
                        || MODIFY_EXPRESSION.equals(a.desc) && scopedValue(handler, a, hosts, hint, id, counts);
                continue;
            }
            if (!MODIFY_ARG.equals(a.desc)) continue;
            List<Object> methods = stringList(a, "method");
            if (methods == null || methods.size() != 1 || !(methods.get(0) instanceof String sel)) continue;
            AnnotationNode at = singleAt(a);
            Integer index = intValue(a, "index");
            if (at == null) continue;
            String target = string(at, "target");
            Matcher m = SELECTOR.matcher(sel);
            if (target == null || !m.matches()) continue;
            // a name-only selector: the refmap's descriptor picks the row, when the call moves into a method the layer adds (E row)
            List<String> hs = hints.getOrDefault(a, List.of());
            String desc = m.group(3) != null ? m.group(3) : hs.size() == 1 ? hs.get(0) : null;
            if (desc == null) continue;
            List<String> owners = m.group(1) != null ? List.of(m.group(1).substring(1, m.group(1).length() - 1)) : hosts;
            for (String owner : owners) {
                TargetRemap.Scoped s = TargetRemap.scoped(owner, m.group(2), desc, target);
                if (s == null) continue;
                if (m.group(3) == null && !TargetRemap.emulated(owner, s.newName()).contains(s.newDesc())) continue;
                int open = s.atNew().indexOf('(');
                if (open < 0) continue;
                Type[] args = Type.getArgumentTypes(s.atNew().substring(open));
                if (index == null) {
                    // without an index Mixin picks the argument by its type: the same pick only when the call keeps its arguments
                    int oldOpen = target.indexOf('(');
                    if (oldOpen < 0 || !java.util.Arrays.equals(Type.getArgumentTypes(target.substring(oldOpen)), args)) continue;
                } else if (index < 0 || index >= args.length || !args[index].equals(modified)) continue;
                String prefix = m.group(1) == null ? "" : m.group(1);
                setList(a, "method", new ArrayList<>(List.of(prefix + s.newName() + s.newDesc())));
                setString(at, "target", s.atNew());
                counts.notes.add("Mixin " + id + ": @ModifyArg into " + sel + " moved with its call to " + s.newName() + s.newDesc() + " at " + s.atNew());
                String sources = TargetRemap.argsOnlySources(s);
                if (sources != null && injectors.size() == 1) supplyArgsOnly(handler, sources, id, counts);
                changed = true;
                break;
            }
        }
        return changed;
    }

    /** An injector at the head of an old method with several {@code at=HEAD} rows: the rows after the first, until its main wrapper is made. */
    private static final Map<AnnotationNode, List<TargetRemap.Entry>> EXTRA_HEADS = java.util.Collections.synchronizedMap(new java.util.IdentityHashMap<>());

    /**
     * The other {@code at=HEAD} rows of an injector already wrapped for the first: a copy of its annotation on one more wrapper of the same handler per row
     * (1.19.2's {@code ChatComponent.addMessage(..., refresh)} head is 1.21.1's {@code addMessage(content, signature, tag)} head for a new message and
     * {@code addMessageToDisplayQueue}'s during a rebuild, which its {@code onlyIf=} test keeps the second wrapper to).
     */
    private static void wrapExtraHeads(ClassNode node, MethodNode handler, AnnotationNode a, TargetRemap.Entry main, List<TargetRemap.Entry> extra, String id, Counts counts) {
        List<Object> methods = stringList(a, "method");
        if (methods == null || methods.size() != 1 || !(methods.get(0) instanceof String sel)) return;
        int paren = sel.indexOf('(');
        int semi = sel.indexOf(';');
        String prefix = sel.startsWith("L") && semi > 0 && semi < paren ? sel.substring(0, semi + 1) : "";
        String mainName = sel.substring(prefix.length(), paren < 0 ? sel.length() : paren);
        MethodNode wrapper = null;
        for (MethodNode m : node.methods) {
            for (List<AnnotationNode> l : java.util.Arrays.asList(m.visibleAnnotations, m.invisibleAnnotations)) if (l != null && l.contains(a)) wrapper = m;
        }
        if (wrapper == null) return;
        boolean visible = wrapper.visibleAnnotations != null && wrapper.visibleAnnotations.contains(a);
        int k = 2;
        for (TargetRemap.Entry e : extra) {
            AnnotationNode copy = new AnnotationNode(a.desc);
            a.accept(copy);
            String target = prefix + (e.newName() != null ? e.newName() : mainName) + e.newDesc();
            setList(copy, "method", new ArrayList<>(List.of(target)));
            if (visible) {
                if (handler.visibleAnnotations == null) handler.visibleAnnotations = new ArrayList<>();
                handler.visibleAnnotations.add(copy);
            } else {
                if (handler.invisibleAnnotations == null) handler.invisibleAnnotations = new ArrayList<>();
                handler.invisibleAnnotations.add(copy);
            }
            if (TargetRemap.wrap(node, handler, copy, e, "$mcc1201h" + k++)) {
                counts.notes.add("Mixin " + id + ": injection at the head of " + handler.name + "'s old target also runs at the head of " + target
                        + (e.onlyIf() != null ? " (only when " + e.onlyIf() + ")" : "") + " through a second wrapper");
            } else {
                if (visible) handler.visibleAnnotations.remove(copy);
                else handler.invisibleAnnotations.remove(copy);
                counts.notes.add("Mixin " + id + ": injection at the head of " + target + " not added: the handler " + handler.name + " cannot be wrapped for it");
            }
        }
    }

    /**
     * A {@code @ModifyExpressionValue} of a call in a method whose work 1.21.1 moved to another method making the same call ({@code S} row): the selector and
     * the point move together when the handler takes the call's value alone (no target parameters; MixinExtras sugar that is not {@code argsOnly}) and
     * the new call answers the same type.
     */
    static boolean scopedValue(MethodNode handler, AnnotationNode a, List<String> hosts, String hint, String id, Counts counts) {
        List<Object> methods = stringList(a, "method");
        if (methods == null || methods.size() != 1 || !(methods.get(0) instanceof String sel)) return false;
        AnnotationNode at = singleAt(a);
        String target = at == null ? null : string(at, "target");
        Matcher m = SELECTOR.matcher(sel);
        if (target == null || !m.matches() || m.group(3) == null && hint == null) return false;
        Type[] ha = Type.getArgumentTypes(handler.desc);
        if (ha.length == 0 || !TargetRemap.sugarOnly(handler, 0, ha.length)) return false;
        for (int p = 1; p < ha.length; p++) {
            AnnotationNode local = paramAnnotation(handler, p, "Lcom/llamalad7/mixinextras/sugar/Local;");
            if (local != null && Boolean.TRUE.equals(value(local, "argsOnly"))) return false;
        }
        String desc = m.group(3) != null ? m.group(3) : hint;
        List<String> owners = m.group(1) != null ? List.of(m.group(1).substring(1, m.group(1).length() - 1)) : hosts;
        for (String owner : owners) {
            TargetRemap.Scoped s = TargetRemap.scoped(owner, m.group(2), desc, target);
            if (s == null || s.head()) continue;
            int open = s.atNew().indexOf('('), oldOpen = target.indexOf('(');
            if (open < 0 || oldOpen < 0 || !Type.getReturnType(s.atNew().substring(open)).equals(Type.getReturnType(target.substring(oldOpen)))) continue;
            String prefix = m.group(1) == null ? "" : m.group(1);
            setList(a, "method", new ArrayList<>(List.of(prefix + s.newName() + s.newDesc())));
            setString(at, "target", s.atNew());
            counts.notes.add("Mixin " + id + ": @ModifyExpressionValue in " + sel + " moved with its call to " + s.newName() + s.newDesc() + " at " + s.atNew());
            return true;
        }
        return false;
    }

    /**
     * A moved handler's {@code @Local(argsOnly = true)} parameters (no index, ordinal or name) of a type the row's {@code argsOnly} sources name
     * ({@code T:Helper.method;...}) become body variables set from the helper: the new method has no such parameter (1.19.2's
     * {@code ChatComponent.addMessage(..., refresh)}: 1.21.1's {@code addMessageToDisplayQueue(message)} has no flag, which the layer tracks).
     */
    static void supplyArgsOnly(MethodNode handler, String sources, String id, Counts counts) {
        for (String src : sources.split(";")) {
            int colon = src.indexOf(':');
            if (colon < 0) continue;
            Type t = Type.getType(src.substring(0, colon).trim());
            String helper = src.substring(colon + 1).trim();
            Type[] ha = Type.getArgumentTypes(handler.desc);
            for (int p = ha.length - 1; p >= 0; p--) {
                if (!ha[p].equals(t)) continue;
                AnnotationNode local = paramAnnotation(handler, p, "Lcom/llamalad7/mixinextras/sugar/Local;");
                if (local == null || !Boolean.TRUE.equals(value(local, "argsOnly")) || has(local, "index") || has(local, "ordinal") || has(local, "name")) continue;
                if (TargetRemap.replaceParameter(handler, p, helper)) {
                    counts.notes.add("Mixin " + id + ": the handler's argument " + t.getClassName() + " (a parameter of the old method) comes from " + helper);
                    ha = Type.getArgumentTypes(handler.desc);
                }
            }
        }
    }

    private static AnnotationNode paramAnnotation(MethodNode m, int p, String desc) {
        for (List<AnnotationNode>[] all : Arrays.asList(m.invisibleParameterAnnotations, m.visibleParameterAnnotations)) {
            if (all == null || p >= all.length || all[p] == null) continue;
            for (AnnotationNode a : all[p]) if (desc.equals(a.desc)) return a;
        }
        return null;
    }

    /**
     * A {@code @Redirect} of a call 1.21.1 still makes, but in another method of the same class ({@code S} row whose new call is the old one): the
     * selector moves to that method and the point takes the row's ordinal there. The handler keeps its signature, since the call is the same. 1.18.2
     * {@code LoomScreen.containerChanged} cast the result's item to {@code BannerItem} for the preview's base colour; 1.21.1 casts it in {@code renderBg}.
     */
    static boolean scopedRedirect(AnnotationNode a, List<String> hosts, String hint, String id, Counts counts) {
        List<Object> methods = stringList(a, "method");
        if (methods == null || methods.size() != 1 || !(methods.get(0) instanceof String sel)) return false;
        AnnotationNode at = singleAt(a);
        String target = at == null ? null : string(at, "target");
        Matcher m = SELECTOR.matcher(sel);
        if (target == null || !m.matches()) return false;
        String desc = m.group(3) != null ? m.group(3) : hint;
        if (desc == null) return false;
        List<String> owners = m.group(1) != null ? List.of(m.group(1).substring(1, m.group(1).length() - 1)) : hosts;
        Integer oldOrdinal = intValue(at, "ordinal");
        for (String owner : owners) {
            TargetRemap.Scoped s = TargetRemap.scoped(owner, m.group(2), desc, target, oldOrdinal);
            if (s == null || !s.atNew().equals(target)) continue;
            if (s.newName().equals(m.group(2)) && s.newDesc().equals(desc)) continue;
            String prefix = m.group(1) == null ? "" : m.group(1);
            setList(a, "method", new ArrayList<>(List.of(prefix + s.newName() + s.newDesc())));
            if (s.ordinal() != null) {
                for (int i = 0; at.values != null && i + 1 < at.values.size(); i += 2) {
                    if (!"ordinal".equals(at.values.get(i))) continue;
                    at.values.remove(i + 1);
                    at.values.remove(i);
                    break;
                }
                if (!"-".equals(s.ordinal())) {
                    if (at.values == null) at.values = new ArrayList<>();
                    at.values.addAll(List.of("ordinal", Integer.valueOf(s.ordinal())));
                }
            }
            counts.notes.add("Mixin " + id + ": @Redirect in " + sel + " moved with its call to " + s.newName() + s.newDesc());
            return true;
        }
        return false;
    }

    /**
     * An {@code @Inject} at a call 1.21.1 no longer makes, into a method whose old work the layer's own mixin runs in a put-back method of the same
     * parameters ({@code S} row with the old descriptor as new one): selector and call move together, the handler and its captured locals stay as they are
     * (the put-back method holds the locals the old method had at that call). The same row with the method's own name moves a point inside one
     * method: a field 1.21.1 removed whose write the method replaced by a call at the same place (1.19.2 {@code MerchantScreen.render} set
     * {@code ItemRenderer.blitOffset} where 1.21.1 pushes the pose), the FIELD point becoming an INVOKE one.
     */
    static boolean scopedInject(AnnotationNode a, List<String> hosts, String hint, String id, Counts counts) {
        List<Object> methods = stringList(a, "method");
        if (methods == null || methods.size() != 1 || !(methods.get(0) instanceof String sel)) return false;
        AnnotationNode at = singleAt(a);
        String target = at == null ? null : string(at, "target");
        Matcher m = SELECTOR.matcher(sel);
        if (target == null || !m.matches()) return false;
        // a name-only selector: the refmap's descriptor picks the row, and the selector stays (only a point inside the same method can move then), unless
        // the row moves the injection into a method the layer itself adds (E row), which the selector then names in full
        String desc = m.group(3) != null ? m.group(3) : hint;
        if (desc == null) return false;
        List<String> owners = m.group(1) != null ? List.of(m.group(1).substring(1, m.group(1).length() - 1)) : hosts;
        Integer oldOrdinal = intValue(at, "ordinal");
        for (String owner : owners) {
            TargetRemap.Scoped s = null;
            for (TargetRemap.Scoped r : TargetRemap.scopedAll(owner, m.group(2), desc, target, oldOrdinal)) {
                if (r.newDesc().equals(desc)) {
                    s = r;
                    break;
                }
            }
            if (s == null) continue;
            boolean renamed = !s.newName().equals(m.group(2));
            if (m.group(3) == null && renamed && !TargetRemap.emulated(owner, s.newName()).contains(s.newDesc()) && !hostDeclares(owner, s.newName())) continue;
            String prefix = m.group(1) == null ? "" : m.group(1);
            if (m.group(3) != null || renamed) setList(a, "method", new ArrayList<>(List.of(prefix + s.newName() + s.newDesc())));
            if (renamed && unmappedOrSynthetic(s.newName()) && hostDeclares(owner, s.newName())) MOVED_INTO_HOST.put(a, Boolean.TRUE);
            if (s.head()) {
                // the new method is handed what the old one built at that point: the injection runs at its head, and the locals the handler captured
                // there come from its parameters (the wrapper of the M row makes them, TargetRemap.wrap)
                for (String key : List.of("target", "ordinal", "shift", "opcode", "by", "args")) {
                    for (int i = 0; at.values != null && i + 1 < at.values.size(); i += 2) {
                        if (!key.equals(at.values.get(i))) continue;
                        at.values.remove(i + 1);
                        at.values.remove(i);
                        break;
                    }
                }
                setString(at, "value", "HEAD");
                for (int i = 0; a.values != null && i + 1 < a.values.size(); i += 2) {
                    if (!"locals".equals(a.values.get(i))) continue;
                    a.values.remove(i + 1);
                    a.values.remove(i);
                    break;
                }
                TargetRemap.captureAt(a, s);
                counts.notes.add("Mixin " + id + ": @Inject into " + sel + " at " + target + " moved to the head of " + s.newName()
                        + " (1.21.1 hands the method what the old one built there; the captured locals come from its parameters)");
                return true;
            }
            // several new points ("a|b"): 1.21.1 reaches one of them where 1.20.1 made the old call (the two branches of a condition); the copies
            // for the other points are made once the ordinal and shift below are set
            String[] points = s.atNew().split("\\|");
            setString(at, "target", points[0]);
            if (s.ordinal() != null) {
                for (int i = 0; at.values != null && i + 1 < at.values.size(); i += 2) {
                    if (!"ordinal".equals(at.values.get(i))) continue;
                    at.values.remove(i + 1);
                    at.values.remove(i);
                    break;
                }
                if (!"-".equals(s.ordinal())) at.values.addAll(List.of("ordinal", Integer.valueOf(s.ordinal())));
            }
            if (s.shift() != null) {
                for (int i = 0; at.values != null && i + 1 < at.values.size(); i += 2) {
                    if (!"shift".equals(at.values.get(i))) continue;
                    at.values.remove(i + 1);
                    at.values.remove(i);
                    break;
                }
                if (!"BEFORE".equals(s.shift())) {
                    if (at.values == null) at.values = new ArrayList<>();
                    at.values.addAll(List.of("shift", new String[] {"Lorg/spongepowered/asm/mixin/injection/At$Shift;", s.shift()}));
                }
            }
            if (points.length > 1) addPoints(a, at, points);
            TargetRemap.captureAt(a, s);
            boolean toCall = "FIELD".equals(string(at, "value")) && s.atNew().contains("(");
            if (toCall) {
                // the row says the method holds the same locals at the call as it did at the field (a locals-capturing handler may follow a reshape)
                LOCALS_CHECKED.put(a, Boolean.TRUE);
                setString(at, "value", "INVOKE");
                for (int i = 0; at.values != null && i + 1 < at.values.size(); i += 2) {
                    if (!"opcode".equals(at.values.get(i))) continue;
                    at.values.remove(i + 1);
                    at.values.remove(i);
                    break;
                }
            }
            counts.notes.add("Mixin " + id + ": @Inject into " + sel + " at " + target + " moved " + (toCall ? "to the call " + s.atNew() + " made at the same place"
                    : "with its call to " + s.newName() + " at " + s.atNew() + " (the layer runs the old work there)"));
            return true;
        }
        return false;
    }

    /**
     * A {@code @Redirect}, {@code @WrapOperation} or {@code @ModifyExpressionValue} of a call 1.21.1's method no longer makes, where the layer's own
     * mixin puts back a method that makes the same call ({@code S} row naming an {@code E} method, the same call as new point): the selector moves to
     * that method, the call and the handler stay as they are (1.20.1 {@code ChunkMap.getPlayers} asked each player's {@code getLastSectionPos}, which
     * camera mods redirect; 1.21.1 asks the player's tracking view, and the layer asks the put-back method for the section where that view says no).
     */
    static boolean scopedCall(AnnotationNode a, List<String> hosts, String hint, String id, Counts counts) {
        List<Object> methods = stringList(a, "method");
        if (methods == null || methods.isEmpty()) return false;
        AnnotationNode at = singleAt(a);
        String target = at == null ? null : string(at, "target");
        if (target == null) return false;
        // a selector list may name the method among others (a lambda, another mapping's name): each entry that moves is replaced in place
        List<Object> out = new ArrayList<>(methods);
        boolean moved = false;
        for (int i = 0; i < methods.size(); i++) {
            if (!(methods.get(i) instanceof String sel)) continue;
            Matcher m = SELECTOR.matcher(sel);
            if (!m.matches()) continue;
            // a name-only entry of a longer list has no hint of its own: any row for the name and call (null descriptor) answers
            String desc = m.group(3) != null ? m.group(3) : methods.size() == 1 ? hint : null;
            List<String> owners = m.group(1) != null ? List.of(m.group(1).substring(1, m.group(1).length() - 1)) : hosts;
            for (String owner : owners) {
                TargetRemap.Scoped s = null;
                for (TargetRemap.Scoped r : TargetRemap.scopedAll(owner, m.group(2), desc, target)) {
                    if (!r.newName().equals(m.group(2)) && r.atNew().equals(target) && TargetRemap.emulated(owner, r.newName()).contains(r.newDesc())) {
                        s = r;
                        break;
                    }
                }
                if (s == null) continue;
                String prefix = m.group(1) == null ? "" : m.group(1);
                out.set(i, prefix + s.newName() + s.newDesc());
                moved = true;
                counts.notes.add("Mixin " + id + ": " + a.desc.substring(a.desc.lastIndexOf('/') + 1, a.desc.length() - 1) + " into " + sel + " at " + target
                        + " moved with its call to " + s.newName() + s.newDesc() + " (the layer makes the old call there)");
                break;
            }
        }
        if (moved) setList(a, "method", out);
        return moved;
    }

    /** Makes the injector's single {@code at} a list of points: {@code at} itself at the first target, a copy of it at each other. */
    private static void addPoints(AnnotationNode a, AnnotationNode at, String[] targets) {
        List<AnnotationNode> all = new ArrayList<>();
        all.add(at);
        for (int t = 1; t < targets.length; t++) {
            AnnotationNode copy = new AnnotationNode(at.desc);
            copy.values = at.values == null ? new ArrayList<>() : new ArrayList<>(at.values);
            setString(copy, "target", targets[t]);
            all.add(copy);
        }
        for (int i = 0; i + 1 < a.values.size(); i += 2) {
            if ("at".equals(a.values.get(i))) {
                a.values.set(i + 1, all);
                return;
            }
        }
    }

    /**
     * Whether 1.21.1's {@code owner} declares a method named {@code name} (any descriptor): an S row may move a name-only selector into it (1.21.1 runs
     * the old method's work in a lambda of it, the debug overlay's text and charts), which the selector then names in full and the re-sign of its
     * parameters follows.
     */
    private static boolean hostDeclares(String owner, String name) {
        org.kylepitcock.legacyconnector.loader.transform.McMembers1201.Members host = org.kylepitcock.legacyconnector.loader.transform.McMembers1201.get(owner);
        if (host == null) return false;
        for (String m : host.methods()) if (m.startsWith(name + "(")) return true;
        return false;
    }

    private static AnnotationNode singleAt(AnnotationNode a) {
        if (a.values == null) return null;
        for (int i = 0; i + 1 < a.values.size(); i += 2) {
            if (!"at".equals(a.values.get(i))) continue;
            Object v = a.values.get(i + 1);
            if (v instanceof AnnotationNode n && AT.equals(n.desc)) return n;
            if (v instanceof List<?> l && l.size() == 1 && l.get(0) instanceof AnnotationNode n && AT.equals(n.desc)) return n;
        }
        return null;
    }

    private static Integer intValue(AnnotationNode a, String key) {
        if (a.values == null) return null;
        for (int i = 0; i + 1 < a.values.size(); i += 2) if (key.equals(a.values.get(i)) && a.values.get(i + 1) instanceof Integer n) return n;
        return null;
    }

    // ---- handlers of targets that became static ------------------------------------------------------------------------------

    /** Whether the selector names only methods that are static in 1.21.1 (false when it cannot be resolved). */
    /** Whether the selector names only instance methods in 1.21.1 (false when it cannot be resolved). */
    static boolean instanceTarget(String selector, List<String> hosts, HostIndex idx) {
        Matcher m = SELECTOR.matcher(selector);
        if (!m.matches()) return false;
        String ownerPart = m.group(1);
        String name = m.group(2);
        String desc = m.group(3);
        if (desc != null && desc.indexOf(')') < 0) return false;
        if ("<clinit>".equals(name)) return false;
        List<String> owners = ownerPart != null ? List.of(ownerPart.substring(1, ownerPart.length() - 1)) : hosts;
        boolean any = false;
        for (String owner : owners) {
            if (!idx.hasClass(owner)) return false;
            String renamed = TargetRemap.renamed(owner, name, idx.allSupers(owner));
            HostIndex.Lookup lk = idx.methods(owner, renamed);
            if (lk == null) return false;
            List<String> candidates = desc != null ? (lk.declared().contains(desc) ? List.of(desc) : List.of()) : lk.declared();
            if (candidates.isEmpty()) return false;
            for (String d : candidates) if (!Boolean.FALSE.equals(idx.isStatic(owner, renamed, d))) return false;
            any = true;
        }
        return any;
    }

    /** A static method as an instance method with the same body: every local moves up one slot for the receiver, which the body never reads. */
    static void makeInstance(MethodNode handler) {
        handler.access &= ~Opcodes.ACC_STATIC;
        for (AbstractInsnNode insn : handler.instructions) {
            if (insn instanceof org.objectweb.asm.tree.VarInsnNode v) v.var++;
            else if (insn instanceof org.objectweb.asm.tree.IincInsnNode v) v.var++;
            else if (insn instanceof org.objectweb.asm.tree.FrameNode f && f.local != null && (f.type == Opcodes.F_NEW || f.type == Opcodes.F_FULL)) {
                List<Object> locals = new ArrayList<>(f.local);
                locals.add(0, "java/lang/Object");
                f.local = locals;
            }
        }
        if (handler.localVariables != null) for (var lv : handler.localVariables) lv.index++;
        for (var list : Arrays.asList(handler.visibleLocalVariableAnnotations, handler.invisibleLocalVariableAnnotations)) {
            if (list == null) continue;
            for (var a : list) a.index.replaceAll(i -> i + 1);
        }
        handler.maxLocals++;
    }

    static boolean staticTarget(String selector, List<String> hosts, HostIndex idx) {
        Matcher m = SELECTOR.matcher(selector);
        if (!m.matches()) return false;
        String ownerPart = m.group(1);
        String name = m.group(2);
        String desc = m.group(3);
        if (desc != null && desc.indexOf(')') < 0) return false;
        if ("<init>".equals(name) || "<clinit>".equals(name)) return false;
        List<String> owners = ownerPart != null ? List.of(ownerPart.substring(1, ownerPart.length() - 1)) : hosts;
        boolean any = false;
        for (String owner : owners) {
            if (!idx.hasClass(owner)) return false;
            String renamed = TargetRemap.renamed(owner, name, idx.allSupers(owner));
            HostIndex.Lookup lk = idx.methods(owner, renamed);
            if (lk == null) return false;
            List<String> candidates = desc != null ? (lk.declared().contains(desc) ? List.of(desc) : List.of()) : lk.declared();
            if (candidates.isEmpty()) return false;
            for (String d : candidates) if (!Boolean.TRUE.equals(idx.isStatic(owner, renamed, d))) return false;
            any = true;
        }
        return any;
    }

    /** Whether an instance method reads or writes its local 0 ({@code this}, so also any field or method of the mixin instance). */
    static boolean readsThis(MethodNode handler) {
        for (AbstractInsnNode insn : handler.instructions) {
            if (insn instanceof org.objectweb.asm.tree.VarInsnNode v && v.var == 0) return true;
            if (insn instanceof org.objectweb.asm.tree.IincInsnNode v && v.var == 0) return true;
        }
        return false;
    }

    /** Makes an instance method that never uses {@code this} static: every local moves down one slot (frames are recomputed for changed handlers). */
    static void makeStatic(MethodNode handler) {
        // Mixin refuses non-private static methods in a mixin; a handler is only called by the injection
        handler.access = (handler.access & ~(Opcodes.ACC_PUBLIC | Opcodes.ACC_PROTECTED)) | Opcodes.ACC_PRIVATE | Opcodes.ACC_STATIC;
        for (AbstractInsnNode insn : handler.instructions) {
            if (insn instanceof org.objectweb.asm.tree.VarInsnNode v) v.var--;
            else if (insn instanceof org.objectweb.asm.tree.IincInsnNode v) v.var--;
        }
        if (handler.localVariables != null) {
            handler.localVariables.removeIf(lv -> lv.index == 0);
            for (var lv : handler.localVariables) lv.index--;
        }
        for (var list : Arrays.asList(handler.visibleLocalVariableAnnotations, handler.invisibleLocalVariableAnnotations)) {
            if (list == null) continue;
            for (var a : list) a.index.replaceAll(i -> i - 1);
        }
        handler.maxLocals = Math.max(0, handler.maxLocals - 1);
    }

    /**
     * A MixinExtras {@code @ModifyReturnValue} handler is {@code (value, captured target parameters...)}, and it may capture any prefix of the target's
     * parameters; so may {@code @ModifyExpressionValue} {@code (value, ...)} and {@code @WrapOperation} {@code (receiver, call arguments, Operation, ...)}.
     * An {@code @Inject} handler takes all of them, then its callback: a retyped one is converted back (never dropped). When 1.21.1 retyped trailing parameters (a {@code boolean} flag became a {@code Stream} of holders) and the handler never reads the ones it
     * captured there, they are dropped from the handler: it captures the prefix that still matches, and behaves exactly as before. A handler that reads
     * such a parameter is left to the proof below (no faithful value exists for it).
     */
    /**
     * A locals-capturing {@code @Inject} whose captured locals 1.21.1's target no longer stores ({@code L} rows of mixin-targets.tsv: 1.20.1's
     * {@code handleDisguisedChat} resolved the chat type into an {@code Optional} local, 1.21.1's packet carries it resolved): Mixin refuses the handler
     * ("Invalid descriptor"). The captured parameters go, the handler computes each value on entry with the row's helper from the target's parameters (into the
     * slot the parameter had), and the injector captures no locals.
     */
    static boolean restoreLostLocals(MethodNode handler, List<AnnotationNode> injectors, List<String> hosts, HostIndex idx, String id, Counts counts) {
        if (injectors.size() != 1 || !INJECT.equals(injectors.get(0).desc) || !hasLocalsCapture(injectors.get(0))) return false;
        AnnotationNode a = injectors.get(0);
        List<Object> methods = stringList(a, "method");
        if (methods == null || methods.size() != 1 || !(methods.get(0) instanceof String text)) return false;
        Matcher m = SELECTOR.matcher(text);
        if (!m.matches()) return false;
        List<String> owners = m.group(1) != null ? List.of(m.group(1).substring(1, m.group(1).length() - 1)) : hosts;
        if (owners.size() != 1) return false;
        String owner = owners.get(0);
        String target = m.group(3);
        if (target == null) {
            HostIndex.Lookup lk = idx.methods(owner, m.group(2));
            if (lk == null || lk.declared().size() != 1) return false;
            target = lk.declared().get(0);
        }
        List<String[]> lost = TargetRemap.lostLocals(owner, m.group(2), target);
        if (lost.isEmpty()) return false;
        Type[] ha, ta;
        try {
            ha = Type.getArgumentTypes(handler.desc);
            ta = Type.getArgumentTypes(target);
        } catch (RuntimeException e) {
            return false;
        }
        // the target's parameters, the callback, then exactly the lost locals
        if (ha.length != ta.length + 1 + lost.size()) return false;
        for (int i = 0; i < ta.length; i++) if (!ha[i].equals(ta[i])) return false;
        for (int i = 0; i < lost.size(); i++) if (!ha[ta.length + 1 + i].getDescriptor().equals(lost.get(i)[0])) return false;
        if (hasParamAnnotations(handler, ta.length + 1, ha.length)) return false;
        boolean isStatic = (handler.access & Opcodes.ACC_STATIC) != 0;
        int[] slots = new int[ha.length];
        int slot = isStatic ? 0 : 1;
        for (int i = 0; i < ha.length; i++) {
            slots[i] = slot;
            slot += ha[i].getSize();
        }
        InsnList entry = new InsnList();
        for (int i = 0; i < lost.size(); i++) {
            String helper = lost.get(i)[1];
            int dot = helper.lastIndexOf('.');
            for (int p = 0; p < ta.length; p++) entry.add(new VarInsnNode(ta[p].getOpcode(Opcodes.ILOAD), slots[p]));
            Type local = Type.getType(lost.get(i)[0]);
            entry.add(new MethodInsnNode(Opcodes.INVOKESTATIC, helper.substring(0, dot), helper.substring(dot + 1),
                    Type.getMethodDescriptor(local, ta), false));
            entry.add(new VarInsnNode(local.getOpcode(Opcodes.ISTORE), slots[ta.length + 1 + i]));
        }
        handler.instructions.insert(entry);
        Type[] kept = Arrays.copyOf(ha, ta.length + 1);
        handler.desc = Type.getMethodDescriptor(Type.getReturnType(handler.desc), kept);
        handler.signature = null;
        handler.parameters = null;
        if (handler.invisibleParameterAnnotations != null) handler.invisibleParameterAnnotations = Arrays.copyOf(handler.invisibleParameterAnnotations, kept.length);
        if (handler.visibleParameterAnnotations != null) handler.visibleParameterAnnotations = Arrays.copyOf(handler.visibleParameterAnnotations, kept.length);
        if (handler.invisibleParameterAnnotations != null) handler.invisibleAnnotableParameterCount = kept.length;
        if (handler.visibleParameterAnnotations != null) handler.visibleAnnotableParameterCount = kept.length;
        for (int i = 0; i + 1 < a.values.size(); i += 2) {
            if ("locals".equals(a.values.get(i))) {
                a.values.remove(i + 1);
                a.values.remove(i);
                break;
            }
        }
        counts.repaired++;
        counts.handlersChanged++;
        counts.notes.add("Mixin " + id + ": injection into " + m.group(2) + " re-signed for 1.21.1: captured local(s) the method no longer stores ("
                + String.join(", ", lost.stream().map(l -> Type.getType(l[0]).getClassName()).toList()) + ") are computed from its parameters on entry");
        return true;
    }

    /** The one method an injector's single selector names: {owner, name, descriptor}, or null when it names more or cannot be resolved. */
    private static String[] singleTarget(AnnotationNode a, List<String> hosts, HostIndex idx) {
        List<Object> methods = stringList(a, "method");
        if (methods == null || methods.size() != 1 || !(methods.get(0) instanceof String text)) return null;
        Matcher m = SELECTOR.matcher(text);
        if (!m.matches()) return null;
        List<String> owners = m.group(1) != null ? List.of(m.group(1).substring(1, m.group(1).length() - 1)) : hosts;
        if (owners.size() != 1) return null;
        String target = m.group(3);
        if (target == null) {
            HostIndex.Lookup lk = idx.methods(owners.get(0), m.group(2));
            if (lk == null || lk.declared().size() != 1) return null;
            target = lk.declared().get(0);
        }
        return new String[] {owners.get(0), m.group(2), target};
    }

    /**
     * A {@code @ModifyVariable} of a local that 1.21.1's target holds as another type ({@code V} rows of mixin-targets.tsv: {@code SmithingMenu.createResult}
     * keeps {@code RecipeHolder}s where 1.20.1 kept the recipes): Mixin finds no local of the handler's type ("Implicit variable modifier injection failed"),
     * or one of the same erased type ({@code List}) with other contents. The injector moves to a wrapper of the new type, which hands the mod's handler the
     * value converted to the old type and converts its answer back (the original value when the handler left it alone). Only the plain form {@code (T)T},
     * selected by type and ordinal (not by index or name, which 1.21.1's locals do not keep).
     */
    static boolean retypedLocal(ClassNode node, MethodNode handler, List<AnnotationNode> injectors, List<String> hosts, HostIndex idx, String id, Counts counts) {
        if (injectors.size() != 1 || !MODIFY_VARIABLE.equals(injectors.get(0).desc)) return false;
        AnnotationNode a = injectors.get(0);
        if (has(a, "index") || has(a, "name") || Boolean.TRUE.equals(value(a, "argsOnly"))) return false;
        Type[] ha = Type.getArgumentTypes(handler.desc);
        Type ret = Type.getReturnType(handler.desc);
        if (ha.length != 1 || !ha[0].equals(ret) || ret.getSort() != Type.OBJECT) return false;
        String[] t = singleTarget(a, hosts, idx);
        if (t == null) return false;
        String[] row = null;
        for (String[] r : TargetRemap.retypedLocals(t[0], t[1], t[2])) if (r[0].equals(ret.getDescriptor())) row = r;
        if (row == null || hasParamAnnotations(handler, 0, 1)) return false;
        boolean isStatic = (handler.access & Opcodes.ACC_STATIC) != 0;
        Type oldT = ret;
        Type newT = Type.getType(row[1]);
        String desc = "(" + newT.getDescriptor() + ")" + newT.getDescriptor();
        String name = handler.name + "$mcc1201local";
        for (MethodNode m : node.methods) if (m.name.equals(name) && m.desc.equals(desc)) return false;
        MethodNode w = new MethodNode(Opcodes.ACC_PRIVATE | (isStatic ? Opcodes.ACC_STATIC : 0), name, desc, null, null);
        int in = isStatic ? 0 : 1;
        int converted = in + 1;
        String toOld = row[2], toNew = row[3];
        InsnList il = w.instructions;
        il.add(new VarInsnNode(Opcodes.ALOAD, in));
        il.add(new MethodInsnNode(Opcodes.INVOKESTATIC, toOld.substring(0, toOld.lastIndexOf('.')), toOld.substring(toOld.lastIndexOf('.') + 1),
                "(Ljava/lang/Object;)Ljava/lang/Object;", false));
        il.add(new org.objectweb.asm.tree.TypeInsnNode(Opcodes.CHECKCAST, oldT.getInternalName()));
        il.add(new VarInsnNode(Opcodes.ASTORE, converted));
        if (!isStatic) il.add(new VarInsnNode(Opcodes.ALOAD, 0));
        il.add(new VarInsnNode(Opcodes.ALOAD, converted));
        boolean itf = (node.access & Opcodes.ACC_INTERFACE) != 0;
        il.add(new MethodInsnNode(isStatic ? Opcodes.INVOKESTATIC : Opcodes.INVOKESPECIAL, node.name, handler.name, handler.desc, itf));
        il.add(new VarInsnNode(Opcodes.ALOAD, in));
        il.add(new MethodInsnNode(Opcodes.INVOKESTATIC, toNew.substring(0, toNew.lastIndexOf('.')), toNew.substring(toNew.lastIndexOf('.') + 1),
                "(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;", false));
        il.add(new org.objectweb.asm.tree.TypeInsnNode(Opcodes.CHECKCAST, newT.getInternalName()));
        il.add(new InsnNode(Opcodes.ARETURN));
        w.maxLocals = converted + 1;
        w.maxStack = 3;
        boolean moved = false;
        if (handler.visibleAnnotations != null && handler.visibleAnnotations.remove(a)) {
            w.visibleAnnotations = new ArrayList<>(List.of(a));
            moved = true;
        } else if (handler.invisibleAnnotations != null && handler.invisibleAnnotations.remove(a)) {
            w.invisibleAnnotations = new ArrayList<>(List.of(a));
            moved = true;
        }
        if (!moved) return false;
        TargetRemap.retire(handler);
        node.methods.add(w);
        counts.repaired++;
        counts.handlersChanged++;
        counts.notes.add("Mixin " + id + ": @ModifyVariable of a " + oldT.getClassName() + " in " + t[1] + " goes through a wrapper of 1.21.1's "
                + newT.getClassName() + " (converted for the handler and back)");
        return true;
    }

    static boolean trimUnreadCaptures(MethodNode handler, List<AnnotationNode> injectors, List<String> hosts, HostIndex idx, String id, Counts counts) {
        if (injectors.size() != 1) return false;
        String injector = injectors.get(0).desc;
        if (!MODIFY_RETURN.equals(injector) && !MODIFY_EXPRESSION.equals(injector) && !WRAP_OPERATION.equals(injector) && !INJECT.equals(injector)) return false;
        List<Object> methods = stringList(injectors.get(0), "method");
        if (methods == null || methods.size() != 1 || !(methods.get(0) instanceof String text)) return false;
        Matcher m = SELECTOR.matcher(text);
        if (!m.matches() || unmappedOrSynthetic(m.group(2))) return false;
        List<String> owners = m.group(1) != null ? List.of(m.group(1).substring(1, m.group(1).length() - 1)) : hosts;
        if (owners.size() != 1 || !idx.hasClass(owners.get(0))) return false;
        String owner = owners.get(0);
        HostIndex.Lookup lk = idx.methods(owner, TargetRemap.renamed(owner, m.group(2), idx.allSupers(owner)));
        if (lk == null) return false;
        // the 1.21.1 method itself: an overload the layer's own mixins put back for older mods (E rows) delegates to it and holds none of its code
        String renamedName = TargetRemap.renamed(owner, m.group(2), idx.allSupers(owner));
        List<String> own = new ArrayList<>(lk.declared());
        own.removeAll(TargetRemap.emulated(owner, renamedName));
        // a selector with a descriptor names the method itself: only one 1.21.1 declares exactly (the handler's parameters kept an older type,
        // such as a stand-in of a class 1.21.1 reshaped)
        if (m.group(3) != null) {
            if (!m.group(2).equals(renamedName) || !own.contains(m.group(3))) return false;
            own = new ArrayList<>(List.of(m.group(3)));
        }
        if (own.size() != 1) return false;
        if (INJECT.equals(injector)) {
            // a table row rebuilds the old arguments of this name for these captured parameters: its remap keeps the handler on the method it hooked
            // (1.16's renderEntityInInventory is 1.21.1's renderEntityInInventoryFollowsMouse, not the raw draw that kept the name)
            try {
                Type[] h = Type.getArgumentTypes(handler.desc);
                int cb = HandlerResigner.callbackIndex(h);
                if (cb > 0 && TargetRemap.uniqueOldDescriptor(owner, m.group(2), Arrays.asList(h).subList(0, cb), idx.allSupers(owner)) != null) return false;
            } catch (RuntimeException e) {
                return false;
            }
        }
        boolean pin = lk.declared().size() > 1;
        Type[] ha;
        try {
            ha = Type.getArgumentTypes(handler.desc);
        } catch (RuntimeException e) {
            return false;
        }
        String target = own.get(0);
        Type[] ta = Type.getArgumentTypes(target);
        // the parameters the injection point hands the handler before the captured ones: the value (@ModifyReturnValue, @ModifyExpressionValue), or the
        // wrapped call's receiver and arguments and the Operation (@WrapOperation)
        int lead;
        // past the captured parameters: an @Inject handler's CallbackInfo (it takes every target parameter, then the callback; no captured locals)
        int end = ha.length;
        if (INJECT.equals(injector)) {
            int c = -1;
            for (int i = 0; i < ha.length; i++) {
                String d = ha[i].getDescriptor();
                if (d.equals("Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;")
                        || d.equals("Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfoReturnable;")) { c = i; break; }
            }
            if (c != ha.length - 1) return false;
            if (c != ta.length) return dropAllCaptures(handler, ha, c, methods, m, pin, target, text, owner, id, counts);
            lead = 0;
            end = c;
        } else if (MODIFY_RETURN.equals(injector)) {
            if (ha.length < 2 || !ha[0].equals(Type.getReturnType(target)) || !ha[0].equals(Type.getReturnType(handler.desc))) return false;
            lead = 1;
        } else if (MODIFY_EXPRESSION.equals(injector)) {
            if (ha.length < 2 || !ha[0].equals(Type.getReturnType(handler.desc))) return false;
            lead = 1;
        } else {
            int n = invokeNatural(idx, singleAt(injectors.get(0)), true);
            if (n < 0 || ha.length < n + 2 || !ha[n].getDescriptor().equals("Lcom/llamalad7/mixinextras/injector/wrapoperation/Operation;")) return false;
            lead = n + 1;
        }
        int captured = end - lead;
        int keep = 0;
        while (keep < captured && keep < ta.length && ha[lead + keep].equals(ta[keep])) keep++;
        if (keep == captured) return false; // already a valid prefix
        if (convertRetypedCaptures(handler, ha, ta, lead, end, keep, text, owner, m.group(2), target, id, counts)) {
            // the bare name also picks the layer's overload, whose parameters the re-signed handler no longer fits
            if (pin) methods.set(0, (m.group(1) != null ? m.group(1) : "") + m.group(2) + target);
            return true;
        }
        // an @Inject takes every target parameter or none: one that reads none of them drops them all
        if (INJECT.equals(injector)) return dropAllCaptures(handler, ha, end, methods, m, pin, target, text, owner, id, counts);
        if (hasParamAnnotations(handler, lead + keep, ha.length)) return false;
        boolean isStatic = (handler.access & Opcodes.ACC_STATIC) != 0;
        int from = isStatic ? 0 : 1;
        for (int i = 0; i < lead + keep; i++) from += ha[i].getSize();
        int to = from;
        for (int i = lead + keep; i < ha.length; i++) to += ha[i].getSize();
        for (AbstractInsnNode insn = handler.instructions.getFirst(); insn != null; insn = insn.getNext()) {
            int v = insn instanceof org.objectweb.asm.tree.VarInsnNode vi ? vi.var : insn instanceof org.objectweb.asm.tree.IincInsnNode ii ? ii.var : -1;
            if (v >= from && v < to) return false; // reads (or writes) a dropped parameter
        }
        for (var list : Arrays.asList(handler.visibleLocalVariableAnnotations, handler.invisibleLocalVariableAnnotations)) {
            if (list == null) continue;
            for (var a : list) for (int slot : a.index) if (slot >= from && slot < to) return false;
        }
        StringBuilder dropped = new StringBuilder();
        for (int i = lead + keep; i < ha.length; i++) dropped.append(dropped.length() == 0 ? "" : ", ").append(ha[i].getClassName());
        // the dropped slots become ordinary (unused) locals; nothing above them moves
        if (handler.localVariables != null) {
            final int f = from, t = to;
            handler.localVariables.removeIf(lv -> lv.index >= f && lv.index < t);
        }
        handler.visibleParameterAnnotations = truncate(handler.visibleParameterAnnotations, lead + keep);
        handler.invisibleParameterAnnotations = truncate(handler.invisibleParameterAnnotations, lead + keep);
        if (handler.visibleParameterAnnotations != null) handler.visibleAnnotableParameterCount = lead + keep;
        if (handler.invisibleParameterAnnotations != null) handler.invisibleAnnotableParameterCount = lead + keep;
        handler.desc = Type.getMethodDescriptor(Type.getReturnType(handler.desc), Arrays.copyOf(ha, lead + keep));
        handler.parameters = null;
        handler.signature = null;
        if (pin) methods.set(0, (m.group(1) != null ? m.group(1) : "") + m.group(2) + target);
        counts.repaired++;
        counts.handlersChanged++;
        counts.notes.add("Mixin " + id + ": injection into " + text + " re-signed for 1.21.1: captured parameter(s) " + dropped
                + " dropped from the handler (retyped in 1.21.1, never read by the handler), target is now " + owner.replace('/', '.') + "." + m.group(2) + target);
        return true;
    }

    /**
     * An {@code @Inject} handler of a method 1.21.1 reshaped that reads none of the target parameters it captures (Steam 'n' Rails' sprite constructor
     * hook registers {@code this} only): Mixin accepts a handler that takes all target parameters or none, so it takes just its {@code CallbackInfo}, which
     * fits the one 1.21.1 overload. The callback is copied into its old slot on entry; the dropped slots become unused locals. A {@code CallbackInfo}
     * only (a value-returning target's callback holds a value of the old type).
     */
    private static boolean dropAllCaptures(MethodNode handler, Type[] ha, int cb, List<Object> methods, Matcher m, boolean pin, String target, String text,
            String owner, String id, Counts counts) {
        if (cb <= 0 || cb != ha.length - 1 || !ha[cb].getDescriptor().equals("Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;")) return false;
        if (hasParamAnnotations(handler, 0, ha.length)) return false;
        boolean isStatic = (handler.access & Opcodes.ACC_STATIC) != 0;
        int from = isStatic ? 0 : 1;
        int to = from;
        for (int i = 0; i < cb; i++) to += ha[i].getSize();
        for (AbstractInsnNode insn = handler.instructions.getFirst(); insn != null; insn = insn.getNext()) {
            int v = insn instanceof org.objectweb.asm.tree.VarInsnNode vi ? vi.var : insn instanceof org.objectweb.asm.tree.IincInsnNode ii ? ii.var : -1;
            if (v >= from && v < to) return false; // reads (or writes) a captured parameter
        }
        for (var list : Arrays.asList(handler.visibleLocalVariableAnnotations, handler.invisibleLocalVariableAnnotations)) {
            if (list == null) continue;
            for (var a : list) for (int slot : a.index) if (slot >= from && slot < to) return false;
        }
        StringBuilder dropped = new StringBuilder();
        for (int i = 0; i < cb; i++) dropped.append(dropped.length() == 0 ? "" : ", ").append(ha[i].getClassName());
        org.objectweb.asm.tree.InsnList entry = new org.objectweb.asm.tree.InsnList();
        entry.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ALOAD, from));
        entry.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ASTORE, to));
        handler.instructions.insert(entry);
        if (handler.localVariables != null) {
            final int f = from, t = to;
            handler.localVariables.removeIf(lv -> lv.index >= f && lv.index < t);
        }
        handler.visibleParameterAnnotations = null;
        handler.invisibleParameterAnnotations = null;
        handler.desc = Type.getMethodDescriptor(Type.getReturnType(handler.desc), ha[cb]);
        handler.parameters = null;
        handler.signature = null;
        handler.maxLocals = Math.max(handler.maxLocals, to + 1);
        handler.maxStack = Math.max(handler.maxStack, 1);
        if (pin) methods.set(0, (m.group(1) != null ? m.group(1) : "") + m.group(2) + target);
        counts.repaired++;
        counts.handlersChanged++;
        counts.notes.add("Mixin " + id + ": injection into " + text + " re-signed for 1.21.1: captured parameter(s) " + dropped
                + " dropped from the handler (1.21.1 reshaped the method, the handler never reads them), target is now " + owner.replace('/', '.') + "." + m.group(2) + target);
        return true;
    }

    /**
     * A selector with the full old descriptor whose method 1.21.1 kept with some parameters retyped to a type that still carries the old value (an armor
     * material passed as its registry {@code Holder}: {@code HumanoidArmorLayer.renderTrim}), and no table row for it: the selector takes the one overload
     * that differs only there, and the handler converts its captured copies back on entry ({@link #convertRetypedCaptures}). Only an {@code @Inject} or a
     * {@code @ModifyVariable} of an unchanged parameter type at the head or among the arguments, with plain captures (no sugar).
     */
    static boolean retypedOverload(MethodNode handler, List<AnnotationNode> injectors, List<String> hosts, HostIndex idx, String id, Counts counts) {
        if (injectors.size() != 1) return false;
        AnnotationNode a = injectors.get(0);
        boolean modifyVariable = MODIFY_VARIABLE.equals(a.desc);
        if (!modifyVariable && !INJECT.equals(a.desc)) return false;
        List<Object> methods = stringList(a, "method");
        if (methods == null || methods.size() != 1 || !(methods.get(0) instanceof String text)) return false;
        Matcher m = SELECTOR.matcher(text);
        if (!m.matches() || m.group(3) == null || unmappedOrSynthetic(m.group(2))) return false;
        List<String> owners = m.group(1) != null ? List.of(m.group(1).substring(1, m.group(1).length() - 1)) : hosts;
        if (owners.size() != 1 || !idx.hasClass(owners.get(0))) return false;
        String owner = owners.get(0);
        String name = m.group(2);
        String desc = m.group(3);
        List<String> supers = idx.allSupers(owner);
        if (!TargetRemap.renamed(owner, name, supers).equals(name) || TargetRemap.method(owner, name, desc, supers) != null) return false; // the tables decide
        HostIndex.Lookup lk = idx.methods(owner, name);
        if (lk == null || lk.gone() || lk.declared().contains(desc)) return false;
        Type[] ha;
        Type[] oldArgs;
        try {
            ha = Type.getArgumentTypes(handler.desc);
            oldArgs = Type.getArgumentTypes(desc);
        } catch (RuntimeException e) {
            return false;
        }
        int lead;
        int end;
        Type value = null;
        if (modifyVariable) {
            AnnotationNode at = singleAt(a);
            if (has(a, "index") || has(a, "name") || at == null || !("HEAD".equals(string(at, "value")) || Boolean.TRUE.equals(value(a, "argsOnly")))) return false;
            value = Type.getReturnType(handler.desc);
            if (ha.length < 2 || !ha[0].equals(value)) return false;
            lead = 1;
            end = ha.length;
        } else {
            int c = HandlerResigner.callbackIndex(ha);
            if (c < 0 || c != ha.length - 1) return false;
            lead = 0;
            end = c;
        }
        int captured = end - lead;
        if (captured == 0 || captured > oldArgs.length || hasParamAnnotations(handler, lead, ha.length)) return false;
        String found = null;
        for (String d : lk.declared()) {
            Type[] na = Type.getArgumentTypes(d);
            if (na.length != oldArgs.length || !Type.getReturnType(d).equals(Type.getReturnType(desc)) || TargetRemap.emulated(owner, name).contains(d)) continue;
            boolean fits = true;
            for (int i = 0; i < na.length && fits; i++) {
                if (oldArgs[i].equals(na[i])) continue;
                // a retyped parameter: the handler captures it and converts it back, and it is not the type the @ModifyVariable selects by
                fits = i < captured && conversion(na[i], ha[lead + i]) != null && (value == null || !value.equals(na[i]) && !value.equals(oldArgs[i]));
            }
            if (!fits) continue;
            if (found != null) return false; // two overloads fit: nothing proves which one the mod meant
            found = d;
        }
        if (found == null) return false;
        Type[] ta = Type.getArgumentTypes(found);
        int keep = 0;
        while (keep < captured && ha[lead + keep].equals(ta[keep])) keep++;
        if (!convertRetypedCaptures(handler, ha, ta, lead, end, keep, text, owner, name, found, id, counts)) return false;
        methods.set(0, (m.group(1) != null ? m.group(1) : "") + name + found);
        return true;
    }

    /**
     * A {@code @ModifyVariable} whose handler captures target parameters after the value, into a 1.19.2 GUI method that 1.20.1+ declares once with its
     * {@code PoseStack} parameters now {@code GuiGraphics} ({@code AbstractContainerScreen.renderSlot}: a container screen's slot item swapped for display).
     * The handler takes the graphics object and turns it back into its pose stack on entry ({@link #POSE_OF}, which also binds it as the current graphics
     * of the 1.19.2 GUI helpers), so Mixin accepts the handler. Both types take one local slot, so an {@code index} or {@code ordinal} still selects the
     * same variable; the selector is pinned to that overload. The value type must be neither of the two, so the variable selected by type is unchanged.
     */
    static boolean graphicsCaptures(MethodNode handler, List<AnnotationNode> injectors, List<String> hosts, HostIndex idx, String id, Counts counts) {
        if (injectors.size() != 1 || !MODIFY_VARIABLE.equals(injectors.get(0).desc)) return false;
        AnnotationNode a = injectors.get(0);
        List<Object> methods = stringList(a, "method");
        if (methods == null || methods.size() != 1 || !(methods.get(0) instanceof String text)) return false;
        Matcher m = SELECTOR.matcher(text);
        if (!m.matches() || unmappedOrSynthetic(m.group(2))) return false;
        List<String> owners = m.group(1) != null ? List.of(m.group(1).substring(1, m.group(1).length() - 1)) : hosts;
        if (owners.size() != 1 || !idx.hasClass(owners.get(0))) return false;
        String owner = owners.get(0);
        String name = m.group(2);
        String desc = m.group(3);
        List<String> supers = idx.allSupers(owner);
        if (!TargetRemap.renamed(owner, name, supers).equals(name) || desc != null && TargetRemap.method(owner, name, desc, supers) != null) return false;
        HostIndex.Lookup lk = idx.methods(owner, name);
        if (lk == null || lk.gone() || lk.declared().size() != 1 || desc != null && lk.declared().contains(desc)) return false;
        String found = lk.declared().get(0);
        Type[] ha;
        Type[] na;
        try {
            ha = Type.getArgumentTypes(handler.desc);
            na = Type.getArgumentTypes(found);
        } catch (RuntimeException e) {
            return false;
        }
        Type value = Type.getReturnType(handler.desc);
        if (ha.length < 2 || !ha[0].equals(value) || value.getSort() == Type.OBJECT
                && (value.getInternalName().equals(POSE_STACK) || value.getInternalName().equals(GUI_GRAPHICS))) return false;
        int captured = ha.length - 1;
        if (captured > na.length || hasParamAnnotations(handler, 1, ha.length)) return false;
        if (desc != null) {
            // a full old descriptor: the overload is that one with PoseStack parameters now GuiGraphics, nothing else changed
            Type[] oa = Type.getArgumentTypes(desc);
            if (oa.length != na.length || !Type.getReturnType(desc).equals(Type.getReturnType(found))) return false;
            for (int i = 0; i < oa.length; i++) if (!oa[i].equals(na[i]) && !(isPose(oa[i]) && isGraphics(na[i]))) return false;
        }
        boolean any = false;
        for (int i = 0; i < captured; i++) {
            if (ha[1 + i].equals(na[i])) continue;
            if (!isPose(ha[1 + i]) || !isGraphics(na[i])) return false;
            any = true;
        }
        if (!any) return false;
        org.objectweb.asm.tree.InsnList entry = new org.objectweb.asm.tree.InsnList();
        int slot = (handler.access & Opcodes.ACC_STATIC) != 0 ? 0 : 1;
        slot += ha[0].getSize();
        Type[] next = ha.clone();
        int dot = POSE_OF.lastIndexOf('.');
        for (int i = 0; i < captured; i++) {
            if (!ha[1 + i].equals(na[i])) {
                entry.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ALOAD, slot));
                entry.add(new MethodInsnNode(Opcodes.INVOKESTATIC, POSE_OF.substring(0, dot), POSE_OF.substring(dot + 1),
                        "(L" + GUI_GRAPHICS + ";)L" + POSE_STACK + ";", false));
                entry.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ASTORE, slot));
                next[1 + i] = na[i];
            }
            slot += ha[1 + i].getSize();
        }
        handler.instructions.insert(entry);
        handler.maxStack = Math.max(handler.maxStack, 1);
        handler.desc = Type.getMethodDescriptor(value, next);
        handler.parameters = null;
        handler.signature = null;
        methods.set(0, (m.group(1) != null ? m.group(1) : "") + name + found);
        counts.repaired++;
        counts.handlersChanged++;
        counts.notes.add("Mixin " + id + ": @ModifyVariable in " + text + " re-signed for 1.21.1: captured PoseStack taken as the GuiGraphics 1.20.1+ passes"
                + " (its pose on entry), target is now " + owner.replace('/', '.') + "." + name + found);
        return true;
    }

    private static boolean isPose(Type t) {
        return t.getSort() == Type.OBJECT && t.getInternalName().equals(POSE_STACK);
    }

    private static boolean isGraphics(Type t) {
        return t.getSort() == Type.OBJECT && t.getInternalName().equals(GUI_GRAPHICS);
    }

    /**
     * The captured parameters 1.21.1 retyped to a type that still carries the old value: the handler takes the new type and turns it back into the old one
     * on entry, into the same slot, so its body reads what it read in 1.20.1. A map id {@code int} is a {@code MapId} ({@code id()}); a registry object
     * passed directly is a {@code Holder} of it ({@code value()}); a skull owner's {@code GameProfile} is a {@code ResolvableProfile} ({@code gameProfile()},
     * null kept). All captured parameters past the matching prefix must convert; otherwise nothing changes.
     */
    private static boolean convertRetypedCaptures(MethodNode handler, Type[] ha, Type[] ta, int lead, int end, int keep, String text, String owner,
            String name, String target, String id, Counts counts) {
        int captured = end - lead;
        if (captured > ta.length) return false;
        for (int i = keep; i < captured; i++) if (!ha[lead + i].equals(ta[i]) && conversion(ta[i], ha[lead + i]) == null) return false;
        if (hasParamAnnotations(handler, lead + keep, ha.length)) return false;
        org.objectweb.asm.tree.InsnList entry = new org.objectweb.asm.tree.InsnList();
        int slot = (handler.access & Opcodes.ACC_STATIC) != 0 ? 0 : 1;
        for (int i = 0; i < lead + keep; i++) slot += ha[i].getSize();
        Type[] next = ha.clone();
        StringBuilder converted = new StringBuilder();
        for (int i = keep; i < captured; i++) {
            Type was = ha[lead + i];
            if (!was.equals(ta[i])) {
                entry.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ALOAD, slot));
                entry.add(conversion(ta[i], was));
                if (was.getSort() == Type.OBJECT) entry.add(new org.objectweb.asm.tree.TypeInsnNode(Opcodes.CHECKCAST, was.getInternalName()));
                entry.add(new org.objectweb.asm.tree.VarInsnNode(was.getOpcode(Opcodes.ISTORE), slot));
                next[lead + i] = ta[i];
                converted.append(converted.length() == 0 ? "" : ", ").append(was.getClassName()).append(" <- ").append(ta[i].getClassName());
            }
            slot += was.getSize();
        }
        handler.instructions.insert(entry);
        handler.maxStack = Math.max(handler.maxStack, 1);
        handler.desc = Type.getMethodDescriptor(Type.getReturnType(handler.desc), next);
        handler.parameters = null;
        handler.signature = null;
        counts.repaired++;
        counts.handlersChanged++;
        counts.notes.add("Mixin " + id + ": injection into " + text + " re-signed for 1.21.1: captured parameter(s) " + converted
                + " converted back on entry (retyped in 1.21.1), target is now " + owner.replace('/', '.') + "." + name + target);
        return true;
    }

    /** The call that turns a 1.21.1 parameter of type {@code now} into the 1.20.1 value of type {@code was} (same slot size), or null when there is none. */
    private static MethodInsnNode conversion(Type now, Type was) {
        // 1.21.1 RepositorySource (one method, no pack constructor) where the handler takes the 1.16-1.19.2 shape's stand-in (PackRepository's
        // constructor sources): a view of the same source in the old shape
        if (now.getDescriptor().equals("[" + MODERN_SOURCE) && was.getDescriptor().equals("[" + LEGACY_SOURCE)) {
            return new MethodInsnNode(Opcodes.INVOKESTATIC, PACKS_1192, "legacySources", "([" + MODERN_SOURCE + ")[" + LEGACY_SOURCE, false);
        }
        if (now.getDescriptor().equals(MODERN_SOURCE) && was.getDescriptor().equals(LEGACY_SOURCE)) {
            return new MethodInsnNode(Opcodes.INVOKESTATIC, PACKS_1192, "legacySource", "(" + MODERN_SOURCE + ")" + LEGACY_SOURCE, false);
        }
        if (now.getSort() != Type.OBJECT) return null;
        if (now.getInternalName().equals("net/minecraft/core/HolderLookup$Provider") && was.getDescriptor().equals("Lnet/minecraft/core/RegistryAccess;")) {
            // 1.21.1 recipes take the lookup provider where 1.20.1 took the registry access (the provider is the access in a running game)
            return new MethodInsnNode(Opcodes.INVOKESTATIC, "org/kylepitcock/legacyconnector/v1_20_1/migrate/RetypedCaptures1201", "registryAccess",
                    "(Lnet/minecraft/core/HolderLookup$Provider;)Lnet/minecraft/core/RegistryAccess;", false);
        }
        if (now.getInternalName().equals("net/minecraft/world/level/saveddata/maps/MapId") && was.getSort() == Type.INT) {
            return new MethodInsnNode(Opcodes.INVOKEVIRTUAL, now.getInternalName(), "id", "()I", false);
        }
        if (now.getInternalName().equals("net/minecraft/world/item/component/ResolvableProfile") && was.getDescriptor().equals("Lcom/mojang/authlib/GameProfile;")) {
            // a nullable parameter (a skull without an owner): null stays null
            return new MethodInsnNode(Opcodes.INVOKESTATIC, "org/kylepitcock/legacyconnector/v1_20_1/migrate/RetypedCaptures1201", "gameProfile",
                    "(Lnet/minecraft/world/item/component/ResolvableProfile;)Lcom/mojang/authlib/GameProfile;", false);
        }
        if (now.getInternalName().equals("net/minecraft/world/level/storage/loot/LootParams$Builder")
                && was.getInternalName().equals("org/kylepitcock/legacyconnector/v1_19_2/migrate/LegacyLootContextBuilder1192")) {
            // 1.19.2 getDrops(state, LootContext.Builder) takes LootParams.Builder since 1.20: the handler gets the old builder over the same parameters
            return new MethodInsnNode(Opcodes.INVOKESTATIC, "org/kylepitcock/legacyconnector/v1_19_2/migrate/Loot1192", "wrap",
                    "(Lnet/minecraft/world/level/storage/loot/LootParams$Builder;)Lorg/kylepitcock/legacyconnector/v1_19_2/migrate/LegacyLootContextBuilder1192;", false);
        }
        if (now.getInternalName().equals("net/minecraft/core/Holder") && was.getSort() == Type.OBJECT && !was.getInternalName().equals("java/lang/Object")
                && !was.getInternalName().equals("net/minecraft/core/Holder")) {
            // a 1.20.1 type the layer stands in with a view of the registry entry (Enchantment is LegacyEnchantment, one view per entry, of the stand-in
            // class 1.20.1 had for it): the view, never the entry's value, which is another class (ClassCastException in the handler: AE2's enchantment hook)
            String w = was.getInternalName();
            if (w.startsWith(MIGRATE) && w.endsWith("Enchantment") && w.substring(MIGRATE.length()).startsWith("Legacy")) {
                return new MethodInsnNode(Opcodes.INVOKESTATIC, MIGRATE + "LegacyEnchantment", "of", "(Lnet/minecraft/core/Holder;)L" + MIGRATE + "LegacyEnchantment;", false);
            }
            if (w.equals(MIGRATE + "LegacyMapDecorationType")) {
                return new MethodInsnNode(Opcodes.INVOKESTATIC, w, "of", "(Lnet/minecraft/core/Holder;)L" + w + ";", false);
            }
            if (w.equals(MIGRATE + "LegacyArmorMaterial")) {
                // Create's trim texture hook: 1.21.1 passes the material entry, 1.20.1 the mod's material
                return new MethodInsnNode(Opcodes.INVOKESTATIC, MIGRATE + "ArmorCompat", "material", "(Lnet/minecraft/core/Holder;)L" + w + ";", false);
            }
            // other layer types: no known view of a holder, so no conversion (the handler stays as it was)
            if (w.startsWith("org/kylepitcock/") || w.startsWith("legacyconnector/")) return null;
            return new MethodInsnNode(Opcodes.INVOKEINTERFACE, now.getInternalName(), "value", "()Ljava/lang/Object;", true);
        }
        return null;
    }

    private static final String MIGRATE = "org/kylepitcock/legacyconnector/v1_20_1/migrate/";
    private static final String PACKS_1192 = "org/kylepitcock/legacyconnector/v1_19_2/migrate/Packs1192";
    private static final String MODERN_SOURCE = "Lnet/minecraft/server/packs/repository/RepositorySource;";
    private static final String LEGACY_SOURCE = "Lorg/kylepitcock/legacyconnector/v1_19_2/migrate/RepositorySource1192;";

    private static boolean hasParamAnnotations(MethodNode handler, int fromIndex, int count) {
        for (List<AnnotationNode>[] p : Arrays.asList(handler.visibleParameterAnnotations, handler.invisibleParameterAnnotations)) {
            if (p == null) continue;
            if (p.length != count) return true; // abbreviated table: not a shape we know
            // only Mixin's and MixinExtras' own annotations (@Local, @Share, ...) change what a parameter receives; @Nullable and the like do not
            for (int i = fromIndex; i < p.length; i++) {
                if (p[i] == null) continue;
                for (AnnotationNode a : p[i]) if (a.desc.startsWith("Lcom/llamalad7/") || a.desc.startsWith("Lorg/spongepowered/")) return true;
            }
        }
        return false;
    }

    @SuppressWarnings("unchecked")
    private static List<AnnotationNode>[] truncate(List<AnnotationNode>[] p, int n) {
        return p == null ? null : (List<AnnotationNode>[]) Arrays.copyOf(p, n);
    }

    // ---- method selectors ---------------------------------------------------------------------------------------------------

    private static Outcome selectorOutcome(AnnotationNode a, MethodNode handler, String text, String hint, List<String> hosts, HostIndex idx, boolean movedIntoHost) {
        Matcher m = SELECTOR.matcher(text);
        if (!m.matches()) return Outcome.KEEP;
        String ownerPart = m.group(1);
        String name = m.group(2);
        String desc = m.group(3);
        if (desc != null && desc.indexOf(')') < 0) return Outcome.KEEP;
        List<String> owners = ownerPart != null ? List.of(ownerPart.substring(1, ownerPart.length() - 1)) : hosts;
        // a compiler-named method (lambda$new$5) keeps its selector, unless a table row names its 1.21.1 counterpart for the handler's arguments
        if (unmappedOrSynthetic(name) && !movedIntoHost && !syntheticRow(owners, name, desc != null ? desc : hint != null ? hint : capturedVoidDesc(handler), idx)) return Outcome.KEEP;
        List<Outcome> outs = new ArrayList<>();
        for (String owner : owners) {
            HostIndex.Lookup lk = idx.hasClass(owner) ? idx.methods(owner, TargetRemap.renamed(owner, name, idx.allSupers(owner))) : null;
            if (lk == null) {
                // an owner the index lacks is a class 1.21.1 no longer has only when it is a Minecraft class
                outs.add(ownerPart != null && owner.startsWith("net/minecraft/") ? Outcome.dead("class " + owner.replace('/', '.') + " does not exist in 1.21.1").at(owner + "." + name) : Outcome.KEEP);
            } else {
                outs.add(one(idx, a.desc, handler, owner, ownerPart, name, desc, hint, lk, a));
            }
        }
        return combine(outs);
    }

    private static final Pattern UNMAPPED = Pattern.compile("^(m|f)_\\d+_$|^(method|field)_\\d+$|^func_\\d+_\\w+$");

    /** Names the proof does not judge: synthetic members of vanilla, and SRG or intermediary names that no table moved (a name that is not Mojang's proves nothing). */
    private static boolean syntheticRow(List<String> owners, String name, String oldDesc, HostIndex idx) {
        if (oldDesc == null || !name.startsWith("lambda$")) return false;
        for (String owner : owners) if (idx.hasClass(owner) && TargetRemap.method(owner, name, oldDesc, idx.allSupers(owner)) != null) return true;
        return false;
    }

    private static boolean unmappedOrSynthetic(String name) {
        return name.startsWith("lambda$") || name.startsWith("access$") || UNMAPPED.matcher(name).matches();
    }

    private static Outcome combine(List<Outcome> outs) {
        List<Outcome> alive = new ArrayList<>();
        for (Outcome o : outs) if (o.kind != Kind.DEAD) alive.add(o);
        if (alive.isEmpty()) return outs.get(0);
        if (alive.size() == 1) return alive.get(0);
        Outcome first = alive.get(0);
        for (Outcome o : alive) if (o.kind != first.kind || o.kind == Kind.REPAIR && !(o.selector.equals(first.selector) && o.inserts.equals(first.inserts))) return Outcome.KEEP;
        return first;
    }


    private static Outcome one(HostIndex idx, String injector, MethodNode handler, String owner, String ownerPart, String name, String desc, String hint, HostIndex.Lookup lk, AnnotationNode a) {
        // a constructor 1.21.1 no longer has, whose work point the layer puts back as a method with the same descriptor (K rows of mixin-targets.tsv)
        if ("<init>".equals(name) && INJECT.equals(injector)) {
            String old = desc != null ? desc : hint != null ? hint : capturedVoidDesc(handler);
            String moved = TargetRemap.movedConstructor(owner, old);
            if (moved != null && (lk.gone() || !lk.declared().contains(old))) return Outcome.repair((ownerPart == null ? "" : ownerPart) + moved + old, List.of());
        }
        Outcome o = oneInner(idx, injector, handler, owner, ownerPart, name, desc, hint, lk, a);
        // a renamed target is reachable only through its table remap (any other repair would keep the old name)
        String renamed = TargetRemap.renamed(owner, name, idx.allSupers(owner));
        if (!renamed.equals(name) && o.kind != Kind.DEAD && o.kind != Kind.REMAP) {
            // a pure rename (same descriptor, the proof found the method under its new name): the selector takes the new name; anything else needs an M row
            String prefix = ownerPart == null ? "" : ownerPart;
            if (o.kind == Kind.EXACT || o.kind == Kind.KEEP) o = Outcome.repair(prefix + renamed + (desc == null ? "" : desc), List.of());
            else if (o.kind == Kind.REPAIR && o.selector.startsWith(prefix + name)) o = Outcome.repair(prefix + renamed + o.selector.substring((prefix + name).length()), o.inserts);
            else o = Outcome.dead("method " + name + " was renamed to " + renamed + " in 1.21.1 and no table row rebuilds its old parameters");
        }
        return o.kind == Kind.DEAD ? o.at(owner + "." + name + (desc != null ? desc : hint != null ? hint : "")) : o;
    }

    /** The descriptor of a void method taking the parameters an @Inject handler captures (those before its callback), or null without a callback. */
    private static String capturedVoidDesc(MethodNode handler) {
        Type[] ha = Type.getArgumentTypes(handler.desc);
        int cb = HandlerResigner.callbackIndex(ha);
        if (cb < 0) return null;
        return Type.getMethodDescriptor(Type.VOID_TYPE, Arrays.copyOfRange(ha, 0, cb));
    }

    /**
     * An {@code @Inject} into a method 1.21.1 removed, whose table row (M with {@code name=}) names the new method that does its work: 1.16's
     * {@code GlStateManager._drawArrays} (every buffer draw of 1.16) is 1.21.1's {@code _drawElements}. A row whose new method returns void and that gives
     * the old return type takes a {@code CallbackInfoReturnable} handler, as for a target that kept its name. Null when no such row fits the handler.
     */
    private static Outcome renamedByRow(HostIndex idx, MethodNode handler, String owner, String prefix, String name, String old, AnnotationNode a) {
        Type[] ha = Type.getArgumentTypes(handler.desc);
        int cb = HandlerResigner.callbackIndex(ha);
        if (cb < 0) return null;
        List<Type> captured = new ArrayList<>(Arrays.asList(ha).subList(0, cb));
        boolean voidCb = ha[cb].getInternalName().endsWith("CallbackInfo");
        String o = old != null ? old : TargetRemap.uniqueOldDescriptor(owner, name, captured, idx.allSupers(owner));
        if (o == null) return null;
        TargetRemap.Entry re = TargetRemap.method(owner, name, o, idx.allSupers(owner));
        if (re == null || re.newName() == null || hasLocalsCapture(a) && !re.keepsLocals()) return null;
        HostIndex.Lookup at = idx.methods(owner, re.newName());
        if (at == null || !at.declared().contains(re.newDesc()) || !isPrefix(captured, Arrays.asList(Type.getArgumentTypes(o)))
                || !(re.returnConverted() ? !voidCb && Type.getReturnType(re.newDesc()).getSort() == Type.VOID : callbackFits(voidCb, re.newDesc()))
                || captured.size() > re.argMap().size()) return null;
        return Outcome.remap(prefix + re.newName() + re.newDesc(), re);
    }

    private static Outcome oneInner(HostIndex idx, String injector, MethodNode handler, String owner, String ownerPart, String name, String desc, String hint, HostIndex.Lookup lk, AnnotationNode a) {
        String prefix = ownerPart == null ? "" : ownerPart;
        String original = prefix + name + (desc == null ? "" : desc);
        if (lk.gone()) {
            // a method 1.21.1 no longer has whose work another one does (a row with name=): the injection follows it there
            Outcome moved = INJECT.equals(injector) ? renamedByRow(idx, handler, owner, prefix, name, desc != null ? desc : hint, a)
                    : desc != null ? movedByTable(idx, injector, handler, a, owner, prefix, name, desc, lk) : null;
            if (moved != null) return moved;
            return Outcome.dead("method " + name + " does not exist in " + owner.replace('/', '.') + " (1.21.1)");
        }
        if (lk.declared().isEmpty()) {
            // only inherited (Mixin does not inject there) or the chain is unknown. A method the class declared in 1.20.1 and only inherits now (1.19.2
            // Player.getDimensions; 1.21.1 LivingEntity.getDimensions is final) follows a table row naming the one that does its work; without one the
            // injection applies nowhere unless another mixin adds the method there
            if (lk.chainComplete() && !lk.chain().isEmpty()) {
                Outcome moved = INJECT.equals(injector) ? renamedByRow(idx, handler, owner, prefix, name, desc != null ? desc : hint, a) : null;
                if (moved != null) return moved;
                if (TargetRemap.emulated(owner, name).isEmpty())
                    return Outcome.silent(owner.replace('/', '.') + " only inherits " + name + " (Mixin injects only into methods a class declares)").at(owner + "." + name + (desc != null ? desc : hint != null ? hint : ""));
            }
            return Outcome.KEEP;
        }
        // a static target needs a static handler; an instance target takes either
        List<String> decl = new ArrayList<>();
        for (String d : lk.declared()) if (!Boolean.TRUE.equals(idx.isStatic(owner, name, d)) || (handler.access & Opcodes.ACC_STATIC) != 0) decl.add(d);
        // a target whose descriptor 1.21.1 kept but whose argument now holds other things (RenderBuffers.put's map of BufferBuilders is one of their
        // memory): an M row flagged adapt hands the handler an adapted argument through a wrapper
        if (INJECT.equals(injector)) {
            String same = desc != null ? desc : lk.declared().size() == 1 ? lk.declared().get(0) : null;
            TargetRemap.Entry re = same == null || !lk.declared().contains(same) ? null : TargetRemap.method(owner, name, same, idx.allSupers(owner));
            if (re != null && re.adapt() && re.newDesc().equals(same)) return Outcome.remap(prefix + name + same, re);
        }
        if (desc != null && lk.declared().contains(desc)) return Outcome.EXACT;
        boolean inject = INJECT.equals(injector);
        if (inject && desc == null && lk.declared().size() > 1) {
            // a name-only @Inject into a method the host overloads (the 1.19.2 LootTables.apply(json, resources, profiler) the loot stand-in keeps beside
            // 1.20.1's apply(collected)): Mixin takes the first overload, and a handler that captures the target's arguments then fails "Invalid
            // descriptor". A callback takes all target arguments or none, so the arguments before its CallbackInfo name the one overload meant
            String fit = overloadOfCallback(handler, lk.declared());
            if (fit != null) return Outcome.repair(prefix + name + fit, List.of());
        }
        if (MODIFY_RETURN.equals(injector)) {
            // a target whose return type changed (double -> Vec3): the table's value adapter wraps the handler
            String o = desc != null ? desc : hint != null ? hint : TargetRemap.uniqueOldDescriptor(owner, name, List.of(), idx.allSupers(owner));
            TargetRemap.Entry re = o == null ? null : TargetRemap.method(owner, name, o, idx.allSupers(owner));
            if (re != null && re.valueAdapted() && lk.declared().contains(re.newDesc()))
                return Outcome.remap(prefix + TargetRemap.renamed(owner, name, idx.allSupers(owner)) + re.newDesc(), re);
        }
        if (!inject) {
            // a name-only selector of a method 1.21.1 overloads: the translated jar has no refmap, so Mixin would take the first overload; the refmap's
            // descriptor, when 1.21.1 declares it, pins the one the mod meant (1.20 added LootTable.getRandomItemsRaw(LootParams, ..) beside (LootContext, ..))
            if (desc == null) {
                if (hint != null && lk.declared().size() > 1 && lk.declared().contains(hint)) return Outcome.repair(prefix + name + hint, List.of());
                // no refmap entry either (a Forge method, remap=false): a @ModifyConstant handler takes the target's leading parameters after the value, and
                // the one overload they fit is the one the mod meant (a put-back 1.20.1 method beside 1.21.1's: Forge's Sheep.onSheared(.., fortune) and
                // IShearable.onSheared(..))
                String fit = MODIFY_CONSTANT.equals(injector) && lk.declared().size() > 1 ? overloadOfCaptured(handler, lk.declared()) : null;
                return fit != null ? Outcome.repair(prefix + name + fit, List.of()) : Outcome.EXACT;
            }
            List<String> c = additions(desc, decl);
            if (c.size() != 1) {
                Outcome moved = movedByTable(idx, injector, handler, a, owner, prefix, name, desc, lk);
                if (moved != null) return moved;
                // a @ModifyConstant / @ModifyVariable(argsOnly) that captures no target parameter, or a prefix 1.21.1 kept, never sees the changed ones:
                // it follows the one overload with that prefix and the old return type (BannerDuplicateRecipe.matches(CraftingContainer, Level) ->
                // matches(CraftingInput, Level))
                String kept = keptPrefixOverload(injector, handler, a, desc, decl, idx::allSupers);
                if (kept != null) return Outcome.repair(prefix + name + kept, List.of());
                String widened = widenedOverload(injector, handler, desc, decl, idx::allSupers);
                if (widened != null) return Outcome.repair(prefix + name + widened, List.of());
                return Outcome.dead("signature of " + name + desc + " changed in 1.21.1 and no overload is the old one with parameters added");
            }
            List<ParamAlignment.Insert> ins = ParamAlignment.pureInsertions(desc, c.get(0));
            if (MODIFY_VARIABLE.equals(injector) && (has(a, "index") || mirrorsType(handler, ins))) return Outcome.dead("signature of " + name + desc + " changed (added parameter) and the local variable selection would move");
            if (!HandlerResigner.localsSurvive(handler, ins)) return Outcome.dead("signature of " + name + desc + " changed (added parameter) and a @Local capture would select another variable");
            return Outcome.repair(prefix + name + c.get(0), List.of());
        }
        // @Inject: the handler is (captured target parameters..., CallbackInfo[Returnable], captured locals / sugar...)
        Type[] ha = Type.getArgumentTypes(handler.desc);
        int cb = HandlerResigner.callbackIndex(ha);
        if (cb < 0) return Outcome.KEEP;
        boolean localsCapture = hasLocalsCapture(a);
        List<Type> captured = new ArrayList<>(Arrays.asList(ha).subList(0, cb));
        boolean voidCb = ha[cb].getInternalName().endsWith("CallbackInfo");
        String old = desc != null ? desc : hint;
        // a name-only selector without a refmap: the table may know the one old signature the handler's parameters belong to
        // a handler capturing locals takes the table's row only when the row says the new body kept the old locals (Entry.keepsLocals)
        String remapOld = old;
        // a refmap descriptor 1.21.1 does not declare and no row names (it still holds a type of an earlier version whose stand-in the handler
        // takes: 1.19.2 GameEvent$Message in a refmap of a mixin that moved to 1.21.1's VibrationSystem$Listener): the handler's parameters decide, as without a refmap
        boolean staleHint = desc == null && old != null && !lk.declared().contains(old) && TargetRemap.method(owner, name, old, idx.allSupers(owner)) == null;
        if ((old == null || staleHint) && !captured.isEmpty() && !lk.declared().isEmpty() && lk.declared().stream().noneMatch(d -> captured.equals(Arrays.asList(Type.getArgumentTypes(d))) && callbackFits(voidCb, d))) {
            String unique = TargetRemap.uniqueOldDescriptor(owner, name, captured, idx.allSupers(owner));
            if (unique != null || !staleHint) {
                if (!localsCapture) old = unique;
                remapOld = unique;
            }
        }
        if (remapOld != null) {
            // a vanilla method whose parameters 1.21.1 reordered or removed: the table gives the new descriptor and the sources of the old arguments
            AnnotationNode point = singleAt(a);
            List<TargetRemap.Entry> heads = point != null && "HEAD".equals(string(point, "value")) ? TargetRemap.methodsAtHead(owner, name, remapOld, idx.allSupers(owner)) : List.of();
            TargetRemap.Entry re = heads.isEmpty() ? null : heads.get(0);
            if (re == null) re = TargetRemap.method(owner, name, remapOld, idx.allSupers(owner));
            // a row that also renames the target (name=) is proved against the new name's overloads
            HostIndex.Lookup at = re != null && re.newName() != null ? idx.methods(owner, re.newName()) : lk;
            // the handler's parameters take a stand-in where the selector keeps the old class name (HostIndex.classOf)
            if (re != null && (!localsCapture || re.keepsLocals()) && at.declared().contains(re.newDesc()) && (isPrefix(captured, Arrays.asList(Type.getArgumentTypes(remapOld))) || isPrefix(captured, standIns(Type.getArgumentTypes(remapOld), idx)))
                    && (re.returnConverted() ? !voidCb && Type.getReturnType(re.newDesc()).getSort() == Type.VOID
                            : callbackFits(voidCb, re.newDesc()) || voidCb && re.voidCancel() != null && re.oldReturn().isEmpty())
                    && captured.size() <= re.argMap().size()) {
                if (heads.size() > 1 && re == heads.get(0)) EXTRA_HEADS.put(a, heads.subList(1, heads.size()));
                return Outcome.remap(prefix + (re.newName() != null ? re.newName() : TargetRemap.renamed(owner, name, idx.allSupers(owner))) + re.newDesc(), re);
            }
        }
        if (old == null && !voidCb && !localsCapture) {
            // a name-only selector: the handler's CallbackInfoReturnable<T> still names the 1.20.1 return type; a 1.21.1 target that returns an unrelated
            // type (Forge's PathPackResources, now a Pack.ResourcesSupplier) would make the handler's cast of getReturnValue() fail inside the target
            String oldRet = callbackReturnType(handler, cb);
            List<String> fitting = new ArrayList<>();
            for (String d : decl) if (callbackFits(voidCb, d) && !returnConflicts(idx, oldRet, Type.getReturnType(d))) fitting.add(d);
            if (oldRet != null && !decl.isEmpty() && fitting.isEmpty())
                return Outcome.dead("return type of " + name + " changed in 1.21.1 (the handler reads " + oldRet.replace('/', '.') + ", the method now returns "
                        + Type.getReturnType(decl.get(0)).getClassName() + ")");
        }
        if (old == null) {
            if (captured.isEmpty()) return Outcome.EXACT;
            for (String d : decl) if (callbackFits(voidCb, d) && captured.equals(Arrays.asList(Type.getArgumentTypes(d)))) {
                // Mixin takes all target parameters or none: a prefix is no valid handler. A name-only selector that 1.21.1 made ambiguous (a new overload,
                // ClientLevel.playLocalSound(Entity, SoundEvent, ...) next to the old (double, double, double, ...)) would hit the overload the handler does not
                // fit and fail the whole class: pin the one overload the handler captures.
                List<String> fitting = new ArrayList<>();
                for (String e : decl) if (callbackFits(voidCb, e) && captured.equals(Arrays.asList(Type.getArgumentTypes(e)))) fitting.add(e);
                return decl.size() > 1 && fitting.size() == 1 ? finish(original, prefix + name + d, List.of()) : Outcome.EXACT;
            }
            List<String> cands = new ArrayList<>();
            List<ParamAlignment.Insert> ins = null;
            for (String d : decl) {
                if (!callbackFits(voidCb, d)) continue;
                List<Type> na = Arrays.asList(Type.getArgumentTypes(d));
                if (na.size() <= captured.size()) continue;
                List<ParamAlignment.Insert> i = ParamAlignment.insertions(captured, na);
                if (i == null || i.isEmpty() || i.size() > ParamAlignment.MAX_INSERTED) continue;
                cands.add(d);
                ins = i;
            }
            if (cands.isEmpty() && !localsCapture) {
                // a name-only selector into a 1.19.2 GUI method that now takes a GuiGraphics where the handler captures a PoseStack (AbstractWidget.renderButton,
                // ChatComponent.render, which also gained parameters): as with a full descriptor, the handler gets the graphics object's pose stack
                String graphics = null;
                List<String> args = null;
                for (String d : decl) {
                    if (!callbackFits(voidCb, d)) continue;
                    List<String> aligned = graphicsAlignment(captured, Type.getArgumentTypes(d));
                    if (aligned == null) continue;
                    if (graphics != null) {
                        graphics = null;
                        break;
                    }
                    graphics = d;
                    args = aligned;
                }
                if (graphics != null) return Outcome.remap(prefix + name + graphics, new TargetRemap.Entry(graphics, args, "", List.of("graphics")));
            }
            if (cands.size() != 1) return localsCapture ? Outcome.KEEP : Outcome.dead("no overload of " + name + " takes the handler's parameters " + paramText(captured) + " (the 1.21.1 signature differs and the change is not an added parameter)");
            return finish(original, decl.size() > 1 ? prefix + name + cands.get(0) : original, leading(ins, captured.size()));
        }
        // the old signature is known (descriptor in the annotation, or from the refmap)
        Type[] oldArgs = Type.getArgumentTypes(old);
        if (desc == null && lk.declared().contains(old)) {
            // a name-only selector takes the first method of that name: where 1.21.1 declares several, the refmap's descriptor pins the one meant
            // (the translated jar has no refmap)
            return lk.declared().size() > 1 ? Outcome.repair(prefix + name + old, List.of()) : Outcome.EXACT;
        }
        if (!isPrefix(captured, Arrays.asList(oldArgs))) return Outcome.KEEP;
        Type oldReturn = Type.getReturnType(old);
        if (captured.isEmpty()) {
            if (desc == null) return Outcome.EXACT;
            // a handler that captures nothing follows the one overload with the same return type (it never sees the parameters), e.g. a wider refactor
            List<String> only = new ArrayList<>();
            for (String d : decl) if (Type.getReturnType(d).equals(oldReturn) && callbackFits(voidCb, d)) only.add(d);
            if (only.size() != 1) return localsCapture ? Outcome.KEEP : Outcome.dead("signature of " + name + desc + " changed in 1.21.1 and no single overload keeps its return type");
            return finish(original, prefix + name + only.get(0), List.of());
        }
        List<String> c = new ArrayList<>();
        for (String d : additions(old, decl)) if (callbackFits(voidCb, d)) c.add(d);
        if (c.size() != 1) {
            // a handler capturing locals moves only to a point a table row checked against 1.21.1's locals (scopedInject)
            boolean localsChecked = localsCapture && LOCALS_CHECKED.containsKey(a);
            if (localsCapture && !localsChecked) return Outcome.KEEP;
            // the same parameters, some of them now a subclass of the old type (FriendlyByteBuf -> RegistryFriendlyByteBuf): the old handler takes the new arguments
            String narrowed = narrowedOverload(idx, old, decl, voidCb);
            if (narrowed != null) {
                List<String> identity = new ArrayList<>();
                for (int i = 0; i < oldArgs.length; i++) identity.add(Integer.toString(i));
                return Outcome.remap(prefix + name + narrowed, new TargetRemap.Entry(narrowed, identity, "", List.of("narrowed")));
            }
            // 1.19.2's GUI methods drew with a PoseStack where 1.20.1+ hands a GuiGraphics (BossHealthOverlay.render, Screen.render...): the old handler
            // gets the graphics object's pose stack, bound as the current graphics so the mod's legacy GUI calls draw into it
            String graphics = graphicsOverload(old, decl, voidCb);
            if (graphics != null) {
                Type[] na = Type.getArgumentTypes(graphics);
                List<String> args = new ArrayList<>();
                for (int i = 0; i < oldArgs.length; i++) args.add(na[i].equals(oldArgs[i]) ? Integer.toString(i) : POSE_OF + "@" + i);
                return Outcome.remap(prefix + name + graphics, new TargetRemap.Entry(graphics, args, "", localsChecked ? List.of("graphics", "locals") : List.of("graphics")));
            }
            return Outcome.dead("signature of " + name + old + " changed in 1.21.1 and is not the old one with parameters added");
        }
        List<ParamAlignment.Insert> needed = leading(ParamAlignment.pureInsertions(old, c.get(0)), captured.size());
        return finish(original, desc != null || decl.size() > 1 ? prefix + name + c.get(0) : original, needed);
    }

    private static final String MODIFY_CONSTANT = "Lorg/spongepowered/asm/mixin/injection/ModifyConstant;";

    /** The one declared overload whose parameters begin with those a value handler ({@code (value, target parameters..)}) captures, or null. */
    /**
     * The overload of a name-only {@code @Inject}: the one whose arguments are exactly the handler's arguments before its {@code CallbackInfo}; null when
     * the handler captures none (any overload fits) or more than one fits.
     */
    static String overloadOfCallback(MethodNode handler, List<String> declared) {
        Type[] ha = Type.getArgumentTypes(handler.desc);
        int ci = -1;
        for (int i = 0; i < ha.length && ci < 0; i++) {
            String n = ha[i].getSort() == Type.OBJECT ? ha[i].getInternalName() : "";
            if (n.equals("org/spongepowered/asm/mixin/injection/callback/CallbackInfo")
                    || n.equals("org/spongepowered/asm/mixin/injection/callback/CallbackInfoReturnable")) ci = i;
        }
        if (ci <= 0) return null;
        List<Type> captured = Arrays.asList(ha).subList(0, ci);
        String found = null;
        for (String d : declared) {
            if (!Arrays.asList(Type.getArgumentTypes(d)).equals(captured)) continue;
            if (found != null) return null;
            found = d;
        }
        return found;
    }

    static String overloadOfCaptured(MethodNode handler, List<String> declared) {
        Type[] ha = Type.getArgumentTypes(handler.desc);
        if (ha.length < 2) return null;
        List<Type> captured = Arrays.asList(ha).subList(1, ha.length);
        String found = null;
        for (String d : declared) {
            Type[] da = Type.getArgumentTypes(d);
            if (da.length < captured.size() || !Arrays.asList(da).subList(0, captured.size()).equals(captured)) continue;
            if (found != null) return null;
            found = d;
        }
        return found;
    }
    private static final String MODIFY_ARGS = "Lorg/spongepowered/asm/mixin/injection/ModifyArgs;";
    private static final String MODIFY_EXPRESSION = "Lcom/llamalad7/mixinextras/injector/ModifyExpressionValue;";
    private static final String WRAP_OPERATION = "Lcom/llamalad7/mixinextras/injector/wrapoperation/WrapOperation;";

    /**
     * An injector without a callback ({@code @Redirect}, {@code @ModifyConstant}, {@code @ModifyArg}, MixinExtras' value and operation wrappers) into a vanilla
     * method whose parameters 1.21.1 reshaped (an M row of mixin-targets.tsv): it acts inside the body and never sees the target's parameters, so when the
     * handler takes only what its injection point hands it (no captured target arguments, no sugar) the selector just takes the new descriptor; the
     * injection point is proven as for any other injector (and, as all injectors of a translated mixin, applies where it still exists: require 0).
     * A {@code @ModifyVariable} at HEAD of a parameter was already handled by {@link #headCaptures}. A row with {@code name=} also moves an injector into
     * a method 1.21.1 removed. Null when this does not apply.
     */
    private static Outcome movedByTable(HostIndex idx, String injector, MethodNode handler, AnnotationNode a, String owner, String prefix, String name, String desc,
            HostIndex.Lookup lk) {
        TargetRemap.Entry re = TargetRemap.method(owner, name, desc, idx.allSupers(owner));
        if (re == null) return null;
        // a row with name= moves the injector to that method (1.20.1 StructureBlockEntity.loadStructure(level, unlimited, template) is placeStructure)
        HostIndex.Lookup at0 = re.newName() != null ? idx.methods(owner, re.newName()) : lk;
        if (at0 == null || !at0.declared().contains(re.newDesc()) || re.instance() || re.argMap().size() != Type.getArgumentTypes(desc).length) return null;
        Type[] ha = Type.getArgumentTypes(handler.desc);
        String selector = prefix + (re.newName() != null ? re.newName() : name) + re.newDesc();
        if (MODIFY_VARIABLE.equals(injector)) {
            if (headParameter(a, handler, desc, re)) return Outcome.repair(selector, List.of());
            Outcome followed = paramLocalsVariable(idx, handler, a, name, desc, re, selector);
            if (followed != null) return followed;
            // a @ModifyVariable of a value selected by type and ordinal only (no index, name or argsOnly; the handler takes the value alone) where the
            // row says the new body holds that type's variables in the old order (sameLocals): the same variable at the same point
            if (ha.length != 1 || has(a, "index") || has(a, "name") || Boolean.TRUE.equals(value(a, "argsOnly")) || !re.sameLocals(ha[0])) return null;
            AnnotationNode mvAt = singleAt(a);
            String mvGone = callGone(idx, mvAt);
            if (mvGone != null) return Outcome.dead("signature of " + name + desc + " changed in 1.21.1, and the call " + mvGone + " the injector hooks is not made there");
            return Outcome.repair(selector, List.of());
        }
        if (!Type.getReturnType(desc).equals(Type.getReturnType(re.newDesc())) && MODIFY_RETURN.equals(injector)) return null;
        AnnotationNode at = singleAt(a);
        String gone = callGone(idx, at);
        if (gone != null) return Outcome.dead("signature of " + name + desc + " changed in 1.21.1, and the call " + gone + " the injector hooks is not made there");
        int natural = switch (injector) {
            case MODIFY_CONSTANT, MODIFY_ARGS, MODIFY_EXPRESSION, MODIFY_RETURN -> 1;
            case MODIFY_ARG -> ha.length == 1 ? 1 : invokeNatural(idx, at, false);
            case REDIRECT -> invokeNatural(idx, at, true);
            case WRAP_OPERATION -> {
                int n = invokeNatural(idx, at, true);
                yield n < 0 ? -1 : n + 1;
            }
            default -> -1;
        };
        if (natural < 0 && (REDIRECT.equals(injector) || WRAP_OPERATION.equals(injector))) natural = callShapeNatural(injector, at, name);
        if (natural < 0 && WRAP_OPERATION.equals(injector)) natural = bareNewNatural(idx, at, ha);
        if (natural < 0) return null;
        if (ha.length == natural) return Outcome.repair(selector, List.of());
        // a @Redirect whose handler also captures the target's old parameters (Mixin hands them after the call's values): a wrapper of the new shape
        // rebuilds them from the row (TargetRemap.wrapCapture); only plain captures of a prefix of the old parameters, no sugar
        Type[] oldArgs = Type.getArgumentTypes(desc);
        int captured = ha.length - natural;
        if (!REDIRECT.equals(injector) || captured > oldArgs.length || handler.invisibleParameterAnnotations != null || handler.visibleParameterAnnotations != null) return null;
        for (int i = 0; i < captured; i++) if (!ha[natural + i].equals(oldArgs[i])) return null;
        return Outcome.remap(selector, re.capturing(natural));
    }

    /**
     * A {@code @ModifyVariable} selecting a value by type and ordinal (no index, name or argsOnly, no sugar) in a target whose row maps that type's
     * variables through the argmap ({@link TargetRemap.Entry#paramLocals}): the ordinal is recounted for the new method (an old parameter the row passes on
     * keeps its variable, the body's own variables keep their order after the parameters), and one that selected a parameter 1.21.1 no longer takes is
     * dead (there is no such value to replace). The handler may also capture the target's old parameters after the value: Mixin accepts any prefix of the
     * target's parameters, so the ones the new method still passes in place stay and trailing ones the new method lacks are cut from the handler when its
     * body never reads them. Null when the row or the handler does not fit.
     */
    private static Outcome paramLocalsVariable(HostIndex idx, MethodNode handler, AnnotationNode a, String name, String desc, TargetRemap.Entry re,
            String selector) {
        Type[] ha = Type.getArgumentTypes(handler.desc);
        if (ha.length == 0 || has(a, "index") || has(a, "name") || Boolean.TRUE.equals(value(a, "argsOnly")) || !re.paramLocals(ha[0])) return null;
        if (!(value(a, "ordinal") instanceof Integer ordinal) || ordinal < 0) return null;
        if (handler.invisibleParameterAnnotations != null || handler.visibleParameterAnnotations != null) return null;
        Type t = ha[0];
        Type[] oldArgs = Type.getArgumentTypes(desc);
        Type[] newArgs = Type.getArgumentTypes(re.newDesc());
        List<Integer> oldOfType = new ArrayList<>();
        List<Integer> newOfType = new ArrayList<>();
        for (int i = 0; i < oldArgs.length; i++) if (oldArgs[i].equals(t)) oldOfType.add(i);
        for (int i = 0; i < newArgs.length; i++) if (newArgs[i].equals(t)) newOfType.add(i);
        int newOrdinal;
        if (ordinal < oldOfType.size()) {
            int p = oldOfType.get(ordinal);
            int j = re.passedAs(p);
            if (j < 0 || j >= newArgs.length || !newArgs[j].equals(t))
                return Outcome.dead("signature of " + name + desc + " changed in 1.21.1, and the variable the injector replaces is its parameter " + p
                        + ", which the new method no longer takes");
            newOrdinal = newOfType.indexOf(j);
        } else {
            newOrdinal = ordinal - oldOfType.size() + newOfType.size();
        }
        int captured = ha.length - 1;
        if (captured > oldArgs.length) return null;
        int keep = 0;
        while (keep < captured && keep < newArgs.length && ha[1 + keep].equals(oldArgs[keep]) && re.passedAs(keep) == keep && newArgs[keep].equals(oldArgs[keep])) keep++;
        for (int k = keep; k < captured; k++) if (!ha[1 + k].equals(oldArgs[k])) return null;
        if (keep < captured && !unreadTrailingParameters(handler, 1 + keep)) return null;
        String gone = callGone(idx, singleAt(a));
        if (gone != null) return Outcome.dead("signature of " + name + desc + " changed in 1.21.1, and the call " + gone + " the injector hooks is not made there");
        if (keep < captured) dropTrailingParameters(handler, 1 + keep);
        setValue(a, "ordinal", newOrdinal);
        return Outcome.repair(selector, List.of());
    }

    /** True when the handler's parameters from index {@code from} on are never read or written in its body (and carry no local annotations). */
    private static boolean unreadTrailingParameters(MethodNode handler, int from) {
        if (handler.instructions == null || handler.visibleLocalVariableAnnotations != null || handler.invisibleLocalVariableAnnotations != null) return false;
        int[] range = trailingSlots(handler, from);
        for (AbstractInsnNode in = handler.instructions.getFirst(); in != null; in = in.getNext()) {
            int v = in instanceof VarInsnNode var ? var.var : in instanceof org.objectweb.asm.tree.IincInsnNode inc ? inc.var : -1;
            if (v >= range[0] && v < range[1]) return false;
        }
        return true;
    }

    /** First slot of parameter {@code from} and the first slot after the last parameter. */
    private static int[] trailingSlots(MethodNode handler, int from) {
        Type[] args = Type.getArgumentTypes(handler.desc);
        int slot = (handler.access & Opcodes.ACC_STATIC) != 0 ? 0 : 1;
        int first = -1;
        for (int i = 0; i < args.length; i++) {
            if (i == from) first = slot;
            slot += args[i].getSize();
        }
        return new int[] {first < 0 ? slot : first, slot};
    }

    /** Cuts the handler's parameters from index {@code from} on (unread, see {@link #unreadTrailingParameters}); its later locals move down. */
    private static void dropTrailingParameters(MethodNode handler, int from) {
        int[] range = trailingSlots(handler, from);
        int width = range[1] - range[0];
        for (AbstractInsnNode in = handler.instructions.getFirst(); in != null; in = in.getNext()) {
            if (in instanceof VarInsnNode var && var.var >= range[1]) var.var -= width;
            else if (in instanceof org.objectweb.asm.tree.IincInsnNode inc && inc.var >= range[1]) inc.var -= width;
        }
        if (handler.localVariables != null) {
            handler.localVariables.removeIf(lv -> lv.index >= range[0] && lv.index < range[1]);
            for (var lv : handler.localVariables) if (lv.index >= range[1]) lv.index -= width;
        }
        Type[] args = Type.getArgumentTypes(handler.desc);
        if (handler.parameters != null && handler.parameters.size() > from) handler.parameters.subList(from, handler.parameters.size()).clear();
        handler.desc = Type.getMethodDescriptor(Type.getReturnType(handler.desc), Arrays.copyOf(args, from));
        handler.signature = null;
    }

    /**
     * A {@code @WrapOperation} at {@code NEW} naming the class only (no constructor descriptor): the constructor's operands are the handler's parameters
     * before its {@code Operation}, so its count is known when 1.21.1's class still has that constructor (RepairItemRecipe.assemble's
     * {@code new ItemStack(ItemLike)}), else -1.
     */
    private static int bareNewNatural(HostIndex idx, AnnotationNode at, Type[] ha) {
        if (at == null || !"NEW".equals(string(at, "value"))) return -1;
        String target = string(at, "target");
        if (target == null || target.contains("(")) return -1;
        String cls = target.startsWith("L") && target.endsWith(";") ? target.substring(1, target.length() - 1) : target;
        int op = -1;
        for (int i = 0; i < ha.length; i++) if (ha[i].getDescriptor().equals("Lcom/llamalad7/mixinextras/injector/wrapoperation/Operation;")) { op = i; break; }
        if (op < 0 || !idx.hasClass(cls)) return -1;
        String ctor = Type.getMethodDescriptor(Type.VOID_TYPE, Arrays.copyOfRange(ha, 0, op));
        return idx.methods(cls, "<init>").declared().contains(ctor) ? op + 1 : -1;
    }

    /**
     * A {@code @ModifyVariable} at {@code HEAD} (where the only locals are the parameters) of a parameter the row passes on unchanged: the same
     * parameter, by type and ordinal, of the new method (1.19.2's {@code BlockModel.getMaterials(modelGetter, missing)} resolved the parents through
     * the getter, 1.21.1's {@code resolveParents(modelGetter)} does). No index or name selection, no sugar.
     */
    private static boolean headParameter(AnnotationNode a, MethodNode handler, String desc, TargetRemap.Entry re) {
        AnnotationNode at = singleAt(a);
        if (at == null || !"HEAD".equals(string(at, "value")) || value(a, "index") != null || value(a, "name") != null) return false;
        Type[] ha = Type.getArgumentTypes(handler.desc);
        if (ha.length != 1 || !ha[0].equals(Type.getReturnType(handler.desc)) || handler.visibleParameterAnnotations != null
                || handler.invisibleParameterAnnotations != null) return false;
        Integer ord = intValue(a, "ordinal");
        int ordinal = ord == null ? -1 : ord;
        int p = nthOfType(Type.getArgumentTypes(desc), ha[0], ordinal);
        if (p < 0) return false;
        String tok = re.argMap().get(p).trim();
        if (!tok.matches("\\d+")) return false;
        return nthOfType(Type.getArgumentTypes(re.newDesc()), ha[0], ordinal) == Integer.parseInt(tok);
    }

    /** The target of an {@code INVOKE} point whose method is proven absent in 1.21.1 (no such descriptor on the owner or above), else null. */
    private static String callGone(HostIndex idx, AnnotationNode at) {
        if (at == null) return null;
        String value = string(at, "value");
        String target = string(at, "target");
        if (target == null || !("INVOKE".equals(value) || "INVOKE_ASSIGN".equals(value))) return null;
        Matcher m = AT_TARGET.matcher(target);
        if (!m.matches() || m.group(3) == null || !m.group(3).startsWith("(") || !idx.hasClass(m.group(1))) return null;
        HostIndex.Lookup l = idx.methods(m.group(1), m.group(2));
        return l != null && l.chainComplete() && !l.chain().contains(m.group(3)) ? target : null;
    }

    /**
     * The parameters a handler gets from an {@code INVOKE} or {@code NEW} point without capturing anything: the call's arguments, plus its receiver for a
     * call of an instance method ({@code receiver}); -1 when the point is another kind or whether the called method is static is not known.
     */
    private static int invokeNatural(HostIndex idx, AnnotationNode at, boolean receiver) {
        if (at == null) return -1;
        String value = string(at, "value");
        String target = string(at, "target");
        if (target == null) return -1;
        Matcher m = AT_TARGET.matcher(target);
        if (!m.matches() || m.group(3) == null || !m.group(3).startsWith("(")) return -1;
        int args = Type.getArgumentTypes(m.group(3)).length;
        if ("NEW".equals(value)) return args;
        if (!"INVOKE".equals(value) && !"INVOKE_ASSIGN".equals(value)) return -1;
        if (!receiver) return args;
        Boolean st = idx.hasClass(m.group(1)) ? idx.isStatic(m.group(1), m.group(2), m.group(3)) : null;
        if (st == null) return -1;
        return st ? args : args + 1;
    }

    /** The index of the {@code ordinal}-th parameter of type {@code t} ({@code ordinal} -1: the only one), or -1. */
    private static int nthOfType(Type[] params, Type t, int ordinal) {
        int found = -1, n = 0;
        for (int i = 0; i < params.length; i++) {
            if (!params[i].equals(t)) continue;
            if (ordinal >= 0 && n == ordinal) return i;
            if (ordinal < 0) {
                if (found >= 0) return -1;
                found = i;
            }
            n++;
        }
        return ordinal < 0 ? found : -1;
    }

    /** A repair that changes neither the selector nor the handler is not a repair: the handler already fits (it captures a prefix of the new parameters). */
    private static Outcome finish(String original, String selector, List<ParamAlignment.Insert> needed) {
        return needed.isEmpty() && selector.equals(original) ? Outcome.EXACT : Outcome.repair(selector, needed);
    }

    /** The insertions that lie before the last captured parameter; a parameter added after it needs no handler change (the handler captures a prefix). */
    private static List<ParamAlignment.Insert> leading(List<ParamAlignment.Insert> ins, int capturedCount) {
        List<ParamAlignment.Insert> out = new ArrayList<>();
        for (ParamAlignment.Insert i : ins) if (i.index() <= capturedCount) out.add(i);
        return out;
    }

    /**
     * The one overload with the old parameter count and return type whose every parameter is the old type or a subclass of it (an object the old handler can
     * take as it is), at least one of them changed; else null.
     */
    static String narrowedOverload(HostIndex idx, String oldDesc, List<String> candidates, boolean voidCb) {
        Type[] o = Type.getArgumentTypes(oldDesc);
        String found = null;
        for (String d : candidates) {
            if (!callbackFits(voidCb, d) || !Type.getReturnType(d).equals(Type.getReturnType(oldDesc))) continue;
            Type[] n = Type.getArgumentTypes(d);
            if (n.length != o.length) continue;
            boolean ok = true, changed = false;
            for (int i = 0; i < n.length && ok; i++) {
                if (n[i].equals(o[i])) continue;
                changed = true;
                ok = n[i].getSort() == Type.OBJECT && o[i].getSort() == Type.OBJECT && idx.allSupers(n[i].getInternalName()).contains(o[i].getInternalName());
            }
            if (!ok || !changed) continue;
            if (found != null) return null;
            found = d;
        }
        return found;
    }


    /**
     * The one overload a value-modifying injector follows when 1.21.1 changed parameters it does not capture: {@code @ModifyConstant}, or
     * {@code @ModifyVariable(argsOnly = true)} selecting by type (the type occurs once among the old and the new parameters); the handler's captured
     * target parameters (after the value) are a prefix of both signatures; same return type. Null when not exactly one.
     */
    static String keptPrefixOverload(String injector, MethodNode handler, AnnotationNode a, String oldDesc, List<String> decl,
            java.util.function.Function<String, List<String>> supers) {
        boolean constant = MODIFY_CONSTANT.equals(injector);
        boolean variable = MODIFY_VARIABLE.equals(injector);
        if (!constant && !variable) return null;
        Type[] ha = Type.getArgumentTypes(handler.desc);
        if (ha.length == 0 || hasParamAnnotations(handler, 0, ha.length)) return null;
        Type value = ha[0];
        List<Type> captured = Arrays.asList(ha).subList(1, ha.length);
        Type[] oa = Type.getArgumentTypes(oldDesc);
        if (!isPrefix(captured, Arrays.asList(oa))) return null;
        if (variable) {
            if (!Boolean.TRUE.equals(value(a, "argsOnly")) || has(a, "index") || has(a, "ordinal") || has(a, "name")) return null;
            if (Arrays.stream(oa).filter(value::equals).count() != 1) return null;
        }
        List<String> found = new ArrayList<>();
        for (String d : decl) {
            if (d.equals(oldDesc) || !Type.getReturnType(d).equals(Type.getReturnType(oldDesc))) continue;
            Type[] na = Type.getArgumentTypes(d);
            if (!isPrefix(captured, Arrays.asList(na))) continue;
            if (variable && Arrays.stream(na).filter(value::equals).count() != 1) continue;
            found.add(d);
        }
        // a generic bridge (matches(RecipeInput, Level) next to matches(CraftingInput, Level)) takes supertypes of the real method's parameters
        if (found.size() > 1) found.removeIf(d -> found.stream().anyMatch(e -> !e.equals(d) && widens(d, e, supers)));
        return found.size() == 1 ? found.get(0) : null;
    }

    /** Injectors whose handler sees the arguments or the result of an inner call, never the target method's own parameters (unless a {@code @Local} says so). */
    private static final Set<String> INNER_CALL_INJECTORS = Set.of(REDIRECT, "Lorg/spongepowered/asm/mixin/injection/ModifyArg;",
            "Lorg/spongepowered/asm/mixin/injection/ModifyArgs;", MODIFY_RETURN, "Lcom/llamalad7/mixinextras/injector/ModifyExpressionValue;",
            "Lcom/llamalad7/mixinextras/injector/ModifyReceiver;", "Lcom/llamalad7/mixinextras/injector/WrapWithCondition;",
            "Lcom/llamalad7/mixinextras/injector/v2/WrapWithCondition;", "Lcom/llamalad7/mixinextras/injector/wrapoperation/WrapOperation;");

    /**
     * The one overload that is {@code oldDesc} with parameters widened to a supertype ({@code applySplash(List, Entity)} became {@code (Iterable, Entity)}),
     * same return type, for an injector whose handler never sees the target's parameters (it works on an inner call, no {@code @Local} capture), so the
     * wider type changes nothing it reads. Null when not exactly one.
     */
    static String widenedOverload(String injector, MethodNode handler, String oldDesc, List<String> decl, java.util.function.Function<String, List<String>> supers) {
        if (!INNER_CALL_INJECTORS.contains(injector)) return null;
        Type[] ha = Type.getArgumentTypes(handler.desc);
        if (hasParamAnnotations(handler, 0, ha.length)) return null;
        String found = null;
        for (String d : decl) {
            if (d.equals(oldDesc) || !Type.getReturnType(d).equals(Type.getReturnType(oldDesc)) || !widens(d, oldDesc, supers)) continue;
            if (found != null) return null;
            found = d;
        }
        return found;
    }

    /** Whether every parameter of {@code bridge} is the one of {@code real} or a supertype of it (and one differs). */
    static boolean widens(String bridge, String real, java.util.function.Function<String, List<String>> supers) {
        Type[] b = Type.getArgumentTypes(bridge);
        Type[] r = Type.getArgumentTypes(real);
        if (b.length != r.length || bridge.equals(real)) return false;
        for (int i = 0; i < b.length; i++) {
            if (b[i].equals(r[i])) continue;
            if (b[i].getSort() != Type.OBJECT || r[i].getSort() != Type.OBJECT) return false;
            if (!b[i].getInternalName().equals("java/lang/Object") && !supers.apply(r[i].getInternalName()).contains(b[i].getInternalName())) return false;
        }
        return true;
    }

    static final String POSE_STACK = "com/mojang/blaze3d/vertex/PoseStack";
    static final String GUI_GRAPHICS = "net/minecraft/client/gui/GuiGraphics";
    /** Injectors whose point an S row moved inside the same method, with the locals checked there (weak: the annotations of one translation). */
    private static final Map<AnnotationNode, Boolean> LOCALS_CHECKED = java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());
    /**
     * Injectors an S row moved into a lambda the host declares ({@link #hostDeclares}): the selector names it with the old method's descriptor, and the
     * proof judges it like any vanilla method (the re-sign of a PoseStack parameter to the lambda's GuiGraphics), where other lambda names stay unjudged.
     */
    private static final Map<AnnotationNode, Boolean> MOVED_INTO_HOST = java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());
    /** The pose stack of a {@code GuiGraphics}, made the current graphics of the 1.19.2 GUI helpers. */
    static final String POSE_OF = "org/kylepitcock/legacyconnector/v1_19_2/migrate/Gui1192.pose";

    /**
     * The handler's captured parameters matched in order onto {@code na}: each is the same type or a {@code PoseStack} where {@code na} has a
     * {@code GuiGraphics} (at least one), and the parameters of {@code na} none matches are added ones (at most {@link ParamAlignment#MAX_INSERTED}).
     * Per captured parameter its new index, or {@link #POSE_OF}{@code @index} for a pose stack; null when they do not align so.
     */
    static List<String> graphicsAlignment(List<Type> captured, Type[] na) {
        if (captured.isEmpty() || na.length < captured.size() || na.length - captured.size() > ParamAlignment.MAX_INSERTED) return null;
        List<String> out = new ArrayList<>();
        boolean swapped = false;
        int j = 0;
        for (Type c : captured) {
            boolean matched = false;
            for (; j < na.length && !matched; j++) {
                boolean same = na[j].equals(c);
                boolean graphics = c.getSort() == Type.OBJECT && c.getInternalName().equals(POSE_STACK) && na[j].getSort() == Type.OBJECT
                        && na[j].getInternalName().equals(GUI_GRAPHICS);
                if (!same && !graphics) continue;
                out.add(same ? Integer.toString(j) : POSE_OF + "@" + j);
                swapped |= graphics;
                matched = true;
            }
            if (!matched) return null;
        }
        return swapped ? out : null;
    }

    /** The one overload that is {@code oldDesc} with some {@code PoseStack} parameters now {@code GuiGraphics}, or null. */
    public static String graphicsOverload(String oldDesc, List<String> candidates, boolean voidCb) {
        Type[] o = Type.getArgumentTypes(oldDesc);
        String found = null;
        for (String d : candidates) {
            if (!callbackFits(voidCb, d) || !Type.getReturnType(d).equals(Type.getReturnType(oldDesc))) continue;
            Type[] n = Type.getArgumentTypes(d);
            if (n.length != o.length) continue;
            boolean ok = true, changed = false;
            for (int i = 0; i < n.length && ok; i++) {
                if (n[i].equals(o[i])) continue;
                changed = true;
                ok = o[i].getSort() == Type.OBJECT && n[i].getSort() == Type.OBJECT && o[i].getInternalName().equals(POSE_STACK)
                        && n[i].getInternalName().equals(GUI_GRAPHICS);
            }
            if (!ok || !changed) continue;
            if (found != null) return null;
            found = d;
        }
        return found;
    }

    private static List<String> additions(String oldDesc, List<String> candidates) {
        List<String> out = new ArrayList<>();
        for (String d : candidates) if (ParamAlignment.pureInsertions(oldDesc, d) != null) out.add(d);
        return out;
    }

    private static boolean mirrorsType(MethodNode handler, List<ParamAlignment.Insert> ins) {
        Type[] a = Type.getArgumentTypes(handler.desc);
        if (a.length == 0) return false;
        for (ParamAlignment.Insert i : ins) if (i.desc().equals(a[0].getDescriptor())) return true;
        return false;
    }

    /** The {@code T} of the handler's {@code CallbackInfoReturnable<T>} parameter (internal name), from its generic signature; null when not a class type. */
    static String callbackReturnType(MethodNode handler, int cb) {
        if (handler.signature == null) return null;
        try {
            int[] param = {-1};
            String[] found = {null};
            new org.objectweb.asm.signature.SignatureReader(handler.signature).accept(new org.objectweb.asm.signature.SignatureVisitor(Opcodes.ASM9) {
                int depth;

                @Override
                public org.objectweb.asm.signature.SignatureVisitor visitParameterType() {
                    param[0]++;
                    return this;
                }

                @Override
                public org.objectweb.asm.signature.SignatureVisitor visitReturnType() {
                    param[0] = Integer.MIN_VALUE;
                    return this;
                }

                @Override
                public void visitClassType(String name) {
                    depth++;
                    if (depth == 2 && param[0] == cb && found[0] == null) found[0] = name;
                }

                @Override
                public org.objectweb.asm.signature.SignatureVisitor visitTypeArgument(char wildcard) {
                    return this;
                }

                @Override
                public void visitEnd() {
                    depth--;
                }
            });
            return found[0];
        } catch (RuntimeException e) {
            return null;
        }
    }

    /**
     * Whether a handler that reads the return value as {@code oldRet} cannot take what the 1.21.1 target returns: both class types, the new one in the index,
     * neither the same nor a subtype of the old one, and not a supertype of it either. Nothing is claimed for primitives or classes outside the index.
     */
    static boolean returnConflicts(HostIndex idx, String oldRet, Type newRet) {
        if (oldRet == null || newRet.getSort() != Type.OBJECT) return false;
        String now = newRet.getInternalName();
        if (now.equals(oldRet) || oldRet.equals("java/lang/Object") || !idx.hasClass(now)) return false;
        if (idx.allSupers(now).contains(oldRet)) return false;
        return !idx.allSupers(oldRet).contains(now);
    }

    private static boolean callbackFits(boolean voidCallback, String targetDesc) {
        return voidCallback == (Type.getReturnType(targetDesc).getSort() == Type.VOID);
    }

    /** {@code args} with every class the host maps to a stand-in replaced by it ({@link HostIndex#classOf}). */
    private static List<Type> standIns(Type[] args, HostIndex idx) {
        List<Type> out = new ArrayList<>(args.length);
        for (Type t : args) {
            String s = t.getSort() == Type.OBJECT ? idx.classOf(t.getInternalName()) : null;
            out.add(s != null ? Type.getObjectType(s) : t);
        }
        return out;
    }

    private static boolean isPrefix(List<Type> captured, List<Type> args) {
        if (captured.size() > args.size()) return false;
        for (int i = 0; i < captured.size(); i++) if (!captured.get(i).equals(args.get(i))) return false;
        return true;
    }

    private static boolean hasLocalsCapture(AnnotationNode a) {
        if (a.values == null) return false;
        for (int i = 0; i + 1 < a.values.size(); i += 2) {
            if ("locals".equals(a.values.get(i)) && a.values.get(i + 1) instanceof String[] e && e.length == 2 && !"NO_CAPTURE".equals(e[1])) return true;
        }
        return false;
    }

    // ---- @At targets --------------------------------------------------------------------------------------------------------

    /** Repairs and prunes the {@code @At(target)} of an injector; returns true when something changed. */
    private static boolean callShape(ClassNode node, MethodNode handler, AnnotationNode injector, String id, Counts counts) {
        if (!CallShape1201.WRAP_OPERATION.equals(injector.desc) && !CallShape1201.REDIRECT.equals(injector.desc)
                && !CallShape1201.MODIFY_EXPRESSION.equals(injector.desc) && !CallShape1201.MODIFY_ARG.equals(injector.desc)
                && !CallShape1201.WRAP_WITH_CONDITION.contains(injector.desc) || injector.values == null) return false;
        AnnotationNode at = null;
        for (int i = 0; i + 1 < injector.values.size(); i += 2) {
            if (!"at".equals(injector.values.get(i))) continue;
            Object v = injector.values.get(i + 1);
            if (v instanceof AnnotationNode a) at = a;
            else if (v instanceof List<?> l && l.size() == 1 && l.get(0) instanceof AnnotationNode a) at = a;
        }
        String target = at == null ? null : string(at, "target");
        // a redirected instanceof that 1.21.1 replaced with a call (X rows), found by the call it follows
        if (target != null && CallShape1201.REDIRECT.equals(injector.desc)) {
            List<Object> methods = stringList(injector, "method");
            Matcher sm = methods != null && methods.size() == 1 && methods.get(0) instanceof String text ? SELECTOR.matcher(text) : null;
            CallShape1201.InstanceofRow xrow = sm != null && sm.matches() ? TargetRemap.instanceofCall(sm.group(2), target) : null;
            if (xrow != null && CallShape1201.wrapInstanceof(node, handler, injector, xrow)) {
                counts.atRepaired++;
                counts.notes.add("Mixin " + id + ": the redirected instanceof " + xrow.type().replace('/', '.') + " in " + sm.group(2) + " is the call "
                        + xrow.newName() + xrow.newDesc() + " of " + xrow.newOwner().replace('/', '.') + " in 1.21.1: a wrapper of the call asks the handler");
                return true;
            }
        }
        Matcher m = target == null ? null : AT_TARGET.matcher(target);
        if (m == null || !m.matches() || m.group(3) == null || !m.group(3).startsWith("(")) return false;
        CallShape1201.Row row = TargetRemap.callShape(m.group(1), m.group(2), m.group(3));
        if (row == null || row.scope() != null && !inScope(injector, row.scope())) return false;
        if (!CallShape1201.wrap(node, handler, injector, m.group(1), m.group(3), row)) return false;
        counts.atRepaired++;
        counts.notes.add("Mixin " + id + ": the wrapped call " + m.group(2) + m.group(3) + " is " + row.newName() + row.newDesc() + " of "
                + row.newOwner().replace('/', '.') + " in 1.21.1: a wrapper of the new call rebuilds the old operands for the handler");
        return true;
    }

    /** True when every method the injector names is called {@code scope} (a W row limited to that method). */
    private static boolean inScope(AnnotationNode injector, String scope) {
        List<Object> methods = stringList(injector, "method");
        if (methods == null || methods.isEmpty()) return false;
        for (Object o : methods) {
            Matcher sm = o instanceof String text ? SELECTOR.matcher(text) : null;
            if (sm == null || !sm.matches() || !sm.group(2).equals(scope)) return false;
        }
        return true;
    }

    /**
     * The operands a {@code @Redirect}, {@code @WrapOperation} or {@code @WrapWithCondition} handler gets from a call with a W row (an instance call by
     * the row: receiver and arguments, and the {@code Operation} of a wrap), when the index cannot tell (the call's owner is not a game class); else -1.
     */
    private static int callShapeNatural(String injector, AnnotationNode at, String scopeMethod) {
        String target = at == null ? null : string(at, "target");
        Matcher m = target == null ? null : AT_TARGET.matcher(target);
        if (m == null || !m.matches() || m.group(3) == null || !m.group(3).startsWith("(")) return -1;
        CallShape1201.Row row = TargetRemap.callShape(m.group(1), m.group(2), m.group(3));
        if (row == null || row.scope() != null && !row.scope().equals(scopeMethod)) return -1;
        int n = 1 + Type.getArgumentTypes(m.group(3)).length;
        return WRAP_OPERATION.equals(injector) ? n + 1 : n;
    }

    static boolean atProof(AnnotationNode injector, MethodNode handler, String id, HostIndex idx, Counts counts, List<String> hosts) {
        if (injector.values == null) return false;
        boolean changed = false;
        for (int i = 0; i + 1 < injector.values.size(); i += 2) {
            if (!"at".equals(injector.values.get(i))) continue;
            Object v = injector.values.get(i + 1);
            if (v instanceof AnnotationNode single && AT.equals(single.desc)) {
                // @Redirect, @ModifyArg, @ModifyVariable... take one @At, not an array: repaired and pinned the same way; an injector keeps its only point
                changed |= singleAtProof(injector, handler, single, id, idx, counts, hosts);
                continue;
            }
            List<Object> ats = v instanceof List<?> l ? castList(l) : null;
            if (ats == null) continue;
            for (Iterator<Object> it = ats.iterator(); it.hasNext(); ) {
                if (!(it.next() instanceof AnnotationNode at) || !AT.equals(at.desc)) continue;
                if (objectHolderSync(at)) {
                    counts.atRepaired++;
                    counts.notes.add("Mixin " + id + ": ObjectHolderRegistry.applyObjectHolders injection point moved to the end of each RegisterEvent dispatch");
                    changed = true;
                    continue;
                }
                if (pinOrdinal(injector, at, hosts)) {
                    counts.atRepaired++;
                    counts.notes.add("Mixin " + id + ": @At " + string(at, "target") + " pinned to the call 1.20.1 had (1.21.1 added more of it)");
                    changed = true;
                }
                Outcome o = atOutcome(injector.desc, handler, at, idx);
                switch (o.kind) {
                    case EXACT -> counts.atExact++;
                    case REPAIR -> {
                        counts.atRepaired++;
                        counts.notes.add("Mixin " + id + ": @At target repaired for 1.21.1: " + o.selector);
                        setString(at, "target", o.selector);
                        changed = true;
                    }
                    case DEAD -> {
                        counts.atDropped++;
                        counts.notes.add("Mixin " + id + ": injection point dropped: " + o.reason);
                        counts.droppedTargets.add("at	" + (o.target != null ? o.target : string(at, "target")) + "	" + o.reason + "	" + injector.desc.substring(injector.desc.lastIndexOf('/') + 1));
                        it.remove();
                        changed = true;
                    }
                    default -> { }
                }
            }
            if (ats.isEmpty()) setList(injector, "at", ats);
        }
        return changed;
    }

    private static boolean singleAtProof(AnnotationNode injector, MethodNode handler, AnnotationNode at, String id, HostIndex idx, Counts counts, List<String> hosts) {
        boolean changed = false;
        if (objectHolderSync(at)) {
            counts.atRepaired++;
            counts.notes.add("Mixin " + id + ": ObjectHolderRegistry.applyObjectHolders injection point moved to the end of each RegisterEvent dispatch");
            return true;
        }
        if (pinOrdinal(injector, at, hosts)) {
            counts.atRepaired++;
            counts.notes.add("Mixin " + id + ": @At " + string(at, "target") + " pinned to the call 1.20.1 had (1.21.1 added more of it)");
            changed = true;
        }
        Outcome o = atOutcome(injector.desc, handler, at, idx);
        if (o.kind == Kind.EXACT) counts.atExact++;
        else if (o.kind == Kind.REPAIR) {
            counts.atRepaired++;
            counts.notes.add("Mixin " + id + ": @At target repaired for 1.21.1: " + o.selector);
            setString(at, "target", o.selector);
            changed = true;
        }
        return changed;
    }

    /**
     * Forge's {@code GameData.postRegisterEvents} refills the {@code @ObjectHolder} fields after each registry's RegisterEvent
     * ({@code ObjectHolderRegistry.applyObjectHolders}); mods hook that call to fill their own holders (SuperMartijn642 core library's
     * {@code @RegistryEntryAcceptor}). NeoForge has no object holders: the same point is right after the event was dispatched to the mods.
     */
    private static boolean objectHolderSync(AnnotationNode at) {
        if (!"INVOKE".equals(string(at, "value"))) return false;
        String target = string(at, "target");
        if (target == null || !target.endsWith("/ObjectHolderRegistry;applyObjectHolders(Ljava/util/function/Predicate;)V")) return false;
        setString(at, "target", "Lnet/neoforged/fml/ModLoader;postEventWrapContainerInModOrder(Lnet/neoforged/bus/api/Event;)V");
        boolean shifted = false;
        for (int i = 0; i + 1 < at.values.size(); i += 2) {
            if ("shift".equals(at.values.get(i))) {
                at.values.set(i + 1, new String[] {"Lorg/spongepowered/asm/mixin/injection/At$Shift;", "AFTER"});
                shifted = true;
            }
        }
        if (!shifted) at.visitEnum("shift", "Lorg/spongepowered/asm/mixin/injection/At$Shift;", "AFTER");
        return true;
    }

    /** O rows of mixin-targets.tsv: an {@code @At} without an ordinal, in a method where 1.21.1 added calls of its target, gets the 1.20.1 call's ordinal. */
    static boolean pinOrdinal(AnnotationNode injector, AnnotationNode at, List<String> hosts) {
        if (has(at, "ordinal") || hosts == null || hosts.isEmpty()) return false;
        String target = string(at, "target");
        if (target == null) return false;
        List<Object> methods = stringList(injector, "method");
        if (methods == null) return false;
        Integer pinned = null;
        for (Object m : methods) {
            if (!(m instanceof String sel)) continue;
            String name = sel;
            int semi = name.indexOf(';');
            if (name.startsWith("L") && semi > 0) name = name.substring(semi + 1);   // Lowner;name(desc)
            int paren = name.indexOf('(');
            if (paren >= 0) name = name.substring(0, paren);
            for (String host : hosts) {
                Integer o = TargetRemap.pinnedOrdinal(host, name, target);
                if (o == null) continue;
                if (pinned != null && !pinned.equals(o)) return false;   // two methods, two answers: leave it
                pinned = o;
            }
        }
        if (pinned == null) return false;
        at.visit("ordinal", pinned);
        return true;
    }

    private static boolean isDeadByAt(AnnotationNode injector) {
        if (injector.values == null) return false;
        for (int i = 0; i + 1 < injector.values.size(); i += 2) {
            if ("at".equals(injector.values.get(i)) && injector.values.get(i + 1) instanceof List<?> l && l.isEmpty()) return true;
        }
        return false;
    }

    private static Outcome atOutcome(String injector, MethodNode handler, AnnotationNode at, HostIndex idx) {
        Outcome o = atOutcomeInner(injector, handler, at, idx);
        if (o.kind != Kind.DEAD) return o;
        String t = string(at, "target");
        Matcher m = t == null ? null : AT_TARGET.matcher(t);
        return m != null && m.matches() ? o.at(m.group(1) + "." + m.group(2) + (m.group(3) == null ? "" : m.group(3))) : o;
    }

    /**
     * An A row that only renames the called method (same descriptor) also fits an injector whose handler sees the call's arguments: a {@code @ModifyArg}
     * (one argument, by type), or a {@code @WrapOperation} whose parameters before its {@code Operation} are the arguments of a call of the same kind
     * as the new one (static: the arguments; instance: the receiver, then the arguments). 1.20.1 {@code ItemStack.isSameItemSameTags(a, b)} is 1.21.1
     * {@code isSameItemSameComponents(a, b)}.
     */
    private static boolean sameShapeCall(String injector, MethodNode handler, String owner, String oldDesc, String moved, HostIndex idx) {
        String newDesc = moved.substring(moved.indexOf('('));
        if (!newDesc.equals(oldDesc)) return false;
        if (injector.equals("Lorg/spongepowered/asm/mixin/injection/ModifyArg;")) return true;
        if (!injector.equals(WRAP_OPERATION)) return false;
        Boolean isStatic = idx.isStatic(owner, moved.substring(0, moved.indexOf('(')), newDesc);
        if (isStatic == null) return false;
        Type[] ha = Type.getArgumentTypes(handler.desc);
        int op = -1;
        for (int i = 0; i < ha.length; i++) if (ha[i].getSort() == Type.OBJECT && ha[i].getInternalName().equals("com/llamalad7/mixinextras/injector/wrapoperation/Operation")) { op = i; break; }
        return op == Type.getArgumentTypes(oldDesc).length + (isStatic ? 0 : 1);
    }

    private static Outcome atOutcomeInner(String injector, MethodNode handler, AnnotationNode at, HostIndex idx) {
        String kind = string(at, "value");
        String target = string(at, "target");
        if (kind == null || target == null) return Outcome.KEEP;
        boolean call = kind.equals("INVOKE") || kind.equals("INVOKE_ASSIGN");
        boolean field = kind.equals("FIELD");
        if (!call && !field) return Outcome.KEEP;
        Matcher m = AT_TARGET.matcher(target);
        if (!m.matches()) return Outcome.KEEP;
        String owner = m.group(1);
        String name = m.group(2);
        String rest = m.group(3);
        if (unmappedOrSynthetic(name)) return Outcome.KEEP;
        String standIn = call && rest != null && rest.startsWith("(") ? TargetRemap.standInCall(owner, name, rest) : null;
        if (standIn != null) {
            return STAND_IN_CALL_OK.contains(injector) ? Outcome.repair(standIn, List.of())
                    : Outcome.dead("call " + name + rest + " is made by the layer's stand-in as a static call (" + standIn + ") and this injector mirrors its receiver");
        }
        boolean mc = owner.startsWith("net/minecraft/") || owner.startsWith("com/mojang/blaze3d/") || owner.startsWith("net/neoforged/neoforge/");
        if (!mc) return Outcome.KEEP;
        if (!idx.hasClass(owner)) return Outcome.dead("class " + owner.replace('/', '.') + " does not exist in 1.21.1 (@At target " + name + ")");
        if (field) {
            Boolean has = idx.hasField(owner, name);
            return Boolean.FALSE.equals(has) ? Outcome.dead("field " + name + " does not exist in " + owner.replace('/', '.') + " (1.21.1)") : Outcome.EXACT;
        }
        if (rest == null || !rest.startsWith("(")) return Outcome.KEEP;
        String moved = TargetRemap.at(owner, name, rest);
        String movedOwner = moved == null ? owner : TargetRemap.atOwner(owner, name, rest);
        if (moved != null && AT_SELECTOR_ONLY.contains(injector)) {
            // a handler that takes the call's value (@ModifyExpressionValue) needs the value of the old type
            if (!injector.equals(INJECT) && !injector.equals(MODIFY_VARIABLE)
                    && !Type.getReturnType(rest).equals(Type.getReturnType(moved.substring(moved.indexOf('(')))))
                return Outcome.dead("call " + name + rest + " is " + moved + " in 1.21.1, whose value has another type than this injector's handler takes");
            return Outcome.repair("L" + movedOwner + ";" + moved, List.of());
        }
        if (moved != null && movedOwner.equals(owner) && sameShapeCall(injector, handler, owner, rest, moved, idx))
            return Outcome.repair("L" + owner + ";" + moved, List.of());
        HostIndex.Lookup lk = idx.methods(owner, name);
        if (lk == null) return Outcome.KEEP;
        if (lk.gone()) return Outcome.dead("method " + name + " does not exist in " + owner.replace('/', '.') + " (1.21.1)");
        if (lk.chain().contains(rest)) return Outcome.EXACT;
        if (!lk.chainComplete()) return Outcome.KEEP;
        List<String> c = additions(rest, lk.chain());
        if (c.size() != 1) return Outcome.dead("call " + name + rest + " has another signature in 1.21.1 and no overload is the old one with parameters added");
        String newTarget = "L" + owner + ";" + name + c.get(0);
        if (AT_SELECTOR_ONLY.contains(injector)) return Outcome.repair(newTarget, List.of());
        return Outcome.dead("call " + name + rest + " gained parameters in 1.21.1 and the handler of this injector mirrors the call");
    }

    // ---- helpers ------------------------------------------------------------------------------------------------------------

    /** The injector annotations of a handler (visible and invisible). */
    static List<AnnotationNode> injectorAnnotations(MethodNode m) {
        List<AnnotationNode> out = new ArrayList<>();
        for (List<AnnotationNode> l : Arrays.asList(m.invisibleAnnotations, m.visibleAnnotations)) {
            if (l != null) for (AnnotationNode a : l) if (INJECTORS.contains(a.desc)) out.add(a);
        }
        return out;
    }

    private static boolean hasMixinAnnotation(MethodNode m) {
        for (List<AnnotationNode> l : Arrays.asList(m.invisibleAnnotations, m.visibleAnnotations)) {
            if (l != null) for (AnnotationNode a : l) if (a.desc.startsWith("Lorg/spongepowered/asm/mixin/") || a.desc.startsWith("Lcom/llamalad7/mixinextras/")) {
                if (!a.desc.equals("Lorg/spongepowered/asm/mixin/Unique;")) return true;
            }
        }
        return false;
    }

    private static boolean referenced(ClassNode node, MethodNode target) {
        for (MethodNode m : node.methods) {
            if (m == target) continue;
            for (AbstractInsnNode in = m.instructions.getFirst(); in != null; in = in.getNext()) {
                if (in instanceof MethodInsnNode mi && mi.owner.equals(node.name) && mi.name.equals(target.name) && mi.desc.equals(target.desc)) return true;
                if (in instanceof InvokeDynamicInsnNode d) {
                    for (Object arg : d.bsmArgs) {
                        if (arg instanceof Handle h && h.getOwner().equals(node.name) && h.getName().equals(target.name) && h.getDesc().equals(target.desc)) return true;
                    }
                }
            }
        }
        return false;
    }

    private static String describe(List<ParamAlignment.Insert> ins) {
        StringBuilder sb = new StringBuilder();
        for (ParamAlignment.Insert i : ins) {
            if (sb.length() > 0) sb.append(", ");
            sb.append(Type.getType(i.desc()).getClassName()).append(" at ").append(i.index());
        }
        return sb.toString();
    }

    private static String paramText(List<Type> types) {
        StringBuilder sb = new StringBuilder("(");
        for (int i = 0; i < types.size(); i++) sb.append(i > 0 ? ", " : "").append(types.get(i).getClassName());
        return sb.append(')').toString();
    }

    private static String simple(String desc) {
        return desc;
    }

    @SuppressWarnings("unchecked")
    private static List<Object> castList(List<?> l) {
        return (List<Object>) l;
    }

    /** The mutable list value of an annotation key, or null (a single string is turned into a list). */
    private static List<Object> stringList(AnnotationNode a, String key) {
        if (a.values == null) return null;
        for (int i = 0; i + 1 < a.values.size(); i += 2) {
            if (!key.equals(a.values.get(i))) continue;
            Object v = a.values.get(i + 1);
            if (v instanceof List<?> l) return castList(l);
            if (v instanceof String s) {
                List<Object> l = new ArrayList<>(List.of(s));
                a.values.set(i + 1, l);
                return l;
            }
        }
        return null;
    }

    private static void setValue(AnnotationNode a, String key, Object value) {
        for (int i = 0; i + 1 < a.values.size(); i += 2) if (key.equals(a.values.get(i))) {
            a.values.set(i + 1, value);
            return;
        }
        a.values.addAll(List.of(key, value));
    }

    private static void setList(AnnotationNode a, String key, List<Object> value) {
        for (int i = 0; i + 1 < a.values.size(); i += 2) if (key.equals(a.values.get(i))) a.values.set(i + 1, value);
    }

    private static boolean has(AnnotationNode a, String key) {
        if (a.values == null) return false;
        for (int i = 0; i + 1 < a.values.size(); i += 2) if (key.equals(a.values.get(i))) return true;
        return false;
    }

    private static String string(AnnotationNode a, String key) {
        if (a.values == null) return null;
        for (int i = 0; i + 1 < a.values.size(); i += 2) {
            if (!key.equals(a.values.get(i))) continue;
            Object v = a.values.get(i + 1);
            if (v instanceof String s) return s;
            if (v instanceof String[] e && e.length == 2) return e[1];
        }
        return null;
    }

    private static void setString(AnnotationNode a, String key, String value) {
        for (int i = 0; i + 1 < a.values.size(); i += 2) if (key.equals(a.values.get(i))) a.values.set(i + 1, value);
    }
}
