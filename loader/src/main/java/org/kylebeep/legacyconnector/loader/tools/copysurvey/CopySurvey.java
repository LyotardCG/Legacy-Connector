package org.kylebeep.legacyconnector.loader.tools.copysurvey;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import org.kylebeep.legacyconnector.loader.LegacyVersion;
import org.kylebeep.legacyconnector.loader.mapping.McpMappings;
import org.kylebeep.legacyconnector.loader.shim.ShimIndex;
import org.kylebeep.legacyconnector.loader.shim.ShimLiveness;
import org.kylebeep.legacyconnector.loader.transform.CoremodHookScan;
import org.kylebeep.legacyconnector.loader.transform.ForgeBinPatches;
import org.kylebeep.legacyconnector.loader.transform.Hierarchy;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.Handle;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.commons.ClassRemapper;
import org.objectweb.asm.commons.Remapper;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.util.Printer;
import org.objectweb.asm.util.Textifier;
import org.objectweb.asm.util.TraceMethodVisitor;

/**
 * Offline measurement: how many of the empty stubs the layer generates could be filled with the old game's own code, taken from the player's jar
 * ({@link CopyRules}). Copies nothing and changes nothing in the game; the output holds names and counts only.
 *
 * <pre>CopySurvey &lt;shim-index.txt&gt; &lt;Minecraft version&gt; &lt;client.jar&gt; &lt;forge universal jar, or -&gt; &lt;runtime classes&gt; &lt;members.txt&gt; &lt;out.tsv&gt; [limit]</pre>
 * {@code members.txt} has one stubbed member per line, as in the check's JSON; a leading {@code ~} marks one that mods only reach through {@code super}.
 * {@code tools/compat/copy_survey.py} makes that list and the report.
 */
public final class CopySurvey {
    private CopySurvey() {}

    public static void main(String[] args) throws Exception {
        if (args.length < 7) {
            System.err.println("usage: CopySurvey <shim-index.txt> <mc> <client.jar> <forge-universal.jar|-> <runtime classes dir> <members.txt> <out.tsv> [limit]");
            System.exit(2);
        }
        LegacyVersion version = LegacyVersion.fromMinecraftVersion(args[1]);
        Path indexFile = Path.of(args[0]);
        ShimIndex shim;
        try (InputStream in = Files.newInputStream(indexFile)) {
            shim = ShimIndex.read(in);
        }
        ShimLiveness liveness;
        try (InputStream in = Files.newInputStream(indexFile.resolveSibling("shim-liveness.txt"))) {
            liveness = ShimLiveness.read(in);
        }
        Path client = Path.of(args[2]);
        // the Pack200 unpacker of Commons Compress closes System.out when it is done
        java.io.PrintStream console = System.out;
        System.setOut(new java.io.PrintStream(java.io.OutputStream.nullOutputStream()));
        ForgeBinPatches forge = ForgeBinPatches.read(args[3].equals("-") ? null : Path.of(args[3]), null);
        System.setOut(console);
        ClassLoader libraries = CopySurvey.class.getClassLoader();
        Hierarchy names = new Hierarchy(shim, libraries, Map.of(), version);
        List<ClassNode> patched = read(client, version, forge, names);
        Map<String, String> plain = new HashMap<>();
        if (!forge.isEmpty()) {
            for (ClassNode c : read(client, version, ForgeBinPatches.read(null, null), names)) {
                plain.put(c.name, "");
                for (MethodNode m : c.methods) plain.put(c.name + "." + m.name + m.desc, text(m));
            }
            // a class Forge added to Minecraft's packages is Forge's, not Minecraft's
            // (one without a package is a class only the server jar has, which the names do not know: it stays, its overrides count)
            patched.removeIf(c -> !plain.containsKey(c.name) && c.name.contains("/"));
        }
        Map<String, String> now = new HashMap<>();
        for (ClassNode c : patched) for (MethodNode m : c.methods) now.put(c.name + "." + m.name + m.desc, text(m));
        OldGame old = new OldGame(patched);
        System.out.println("Minecraft " + args[1] + ": " + old.size() + " classes, " + (forge.isEmpty() ? "without Forge's patches" : "as Forge patched them"));
        CopyRules rules = new CopyRules(old, version, shim, libraries, liveness, args.length > 7 ? Integer.parseInt(args[7]) : 40);
        List<Set<String>> resolvers = resolvers(Path.of(args[4]), version);
        StringBuilder out = new StringBuilder("member\toutcome\treason\tdetail\tmethods\tinstructions\tforge\tclosure\tneeds\n");
        Map<String, Integer> totals = new TreeMap<>();
        List<String> lines = Files.readAllLines(Path.of(args[5]), StandardCharsets.UTF_8).stream().filter(l -> !l.isBlank()).toList();
        rules.used(lines.stream().map(l -> slashes(l.startsWith("~") ? l.substring(1) : l)).toList());
        for (String line : lines) {
            boolean superOnly = line.startsWith("~");
            String shown = superOnly ? line.substring(1) : line;
            String member = slashes(shown);
            CopyRules.Verdict v = rules.judge(member, superOnly, answered(member, version, rules, old, resolvers));
            String needs = v.outcome() == CopyRules.Outcome.REFUSED ? needs(rules, member, superOnly, v.reason()) : "";
            boolean needsForge = false;
            for (String k : v.closure()) if (now.containsKey(k) && !plain.isEmpty() && !now.get(k).equals(plain.get(k))) needsForge = true;
            out.append(shown).append('\t').append(v.outcome()).append('\t').append(v.reason() == null ? "" : v.reason()).append('\t').append(v.detail()).append('\t')
                    .append(v.methods()).append('\t').append(v.instructions()).append('\t').append(needsForge ? "forge" : "").append('\t')
                    .append(rules.legacy(String.join(" ", v.outcome() == CopyRules.Outcome.COPYABLE ? v.closure() : Set.of()))).append('\t').append(needs).append('\n');
            totals.merge(v.outcome() + (v.reason() == null ? "" : " " + v.reason()), 1, Integer::sum);
        }
        Files.writeString(Path.of(args[6]), out, StandardCharsets.UTF_8);
        totals.forEach((k, n) -> System.out.println("  " + n + " " + k));
    }

