package org.kylepitcock.legacyconnector.loader.audit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.objectweb.asm.Opcodes.*;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.StringWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.kylepitcock.legacyconnector.loader.LegacyVersion;
import org.kylepitcock.legacyconnector.loader.shim.ClassInfo;
import org.kylepitcock.legacyconnector.loader.shim.ShimIndex;
import org.kylepitcock.legacyconnector.loader.shim.ShimIndexGenerator;
import org.kylepitcock.legacyconnector.loader.shim.ShimLiveness;
import org.kylepitcock.legacyconnector.loader.shim.ShimLivenessGenerator;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;

/** The liveness index and the translation audit on small synthetic "shim", "layer" and "mod" classes (one test per finding kind). */
class TranslationAuditTest {
    static final String BASE = "legacyconnector/v1_7_10/net/Base";
    static final String ENT = "legacyconnector/v1_7_10/net/Ent";
    static final String IFC = "legacyconnector/v1_7_10/net/Ifc";
    static ShimLiveness live;
    static ShimIndex index;
    static final Map<String, byte[]> SHIM = new HashMap<>();

    interface Body extends Consumer<MethodVisitor> {}

    static ClassWriter cls(String name, String sup) {
        ClassWriter cw = new ClassWriter(ClassWriter.COMPUTE_MAXS | ClassWriter.COMPUTE_FRAMES);
        cw.visit(V21, ACC_PUBLIC, name, null, sup, null);
        MethodVisitor c = cw.visitMethod(ACC_PUBLIC, "<init>", "()V", null, null);
        c.visitCode();
        c.visitVarInsn(ALOAD, 0);
        c.visitMethodInsn(INVOKESPECIAL, sup, "<init>", "()V", false);
        c.visitInsn(RETURN);
        c.visitMaxs(0, 0);
        c.visitEnd();
        return cw;
    }

    static void method(ClassWriter cw, int acc, String name, String desc, Body b) {
        MethodVisitor m = cw.visitMethod(acc, name, desc, null, null);
        m.visitCode();
        b.accept(m);
        m.visitMaxs(0, 0);
        m.visitEnd();
    }

