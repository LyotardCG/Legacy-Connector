package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.loader.LegacyVersion;
import org.kylebeep.legacyconnector.loader.shim.ClassInfo;
import org.kylebeep.legacyconnector.loader.shim.ShimIndex;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/** Moved classes and old static fields of a mod whose newer release answers 1.7.10 add-ons, and tables kept in files of their own. */
class CrossFillTableTest {
    private static final Map<String, LegacyVersion> HOSTED = Map.of("m/base/Main", LegacyVersion.V1_12_2, "m/base/power/Store", LegacyVersion.V1_12_2);
    private static final String ROWS = """
            api\t1.7.10\tm/base/Main\t1.12.2:m
            class\tm/power/Store\tm/base/power/Store
            members\tm/Tool\tfill/Tools\tuse
            static\tm/Main\titem\tM\titemA,itemB=itemBee
            static\tm/Main\tblock\tM\tblockC
            """;

    private static CrossFillTable table(Map<String, LegacyVersion> owners, String rows) throws IOException {
        return CrossFillTable.forFamily(LegacyVersion.V1_7_10, owners, stream(rows));
    }

    private static InputStream stream(String s) {
        return new ByteArrayInputStream(s.getBytes(StandardCharsets.UTF_8));
    }

    @Test
    void rowsNameMovedClassesAndRegisteredNames() throws IOException {
        CrossFillTable t = table(HOSTED, ROWS);
        assertEquals("m/base/power/Store", t.classFor("m/power/Store"));
        assertEquals(new CrossFillTable.StaticField(false, "M:itemA"), t.staticField("m/Main", "itemA"));
        assertEquals(new CrossFillTable.StaticField(false, "M:itemBee"), t.staticField("m/Main", "itemB"));
        assertEquals(new CrossFillTable.StaticField(true, "M:blockC"), t.staticField("m/Main", "blockC"));
        assertNull(t.staticField("m/Main", "itemD"));
        assertNotEquals(table(HOSTED, ROWS.replace("itemBee", "itemBug")).fingerprint(), t.fingerprint(), "a changed field translates the add-ons again");
        assertThrows(IOException.class, () -> table(HOSTED, ROWS.replace("\tblock\t", "\tfluid\t")));
    }

    @Test
    void theOldReleaseItselfWins() throws IOException {
        Map<String, LegacyVersion> both = new HashMap<>(HOSTED);
        for (String c : new String[] {"m/power/Store", "m/Main", "m/Tool"}) both.put(c, LegacyVersion.V1_7_10);
        assertTrue(table(both, ROWS).isEmpty(), "both releases installed: 1.7.10 add-ons link to the 1.7.10 one");
        assertTrue(table(Map.of("m/Main", LegacyVersion.V1_7_10), ROWS).isEmpty(), "the 1.7.10 release alone");
    }

    @Test
    void aTableIncludesAnotherResource() throws IOException {
        Map<String, String> files = Map.of(CrossFillTable.RESOURCE, "# main\ninclude\tcompat/m.tsv\nclass\ta/Old\ta/New\n", "compat/m.tsv", ROWS);
        try (InputStream in = CrossFillTable.table(n -> files.containsKey(n) ? stream(files.get(n)) : null).get()) {
            CrossFillTable t = CrossFillTable.forFamily(LegacyVersion.V1_7_10, HOSTED, in);
            assertEquals("m/base/power/Store", t.classFor("m/power/Store"));
            assertEquals("a/New", t.classFor("a/Old"));
        }
        assertNull(CrossFillTable.table(n -> null).get(), "a runtime without the table");
        assertThrows(java.io.UncheckedIOException.class, () -> CrossFillTable.table(n -> n.equals(CrossFillTable.RESOURCE) ? stream("include\tgone.tsv\n") : null).get());
    }

    /** {@code use(Main.itemA)}: the read answers a 1.7.10 Item, so nothing asks for the field's absent class. */
    @Test
    void aStaticFieldReadAnswersTheBridgedItem() throws IOException {
        ClassNode c = new ClassNode();
        c.visit(Opcodes.V1_6, Opcodes.ACC_PUBLIC, "addon/Integration", null, "java/lang/Object", null);
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "postInit", "()V", null, null);
        for (String f : new String[] {"itemA", "itemD"}) {
            m.instructions.add(new FieldInsnNode(Opcodes.GETSTATIC, "m/Main", f, "Lm/item/ItemA;"));
            m.instructions.add(new InsnNode(Opcodes.POP));
        }
        m.instructions.add(new InsnNode(Opcodes.RETURN));
        m.maxStack = 1;
        c.methods.add(m);
        Hierarchy h = new Hierarchy(new ShimIndex(new HashMap<String, ClassInfo>()), getClass().getClassLoader(), Map.of(), LegacyVersion.V1_7_10);
        h.addLocal(ClassInfo.of(c));
        var fit = new CrossVersionFit.Result(java.util.Set.of(), HOSTED, java.util.List.of(), java.util.Set.of(), new CrossVersionFit.Classes(Map.of()),
                Map.of(LegacyVersion.V1_7_10, table(HOSTED, ROWS)));
        assertEquals(1, CrossVersionCalls.apply(c, LegacyVersion.V1_7_10, fit, h, h.shim(), (v, d) -> d).calls());
        AbstractInsnNode[] code = m.instructions.toArray();
        assertEquals("M:itemA", ((LdcInsnNode) code[0]).cst);
        MethodInsnNode call = (MethodInsnNode) code[1];
        assertEquals("staticItem", call.name);
        assertEquals("(Ljava/lang/String;)Llegacyconnector/v1_7_10/net/minecraft/item/Item;", call.desc);
        assertTrue(code[3] instanceof FieldInsnNode f && f.name.equals("itemD"), "a field without a row stays as written");
        assertFalse(code[3].getNext() == null);
    }
}
