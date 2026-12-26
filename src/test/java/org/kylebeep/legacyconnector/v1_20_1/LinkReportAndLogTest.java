package org.kylebeep.legacyconnector.v1_20_1;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.objectweb.asm.Opcodes.*;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import net.neoforged.bus.api.BusBuilder;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.kylebeep.legacyconnector.core.degraded.Degraded;
import org.kylebeep.legacyconnector.loader.audit.TranslationAudit;
import org.kylebeep.legacyconnector.loader.shim.ShimLiveness;
import org.kylebeep.legacyconnector.loader.shim.ShimLivenessGenerator;
import org.kylebeep.legacyconnector.loader.transform.Audit1201;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;

/**
 * One failing class through both reports: the link report made from the translated jar and the ledger written while it runs. It calls a member 1.21.1 lacks and a
 * method of the old Forge API that does nothing, and holds a handler of an old event nobody posts; each report has to name the three apart, and by the same names.
 */
class LinkReportAndLogTest {
    private static final String RUNTIME = "org/kylebeep/legacyconnector/v1_20_1/migrate/SoftLink1201Runtime";
    private static final String LIST = "legacyconnector/v1_20_1/net/minecraftforge/eventbus/ListenerList";
    private static final String EVENT = "legacyconnector/v1_20_1/net/minecraftforge/common/capabilities/RegisterCapabilitiesEvent";
    private static final String STUB_DESC = "(ILnet/neoforged/bus/api/EventPriority;Llegacyconnector/v1_20_1/net/minecraftforge/eventbus/api/IEventListener;)V";

    public static final class Loader extends ClassLoader {
        Loader() {
            super(LinkReportAndLogTest.class.getClassLoader());
        }

        Class<?> define(byte[] c) {
            return defineClass("mod.Broken", c, 0, c.length);
        }
    }

    @BeforeEach
    @AfterEach
    void clear() {
        Degraded.reset();
        Degraded.setQuiet(true);
    }

    /** What the translator leaves of such a mod. */
    private static byte[] broken() {
        ClassWriter cw = new ClassWriter(ClassWriter.COMPUTE_MAXS | ClassWriter.COMPUTE_FRAMES);
        cw.visit(V21, ACC_PUBLIC, "mod/Broken", null, "java/lang/Object", null);
        MethodVisitor c = cw.visitMethod(ACC_PUBLIC, "<init>", "()V", null, null);
        c.visitCode();
        c.visitVarInsn(ALOAD, 0);
        c.visitMethodInsn(INVOKESPECIAL, "java/lang/Object", "<init>", "()V", false);
        c.visitInsn(RETURN);
        c.visitMaxs(0, 0);
        c.visitEnd();
        MethodVisitor m = cw.visitMethod(ACC_PUBLIC | ACC_STATIC, "missingMember", "()V", null, null);
        m.visitCode();
        m.visitLdcInsn("net/minecraft/Foo.gone()V @ mod/Broken");
        m.visitMethodInsn(INVOKESTATIC, RUNTIME, "noop", "(Ljava/lang/String;)V", false);
        m.visitInsn(RETURN);
        m.visitMaxs(0, 0);
        m.visitEnd();
        MethodVisitor s = cw.visitMethod(ACC_PUBLIC | ACC_STATIC, "stub", "()V", null, null);
        s.visitCode();
        s.visitTypeInsn(NEW, LIST);
        s.visitInsn(DUP);
        s.visitMethodInsn(INVOKESPECIAL, LIST, "<init>", "()V", false);
        s.visitInsn(ICONST_0);
        s.visitInsn(ACONST_NULL);
        s.visitInsn(ACONST_NULL);
        s.visitMethodInsn(INVOKEVIRTUAL, LIST, "register", STUB_DESC, false);
        s.visitInsn(RETURN);
        s.visitMaxs(0, 0);
        s.visitEnd();
        MethodVisitor h = cw.visitMethod(ACC_PUBLIC, "onEvent", "(L" + EVENT + ";)V", null, null);
        h.visitAnnotation("Lnet/neoforged/bus/api/SubscribeEvent;", true).visitEnd();
        h.visitCode();
        h.visitInsn(RETURN);
        h.visitMaxs(0, 0);
        h.visitEnd();
        cw.visitEnd();
        return cw.toByteArray();
    }