    @BeforeAll
    static void build() throws IOException {
        ClassWriter base = cls(BASE, "java/lang/Object");
        for (String f : new String[] {"upd", "never", "unread", "rd"}) base.visitField(ACC_PUBLIC, f, "I", null, null).visitEnd();
        method(base, ACC_PUBLIC, "live", "()V", m -> m.visitInsn(RETURN));
        method(base, ACC_PUBLIC, "dead", "()V", m -> {
            m.visitVarInsn(ALOAD, 0);
            m.visitVarInsn(ALOAD, 0);
            m.visitFieldInsn(GETFIELD, BASE, "upd", "I");
            m.visitFieldInsn(PUTFIELD, BASE, "upd", "I");
            m.visitInsn(RETURN);
        });
        method(base, ACC_PUBLIC, "stubby", "()V", m -> m.visitInsn(RETURN));
        method(base, ACC_PUBLIC, "konst", "()I", m -> {
            m.visitInsn(ICONST_3);
            m.visitInsn(IRETURN);
        });
        SHIM.put(BASE, base.toByteArray());

        ClassWriter ent = cls(ENT, "java/lang/Object");
        ent.visitField(ACC_PUBLIC, "f", "I", null, null).visitEnd();
        ent.visitField(ACC_PRIVATE, "mcc$local_f", "I", null, null).visitEnd();
        method(ent, ACC_PUBLIC | ACC_STATIC, "mcc$get$f", "(L" + ENT + ";)I", m -> {
            m.visitVarInsn(ALOAD, 0);
            m.visitFieldInsn(GETFIELD, ENT, "mcc$local_f", "I");
            m.visitInsn(IRETURN);
        });
        method(ent, ACC_PUBLIC | ACC_STATIC, "mcc$set$f", "(L" + ENT + ";I)V", m -> {
            m.visitVarInsn(ALOAD, 0);
            m.visitVarInsn(ILOAD, 1);
            m.visitFieldInsn(PUTFIELD, ENT, "mcc$local_f", "I");
            m.visitInsn(RETURN);
        });
        // a field whose getter is computed (does not read the storage the setter fills): writes are lost
        ent.visitField(ACC_PUBLIC, "h", "I", null, null).visitEnd();
        ent.visitField(ACC_PRIVATE, "mcc$local_h", "I", null, null).visitEnd();
        method(ent, ACC_PUBLIC | ACC_STATIC, "mcc$get$h", "(L" + ENT + ";)I", m -> {
            m.visitInsn(ICONST_0);
            m.visitMethodInsn(INVOKESTATIC, "java/lang/Math", "abs", "(I)I", false);
            m.visitInsn(IRETURN);
        });
        method(ent, ACC_PUBLIC | ACC_STATIC, "mcc$set$h", "(L" + ENT + ";I)V", m -> {
            m.visitVarInsn(ALOAD, 0);
            m.visitVarInsn(ILOAD, 1);
            m.visitFieldInsn(PUTFIELD, ENT, "mcc$local_h", "I");
            m.visitInsn(RETURN);
        });
        SHIM.put(ENT, ent.toByteArray());

        // an interface whose method the layer calls; Base.dead() (never called itself) has the same signature
        ClassWriter ifc = new ClassWriter(0);
        ifc.visit(V21, ACC_PUBLIC | ACC_INTERFACE | ACC_ABSTRACT, IFC, null, "java/lang/Object", null);
        ifc.visitMethod(ACC_PUBLIC | ACC_ABSTRACT, "dead", "()V", null, null).visitEnd();
        SHIM.put(IFC, ifc.toByteArray());

        // the layer: calls live(), writes upd, reads rd and unread's sibling; never touches the rest
        ClassWriter layer = cls("org/x/Layer", "java/lang/Object");
        method(layer, ACC_PUBLIC | ACC_STATIC, "run", "(L" + BASE + ";)V", m -> {
            m.visitVarInsn(ALOAD, 0);
            m.visitMethodInsn(INVOKEVIRTUAL, BASE, "live", "()V", false);
            m.visitVarInsn(ALOAD, 0);
            m.visitInsn(ICONST_1);
            m.visitFieldInsn(PUTFIELD, BASE, "upd", "I");
            m.visitVarInsn(ALOAD, 0);
            m.visitFieldInsn(GETFIELD, BASE, "rd", "I");
            m.visitInsn(POP);
            m.visitInsn(RETURN);
        });
        method(layer, ACC_PUBLIC | ACC_STATIC, "viaInterface", "(L" + IFC + ";)V", m -> {
            m.visitVarInsn(ALOAD, 0);
            m.visitMethodInsn(INVOKEINTERFACE, IFC, "dead", "()V", true);
            m.visitInsn(RETURN);
        });
        List<byte[]> all = new ArrayList<>(SHIM.values());
        all.add(layer.toByteArray());
        live = ShimLivenessGenerator.analyze(all);
        Map<String, ClassInfo> classes = new HashMap<>();
        for (byte[] b : SHIM.values()) {
            ClassInfo i = ShimIndexGenerator.read(new ClassReader(b));
            classes.put(i.name, i);
        }
        index = new ShimIndex(classes);
    }

    static String key(String owner, String sig) {
        return owner + "." + sig;
    }

    @Test
    void livenessOfMethodsFieldsAndStubs() {
        assertEquals('L', live.tier(key(BASE, "live()V")));
        assertEquals('0', live.tier(key(BASE, "dead()V")));
        assertEquals("E", live.stub(key(BASE, "stubby()V")));
        assertEquals("C:3", live.stub(key(BASE, "konst()I")));
        assertEquals('W', live.written(key(BASE, "upd:I")));
        assertEquals('0', live.written(key(BASE, "never:I")));
        assertEquals('R', live.read(key(BASE, "rd:I")));
        assertEquals('0', live.read(key(BASE, "unread:I")));
        // the accessor of a field that only stores into a field of the shim itself
        assertEquals("G:mcc$local_f", live.stub(key(ENT, "mcc$get$f(L" + ENT + ";)I")));
        assertEquals("SS:mcc$local_f", live.stub(key(ENT, "mcc$set$f(L" + ENT + ";I)V")));
    }

