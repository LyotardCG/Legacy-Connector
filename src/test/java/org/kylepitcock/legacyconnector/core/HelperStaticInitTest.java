package org.kylepitcock.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;

/**
 * The helper classes the forward tables name (the classes a translated mod calls instead of a removed Minecraft member) must not touch a Minecraft
 * class in their static initialiser. Mods call such helpers very early (a config read while mixins are still being prepared), and a Minecraft class
 * loaded then cannot be mixed into any more: ModernFix aborts the launch ({@code MixinTargetAlreadyLoaded}; Supplementaries reached
 * {@code Misc1182}, whose static map of directions loaded {@code Direction} and with it {@code ExtraCodecs}). Build such values on first use (a
 * holder class, or a lazily filled field). Checked: the initialiser's own field reads and writes, calls, type checks, {@code new} and class
 * constants naming a {@code net/minecraft} class, and {@code new} of a layer class whose super types are Minecraft classes.
 * <p>Not counted: the classes in {@link #ALWAYS_EARLY} (the loader loads them before any mod or mixin configuration), and a helper that extends or
 * implements a Minecraft class, directly or through layer classes (loading it loads that class whatever its initialiser does; it is reached where
 * the original class was).
 */
class HelperStaticInitTest {
    private static final Pattern LAYER_CLASS = Pattern.compile("org/kylepitcock/legacyconnector/[A-Za-z0-9_/$]+");
    private static final String HELPER_PACKAGE = "org/kylepitcock/legacyconnector/v1_20_1/migrate/";
    /** Loaded by NeoForge and the loader before any mod's code or mixin configuration runs, so an initialiser that reads them changes nothing. */
    private static final Set<String> ALWAYS_EARLY = Set.of("net/minecraft/resources/ResourceLocation", "net/minecraft/resources/ResourceKey",
            "net/minecraft/core/registries/Registries");
    private static final Pattern SHORT_HELPER = Pattern.compile("(?<![A-Za-z0-9_/$.])([A-Z][A-Za-z0-9_$]*)(?=[.\\t@]|$)");

    /** Helpers whose initialiser touched a Minecraft class when this check came in: may only shrink (fix one, delete its line). */
    private static Set<String> known() throws IOException {
        try (InputStream in = HelperStaticInitTest.class.getResourceAsStream("/legacyconnector/helper-clinit-baseline.txt")) {
            Set<String> out = new TreeSet<>();
            for (String l : new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8).split("\\R")) {
                l = l.strip();
                if (!l.isEmpty() && !l.startsWith("#")) out.add(l);
            }
            return out;
        }
    }

    @Test
    void helperStaticInitialisersLoadNoMinecraftClass() throws IOException {
        Set<String> helpers = new TreeSet<>();
        try (Stream<Path> files = Files.walk(Path.of("loader/src/main/resources/legacyconnector/forward"))) {
            for (Path p : (Iterable<Path>) files.filter(f -> f.toString().endsWith(".tsv"))::iterator) {
                for (String line : Files.readAllLines(p)) {
                    if (line.startsWith("#")) continue;
                    String[] f = line.split("\t", -1);
                    // the owner column (field 0) is the legacy or host class itself, not a helper
                    for (int i = 1; i < f.length; i++) {
                        Matcher m = LAYER_CLASS.matcher(f[i]);
                        while (m.find()) helpers.add(m.group());
                        Matcher s = SHORT_HELPER.matcher(f[i]);
                        while (s.find()) helpers.add(HELPER_PACKAGE + s.group(1));
                    }
                }
            }
        }
        TreeMap<String, String> bad = new TreeMap<>();
        int scanned = 0;
        for (String h : helpers) {
            ClassNode node = read(h);
            if (node == null) continue;
            scanned++;
            if (minecraftAncestor(node, 0) != null) continue;
            String hit = firstMinecraftTouch(node);
            if (hit != null) bad.put(h, hit);
        }
        assertTrue(scanned > 200, "too few helper classes found (" + scanned + "): is the class path the main output?");
        Set<String> KNOWN = known();
        List<String> fresh = new ArrayList<>();
        bad.forEach((k, v) -> { if (!KNOWN.contains(k)) fresh.add(k + ": " + v); });
        List<String> fixed = new ArrayList<>();
        for (String k : KNOWN) if (!bad.containsKey(k)) fixed.add(k);
        assertTrue(fresh.isEmpty(), fresh.size() + " helper class(es) touch a Minecraft class in their static initialiser (build it on first use):\n"
                + String.join("\n", fresh));
        assertTrue(fixed.isEmpty(), "no longer touching a Minecraft class at class init, delete from helper-clinit-baseline.txt: " + fixed);
    }

    private static ClassNode read(String internalName) throws IOException {
        try (InputStream in = HelperStaticInitTest.class.getClassLoader().getResourceAsStream(internalName + ".class")) {
            if (in == null) return null;
            ClassNode node = new ClassNode();
            new ClassReader(in).accept(node, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
            return node;
        }
    }

    private static String firstMinecraftTouch(ClassNode node) throws IOException {
        for (MethodNode m : node.methods) {
            if (!m.name.equals("<clinit>")) continue;
            for (AbstractInsnNode in = m.instructions.getFirst(); in != null; in = in.getNext()) {
                String owner = null;
                if (in instanceof FieldInsnNode f) owner = f.owner;
                else if (in instanceof MethodInsnNode c) owner = c.owner;
                else if (in instanceof TypeInsnNode t) {
                    owner = t.desc;
                    if (t.getOpcode() == org.objectweb.asm.Opcodes.NEW && owner.startsWith("org/kylepitcock/")) {
                        String sup = minecraftSuper(owner);
                        if (sup != null) return "new " + owner + " (a " + sup + ")";
                    }
                } else if (in instanceof LdcInsnNode l && l.cst instanceof Type t && t.getSort() == Type.OBJECT) owner = t.getInternalName();
                if (owner != null && owner.startsWith("[")) owner = Type.getType(owner).getElementType().getInternalName();
                if (owner != null && owner.startsWith("net/minecraft/") && !ALWAYS_EARLY.contains(owner)) return describe(in) + " " + owner;
            }
        }
        return null;
    }

    private static String minecraftSuper(String layerClass) throws IOException {
        ClassNode n = read(layerClass);
        if (n == null) return null;
        if (n.superName != null && n.superName.startsWith("net/minecraft/")) return n.superName;
        for (String i : n.interfaces) if (i.startsWith("net/minecraft/")) return i;
        return null;
    }

    /** The first Minecraft super class or interface of a layer class, following layer super types. */
    private static String minecraftAncestor(ClassNode n, int depth) throws IOException {
        if (depth > 16) return null;
        List<String> supers = new ArrayList<>(n.interfaces);
        if (n.superName != null) supers.add(0, n.superName);
        for (String s : supers) {
            if (s.startsWith("net/minecraft/") || s.startsWith("com/mojang/blaze3d/")) return s;
            if (s.startsWith("org/kylepitcock/") || s.startsWith("legacyconnector/")) {
                ClassNode up = read(s);
                String r = up == null ? null : minecraftAncestor(up, depth + 1);
                if (r != null) return r;
            }
        }
        return null;
    }

    private static String describe(AbstractInsnNode in) {
        if (in instanceof FieldInsnNode f) return "field " + f.name + " of";
        if (in instanceof MethodInsnNode c) return "call " + c.name + " on";
        if (in instanceof TypeInsnNode) return "type";
        return "class constant";
    }
}
