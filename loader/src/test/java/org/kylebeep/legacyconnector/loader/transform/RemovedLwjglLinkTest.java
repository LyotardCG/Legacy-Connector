package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.loader.LegacyVersion;
import org.kylebeep.legacyconnector.loader.shim.ClassInfo;
import org.kylebeep.legacyconnector.loader.shim.ShimIndex;
import org.kylebeep.legacyconnector.loader.synth.SynthDemand;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

/** An LWJGL 2 class nobody provides is an unresolved link, and a constructor a mod's own class lacks is the mod's own defect. */
class RemovedLwjglLinkTest implements Opcodes {
    private static final String GONE = "org/lwjgl/opengl/ARBTestOnlyRemoved";

    @BeforeEach
    @AfterEach
    void forgetLibraries() {
        Hierarchy.releaseCaches(); // the library cache is shared by all tests
    }

    private static ClassLoader host(String... names) {
        return new ClassLoader(null) {
            @Override
            public InputStream getResourceAsStream(String resource) {
                for (String name : names) {
                    if (!resource.equals(name + ".class")) continue;
                    ClassWriter w = new ClassWriter(0);
                    w.visit(V21, ACC_PUBLIC, name, null, name.equals("java/lang/Object") ? null : "java/lang/Object", null);
                    w.visitEnd();
                    return new ByteArrayInputStream(w.toByteArray());
                }
                return null;
            }
        };
    }

    private static LinkReport link(LegacyVersion version, ClassLoader host, String superName, String owner, String name, String desc, int op) {
        ClassNode n = new ClassNode();
        n.version = V1_6;
        n.access = ACC_PUBLIC;
        n.name = "mod/Sample";
        n.superName = superName;
        MethodNode m = new MethodNode(ACC_PUBLIC | ACC_STATIC, "call", "()V", null, null);
        n.methods.add(m);
        m.visitMethodInsn(op, owner, name, desc, false);
        m.visitInsn(RETURN);
        String base = "legacyconnector/v1_7_10/net/minecraft/client/gui/GuiScreen";
        Hierarchy h = new Hierarchy(new ShimIndex(Map.of(base, new ClassInfo(base, "java/lang/Object", List.of(), ACC_PUBLIC))), host, Map.of(), version);
        h.addLocal(ClassInfo.of(n));
        LinkReport report = new LinkReport();
        ShimLinker.apply(n, h, report, new SynthDemand());
        return report;
    }

    @Test
    void aRemovedLwjglClassIsUnresolved() {
        ClassLoader game = host("java/lang/Object", "org/lwjgl/opengl/GL11C");
        for (LegacyVersion v : List.of(LegacyVersion.V1_7_10, LegacyVersion.V1_12_2, LegacyVersion.VB1_7_3)) {
            LinkReport r = link(v, game, "java/lang/Object", GONE, "glCall", "()V", INVOKESTATIC);
            assertEquals(Set.of(GONE), r.missingLwjglClasses.keySet(), v.id());
            assertEquals(1, r.errorCount(), v.id());
            assertTrue(r.render().contains("ARBTestOnlyRemoved"));
        }
        // other absent classes stay optional integrations
        assertEquals(0, link(LegacyVersion.V1_7_10, game, "java/lang/Object", "other/mod/Api", "call", "()V", INVOKESTATIC).errorCount());
    }

    @Test
    void whereTheGameHasNoLwjglNothingIsSaid() {
        LinkReport r = link(LegacyVersion.V1_7_10, host("java/lang/Object"), "java/lang/Object", GONE, "glCall", "()V", INVOKESTATIC);
        assertEquals(0, r.errorCount());
        assertEquals(Set.of(GONE), r.externalClasses.keySet());
    }

    @Test
    void aSuperclassOfLwjglThatIsGoneIsUnresolved() {
        LinkReport r = link(LegacyVersion.V1_7_10, host("java/lang/Object", "org/lwjgl/opengl/GL11C"), GONE, "java/lang/Object", "toString", "()Ljava/lang/String;", INVOKEVIRTUAL);
        assertEquals(Set.of(GONE), r.missingLwjglClasses.keySet());
    }

    @Test
    void aConstructorTheModsOwnClassLacksIsItsOwnDefect() {
        LinkReport r = link(LegacyVersion.V1_7_10, host("java/lang/Object"), "legacyconnector/v1_7_10/net/minecraft/client/gui/GuiScreen", "mod/Sample", "<init>", "(IB)V", INVOKESPECIAL);
        assertEquals(Set.of("mod/Sample.<init>(IB)V"), r.ownMissingMembers.keySet());
        assertEquals(0, r.errorCount());
    }
}
