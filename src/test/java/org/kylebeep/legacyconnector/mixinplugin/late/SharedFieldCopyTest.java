package org.kylebeep.legacyconnector.mixinplugin.late;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.kylebeep.legacyconnector.loader.transform.mixin1201.InjectorCopy;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;

/** The real Mixin on a mixin of a class and its split-off copy for a subclass, which share the mixin's own private {@code @Unique} field. */
class SharedFieldCopyTest implements Opcodes {
    private static final String CI = "(Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;)V";

    @Test
    void bothClassesUseTheOneField(@TempDir Path base, @TempDir Path sub) throws Exception {
        ClassNode mixin = CaptureSurrogatesTest.type("fixture/mixin/BaseMixin", "java/lang/Object");
        AnnotationNode a = new AnnotationNode("Lorg/spongepowered/asm/mixin/Mixin;");
        a.values = new ArrayList<>(List.of("value", new ArrayList<>(List.of(Type.getObjectType("fixture/Base")))));
        mixin.invisibleAnnotations = new ArrayList<>(List.of(a));
        mixin.visitField(ACC_PRIVATE, "flag", "Z", null, null).visitAnnotation("Lorg/spongepowered/asm/mixin/Unique;", true).visitEnd();
        handler(mixin, "write", "stays", true);
        handler(mixin, "read", "moved", false);
        InjectorCopy.Result r = InjectorCopy.copy(mixin, "fixture/mixin/BaseMixin$Moved", (m, i) -> m.name.equals("read") ? List.of("moved") : null, List.of("fixture/Sub"), true);
        assertNull(r.refused());
        mixin.methods.removeIf(m -> m.name.equals("read"));
        assertEquals(1, InjectorCopy.shareFields(mixin, r.copy(), "fixture/Base"));

        ClassNode baseClass = CaptureSurrogatesTest.type("fixture/Base", "java/lang/Object"), subClass = CaptureSurrogatesTest.type("fixture/Sub", "fixture/Base");
        empty(baseClass, "stays");
        empty(subClass, "moved");
        ClassNode outBase = applied(base, baseClass, subClass, mixin, r.copy());
        ClassNode outSub = applied(sub, subClass, baseClass, mixin, r.copy());
        var field = outBase.fields.stream().filter(f -> f.name.endsWith("$flag")).findFirst().orElseThrow();
        assertTrue((field.access & ACC_PUBLIC) != 0);
        assertEquals(List.of("fixture/Base." + field.name), uses(outBase));
        assertEquals(List.of("fixture/Base." + field.name), uses(outSub));
        assertTrue(outSub.fields.stream().noneMatch(f -> f.name.endsWith("$flag")), "the subclass has no field of its own");
    }

    private static ClassNode applied(Path dir, ClassNode target, ClassNode other, ClassNode... mixins) throws Exception {
        String log = CaptureSurrogatesTest.run(dir, target, List.of(other), List.of(mixins));
        assertTrue(Files.exists(dir.resolve("out.class")), log);
        ClassNode out = new ClassNode();
        new ClassReader(Files.readAllBytes(dir.resolve("out.class"))).accept(out, 0);
        return out;
    }

    private static List<String> uses(ClassNode n) {
        List<String> out = new ArrayList<>();
        n.methods.forEach(m -> {
            for (var in : m.instructions) if (in instanceof FieldInsnNode f && f.name.endsWith("$flag")) out.add(f.owner + "." + f.name);
        });
        return out;
    }

    private static void empty(ClassNode n, String name) {
        var m = n.visitMethod(ACC_PUBLIC, name, "()V", null, null);
        m.visitInsn(RETURN);
        m.visitMaxs(0, 1);
    }

    private static void handler(ClassNode n, String name, String target, boolean write) {
        var m = n.visitMethod(ACC_PRIVATE, name, CI, null, null);
        var a = m.visitAnnotation("Lorg/spongepowered/asm/mixin/injection/Inject;", true);
        var methods = a.visitArray("method");
        methods.visit(null, target);
        methods.visitEnd();
        var ats = a.visitArray("at");
        var at = ats.visitAnnotation(null, "Lorg/spongepowered/asm/mixin/injection/At;");
        at.visit("value", "HEAD");
        at.visitEnd();
        ats.visitEnd();
        a.visitEnd();
        m.visitVarInsn(ALOAD, 0);
        if (write) m.visitInsn(ICONST_1);
        m.visitFieldInsn(write ? PUTFIELD : GETFIELD, n.name, "flag", "Z");
        if (!write) m.visitInsn(POP);
        m.visitInsn(RETURN);
        m.visitMaxs(2, 2);
    }
}
