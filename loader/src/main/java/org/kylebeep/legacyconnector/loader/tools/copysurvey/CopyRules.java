package org.kylebeep.legacyconnector.loader.tools.copysurvey;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import org.kylebeep.legacyconnector.loader.LegacyVersion;
import org.kylebeep.legacyconnector.loader.shim.ClassInfo;
import org.kylebeep.legacyconnector.loader.shim.ShimIndex;
import org.kylebeep.legacyconnector.loader.shim.ShimLiveness;
import org.kylebeep.legacyconnector.loader.synth.SynthDemand;
import org.kylebeep.legacyconnector.loader.transform.Hierarchy;
import org.kylebeep.legacyconnector.loader.transform.LinkReport;
import org.kylebeep.legacyconnector.loader.transform.ShimLinker;
import org.objectweb.asm.Handle;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.IntInsnNode;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.LookupSwitchInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TableSwitchInsnNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;
import org.objectweb.asm.tree.analysis.Analyzer;
import org.objectweb.asm.tree.analysis.AnalyzerException;
import org.objectweb.asm.tree.analysis.BasicInterpreter;
import org.objectweb.asm.tree.analysis.BasicValue;
import org.objectweb.asm.tree.analysis.Frame;

/**
 * Decides, for a member the layer answers with an empty stub, whether the old game's own code could stand in for it. A member is copyable when everything
 * its code uses is a working member of the shim or is copyable itself; anything doubtful is refused, because a wrong copy is worse than a stub.
 * Offline measurement only: nothing here runs in the game.
 */
final class CopyRules {
    enum Outcome {
        COPYABLE,
        /** The old body is empty or returns what the stub returns. */
        STUB_RIGHT,
        /** The layer answers the member at run time (a registered resolver, a generated enum constant, a method the shim implements above). */
        ANSWERED,
        /** Abstract or an interface method: there is no code to copy, a mod's own implementation is called as it is. */
        NO_BODY,
        REFUSED,
        /** A member of a class Forge added: its code comes from Forge, not from Minecraft. */
        FORGE,
        /** Another mod's API or a library. */
        OTHER_API,
        /** The old game has no such member (another build's name, a coremod's member). */
        NOT_FOUND
    }

    enum Reason { STUB, STATIC_STATE, INSTANCE_STATE, CLIENT, REGISTERS, CALLBACK, OVERRIDDEN, GAME_OBJECT, CONSTRUCTOR, NO_INSTANCE, LOCKS, TOO_LARGE }

    /** {@code methods}: old methods to copy; {@code instructions}: their total size; {@code closure}: keys of everything copied. */
    record Verdict(Outcome outcome, Reason reason, String detail, int methods, int instructions, Set<String> closure) {
        static Verdict of(Outcome o, String detail) {
            return new Verdict(o, null, detail, 0, 0, Set.of());
        }

        static Verdict refused(Reason r, String detail) {
            return new Verdict(Outcome.REFUSED, r, detail, 0, 0, Set.of());
        }
    }

    private static final class Refusal extends RuntimeException {
        final Reason reason;

        Refusal(Reason reason, String detail) {
            super(detail, null, false, false);
            this.reason = reason;
        }
    }

    /** What the copy still has to bring along. {@code kind}: M a method called virtually, S one called exactly (static, super, private), C a class, F a static field. */
    private record Need(char kind, String owner, String name, String desc) {
        String key() {
            return kind == 'C' ? "class " + owner : owner + "." + name + (kind == 'F' ? ":" : "") + desc;
        }
    }

    /** Classes whose instances the game or the layer makes and hosts: a copy of such a class would not be what the running game uses. */
    private static final Set<String> GAME_OBJECTS = Set.of("net/minecraft/block/Block", "net/minecraft/item/Item", "net/minecraft/entity/Entity",
            "net/minecraft/tileentity/TileEntity", "net/minecraft/enchantment/Enchantment", "net/minecraft/potion/Potion", "net/minecraft/potion/PotionType",
            "net/minecraft/world/World", "net/minecraft/world/WorldProvider", "net/minecraft/world/WorldType", "net/minecraft/world/biome/BiomeGenBase",
            "net/minecraft/world/biome/Biome", "net/minecraft/inventory/Container", "net/minecraft/creativetab/CreativeTabs", "net/minecraft/network/Packet",
            "net/minecraft/network/INetHandler", "net/minecraft/stats/StatBase", "net/minecraft/world/gen/structure/StructureComponent",
            "net/minecraft/world/gen/structure/StructureStart", "net/minecraft/world/gen/MapGenBase", "net/minecraft/world/storage/WorldSavedData",
            "net/minecraft/world/WorldSavedData", "net/minecraft/world/chunk/Chunk", "net/minecraft/world/chunk/IChunkProvider",
            "net/minecraft/world/gen/IChunkGenerator", "net/minecraft/command/ICommand", "net/minecraft/server/MinecraftServer",
            "net/minecraft/advancements/ICriterionTrigger", "net/minecraft/world/storage/loot/functions/LootFunction",
            "net/minecraft/world/storage/loot/conditions/LootCondition");

