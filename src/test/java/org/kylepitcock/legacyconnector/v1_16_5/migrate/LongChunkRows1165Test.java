package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.Type;

/**
 * Loss row 92: 1.16's long {@code LevelChunk} constructor. The {@code new} row's factory and every helper of the {@code super} row ({@code =args}
 * tokens and the after-hook) exist with the descriptors the loader calls them by.
 */
class LongChunkRows1165Test {
    private static final String OWNER = "org/kylepitcock/legacyconnector/v1_16_5/migrate/LevelChunks1165";

    @Test
    void theLongConstructorRowsHaveTheirHelpers() throws Exception {
        String[] plain = null, special = null;
        for (String l : Files.readAllLines(Path.of("loader/src/main/resources/legacyconnector/forward/1.16.5/mc-calls.tsv"))) {
            String[] f = l.split("\t", -1);
            if (f.length < 5 || !f[0].equals("net/minecraft/world/level/chunk/LevelChunk") || !f[1].equals("<init>") || !f[2].contains("TickList1171")) continue;
            if (f[2].endsWith("@special")) special = f;
            else plain = f;
        }
        assertTrue(plain != null && special != null, "both rows");
        String oldDesc = plain[2];
        Type[] old = Type.getArgumentTypes(oldDesc);
        helper(plain[4], Type.getMethodDescriptor(Type.getObjectType("net/minecraft/world/level/chunk/LevelChunk"), old));

        Type[] now = Type.getArgumentTypes(special[5]);
        String spec = special[4];
        String post = spec.substring(spec.indexOf(';') + 1);
        String[] tokens = spec.substring(0, spec.indexOf(';')).split(",");
        assertEquals(now.length, tokens.length);
        for (int j = 0; j < tokens.length; j++) {
            String tok = tokens[j];
            if (!tok.contains("@")) continue;
            String args = tok.substring(tok.indexOf('@') + 1);
            Type[] in = args.isEmpty() ? new Type[0] : Arrays.stream(args.split("\\+")).map(a -> old[Integer.parseInt(a)]).toArray(Type[]::new);
            assertTrue(tok.startsWith(OWNER + "."), tok);
            helper(tok.substring(OWNER.length() + 1, tok.indexOf('@')), Type.getMethodDescriptor(now[j], in));
        }
        assertTrue(post.startsWith(OWNER + ".afterLongChunk@"), post);
        helper("afterLongChunk", "(Ljava/lang/Object;Ljava/lang/Object;Ljava/lang/Object;)V");
    }

    private static void helper(String name, String desc) {
        Method m = Arrays.stream(LevelChunks1165.class.getMethods()).filter(x -> x.getName().equals(name) && Type.getMethodDescriptor(x).equals(desc))
                .findFirst().orElseThrow(() -> new AssertionError("no helper " + name + desc));
        assertTrue(Modifier.isStatic(m.getModifiers()), name);
    }
}
