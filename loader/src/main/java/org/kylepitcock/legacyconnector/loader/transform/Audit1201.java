package org.kylepitcock.legacyconnector.loader.transform;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import org.kylepitcock.legacyconnector.loader.audit.AuditAllowlist;
import org.kylepitcock.legacyconnector.loader.audit.TranslationAudit;
import org.kylepitcock.legacyconnector.loader.mapping.SrgMojangTable;
import org.kylepitcock.legacyconnector.loader.shim.ShimLiveness;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * The translation-time audit of the 1.20.1 lane (docs/wiki/Diagnostics.md, "The 1.20.1 lane"): what the layer leaves of a Forge 1.20.1 jar that cannot work,
 * read from the original jar (SRG names tell which methods override Minecraft's) and the translated one (soft links, mixin notes, handlers, facade calls).
 * Bytecode and tables only; nothing runs. Kinds: {@code override-removed-method}, {@code soft-link-hot}, {@code soft-link}, {@code mixin-dropped},
 * {@code mixin-neutralised}, {@code event-never-posted}, {@code facade-stub}, {@code reflection-unresolved}, {@code data-not-converted}.
 */
public final class Audit1201 {
    private static final Pattern SRG_METHOD = Pattern.compile("m_\\d+_");
    private static final Pattern SRG_NAME = Pattern.compile("[mf]_\\d+_");
    private static final Pattern DESC_CLASS = Pattern.compile("L([^;]+);");
    private static final String SUBSCRIBE = "Lnet/neoforged/bus/api/SubscribeEvent;";
    private static final String FACADE = "legacyconnector/v1_20_1/";
    private static final Set<String> HOT_SUPERS = Set.of("net/minecraft/world/entity/Entity", "net/minecraft/world/level/block/entity/BlockEntity",
            "net/minecraft/client/gui/screens/Screen", "net/minecraft/client/renderer/blockentity/BlockEntityRenderer",
            "net/minecraft/client/renderer/entity/EntityRenderer", "net/minecraft/world/inventory/AbstractContainerMenu",
            "net/minecraft/client/gui/components/AbstractWidget");
    private static final Pattern HOT_METHOD = Pattern.compile("tick|serverTick|clientTick|aiStep|baseTick|animateTick|mobTick|customServerAiStep|render.*|.*Tick|"
            + "<init>|use|interact.*|mobInteract|hurt|die|setupAnim|getRenderer|createRenderer.*");
    private static final Pattern FOLDER = Pattern.compile("data/[^/]+/(recipes|loot_tables|advancements|functions|structures|tags/(?:items|blocks|fluids|entity_types|game_events|biomes))/.+");
    private static final Pattern TYPE_VALUE = Pattern.compile("\"(?:type|condition)\"\\s*:\\s*\"((?:forge|minecraftforge):[a-z0-9_/]+)\"");

    private Audit1201() {}

    /** {@code original}: the jar as shipped (SRG member names); {@code translated}: what the layer wrote. Either may be absent (null): the kinds that need it are skipped. */
    public static TranslationAudit.Result run(Path original, Path translated, ShimLiveness live, AuditAllowlist allow) throws IOException {
        return run(original, translated, live, allow, ForwardStage.sourceVersion());
    }

    /** The audit of a jar of {@code source} (1.19.2 jars: names and tables of their whole stage chain, as {@link Forge1201Transformer} read them). */
    public static TranslationAudit.Result run(Path original, Path translated, ShimLiveness live, AuditAllowlist allow, String source) throws IOException {
        TranslationAudit.Result r = new TranslationAudit.Result();
        Mc1201Tables t = Mc1201Tables.forSource(source);
        if (translated != null) scanTranslated(translated, live, r);
        if (original != null) scanOriginal(original, t, SrgMojangTable.loadChain(source), r);
        if (allow != null) allow.apply(r);
        return r;
    }

    /** The stage chain the translator reads a jar with ({@link Forge1201Transformer#sourceOf}). */
    public static String sourceOf(org.kylepitcock.legacyconnector.loader.LegacyJar jar) {
        return Forge1201Transformer.sourceOf(jar);
    }

    // ---------------------------------------------------------------- original jar

    private static String renameDesc(String desc, Map<String, String> classes) {
        Matcher m = DESC_CLASS.matcher(desc);
        StringBuilder b = new StringBuilder();
        while (m.find()) m.appendReplacement(b, Matcher.quoteReplacement("L" + classes.getOrDefault(m.group(1), m.group(1)) + ";"));
        m.appendTail(b);
        return b.toString();
    }

    private static void scanOriginal(Path jar, Mc1201Tables t, Map<String, String> srg, TranslationAudit.Result r) throws IOException {
        Map<String, ClassNode> own = new HashMap<>();
        try (ZipFile zip = new ZipFile(jar.toFile())) {
            for (var en = zip.entries(); en.hasMoreElements();) {
                ZipEntry e = en.nextElement();
                if (!e.getName().endsWith(".class") || e.getName().startsWith("META-INF/")) continue;
                byte[] b;
                try (InputStream in = zip.getInputStream(e)) {
                    b = in.readAllBytes();
                }
                try {
                    ClassNode n = new ClassNode();
                    new ClassReader(b).accept(n, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
                    own.put(n.name, n);
                } catch (RuntimeException ignored) {
                    // a class ASM cannot read: not audited
                }
            }
        }
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        Map<String, Set<String>> ancestorCache = new HashMap<>();
        for (ClassNode c : own.values()) {
            r.classes++;
            if ((c.access & Opcodes.ACC_INTERFACE) != 0 && c.methods.isEmpty()) continue;
            if (isMixin(c)) continue;   // a mixin's m_ methods are @Shadow / @Overwrite / handler declarations, not overrides
            for (MethodNode m : c.methods) {
                if ((m.access & (Opcodes.ACC_STATIC | Opcodes.ACC_PRIVATE | Opcodes.ACC_SYNTHETIC | Opcodes.ACC_BRIDGE)) != 0) continue;
                if (!SRG_METHOD.matcher(m.name).matches()) continue;
                String moj = srg.get(m.name);
                if (moj == null) continue;
                checkOverride(c, m, moj, own, h, t, ancestorCache, r);
            }
            for (MethodNode m : c.methods) {
                if (m.instructions == null) continue;
                for (AbstractInsnNode in = m.instructions.getFirst(); in != null; in = in.getNext()) {
                    if (in instanceof LdcInsnNode l && l.cst instanceof String s && SRG_NAME.matcher(s).matches()) reflect(s, c.name + "." + m.name, srg, t, r);
                }
            }
        }
    }

    private static boolean isMixin(ClassNode c) {
        for (List<AnnotationNode> l : List.of(c.visibleAnnotations == null ? List.<AnnotationNode>of() : c.visibleAnnotations,
                c.invisibleAnnotations == null ? List.<AnnotationNode>of() : c.invisibleAnnotations)) {
            for (AnnotationNode a : l) if (a.desc.equals("Lorg/spongepowered/asm/mixin/Mixin;")) return true;
        }
        return false;
    }

    private static void reflect(String s, String site, Map<String, String> srg, Mc1201Tables t, TranslationAudit.Result r) {
        String moj = srg.get(s);
        if (moj == null) {
            r.add(TranslationAudit.REFLECT_UNRESOLVED, s + "  [no 1.20.1 mapping for this SRG name]", site);
            return;
        }
        boolean method = s.charAt(0) == 'm';
        Set<String> names = McMembers1201.allNames()[method ? 0 : 1];
        if (names.contains(moj)) return;
        for (var e : t.members.entrySet()) {   // renamed in 1.21.1: the new name exists
            String key = e.getKey();
            int dot = key.lastIndexOf('.', key.indexOf('(') < 0 ? key.length() : key.indexOf('('));
            String from = key.substring(dot + 1).replaceAll("[(:*].*$", "");
            if (from.equals(moj) && names.contains(e.getValue())) return;
        }
        r.add(TranslationAudit.REFLECT_UNRESOLVED, moj + (method ? "()" : "") + "  [" + s + "; no 1.21.1 member of that name]", site);
    }

    /** Minecraft ancestors of a class (original names), nearest first, and whether the chain leaves Minecraft and the jar (another mod's class). */
    private record Chain(List<String> mc, boolean unknown) {}

    private static Chain chain(String start, Map<String, ClassNode> own, Mc1201Hierarchy h, Map<String, String> classes) {
        List<String> out = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        boolean[] unknown = {false};
        Deque<String> queue = new ArrayDeque<>();
        queue.add(start);
        while (!queue.isEmpty()) {
            String n = queue.poll();
            if (n == null || !seen.add(n)) continue;
            ClassNode c = own.get(n);
            if (c != null) {
                if (c.superName != null) queue.add(c.superName);
                if (c.interfaces != null) queue.addAll(c.interfaces);
                continue;
            }
            String renamed = classes.getOrDefault(n, n);
            if (h.isMinecraft(renamed)) {
                out.add(n);
                queue.addAll(h.supers(renamed).stream().toList());
            } else if (!n.startsWith("java/")) {
                unknown[0] = true;
            }
        }
        return new Chain(out, unknown[0]);
    }

    private static void checkOverride(ClassNode c, MethodNode m, String moj, Map<String, ClassNode> own, Mc1201Hierarchy h, Mc1201Tables t,
            Map<String, Set<String>> cache, TranslationAudit.Result r) {
        Chain ch = chain(c.name, own, h, t.classes);
        if (ch.mc().isEmpty()) return;
        String newDesc = renameDesc(m.desc, t.classes);
        String sameNameOtherDesc = null;
        for (String a : ch.mc()) {
            String renamed = t.classes.getOrDefault(a, a);
            for (String ancestor : List.of(renamed)) {
                McMembers1201.Members mem = McMembers1201.get(ancestor);
                if (mem == null) continue;
                String name = t.renamedMember(a, moj, m.desc);
                if (mem.methods().contains(name + newDesc)) return;
                for (String d : mem.methods()) if (d.startsWith(name + "(") && sameNameOtherDesc == null) sameNameOtherDesc = ancestor + "." + d;
            }
            for (String[] row : t.overrides) if (row[0].equals(a) && row[1].equals(moj) && (row[2].equals(m.desc) || row[2].equals(newDesc))) return;
            for (Mc1201Tables.Bridge b : t.bridges) if (b.owner().equals(a) && b.oldName().equals(moj) && (b.oldDesc().equals(m.desc) || b.oldDesc().equals(newDesc))) return;
        }
        if (ch.unknown() && sameNameOtherDesc == null) return;   // a class of another mod may declare it (its own jar's audit sees that)
        // the owner the member is filed under: the farthest Minecraft ancestor that still declares the name in 1.21.1 (so Item and TieredItem are one row), else the nearest one
        String owner = ch.mc().get(0);
        for (String a : ch.mc()) {
            McMembers1201.Members mem = McMembers1201.get(t.classes.getOrDefault(a, a));
            if (mem != null && mem.methods().stream().anyMatch(d -> d.startsWith(t.renamedMember(a, moj, m.desc) + "("))) owner = a;
        }
        r.add(TranslationAudit.OVERRIDE_REMOVED, owner + "." + moj + m.desc,
                c.name + " extends " + ch.mc().get(0).substring(ch.mc().get(0).lastIndexOf('/') + 1)
                        + (sameNameOtherDesc != null ? " (1.21.1 has " + sameNameOtherDesc.substring(sameNameOtherDesc.lastIndexOf('/', sameNameOtherDesc.indexOf('.')) + 1) + ")" : ""));
    }

    // ---------------------------------------------------------------- translated jar

    private static void scanTranslated(Path jar, ShimLiveness live, TranslationAudit.Result r) throws IOException {
        Map<String, ClassNode> nodes = new HashMap<>();
        Map<String, Integer> data = new HashMap<>();
        String mixinText = null;
        try (ZipFile zip = new ZipFile(jar.toFile())) {
            for (var en = zip.entries(); en.hasMoreElements();) {
                ZipEntry e = en.nextElement();
                String name = e.getName();
                if (e.isDirectory()) continue;
                if (name.endsWith(".class") && !name.startsWith("META-INF/")) {
                    try (InputStream in = zip.getInputStream(e)) {
                        ClassNode n = new ClassNode();
                        new ClassReader(in.readAllBytes()).accept(n, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
                        nodes.put(n.name, n);
                    } catch (RuntimeException ignored) {
                        // unreadable class
                    }
                } else if (name.equals("META-INF/legacyconnector/mixin-dropped.txt")) {
                    try (InputStream in = zip.getInputStream(e)) {
                        mixinText = new String(in.readAllBytes(), StandardCharsets.UTF_8);
                    }
                } else if (name.startsWith("data/")) {
                    Matcher fm = FOLDER.matcher(name);
                    if (fm.matches() && !fm.group(1).startsWith("structures")) {
                        String folder = fm.group(1);
                        if (folder.equals("recipes") || folder.equals("loot_tables") || folder.equals("advancements") || folder.equals("functions")
                                || folder.startsWith("tags/")) data.merge("legacy folder data/*/" + folder + " (1.21.1: singular)", 1, Integer::sum);
                    }
                    if (name.endsWith(".json") && e.getSize() < 1_000_000) {
                        try (InputStream in = zip.getInputStream(e)) {
                            Matcher tm = TYPE_VALUE.matcher(new String(in.readAllBytes(), StandardCharsets.UTF_8));
                            while (tm.find()) data.merge("type " + tm.group(1), 1, Integer::sum);
                        }
                    }
                }
            }
        }
        r.classes += nodes.size();
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        for (ClassNode n : nodes.values()) h.add(n);
        Set<String> facades = new HashSet<>();
        if (live != null) for (String k : live.methodTier.keySet()) if (k.startsWith(FACADE)) facades.add(k.substring(0, k.indexOf('.')));
        for (ClassNode c : nodes.values()) {
            boolean hotClass = false;
            for (String s : HOT_SUPERS) if (h.isSubclassOf(c.name, s)) hotClass = true;
            for (MethodNode m : c.methods) {
                String site = c.name + "." + m.name;
                if (m.visibleAnnotations != null || m.invisibleAnnotations != null) subscriber(c, m, nodes, live, facades, r);
                if (m.instructions == null) continue;
                boolean listens = false;
                List<Type> classConstants = new ArrayList<>();
                String lastString = null;
                for (AbstractInsnNode in = m.instructions.getFirst(); in != null; in = in.getNext()) {
                    if (in instanceof LdcInsnNode l) {
                        if (l.cst instanceof String s) lastString = s;
                        else if (l.cst instanceof Type ty && ty.getSort() == Type.OBJECT) classConstants.add(ty);
                        continue;
                    }
                    if (!(in instanceof MethodInsnNode call)) continue;
                    if (call.getOpcode() == Opcodes.INVOKESTATIC && call.owner.equals(SoftLink1201.RUNTIME) && call.desc.equals("(Ljava/lang/String;)V")
                            && lastString != null) {
                        String kind = call.name;
                        String symbol = lastString.contains(" @ ") ? lastString.substring(0, lastString.indexOf(" @ ")) : lastString;
                        String treat = switch (kind) {
                            case "fail" -> "throws";
                            case "note" -> "ignored";
                            case "noop" -> "no-op";
                            case "defaulted" -> "default";
                            default -> null;
                        };
                        if (treat != null) {
                            boolean hot = kind.equals("fail") && hotClass && HOT_METHOD.matcher(m.name).matches();
                            int dot = symbol.indexOf('.');
                            boolean own = dot > 0 && nodes.containsKey(symbol.substring(0, dot));   // an accessor / duck interface a mixin was to implement
                            r.add(hot ? TranslationAudit.SOFT_HOT : TranslationAudit.SOFT_LINK, symbol + "  [" + treat + (own ? "; the mod's own class" : "") + "]", site);
                        }
                    } else if (call.owner.startsWith(FACADE) && !call.owner.equals(SoftLink1201.RUNTIME) && live != null) {
                        String key = call.owner + "." + call.name + call.desc;
                        String stub = live.stub(key);
                        if (stub != null) r.add(TranslationAudit.FACADE_STUB, TranslationAudit.display(key) + "  [" + TranslationAudit.stubName(stub) + "]", site);
                    }
                    if (call.name.equals("addListener") || call.name.equals("addGenericListener")) listens = true;
                }
                if (listens) for (Type ty : classConstants) {
                    String n = ty.getInternalName();
                    if (n.endsWith("Event") || n.contains("Event$")) eventClass(n, site + " (addListener)", nodes, live, facades, r);
                }
            }
        }
        if (mixinText != null) mixin(mixinText, r);
        for (var e : data.entrySet()) r.add(TranslationAudit.DATA_NOT_CONVERTED, e.getKey(), e.getValue() + " file(s)");
    }

    private static void subscriber(ClassNode c, MethodNode m, Map<String, ClassNode> nodes, ShimLiveness live, Set<String> facades, TranslationAudit.Result r) {
        boolean sub = false;
        for (List<AnnotationNode> l : List.of(m.visibleAnnotations == null ? List.<AnnotationNode>of() : m.visibleAnnotations,
                m.invisibleAnnotations == null ? List.<AnnotationNode>of() : m.invisibleAnnotations)) {
            for (AnnotationNode a : l) if (a.desc.equals(SUBSCRIBE)) sub = true;
        }
        if (!sub) return;
        Type[] args = Type.getArgumentTypes(m.desc);
        if (args.length == 1 && args[0].getSort() == Type.OBJECT) eventClass(args[0].getInternalName(), c.name + "." + m.name, nodes, live, facades, r);
    }

    private static void eventClass(String type, String site, Map<String, ClassNode> nodes, ShimLiveness live, Set<String> facades, TranslationAudit.Result r) {
        if (nodes.containsKey(type) || McMembers1201.hasClass(type) || type.startsWith("java/")) return;
        if (type.startsWith(FACADE)) {
            if (live == null || live.built.isEmpty()) return;
            if (live.built.contains(type) || live.built.stream().anyMatch(b -> b.startsWith(type + "$"))) return;
            if (!facades.contains(type)) {
                r.add(TranslationAudit.EVENT_NEVER, type + "  [facade class has no methods in the index]", site);
                return;
            }
            r.add(TranslationAudit.EVENT_NEVER, type + "  [facade event nothing constructs]", site);
            return;
        }
        // the index holds Minecraft and NeoForge's own classes, not FML's or the event bus's: only those prefixes can be called absent
        if (type.startsWith("net/minecraft") || type.startsWith("net/neoforged/neoforge/") || type.startsWith("com/mojang")) {
            r.add(TranslationAudit.EVENT_NEVER, type + "  [no such class in 1.21.1]", site);
        }
    }

    private static void mixin(String text, TranslationAudit.Result r) {
        String[] lines = text.split("\n");
        for (int i = 1; i < lines.length; i++) {
            String l = lines[i].strip();
            if (l.isEmpty()) continue;
            if (l.startsWith("neutralised ")) {
                String note = l.substring("neutralised ".length());
                int at = note.indexOf(": ");
                r.add(TranslationAudit.MIXIN_NEUTRALISED, at < 0 ? note : note.substring(0, at), at < 0 ? "" : note.substring(at + 2));
            } else if (l.startsWith("method ") || l.startsWith("at ")) {
                String[] p = l.split(" ", 3);
                r.add(TranslationAudit.MIXIN_DROPPED, p.length > 1 ? p[1] : l, p.length > 2 ? p[2] : "");
            } else if (l.startsWith("class ")) {
                int paren = l.indexOf(" (");
                r.add(TranslationAudit.MIXIN_DROPPED, "class " + (paren < 0 ? l.substring(6) : l.substring(6, paren)), paren < 0 ? "" : l.substring(paren + 2).replaceAll("\\)$", ""));
            } else if (l.startsWith("Mixin ")) {
                int d = l.indexOf(" dropped: ");
                if (d > 0) r.add(TranslationAudit.MIXIN_DROPPED, "class " + l.substring(6, d), l.substring(d + 10));
            }
        }
    }
}