    private static final Pattern REGISTERS = Pattern.compile("register[A-Z]?\\w*|add(Mapping|Recipe|ShapelessRecipe|Smelting|SmeltingRecipe\\w*|Object|StatToList)"
            + "|func_151393_a|func_151394_a|func_151396_a|putObject|createKey|addBrewing|addMix");

    /** Types whose instances never change (a second copy of such a constant cannot disagree with the first), and helpers without shared state. */
    private static final Set<String> CONSTANTS = Set.of("java/lang/String", "java/lang/Integer", "java/lang/Long", "java/lang/Float", "java/lang/Double",
            "java/lang/Boolean", "java/lang/Byte", "java/lang/Short", "java/lang/Character", "java/lang/Class", "java/util/UUID", "java/util/regex/Pattern",
            "java/util/Random", "java/util/Locale", "java/math/BigInteger", "java/math/BigDecimal", "java/nio/charset/Charset", "org/apache/logging/log4j/Logger",
            "com/google/common/base/Splitter", "com/google/common/base/Joiner", "com/google/common/base/CharMatcher",
            "com/google/common/collect/ImmutableList", "com/google/common/collect/ImmutableSet", "com/google/common/collect/ImmutableMap");
    private static final Set<String> GAME_CONSTANTS = Set.of("net/minecraft/util/ResourceLocation", "net/minecraft/util/math/Vec3d", "net/minecraft/util/math/Vec3i",
            "net/minecraft/util/math/BlockPos", "net/minecraft/util/math/AxisAlignedBB");

    private static final int EXPLORE_LIMIT = 1500;

    private final OldGame old;
    private final LegacyVersion version;
    private final ShimIndex shim;
    private final Hierarchy hierarchy;
    private final ShimLiveness liveness;
    private final int limit;
    private final Map<String, Link> links = new HashMap<>();
    /** Generated classes some mod constructs or extends (with everything above them): only those have instances. */
    private final Set<String> constructed = new HashSet<>();
    private Set<Reason> relaxed = Set.of();

    CopyRules(OldGame old, LegacyVersion version, ShimIndex shim, ClassLoader libraries, ShimLiveness liveness, int limit) {
        this.old = old;
        this.version = version;
        this.shim = shim;
        this.hierarchy = new Hierarchy(shim, libraries, Map.of(), version);
        this.liveness = liveness;
        this.limit = limit;
    }

    /** Measures what one rule costs: with a reason in {@code relaxed} the judge goes on as if that obstacle did not matter. Such a copy would not be right. */
    void relax(Set<Reason> reasons) {
        relaxed = reasons;
    }

    private void refuse(Reason reason, String detail) {
        if (!relaxed.contains(reason)) throw new Refusal(reason, detail);
    }

    /** Tells the rules which members the mods use ({@code owner.name+desc}): a constructor among them means that instances of its class exist. */
    void used(Iterable<String> members) {
        for (String m : members) if (m.contains(".<init>(")) constructed.addAll(old.ancestry(m.substring(0, m.indexOf('.'))));
    }

    /**
     * @param member {@code owner.name(desc)} or {@code owner.name:desc} as the link report prints it, with slashes
     * @param superOnly every mod only calls it as {@code super.x()} from its own x, which nothing calls
     * @param answered the runtime has a resolver for it
     */
    Verdict judge(String member, boolean superOnly, boolean answered) {
        int adapted = member.indexOf(" -> ");
        String plain = adapted < 0 ? member : member.substring(0, adapted);
        int dot = plain.indexOf('.');
        String owner = plain.substring(0, dot);
        String rest = plain.substring(dot + 1);
        String legacy = legacy(owner);
        if (legacy.startsWith("net/minecraftforge/") || legacy.startsWith("cpw/mods/fml/")) return Verdict.of(Outcome.FORGE, "");
        if (!legacy.startsWith("net/minecraft/")) return Verdict.of(Outcome.OTHER_API, "");
        if (answered) return Verdict.of(Outcome.ANSWERED, "resolver");
        ClassNode cls = old.get(owner);
        if (cls == null) return Verdict.of(Outcome.NOT_FOUND, "class");
        int paren = rest.indexOf('(');
        try {
            return paren < 0 ? judgeField(cls, rest.substring(0, rest.indexOf(':')), rest.substring(rest.indexOf(':') + 1))
                    : judgeMethod(cls, rest.substring(0, paren), rest.substring(paren), superOnly, adapted >= 0);
        } catch (Refusal r) {
            return Verdict.refused(r.reason, r.getMessage());
        }
    }