    @Test
    void livenessFileRoundTrips() throws IOException {
        StringWriter w = new StringWriter();
        live.write(w);
        ShimLiveness back = ShimLiveness.read(new ByteArrayInputStream(w.toString().getBytes()));
        assertEquals(live.methodTier, back.methodTier);
        assertEquals(live.stubs, back.stubs);
        assertEquals(live.fieldWrite, back.fieldWrite);
    }

    /** A mod class "mod/M extends Base" built by {@code body}, written to a jar. */
    Path modJar(Path dir, Consumer<ClassWriter> body) throws IOException {
        ClassWriter cw = cls("mod/M", BASE);
        body.accept(cw);
        Path jar = dir.resolve("m.jar");
        try (ZipOutputStream z = new ZipOutputStream(Files.newOutputStream(jar))) {
            z.putNextEntry(new ZipEntry("mod/M.class"));
            z.write(cw.toByteArray());
            z.closeEntry();
        }
        return jar;
    }

    TranslationAudit.Result audit(Path jar) throws IOException {
        return TranslationAudit.run(jar, LegacyVersion.V1_7_10, index, live, null);
    }

    @Test
    void overrideOfAMethodTheLayerNeverCalls(@TempDir Path dir) throws IOException {
        var r = audit(modJar(dir, cw -> {
            method(cw, ACC_PUBLIC, "live", "()V", m -> m.visitInsn(RETURN));
            method(cw, ACC_PUBLIC, "dead", "()V", m -> m.visitInsn(RETURN));
        }));
        assertEquals(java.util.Set.of("v1_7_10:net/Base.dead()V"), r.findings.get(TranslationAudit.OVERRIDE_DEAD).keySet());
    }

    /** A forward version's bridge (synthetic, of the live shape) calls the mod's old-shaped override: that override is reached. */
    @Test
    void overrideALiveBridgeCallsIsNotDead(@TempDir Path dir) throws IOException {
        var r = audit(modJar(dir, cw -> {
            method(cw, ACC_PUBLIC, "dead", "()V", m -> m.visitInsn(RETURN));
            method(cw, ACC_PUBLIC | ACC_SYNTHETIC, "live", "()V", m -> {
                m.visitVarInsn(ALOAD, 0);
                m.visitMethodInsn(INVOKEVIRTUAL, "mod/M", "dead", "()V", false);
                m.visitInsn(RETURN);
            });
        }));
        assertFalse(r.findings.containsKey(TranslationAudit.OVERRIDE_DEAD));
    }

    /** ... but a synthetic method that is itself never called by the layer rescues nothing. */
    @Test
    void aDeadBridgeDoesNotMakeItsCalleeLive(@TempDir Path dir) throws IOException {
        var r = audit(modJar(dir, cw -> {
            method(cw, ACC_PUBLIC, "stubby", "()V", m -> m.visitInsn(RETURN));
            method(cw, ACC_PUBLIC | ACC_SYNTHETIC, "dead", "()V", m -> {
                m.visitVarInsn(ALOAD, 0);
                m.visitMethodInsn(INVOKEVIRTUAL, "mod/M", "stubby", "()V", false);
                m.visitInsn(RETURN);
            });
        }));
        assertEquals(java.util.Set.of("v1_7_10:net/Base.stubby()V"), r.findings.getOrDefault(TranslationAudit.OVERRIDE_DEAD, java.util.Map.of()).keySet());
    }

