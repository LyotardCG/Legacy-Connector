package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

/** C2: a mixin member that mentions a class missing at run time is removed (with its users), the rest of the mixin stays. */
class MixinMissingRefs1201Test implements Opcodes {
    private static final String GONE = "lib/api/v2/Gone";

    private static ClassNode mixin() {
        ClassNode n = new ClassNode();
        n.version = V17;
        n.access = ACC_PUBLIC;
        n.name = "mod/mixin/WorkbenchMixin";
        n.superName = "java/lang/Object";
        n.invisibleAnnotations = new java.util.ArrayList<>(List.of(new AnnotationNode("Lorg/spongepowered/asm/mixin/Mixin;")));
        MethodNode init = new MethodNode(ACC_PUBLIC, "<init>", "()V", null, null);
        init.instructions.add(new VarInsnNode(ALOAD, 0));
        init.instructions.add(new MethodInsnNode(INVOKESPECIAL, "java/lang/Object", "<init>", "()V", false));
        init.instructions.add(new InsnNode(RETURN));
        n.methods.add(init);
        return n;
    }

    private static MethodNode method(ClassNode n, String name, String desc, org.objectweb.asm.tree.AbstractInsnNode... code) {
        MethodNode m = new MethodNode(ACC_PRIVATE, name, desc, null, null);
        for (var i : code) m.instructions.add(i);
        m.instructions.add(new InsnNode(RETURN));
        n.methods.add(m);
        return m;
    }

    private static boolean has(ClassNode n, String name) {
        return n.methods.stream().anyMatch(m -> m.name.equals(name));
    }

    @Test
    void handlerWithMissingParameterTypeAndItsCallerGoWhileTheRestStays() {
        ClassNode n = mixin();
        method(n, "ok", "()V");
        method(n, "bad", "(L" + GONE + ";)V");
        method(n, "usesBad", "()V", new MethodInsnNode(INVOKEVIRTUAL, n.name, "bad", "(L" + GONE + ";)V", false));
        method(n, "newsGone", "()V", new TypeInsnNode(NEW, GONE));
        n.fields.add(new FieldNode(ACC_PRIVATE, "ref", "L" + GONE + ";", null, null));
        Mixin1201.Stats st = new Mixin1201.Stats();
        int removed = MixinMissingRefs1201.apply(List.of(n), GONE::equals, st);
        assertEquals(4, removed);
        assertTrue(has(n, "ok"));
        assertFalse(has(n, "bad"));
        assertFalse(has(n, "usesBad"));
        assertFalse(has(n, "newsGone"));
        assertTrue(n.fields.isEmpty());
        assertTrue(st.droppedClasses.isEmpty());
        assertEquals(4, st.refDropped.size());
    }

    @Test
    void missingSuperclassDropsTheClassAndItsMarker() {
        ClassNode n = mixin();
        n.superName = GONE;
        Mixin1201.Stats st = new Mixin1201.Stats();
        MixinMissingRefs1201.apply(List.of(n), GONE::equals, st);
        assertTrue(st.droppedClasses.contains(n.name));
        assertFalse(Mixin1201.isMixin(n));
    }

    @Test
    void annotationClassValueCounts() {
        ClassNode n = mixin();
        MethodNode m = method(n, "annotated", "()V");
        AnnotationNode a = new AnnotationNode("Lmod/Marker;");
        a.values = new java.util.ArrayList<>(List.of("value", org.objectweb.asm.Type.getObjectType(GONE)));
        m.invisibleAnnotations = List.of(a);
        assertEquals(1, MixinMissingRefs1201.apply(List.of(n), GONE::equals, new Mixin1201.Stats()));
        assertFalse(has(n, "annotated"));
    }

    @Test
    void nothingMissingChangesNothing() {
        ClassNode n = mixin();
        method(n, "ok", "(Ljava/lang/String;)V");
        assertEquals(0, MixinMissingRefs1201.apply(List.of(n), x -> false, new Mixin1201.Stats()));
        assertTrue(has(n, "ok"));
    }

    @Test
    void unjudgedClassesAreNotMissing() {
        // no native jar covers the package: nothing is known, so nothing is claimed
        assertFalse(MixinMissingRefs1201.provenMissing("some/unknown/pkg/Thing", k -> false));
        assertFalse(MixinMissingRefs1201.provenMissing("net/minecraft/world/Gone", k -> false));
    }

    /**
     * A native library that keeps its packages two deep (AE2: appeng/core/AppEng) owns its root: a class under it the jar lacks (the old
     * appeng/capabilities/Capabilities a 1.19.2 fix mod's mixin handler names) is proven missing. A shallow class under a domain root is never judged.
     */
    @Test
    void shallowPackagesOfANativeLibraryAreJudgedByItsRoot(@org.junit.jupiter.api.io.TempDir java.nio.file.Path dir) throws Exception {
        java.nio.file.Path jar = dir.resolve("native.jar");
        try (var out = new java.util.zip.ZipOutputStream(java.nio.file.Files.newOutputStream(jar))) {
            for (String n : List.of("appeng/core/AppEng.class", "org/json/JSONObject.class")) {
                out.putNextEntry(new java.util.zip.ZipEntry(n));
                out.write(new byte[] {0});
                out.closeEntry();
            }
        }
        try {
            NativeClasses1201.setJars(List.of(jar));
            assertEquals(Boolean.TRUE, NativeClasses1201.presence("appeng/core/AppEng"));
            assertEquals(Boolean.FALSE, NativeClasses1201.presence("appeng/capabilities/Capabilities"));
            assertTrue(MixinMissingRefs1201.provenMissing("appeng/capabilities/Capabilities", k -> false));
            assertFalse(MixinMissingRefs1201.provenMissing("appeng/capabilities/Capabilities", k -> true), "a class of the set itself is known");
            assertEquals(null, NativeClasses1201.presence("org/other/Thing"), "org is a domain root");
            assertEquals(null, NativeClasses1201.presence("someother/pkg/Thing"));
            assertEquals(Boolean.FALSE, NativeClasses1201.presence("appeng/helpers/iface/PatternProviderLogic"), "a package the library dropped under its root");
            assertEquals(null, NativeClasses1201.presence("org/json/deep/Thing"), "org is a domain root at any depth");
        } finally {
            NativeClasses1201.setJars(List.of());
        }
    }

    /** A mixin whose every target is proven missing leaves its config as a plain class (another mixin naming it made Mixin look the target up). */
    @Test
    void mixinWhoseTargetsAreAllMissingIsDropped() {
        ClassNode n = mixin();
        n.invisibleAnnotations.get(0).values = new java.util.ArrayList<>(List.of("value", List.of(org.objectweb.asm.Type.getObjectType(GONE))));
        Mixin1201.Stats st = new Mixin1201.Stats();
        MixinMissingRefs1201.apply(List.of(n), GONE::equals, st);
        assertTrue(st.droppedClasses.contains(n.name));
        assertFalse(Mixin1201.isMixin(n), "a plain class from here on");

        ClassNode kept = mixin();
        kept.name = "mod/mixin/OtherMixin";
        kept.invisibleAnnotations.get(0).values = new java.util.ArrayList<>(List.of("value", List.of(org.objectweb.asm.Type.getObjectType(GONE),
                org.objectweb.asm.Type.getObjectType("lib/api/v2/Here"))));
        Mixin1201.Stats st2 = new Mixin1201.Stats();
        MixinMissingRefs1201.apply(List.of(kept), GONE::equals, st2);
        assertFalse(st2.droppedClasses.contains(kept.name), "one target is still there");
    }
}