    private Verdict judgeField(ClassNode cls, String name, String desc) {
        OldGame.OldField f = old.field(cls.name, name, desc);
        if (f == null) return Verdict.of(Outcome.NOT_FOUND, "field");
        if (client(cls.name)) refuse(Reason.CLIENT, "field of a client class");
        if ((f.field().access & Opcodes.ACC_STATIC) == 0) {
            if (hierarchy.isShim(cls.name)) {
                refuse(Reason.INSTANCE_STATE, "an instance field the shim object does not have");
                return closure();
            }
            instances(f.owner().name);
            return closure(new Need('C', f.owner().name, "", ""));
        }
        if (isEnum(cls) && desc.equals("L" + cls.name + ";")) return Verdict.of(Outcome.ANSWERED, "enum constant");
        return closure(new Need('F', cls.name, name, desc));
    }

    private Verdict judgeMethod(ClassNode cls, String name, String desc, boolean superOnly, boolean adapted) {
        OldGame.OldMethod m = old.method(cls.name, name, desc);
        if (isEnum(cls) && (name.equals("values") || name.equals("valueOf"))) return Verdict.of(Outcome.ANSWERED, "enum");
        if (m == null) return Verdict.of(Outcome.NOT_FOUND, "method");
        if ((m.method().access & Opcodes.ACC_ABSTRACT) != 0) return Verdict.of(Outcome.NO_BODY, "");
        if (client(cls.name) || clientOnly(m.method())) refuse(Reason.CLIENT, "client class or client-only method");
        if (name.equals("<init>")) {
            if (hierarchy.isShim(cls.name)) {
                refuse(Reason.CONSTRUCTOR, adapted ? "the shim's nearest constructor runs instead" : "constructor of a hand-written class");
                return closure(new Need('S', cls.name, name, desc));
            }
            return closure(new Need('C', cls.name, "", ""), new Need('S', cls.name, name, desc));
        }
        if (sameAsStub(m.method())) return Verdict.of(Outcome.STUB_RIGHT, "");
        boolean isStatic = (m.method().access & Opcodes.ACC_STATIC) != 0;
        if (!isStatic && hierarchy.isSynth(cls.name) && shimImplements(cls.name, name + desc)) return Verdict.of(Outcome.ANSWERED, "the shim implements it above");
        if (superOnly) refuse(Reason.CALLBACK, "only the old game called it: mods override it and call super");
        if (isStatic || (m.method().access & Opcodes.ACC_PRIVATE) != 0) return closure(new Need('S', cls.name, name, desc));
        if (hierarchy.isShim(cls.name) || gameObject(cls.name) != null) return closure(new Need('M', cls.name, name, desc));
        // a synthesized plain class: its instances have to be made by the copy as well
        instances(cls.name);
        return closure(new Need('C', cls.name, "", ""), new Need('S', cls.name, name, desc));
    }

    private void instances(String cls) {
        if (gameObject(cls) == null && !constructed.contains(cls)) refuse(Reason.NO_INSTANCE, "no mod makes one and the layer has none to give");
    }

    // ------------------------------------------------------------------ the closure

    private Verdict closure(Need... roots) {
        Set<String> copied = new LinkedHashSet<>();
        ArrayDeque<Need> todo = new ArrayDeque<>();
        Set<String> queued = new HashSet<>();
        for (Need r : roots) if (queued.add(r.key())) todo.add(r);
        int methods = 0;
        int instructions = 0;
        while (!todo.isEmpty()) {
            Need n = todo.poll();
            List<Need> more = new ArrayList<>();
            int size;
            try {
                size = expand(n, more);
            } catch (Refusal r) {
                String at = roots[roots.length - 1].key().equals(n.key()) ? "" : " (in " + legacy(n.key()) + ")";
                throw new Refusal(r.reason, r.getMessage() + at);
            }
            copied.add(n.key());
            if (size > 0 && n.kind != 'F') methods++;
            instructions += size;
            for (Need x : more) if (queued.add(x.key())) todo.add(x);
            if (queued.size() > EXPLORE_LIMIT) throw new Refusal(Reason.TOO_LARGE, "more than " + EXPLORE_LIMIT + " members");
        }
        if (methods > limit) return new Verdict(Outcome.REFUSED, Reason.TOO_LARGE, methods + " methods", methods, instructions, copied);
        return new Verdict(Outcome.COPYABLE, null, "", methods, instructions, copied);
    }

    /** What {@code n} needs, added to {@code more}; the number of instructions it brings itself. */
    private int expand(Need n, List<Need> more) {
        if (client(n.owner)) refuse(Reason.CLIENT, legacy(n.owner));
        return switch (n.kind) {
            case 'C' -> expandClass(n.owner, more);
            case 'F' -> expandStatic(n, more);
            default -> expandMethod(n, more);
        };
    }

