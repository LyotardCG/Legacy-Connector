package org.kylebeep.legacyconnector.loader.tools;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * The mixin target check over translated jars (1.16.5: docs/wiki/Legacy-1.16.5-Estimate.md): an injection whose name finds no member of the indexed
 * 1.21.1 class is unresolved; when the jar's refmap maps that name to one that exists (a 1.16 mod written with MCP names), it is counted as "refmap
 * would resolve". The transformer's own drop counts are read from mixin-dropped.txt, and the index may be several jars and class folders.
 */
class Mixin1201TriageTest {
    @TempDir
    Path tmp;

    @AfterEach
    void reset() {
        Mixin1201Triage.reset();
    }

    private static byte[] bytes(ClassNode n) {
        ClassWriter w = new ClassWriter(0);
        n.accept(w);
        return w.toByteArray();
    }

    private static ClassNode target() {
        ClassNode n = new ClassNode();
        n.version = Opcodes.V17;
        n.access = Opcodes.ACC_PUBLIC;
        n.name = "net/minecraft/world/entity/LivingEntity";
        n.superName = "java/lang/Object";
        n.methods.add(new MethodNode(Opcodes.ACC_PUBLIC, "aiStep", "()V", null, null));
        n.methods.add(new MethodNode(Opcodes.ACC_PUBLIC, "tick", "()V", null, null));
        return n;
    }

    private static AnnotationNode inject(String method) {
        AnnotationNode a = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/Inject;");
        a.values = new ArrayList<>(List.of("method", new ArrayList<>(List.of(method))));
        return a;
    }

    private static ClassNode mixin() {
        ClassNode n = new ClassNode();
        n.version = Opcodes.V17;
        n.access = Opcodes.ACC_PUBLIC;
        n.name = "dev/example/mixin/LivingMixin";
        n.superName = "java/lang/Object";
        AnnotationNode m = new AnnotationNode("Lorg/spongepowered/asm/mixin/Mixin;");
        m.values = new ArrayList<>(List.of("value", new ArrayList<>(List.of(Type.getObjectType("net/minecraft/world/entity/LivingEntity")))));
        n.invisibleAnnotations = new ArrayList<>(List.of(m));
        String[][] handlers = {{"onTick", "tick"}, {"onLivingTick", "livingTick"}, {"onGone", "nothingLikeThis"}};
        for (String[] h : handlers) {
            MethodNode mn = new MethodNode(Opcodes.ACC_PRIVATE, h[0], "()V", null, null);
            mn.visibleAnnotations = new ArrayList<>(List.of(inject(h[1])));
            n.methods.add(mn);
        }
        return n;
    }

    private Path jar(String name, boolean dropped) throws Exception {
        Path j = tmp.resolve(name);
        try (ZipOutputStream z = new ZipOutputStream(Files.newOutputStream(j))) {
            put(z, "dev/example/mixin/LivingMixin.class", bytes(mixin()));
            put(z, "example.mixins.json", "{\"package\":\"dev.example.mixin\",\"refmap\":\"example.refmap.json\",\"mixins\":[\"LivingMixin\"]}".getBytes(StandardCharsets.UTF_8));
            put(z, "example.refmap.json", ("{\"mappings\":{\"dev/example/mixin/LivingMixin\":{\"livingTick\":\"Lnet/minecraft/world/entity/LivingEntity;aiStep()V\","
                    + "\"nothingLikeThis\":\"Lnet/minecraft/world/entity/LivingEntity;stillMissing()V\"}}}").getBytes(StandardCharsets.UTF_8));
            if (dropped) put(z, "META-INF/legacyconnector/mixin-dropped.txt",
                    "2 mixin injection(s), 1 injection point(s) and 3 mixin class(es) were dropped at translation (...)\nx\n".getBytes(StandardCharsets.UTF_8));
        }
        return j;
    }

    private static void put(ZipOutputStream z, String name, byte[] data) throws Exception {
        z.putNextEntry(new ZipEntry(name));
        z.write(data);
        z.closeEntry();
    }

