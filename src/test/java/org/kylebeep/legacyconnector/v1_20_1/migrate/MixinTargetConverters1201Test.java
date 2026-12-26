package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertTrue;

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
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * The converters of {@code forward/1.20.1/mixin-targets.tsv}'s {@code M} rows ({@code Helper.name@args} in the argument map) against the compiled
 * helpers. The loader calls a converter with the new target's arguments it names and types its answer as the handler's parameter: a translated
 * handler's parameter is the class the layer maps the old one to ({@code mc-classes.tsv}, 1.20.1's {@code Enchantment} -> {@code LegacyEnchantment}),
 * so the helper must answer that class. A helper answering the 1.21.1 class instead linked to nothing (NoSuchMethodError in the mod's code at its first
 * call), which happened once the repair matched handlers typed with stand-ins.
 */
class MixinTargetConverters1201Test {
    private static final Path FORWARD = Path.of("loader/src/main/resources/legacyconnector/forward/1.20.1");
    private static final String HELPER_PACKAGE = "org/kylebeep/legacyconnector/v1_20_1/migrate/";

    @Test
    void everyConverterAnswersTheHandlersParameterType() throws IOException {
        // 1.20.1's class map first, then the older stages' for the classes 1.20.1 no longer has (1.16.5's ChunkBiomeContainer)
        Map<String, String> standIns = new HashMap<>();
        List<Path> maps = new ArrayList<>(List.of(FORWARD.resolve("mc-classes.tsv")));
        try (var dirs = Files.list(FORWARD.getParent())) {
            // not the pre-1.16 stages: their renames are keyed by names 1.16 reused for other classes (1.15's DimensionType), and no row has a pre-1.16 shape
            dirs.filter(dir -> !java.util.Set.of("1.15.2", "1.14.4", "1.13.2").contains(dir.getFileName().toString()))
                    .map(dir -> dir.resolve("mc-classes.tsv")).filter(Files::isRegularFile).filter(m -> !m.equals(maps.get(0))).sorted().forEach(maps::add);
        }
        for (Path map : maps) {
            for (String line : Files.readAllLines(map, StandardCharsets.UTF_8)) {
                if (line.startsWith("#") || !line.contains("\t")) continue;
                String[] f = line.split("\t");
                if (f.length >= 2) standIns.putIfAbsent(f[0].trim(), f[1].trim());
            }
        }
        Map<String, Set<String>> methods = new HashMap<>();
        List<String> wrong = new ArrayList<>();
        int checked = 0;
        for (String line : Files.readAllLines(FORWARD.resolve("mixin-targets.tsv"), StandardCharsets.UTF_8)) {
            if (!line.startsWith("M\t")) continue;
            String[] f = line.split("\t");
            if (f.length < 6) continue;
            Type[] oldArgs = Type.getArgumentTypes(f[3].trim());
            Type[] newArgs = Type.getArgumentTypes(f[4].trim());
            String[] tokens = f[5].trim().split(",");
            for (int i = 0; i < tokens.length && i < oldArgs.length; i++) {
                String tok = tokens[i].trim();
                int at = tok.indexOf('@');
                if (at < 0) continue;
                String helper = tok.substring(0, at);
                int dot = helper.lastIndexOf('.');
                if (dot < 0) continue;
                String cls = helper.substring(0, dot);
                if (!cls.contains("/")) cls = HELPER_PACKAGE + cls;
                StringBuilder d = new StringBuilder("(");
                String arg = tok.substring(at + 1);
                // only converters of the new target's arguments (others, such as the target instance, take another path)
                if (!arg.isEmpty() && !arg.matches("[0-9+ ]+")) continue;
                boolean usable = true;
                if (!arg.isEmpty()) {
                    for (String n : arg.split("\\+")) {
                        int k = Integer.parseInt(n.trim());
                        if (k < 0 || k >= newArgs.length) usable = false;
                        else d.append(newArgs[k].getDescriptor());
                    }
                }
                if (!usable) continue;
                Type want = oldArgs[i].getSort() == Type.ARRAY ? oldArgs[i].getElementType() : oldArgs[i];
                String array = "[".repeat(oldArgs[i].getSort() == Type.ARRAY ? oldArgs[i].getDimensions() : 0);
                if (want.getSort() == Type.OBJECT && standIns.containsKey(want.getInternalName())) {
                    want = Type.getObjectType(standIns.get(want.getInternalName()));
                }
                String desc = d.append(')').append(array).append(want.getDescriptor()).toString();
                checked++;
                if (!methods.computeIfAbsent(cls, MixinTargetConverters1201Test::staticMethods).contains(helper.substring(dot + 1) + desc)) {
                    wrong.add(f[1] + "." + f[2] + " argument " + i + ": " + helper + desc);
                }
            }
        }
        assertTrue(checked > 10, "converters found: " + checked);
        assertTrue(wrong.isEmpty(), "converters without the method the loader calls: " + wrong);
    }

    private static Set<String> staticMethods(String internalName) {
        Set<String> out = new HashSet<>();
        try (InputStream in = MixinTargetConverters1201Test.class.getClassLoader().getResourceAsStream(internalName + ".class")) {
            if (in == null) return out;
            ClassNode node = new ClassNode();
            new ClassReader(in).accept(node, ClassReader.SKIP_CODE);
            for (MethodNode m : node.methods) if ((m.access & Opcodes.ACC_STATIC) != 0) out.add(m.name + m.desc);
        } catch (IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
        return out;
    }
}
