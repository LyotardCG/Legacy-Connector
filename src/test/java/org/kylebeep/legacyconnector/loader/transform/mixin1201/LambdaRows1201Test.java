package org.kylebeep.legacyconnector.loader.transform.mixin1201;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.spongepowered.asm.mixin.injection.selectors.ElementNode;
import org.spongepowered.asm.mixin.injection.selectors.MemberMatcher;

/**
 * S rows whose new method is a lambda without its number ({@code lambda$startSleepInBed$*}): Mixin's own matcher finds the lambda that makes the row's
 * call in the 1.21.1 class, whatever number the compiler gave it.
 */
class LambdaRows1201Test {
    @Test
    void theSelectorOfEachRowFindsTheLambdaThatMakesTheCall() throws Exception {
        int rows = 0;
        for (String l : Files.readAllLines(Path.of("loader/src/main/resources/legacyconnector/forward/1.20.1/mixin-targets.tsv"))) {
            String[] f = l.split("\t");
            if (!f[0].equals("S") || !f[4].endsWith("$*")) continue;
            rows++;
            TargetRemap.Scoped row = TargetRemap.scopedAll(f[1], f[2], f[3], f[7]).get(0);
            ClassNode node = new ClassNode();
            try (InputStream in = LambdaRows1201Test.class.getClassLoader().getResourceAsStream(f[1] + ".class")) {
                new ClassReader(in).accept(node, 0);
            }
            assertEquals(1, callers(node, row).size(), l);
            // another build's number
            for (MethodNode m : node.methods) if (m.name.startsWith("lambda$")) m.name = m.name + "7";
            assertEquals(1, callers(node, row).size(), l);
        }
        assertTrue(rows > 0);
    }

    private static List<MethodNode> callers(ClassNode node, TargetRemap.Scoped row) {
        MemberMatcher selector = MemberMatcher.parse(row.lambdaSelector(), null);
        List<MethodNode> out = new ArrayList<>();
        for (MethodNode m : node.methods) {
            if (!selector.match(ElementNode.of(node, m)).isExactMatch()) continue;
            int calls = 0;
            for (var insn : m.instructions) if (insn instanceof MethodInsnNode c && ("L" + c.owner + ";" + c.name + c.desc).equals(row.atNew())) calls++;
            assertTrue(calls <= 1, m.name + " makes the call once");
            if (calls == 1) out.add(m);
        }
        return out;
    }
}