    private int expandMethod(Need n, List<Need> more) {
        OldGame.OldMethod m = old.method(n.owner, n.name, n.desc);
        if (m == null) {
            throw new Refusal(Reason.STUB, "missing " + legacy(n.key()));
        }
        int access = m.method().access;
        if ((access & Opcodes.ACC_ABSTRACT) != 0) throw new Refusal(Reason.STUB, "abstract " + legacy(n.key()));
        if ((access & (Opcodes.ACC_NATIVE | Opcodes.ACC_SYNCHRONIZED)) != 0) refuse(Reason.LOCKS, "native or synchronized " + legacy(n.key()));
        if (clientOnly(m.method())) refuse(Reason.CLIENT, "client-only " + legacy(n.key()));
        if (n.kind == 'M' && (access & (Opcodes.ACC_STATIC | Opcodes.ACC_PRIVATE | Opcodes.ACC_FINAL)) == 0) {
            for (OldGame.OldMethod o : old.overrides(n.owner, n.name, n.desc)) {
                // an override in a class whose objects can exist without the copy: the base code would answer wrong for them
                if ((hierarchy.isShim(o.owner().name) || gameObject(o.owner().name) != null) && !sameBody(o.method(), m.method())) {
                    refuse(Reason.OVERRIDDEN, legacy(o.owner().name) + " has its own " + n.name);
                }
            }
        }
        for (AbstractInsnNode i : m.method().instructions) scan(i, m.owner(), more, null);
        return size(m.method().instructions);
    }

    /** Copying a class: its supertypes, and every method it has that code outside the copy can call through a type above it. */
    private int expandClass(String name, List<Need> more) {
        ClassNode c = old.get(name);
        if (c == null || !hierarchy.isSynth(name)) throw new Refusal(Reason.STUB, "class " + legacy(name));
        String root = gameObject(name);
        if (root != null) refuse(Reason.GAME_OBJECT, legacy(name) + " is a " + root.substring(root.lastIndexOf('/') + 1));
        List<String> parents = new ArrayList<>(c.interfaces);
        parents.add(c.superName);
        for (String p : parents) {
            if (hierarchy.isShim(p) || !hierarchy.isSynth(p) && hierarchy.find(p) != null) continue; // working classes of the shim, Java or a library
            if (old.get(p) == null) throw new Refusal(Reason.STUB, "supertype " + legacy(p));
            if ((old.get(p).access & Opcodes.ACC_INTERFACE) == 0) more.add(new Need('C', p, "", ""));
        }
        for (MethodNode m : c.methods) {
            if (m.name.startsWith("<") || (m.access & (Opcodes.ACC_STATIC | Opcodes.ACC_PRIVATE | Opcodes.ACC_ABSTRACT)) != 0) continue;
            if (declaredAbove(c, m.name + m.desc)) more.add(new Need('S', c.name, m.name, m.desc));
        }
        return 0;
    }

    private boolean declaredAbove(ClassNode c, String member) {
        Set<String> above = old.ancestry(c.name);
        above.remove(c.name);
        for (String a : above) {
            ClassNode o = old.get(a);
            if (o != null) {
                for (MethodNode m : o.methods) if ((m.name + m.desc).equals(member)) return true;
            } else {
                ClassInfo info = hierarchy.find(a);
                if (info != null && info.methods.containsKey(member)) return true;
            }
        }
        return false;
    }

    /** A static field: only a constant may exist twice. */
    private int expandStatic(Need n, List<Need> more) {
        OldGame.OldField f = old.field(n.owner, n.name, n.desc);
        if (f == null) throw new Refusal(Reason.STUB, "missing " + legacy(n.key()));
        if ((f.field().access & Opcodes.ACC_STATIC) == 0) throw new Refusal(Reason.INSTANCE_STATE, legacy(n.key()));
        if (f.field().value != null && (f.field().access & Opcodes.ACC_FINAL) != 0) return 1;
        if ((f.field().access & Opcodes.ACC_FINAL) == 0) refuse(Reason.STATIC_STATE, "not final: " + legacy(f.key()));
        if (old.assignedLater.contains(f.key())) refuse(Reason.STATIC_STATE, "assigned later: " + legacy(f.key()));
        Type t = Type.getType(f.field().desc);
        if (t.getSort() == Type.ARRAY) {
            if (old.arraysWritten.contains(f.key())) refuse(Reason.STATIC_STATE, "array written later: " + legacy(f.key()));
            t = t.getElementType();
        }
        if (t.getSort() == Type.OBJECT && !constantType(t.getInternalName())) refuse(Reason.STATIC_STATE, legacy(f.key()));
        MethodNode init = f.owner().methods.stream().filter(m -> m.name.equals("<clinit>")).findFirst().orElse(null);
        if (init == null) return 1; // never set: its default
        List<AbstractInsnNode> slice = initialiser(f, init);
        for (AbstractInsnNode i : slice) scan(i, f.owner(), more, f);
        return slice.size();
    }

    private boolean constantType(String type) {
        if (CONSTANTS.contains(type) || GAME_CONSTANTS.contains(legacy(type))) return true;
        ClassNode c = old.get(type);
        return c != null && isEnum(c);
    }

