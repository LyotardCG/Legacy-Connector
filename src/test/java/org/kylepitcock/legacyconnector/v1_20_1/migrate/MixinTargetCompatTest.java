package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Type;

/** Every helper the rows of {@code mixin-targets.tsv} name exists in its class of the migrate package with the descriptor the wrapper will call. */
class MixinTargetCompatTest {
    @Test
    void helpersNamedByTheTableExist() throws Exception {
        List<String> lines = Files.readAllLines(Path.of("loader/src/main/resources/legacyconnector/forward/1.20.1/mixin-targets.tsv"));
        java.util.Map<String, String> standIns = standIns();
        int helpers = 0;
        for (String line : lines) {
            if (!line.startsWith("M\t")) continue;
            String[] f = line.split("\t", -1);
            Type[] oldArgs = Type.getArgumentTypes(f[4 - 1]);
            Type[] newArgs = Type.getArgumentTypes(f[4]);
            String[] tokens = f[5].split(",");
            for (int p = 0; p < tokens.length; p++) {
                int at = tokens[p].indexOf('@');
                if (at < 0) continue;
                String method = tokens[p].substring(tokens[p].lastIndexOf('.') + 1, at);
                String arg = tokens[p].substring(at + 1);
                String desc = arg.isEmpty() ? "()" + oldArgs[p].getDescriptor()
                        : arg.equals("this") ? "(Ljava/lang/Object;)" + oldArgs[p].getDescriptor() // the target instance
                        : "(" + newArgsOf(newArgs, arg) + ")" + oldArgs[p].getDescriptor();
                // a selector keeps an old class the layer replaces by a stand-in; the wrapper then calls the helper with the stand-in
                String standIn = desc.substring(0, desc.indexOf(')') + 1) + standIn(standIns, oldArgs[p]);
                assertTrue(exists(helperClass(tokens[p]), method, desc) || exists(helperClass(tokens[p]), method, standIn),
                        "helper " + method + desc + " of row " + f[2] + f[3]);
                helpers++;
            }
            if (f.length > 7) {
                for (String flag : f[7].split(",")) {
                    if (!flag.startsWith("cancel=")) continue;
                    String tok = flag.substring(7);
                    int at = tok.indexOf('@');
                    String method = tok.substring(tok.lastIndexOf('.', at) + 1, at);
                    String desc = "(Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;" + newArgs[Integer.parseInt(tok.substring(at + 1))].getDescriptor() + ")V";
                    assertTrue(exists(helperClass(tok), method, desc), "cancel hook " + method + desc + " of row " + f[2] + f[3]);
                }
            }
        }
        assertTrue(helpers > 10, "helpers checked: " + helpers);
        assertEquals(0.0F, MixinTargetCompat.colorRed(0xFF00FFFF), 0.0F);
        assertEquals(1.0F, MixinTargetCompat.colorAlpha(0xFF000000), 0.0F);
    }

    /** Old classes the forward class tables replace by a layer class (a stand-in), old name to stand-in. */
    private static java.util.Map<String, String> standIns() throws java.io.IOException {
        java.util.Map<String, String> out = new java.util.HashMap<>();
        try (var dirs = Files.list(Path.of("loader/src/main/resources/legacyconnector/forward"))) {
            for (Path dir : (Iterable<Path>) dirs::iterator) {
                Path table = dir.resolve("mc-classes.tsv");
                if (!Files.isRegularFile(table)) continue;
                for (String row : Files.readAllLines(table)) {
                    String[] c = row.split("\t");
                    if (c.length >= 2 && !row.startsWith("#") && c[1].startsWith("org/kylepitcock/")) out.putIfAbsent(c[0], c[1]);
                }
            }
        }
        return out;
    }

    private static String standIn(java.util.Map<String, String> standIns, Type type) {
        if (type.getSort() != Type.OBJECT) return type.getDescriptor();
        String to = standIns.get(type.getInternalName());
        return to == null ? type.getDescriptor() : "L" + to + ";";
    }

    /** The descriptors of the new parameters a helper takes: {@code N}, or {@code N+M+...} for several. */
    private static String newArgsOf(Type[] newArgs, String arg) {
        StringBuilder d = new StringBuilder();
        for (String n : arg.split("\\+")) d.append(newArgs[Integer.parseInt(n.trim())].getDescriptor());
        return d.toString();
    }

    private static Class<?> helperClass(String token) throws ClassNotFoundException {
        int at = token.indexOf('@');
        String cls = token.substring(0, token.lastIndexOf('.', at));
        return Class.forName(cls.contains("/") ? cls.replace('/', '.') : MixinTargetCompat.class.getPackageName() + "." + cls);
    }

    private static boolean exists(Class<?> owner, String name, String desc) {
        for (var m : owner.getDeclaredMethods()) if (m.getName().equals(name) && Type.getMethodDescriptor(m).equals(desc)) return true;
        return false;
    }
}