    @Test
    void overrideThatImplementsAnInterfaceMethodTheLayerCallsIsNotDead(@TempDir Path dir) throws IOException {
        ClassWriter cw = new ClassWriter(ClassWriter.COMPUTE_MAXS | ClassWriter.COMPUTE_FRAMES);
        cw.visit(V21, ACC_PUBLIC, "mod/M", null, BASE, new String[] {IFC});
        MethodVisitor c = cw.visitMethod(ACC_PUBLIC, "<init>", "()V", null, null);
        c.visitCode();
        c.visitVarInsn(ALOAD, 0);
        c.visitMethodInsn(INVOKESPECIAL, BASE, "<init>", "()V", false);
        c.visitInsn(RETURN);
        c.visitMaxs(0, 0);
        c.visitEnd();
        method(cw, ACC_PUBLIC, "dead", "()V", m -> m.visitInsn(RETURN));
        Path jar = dir.resolve("i.jar");
        try (ZipOutputStream z = new ZipOutputStream(Files.newOutputStream(jar))) {
            z.putNextEntry(new ZipEntry("mod/M.class"));
            z.write(cw.toByteArray());
            z.closeEntry();
        }
        assertFalse(audit(jar).findings.containsKey(TranslationAudit.OVERRIDE_DEAD));
    }

    @Test
    void fieldReadNeverWrittenAndWriteNeverRead(@TempDir Path dir) throws IOException {
        var r = audit(modJar(dir, cw -> method(cw, ACC_PUBLIC, "live", "()V", m -> {
            m.visitVarInsn(ALOAD, 0);
            m.visitFieldInsn(GETFIELD, "mod/M", "never", "I");
            m.visitInsn(POP);
            m.visitVarInsn(ALOAD, 0);
            m.visitInsn(ICONST_1);
            m.visitFieldInsn(PUTFIELD, "mod/M", "unread", "I");
            m.visitVarInsn(ALOAD, 0);
            m.visitFieldInsn(GETFIELD, "mod/M", "upd", "I"); // written by the layer: fine
            m.visitInsn(POP);
            m.visitInsn(RETURN);
        })));
        assertEquals(java.util.Set.of("v1_7_10:net/Base.never:I"), r.findings.get(TranslationAudit.FIELD_READ_NEVER_WRITTEN).keySet());
        assertEquals(java.util.Set.of("v1_7_10:net/Base.unread:I"), r.findings.get(TranslationAudit.FIELD_WRITE_NEVER_READ).keySet());
    }

    @Test
    void fieldTheModWritesItselfIsNotReportedAsNeverUpdated(@TempDir Path dir) throws IOException {
        var r = audit(modJar(dir, cw -> method(cw, ACC_PUBLIC, "live", "()V", m -> {
            m.visitVarInsn(ALOAD, 0);
            m.visitInsn(ICONST_1);
            m.visitFieldInsn(PUTFIELD, "mod/M", "never", "I");
            m.visitVarInsn(ALOAD, 0);
            m.visitFieldInsn(GETFIELD, "mod/M", "never", "I");
            m.visitInsn(POP);
            m.visitInsn(RETURN);
        })));
        assertFalse(r.findings.containsKey(TranslationAudit.FIELD_READ_NEVER_WRITTEN));
        // the mod reads its own write and the layer never does: a scratch field, listed apart
        assertFalse(r.findings.containsKey(TranslationAudit.FIELD_WRITE_NEVER_READ));
        assertTrue(r.findings.get(TranslationAudit.FIELD_WRITE_SELF_READ).containsKey("v1_7_10:net/Base.never:I"));
    }

