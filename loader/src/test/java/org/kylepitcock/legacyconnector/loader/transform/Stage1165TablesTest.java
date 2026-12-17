package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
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
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

/** The tables of forward stage A1 (1.16.5 to 1.17.1): rows parse, and every helper row names a static helper method of the descriptor the rewrite calls. */
class Stage1165TablesTest {
    /** Compiled classes of the runtime (the root project's javac output); the helper checks are skipped when they were not built. */
    private static final Path CLASSES = Path.of("..", "build", "classes", "java", "main");

    private static List<String[]> rows(String file) throws IOException {
        List<String[]> out = new ArrayList<>();
        try (InputStream in = ForwardStage.A1_1165.open(file)) {
            if (in == null) return out;
            for (String l : new String(in.readAllBytes(), StandardCharsets.UTF_8).split("\\R")) {
                if (l.isBlank() || l.startsWith("#")) continue;
                out.add(l.strip().split("\t", -1));
            }
        }
        return out;
    }

    private final Map<String, Set<String>> statics = new HashMap<>();

    private Set<String> staticsOf(String cls) {
        return statics.computeIfAbsent(cls, c -> {
            Path f = CLASSES.resolve(c + ".class");
            Set<String> out = new HashSet<>();
            if (!Files.exists(f)) return out;
            try {
                new ClassReader(Files.readAllBytes(f)).accept(new ClassVisitor(Opcodes.ASM9) {
                    @Override
                    public MethodVisitor visitMethod(int access, String name, String desc, String sig, String[] ex) {
                        if ((access & Opcodes.ACC_STATIC) != 0) out.add(name + desc);
                        return null;
                    }
                }, ClassReader.SKIP_CODE);
            } catch (IOException e) {
                throw new IllegalStateException(e);
            }
            return out;
        });
    }

    /** A hand-curated class row wins over the generated row for the same 1.16 class, even when the generated one stands below it. */
    @Test
    void handClassRowsWinOverGeneratedOnes() {
        Mc1201Tables t = Mc1201Tables.load(ForwardStage.A1_1165);
        assertEquals("org/kylepitcock/legacyconnector/v1_16_5/migrate/AlphaStateShard1165", t.classes.get("net/minecraft/client/renderer/RenderStateShard$AlphaStateShard"));
        assertEquals("org/kylepitcock/legacyconnector/v1_16_5/migrate/TickableBlockEntity1165", t.classes.get("net/minecraft/world/level/block/entity/TickableBlockEntity"));
    }

    @Test
    void tablesParse() throws IOException {
        assertTrue(rows("mc-calls.tsv").stream().allMatch(r -> r.length >= 5), "mc-calls.tsv rows need five columns");
        assertTrue(rows("mc-bridges.tsv").stream().allMatch(r -> r.length == 8), "mc-bridges.tsv rows need eight columns");
        assertTrue(rows("forge-call-rewrites.tsv").stream().allMatch(r -> r.length == 2), "forge-call-rewrites.tsv rows need two columns");
        assertTrue(rows("forge-members.tsv").stream().allMatch(r -> r.length == 4), "forge-members.tsv rows need four columns");
        // a hand row wins over the generated row for the same class
        assertEquals(1, rows("mc-classes.tsv").stream()
                .filter(r -> r[0].equals("net/minecraft/world/level/block/entity/TickableBlockEntity") && r.length > 2 && r[2].equals("hand")).count());
    }

    @Test
    void helperRowsPointAtHelperMethods() throws IOException {
        if (!Files.isDirectory(CLASSES)) return;
        List<String> bad = new ArrayList<>();
        for (String[] r : rows("mc-calls.tsv")) {
            if (r[3].startsWith("=") || r[1].equals("<init>")) continue;
            String desc = r[2].replace("@special", "").replace("@virtual", "");
            String method = r[4];
            Set<String> declared = staticsOf(r[3]);
            if (declared.isEmpty()) {
                bad.add(r[0] + "." + r[1] + desc + ": no helper class " + r[3]);
                continue;
            }
            if (r.length > 5 && r[5].startsWith("(")) {
                if (!declared.contains(method + r[5])) bad.add(r[0] + "." + r[1] + desc + " -> " + r[3] + "." + method + r[5]);
                continue;
            }
            if (!declared.contains(method + "(L" + r[0] + ";" + desc.substring(1)) && !declared.contains(method + desc)) {
                bad.add(r[0] + "." + r[1] + desc + " -> " + r[3] + "." + method);
            }
        }
        for (String[] r : rows("forge-call-rewrites.tsv")) {
            int dot = r[0].indexOf('.');
            int paren = r[0].indexOf('(');
            String owner = r[0].substring(0, dot);
            String desc = r[0].substring(paren);
            String helper = r[1].substring(0, r[1].lastIndexOf('.'));
            String method = r[1].substring(r[1].lastIndexOf('.') + 1);
            Set<String> declared = staticsOf(helper);
            if (!declared.contains(method + "(L" + owner + ";" + desc.substring(1)) && !declared.contains(method + desc)) {
                bad.add(r[0] + " -> " + r[1]);
            }
        }
        assertTrue(bad.isEmpty(), "stage A1 helper rows without a helper method of the descriptor the rewrite calls:\n" + String.join("\n", bad));
    }
}
