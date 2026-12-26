package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.tree.ClassNode;

/**
 * A mod's modifier class with a name, which the mod's other classes use as a type (the shape of a 1.15.2 mod's {@code AbilityAttributeModifier}): compiled
 * against a modifier that is a plain class, passed through {@link ModifierSubclasses1201}, then loaded, verified and run against a final one.
 */
class NamedModifierSubclass1201Test {
    private static final String PACKAGE = "package net.minecraft.world.entity.ai.attributes;\n";
    private static final String OLD = PACKAGE + "public class AttributeModifier { public final String name; public AttributeModifier(String name) { this.name = name; }"
            + " public AttributeModifier setSerialize(boolean b) { return this; } }";
    private static final String NOW = PACKAGE + "public final class AttributeModifier { public final String name; public AttributeModifier(String name) { this.name = name; } }";
    private static final String BASE = """
            package org.kylebeep.legacyconnector.v1_20_1.migrate;
            import net.minecraft.world.entity.ai.attributes.AttributeModifier;
            public abstract class LegacyAttributeModifier1201 {
                static final java.util.Map<Object, Object> OWN = new java.util.IdentityHashMap<>();
                final String name; boolean saved = true; AttributeModifier made;
                protected LegacyAttributeModifier1201(String name) { this.name = name; }
                public AttributeModifier setSerialize(boolean b) { saved = b; return modifier(this); }
                public static AttributeModifier record(Object o) {
                    var s = (LegacyAttributeModifier1201) o; s.made = new AttributeModifier(s.name + (s.saved ? "" : " unsaved")); OWN.put(s.made, s); return s.made;
                }
                public static AttributeModifier modifier(Object o) {
                    if (!(o instanceof LegacyAttributeModifier1201 s)) return (AttributeModifier) o;
                    return s.made != null ? s.made : record(s);
                }
                public static Object own(Object o) { return OWN.getOrDefault(o, o); }
            }
            """;
    private static final String SUB = """
            package mod;
            import net.minecraft.world.entity.ai.attributes.AttributeModifier;
            public class Own extends AttributeModifier {
                private final String ability; public long uses; public Own next; public static Own last;
                public Own(String ability, String name) { super(name); this.ability = ability; }
                public String getAbility() { return ability; }
                public Own setSaved(boolean b) { return (Own) super.setSerialize(b); }
                @Override public AttributeModifier setSerialize(boolean b) { return this.setSaved(b); }
                public Own follow(Own other, long n) { next = other; uses += n; last = this; Uses.seen(this); return other; }
                public Own copy() { return new Own(ability, "copy"); }
                public static Own of(String s) { return new Own(s, s); }
            }
            """;
    private static final String USER = """
            package mod;
            import java.util.function.Function;
            import java.util.stream.Stream;
            import net.minecraft.world.entity.ai.attributes.AttributeModifier;
            public class Uses {
                private static final Own SPEED = new Own("jump", "speed").setSaved(false);
                static int seen;
                static void seen(AttributeModifier m) { seen++; }
                static Own pick(Own a, Own b, boolean first) { Own r = first ? a : b; return r; }
                static String asGame(AttributeModifier m) { return m.getClass().getSimpleName(); }
                public static String run() {
                    Own other = Own.of("other");
                    AttributeModifier plain = new AttributeModifier("plain"), typed = SPEED;
                    String s = SPEED.getAbility() + " " + asGame(SPEED) + " " + (typed instanceof Own) + " " + (plain instanceof Own) + " " + ((Own) typed).getAbility();
                    s += " " + SPEED.follow(other, 5L).getAbility() + " " + SPEED.uses + " " + SPEED.next.getAbility() + " " + (Own.last == SPEED) + " " + seen;
                    SPEED.uses = 7L; SPEED.next = SPEED; Own.last = other;
                    s += " " + SPEED.uses + " " + SPEED.next.getAbility() + " " + Own.last.getAbility() + " " + pick(SPEED, other, false).getAbility() + " " + SPEED.copy().getAbility();
                    Function<Own, String> f = Own::getAbility;
                    return s + " " + f.apply(SPEED) + " " + Stream.of(SPEED, other).map(o -> o.getAbility()).toList();
                }
            }
            """;

    /** By a javac of its own: one inside the test's JVM would load the compiler plugins of whatever is on the test class path. */
    private static Map<String, byte[]> compile(Path dir, Map<String, String> sources) throws IOException, InterruptedException {
        Path out = Files.createDirectories(dir.resolve("classes"));
        List<String> command = new ArrayList<>(List.of(Path.of(System.getProperty("java.home"), "bin", "javac").toString(), "-proc:none", "-classpath", out.toString(), "-d", out.toString()));
        for (var e : sources.entrySet()) command.add(Files.writeString(dir.resolve(e.getKey() + ".java"), e.getValue()).toString());
        Path log = dir.resolve("javac.log");
        int code = new ProcessBuilder(command).redirectErrorStream(true).redirectOutput(log.toFile()).start().waitFor();
        assertEquals(0, code, Files.readString(log));
        Map<String, byte[]> classes = new HashMap<>();
        try (Stream<Path> files = Files.walk(out)) {
            for (Path p : files.filter(Files::isRegularFile).toList()) classes.put(out.relativize(p).toString().replace('\\', '/').replace(".class", ""), Files.readAllBytes(p));
        }
        return classes;
    }

    @Test
    void theModsOtherClassesUseItsNamedModifierClass(@TempDir Path dir) throws Exception {
        Map<String, byte[]> mod = compile(dir.resolve("old"), Map.of("AttributeModifier", OLD, "Own", SUB, "Uses", USER));
        Map<String, byte[]> game = compile(dir.resolve("now"), Map.of("AttributeModifier", NOW, "LegacyAttributeModifier1201", BASE));
        List<ClassNode> nodes = new ArrayList<>();
        Set<String> declared = new java.util.HashSet<>();
        for (String name : List.of("mod/Own", "mod/Uses")) {
            ClassNode node = new ClassNode();
            new ClassReader(mod.get(name)).accept(node, 0);
            node.methods.forEach(m -> declared.add(node.name + " " + m.name + m.desc));
            nodes.add(node);
        }
        for (ClassNode node : nodes) {
            ModifierSubclasses1201.apply(node, "mod/Own"::equals, (owner, method) -> declared.contains(owner + " " + method));
            ClassWriter w = new ClassWriter(ClassWriter.COMPUTE_MAXS);
            node.accept(w);
            game.put(node.name, w.toByteArray());
        }
        ClassLoader loader = new ClassLoader(ClassLoader.getPlatformClassLoader()) {
            @Override
            protected Class<?> findClass(String name) throws ClassNotFoundException {
                byte[] b = game.get(name.replace('.', '/'));
                if (b == null) throw new ClassNotFoundException(name);
                return defineClass(name, b, 0, b.length);
            }
        };
        assertEquals("jump AttributeModifier true false jump other 5 other true 1 7 jump other other jump jump [jump, other]", loader.loadClass("mod.Uses").getMethod("run").invoke(null));
    }
}
