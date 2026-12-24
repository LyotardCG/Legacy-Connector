package org.kylepitcock.legacyconnector.loader.transform;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import java.util.zip.ZipFile;
import org.kylepitcock.legacyconnector.loader.LegacyJar;
import org.kylepitcock.legacyconnector.loader.LegacyVersion;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * One legacy version's coremods applied to another version's mod classes that the coremods' version uses as its own: a 1.12.2 add-on's hooks
 * into a mod the pack runs in its 1.7.10 release (Incorporeal's corporea inhibitor and inventory wrap hooks in 1.7.10 Botania). FML ran every
 * transformer on every class, so the hook went in wherever the class was; here a class gets another version's transformers when that version's
 * jars do not hold a class of that name (its code links to this one) and it is a mod's class, never Minecraft's, Forge's or the layer's.
 * <p>
 * The target method may differ between the releases. Each call a transformer adds into its own version's classes is checked against the types
 * the method holds in the slots its arguments come from ({@code checkcast T; astore n}, a call's result, a parameter): where a slot holds another
 * type than the hook takes and {@code cross-fills.tsv} has an {@code adapt} row for the pair, the adapter converts it; where nothing can tell, or
 * the types differ without an adapter, the class stays as it was (logged). The hook's descriptor gets the fill classes the version's add-ons see
 * ({@code class} rows), so it names the same method the translated add-on declares.
 */
public final class ForeignCoremods {
    private static final Logger LOG = LoggerFactory.getLogger("Legacy Connector");
    private static final List<String> NEVER = List.of("net/minecraft/", "net/minecraftforge/", "cpw/", "com/mojang/", "java/", "javax/", "sun/", "jdk/",
            "legacyconnector", "org/kylepitcock/", "org/objectweb/", "org/spongepowered/", "scala/", "kotlin/", "com/google/", "org/apache/", "io/netty/");

    private record Adapter(String from, String to, String owner, String method) {}

    /** The fills of one coremod family: class renames and adapters. */
    private record Fills(Map<String, String> classes, List<Adapter> adapters) {}

    private final List<LegacyJar> jars;
    private final Supplier<InputStream> table;
    private final Map<LegacyVersion, Set<String>> held = new ConcurrentHashMap<>();
    private final Map<LegacyVersion, Fills> fills = new ConcurrentHashMap<>();
    private final Set<String> logged = ConcurrentHashMap.newKeySet();

    public ForeignCoremods(List<LegacyJar> jars, Supplier<InputStream> table) {
        this.jars = jars;
        this.table = table;
    }

    /**
     * The coremod API flavours other than {@code own} whose transformers may see {@code internalName} of {@code jar} (a jar of {@code own}): their
     * version has coremods, does not hold a class of that name, and its code links to a class of the jar.
     */
    public List<LegacyVersion> others(LegacyVersion own, Path jar, String internalName) {
        for (String p : NEVER) if (internalName.startsWith(p)) return List.of();
        List<LegacyVersion> out = new ArrayList<>();
        for (LegacyVersion api : List.of(LegacyVersion.V1_7_10, LegacyVersion.V1_6_4, LegacyVersion.V1_12_2)) {
            if (api == own || !hasCoremods(api)) continue;
            if (!held(api).contains(internalName) && usedBy(api, jar)) out.add(api);
        }
        return out;
    }

    private final Map<LegacyVersion, Boolean> coremodApis = new ConcurrentHashMap<>();
    private final Map<LegacyVersion, Set<String>> referenced = new ConcurrentHashMap<>();
    private final Map<String, Boolean> used = new ConcurrentHashMap<>();

    private boolean hasCoremods(LegacyVersion api) {
        return coremodApis.computeIfAbsent(api, a -> {
            for (LegacyJar j : jars) {
                if (j.coreModClass != null && !j.coreModClass.isBlank() && LegacyCoreModTransformers.supports(j.version)
                        && LegacyCoreModTransformers.apiFor(j.version) == a) return true;
            }
            return false;
        });
    }

    /** Whether the code of {@code api}'s jars names a class {@code jar} holds (it uses that mod as its own). */
    private boolean usedBy(LegacyVersion api, Path jar) {
        return used.computeIfAbsent(api.id() + "|" + jar, k -> {
            Set<String> names = referenced.computeIfAbsent(api, this::referencedBy);
            for (String c : classes(jar)) if (names.contains(c)) return true;
            return false;
        });
    }

    /** The classes the class files of {@code api}'s jars name in their constant pools. */
    private Set<String> referencedBy(LegacyVersion api) {
        Set<String> out = new HashSet<>();
        for (LegacyJar j : jars) {
            if (!LegacyCoreModTransformers.supports(j.version) || LegacyCoreModTransformers.apiFor(j.version) != api) continue;
            try (ZipFile z = new ZipFile(j.path.toFile())) {
                for (var e : java.util.Collections.list(z.entries())) {
                    if (!e.getName().endsWith(".class") || e.getName().startsWith("META-INF/")) continue;
                    try (InputStream in = z.getInputStream(e)) {
                        ClassReader r = new ClassReader(in.readAllBytes());
                        char[] buf = new char[r.getMaxStringLength()];
                        for (int i = 1; i < r.getItemCount(); i++) {
                            int at = r.getItem(i);
                            if (at > 0 && r.readByte(at - 1) == 7) out.add(r.readUTF8(at, buf)); // CONSTANT_Class
                        }
                    } catch (RuntimeException bad) {
                        // a class ASM cannot read names nothing here
                    }
                }
            } catch (IOException e) {
                LOG.debug("Legacy Connector: cannot read {}", j.path, e);
            }
        }
        return out;
    }

    /** The class names the jars of a coremod API flavour hold. */
    private Set<String> held(LegacyVersion api) {
        return held.computeIfAbsent(api, a -> {
            Set<String> out = new HashSet<>();
            for (LegacyJar j : jars) {
                if (!LegacyCoreModTransformers.supports(j.version) || LegacyCoreModTransformers.apiFor(j.version) != a) continue;
                out.addAll(classes(j.path));
            }
            return out;
        });
    }

    private Set<String> heldByOthers(LegacyVersion api) {
        Set<String> out = new HashSet<>();
        for (LegacyJar j : jars) {
            if (!LegacyCoreModTransformers.supports(j.version) || LegacyCoreModTransformers.apiFor(j.version) == api) continue;
            out.addAll(classes(j.path));
        }
        return out;
    }

    private static Set<String> classes(Path jar) {
        Set<String> out = new HashSet<>();
        try (ZipFile z = new ZipFile(jar.toFile())) {
            z.stream().map(e -> e.getName()).filter(n -> n.endsWith(".class") && !n.startsWith("META-INF/"))
                    .forEach(n -> out.add(n.substring(0, n.length() - 6)));
        } catch (IOException e) {
            LOG.debug("Legacy Connector: cannot list {}", jar, e);
        }
        return out;
    }

    /** The {@code class} and {@code adapt} rows for add-ons of {@code api}'s version whose anchor another version's jars hold. */
    private Fills fills(LegacyVersion api) {
        return fills.computeIfAbsent(api, a -> {
            Map<String, String> classes = new HashMap<>();
            List<Adapter> adapters = new ArrayList<>();
            try (InputStream in = table == null ? null : table.get()) {
                if (in == null) return new Fills(classes, adapters);
                Set<String> others = heldByOthers(a);
                boolean active = false;
                BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
                for (String l; (l = r.readLine()) != null; ) {
                    if (l.isBlank() || l.startsWith("#")) continue;
                    String[] c = l.split("\t");
                    switch (c[0]) {
                        case "api" -> active = c.length >= 3 && c[1].equals(a.id()) && others.contains(c[2]);
                        case "class" -> {
                            if (active && c.length >= 3) classes.put(c[1], c[2]);
                        }
                        case "adapt" -> {
                            if (active && c.length >= 5) adapters.add(new Adapter(c[1], c[2], c[3], c[4]));
                        }
                        default -> { }
                    }
                }
            } catch (IOException e) {
                LOG.warn("Legacy Connector: cannot read the cross-version fills", e);
            }
            return new Fills(classes, adapters);
        });
    }

    /**
     * {@code bytes} after {@code transformers} (another version's coremods, flavour {@code api}), checked; the input unchanged when they changed
     * nothing or their change cannot be checked.
     */
    public byte[] apply(LegacyVersion api, LegacyCoreModTransformers transformers, String internalName, byte[] bytes, String jarName) {
        byte[] after = transformers.apply(internalName, bytes);
        if (after == bytes || java.util.Arrays.equals(after, bytes)) return bytes;
        String why;
        byte[] checked;
        try {
            Result r = check(bytes, after, held(api), fills(api));
            checked = r.bytes;
            why = r.why;
        } catch (RuntimeException e) {
            checked = null;
            why = e.toString();
        }
        String cls = internalName.replace('/', '.');
        if (checked == null) {
            if (logged.add(cls)) LOG.warn("Legacy Connector: {} coremods changed {} of {}, but their hook does not fit this release of the class ({}): left as it was",
                    api.id(), cls, jarName, why);
            return bytes;
        }
        if (logged.add(cls)) LOG.info("Legacy Connector: {} coremods' hooks applied to {} of {} (another version's class their mods use){}", api.id(), cls,
                jarName, why == null ? "" : ": " + why);
        return checked;
    }

    record Result(byte[] bytes, String why) {}

    /**
     * Checks the calls into {@code own} (the coremods' version's classes) that {@code after} adds to {@code before}; adapts, renames to fill classes,
     * or answers null bytes with the reason.
     */
    static Result check(byte[] before, byte[] after, Set<String> own, Fills fills) {
        ClassNode was = read(before), now = read(after);
        Map<String, MethodNode> old = new HashMap<>();
        for (MethodNode m : was.methods) old.put(m.name + m.desc, m);
        List<String> adapted = new ArrayList<>();
        for (MethodNode m : now.methods) {
            Map<String, Integer> before0 = calls(old.get(m.name + m.desc), own);
            Map<String, Integer> seen = new HashMap<>();
            for (AbstractInsnNode insn : m.instructions.toArray()) {
                if (!(insn instanceof MethodInsnNode mi) || !own.contains(mi.owner)) continue;
                String key = mi.owner + "." + mi.name + mi.desc;
                int n = seen.merge(key, 1, Integer::sum);
                if (n <= before0.getOrDefault(key, 0)) continue; // the class called it before the transformers ran
                String problem = fitCall(m, mi, own, fills, adapted);
                if (problem != null) return new Result(null, m.name + ": " + problem);
                mi.desc = rename(mi.desc, fills.classes);
            }
        }
        ClassWriter w = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        now.accept(w);
        return new Result(w.toByteArray(), adapted.isEmpty() ? null : "adapted " + adapted);
    }

    private static Map<String, Integer> calls(MethodNode m, Set<String> own) {
        Map<String, Integer> out = new HashMap<>();
        if (m == null) return out;
        for (AbstractInsnNode insn : m.instructions.toArray()) {
            if (insn instanceof MethodInsnNode mi && own.contains(mi.owner)) out.merge(mi.owner + "." + mi.name + mi.desc, 1, Integer::sum);
        }
        return out;
    }

    /** Null when the added call fits (adapters inserted), else why not. */
    private static String fitCall(MethodNode m, MethodInsnNode call, Set<String> own, Fills fills, List<String> adapted) {
        Type[] params = Type.getArgumentTypes(call.desc);
        boolean receiver = call.getOpcode() != Opcodes.INVOKESTATIC;
        // the instructions that push the arguments, when each is one plain load
        List<AbstractInsnNode> loads = new ArrayList<>();
        AbstractInsnNode p = call.getPrevious();
        int wanted = params.length + (receiver ? 1 : 0);
        while (p != null && loads.size() < wanted) {
            if (p.getOpcode() >= 0) {
                if (!(p instanceof VarInsnNode v) || v.getOpcode() < Opcodes.ILOAD || v.getOpcode() > Opcodes.ALOAD) break;
                loads.add(0, p);
            }
            p = p.getPrevious();
        }
        boolean plain = loads.size() == wanted;
        for (int i = 0; i < params.length; i++) {
            Type t = params[i];
            if (t.getSort() != Type.OBJECT) continue;
            String wantedType = t.getInternalName();
            if (!needsCheck(wantedType, own, fills)) continue;
            if (!plain) return "argument " + i + " (" + wantedType + ") is not a plain load";
            VarInsnNode load = (VarInsnNode) loads.get(i + (receiver ? 1 : 0));
            String has = slotType(m, load.var, 0);
            if (has == null) return "cannot tell what slot " + load.var + " holds for argument " + i + " (" + wantedType + ")";
            if (has.equals(wantedType)) continue;
            Adapter a = null;
            for (Adapter x : fills.adapters) if (x.from.equals(has) && x.to.equals(wantedType)) a = x;
            if (a == null) return "slot " + load.var + " holds " + has + ", the hook takes " + wantedType;
            String target = fills.classes.getOrDefault(wantedType, wantedType);
            m.instructions.insert(load, new MethodInsnNode(Opcodes.INVOKESTATIC, a.owner, a.method, "(Ljava/lang/Object;)L" + target + ";", false));
            adapted.add(has + " -> " + wantedType);
        }
        return null;
    }

    /** A type that this version's class may not have: one the coremods' version holds or fills, not the JDK's. */
    private static boolean needsCheck(String type, Set<String> own, Fills fills) {
        if (type.startsWith("java/")) return false;
        return own.contains(type) || fills.classes.containsKey(type) || fills.adapters.stream().anyMatch(a -> a.to.equals(type));
    }

    /** What reference type slot {@code var} of {@code m} holds wherever it is stored: one type, or null when that cannot be told. */
    static String slotType(MethodNode m, int var, int depth) {
        if (depth > 3) return null;
        Set<String> types = new HashSet<>();
        int slot = (m.access & Opcodes.ACC_STATIC) == 0 ? 1 : 0;
        if (var == 0 && slot == 1) return null; // this: the class itself is not a hook argument we adapt
        for (Type t : Type.getArgumentTypes(m.desc)) {
            if (slot == var) {
                if (t.getSort() != Type.OBJECT) return null;
                types.add(t.getInternalName());
            }
            slot += t.getSize();
        }
        for (AbstractInsnNode insn : m.instructions.toArray()) {
            if (!(insn instanceof VarInsnNode v) || v.getOpcode() != Opcodes.ASTORE || v.var != var) continue;
            AbstractInsnNode p = v.getPrevious();
            while (p != null && p.getOpcode() < 0) p = p.getPrevious();
            if (p == null) return null;
            String t = switch (p.getOpcode()) {
                case Opcodes.CHECKCAST, Opcodes.NEW -> ((TypeInsnNode) p).desc;
                case Opcodes.INVOKEVIRTUAL, Opcodes.INVOKESTATIC, Opcodes.INVOKEINTERFACE, Opcodes.INVOKESPECIAL -> {
                    Type r = Type.getReturnType(((MethodInsnNode) p).desc);
                    yield r.getSort() == Type.OBJECT ? r.getInternalName() : null;
                }
                case Opcodes.GETFIELD, Opcodes.GETSTATIC -> {
                    Type r = Type.getType(((FieldInsnNode) p).desc);
                    yield r.getSort() == Type.OBJECT ? r.getInternalName() : null;
                }
                case Opcodes.ALOAD -> slotType(m, ((VarInsnNode) p).var, depth + 1);
                case Opcodes.ACONST_NULL -> "";
                default -> null;
            };
            if (t == null) return null;
            if (!t.isEmpty()) types.add(t);
        }
        return types.size() == 1 ? types.iterator().next() : null;
    }

    private static String rename(String desc, Map<String, String> classes) {
        for (var e : classes.entrySet()) desc = desc.replace("L" + e.getKey() + ";", "L" + e.getValue() + ";");
        return desc;
    }

    private static ClassNode read(byte[] bytes) {
        ClassNode n = new ClassNode();
        new ClassReader(bytes).accept(n, 0);
        return n;
    }

    /** For tests: a check with explicit fills. */
    static Result check(byte[] before, byte[] after, Set<String> own, Map<String, String> classes, List<String[]> adapters) {
        List<Adapter> list = new ArrayList<>();
        for (String[] a : adapters) list.add(new Adapter(a[0], a[1], a[2], a[3]));
        return check(before, after, own, new Fills(classes, list));
    }
}