    /** The rules that would have to go, in the order they are met, until the member is copyable; ends with STUB or TOO_LARGE when no rule of ours is the limit. */
    private static String needs(CopyRules rules, String member, boolean superOnly, CopyRules.Reason first) {
        Set<CopyRules.Reason> off = new java.util.LinkedHashSet<>();
        CopyRules.Reason next = first;
        while (next != null && next != CopyRules.Reason.STUB && next != CopyRules.Reason.TOO_LARGE && off.add(next)) {
            rules.relax(off);
            next = rules.judge(member, superOnly, false).reason();
        }
        rules.relax(Set.of());
        StringBuilder out = new StringBuilder();
        for (CopyRules.Reason r : off) out.append(out.isEmpty() ? "" : "+").append(r);
        if (next != null) out.append(out.isEmpty() ? "" : "+").append(next);
        return out.toString();
    }

    /** The link report prints names with dots; only the member's own dot stays one. */
    static String slashes(String member) {
        int end = member.indexOf('(');
        int colon = member.indexOf(':');
        if (end < 0 || colon >= 0 && colon < end) end = colon;
        int dot = member.lastIndexOf('.', end);
        return member.substring(0, dot).replace('.', '/') + "." + member.substring(dot + 1).replace('.', '/');
    }

    /** The old classes in the names mod code has after translation. */
    static List<ClassNode> read(Path client, LegacyVersion version, ForgeBinPatches forge, Hierarchy names) throws IOException {
        CoremodHookScan.OldClasses old = CoremodHookScan.oldClasses(client, version.id(), forge);
        McpMappings mcp = McpMappings.forVersion(version);
        Remapper remapper = new Remapper() {
            @Override
            public String map(String name) {
                return names.relocate(old.srg().map(name));
            }

            @Override
            public String mapFieldName(String owner, String name, String desc) {
                return mcp.field(old.srg().mapFieldName(owner, name, desc));
            }

            @Override
            public String mapMethodName(String owner, String name, String desc) {
                return mcp.method(old.srg().mapMethodName(owner, name, desc));
            }
        };
        List<ClassNode> out = new ArrayList<>();
        for (byte[] bytes : old.classes().values()) {
            ClassNode node = new ClassNode();
            new ClassReader(bytes).accept(new ClassRemapper(node, remapper), ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
            out.add(node);
        }
        return out;
    }

    private static String text(MethodNode m) {
        Printer printer = new Textifier();
        TraceMethodVisitor trace = new TraceMethodVisitor(printer);
        StringBuilder sb = new StringBuilder();
        for (AbstractInsnNode i : m.instructions) i.accept(trace);
        for (Object o : printer.getText()) sb.append(o);
        return sb.toString();
    }

    // ------------------------------------------------------------------ what the runtime answers

    /** The string constants of every runtime class that registers a {@code Synth} method resolver, one set per class. */
    private static List<Set<String>> resolvers(Path runtime, LegacyVersion version) throws IOException {
        String other = version == LegacyVersion.V1_12_2 ? "v1_7_10" : "v1_12_2";
        List<Set<String>> out = new ArrayList<>();
        List<Path> files;
        try (var walk = Files.walk(runtime.resolve("org/kylebeep/legacyconnector"))) {
            files = walk.filter(p -> p.toString().endsWith(".class") && !p.toString().contains(other)).toList();
        }
        for (Path p : files) {
            Set<String> strings = new HashSet<>();
            boolean[] registers = {false};
            new ClassReader(Files.readAllBytes(p)).accept(new ClassVisitor(Opcodes.ASM9) {
                @Override
                public MethodVisitor visitMethod(int access, String name, String desc, String signature, String[] exceptions) {
                    return new MethodVisitor(Opcodes.ASM9) {
                        @Override
                        public void visitLdcInsn(Object value) {
                            if (value instanceof String s) strings.add(s);
                        }

                        @Override
                        public void visitInvokeDynamicInsn(String n, String d, Handle bsm, Object... args) {
                            for (Object a : args) if (a instanceof String s) strings.add(s.replace("\u0001", ""));
                        }

                        @Override
                        public void visitMethodInsn(int op, String owner, String n, String d, boolean itf) {
                            if (owner.endsWith("/core/synth/Synth") && (n.equals("addStaticMethod") || n.equals("addInstanceMethod"))) registers[0] = true;
                        }
                    };
                }
            }, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
            if (registers[0]) out.add(strings);
        }
        return out;
    }

    private static boolean answered(String member, LegacyVersion version, CopyRules rules, OldGame old, List<Set<String>> resolvers) {
        String owner = member.substring(0, member.indexOf('.'));
        String legacy = rules.legacy(owner).replace('/', '.');
        String rest = member.substring(member.indexOf('.') + 1);
        int paren = rest.indexOf('(');
        if (paren < 0) {
            // Vanilla1122.resolveStatic: registry holders, enum constants and the state properties of vanilla blocks
            if (version != LegacyVersion.V1_12_2 || owner.startsWith(version.synthPrefix())) return false;
            String desc = rest.substring(rest.indexOf(':') + 1);
            if (legacy.startsWith("net.minecraft.init.")) return true;
            if (!desc.startsWith("L")) return false;
            ClassNode type = old.get(desc.substring(1, desc.length() - 1));
            if (type != null && "java/lang/Enum".equals(type.superName)) return true;
            return legacy.startsWith("net.minecraft.block.") && (desc.endsWith("/PropertyInteger;") || desc.endsWith("/PropertyBool;") || desc.endsWith("/PropertyDirection;"));
        }
        String name = rest.substring(0, paren);
        for (Set<String> strings : resolvers) {
            if (strings.contains(legacy + "." + name)) return true;
            // keys put together from a class name and a member name
            boolean cls = strings.contains(legacy) || strings.contains(legacy + ".") || strings.contains(legacy.replace('.', '/'));
            if (cls && (strings.contains(name) || strings.contains("." + name))) return true;
        }
        return false;
    }
}