    /** The statements of a class initialiser that compute one field (statement: the code between two points with an empty stack). */
    static List<AbstractInsnNode> initialiser(OldGame.OldField f, MethodNode init) {
        AbstractInsnNode[] all = init.instructions.toArray();
        int[] statement = new int[all.length];
        try {
            Frame<BasicValue>[] frames = new Analyzer<>(new BasicInterpreter()).analyze(f.owner().name, init);
            int id = 0;
            for (int i = 0; i < all.length; i++) {
                if (frames[i] != null && frames[i].getStackSize() == 0) id = i;
                statement[i] = id;
            }
        } catch (AnalyzerException e) {
            return List.of(all);
        }
        // a jump ties everything between its ends together (loops that fill an array)
        for (int i = 0; i < all.length; i++) {
            List<AbstractInsnNode> targets = new ArrayList<>();
            if (all[i] instanceof JumpInsnNode j) targets.add(j.label);
            else if (all[i] instanceof TableSwitchInsnNode s) {
                targets.addAll(s.labels);
                targets.add(s.dflt);
            } else if (all[i] instanceof LookupSwitchInsnNode s) {
                targets.addAll(s.labels);
                targets.add(s.dflt);
            }
            for (AbstractInsnNode t : targets) {
                int to = init.instructions.indexOf(t);
                int lo = Math.min(i, to);
                int hi = Math.max(i, to);
                int id = statement[lo];
                int last = statement[hi];
                for (int k = 0; k < all.length; k++) if (k >= lo && k <= hi || statement[k] == last || statement[k] == id) statement[k] = id;
            }
        }
        Set<Integer> wanted = new HashSet<>();
        Set<Integer> vars = new HashSet<>();
        for (int i = 0; i < all.length; i++) {
            if (all[i] instanceof FieldInsnNode x && x.name.equals(f.field().name) && x.desc.equals(f.field().desc) && x.owner.equals(f.owner().name)) {
                // a statement that only reads it to compute another field is not part of this one
                boolean mine = x.getOpcode() == Opcodes.PUTSTATIC;
                if (!mine) {
                    boolean putsOther = false;
                    for (int k = 0; k < all.length; k++) if (statement[k] == statement[i] && all[k].getOpcode() == Opcodes.PUTSTATIC) putsOther = true;
                    mine = !putsOther;
                }
                if (mine) wanted.add(statement[i]);
            }
        }
        for (boolean grown = true; grown; ) {
            grown = false;
            for (int i = 0; i < all.length; i++) {
                if (!(all[i] instanceof VarInsnNode v)) continue;
                boolean store = v.getOpcode() >= Opcodes.ISTORE;
                if (wanted.contains(statement[i]) && !store) vars.add(v.var);
                if (store && vars.contains(v.var) && wanted.add(statement[i])) grown = true;
            }
        }
        List<AbstractInsnNode> out = new ArrayList<>();
        for (int i = 0; i < all.length; i++) if (all[i].getOpcode() >= 0 && all[i].getOpcode() != Opcodes.RETURN && wanted.contains(statement[i])) out.add(all[i]);
        return out;
    }

    // ------------------------------------------------------------------ one instruction

    /** Refuses the instruction or adds what it needs. {@code initialised}: the static field whose initialiser is being read. */
    private void scan(AbstractInsnNode i, ClassNode from, List<Need> more, OldGame.OldField initialised) {
        // Forge 1.20.1 port: Java 17 has no pattern switch
        if (i instanceof InsnNode x && x.getOpcode() == Opcodes.MONITORENTER) refuse(Reason.LOCKS, "synchronized block");
        else if (i instanceof FieldInsnNode f) field(f, more, initialised);
        else if (i instanceof MethodInsnNode m) method(m.getOpcode(), m.owner, m.name, m.desc, m.itf, more);
        else if (i instanceof InvokeDynamicInsnNode d) {
                Type made = Type.getReturnType(d.desc);
                if (made.getSort() == Type.OBJECT) type(made.getInternalName(), "lambda of ");
                for (Object a : d.bsmArgs) {
                    if (!(a instanceof Handle h)) continue;
                    int op = switch (h.getTag()) {
                        case Opcodes.H_INVOKESTATIC -> Opcodes.INVOKESTATIC;
                        case Opcodes.H_INVOKEINTERFACE -> Opcodes.INVOKEINTERFACE;
                        case Opcodes.H_NEWINVOKESPECIAL, Opcodes.H_INVOKESPECIAL -> Opcodes.INVOKESPECIAL;
                        default -> Opcodes.INVOKEVIRTUAL;
                    };
                    if (h.getTag() == Opcodes.H_NEWINVOKESPECIAL && hierarchy.isSynth(h.getOwner())) more.add(new Need('C', h.getOwner(), "", ""));
                    method(op, h.getOwner(), h.getName(), h.getDesc(), h.isInterface(), more);
                }
        } else if (i instanceof TypeInsnNode t) {
                String type = t.desc.startsWith("[") ? element(t.desc) : t.desc;
                if (type == null || !hierarchy.isSynth(type)) {
                    if (type != null) clientType(type);
                } else if (t.getOpcode() == Opcodes.NEW) {
                    more.add(new Need('C', type, "", ""));
                } else if (!type.equals(from.name) && t.getOpcode() != Opcodes.ANEWARRAY) {
                    type(type, "cast or type test of ");
                }
        } else if (i instanceof LdcInsnNode l && l.cst instanceof Type t && t.getSort() == Type.OBJECT) {
            type(t.getInternalName(), "class constant ");
        }
    }