    @Test
    void callToAStubButNotToTheDefaultOfALiveHookOrASuperCall(@TempDir Path dir) throws IOException {
        var r = audit(modJar(dir, cw -> method(cw, ACC_PUBLIC, "live", "()V", m -> {
            m.visitVarInsn(ALOAD, 0);
            m.visitMethodInsn(INVOKEVIRTUAL, "mod/M", "stubby", "()V", false);
            m.visitVarInsn(ALOAD, 0);
            m.visitMethodInsn(INVOKESPECIAL, BASE, "stubby", "()V", false); // super call: the inherited default is meant
            m.visitVarInsn(ALOAD, 0);
            m.visitMethodInsn(INVOKEVIRTUAL, "mod/M", "konst", "()I", false);
            m.visitInsn(POP);
            m.visitInsn(RETURN);
        })));
        var stubs = r.findings.get(TranslationAudit.CALL_STUB);
        assertEquals(1, stubs.size());
        assertTrue(stubs.keySet().iterator().next().startsWith("v1_7_10:net/Base.stubby()V"));
        assertEquals(1, stubs.values().iterator().next().sites); // the super call is skipped
        assertEquals(1, r.findings.get(TranslationAudit.CALL_CONST).size()); // konst(): a constant, kept apart
    }

    @Test
    void virtualFieldReadOfStorageNobodyUpdates(@TempDir Path dir) throws IOException {
        var r = audit(modJar(dir, cw -> method(cw, ACC_PUBLIC, "live", "()V", m -> {
            m.visitInsn(ACONST_NULL);
            m.visitMethodInsn(INVOKESTATIC, ENT, "mcc$get$f", "(L" + ENT + ";)I", false);
            m.visitInsn(POP);
            m.visitInsn(ACONST_NULL);
            m.visitInsn(ICONST_1);
            m.visitMethodInsn(INVOKESTATIC, ENT, "mcc$set$f", "(L" + ENT + ";I)V", false);
            m.visitInsn(ACONST_NULL);
            m.visitInsn(ICONST_1);
            m.visitMethodInsn(INVOKESTATIC, ENT, "mcc$set$h", "(L" + ENT + ";I)V", false);
            m.visitInsn(RETURN);
        })));
        // f: the mod stores and reads back its own value, fine; h: the getter ignores the storage, the write is lost
        assertFalse(r.findings.containsKey(TranslationAudit.VFIELD_READ_LOCAL));
        assertEquals(1, r.findings.get(TranslationAudit.VFIELD_WRITE_DROPPED).size());
        assertTrue(r.findings.get(TranslationAudit.VFIELD_WRITE_DROPPED).keySet().iterator().next().contains("mcc$set$h"));
    }

    @Test
    void virtualFieldReadWithoutAnySetter(@TempDir Path dir) throws IOException {
        var r = audit(modJar(dir, cw -> method(cw, ACC_PUBLIC, "live", "()V", m -> {
            m.visitInsn(ACONST_NULL);
            m.visitMethodInsn(INVOKESTATIC, ENT, "mcc$get$f", "(L" + ENT + ";)I", false);
            m.visitInsn(POP);
            m.visitInsn(RETURN);
        })));
        assertEquals(1, r.findings.get(TranslationAudit.VFIELD_READ_LOCAL).size());
    }

    @Test
    void reflectionLookupOfAMemberTheShimLacks(@TempDir Path dir) throws IOException {
        var r = audit(modJar(dir, cw -> method(cw, ACC_PUBLIC, "live", "()V", m -> {
            m.visitLdcInsn(org.objectweb.asm.Type.getObjectType(BASE));
            m.visitLdcInsn("nope");
            m.visitMethodInsn(INVOKEVIRTUAL, "java/lang/Class", "getDeclaredField", "(Ljava/lang/String;)Ljava/lang/reflect/Field;", false);
            m.visitInsn(POP);
            m.visitLdcInsn(org.objectweb.asm.Type.getObjectType(BASE));
            m.visitLdcInsn("upd");
            m.visitMethodInsn(INVOKEVIRTUAL, "java/lang/Class", "getDeclaredField", "(Ljava/lang/String;)Ljava/lang/reflect/Field;", false);
            m.visitInsn(POP);
            m.visitInsn(RETURN);
        })));
        assertEquals(java.util.Set.of("v1_7_10:net/Base.nope [field]"), r.findings.get(TranslationAudit.REFLECT_UNRESOLVED).keySet());
    }