    private static List<String> named(TranslationAudit.Result r, String kind) {
        var m = r.findings.get(kind);
        return m == null ? List.of() : List.copyOf(m.keySet());
    }

    /** Different entries of the ledger that name {@code part} under the category. */
    private static long logged(Degraded.Category category, String part) {
        Degraded.flushForReport();
        return Degraded.totals(category, k -> k.contains(part))[0];
    }

    @Test
    void theLinkReportAndTheLogNameTheSameThreeFaults(@TempDir Path dir) throws Exception {
        byte[] code = broken();
        // ---- the link report
        ShimLiveness live = ShimLivenessGenerator.analyze(List.of(bytes(LIST)));
        assertEquals("E", live.stub(LIST + ".register" + STUB_DESC), "a stub that says it was called is still a stub");
        live.built.add("legacyconnector/v1_20_1/net/minecraftforge/event/SomeOther");
        Path jar = dir.resolve("broken.jar");
        try (ZipOutputStream z = new ZipOutputStream(Files.newOutputStream(jar))) {
            z.putNextEntry(new ZipEntry("mod/Broken.class"));
            z.write(code);
        }
        var r = Audit1201.run(null, jar, live, null);
        assertEquals(1, named(r, TranslationAudit.SOFT_LINK).size(), r.findings.toString());
        assertTrue(named(r, TranslationAudit.SOFT_LINK).get(0).contains("Foo.gone"), r.findings.toString());
        assertEquals(1, named(r, TranslationAudit.FACADE_STUB).size(), r.findings.toString());
        assertTrue(named(r, TranslationAudit.FACADE_STUB).get(0).contains("ListenerList.register"), r.findings.toString());
        assertEquals(1, named(r, TranslationAudit.EVENT_NEVER).size(), r.findings.toString());
        assertTrue(named(r, TranslationAudit.EVENT_NEVER).get(0).contains("RegisterCapabilitiesEvent"), r.findings.toString());

        // ---- the same class running
        Class<?> mod = new Loader().define(code);
        assertEquals(0, logged(Degraded.Category.SOFT_LINK, "Foo.gone") + logged(Degraded.Category.STUB_HIT, "ListenerList"), "nothing ran yet");
        mod.getMethod("missingMember").invoke(null);
        mod.getMethod("stub").invoke(null);
        IEventBus bus = BusBuilder.builder().build();
        Object handler = mod.getConstructor().newInstance();
        bus.register(handler);
        ScreenBackgrounds1201.registered(bus, handler);
        for (Degraded.Category c : List.of(Degraded.Category.SOFT_LINK, Degraded.Category.STUB_HIT, Degraded.Category.EVENT_NEVER_POSTED)) {
            assertEquals(c == Degraded.Category.SOFT_LINK ? 1 : 0, logged(c, "net.minecraft.Foo.gone"), c + "\n" + all());
            assertEquals(c == Degraded.Category.STUB_HIT ? 1 : 0, logged(c, "ListenerList.register"), c + "\n" + all());
            assertEquals(c == Degraded.Category.EVENT_NEVER_POSTED ? 1 : 0, logged(c, "RegisterCapabilitiesEvent"), c + "\n" + all());
        }

        // ---- once the event comes, its handler is no longer listed
        bus.post(new legacyconnector.v1_20_1.net.minecraftforge.common.capabilities.RegisterCapabilitiesEvent());
        assertEquals(0, logged(Degraded.Category.EVENT_NEVER_POSTED, "RegisterCapabilitiesEvent"), all());
    }

    @Test
    void handlersOfTheGamesOwnEventsAreNotCounted() {
        IEventBus bus = BusBuilder.builder().build();
        ScreenBackgrounds1201.addListener(bus, EventPriority.NORMAL, false, net.neoforged.neoforge.event.server.ServerStoppedEvent.class, e -> {}, this);
        assertEquals(0, logged(Degraded.Category.EVENT_NEVER_POSTED, "ServerStoppedEvent"), all());
    }

    private static String all() {
        return String.join("\n", Degraded.summaryLines(50, true));
    }

    private static byte[] bytes(String internalName) throws IOException {
        try (InputStream in = LinkReportAndLogTest.class.getClassLoader().getResourceAsStream(internalName + ".class")) {
            return in.readAllBytes();
        }
    }
}