    private void type(String name, String how) {
        clientType(name);
        if (hierarchy.isSynth(name)) refuse(Reason.STUB, how + legacy(name));
    }

    private void clientType(String name) {
        if (client(name)) refuse(Reason.CLIENT, legacy(name));
    }

    private void field(FieldInsnNode f, List<Need> more, OldGame.OldField initialised) {
        clientType(f.owner);
        boolean isStatic = f.getOpcode() == Opcodes.GETSTATIC || f.getOpcode() == Opcodes.PUTSTATIC;
        boolean write = f.getOpcode() == Opcodes.PUTSTATIC || f.getOpcode() == Opcodes.PUTFIELD;
        if (initialised != null && f.name.equals(initialised.field().name) && f.owner.equals(initialised.owner().name)) return;
        OldGame.OldField of = old.field(f.owner, f.name, f.desc);
        Link link = links.computeIfAbsent(f.getOpcode() + f.owner + "." + f.name + ":" + f.desc, k -> link(new FieldInsnNode(f.getOpcode(), f.owner, f.name, f.desc)));
        if (link.problem == null) {
            String hollow = link.members.stream().map(x -> hollowField(x, of, write)).filter(java.util.Objects::nonNull).findFirst().orElse(null);
            if (hollow != null) refuse(isStatic ? Reason.STATIC_STATE : Reason.INSTANCE_STATE, hollow);
            return;
        }
        if (of == null) throw new Refusal(Reason.STUB, link.problem);
        if (isStatic) {
            if (write) refuse(Reason.STATIC_STATE, "writes " + legacy(of.key()));
            more.add(new Need('F', of.owner().name, f.name, f.desc));
        } else if (hierarchy.isSynth(of.owner().name) && gameObject(of.owner().name) == null) {
            more.add(new Need('C', of.owner().name, "", ""));
        } else {
            refuse(Reason.INSTANCE_STATE, legacy(of.key()));
        }
    }

    private void method(int op, String owner, String name, String desc, boolean itf, List<Need> more) {
        if (owner.startsWith("[")) return;
        clientType(owner);
        boolean game = hierarchy.isSynth(owner) || hierarchy.isShim(owner);
        if (game && REGISTERS.matcher(name).matches()) refuse(Reason.REGISTERS, legacy(owner) + "." + name);
        Link link = links.computeIfAbsent(op + owner + "." + name + desc, k -> link(new MethodInsnNode(op, owner, name, desc, itf)));
        if (link.problem == null) {
            for (AbstractInsnNode x : link.members) {
                String hollow = x instanceof MethodInsnNode m && !m.name.startsWith(ShimIndex.GETTER_PREFIX) && !m.name.startsWith(ShimIndex.SETTER_PREFIX)
                        ? hollowMethod(m, old.method(owner, name, desc)) : null;
                if (hollow != null) throw new Refusal(Reason.STUB, hollow);
            }
            return;
        }
        OldGame.OldMethod m = game ? old.method(owner, name, desc) : null;
        if (m == null) throw new Refusal(Reason.STUB, link.problem);
        if (name.equals("<init>")) {
            if (hierarchy.isShim(owner)) throw new Refusal(Reason.STUB, "constructor the shim lacks: " + legacy(m.key()));
            more.add(new Need('S', owner, name, desc)); // the class itself comes with NEW, or with the subclass that calls super(...)
        } else {
            boolean exact = op == Opcodes.INVOKESTATIC || op == Opcodes.INVOKESPECIAL;
            more.add(new Need(exact ? 'S' : 'M', owner, name, desc));
        }
    }

    // ------------------------------------------------------------------ what the shim gives

    /** How one member access links: the instructions it became, or why it does not reach real code. */
    private record Link(List<AbstractInsnNode> members, String problem) {}

    /** Runs the real linker over one instruction, so an access that the translation adapts (virtual fields, wider arguments, facades) counts as provided. */
    private Link link(AbstractInsnNode insn) {
        ClassNode node = new ClassNode();
        node.name = "copysurvey/Probe";
        node.superName = "java/lang/Object";
        MethodNode m = new MethodNode(Opcodes.ACC_STATIC, "m", "()V", null, null);
        m.instructions.add(insn);
        m.instructions.add(new InsnNode(Opcodes.RETURN));
        node.methods.add(m);
        LinkReport report = new LinkReport();
        ShimLinker.apply(node, hierarchy, report, new SynthDemand());
        for (Map<String, ?> bad : List.of(report.stubbedMembers, report.missingShimMembers, report.missingClasses, report.missingLibraryMembers,
                report.missingRequiredLibClasses, report.missingLwjglClasses, report.externalClasses, report.ownMissingMembers)) {
            if (!bad.isEmpty()) return new Link(List.of(), legacy(bad.keySet().iterator().next()));
        }
        List<AbstractInsnNode> members = new ArrayList<>();
        for (AbstractInsnNode i : m.instructions) {
            Hierarchy.Lookup l = i instanceof MethodInsnNode c && !c.owner.startsWith("[") ? hierarchy.resolveMethod(c.owner, c.name, c.desc)
                    : i instanceof FieldInsnNode f ? hierarchy.resolveField(f.owner, f.name, f.desc) : null;
            if (l == null) continue;
            if (l != Hierarchy.Lookup.FOUND) return new Link(List.of(), "unknown " + legacy(i instanceof MethodInsnNode call ? call.owner + "." + call.name : ((FieldInsnNode) i).owner));
            members.add(i);
        }
        return new Link(members, null);
    }

