package org.kylepitcock.legacyconnector.mixin;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Type;

/**
 * Every helper an {@code M} row of {@code forward/1.20.1/mixin-targets.tsv} names to rebuild an old handler argument exists with the exact descriptor
 * the wrapper handler calls ({@code TargetRemap}): {@code (new argument type)old parameter type}, {@code ()old type} for {@code @}, the new arguments in order for {@code @N+M}, and an
 * {@code Object} return for {@code :cast}. A helper that returns a subtype of the old parameter links at translation but throws
 * {@code NoSuchMethodError} the first time the target runs.
 */
class MixinTargetHelpers1201Test {
    private static final Path TABLE = Path.of("loader/src/main/resources/legacyconnector/forward/1.20.1/mixin-targets.tsv");
    private static final String HELPER_PACKAGE = "org/kylepitcock/legacyconnector/v1_20_1/migrate/";
    private static final String CAST = ":cast";

    /**
     * The class renames of every stage's {@code mc-classes.tsv} (old TAB new): the handler's old parameter types are renamed before the wrapper is
     * built (a 1.20.1 {@code Enchantment} parameter is a {@code LegacyEnchantment} by then), so the helper returns the renamed type.
     */
    /** Forward stages older than 1.16.5: their class renames are keyed by names 1.16 reused, and no mixin-target row has a pre-1.16 shape. */
    static final java.util.Set<String> PRE_116_STAGES = java.util.Set.of("1.15.2", "1.14.4", "1.13.2");

    private static java.util.Map<String, String> renames() throws IOException {
        java.util.Map<String, String> out = new java.util.HashMap<>();
        try (var dirs = Files.list(TABLE.getParent().getParent())) {
            for (Path dir : (Iterable<Path>) dirs::iterator) {
                Path f = dir.resolve("mc-classes.tsv");
                // the rows describe 1.16.5+ shapes; a 1.15 table renames 1.15 classes whose names 1.16 gave to other classes (DimensionType)
                if (!Files.isRegularFile(f) || PRE_116_STAGES.contains(dir.getFileName().toString())) continue;
                for (String line : Files.readAllLines(f, StandardCharsets.UTF_8)) {
                    if (line.isBlank() || line.startsWith("#")) continue;
                    String[] c = line.split("\t");
                    if (c.length >= 2 && !c[1].isBlank()) out.putIfAbsent(c[0].trim(), c[1].trim());
                }
            }
        }
        return out;
    }

    private static String renamed(Type t, java.util.Map<String, String> renames) {
        if (t.getSort() == Type.OBJECT) {
            String r = renames.get(t.getInternalName());
            if (r != null) return "L" + r + ";";
        }
        return t.getDescriptor();
    }

    @Test
    void everyArgumentHelperHasTheDescriptorTheWrapperCalls() throws IOException {
        java.util.Map<String, String> renames = renames();
        List<String> problems = new ArrayList<>();
        int checked = 0;
        for (String line : Files.readAllLines(TABLE, StandardCharsets.UTF_8)) {
            if (!line.startsWith("M\t")) continue;
            String[] f = line.split("\t", -1);
            if (f.length < 6) continue;
            Type[] oldArgs = Type.getArgumentTypes(f[3].trim());
            Type[] newArgs = Type.getArgumentTypes(f[4].trim());
            String[] map = f[5].split(",", -1);
            for (int p = 0; p < map.length && p < oldArgs.length; p++) {
                String tok = map[p].trim();
                int at = tok.indexOf('@');
                if (at < 0) continue;
                String helper = tok.substring(0, at);
                String arg = tok.substring(at + 1);
                if (arg.equals("this")) continue;
                int dot = helper.lastIndexOf('.');
                String cls = helper.substring(0, dot);
                if (!cls.contains("/")) cls = HELPER_PACKAGE + cls;
                String want;
                if (arg.isEmpty()) {
                    want = "()" + renamed(oldArgs[p], renames);
                } else if (arg.contains("+")) {
                    // several new arguments make the old one: the helper takes them in that order
                    StringBuilder d = new StringBuilder("(");
                    for (String n : arg.split("\\+")) d.append(newArgs[Integer.parseInt(n.trim())].getDescriptor());
                    want = d.append(')').append(renamed(oldArgs[p], renames)).toString();
                } else {
                    boolean cast = arg.endsWith(CAST);
                    int i = Integer.parseInt(cast ? arg.substring(0, arg.length() - CAST.length()) : arg);
                    if (i < 0 || i >= newArgs.length) {
                        problems.add(f[1] + "." + f[2] + " parameter " + p + ": " + tok + " names a new argument the new descriptor does not have");
                        continue;
                    }
                    want = "(" + newArgs[i].getDescriptor() + ")" + (cast ? "Ljava/lang/Object;" : renamed(oldArgs[p], renames));
                }
                checked++;
                String name = helper.substring(dot + 1);
                if (!hasStatic(cls, name, want)) problems.add(f[1] + "." + f[2] + " parameter " + p + ": no static " + cls + "." + name + want);
            }
        }
        assertTrue(checked > 50, "helpers checked: " + checked);
        assertTrue(problems.isEmpty(), "M rows whose helper the wrapper cannot call:\n" + String.join("\n", problems));
    }

    private static boolean hasStatic(String internalName, String name, String desc) {
        Class<?> c;
        try {
            c = Class.forName(internalName.replace('/', '.'), false, MixinTargetHelpers1201Test.class.getClassLoader());
        } catch (ClassNotFoundException | LinkageError e) {
            return false;
        }
        for (Method m : c.getDeclaredMethods()) {
            if (m.getName().equals(name) && Modifier.isStatic(m.getModifiers()) && Type.getMethodDescriptor(m).equals(desc)) return true;
        }
        return false;
    }
}
