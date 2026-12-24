package org.kylepitcock.legacyconnector.loader.transform.mixin1201;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * Vanilla methods whose parameters 1.21.1 reordered, removed or retyped, so that an {@code @Inject} into them cannot be repaired by adding parameters to
 * the handler (see {@link InjectionRepair}). {@code mixin-targets.tsv} names the old signature, the new one and, per old parameter, where its value comes
 * from; the repair then gives the mod's handler a thin 1.21.1-shaped wrapper that builds the old arguments and calls the original handler, and moves the
 * injector annotation to the wrapper. The same table renames {@code @At(target)} calls ({@code A} rows).
 *
 * <pre>
 * M  owner  name  oldDescriptor  newDescriptor  argmap
 * A  owner  name  oldDescriptor  newName  newDescriptor
 * R  owner  oldName  newName       (a method 1.21.1 renamed; with no M row the selector just takes the new name, the descriptor must be unchanged; applies to subclasses)
 * K  owner  &lt;init&gt;  oldDescriptor  newName   (a constructor 1.21.1 no longer has, whose work point the layer's own mixin puts back as the method newName
 *                                   with the same descriptor and the same receiver, called where 1.21.1 makes the object: an @Inject into that constructor
 *                                   overload targets newName instead; 1.18.2 Beardifier(StructureManager, ChunkAccess) is built by a static factory since 1.19)
 * C  owner  name  newOwner  localType   (a method that moved to another class, 1.19 WorldStem.load to WorldLoader.load: a mixin whose only target is owner
 *                                   and whose injectors all select name, without shadows, accessors or overwrites, targets newOwner instead. localType: the
 *                                   one local type the new method stores exactly once (checked against the 1.21.1 bytecode by MovedMixinTargets1201Test); a
 *                                   @ModifyVariable of another type, or with an ordinal, index or name, could hook another local: that mixin is dropped)
 * </pre>
 * argmap: one token per old parameter, comma separated: an index into the new parameters, {@code this} (the new target instance, for a static method
 * that became an instance method of one of its parameters' classes: 1.20 {@code NbtUtils.update(fixer, type, tag, ..)} is {@code type.update(fixer, tag, ..)}), {@code Class.method@N} (static helper of the migrate package taking
 * new parameter N and answering the old parameter; {@code Class.method@N+M} takes several, in that order) or {@code Class.method@} (static helper with no argument). The callback parameter of the handler follows
 * unchanged. Optional 7th column: the old return type (the new target returns void, or another value type: then the flags {@code retOld} and {@code retNew} adapt it,
 * see {@link Entry#valueAdapted()}; an {@code @Inject} handler gets a {@code CallbackInfoReturnable} of the old type, a MixinExtras {@code @ModifyReturnValue}
 * handler is wrapped in the conversion). Optional 8th column, comma separated flags:
 * {@code instance} (the old target was static, the new one is an instance method: the wrapper is an instance method calling the static handler) and
 * {@code voidCancel=Class.method} (see {@link Entry#voidCancel()}) and
 * {@code cancel=Class.method@N} (after the handler, a static helper taking the callback and new parameter N; it undoes what the caller of the new target
 * still does when the handler cancelled, such as adding the projectile a cancelled {@code shootProjectile} was handed) and
 * {@code expr<p>=<VALUE>@<target>@<ordinal>} (where the new method takes the value of old parameter {@code p}, see {@link Entry#expression}) and
 * {@code rewrap<p>=Class.method} (how a replaced value of old parameter {@code p} goes back into the new parameter it is rebuilt from, see {@link Entry#rewrap}) and
 * {@code rewrapSelf<p>=Class.method} (the same, with a helper that also takes the target instance, see {@link Entry#rewrapSelf}) and
 * {@code name=<newName>} (the new target's name, for this old descriptor only, see {@link Entry#newName}) and
 * {@code overwriteOnly} (see {@link Entry#overwriteOnly()}) and
 * {@code sameLocals=<descriptor>[+<descriptor>...]} (see {@link Entry#sameLocals}) and
 * {@code paramLocals=<descriptor>[+<descriptor>...]} (see {@link Entry#paramLocals}).
 */
public final class TargetRemap {
    /** argmap token: the old parameter is the new target instance (cast to the old parameter's type); needs an instance wrapper. */
    static final String THIS = "this";
    /** A method target: its new descriptor and the old parameters' sources. */
    public record Entry(String newDesc, List<String> argMap, String oldReturn, List<String> flags) {
        public Entry(String newDesc, List<String> argMap, String oldReturn) {
            this(newDesc, argMap, oldReturn, List.of());
        }

        /** The old target was static and the new one is not. */
        public boolean instance() {
            return flags.contains("instance");
        }

        /**
         * The row moves only an {@code @Overwrite}: an old parameter is rebuilt by using up a new one (a {@code Stream} the original body would read: 1.21
         * {@code EnchantmentHelper.selectEnchantment} takes the candidate enchantments, 1.20.1 a treasure flag). An overwrite replaces that body, so the
         * new parameter is free to read; a wrapper for an injector would leave the original an emptied stream, so injectors into the target are not
         * wrapped (they drop, as without the row).
         */
        public boolean overwriteOnly() {
            return flags.contains("overwriteOnly");
        }

        /**
         * The new body stores the old one's locals, in the same order, at the points a locals-capturing handler may hook (the method moved with its body,
         * only its parameters changed): such handlers get a wrapper that passes the captured locals on. Without the flag they are not wrapped.
         */
        public boolean keepsLocals() {
            return flags.contains("locals");
        }

        /**
         * {@code sameLocals=F+I}: the old body's parameters and locals of these types are the new body's first ones of that type, in the same order (an
         * old parameter the row derives is a local the new body stores first: 1.21.1's LevelRenderer.renderLevel stores the partial tick its DeltaTracker
         * gives, then the render distance, as 1.16-1.20's took the partial tick and stored the render distance), so a {@code @ModifyVariable} selecting a
         * value of such a type by ordinal selects the same variable in the new method.
         */
        public boolean sameLocals(Type type) {
            for (String f : flags) {
                if (!f.startsWith("sameLocals=")) continue;
                for (String d : f.substring("sameLocals=".length()).split("\\+")) if (d.equals(type.getDescriptor())) return true;
            }
            return false;
        }

        /**
         * {@code paramLocals=Z+I}: the variables of these types follow the argmap: an old parameter the row passes on (an index token) is the same
         * variable in the new method, one the row derives or drops is gone, and the body's own variables of that type keep their order after the
         * parameters (Forge 1.19.2's {@code ModelBlockRenderer.tesselateBlock(.., queryModelSpecificData)} lost its last boolean parameter: the
         * ambient-occlusion flag it stored next is boolean ordinal 1 in 1.21.1, not 2). Unlike {@link #sameLocals}, which keeps every ordinal.
         */
        public boolean paramLocals(Type type) {
            for (String f : flags) {
                if (!f.startsWith("paramLocals=")) continue;
                for (String d : f.substring("paramLocals=".length()).split("\\+")) if (d.equals(type.getDescriptor())) return true;
            }
            return false;
        }

        /** The new parameter index that old parameter {@code p} is passed on as (an index token), or -1 when the row derives or drops it. */
        public int passedAs(int p) {
            if (p < 0 || p >= argMap.size()) return -1;
            String tok = argMap.get(p).trim();
            if (tok.isEmpty() || !tok.chars().allMatch(Character::isDigit)) return -1;
            return Integer.parseInt(tok);
        }

        /**
         * {@code name=<newName>}: the new target also has another name, for this old descriptor only (1.16-1.19's {@code InventoryScreen.renderEntityInInventory(x,
         * y, scale, mouseX, mouseY, entity)} is 1.20's {@code renderEntityInInventoryFollowsMouse}, while 1.21.1 still has a {@code renderEntityInInventory}
         * of another meaning, so no {@code R} row can rename the name for every descriptor). Null when the name stays.
         */
        public String newName() {
            return flag("name=");
        }

        /** The {@code cancel=} helper token ({@code Class.method@N}), or null. */
        public String cancelHook() {
            for (String f : flags) if (f.startsWith("cancel=")) return f.substring(7);
            return null;
        }

        /** True when the old target returned a value and the new one returns void: the handler's {@code CallbackInfoReturnable} is rebuilt from the {@code CallbackInfo}. */
        public boolean returnConverted() {
            return !oldReturn.isEmpty() && Type.getReturnType(newDesc).getSort() == Type.VOID;
        }

        /**
         * True when old and new target both return a value but of another type ({@code double} to {@code Vec3}): the 7th column names the old type and the flags
         * {@code retOld=Class.method} (new value to old, {@code Object -> Object}) and {@code retNew=Class.method} (old value and the new original, {@code (Object, Object) -> Object}).
         */
        public boolean valueAdapted() {
            return !oldReturn.isEmpty() && Type.getReturnType(newDesc).getSort() != Type.VOID && retOld() != null && retNew() != null;
        }

        public String retOld() {
            return flag("retOld=");
        }

        public String retNew() {
            return flag("retNew=");
        }

        /**
         * {@code breakAt=<call>}: what the old target's boolean result decided ("the item broke", the caller then removed it) the new target does itself, at that
         * call ({@code Lnet/minecraft/world/item/ItemStack;shrink(I)V}). A TAIL / RETURN handler of the old target runs just before it with the answer {@code true}
         * preset; answering {@code false} skips the call and the rest of the target, as the old caller skipped it.
         */
        public String breakAt() {
            return flag("breakAt=");
        }

        /** The descriptor stayed, the meaning of an argument changed: the handler gets the argmap's adapted value through a wrapper. */
        public boolean adapt() {
            return flags.contains("adapt");
        }

        /**
         * {@code onlyIf=Class.method@N}: the handler runs only when the static {@code (new argument N)Z} test answers true. For a new target that also runs
         * where the old one never ran (1.21.1 {@code ArrowItem.isInfinite} takes any LivingEntity; 1.20.1 asked it for players only): elsewhere the target
         * keeps vanilla's result, as before. Several tests joined by {@code &} must all answer true. {@code Class.method@} (no argument) is a static
         * {@code ()Z} test: what the old argument carried is known only around some callers (the player using a lead on {@code Mob.canBeLeashed}).
         */
        public String onlyIf() {
            return flag("onlyIf=");
        }

        /**
         * {@code voidCancel=Class.method}: the old target returned nothing, the new one answers a value ({@code MobEffect.applyEffectTick} answers whether the
         * effect stays). The handler gets the new {@code CallbackInfoReturnable} as its {@code CallbackInfo}; after it, the static {@code (CallbackInfoReturnable)V}
         * helper sets the value a cancel of the old target meant (a cancel alone would answer the type's default). Without the flag such a handler is not moved.
         */
        public String voidCancel() {
            return flag("voidCancel=");
        }

        /** The old parameters were supertypes of the new ones ({@code FriendlyByteBuf} became {@code RegistryFriendlyByteBuf}): the new argument is passed as it is. */
        public boolean narrowed() {
            return flags.contains("narrowed");
        }

        /**
         * {@code expr<p>=<VALUE>@<target>@<ordinal>}: old parameter {@code p}, which the new method no longer takes, is in it the value of that expression
         * ({@code INVOKE} of a call, {@code NEW} of a class), the place where the new method takes the value the old parameter carried (checked against
         * the 1.21.1 bytecode). A {@code @ModifyVariable} at the head of that parameter then becomes a {@code @ModifyExpressionValue} of it, so what the
         * handler answers is the value the method goes on with. Null without such a flag.
         */
        public String[] expression(int p) {
            String v = flag("expr" + p + "=");
            if (v == null) return null;
            String[] parts = v.split("@", -1);
            if (parts.length != 3 || !(parts[0].equals("INVOKE") || parts[0].equals("NEW")) || parts[1].isEmpty()) return null;
            try {
                Integer.parseInt(parts[2]);
            } catch (NumberFormatException ex) {
                return null;
            }
            return parts;
        }

        /**
         * Set by the repair, not by the table ({@code capture=N}): a {@code @Redirect} handler that takes the call's {@code N} values and then captures
         * old parameters of the target ({@link #wrapCapture}); -1 otherwise.
         */
        public int capture() {
            String v = flag("capture=");
            return v == null ? -1 : Integer.parseInt(v);
        }

        /** This entry for a {@code @Redirect} handler whose first {@code natural} parameters are the call's own values (see {@link #capture}). */
        public Entry capturing(int natural) {
            List<String> f = new ArrayList<>(flags);
            f.add("capture=" + natural);
            return new Entry(newDesc, argMap, oldReturn, List.copyOf(f));
        }

        /**
         * {@code rewrap<p>=Class.method}: old parameter {@code p} is rebuilt from new parameter {@code N} (argmap {@code Helper.method@N}), which carries the
         * value on to every use (the partial tick in a {@code DeltaTracker}, the colour channels in a packed colour). The static helper
         * {@code (NewType current, OldType replaced) -> NewType} gives the new parameter holding a replaced value, so a {@code @ModifyVariable} at the
         * head of the old parameter modifies the new one ({@link TargetRemap#rewrapWrapper}). Null without such a flag.
         */
        public String rewrap(int p) {
            return flag("rewrap" + p + "=");
        }

        /**
         * {@code rewrapSelf<p>=Class.method}: as {@link #rewrap}, for a new parameter that is rebuilt from the replaced value together with the target
         * instance (a destination level becomes a whole {@code DimensionTransition} for that entity). The static helper is
         * {@code (Object self, NewType current, OldType replaced) -> NewType}; only an instance handler gets the wrapper. Null without such a flag.
         */
        public String rewrapSelf(int p) {
            return flag("rewrapSelf" + p + "=");
        }

        /**
         * {@code answer<p>=Class.method}: old parameter {@code p} has no new parameter or expression that carries it (looting in
         * {@code dropCustomDeathLoot}); the static helper {@code (OldType read, OldType answer) -> void} takes what a {@code @ModifyVariable} at the
         * head of it answered, and the layer applies it where 1.21.1 uses the value ({@link TargetRemap#headCaptureWrapper}). Null without such a flag.
         */
        public String answer(int p) {
            return flag("answer" + p + "=");
        }

        /** The new parameter old parameter {@code p} is rebuilt from ({@code Helper.method@N}), or -1. */
        public int source(int p) {
            if (p < 0 || p >= argMap.size()) return -1;
            String tok = argMap.get(p).trim();
            int at = tok.indexOf('@');
            if (at < 0) return -1;
            try {
                return Integer.parseInt(tok.substring(at + 1));
            } catch (NumberFormatException e) {
                return -1;
            }
        }

        /** The type of an {@link #expression} value: the call's return type, or the class a {@code NEW} makes. */
        public static Type expressionType(String[] expression) {
            if (expression[0].equals("NEW")) return Type.getObjectType(expression[1]);
            int paren = expression[1].indexOf('(');
            return paren < 0 ? null : Type.getReturnType(expression[1].substring(paren));
        }

        private String flag(String prefix) {
            for (String f : flags) if (f.startsWith(prefix)) return f.substring(prefix.length());
            return null;
        }
    }

    /** {@code atNew} of an {@code S} row that moves the injection to the head of the new method. */
    static final String HEAD = "HEAD";
    private static final Map<String, Entry> METHODS = new HashMap<>();
    private static final Map<String, String[]> AT = new HashMap<>();
    private static final Map<String, String> RENAMED = new HashMap<>();
    /** {@code S} rows (see {@link #scoped}). */
    private static final List<Scoped> SCOPED = new ArrayList<>();

    /**
     * An {@code S} row: an injection into {@code owner.name+oldDesc} whose {@code @At} target starts with {@code atPrefix} moves, selector and
     * injection point together, to {@code newName+newDesc} at {@code atNew}. For a method 1.21.1 replaced by another overload of a different name
     * where the same call (with the same argument at the same index) happens: one injection at a time, so the other overloads of the old name keep
     * their own proof.
     */
    public record Scoped(String owner, String name, String oldDesc, String newName, String newDesc, String atPrefix, String atNew, String ordinal,
            String newLocals, int[] captureMap, Integer oldOrdinal, String shift, List<String> fromParams, String headIf) {
        public Scoped(String owner, String name, String oldDesc, String newName, String newDesc, String atPrefix, String atNew) {
            this(owner, name, oldDesc, newName, newDesc, atPrefix, atNew, null, null, null, null, null, null, null);
        }

        /** The point the row moves to is the head of the new method ({@code atNew} {@code HEAD}). */
        public boolean head() {
            return HEAD.equals(atNew);
        }

        /**
         * Optional columns 8-10 of an {@code S} row: the new point's {@code ordinal} ("-": none; empty: kept), then the types of the new method's locals at
         * that point in capture order (a descriptor {@code (...)V}) and, per local the old handler captures, its index among them (comma separated): the
         * new body stores more locals before the old ones there, and a locals-capturing handler gets the ones it had through its wrapper.
         * Columns 11-12: the old point's ordinal the row is for ("" or "-": any; one call of several that 1.21.1 replaced with different ones), and the new
         * point's {@code shift} (BEFORE/AFTER; "": kept): a marker placed before a block that 1.21.1 builds in one call and one placed after it.
         * A row whose {@code atNew} is {@code HEAD} moves the injection to the head of the new method (1.21.1 hands the method what the old one built
         * at the old point, the crossbow's projectile): column 10 then gives, per local the old handler captured, where its value comes from, in the
         * argmap tokens of {@code M} rows over the new method's parameters ({@code N}, {@code Class.method@N}, {@code Class.method@N+M},
         * {@code Class.method@}), and column 9 may hold tests ({@code Class.method@N}, joined by {@code &}) that must all hold for the handler to run (the
         * old point was on one branch only: the arrow, not the firework rocket).
         */
        static Scoped parse(String[] f) {
            String ordinal = f.length > 8 && !f[8].isBlank() ? f[8].trim() : null;
            if (HEAD.equals(f[7].trim())) {
                List<String> from = f.length > 10 && !f[10].isBlank() ? List.of(f[10].trim().split(",")) : List.of();
                return new Scoped(f[1].trim(), f[2].trim(), f[3].trim(), f[4].trim(), f[5].trim(), f[6].trim(), HEAD, null, null, null,
                        f.length > 11 && !f[11].isBlank() && !f[11].trim().equals("-") ? Integer.valueOf(f[11].trim()) : null, null, from,
                        f.length > 9 && !f[9].isBlank() ? f[9].trim() : null);
            }
            String locals = f.length > 10 && !f[9].isBlank() ? f[9].trim() : null;
            int[] map = null;
            if (locals != null) {
                String[] parts = f[10].trim().split(",");
                map = new int[parts.length];
                for (int i = 0; i < parts.length; i++) map[i] = Integer.parseInt(parts[i].trim());
            }
            Integer oldOrdinal = f.length > 11 && !f[11].isBlank() && !f[11].trim().equals("-") ? Integer.valueOf(f[11].trim()) : null;
            String shift = f.length > 12 && !f[12].isBlank() ? f[12].trim() : null;
            return new Scoped(f[1].trim(), f[2].trim(), f[3].trim(), f[4].trim(), f[5].trim(), f[6].trim(), f[7].trim(), ordinal, locals, map, oldOrdinal, shift, null, null);
        }
    }

    /**
     * Column 14 of an {@code S} row, {@code argsOnly=T:Helper.method[;...]}: a moved handler's {@code @Local(argsOnly = true)} of type {@code T} named a
     * parameter of the old method that the new one does not have; the helper ({@code ()T}) gives its value at the new point.
     */
    private static final Map<Scoped, String> ARGS_ONLY = new java.util.IdentityHashMap<>();

    /** The {@code argsOnly} sources of an {@code S} row ({@code T:Helper.method}, {@code ;}-separated), or null. */
    public static synchronized String argsOnlySources(Scoped s) {
        return ARGS_ONLY.get(s);
    }

    /**
     * Re-signs {@code handler} without its parameter {@code p}, which becomes a variable of the body set from {@code helper} ({@code ()T}, static) on entry:
     * the later parameters and variables move down by its width, its parameter annotations and name go. False (nothing changed) when the body has local
     * variable type annotations, which would need the same move.
     */
    @SuppressWarnings("unchecked")
    public static boolean replaceParameter(MethodNode handler, int p, String helper) {
        if (handler.visibleLocalVariableAnnotations != null && !handler.visibleLocalVariableAnnotations.isEmpty()
                || handler.invisibleLocalVariableAnnotations != null && !handler.invisibleLocalVariableAnnotations.isEmpty()) return false;
        Type[] args = Type.getArgumentTypes(handler.desc);
        if (p < 0 || p >= args.length) return false;
        boolean isStatic = (handler.access & Opcodes.ACC_STATIC) != 0;
        int slot = isStatic ? 0 : 1;
        for (int i = 0; i < p; i++) slot += args[i].getSize();
        int width = args[p].getSize();
        int used = isStatic ? 0 : 1;
        for (Type a : args) used += a.getSize();
        for (org.objectweb.asm.tree.AbstractInsnNode in = handler.instructions.getFirst(); in != null; in = in.getNext()) {
            if (in instanceof VarInsnNode v) used = Math.max(used, v.var + (v.getOpcode() == Opcodes.LLOAD || v.getOpcode() == Opcodes.DLOAD
                    || v.getOpcode() == Opcodes.LSTORE || v.getOpcode() == Opcodes.DSTORE ? 2 : 1));
            else if (in instanceof org.objectweb.asm.tree.IincInsnNode i) used = Math.max(used, i.var + 1);
        }
        // the parameter's slot, freed by the move, goes after the last variable: the body's variables end at max - width after it
        int fresh = Math.max(handler.maxLocals, used) - width;
        final int s0 = slot;
        java.util.function.IntUnaryOperator move = v -> v == s0 ? fresh : v > s0 ? v - width : v;
        for (org.objectweb.asm.tree.AbstractInsnNode in = handler.instructions.getFirst(); in != null; in = in.getNext()) {
            if (in instanceof VarInsnNode v) v.var = move.applyAsInt(v.var);
            else if (in instanceof org.objectweb.asm.tree.IincInsnNode i) i.var = move.applyAsInt(i.var);
        }
        if (handler.localVariables != null) for (org.objectweb.asm.tree.LocalVariableNode l : handler.localVariables) l.index = move.applyAsInt(l.index);
        InsnList head = new InsnList();
        int dot = helper.lastIndexOf('.');
        String cls = helper.substring(0, dot);
        if (!cls.contains("/")) cls = HELPER_PACKAGE + cls;
        head.add(new MethodInsnNode(Opcodes.INVOKESTATIC, cls, helper.substring(dot + 1), "()" + args[p].getDescriptor(), false));
        head.add(new VarInsnNode(args[p].getOpcode(Opcodes.ISTORE), fresh));
        handler.instructions.insert(head);
        List<Type> rest = new ArrayList<>(List.of(args));
        rest.remove(p);
        handler.desc = Type.getMethodDescriptor(Type.getReturnType(handler.desc), rest.toArray(new Type[0]));
        handler.signature = null;
        if (handler.parameters != null && p < handler.parameters.size()) handler.parameters.remove(p);
        handler.invisibleParameterAnnotations = without(handler.invisibleParameterAnnotations, p, args.length);
        handler.visibleParameterAnnotations = without(handler.visibleParameterAnnotations, p, args.length);
        handler.invisibleAnnotableParameterCount = 0;
        handler.visibleAnnotableParameterCount = 0;
        handler.maxStack = Math.max(handler.maxStack, width);
        if (handler.maxLocals > 0) handler.maxLocals = Math.max(handler.maxLocals, fresh + width);
        return true;
    }

    @SuppressWarnings("unchecked")
    private static List<AnnotationNode>[] without(List<AnnotationNode>[] all, int p, int count) {
        if (all == null) return null;
        List<AnnotationNode>[] out = (List<AnnotationNode>[]) new List<?>[count - 1];
        for (int i = 0, j = 0; i < count; i++) {
            if (i == p) continue;
            out[j++] = i < all.length ? all[i] : null;
        }
        return out;
    }

    /** Injectors moved by an {@code S} row that remaps their captured locals ({@link Scoped#captureMap}); read by {@link #wrap}. */
    private static final Map<AnnotationNode, Scoped> CAPTURES = java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());

    /** Records that {@code annotation}'s captured locals follow {@code s}'s capture map. */
    public static void captureAt(AnnotationNode annotation, Scoped s) {
        if (s.captureMap() != null || s.fromParams() != null && !s.fromParams().isEmpty()) CAPTURES.put(annotation, s);
    }

    /** The {@code S} row for an injection into {@code owner.name+desc} at {@code atTarget}, or null. */
    public static synchronized Scoped scoped(String owner, String name, String desc, String atTarget) {
        return scoped(owner, name, desc, atTarget, null);
    }

    /**
     * As {@link #scoped(String, String, String, String)} for a point with {@code ordinal} (null: none); a row for one old ordinal fits only that one. A
     * target written {@code owner.name(...)} (Mixin's other form) matches as {@code Lowner;name(...)}.
     */
    public static synchronized Scoped scoped(String owner, String name, String desc, String atTarget, Integer ordinal) {
        load();
        if (atTarget == null) return null;
        String t = atTarget.startsWith("L") || atTarget.indexOf('.') < 0 || atTarget.indexOf('.') > atTarget.indexOf('(') && atTarget.indexOf('(') >= 0 ? atTarget
                : "L" + atTarget.substring(0, atTarget.indexOf('.')) + ";" + atTarget.substring(atTarget.indexOf('.') + 1);
        for (Scoped s : SCOPED) {
            if (!s.owner.equals(owner) || !s.name.equals(name) || !s.oldDesc.equals(desc) || !t.startsWith(s.atPrefix)) continue;
            if (s.oldOrdinal != null && !s.oldOrdinal.equals(ordinal)) continue;
            return s;
        }
        return null;
    }

    /**
     * Every {@code S} row for that point, in table order: one 1.20.1 call may have a row that moves an {@code @Inject} inside the method and another that
     * moves a {@code @Redirect} of the call into a put-back method.
     */
    public static synchronized List<Scoped> scopedAll(String owner, String name, String desc, String atTarget) {
        return scopedAll(owner, name, desc, atTarget, null);
    }

    /** As {@link #scoped(String, String, String, String, Integer)}, every matching row; a null {@code desc} matches every old descriptor. */
    public static synchronized List<Scoped> scopedAll(String owner, String name, String desc, String atTarget, Integer ordinal) {
        load();
        List<Scoped> out = new ArrayList<>();
        if (atTarget == null) return out;
        String t = atTarget.startsWith("L") || atTarget.indexOf('.') < 0 || atTarget.indexOf('.') > atTarget.indexOf('(') && atTarget.indexOf('(') >= 0 ? atTarget
                : "L" + atTarget.substring(0, atTarget.indexOf('.')) + ";" + atTarget.substring(atTarget.indexOf('.') + 1);
        for (Scoped s : SCOPED) {
            if (!s.owner.equals(owner) || !s.name.equals(name) || desc != null && !s.oldDesc.equals(desc) || !t.startsWith(s.atPrefix)) continue;
            if (s.oldOrdinal != null && !s.oldOrdinal.equals(ordinal)) continue;
            out.add(s);
        }
        return out;
    }

    /** {@code E} rows: methods the layer's own mixins put back on a 1.21.1 class ("owner.name" to "desc" or "desc static"). */
    private static final Map<String, List<String>> EMULATED = new HashMap<>();

    /** {@code E} rows: the access the layer's mixin gives each put-back method ("owner.name" + desc to public, protected, package, private or layer). */
    private static final Map<String, String> EMULATED_ACCESS = new HashMap<>();

    /**
     * The access of a method the layer's mixin puts back on {@code owner} ({@code E} row): "public", "protected", "package", "private" or "layer" (the
     * layer's own method); null when {@code owner.name+desc} is not a put-back method or its row names none.
     */
    public static synchronized String emulatedAccess(String owner, String name, String desc) {
        load();
        return EMULATED_ACCESS.get(owner + "." + name + desc);
    }

    /**
     * Descriptors of {@code owner.name} that the layer's mixins add to the 1.21.1 class ({@code E} rows: 1.20.1 methods 1.21.1 removed, put back so that mods'
     * injections into them still have a target); empty when none.
     */
    public static synchronized List<String> emulated(String owner, String name) {
        load();
        List<String> out = new ArrayList<>();
        for (String d : EMULATED.getOrDefault(owner + "." + name, List.of())) out.add(d.split(" ")[0]);
        return out;
    }

    /** True/false when {@code owner.name+desc} is an emulated method (static or not), null when it is not one. */
    public static synchronized Boolean emulatedStatic(String owner, String name, String desc) {
        load();
        for (String d : EMULATED.getOrDefault(owner + "." + name, List.of())) if (d.split(" ")[0].equals(desc)) return d.endsWith(" static");
        return null;
    }

    /** The 1.21.1 name of a method 1.21.1 renamed ({@code R} rows), else {@code name}. */
    public static synchronized String renamed(String owner, String name) {
        load();
        return RENAMED.getOrDefault(owner + "." + name, name);
    }

    /** As {@link #renamed(String, String)}; a row of an ancestor ({@code Entity}) applies to every subclass. */
    public static synchronized String renamed(String owner, String name, List<String> ancestors) {
        String n = renamed(owner, name);
        if (!n.equals(name)) return n;
        for (String a : ancestors) {
            n = RENAMED.getOrDefault(a + "." + name, name);
            if (!n.equals(name)) return n;
        }
        return name;
    }
    /** {@code L} rows: "owner.name+desc" to the locals 1.20.1 had there and 1.21.1 lacks, each "type descriptor|Helper.method" (see {@link #lostLocals}). */
    private static final Map<String, List<String[]>> LOST_LOCALS = new HashMap<>();

    /**
     * The locals that 1.20.1's {@code owner.name+desc} stored and 1.21.1's no longer does, in the order a locals-capturing {@code @Inject} received them, each
     * {type descriptor, static helper "owner/Class.method"} (the helper takes the method's parameters and gives the value); empty when there is no row.
     */
    public static synchronized List<String[]> lostLocals(String owner, String name, String desc) {
        load();
        return LOST_LOCALS.getOrDefault(owner + "." + name + desc, List.of());
    }

    /** {@code V} rows: "owner.name+desc" to the locals 1.21.1 retyped there, each {old type, new type, toOld helper, toNew helper} (see {@link #retypedLocals}). */
    private static final Map<String, List<String[]>> RETYPED_LOCALS = new HashMap<>();

    /**
     * The locals of 1.20.1's {@code owner.name+desc} that 1.21.1 holds as another type (or the same erased type with other contents), each {old type
     * descriptor, new type descriptor, toOld "owner/Class.method" (Object)Object, toNew "owner/Class.method" (Object old result, Object new original)Object}; empty when none.
     */
    public static synchronized List<String[]> retypedLocals(String owner, String name, String desc) {
        load();
        return RETYPED_LOCALS.getOrDefault(owner + "." + name + desc, List.of());
    }

    private static String helperRef(String helper) {
        int dot = helper.lastIndexOf('.');
        String cls = helper.substring(0, dot);
        return (cls.contains("/") ? cls : HELPER_PACKAGE + cls) + helper.substring(dot);
    }

    private static boolean loaded;
    private static final String CALLBACK_INFO = "org/spongepowered/asm/mixin/injection/callback/CallbackInfo";
    private static final String CALLBACK_INFO_RETURNABLE = "org/spongepowered/asm/mixin/injection/callback/CallbackInfoReturnable";
    private static final String HELPER_PACKAGE = "org/kylepitcock/legacyconnector/v1_20_1/migrate/";

    private TargetRemap() {}

    private static synchronized void load() {
        if (loaded) return;
        loaded = true;
        try (InputStream in = org.kylepitcock.legacyconnector.loader.transform.ForwardStage.D_1201.open("mixin-targets.tsv")) {
            if (in == null) return;
            BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            for (String line; (line = r.readLine()) != null; ) {
                if (line.isBlank() || line.startsWith("#")) continue;
                String[] f = line.split("\t", -1);
                if (f[0].equals("S") && f.length >= 8) {
                    Scoped sc = Scoped.parse(f);
                    SCOPED.add(sc);
                    if (f.length > 13 && f[13].trim().startsWith("argsOnly=")) ARGS_ONLY.put(sc, f[13].trim().substring("argsOnly=".length()));
                    continue;
                }
                if (f[0].equals("R") && f.length >= 4) {
                    RENAMED.put(f[1] + "." + f[2], f[3].trim());
                    continue;
                }
                if (f[0].equals("C") && f.length >= 5) {
                    // the method column may name one overload (name(desc)); the new name is a name alone; the seventh column holds flags (this=Helper.method)
                    String method = f[2].trim();
                    String newName = f.length > 5 && !f[5].isBlank() ? f[5].trim() : method.contains("(") ? method.substring(0, method.indexOf('(')) : method;
                    String flags = f.length > 6 ? f[6].trim() : "";
                    MOVED.computeIfAbsent(f[1], k -> new ArrayList<>()).add(new String[] {f[2].trim(), f[3].trim(), f[4].trim(), newName, flags});
                    continue;
                }
                if (f[0].equals("O") && f.length >= 5) {
                    PINNED.put(f[1] + "." + f[2] + "|" + f[3].trim(), Integer.valueOf(f[4].trim()));
                    continue;
                }
                if (f[0].equals("K") && f.length >= 5) {
                    CONSTRUCTORS.put(f[1] + "." + f[2] + f[3], f[4].trim());
                    continue;
                }
                if (f[0].equals("I") && f.length >= 3) {
                    IMPLEMENTED.put(f[1].trim(), f[2].trim());
                    continue;
                }
                if (f[0].equals("W") && f.length >= 8) {
                    String scope = null;
                    boolean newStatic = false;
                    String ret = null;
                    String val = null;
                    String back = null;
                    if (f.length > 9) for (String flag : f[9].split(",")) {
                        if (flag.trim().startsWith("in=")) scope = flag.trim().substring(3);
                        else if (flag.trim().startsWith("ret=")) ret = flag.trim().substring(4);
                        else if (flag.trim().startsWith("val=")) val = flag.trim().substring(4);
                        else if (flag.trim().startsWith("back=")) back = flag.trim().substring(5);
                        else if (flag.trim().equals("static")) newStatic = true;
                    }
                    CALLS.put(f[1] + "." + f[2] + f[3], new CallShape1201.Row(f[4], f[5], f[6], List.of(f[7].split(",")), f.length > 8 && !f[8].isBlank() ? f[8].trim() : null,
                            scope, newStatic, ret, val, back));
                    continue;
                }
                if (f[0].equals("X") && f.length >= 10) {
                    INSTANCEOF_CALLS.put(f[1] + "|" + f[2], new CallShape1201.InstanceofRow(f[3], f[4], f[5], f[6], f[7].trim(), f[8].trim(), f[9].trim()));
                    continue;
                }
                if (f[0].equals("T") && f.length >= 6) {
                    STAND_IN_CALLS.put(f[1] + "." + f[2] + f[3], "L" + f[4] + ";" + f[5].trim() + f[3]);
                    continue;
                }
                if (f[0].equals("L") && f.length >= 6) {
                    String helper = f[5].trim();
                    int dot = helper.lastIndexOf('.');
                    String cls = helper.substring(0, dot);
                    LOST_LOCALS.computeIfAbsent(f[1] + "." + f[2] + f[3], k -> new ArrayList<>())
                            .add(new String[] {f[4].trim(), (cls.contains("/") ? cls : HELPER_PACKAGE + cls) + helper.substring(dot)});
                    continue;
                }
                if (f[0].equals("V") && f.length >= 8) {
                    RETYPED_LOCALS.computeIfAbsent(f[1] + "." + f[2] + f[3], k -> new ArrayList<>())
                            .add(new String[] {f[4].trim(), f[5].trim(), helperRef(f[6].trim()), helperRef(f[7].trim())});
                    continue;
                }
                if (f[0].equals("E") && f.length >= 4) {
                    boolean isStatic = false;
                    String access = null;
                    for (int i = 4; i < f.length; i++) {
                        for (String flag : f[i].trim().split(" ")) {
                            if (flag.equals("static")) isStatic = true;
                            else if (flag.equals("public") || flag.equals("protected") || flag.equals("package") || flag.equals("private") || flag.equals("layer")) access = flag;
                        }
                    }
                    EMULATED.computeIfAbsent(f[1] + "." + f[2], k -> new ArrayList<>()).add(f[3].trim() + (isStatic ? " static" : ""));
                    if (access != null) EMULATED_ACCESS.put(f[1] + "." + f[2] + f[3].trim(), access);
                    continue;
                }
                if (f.length < 6) continue;
                // flag at=HEAD: the row is for injections at the head of the old method only (its body moved elsewhere than its other points)
                if (f[0].equals("M") && f.length > 7 && List.of(f[7].trim().split(",")).contains("at=HEAD")) HEAD_ROWS.computeIfAbsent(f[1] + "." + f[2] + f[3], k -> new ArrayList<>()).add(new Entry(f[4], (f[5].isBlank() ? List.<String>of() : List.of(f[5].split(","))), f.length > 6 ? f[6].trim() : "",
                        List.of(f[7].trim().split(","))));
                else if (f[0].equals("M")) METHODS.put(f[1] + "." + f[2] + f[3], new Entry(f[4], (f[5].isBlank() ? List.<String>of() : List.of(f[5].split(","))), f.length > 6 ? f[6].trim() : "",
                        f.length > 7 && !f[7].isBlank() ? List.of(f[7].trim().split(",")) : List.of()));
                else if (f[0].equals("A")) AT.put(f[1] + "." + f[2] + f[3], new String[] {f[4], f[5], f.length > 6 && !f[6].isEmpty() ? f[6] : f[1]});
            }
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private static final Map<String, List<String[]>> MOVED = new HashMap<>();
    private static final Map<String, Integer> PINNED = new HashMap<>();

    /**
     * An O row: the ordinal of the call {@code atTarget} inside {@code owner.method} that 1.20.1 had alone, where 1.21.1 (NeoForge) added more calls
     * of the same target to that method; null when there is no row. An injector without an ordinal matched only the 1.20.1 call; on 1.21.1 it
     * would match the added ones too.
     */
    public static synchronized Integer pinnedOrdinal(String owner, String method, String atTarget) {
        load();
        return PINNED.isEmpty() ? null : PINNED.get(owner + "." + method + "|" + atTarget);
    }
    private static final Map<String, String> CONSTRUCTORS = new HashMap<>();

    /** {@code I} rows: a layer stand-in interface to the 1.21.1 class the layer's mixin makes implement it. */
    private static final Map<String, String> IMPLEMENTED = new HashMap<>();

    /**
     * The 1.21.1 class that is the layer's stand-in interface {@code standIn} ({@code I} row: 1.20.1's {@code BookViewScreen.WrittenBookAccess} is
     * {@code LegacyBookAccess} in code, and 1.21.1's {@code BookAccess} record is one): a mixin of the 1.20.1 class applies to it. Null when none.
     */
    public static synchronized String implementedBy(String standIn) {
        load();
        return IMPLEMENTED.get(standIn);
    }

    /** A K row: the method that stands for the constructor {@code owner.<init>oldDesc} (same descriptor), or null. */
    public static synchronized String movedConstructor(String owner, String oldDesc) {
        load();
        return oldDesc == null ? null : CONSTRUCTORS.get(owner + ".<init>" + oldDesc);
    }

    /**
     * A C row for a mixin target class: {method name (or {@code name(desc)}: one overload), new owner, the local type the new method stores once ("-": none, so no {@code @ModifyVariable} is
     * retargeted), the method's name in the new owner}, or null.
     */
    public static synchronized String[] movedMethod(String owner) {
        load();
        List<String[]> rows = MOVED.get(owner);
        return rows == null ? null : rows.get(0);
    }

    /**
     * Every C row of a mixin target class (one per moved method; a class may have several), or null: {method, new owner, local type, new name, flags}.
     * Flag {@code this=Class.method}: a static {@code (Object) -> old owner} helper of the layer's migrate package that gives the object the handlers
     * took the mixin for ({@code (OldOwner) this}) from the new target instance ({@link #receiverHelper}).
     */
    public static synchronized List<String[]> movedMethods(String owner) {
        load();
        return MOVED.get(owner);
    }

    /** The {@code this=} helper of a C row as {owner, name} (owner an internal name of the layer's migrate package), or null. */
    public static String[] receiverHelper(String[] row) {
        if (row.length < 5) return null;
        for (String flag : row[4].split(",")) {
            if (!flag.startsWith("this=")) continue;
            String ref = flag.substring(5);
            int dot = ref.lastIndexOf('.');
            return dot < 0 ? null : new String[] {HELPER_PACKAGE + ref.substring(0, dot), ref.substring(dot + 1)};
        }
        return null;
    }

    /** The remap of a method target, or null. */
    public static synchronized Entry method(String owner, String name, String oldDesc) {
        load();
        Entry e = METHODS.get(owner + "." + name + oldDesc);
        if (e == null) {
            String standIn = forgeStandIns(oldDesc);
            if (standIn != null) e = METHODS.get(owner + "." + name + standIn);
        }
        return e != null ? e : featurePlace(owner, name, oldDesc, List.of());
    }

    /** The layer's 1.20.1 stand-ins of Forge's own classes, as the rows name them (the class remapper moves the mod's bytecode there). */
    private static final String FORGE = "Lnet/minecraftforge/";
    private static final String FORGE_STAND_IN = "Llegacyconnector/v1_20_1/net/minecraftforge/";

    /**
     * {@code desc} with Forge's classes named by their stand-ins, or null when it names none. A selector spelled out with {@code remap = false} (Forge's own
     * {@code ServerPlayer.changeDimension(ServerLevel, ITeleporter)}) keeps Forge's names, because no 1.21.1 method takes the stand-in; the row of such a
     * method is keyed by the stand-in, like the handler's parameters after translation.
     */
    static String forgeStandIns(String desc) {
        return desc != null && desc.contains(FORGE) ? desc.replace(FORGE, FORGE_STAND_IN) : null;
    }

    /**
     * The remap of a method target, or of the same method of an ancestor: a subclass that overrides a remapped vanilla method (every {@code finalizeSpawn},
     * {@code dropCustomDeathLoot}, {@code appendHoverText} override) changed with it. The caller checks that the owner declares the new descriptor.
     */
    public static synchronized Entry method(String owner, String name, String oldDesc, List<String> ancestors) {
        Entry e = method(owner, name, oldDesc);
        if (e != null) return e;
        String standIn = forgeStandIns(oldDesc);
        for (String a : ancestors) {
            e = METHODS.get(a + "." + name + oldDesc);
            if (e == null && standIn != null) e = METHODS.get(a + "." + name + standIn);
            if (e != null) return e;
        }
        return featurePlace(owner, name, oldDesc, ancestors);
    }

    /** The {@code at=HEAD} rows of each old method ({@code owner.name+desc}), in table order: the first is the main one, each other a second wrapper. */
    private static final Map<String, List<Entry>> HEAD_ROWS = new HashMap<>();

    /**
     * The remap of injections at the head of a method ({@code M} row with flag {@code at=HEAD}), or null: 1.19.2's
     * {@code ChatComponent.addMessage(content, signature, addedTime, tag, refresh)} ran for every message the window showed, new ones and those of a
     * rebuild; 1.21.1's {@code addMessageToDisplayQueue(message)} does, while the other row of the method serves its points that stayed in
     * {@code addMessage(content, signature, tag)}.
     */
    public static synchronized Entry methodAtHead(String owner, String name, String oldDesc, List<String> ancestors) {
        List<Entry> rows = methodsAtHead(owner, name, oldDesc, ancestors);
        return rows.isEmpty() ? null : rows.get(0);
    }

    /**
     * Every {@code at=HEAD} row of the old method, the main one first: a head 1.21.1 split over two methods (one for new messages, one during a rebuild)
     * takes one wrapper of the handler per row, the others guarded by their {@code onlyIf=} test.
     */
    public static synchronized List<Entry> methodsAtHead(String owner, String name, String oldDesc, List<String> ancestors) {
        load();
        String standIn = forgeStandIns(oldDesc);
        List<Entry> rows = HEAD_ROWS.get(owner + "." + name + oldDesc);
        if (rows == null && standIn != null) rows = HEAD_ROWS.get(owner + "." + name + standIn);
        if (rows != null) return List.copyOf(rows);
        for (String a : ancestors) {
            rows = HEAD_ROWS.get(a + "." + name + oldDesc);
            if (rows == null && standIn != null) rows = HEAD_ROWS.get(a + "." + name + standIn);
            if (rows != null) return List.copyOf(rows);
        }
        return List.of();
    }

    /** An argmap token suffix: the helper answers {@code Object}, cast to the handler's parameter type (one helper for every subtype). */
    static final String CAST = ":cast";
    private static final String FEATURE = "net/minecraft/world/level/levelgen/feature/Feature";
    private static final String FEATURE_PLACE_CONTEXT = "(Lnet/minecraft/world/level/levelgen/feature/FeaturePlaceContext;)Z";
    private static final java.util.regex.Pattern FEATURE_PLACE = java.util.regex.Pattern.compile("^\\(Lnet/minecraft/world/level/WorldGenLevel;"
            + "Lnet/minecraft/world/level/chunk/ChunkGenerator;(Ljava/util/Random;|Lnet/minecraft/util/RandomSource;)Lnet/minecraft/core/BlockPos;L[^;]+;\\)Z$");
    private static final String FEATURE_HELPERS = "org/kylepitcock/legacyconnector/v1_16_5/world/FeaturePlace1165.";

    /**
     * 1.16's {@code Feature.place(level, generator, random, origin, config)} of any feature (each with its own configuration type, so no table row can
     * name them all): 1.17 put the five values in a {@code FeaturePlaceContext}, the one parameter of {@code place} since. The handler gets them back
     * from the context ({@code FeaturePlace1165}; the random as the type the handler takes). Null for anything else.
     */
    static Entry featurePlace(String owner, String name, String oldDesc, List<String> ancestors) {
        if (!"place".equals(name) || oldDesc == null || !(FEATURE.equals(owner) || ancestors.contains(FEATURE))) return null;
        java.util.regex.Matcher m = FEATURE_PLACE.matcher(oldDesc);
        if (!m.matches()) return null;
        String random = m.group(1).equals("Ljava/util/Random;") ? "javaRandom" : "random";
        return new Entry(FEATURE_PLACE_CONTEXT, List.of(FEATURE_HELPERS + "level@0", FEATURE_HELPERS + "chunkGenerator@0", FEATURE_HELPERS + random + "@0",
                FEATURE_HELPERS + "origin@0", FEATURE_HELPERS + "config@0" + CAST), "");
    }

    /**
     * The old descriptor of the one table row of {@code owner.name} whose old parameters start with {@code captured} (a name-only selector without a refmap
     * names no descriptor), or null when no row or more than one fits.
     */
    public static synchronized String uniqueOldDescriptor(String owner, String name, List<Type> captured) {
        return uniqueOldDescriptor(owner, name, captured, List.of());
    }

    public static synchronized String uniqueOldDescriptor(String owner, String name, List<Type> captured, List<String> ancestors) {
        load();
        String found = null;
        List<String> owners = new ArrayList<>();
        owners.add(owner);
        owners.addAll(ancestors);
        for (String key : METHODS.keySet()) {
            String old = null;
            for (String o : owners) {
                String prefix = o + "." + name + "(";
                if (key.startsWith(prefix)) {
                    old = key.substring(o.length() + 1 + name.length());
                    break;
                }
            }
            if (old == null) continue;
            Type[] args = Type.getArgumentTypes(old);
            if (captured.size() > args.length) continue;
            boolean ok = true;
            for (int i = 0; i < captured.size() && ok; i++) ok = captured.get(i).equals(args[i]);
            if (!ok) continue;
            if (found != null) return null;
            found = old;
        }
        if (found == null && captured.size() == 5) {
            // a name-only selector of 1.16's Feature.place whose handler captures all five parameters
            StringBuilder d = new StringBuilder("(");
            for (Type t : captured) d.append(t.getDescriptor());
            String old = d.append(")Z").toString();
            if (featurePlace(owner, name, old, ancestors) != null) return old;
        }
        return found;
    }

    private static final Map<String, CallShape1201.Row> CALLS = new HashMap<>();

    /** The {@code W} row of a call an {@code @At(target)} names, or null. */
    public static synchronized CallShape1201.Row callShape(String owner, String name, String oldDesc) {
        load();
        return CALLS.get(owner + "." + name + oldDesc);
    }

    private static final Map<String, CallShape1201.InstanceofRow> INSTANCEOF_CALLS = new HashMap<>();

    /** The {@code X} row of a redirected {@code instanceof} in {@code method} found by the {@code @At} target {@code atTarget}, or null. */
    public static synchronized CallShape1201.InstanceofRow instanceofCall(String method, String atTarget) {
        load();
        return INSTANCEOF_CALLS.get(method + "|" + atTarget);
    }

    /** {@code T} rows (see {@link #standInCall}). */
    private static final Map<String, String> STAND_IN_CALLS = new HashMap<>();

    /**
     * A {@code T} row: a call 1.21.1 no longer makes ({@code owner.name+desc}) that a layer stand-in makes in its place, at the same point of the
     * stand-in's copy of the old target method, as a static call {@code newOwner.newName} with the same arguments (the receiver dropped). Answers the
     * {@code @At(target)} string of that call, or null. 1.16's {@code DataPackRegistries.loadResources} passing the data packs to
     * {@code resourceManager.reload(..)}: {@code ServerResources1165.reload}.
     */
    public static synchronized String standInCall(String owner, String name, String desc) {
        load();
        return STAND_IN_CALLS.get(owner + "." + name + desc);
    }

    /** The new "name+descriptor" of a called method an {@code @At(target)} names, or null. */
    public static synchronized String at(String owner, String name, String oldDesc) {
        load();
        String[] n = AT.get(owner + "." + name + oldDesc);
        return n == null ? null : n[0] + n[1];
    }

    /**
     * The class an {@code @At(target)} call names in 1.21.1 ({@code A} row, optional 6th column): the old owner when the call stayed there, another when
     * 1.21.1 makes the same call on another object (1.19.2 {@code font.drawShadow(poseStack, text, x, y, color)} is 1.20's
     * {@code guiGraphics.drawString(font, text, x, y, color)}); null without a row.
     */
    public static synchronized String atOwner(String owner, String name, String oldDesc) {
        load();
        String[] n = AT.get(owner + "." + name + oldDesc);
        return n == null ? null : n[2];
    }

    /**
     * A {@code @ModifyVariable} at the head of a method whose parameter it reads 1.21.1 removed (an {@code M} row rebuilds it): a method
     * {@code (new parameters..., CallbackInfo)V} added to the mixin class that calls the mod's handler with the old parameter {@code p} rebuilt by the
     * row's argmap and discards what it answers (there is no such variable left to replace). A static handler of a target 1.21.1 made an instance method
     * gets an instance wrapper (Mixin wants one). Null when the argmap entry cannot give the handler's type.
     */
    public static MethodNode headCaptureWrapper(ClassNode node, MethodNode handler, Entry e, int p) {
        if (e.overwriteOnly()) return null;
        if (p >= e.argMap().size()) return null;
        Type want = Type.getReturnType(handler.desc);
        Type[] newArgs = Type.getArgumentTypes(e.newDesc());
        boolean isStatic = (handler.access & Opcodes.ACC_STATIC) != 0;
        boolean wrapperStatic = isStatic && !e.instance();
        List<Type> wrapperArgs = new ArrayList<>(List.of(newArgs));
        wrapperArgs.add(Type.getObjectType(CALLBACK_INFO));
        String desc = Type.getMethodDescriptor(Type.VOID_TYPE, wrapperArgs.toArray(new Type[0]));
        String name = handler.name + "$mcc1201head";
        for (MethodNode m : node.methods) if (m.name.equals(name)) return null;
        int[] slots = new int[newArgs.length];
        int slot = wrapperStatic ? 0 : 1;
        for (int i = 0; i < newArgs.length; i++) {
            slots[i] = slot;
            slot += newArgs[i].getSize();
        }
        // the old value, rebuilt by the row
        InsnList il = new InsnList();
        String tok = e.argMap().get(p).trim();
        int at = tok.indexOf('@');
        if (tok.equals(THIS)) return null;
        if (at < 0) {
            int i = Integer.parseInt(tok);
            if (i < 0 || i >= newArgs.length || !newArgs[i].equals(want)) return null;
            il.add(new VarInsnNode(newArgs[i].getOpcode(Opcodes.ILOAD), slots[i]));
        } else {
            String helper = tok.substring(0, at);
            String arg = tok.substring(at + 1);
            int dot = helper.lastIndexOf('.');
            String cls = helper.substring(0, dot);
            if (!cls.contains("/")) cls = HELPER_PACKAGE + cls;
            String hd;
            boolean cast = false;
            if (arg.isEmpty()) {
                hd = "()" + want.getDescriptor();
            } else if (arg.equals("this")) {
                // the target instance (the mixin's own this): an argument 1.21.1 dropped that the object still holds
                if (wrapperStatic) return null;
                il.add(new VarInsnNode(Opcodes.ALOAD, 0));
                hd = "(Ljava/lang/Object;)" + want.getDescriptor();
            } else {
                cast = arg.endsWith(CAST);
                int i = Integer.parseInt(cast ? arg.substring(0, arg.length() - CAST.length()) : arg);
                if (i < 0 || i >= newArgs.length || cast && want.getSort() != Type.OBJECT) return null;
                il.add(new VarInsnNode(newArgs[i].getOpcode(Opcodes.ILOAD), slots[i]));
                hd = "(" + newArgs[i].getDescriptor() + ")" + (cast ? "Ljava/lang/Object;" : want.getDescriptor());
            }
            il.add(new MethodInsnNode(Opcodes.INVOKESTATIC, cls, helper.substring(dot + 1), hd, false));
            if (cast) il.add(new TypeInsnNode(Opcodes.CHECKCAST, want.getInternalName()));
        }
        boolean itf = (node.access & Opcodes.ACC_INTERFACE) != 0;
        // the value is kept in a local past the callback: the handler gets it, and an answer helper gets it with the handler's answer
        int value = slot + 1;
        il.add(new VarInsnNode(want.getOpcode(Opcodes.ISTORE), value));
        if (!isStatic) il.add(new VarInsnNode(Opcodes.ALOAD, 0));
        il.add(new VarInsnNode(want.getOpcode(Opcodes.ILOAD), value));
        il.add(new MethodInsnNode(isStatic ? Opcodes.INVOKESTATIC : Opcodes.INVOKESPECIAL, node.name, handler.name, handler.desc, itf));
        String answer = e.answer(p);
        if (answer != null) {
            // (answer) -> helper(read, answer)
            int answerSlot = value + want.getSize();
            il.add(new VarInsnNode(want.getOpcode(Opcodes.ISTORE), answerSlot));
            il.add(new VarInsnNode(want.getOpcode(Opcodes.ILOAD), value));
            il.add(new VarInsnNode(want.getOpcode(Opcodes.ILOAD), answerSlot));
            il.add(helperCall(answer, "(" + want.getDescriptor() + want.getDescriptor() + ")V"));
        } else {
            il.add(new InsnNode(want.getSize() == 2 ? Opcodes.POP2 : Opcodes.POP));
        }
        il.add(new InsnNode(Opcodes.RETURN));
        MethodNode w = new MethodNode(Opcodes.ACC_PRIVATE | (wrapperStatic ? Opcodes.ACC_STATIC : 0) | Opcodes.ACC_SYNTHETIC, name, desc, null, null);
        w.instructions = il;
        w.maxLocals = value + 2 * want.getSize();
        w.maxStack = 4;
        node.methods.add(w);
        return w;
    }

    /** A static call of a table helper ({@code Class.method}; a class without a package is in the migrate package). */
    private static MethodInsnNode helperCall(String helper, String desc) {
        int dot = helper.lastIndexOf('.');
        String cls = helper.substring(0, dot);
        if (!cls.contains("/")) cls = HELPER_PACKAGE + cls;
        return new MethodInsnNode(Opcodes.INVOKESTATIC, cls, helper.substring(dot + 1), desc, false);
    }

    /**
     * A {@code @ModifyVariable} at the head of old parameter {@code p}, which a {@code rewrap} row rebuilds from new parameter {@code N}
     * ({@link Entry#rewrap}): a method {@code (NewType)NewType} added to the mixin class that rebuilds the old value from the new parameter, lets the mod's
     * handler replace it and answers the new parameter holding the answer. It becomes a {@code @ModifyVariable} of new parameter {@code N}, so the
     * handler's answer reaches every use of the value, as it did through the old parameter. Null when the row has no such flag or the handler does not fit.
     */
    public static MethodNode rewrapWrapper(ClassNode node, MethodNode handler, Entry e, int p) {
        if (e.overwriteOnly()) return null;
        String rewrap = e.rewrap(p);
        // a helper that also takes the target instance (rewrapSelf): the wrapper hands it this, so only an instance handler gets one
        String self = rewrap == null ? e.rewrapSelf(p) : null;
        int n = e.source(p);
        Type[] newArgs = Type.getArgumentTypes(e.newDesc());
        if ((rewrap == null && self == null) || n < 0 || n >= newArgs.length || e.instance()) return null;
        if (self != null && (handler.access & Opcodes.ACC_STATIC) != 0) return null;
        String tok = e.argMap().get(p).trim();
        Type now = newArgs[n];
        Type was = Type.getReturnType(handler.desc);
        String name = handler.name + "$mcc1201rewrap";
        for (MethodNode m : node.methods) if (m.name.equals(name)) return null;
        boolean isStatic = (handler.access & Opcodes.ACC_STATIC) != 0;
        int slot = isStatic ? 0 : 1;
        InsnList il = new InsnList();
        // the target instance, for a helper that rebuilds the new parameter for it
        if (self != null) il.add(new VarInsnNode(Opcodes.ALOAD, 0));
        // the current new parameter, for the helper that puts the answer into it
        il.add(new VarInsnNode(now.getOpcode(Opcodes.ILOAD), slot));
        if (!isStatic) il.add(new VarInsnNode(Opcodes.ALOAD, 0));
        il.add(new VarInsnNode(now.getOpcode(Opcodes.ILOAD), slot));
        il.add(helperCall(tok.substring(0, tok.indexOf('@')), "(" + now.getDescriptor() + ")" + was.getDescriptor()));
        boolean itf = (node.access & Opcodes.ACC_INTERFACE) != 0;
        il.add(new MethodInsnNode(isStatic ? Opcodes.INVOKESTATIC : Opcodes.INVOKESPECIAL, node.name, handler.name, handler.desc, itf));
        il.add(self != null ? helperCall(self, "(Ljava/lang/Object;" + now.getDescriptor() + was.getDescriptor() + ")" + now.getDescriptor())
                : helperCall(rewrap, "(" + now.getDescriptor() + was.getDescriptor() + ")" + now.getDescriptor()));
        il.add(new InsnNode(now.getOpcode(Opcodes.IRETURN)));
        MethodNode w = new MethodNode(Opcodes.ACC_PRIVATE | (isStatic ? Opcodes.ACC_STATIC : 0) | Opcodes.ACC_SYNTHETIC, name,
                "(" + now.getDescriptor() + ")" + now.getDescriptor(), null, null);
        w.instructions = il;
        w.maxLocals = slot + now.getSize();
        w.maxStack = 2 * now.getSize() + 2 + was.getSize();
        node.methods.add(w);
        return w;
    }

    /**
     * An {@code overwriteOnly} row for an injector whose handler captures the target's parameters but never reads those the row rebuilds by using up a
     * new one (a {@code Stream} the original body still reads): the handler is handed a constant there ({@code MixinTargetCompat.noFlag}, a boolean),
     * so the wrapper leaves the stream to the original. Null when a handler reads such a parameter, or it is not a boolean.
     */
    static Entry unreadConsumed(MethodNode handler, Entry e) {
        Type[] ha = Type.getArgumentTypes(handler.desc);
        int cb = HandlerResigner.callbackIndex(ha);
        if (cb < 0 || cb > e.argMap().size()) return null;
        Type[] newArgs = Type.getArgumentTypes(e.newDesc());
        List<String> map = new ArrayList<>(e.argMap());
        boolean changed = false;
        int slot = (handler.access & Opcodes.ACC_STATIC) != 0 ? 0 : 1;
        for (int p = 0; p < cb; p++) {
            int n = e.source(p);
            if (n >= 0 && n < newArgs.length && newArgs[n].getSort() == Type.OBJECT && "java/util/stream/Stream".equals(newArgs[n].getInternalName())) {
                if (ha[p].getSort() != Type.BOOLEAN || readsSlot(handler, slot)) return null;
                map.set(p, "MixinTargetCompat.noFlag@");
                changed = true;
            }
            slot += ha[p].getSize();
        }
        if (!changed && cb > 0) return null;
        List<String> flags = new ArrayList<>(e.flags());
        flags.remove("overwriteOnly");
        return new Entry(e.newDesc(), map, e.oldReturn(), flags);
    }

    /** Whether the method loads, stores into or increments local {@code slot}. */
    private static boolean readsSlot(MethodNode m, int slot) {
        for (org.objectweb.asm.tree.AbstractInsnNode insn : m.instructions) {
            if (insn instanceof VarInsnNode v && v.var == slot) return true;
            if (insn instanceof org.objectweb.asm.tree.IincInsnNode i && i.var == slot) return true;
        }
        return false;
    }

    /**
     * Gives {@code annotation} a wrapper handler with the 1.21.1 parameters: the wrapper takes the new target parameters and the callback, rebuilds the
     * old arguments of the original {@code handler} (the captured ones) and calls it. The annotation moves to the wrapper. Locals a handler captures
     * after the callback are passed on as they are when the row says the new body kept them ({@link Entry#keepsLocals}). Returns false (nothing
     * changed) when the handler's shape is not the one the table describes.
     */
    public static boolean wrap(ClassNode node, MethodNode handler, AnnotationNode annotation, Entry e) {
        return wrap(node, handler, annotation, e, "$mcc1201");
    }

    /** {@code suffix}: of the wrapper's name (a handler wrapped for a second {@code at=HEAD} row gets a second wrapper). */
    public static boolean wrap(ClassNode node, MethodNode handler, AnnotationNode annotation, Entry e, String suffix) {
        if (e.overwriteOnly()) {
            e = unreadConsumed(handler, e);
            if (e == null) return false;
        }
        Type[] ha = Type.getArgumentTypes(handler.desc);
        int cb = HandlerResigner.callbackIndex(ha);
        if (cb < 0 && e.capture() >= 0) return wrapCapture(node, handler, annotation, e, e.capture());
        if (cb < 0 && e.valueAdapted()) return wrapValue(node, handler, annotation, e);
        if (cb < 0 || cb > e.argMap().size()) return false;
        Type[] locals = java.util.Arrays.copyOfRange(ha, cb + 1, ha.length);
        // an S row moved the point to one where the new body holds more locals before the old ones: the wrapper captures the new ones and passes the
        // old handler those its map names (the same types)
        Scoped cap = CAPTURES.get(annotation);
        Type[] captures = locals;
        int[] pick = null;
        // an S row moved the point to the head of the new method: the wrapper captures nothing and makes each old local from the new parameters
        List<String> fromParams = cap != null && cap.fromParams() != null && !cap.fromParams().isEmpty() ? cap.fromParams() : null;
        if (fromParams != null) {
            if (fromParams.size() != locals.length) return false;
            captures = new Type[0];
        } else if (cap != null && locals.length > 0) {
            Type[] news = Type.getArgumentTypes(cap.newLocals());
            if (cap.captureMap().length != locals.length) return false;
            int width = 0;
            for (int k = 0; k < locals.length; k++) {
                int i = cap.captureMap()[k];
                if (i < 0 || i >= news.length || !news[i].equals(locals[k])) return false;
                width = Math.max(width, i + 1);
            }
            captures = java.util.Arrays.copyOf(news, width);
            pick = cap.captureMap();
        }
        Type[] newArgs = Type.getArgumentTypes(e.newDesc());
        boolean isStatic = (handler.access & Opcodes.ACC_STATIC) != 0;
        // the new target is an instance method where the old one was static: Mixin wants an instance handler, which calls the mod's static one
        boolean wrapperStatic = isStatic && !e.instance();
        boolean convert = e.returnConverted();
        boolean adapt = e.valueAdapted() && !convert;
        // the old target returned nothing, the new one a value: the handler's CallbackInfo is the new CallbackInfoReturnable
        boolean toValue = e.oldReturn().isEmpty() && Type.getReturnType(e.newDesc()).getSort() != Type.VOID && ha[cb].getInternalName().equals(CALLBACK_INFO);
        if (toValue && e.voidCancel() == null) return false;
        // a @Local(argsOnly = true) after the callback reads an old parameter (the one of its type, all of them captured): the wrapper rebuilds it from
        // the row as it does the captured ones, and the wrapper itself takes no such parameter
        int[] fromOld = cap == null && fromParams == null ? argsOnlyFromOld(handler, cb, ha, e) : null;
        if (fromOld != null) {
            List<Type> kept = new ArrayList<>();
            for (int k = 0; k < locals.length; k++) if (fromOld[k] < 0) kept.add(locals[k]);
            captures = kept.toArray(new Type[0]);
        }
        // MixinExtras sugar after the callback (@Share, @Cancellable, a @Local chosen among the body's locals) does not depend on the target's parameters:
        // the wrapper takes it with the same annotations
        boolean sugar = locals.length > 0 && cap == null && sugarOnly(handler, cb, ha.length, fromOld);
        // captured locals ride after the callback, where the converted callback's slot would be
        if (locals.length > 0 && (fromParams == null && !e.keepsLocals() && !sugar || convert || adapt || toValue)) return false;
        // the old boolean result moved into the new target: a handler at its end runs where the new target acts on it
        boolean atBreak = convert && e.breakAt() != null && atEnd(annotation);
        List<Type> wrapperArgs = new ArrayList<>(List.of(newArgs));
        wrapperArgs.add(convert ? Type.getObjectType(CALLBACK_INFO) : toValue ? Type.getObjectType(CALLBACK_INFO_RETURNABLE) : ha[cb]);
        wrapperArgs.addAll(List.of(captures));
        String desc = Type.getMethodDescriptor(Type.VOID_TYPE, wrapperArgs.toArray(new Type[0]));
        String name = handler.name + suffix;
        for (MethodNode m : node.methods) if (m.name.equals(name) && m.desc.equals(desc)) return false;
        InsnList il = new InsnList();
        int[] slots = new int[newArgs.length + 1];
        int slot = wrapperStatic ? 0 : 1;
        for (int i = 0; i < newArgs.length; i++) {
            slots[i] = slot;
            slot += newArgs[i].getSize();
        }
        slots[newArgs.length] = slot;
        String onlyIf = e.onlyIf();
        if (fromParams != null && cap.headIf() != null) onlyIf = onlyIf == null ? cap.headIf() : onlyIf + "&" + cap.headIf();
        org.objectweb.asm.tree.LabelNode run = null;
        if (onlyIf != null) {
            for (String test : onlyIf.split("&")) {
                int at = test.indexOf('@');
                if (at < 0) return false;
                if (at == test.length() - 1) {
                    il.add(helper(test.substring(0, at), "()Z"));
                } else {
                    int i = Integer.parseInt(test.substring(at + 1));
                    if (i < 0 || i >= newArgs.length) return false;
                    il.add(new VarInsnNode(newArgs[i].getOpcode(Opcodes.ILOAD), slots[i]));
                    il.add(helper(test.substring(0, at), "(" + newArgs[i].getDescriptor() + ")Z"));
                }
                run = new org.objectweb.asm.tree.LabelNode();
                il.add(new org.objectweb.asm.tree.JumpInsnNode(Opcodes.IFNE, run));
                il.add(new InsnNode(Opcodes.RETURN));
                il.add(run);
            }
        }
        // the new target returns void (CallbackInfo), the old one returned a value (CallbackInfoReturnable): the handler gets a returnable made from the info
        int cirSlot = slot + 1;
        if (convert) {
            il.add(new VarInsnNode(Opcodes.ALOAD, slots[newArgs.length]));
            il.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HELPER_PACKAGE + "MixinTargetCompat", atBreak ? "returnableBreaking" : "returnableOf", "(L" + CALLBACK_INFO + ";)L" + CALLBACK_INFO_RETURNABLE + ";", false));
            il.add(new VarInsnNode(Opcodes.ASTORE, cirSlot));
        }
        if (adapt) {
            // CallbackInfoReturnable of the old value type: built from the new one's id, cancellability and (at a RETURN) value
            String cir = ha[cb].getInternalName();
            int nc = slots[newArgs.length];
            il.add(new TypeInsnNode(Opcodes.NEW, cir));
            il.add(new InsnNode(Opcodes.DUP));
            il.add(new VarInsnNode(Opcodes.ALOAD, nc));
            il.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, CALLBACK_INFO, "getId", "()Ljava/lang/String;", false));
            il.add(new VarInsnNode(Opcodes.ALOAD, nc));
            il.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, CALLBACK_INFO, "isCancellable", "()Z", false));
            il.add(new VarInsnNode(Opcodes.ALOAD, nc));
            il.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, CALLBACK_INFO_RETURNABLE, "getReturnValue", "()Ljava/lang/Object;", false));
            il.add(helper(e.retOld(), "(Ljava/lang/Object;)Ljava/lang/Object;"));
            il.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, cir, "<init>", "(Ljava/lang/String;ZLjava/lang/Object;)V", false));
            il.add(new VarInsnNode(Opcodes.ASTORE, cirSlot));
        }
        if (!isStatic) il.add(new VarInsnNode(Opcodes.ALOAD, 0));
        for (int p = 0; p < cb; p++) if (!loadOldArg(il, e, p, ha[p], newArgs, slots, wrapperStatic)) return false;
        il.add(new VarInsnNode(Opcodes.ALOAD, convert || adapt ? cirSlot : slots[newArgs.length]));
        int localSlot = slots[newArgs.length] + 1;
        int[] captureSlots = new int[captures.length];
        for (int i = 0; i < captures.length; i++) {
            captureSlots[i] = localSlot;
            localSlot += captures[i].getSize();
        }
        if (fromParams != null) {
            for (int k = 0; k < locals.length; k++) if (!loadFromParams(il, fromParams.get(k).trim(), locals[k], newArgs, slots)) return false;
        } else if (fromOld != null) {
            for (int k = 0, c = 0; k < locals.length; k++) {
                if (fromOld[k] >= 0) {
                    if (!loadOldArg(il, e, fromOld[k], locals[k], newArgs, slots, wrapperStatic)) return false;
                } else {
                    il.add(new VarInsnNode(captures[c].getOpcode(Opcodes.ILOAD), captureSlots[c]));
                    c++;
                }
            }
        } else if (pick == null) {
            for (int i = 0; i < captures.length; i++) il.add(new VarInsnNode(captures[i].getOpcode(Opcodes.ILOAD), captureSlots[i]));
        } else {
            for (int i : pick) il.add(new VarInsnNode(captures[i].getOpcode(Opcodes.ILOAD), captureSlots[i]));
        }
        boolean itf = (node.access & Opcodes.ACC_INTERFACE) != 0;
        il.add(new MethodInsnNode(isStatic ? Opcodes.INVOKESTATIC : Opcodes.INVOKESPECIAL, node.name, handler.name, handler.desc, itf));
        if (convert) {
            il.add(new VarInsnNode(Opcodes.ALOAD, cirSlot));
            il.add(new VarInsnNode(Opcodes.ALOAD, slots[newArgs.length]));
            il.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HELPER_PACKAGE + "MixinTargetCompat", atBreak ? "propagateBreak" : "propagate", "(L" + CALLBACK_INFO_RETURNABLE + ";L" + CALLBACK_INFO + ";)V", false));
        }
        if (adapt) {
            // a handler that cancelled (set a return value) hands the converted value to the real callback
            int nc = slots[newArgs.length];
            il.add(new VarInsnNode(Opcodes.ALOAD, cirSlot));
            il.add(new VarInsnNode(Opcodes.ALOAD, nc));
            il.add(new VarInsnNode(Opcodes.ALOAD, cirSlot));
            il.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, CALLBACK_INFO_RETURNABLE, "getReturnValue", "()Ljava/lang/Object;", false));
            il.add(new VarInsnNode(Opcodes.ALOAD, nc));
            il.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, CALLBACK_INFO_RETURNABLE, "getReturnValue", "()Ljava/lang/Object;", false));
            il.add(helper(e.retNew(), "(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;"));
            il.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HELPER_PACKAGE + "MixinTargetCompat", "propagateValue",
                    "(L" + CALLBACK_INFO_RETURNABLE + ";L" + CALLBACK_INFO_RETURNABLE + ";Ljava/lang/Object;)V", false));
        }
        if (toValue) {
            il.add(new VarInsnNode(Opcodes.ALOAD, slots[newArgs.length]));
            il.add(helper(e.voidCancel(), "(L" + CALLBACK_INFO_RETURNABLE + ";)V"));
        }
        String cancel = e.cancelHook();
        if (cancel != null) {
            int at = cancel.indexOf('@');
            int dot = at < 0 ? -1 : cancel.lastIndexOf('.', at);
            if (dot < 0) return false;
            String cls = cancel.substring(0, dot);
            if (!cls.contains("/")) cls = HELPER_PACKAGE + cls;
            int i = Integer.parseInt(cancel.substring(at + 1));
            il.add(new VarInsnNode(Opcodes.ALOAD, slots[newArgs.length]));
            il.add(new VarInsnNode(newArgs[i].getOpcode(Opcodes.ILOAD), slots[i]));
            il.add(new MethodInsnNode(Opcodes.INVOKESTATIC, cls, cancel.substring(dot + 1, at), "(L" + CALLBACK_INFO + ";" + newArgs[i].getDescriptor() + ")V", false));
        }
        il.add(new InsnNode(Opcodes.RETURN));
        MethodNode w = new MethodNode(wrapperStatic ? handler.access : handler.access & ~Opcodes.ACC_STATIC, name, desc, null, null);
        w.instructions = il;
        w.maxLocals = Math.max(slot + 2, localSlot);
        // helper results (a long takes two slots) and the receiver: generous
        w.maxStack = 8 + ha.length * 2;
        if (!moveAnnotation(handler, w, annotation)) return false;
        if (sugar) moveSugar(handler, cb, w, wrapperArgs.size() - captures.length, fromOld);
        if (atBreak) moveToCall(annotation, e.breakAt());
        node.methods.add(w);
        return true;
    }


    /** Loads old argument {@code p} (type {@code want}) as the row's argmap makes it from the wrapper's new parameters; false when the token does not fit. */
    private static boolean loadOldArg(InsnList il, Entry e, int p, Type want, Type[] newArgs, int[] slots, boolean wrapperStatic) {
        String tok = e.argMap().get(p).trim();
        int at = tok.indexOf('@');
        if (tok.equals(THIS)) {
            // the old parameter is the new target itself (a static method that became an instance method of its argument's class)
            if (wrapperStatic || want.getSort() != Type.OBJECT) return false;
            il.add(new VarInsnNode(Opcodes.ALOAD, 0));
            il.add(new TypeInsnNode(Opcodes.CHECKCAST, want.getInternalName()));
            return true;
        }
        if (at < 0) {
            int i = Integer.parseInt(tok);
            if (!newArgs[i].equals(want) && !(e.narrowed() && newArgs[i].getSort() == Type.OBJECT && want.getSort() == Type.OBJECT)) return false;
            il.add(new VarInsnNode(newArgs[i].getOpcode(Opcodes.ILOAD), slots[i]));
            return true;
        }
        String helper = tok.substring(0, at);
        String arg = tok.substring(at + 1);
        int dot = helper.lastIndexOf('.');
        String cls = helper.substring(0, dot);
        if (!cls.contains("/")) cls = HELPER_PACKAGE + cls;
        String hd;
        if (arg.isEmpty()) {
            hd = "()" + want.getDescriptor();
        } else if (arg.equals("this")) {
            // the target instance (the mixin's own this): an argument 1.21.1 dropped that the object still holds
            if (wrapperStatic) return false;
            il.add(new VarInsnNode(Opcodes.ALOAD, 0));
            hd = "(Ljava/lang/Object;)" + want.getDescriptor();
        } else if (arg.contains("+")) {
            // several new parameters make the old one (Class.method@N+M): the helper takes them in that order
            StringBuilder d = new StringBuilder("(");
            for (String n : arg.split("\\+")) {
                int i = Integer.parseInt(n.trim());
                if (i < 0 || i >= newArgs.length) return false;
                il.add(new VarInsnNode(newArgs[i].getOpcode(Opcodes.ILOAD), slots[i]));
                d.append(newArgs[i].getDescriptor());
            }
            hd = d.append(')').append(want.getDescriptor()).toString();
        } else {
            boolean cast = arg.endsWith(CAST);
            int i = Integer.parseInt(cast ? arg.substring(0, arg.length() - CAST.length()) : arg);
            if (cast && want.getSort() != Type.OBJECT) return false;
            il.add(new VarInsnNode(newArgs[i].getOpcode(Opcodes.ILOAD), slots[i]));
            hd = "(" + newArgs[i].getDescriptor() + ")" + (cast ? "Ljava/lang/Object;" : want.getDescriptor());
            if (cast) {
                il.add(new MethodInsnNode(Opcodes.INVOKESTATIC, cls, helper.substring(dot + 1), hd, false));
                il.add(new TypeInsnNode(Opcodes.CHECKCAST, want.getInternalName()));
                return true;
            }
        }
        il.add(new MethodInsnNode(Opcodes.INVOKESTATIC, cls, helper.substring(dot + 1), hd, false));
        return true;
    }

    private static final String SUGAR = "Lcom/llamalad7/mixinextras/sugar/";

    /**
     * Per handler parameter after the callback, the old parameter a {@code @Local(argsOnly = true)} there reads (the one old parameter of its type; no
     * index, ordinal or name), else -1; null when there is none or the handler does not capture every old parameter (the row's argmap covers them all).
     */
    static int[] argsOnlyFromOld(MethodNode handler, int cb, Type[] ha, Entry e) {
        if (cb != e.argMap().size()) return null;
        int[] out = new int[ha.length - cb - 1];
        boolean any = false;
        for (int p = cb + 1; p < ha.length; p++) {
            out[p - cb - 1] = -1;
            for (List<AnnotationNode>[] all : java.util.Arrays.asList(handler.invisibleParameterAnnotations, handler.visibleParameterAnnotations)) {
                if (all == null || p >= all.length || all[p] == null) continue;
                for (AnnotationNode a : all[p]) {
                    if (!a.desc.equals(SUGAR + "Local;") || a.values == null) continue;
                    boolean argsOnly = false, chosen = false;
                    for (int i = 0; i + 1 < a.values.size(); i += 2) {
                        Object key = a.values.get(i);
                        if ("argsOnly".equals(key)) argsOnly = Boolean.TRUE.equals(a.values.get(i + 1));
                        else if ("index".equals(key) || "ordinal".equals(key) || "name".equals(key)) chosen = true;
                    }
                    if (!argsOnly || chosen) continue;
                    int found = -1;
                    for (int j = 0; j < cb; j++) {
                        if (!ha[j].equals(ha[p])) continue;
                        if (found >= 0) return null;
                        found = j;
                    }
                    if (found < 0) return null;
                    out[p - cb - 1] = found;
                    any = true;
                }
            }
        }
        return any ? out : null;
    }

    /**
     * True when every handler parameter after the callback carries MixinExtras sugar that does not name the target's parameters: {@code @Share},
     * {@code @Cancellable}, or {@code @Local} without {@code index} or {@code argsOnly} (Mixin chooses it among the body's locals, which start after the
     * parameters, so parameters 1.21.1 added do not move it).
     */
    static boolean sugarOnly(MethodNode handler, int cb, int count) {
        return sugarOnly(handler, cb, count, null);
    }

    /** {@code skip}: per parameter after the callback, {@code >= 0} when the wrapper makes it (not checked). */
    static boolean sugarOnly(MethodNode handler, int cb, int count, int[] skip) {
        for (int p = cb + 1; p < count; p++) {
            if (skip != null && skip[p - cb - 1] >= 0) continue;
            boolean found = false;
            for (List<AnnotationNode>[] all : java.util.Arrays.asList(handler.invisibleParameterAnnotations, handler.visibleParameterAnnotations)) {
                if (all == null || p >= all.length || all[p] == null) continue;
                for (AnnotationNode a : all[p]) {
                    if (!a.desc.startsWith(SUGAR)) continue;
                    if (a.desc.equals(SUGAR + "Local;") && a.values != null) {
                        for (int i = 0; i + 1 < a.values.size(); i += 2) {
                            if ("index".equals(a.values.get(i)) || "argsOnly".equals(a.values.get(i)) && Boolean.TRUE.equals(a.values.get(i + 1))) return false;
                        }
                    }
                    found = true;
                }
            }
            if (!found) return false;
        }
        return true;
    }

    /** The parameter annotations of the handler's parameters after the callback move to the wrapper's, which start at {@code first}. */
    @SuppressWarnings("unchecked")
    static void moveSugar(MethodNode handler, int cb, MethodNode w, int first) {
        moveSugar(handler, cb, w, first, null);
    }

    /** {@code skip}: per parameter after the callback, {@code >= 0} when the wrapper makes it (no wrapper parameter: its annotations stay). */
    @SuppressWarnings("unchecked")
    static void moveSugar(MethodNode handler, int cb, MethodNode w, int first, int[] skip) {
        int count = Type.getArgumentTypes(handler.desc).length;
        int wcount = Type.getArgumentTypes(w.desc).length;
        List<AnnotationNode>[] inv = handler.invisibleParameterAnnotations, vis = handler.visibleParameterAnnotations;
        if (inv != null) w.invisibleParameterAnnotations = (List<AnnotationNode>[]) new List<?>[wcount];
        if (vis != null) w.visibleParameterAnnotations = (List<AnnotationNode>[]) new List<?>[wcount];
        for (int p = cb + 1, q = first; p < count; p++) {
            if (skip != null && skip[p - cb - 1] >= 0) continue;
            if (inv != null && p < inv.length) {
                w.invisibleParameterAnnotations[q] = inv[p];
                inv[p] = null;
            }
            if (vis != null && p < vis.length) {
                w.visibleParameterAnnotations[q] = vis[p];
                vis[p] = null;
            }
            q++;
        }
    }

    /**
     * Loads a value of type {@code want} made from the new method's parameters by an argmap token ({@code N}, {@code Class.method@N},
     * {@code Class.method@N+M}, {@code Class.method@}); false when the token does not fit.
     */
    private static boolean loadFromParams(InsnList il, String tok, Type want, Type[] newArgs, int[] slots) {
        int at = tok.indexOf('@');
        if (at < 0) {
            int i = Integer.parseInt(tok);
            if (i < 0 || i >= newArgs.length || !newArgs[i].equals(want)) return false;
            il.add(new VarInsnNode(newArgs[i].getOpcode(Opcodes.ILOAD), slots[i]));
            return true;
        }
        String helper = tok.substring(0, at);
        String arg = tok.substring(at + 1);
        int dot = helper.lastIndexOf('.');
        if (dot < 0) return false;
        String cls = helper.substring(0, dot);
        if (!cls.contains("/")) cls = HELPER_PACKAGE + cls;
        StringBuilder d = new StringBuilder("(");
        if (!arg.isEmpty()) {
            for (String n : arg.split("\\+")) {
                int i = Integer.parseInt(n.trim());
                if (i < 0 || i >= newArgs.length) return false;
                il.add(new VarInsnNode(newArgs[i].getOpcode(Opcodes.ILOAD), slots[i]));
                d.append(newArgs[i].getDescriptor());
            }
        }
        il.add(new MethodInsnNode(Opcodes.INVOKESTATIC, cls, helper.substring(dot + 1), d.append(')').append(want.getDescriptor()).toString(), false));
        return true;
    }

    /** True when the injector's single {@code @At} is {@code TAIL} or {@code RETURN}. */
    static boolean atEnd(AnnotationNode a) {
        AnnotationNode at = singleAt(a);
        if (at == null || at.values == null) return false;
        for (int i = 0; i + 1 < at.values.size(); i += 2)
            if ("value".equals(at.values.get(i))) return "TAIL".equals(at.values.get(i + 1)) || "RETURN".equals(at.values.get(i + 1));
        return false;
    }

    private static AnnotationNode singleAt(AnnotationNode a) {
        if (a.values == null) return null;
        for (int i = 0; i + 1 < a.values.size(); i += 2) {
            if (!"at".equals(a.values.get(i))) continue;
            Object v = a.values.get(i + 1);
            if (v instanceof AnnotationNode n) return n;
            if (v instanceof List<?> l && l.size() == 1 && l.get(0) instanceof AnnotationNode n) return n;
        }
        return null;
    }

    /** The injection point becomes {@code @At(value = "INVOKE", target = call)} and the injection cancellable (answering {@code false} cancels). */
    private static void moveToCall(AnnotationNode a, String call) {
        AnnotationNode at = singleAt(a);
        at.values = new ArrayList<>(List.of("value", "INVOKE", "target", call));
        for (int i = 0; i + 1 < a.values.size(); i += 2) {
            if ("cancellable".equals(a.values.get(i))) {
                a.values.set(i + 1, Boolean.TRUE);
                return;
            }
        }
        a.values.add("cancellable");
        a.values.add(Boolean.TRUE);
    }

    /** The injector annotation moves from the handler to the wrapper. */
    private static boolean moveAnnotation(MethodNode handler, MethodNode w, AnnotationNode annotation) {
        if (handler.invisibleAnnotations != null && handler.invisibleAnnotations.remove(annotation)) {
            if (w.invisibleAnnotations == null) w.invisibleAnnotations = new ArrayList<>();
            w.invisibleAnnotations.add(annotation);
            retire(handler);
            return true;
        }
        if (handler.visibleAnnotations != null && handler.visibleAnnotations.remove(annotation)) {
            if (w.visibleAnnotations == null) w.visibleAnnotations = new ArrayList<>();
            w.visibleAnnotations.add(annotation);
            retire(handler);
            return true;
        }
        return false;
    }

    private static final String UNIQUE = "Lorg/spongepowered/asm/mixin/Unique;";

    /**
     * A handler whose injector annotation moved to a wrapper is a plain method now, which Mixin merges into the target class as it is. Two mods' handlers of
     * one name and descriptor ({@code isCapeLoaded(CallbackInfoReturnable)}, named after the method they hooked) then meet there, and Mixin takes the second
     * for an overwrite of the first ("cannot reduce visibility of PUBLIC target method"). Only the wrapper calls it: it goes private and {@code @Unique}, so
     * Mixin renames it on a clash.
     */
    public static void retire(MethodNode handler) {
        handler.access = (handler.access & ~(Opcodes.ACC_PUBLIC | Opcodes.ACC_PROTECTED)) | Opcodes.ACC_PRIVATE;
        for (List<AnnotationNode> l : java.util.Arrays.asList(handler.invisibleAnnotations, handler.visibleAnnotations)) {
            if (l != null) for (AnnotationNode a : l) if (UNIQUE.equals(a.desc)) return;
        }
        if (handler.invisibleAnnotations == null) handler.invisibleAnnotations = new ArrayList<>();
        handler.invisibleAnnotations.add(new AnnotationNode(UNIQUE));
    }

    /**
     * An {@code @Overwrite} of a target whose 1.21.1 descriptor an M row gives (G2): the mod's method keeps its old descriptor under a unique name, and a new
     * overwrite with the new name and descriptor rebuilds the old arguments (the row's argmap) and returns its answer (converted by {@code retNew}, which
     * gets null as the new original: an overwrite replaces the original), so the mod's body replaces the 1.21.1 method as it replaced the 1.20.1 one.
     * False, and nothing changed, when the row cannot carry it (old static to new instance, an argument of another type, an unconvertible return).
     */
    public static boolean overwrite(ClassNode node, MethodNode m, AnnotationNode overwrite, Entry e, String newName, List<MethodNode> added) {
        if (e.instance()) return false;
        boolean isStatic = (m.access & Opcodes.ACC_STATIC) != 0;
        Type[] oldArgs = Type.getArgumentTypes(m.desc);
        Type[] newArgs = Type.getArgumentTypes(e.newDesc());
        Type oldRet = Type.getReturnType(m.desc);
        Type newRet = Type.getReturnType(e.newDesc());
        if (e.argMap().size() != oldArgs.length) return false;
        boolean sameRet = oldRet.equals(newRet);
        boolean toVoid = !sameRet && newRet.getSort() == Type.VOID;
        boolean adapt = !sameRet && !toVoid && e.retNew() != null;
        if (!sameRet && !toVoid && !adapt) return false;
        for (MethodNode other : node.methods) if (other.name.equals(newName) && other.desc.equals(e.newDesc())) return false;
        int[] slots = new int[newArgs.length];
        int slot = isStatic ? 0 : 1;
        for (int i = 0; i < newArgs.length; i++) {
            slots[i] = slot;
            slot += newArgs[i].getSize();
        }
        InsnList il = new InsnList();
        if (!isStatic) il.add(new VarInsnNode(Opcodes.ALOAD, 0));
        for (int p = 0; p < oldArgs.length; p++) {
            String tok = e.argMap().get(p).trim();
            int at = tok.indexOf('@');
            if (tok.equals(THIS)) {
                if (isStatic || oldArgs[p].getSort() != Type.OBJECT) return false;
                il.add(new VarInsnNode(Opcodes.ALOAD, 0));
                il.add(new TypeInsnNode(Opcodes.CHECKCAST, oldArgs[p].getInternalName()));
                continue;
            }
            if (at < 0) {
                int i = Integer.parseInt(tok);
                if (i < 0 || i >= newArgs.length) return false;
                if (!newArgs[i].equals(oldArgs[p]) && !(e.narrowed() && newArgs[i].getSort() == Type.OBJECT && oldArgs[p].getSort() == Type.OBJECT)) return false;
                il.add(new VarInsnNode(newArgs[i].getOpcode(Opcodes.ILOAD), slots[i]));
                if (!newArgs[i].equals(oldArgs[p])) il.add(new TypeInsnNode(Opcodes.CHECKCAST, oldArgs[p].getInternalName()));
                continue;
            }
            String helper = tok.substring(0, at);
            String arg = tok.substring(at + 1);
            String hd;
            if (arg.isEmpty()) {
                hd = "()" + oldArgs[p].getDescriptor();
            } else if (arg.equals("this")) {
                if (isStatic) return false;
                il.add(new VarInsnNode(Opcodes.ALOAD, 0));
                hd = "(Ljava/lang/Object;)" + oldArgs[p].getDescriptor();
            } else {
                int i = Integer.parseInt(arg);
                if (i < 0 || i >= newArgs.length) return false;
                il.add(new VarInsnNode(newArgs[i].getOpcode(Opcodes.ILOAD), slots[i]));
                hd = "(" + newArgs[i].getDescriptor() + ")" + oldArgs[p].getDescriptor();
            }
            il.add(helper(helper, hd));
        }
        String oldName = m.name;
        String body = "legacyconnector$overwritten$" + oldName;
        boolean itf = (node.access & Opcodes.ACC_INTERFACE) != 0;
        il.add(new MethodInsnNode(isStatic ? Opcodes.INVOKESTATIC : Opcodes.INVOKESPECIAL, node.name, body, m.desc, itf));
        if (sameRet) {
            il.add(new InsnNode(newRet.getOpcode(Opcodes.IRETURN)));
        } else if (toVoid) {
            if (oldRet.getSort() != Type.VOID) il.add(new InsnNode(oldRet.getSize() == 2 ? Opcodes.POP2 : Opcodes.POP));
            il.add(new InsnNode(Opcodes.RETURN));
        } else {
            box(il, oldRet);
            il.add(new InsnNode(Opcodes.ACONST_NULL));
            il.add(helper(e.retNew(), "(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;"));
            unbox(il, newRet);
            il.add(new InsnNode(newRet.getOpcode(Opcodes.IRETURN)));
        }
        // the mod's method: same body, old descriptor, a name of its own; the overwrite takes its access (Mixin lets an overwrite widen a target's, not narrow it)
        int access = m.access & ~(Opcodes.ACC_SYNTHETIC | Opcodes.ACC_BRIDGE);
        m.name = body;
        m.access = (m.access & ~(Opcodes.ACC_PUBLIC | Opcodes.ACC_PROTECTED)) | Opcodes.ACC_PRIVATE;
        boolean visible = m.visibleAnnotations != null && m.visibleAnnotations.remove(overwrite);
        if (!visible && m.invisibleAnnotations != null) m.invisibleAnnotations.remove(overwrite);
        if (m.invisibleAnnotations == null) m.invisibleAnnotations = new ArrayList<>();
        m.invisibleAnnotations.add(new AnnotationNode(UNIQUE));
        MethodNode w = new MethodNode(access, newName, e.newDesc(), null, null);
        w.instructions = il;
        w.maxLocals = slot;
        w.maxStack = Math.max(4, oldArgs.length * 2 + 2);
        if (visible) w.visibleAnnotations = new ArrayList<>(List.of(overwrite));
        else w.invisibleAnnotations = new ArrayList<>(List.of(overwrite));
        added.add(w);
        return true;
    }

    /** A static helper call {@code Class.method} (a bare class name is of the migrate package). */
    private static MethodInsnNode helper(String token, String desc) {
        int dot = token.lastIndexOf('.');
        String cls = token.substring(0, dot);
        if (!cls.contains("/")) cls = HELPER_PACKAGE + cls;
        return new MethodInsnNode(Opcodes.INVOKESTATIC, cls, token.substring(dot + 1), desc, false);
    }

    /**
     * A MixinExtras {@code @ModifyReturnValue} handler {@code (old original, captured old parameters...)} of a target whose return type changed: the wrapper takes
     * the new original and the new parameters, converts the original to the old type, runs the handler and converts its answer back
     * ({@code retNew} also gets the new original, to keep what the old value did not carry).
     */
    private static boolean wrapValue(ClassNode node, MethodNode handler, AnnotationNode annotation, Entry e) {
        Type[] ha = Type.getArgumentTypes(handler.desc);
        Type oldRet = Type.getReturnType(handler.desc);
        Type newRet = Type.getReturnType(e.newDesc());
        if (ha.length < 1 || !ha[0].equals(oldRet) || !oldRet.equals(Type.getType(e.oldReturn()))) return false;
        if (ha.length - 1 > e.argMap().size()) return false;
        Type[] newArgs = Type.getArgumentTypes(e.newDesc());
        boolean isStatic = (handler.access & Opcodes.ACC_STATIC) != 0;
        Type[] wa = new Type[newArgs.length + 1];
        wa[0] = newRet;
        System.arraycopy(newArgs, 0, wa, 1, newArgs.length);
        String desc = Type.getMethodDescriptor(newRet, wa);
        String name = handler.name + "$mcc1201";
        for (MethodNode m : node.methods) if (m.name.equals(name) && m.desc.equals(desc)) return false;
        int[] slots = new int[wa.length];
        int slot = isStatic ? 0 : 1;
        for (int i = 0; i < wa.length; i++) {
            slots[i] = slot;
            slot += wa[i].getSize();
        }
        InsnList il = new InsnList();
        if (!isStatic) il.add(new VarInsnNode(Opcodes.ALOAD, 0));
        il.add(new VarInsnNode(Opcodes.ALOAD, slots[0]));
        il.add(helper(e.retOld(), "(Ljava/lang/Object;)Ljava/lang/Object;"));
        unbox(il, oldRet);
        for (int p = 1; p < ha.length; p++) {
            String tok = e.argMap().get(p - 1).trim();
            int at = tok.indexOf('@');
            if (tok.equals(THIS)) return false;
            if (at < 0) {
                int i = Integer.parseInt(tok) + 1;
                if (i >= wa.length || !wa[i].equals(ha[p])) return false;
                il.add(new VarInsnNode(wa[i].getOpcode(Opcodes.ILOAD), slots[i]));
                continue;
            }
            String helper = tok.substring(0, at);
            String arg = tok.substring(at + 1);
            if (arg.isEmpty()) {
                il.add(helper(helper, "()" + ha[p].getDescriptor()));
            } else {
                int i = Integer.parseInt(arg) + 1;
                if (i >= wa.length) return false;
                il.add(new VarInsnNode(wa[i].getOpcode(Opcodes.ILOAD), slots[i]));
                il.add(helper(helper, "(" + wa[i].getDescriptor() + ")" + ha[p].getDescriptor()));
            }
        }
        boolean itf = (node.access & Opcodes.ACC_INTERFACE) != 0;
        il.add(new MethodInsnNode(isStatic ? Opcodes.INVOKESTATIC : Opcodes.INVOKESPECIAL, node.name, handler.name, handler.desc, itf));
        box(il, oldRet);
        il.add(new VarInsnNode(Opcodes.ALOAD, slots[0]));
        il.add(helper(e.retNew(), "(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;"));
        il.add(new TypeInsnNode(Opcodes.CHECKCAST, newRet.getInternalName()));
        il.add(new InsnNode(Opcodes.ARETURN));
        MethodNode w = new MethodNode(handler.access, name, desc, null, null);
        w.instructions = il;
        w.maxLocals = slot + 1;
        w.maxStack = 8 + ha.length * 2;
        if (!moveAnnotation(handler, w, annotation)) return false;
        node.methods.add(w);
        return true;
    }

    /**
     * A {@code @Redirect} handler {@code (the call's receiver and arguments..., captured old target parameters...)} of a target whose parameters 1.21.1
     * reshaped: Mixin hands a redirect handler the target's parameters after the call's values, so the wrapper takes the call's values and all new
     * parameters, rebuilds the old parameters the handler captured from the row's argmap, and answers what the handler answers. The handler still
     * replaces the call. False when a captured parameter cannot be rebuilt with its type.
     */
    private static boolean wrapCapture(ClassNode node, MethodNode handler, AnnotationNode annotation, Entry e, int natural) {
        Type[] ha = Type.getArgumentTypes(handler.desc);
        Type ret = Type.getReturnType(handler.desc);
        Type[] newArgs = Type.getArgumentTypes(e.newDesc());
        int captured = ha.length - natural;
        if (natural < 0 || captured <= 0 || captured > e.argMap().size()) return false;
        boolean isStatic = (handler.access & Opcodes.ACC_STATIC) != 0;
        Type[] wa = new Type[natural + newArgs.length];
        System.arraycopy(ha, 0, wa, 0, natural);
        System.arraycopy(newArgs, 0, wa, natural, newArgs.length);
        String desc = Type.getMethodDescriptor(ret, wa);
        String name = handler.name + "$mcc1201";
        for (MethodNode m : node.methods) if (m.name.equals(name) && m.desc.equals(desc)) return false;
        int[] slots = new int[wa.length];
        int slot = isStatic ? 0 : 1;
        for (int i = 0; i < wa.length; i++) {
            slots[i] = slot;
            slot += wa[i].getSize();
        }
        InsnList il = new InsnList();
        if (!isStatic) il.add(new VarInsnNode(Opcodes.ALOAD, 0));
        for (int i = 0; i < natural; i++) il.add(new VarInsnNode(wa[i].getOpcode(Opcodes.ILOAD), slots[i]));
        for (int p = 0; p < captured; p++) {
            Type want = ha[natural + p];
            String tok = e.argMap().get(p).trim();
            int at = tok.indexOf('@');
            if (tok.equals(THIS)) return false;
            if (at < 0) {
                int i = Integer.parseInt(tok);
                if (i < 0 || i >= newArgs.length || !newArgs[i].equals(want)) return false;
                il.add(new VarInsnNode(newArgs[i].getOpcode(Opcodes.ILOAD), slots[natural + i]));
                continue;
            }
            String arg = tok.substring(at + 1);
            if (arg.isEmpty()) {
                il.add(helper(tok.substring(0, at), "()" + want.getDescriptor()));
            } else {
                int i = Integer.parseInt(arg);
                if (i < 0 || i >= newArgs.length) return false;
                il.add(new VarInsnNode(newArgs[i].getOpcode(Opcodes.ILOAD), slots[natural + i]));
                il.add(helper(tok.substring(0, at), "(" + newArgs[i].getDescriptor() + ")" + want.getDescriptor()));
            }
        }
        boolean itf = (node.access & Opcodes.ACC_INTERFACE) != 0;
        il.add(new MethodInsnNode(isStatic ? Opcodes.INVOKESTATIC : Opcodes.INVOKESPECIAL, node.name, handler.name, handler.desc, itf));
        il.add(new InsnNode(ret.getOpcode(Opcodes.IRETURN)));
        MethodNode w = new MethodNode(handler.access, name, desc, null, null);
        w.instructions = il;
        w.maxLocals = slot;
        w.maxStack = 8 + ha.length * 2;
        if (!moveAnnotation(handler, w, annotation)) return false;
        node.methods.add(w);
        return true;
    }

    private static final String[][] BOXES = {
        {"Z", "java/lang/Boolean", "booleanValue"}, {"B", "java/lang/Byte", "byteValue"}, {"C", "java/lang/Character", "charValue"}, {"S", "java/lang/Short", "shortValue"},
        {"I", "java/lang/Integer", "intValue"}, {"J", "java/lang/Long", "longValue"}, {"F", "java/lang/Float", "floatValue"}, {"D", "java/lang/Double", "doubleValue"}};

    /** The {@code Object} on the stack becomes a value of {@code t} (a {@code null} of a primitive type: a helper must not hand one over). */
    private static void unbox(InsnList il, Type t) {
        if (t.getSort() >= Type.ARRAY) {
            il.add(new TypeInsnNode(Opcodes.CHECKCAST, t.getInternalName()));
            return;
        }
        for (String[] b : BOXES) if (b[0].equals(t.getDescriptor())) {
            il.add(new TypeInsnNode(Opcodes.CHECKCAST, b[1]));
            il.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, b[1], b[2], "()" + b[0], false));
        }
    }

    private static void box(InsnList il, Type t) {
        for (String[] b : BOXES) if (b[0].equals(t.getDescriptor())) {
            il.add(new MethodInsnNode(Opcodes.INVOKESTATIC, b[1], "valueOf", "(" + b[0] + ")L" + b[1] + ";", false));
        }
    }
}