    /** One malformed line among good ones: the lenient read skips it, names it, and keeps the others; the strict read refuses the file. */
    @Test
    void aBadAllowlistLineIsSkippedNotTheWholeList() throws IOException {
        String text = "override-never-called\t*Base.dead*\tbecause\n"
                + "override-never-called\t*Base.konst*\n"
                + "# a comment\n"
                + "call-to-stub\t*Base.stubby*\talso because\n";
        List<String> problems = new ArrayList<>();
        var a = AuditAllowlist.read(new ByteArrayInputStream(text.getBytes()), problems::add);
        assertEquals(2, a.size());
        assertTrue(a.allows(TranslationAudit.OVERRIDE_DEAD, "v1_7_10:net/Base.dead()V"));
        assertTrue(a.allows(TranslationAudit.CALL_STUB, "v1_7_10:net/Base.stubby()V"));
        assertEquals(1, problems.size());
        assertTrue(problems.get(0).startsWith("line 2:"), problems.get(0));
        assertThrows(IOException.class, () -> AuditAllowlist.read(new ByteArrayInputStream(text.getBytes())));
    }

    /** The shipped allowlist parses (load() would hide a bad line as an empty list) and holds the ModLoader entry points. */
    @Test
    void shippedAllowlistParses() throws IOException {
        AuditAllowlist a;
        try (var in = AuditAllowlist.class.getResourceAsStream(AuditAllowlist.RESOURCE)) {
            a = AuditAllowlist.read(in);
        }
        assertTrue(a.size() > 0);
        assertTrue(a.allows(TranslationAudit.OVERRIDE_SHIM_ONLY, "v1_6_4:net/minecraft/src/BaseMod.load()V"));
        assertTrue(a.allows(TranslationAudit.OVERRIDE_SHIM_ONLY, "v1_6_4:net/minecraft/src/BaseMod.addRenderer(Ljava/util/Map;)V"));
        assertFalse(a.allows(TranslationAudit.OVERRIDE_SHIM_ONLY, "v1_6_4:net/minecraft/src/BaseMod.loaded()V"));
    }

    @Test
    void allowlistNeedsAReasonAndDropsMatchingFindings(@TempDir Path dir) throws IOException {
        assertThrows(IOException.class, () -> AuditAllowlist.read(new ByteArrayInputStream("override-never-called\tfoo\t\n".getBytes())));
        var allow = AuditAllowlist.read(new ByteArrayInputStream("override-never-called\tv1_7_10:net/Base.dea*\tbecause\n".getBytes()));
        var r = TranslationAudit.run(modJar(dir, cw -> method(cw, ACC_PUBLIC, "dead", "()V", m -> m.visitInsn(RETURN))), LegacyVersion.V1_7_10, index, live, allow);
        assertFalse(r.findings.containsKey(TranslationAudit.OVERRIDE_DEAD));
        assertEquals(1, r.allowed);
    }

    @Test
    void eraRuleFlagsAnOverrideTheOriginalGameNeverCalled() throws IOException {
        var eras = AuditEras.read(new ByteArrayInputStream("v1_7_10:net/Base.live*\t1.7.10\tthe original never asked\n".getBytes()));
        assertTrue(eras.uncalledIn("1.7.10", "v1_7_10:net/Base.live()V"));
        assertFalse(eras.uncalledIn("1.6.4", "v1_7_10:net/Base.live()V"));
    }

    @Test
    void resultTextAndJsonListTheKinds(@TempDir Path dir) throws IOException {
        var r = audit(modJar(dir, cw -> method(cw, ACC_PUBLIC, "dead", "()V", m -> m.visitInsn(RETURN))));
        assertTrue(r.text(3, "  ").contains("override-never-called"));
        assertEquals(1, r.json().getAsJsonObject("kinds").getAsJsonArray("override-never-called").size());
    }
}