    @Test
    void unresolvedNamesAndRefmapFallback() throws Exception {
        Path index = tmp.resolve("classes/net/minecraft/world/entity");
        Files.createDirectories(index);
        try (OutputStream o = Files.newOutputStream(index.resolve("LivingEntity.class"))) {
            o.write(bytes(target()));
        }
        for (Path p : Mixin1201Triage.indexEntries(tmp.resolve("classes") + "," + tmp.resolve("absent.jar"))) Mixin1201Triage.loadIndex(p);
        Mixin1201Triage.Stats st = new Mixin1201Triage.Stats();
        Mixin1201Triage.triage(jar("mod.jar", true), st);
        assertEquals(1, st.mixins);
        assertEquals(3, st.memberChecks);
        assertEquals(2, st.memberMissing);
        assertEquals(1, st.refmapResolvable);
        assertEquals(2, st.missingByKind.get("Inject"));
        assertEquals(3, st.droppedClasses);
        assertEquals(2, st.droppedInjections);
        assertTrue(st.machine.contains("@JAR\tmod.jar\t1\t3\t2\t1\t0\t2\t1\t3"), st.machine.toString());
        assertTrue(st.machine.contains("@MISS\tmod.jar\tInject\tnet/minecraft/world/entity/LivingEntity.livingTick\ttrue\t"), st.machine.toString());
        assertTrue(st.machine.contains("@MISS\tmod.jar\tInject\tnet/minecraft/world/entity/LivingEntity.nothingLikeThis\tfalse\t"), st.machine.toString());
    }

