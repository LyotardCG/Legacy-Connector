package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;

/** Class names inside pickled Scala signatures follow the translation's class renaming. */
class ScalaPicklesTest {
    /** A pickle naming net.minecraft.util.math.shapes.ISelectionContext, Outer$Inner in pkg a.b, and scala.Int (entries as scalac writes them). */
    private static byte[] samplePickle() {
        List<int[]> refs = new ArrayList<>();
        List<Object[]> entries = new ArrayList<>();
        // 0 net, 1 minecraft, 2 util, 3 math, 4 shapes (TERMname); 5..9 the package chain; 10 ISelectionContext (TYPEname); 11 EXTref
        String[] pkgs = {"net", "minecraft", "util", "math", "shapes"};
        for (String s : pkgs) entries.add(new Object[] {1, s.getBytes(StandardCharsets.UTF_8)});
        for (int i = 0; i < pkgs.length; i++) entries.add(new Object[] {10, i == 0 ? nats(i) : nats(i, 5 + i - 1)});
        entries.add(new Object[] {2, "ISelectionContext".getBytes(StandardCharsets.UTF_8)});
        entries.add(new Object[] {9, nats(10, 9)});
        // 12 scala, 13 package ref, 14 Int, 15 EXTref scala.Int
        entries.add(new Object[] {1, "scala".getBytes(StandardCharsets.UTF_8)});
        entries.add(new Object[] {10, nats(12)});
        entries.add(new Object[] {2, "Int".getBytes(StandardCharsets.UTF_8)});
        entries.add(new Object[] {9, nats(14, 13)});
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ScalaPickles.writeNat(out, 5);
        ScalaPickles.writeNat(out, 2);
        ScalaPickles.writeNat(out, entries.size());
        for (Object[] e : entries) {
            byte[] d = (byte[]) e[1];
            ScalaPickles.writeNat(out, (Integer) e[0]);
            ScalaPickles.writeNat(out, d.length);
            out.writeBytes(d);
        }
        return out.toByteArray();
    }

    private static byte[] nats(int... xs) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        for (int x : xs) ScalaPickles.writeNat(out, x);
        return out.toByteArray();
    }

    @Test
    void encodingRoundTrips() {
        byte[] p = samplePickle();
        assertArrayEquals(p, ScalaPickles.decode(ScalaPickles.encode(p)));
        byte[] all = new byte[300];
        for (int i = 0; i < all.length; i++) all[i] = (byte) i;
        assertArrayEquals(all, ScalaPickles.decode(ScalaPickles.encode(all)));
        int[] at = {0};
        ByteArrayOutputStream big = new ByteArrayOutputStream();
        ScalaPickles.writeNat(big, 300_000);
        assertEquals(300_000, ScalaPickles.nat(big.toByteArray(), at));
    }

    @Test
    void classReferencesAreRenamed() {
        ClassNode node = new ClassNode();
        node.name = "x/Trait";
        AnnotationNode sig = new AnnotationNode(ScalaPickles.SIGNATURE);
        sig.visit("bytes", ScalaPickles.encode(samplePickle()));
        node.visibleAnnotations = new ArrayList<>(List.of(sig));
        Map<String, String> renames = Map.of("net/minecraft/util/math/shapes/ISelectionContext", "net/minecraft/world/phys/shapes/CollisionContext$Inner");
        assertEquals(1, ScalaPickles.apply(node, n -> renames.getOrDefault(n, n)));
        ScalaPickles.Pickle p = ScalaPickles.Pickle.read(ScalaPickles.decode((String) sig.values.get(1)));
        assertEquals("net/minecraft/world/phys/shapes/CollisionContext$Inner", p.internalName(11));
        assertEquals("scala/Int", p.internalName(15));
        assertEquals(0, ScalaPickles.apply(node, n -> n));
    }
}