    /** The shim method exists but is itself an empty body, while the old one did something. */
    private String hollowMethod(MethodInsnNode call, OldGame.OldMethod was) {
        if (!hierarchy.isShim(call.owner)) return null;
        String key = declaring(call.owner, call.name + call.desc, false);
        String stub = key == null ? null : liveness.stub(key);
        if (stub == null) return null;
        if (stub.equals("T")) return "the shim's " + legacy(key) + " throws";
        if (!stub.equals("E") && !stub.startsWith("C:")) return null;
        String of = legacy(call.owner);
        if (of.equals("net/minecraft/profiler/Profiler")) return null; // timing sections: leaving them out changes nothing
        if (was == null && !of.startsWith("net/minecraftforge/") && !of.startsWith("cpw/mods/fml/")) return null;
        if (was != null && ((was.method().access & Opcodes.ACC_ABSTRACT) != 0 || constantBody(was.method()) != null)) return null;
        return "the shim's " + legacy(key) + " is empty";
    }

    private String hollowField(AbstractInsnNode x, OldGame.OldField was, boolean write) {
        String fieldKey;
        if (x instanceof MethodInsnNode m) {
            if (write) return null;
            String key = m.owner + "." + m.name + m.desc;
            String stub = liveness.stub(key);
            if (stub == null) return null;
            if (stub.equals("T")) return "the shim's " + legacy(key) + " throws";
            if (stub.equals("E") || stub.startsWith("C:")) {
                return was != null && was.field().value != null ? null : "the shim's " + legacy(key) + " is a constant";
            }
            fieldKey = declaring(m.owner, m.name.substring(ShimIndex.GETTER_PREFIX.length()) + ":" + Type.getReturnType(m.desc).getDescriptor(), true);
        } else {
            FieldInsnNode f = (FieldInsnNode) x;
            if (!hierarchy.isShim(f.owner)) return null;
            fieldKey = declaring(f.owner, f.name + ":" + f.desc, true);
        }
        if (fieldKey == null) return null;
        if (x instanceof FieldInsnNode && ownState(fieldKey)) return "the shim object keeps its state elsewhere, not only in " + legacy(fieldKey);
        if (write) return liveness.read(fieldKey) == 'R' ? null : "nothing reads the shim's " + legacy(fieldKey);
        char written = liveness.written(fieldKey);
        if (written == 'W') return null;
        if (written == 'I' && was == null && isStaticField(fieldKey)) return null; // a constant of a Forge class
        if (written == 'I' && was != null && ((was.field().access & Opcodes.ACC_FINAL) != 0
                || (was.field().access & Opcodes.ACC_STATIC) != 0 && !old.assignedLater.contains(was.key()))) return null;
        return "nothing fills the shim's " + legacy(fieldKey);
    }

    /**
     * A field that was not public, in a hand-written class that also has instance fields the old class did not have: such an object is often a view of a modern one and
     * leaves its old-looking fields empty then, so only the shim's own methods know the answer.
     */
    private boolean ownState(String fieldKey) {
        int dot = fieldKey.indexOf('.');
        String owner = fieldKey.substring(0, dot);
        ClassInfo c = hierarchy.isShim(owner) ? hierarchy.find(owner) : null;
        ClassNode was = c == null ? null : old.get(owner);
        if (was == null) return false;
        Set<String> before = new HashSet<>();
        boolean hidden = false; // by the old access: the build widens the shim's
        for (FieldNode f : was.fields) {
            before.add(f.name);
            hidden |= (f.name + ":" + f.desc).equals(fieldKey.substring(dot + 1)) && (f.access & Opcodes.ACC_PUBLIC) == 0;
        }
        if (!hidden) return false;
        for (Map.Entry<String, Integer> f : c.fields.entrySet()) {
            if ((f.getValue() & Opcodes.ACC_STATIC) == 0 && !before.contains(f.getKey().substring(0, f.getKey().indexOf(':')))) return true;
        }
        return false;
    }

    private boolean isStaticField(String key) {
        int dot = key.indexOf('.');
        ClassInfo c = hierarchy.find(key.substring(0, dot));
        return c != null && (c.fields.getOrDefault(key.substring(dot + 1), 0) & Opcodes.ACC_STATIC) != 0;
    }