    @Test
    void anAccessorWhoseTargetChangedStaticnessIsListed() throws Exception {
        // a 1.16 static method that 1.21.1 declares as an instance method (HttpTexture.processLegacySkin), reached by a static @Invoker
        ClassNode host = new ClassNode();
        host.version = Opcodes.V17;
        host.access = Opcodes.ACC_PUBLIC;
        host.name = "net/minecraft/client/renderer/texture/HttpTexture";
        host.superName = "java/lang/Object";
        host.methods.add(new MethodNode(Opcodes.ACC_PRIVATE, "processLegacySkin", "(I)I", null, null));
        host.methods.add(new MethodNode(Opcodes.ACC_PRIVATE | Opcodes.ACC_STATIC, "setNoAlpha", "(I)V", null, null));
        host.fields.add(new org.objectweb.asm.tree.FieldNode(Opcodes.ACC_PRIVATE | Opcodes.ACC_STATIC, "LEGACY_SIZE", "I", null, null));
        Path index = tmp.resolve("classes/net/minecraft/client/renderer/texture");
        Files.createDirectories(index);
        try (OutputStream o = Files.newOutputStream(index.resolve("HttpTexture.class"))) {
            o.write(bytes(host));
        }
        Mixin1201Triage.loadIndex(tmp.resolve("classes"));
        ClassNode n = new ClassNode();
        n.version = Opcodes.V17;
        n.access = Opcodes.ACC_PUBLIC | Opcodes.ACC_INTERFACE | Opcodes.ACC_ABSTRACT;
        n.name = "dev/example/mixin/HttpTextureAccess";
        n.superName = "java/lang/Object";
        AnnotationNode m = new AnnotationNode("Lorg/spongepowered/asm/mixin/Mixin;");
        m.values = new ArrayList<>(List.of("value", new ArrayList<>(List.of(Type.getObjectType("net/minecraft/client/renderer/texture/HttpTexture")))));
        n.invisibleAnnotations = new ArrayList<>(List.of(m));
        for (String[] inv : new String[][] {{"processLegacySkin", "(I)I"}, {"setNoAlpha", "(I)V"}}) {
            MethodNode mn = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "call$" + inv[0], inv[1], null, null);
            AnnotationNode a = new AnnotationNode("Lorg/spongepowered/asm/mixin/gen/Invoker;");
            a.values = new ArrayList<>(List.of("value", inv[0]));
            mn.visibleAnnotations = new ArrayList<>(List.of(a));
            n.methods.add(mn);
        }
        // an instance accessor of a static field: Mixin accepts that shape (it refuses only static accessors of instance members), so it is not listed
        MethodNode field = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_ABSTRACT, "getLegacySize", "()I", null, null);
        AnnotationNode fa = new AnnotationNode("Lorg/spongepowered/asm/mixin/gen/Accessor;");
        fa.values = new ArrayList<>(List.of("value", "LEGACY_SIZE"));
        field.visibleAnnotations = new ArrayList<>(List.of(fa));
        n.methods.add(field);
        Path j = tmp.resolve("skins.jar");
        try (ZipOutputStream z = new ZipOutputStream(Files.newOutputStream(j))) {
            put(z, "dev/example/mixin/HttpTextureAccess.class", bytes(n));
            put(z, "example.mixins.json", "{\"package\":\"dev.example.mixin\",\"client\":[\"HttpTextureAccess\"]}".getBytes(StandardCharsets.UTF_8));
        }
        Mixin1201Triage.Stats st = new Mixin1201Triage.Stats();
        Mixin1201Triage.triage(j, st);
        assertEquals(0, st.memberMissing);
        assertEquals(1, st.staticMismatch.size(), st.staticMismatch.toString());
        assertTrue(st.machine.contains("@STATIC\tskins.jar\tnet/minecraft/client/renderer/texture/HttpTexture.processLegacySkin\tInvoker\tstatic->instance"), st.machine.toString());
    }

    @Test
    void parsesHelpers() {
        assertArrayEquals(new int[] {5, 0, 1}, Mixin1201Triage.droppedCounts("5 mixin injection(s), 0 injection point(s) and 1 mixin class(es) were dropped"));
        assertArrayEquals(new int[] {0, 0, 0}, Mixin1201Triage.droppedCounts(null));
        assertEquals("aiStep", Mixin1201Triage.refmapMember("Lnet/minecraft/A;aiStep()V"));
        assertEquals("level", Mixin1201Triage.refmapMember("Lnet/minecraft/A;level:Lnet/minecraft/L;"));
        assertEquals("tick", Mixin1201Triage.refmapMember("tick()V"));
    }

    /** An @At target that exists, but that the hooked method uses less often than the hook asks: the injector would find no point. */
    @Test
    void anInjectionPointTheMethodNoLongerHasIsReported() throws Exception {
        String living = "net/minecraft/world/entity/LivingEntity", tick = "L" + living + ";tick()V";
        ClassNode n = target();
        MethodNode ai = n.methods.get(0);
        ai.instructions.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ALOAD, 0));
        ai.instructions.add(new org.objectweb.asm.tree.MethodInsnNode(Opcodes.INVOKEVIRTUAL, living, "tick", "()V", false));
        ai.instructions.add(new org.objectweb.asm.tree.InsnNode(Opcodes.RETURN));
        ai.maxLocals = ai.maxStack = 1;
        Path dir = Files.createDirectories(tmp.resolve("index"));
        Files.write(dir.resolve("LivingEntity.class"), bytes(n));
        Mixin1201Triage.loadIndex(dir);
        List<String> on = List.of(living);
        assertEquals(null, Mixin1201Triage.notCalled(on, List.of("aiStep"), tick, 0));
        assertEquals(null, Mixin1201Triage.notCalled(on, List.of("L" + living + ";aiStep()V"), "L" + living + ";tick", 0));
        assertEquals(living + ".aiStep()V", Mixin1201Triage.notCalled(on, List.of("aiStep()V"), tick, 1));
        assertEquals(living + ".tick()V", Mixin1201Triage.notCalled(on, List.of("tick"), tick, 0));
        assertEquals(null, Mixin1201Triage.notCalled(on, List.of("gone"), tick, 0), "the selector is the problem, reported on its own");
    }
}