    private String declaring(String owner, String member, boolean field) {
        ArrayDeque<String> todo = new ArrayDeque<>(List.of(owner));
        Set<String> seen = new HashSet<>();
        while (!todo.isEmpty()) {
            String n = todo.poll();
            ClassInfo c = seen.add(n) ? hierarchy.find(n) : null;
            if (c == null) continue;
            if ((field ? c.fields : c.methods).containsKey(member)) return n + "." + member;
            if (c.superName != null) todo.addFirst(c.superName);
            todo.addAll(c.interfaces);
        }
        return null;
    }

    /** As {@code SynthJarBuilder.implementedAbove}: the generated method calls the hand-written one of a superclass. */
    private boolean shimImplements(String name, String member) {
        Set<String> seen = new HashSet<>();
        ClassInfo c = hierarchy.find(name);
        for (String n = c == null ? null : c.superName; n != null && seen.add(n); ) {
            ClassInfo info = hierarchy.find(n);
            if (info == null) return false;
            Integer access = hierarchy.isShim(n) ? info.methods.get(member) : null;
            if (access != null) return (access & (Opcodes.ACC_ABSTRACT | Opcodes.ACC_STATIC)) == 0;
            n = info.superName;
        }
        return false;
    }

    // ------------------------------------------------------------------ small facts

    String legacy(String name) {
        for (String p : List.of(version.synthPrefix(), version.shimPrefix(), version.linkPrefix())) name = name.replace(p, "");
        return name;
    }

    /** The game object class above {@code name} (legacy name), or null. */
    private String gameObject(String name) {
        for (String a : old.ancestry(name)) if (GAME_OBJECTS.contains(legacy(a))) return legacy(a);
        return null;
    }

    private boolean client(String name) {
        String n = legacy(name);
        return n.startsWith("net/minecraft/client/") || n.startsWith("net/minecraftforge/client/") || n.startsWith("cpw/mods/fml/client/")
                || n.startsWith("net/minecraftforge/fml/client/") || n.startsWith("org/lwjgl/") || n.startsWith("paulscode/") || n.startsWith("com/mojang/blaze3d/")
                || n.startsWith("net/minecraft/realms/");
    }

    private static boolean clientOnly(MethodNode m) {
        if (m.visibleAnnotations == null) return false;
        for (AnnotationNode a : m.visibleAnnotations) {
            if (!a.desc.endsWith("/SideOnly;") || a.values == null) continue;
            for (Object v : a.values) if (v instanceof String[] e && e.length == 2 && e[1].equals("CLIENT")) return true;
        }
        return false;
    }

    private static boolean isEnum(ClassNode c) {
        return (c.access & Opcodes.ACC_ENUM) != 0 && "java/lang/Enum".equals(c.superName);
    }

    private static String element(String arrayDesc) {
        Type t = Type.getType(arrayDesc).getElementType();
        return t.getSort() == Type.OBJECT ? t.getInternalName() : null;
    }

    private static int size(Iterable<AbstractInsnNode> code) {
        int n = 0;
        for (AbstractInsnNode i : code) if (i.getOpcode() >= 0) n++;
        return n;
    }

    /** The constant a method returns ("void", "0", "null", "this", another literal), or null when it does anything else. */
    static String constantBody(MethodNode m) {
        List<AbstractInsnNode> code = new ArrayList<>();
        for (AbstractInsnNode i : m.instructions) if (i.getOpcode() >= 0) code.add(i);
        if (code.size() == 1 && code.get(0).getOpcode() == Opcodes.RETURN) return "void";
        if (code.size() != 2 || code.get(1).getOpcode() < Opcodes.IRETURN || code.get(1).getOpcode() > Opcodes.ARETURN) return null;
        AbstractInsnNode v = code.get(0);
        int op = v.getOpcode();
        if (op == Opcodes.ACONST_NULL) return "null";
        if (op == Opcodes.ICONST_0 || op == Opcodes.LCONST_0 || op == Opcodes.FCONST_0 || op == Opcodes.DCONST_0) return "0";
        if (op >= Opcodes.ICONST_M1 && op <= Opcodes.DCONST_1) return "op" + op;
        if (v instanceof IntInsnNode n) return "" + n.operand;
        if (v instanceof LdcInsnNode l) return "" + l.cst;
        if (op == Opcodes.ALOAD && ((VarInsnNode) v).var == 0 && (m.access & Opcodes.ACC_STATIC) == 0) return "this";
        return null;
    }

    /** Whether the generated stub ({@code Defaults.returnDefault}) already does what the old method did. */
    static boolean sameAsStub(MethodNode m) {
        String c = constantBody(m);
        if (c == null) return false;
        Type ret = Type.getReturnType(m.desc);
        if (c.equals("void") || c.equals("0") || c.equals("this")) return true;
        if (!c.equals("null") || ret.getSort() != Type.OBJECT) return false;
        String n = ret.getInternalName();
        return !n.startsWith("java/util/") && !n.startsWith("com/google/common/collect/") && !n.endsWith("/item/ItemStack") && !n.endsWith("/util/NonNullList");
    }

    private static boolean sameBody(MethodNode a, MethodNode b) {
        String x = constantBody(a);
        return x != null && x.equals(constantBody(b));
    }
}
