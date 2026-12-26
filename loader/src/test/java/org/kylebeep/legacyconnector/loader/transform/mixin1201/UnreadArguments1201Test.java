package org.kylebeep.legacyconnector.loader.transform.mixin1201;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.kylebeep.legacyconnector.loader.transform.NativeClasses1201;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;
import org.objectweb.asm.tree.analysis.Analyzer;
import org.objectweb.asm.tree.analysis.BasicVerifier;

/** A hook into another mod's key handler, whose native 1.21.1 build takes NeoForge's tick event where the old one took Forge's. */
class UnreadArguments1201Test implements Opcodes {
    private static final String KEY = "guns/client/HoldKey", CI = "org/spongepowered/asm/mixin/injection/callback/CallbackInfo";
    private static final String OLD = "Lforge/event/TickEvent$ClientTickEvent;", NOW = "Lnet/neoforged/neoforge/client/event/ClientTickEvent$Post;";
    @TempDir Path dir;

    @BeforeEach
    void nativeBuild() throws Exception {
        ClassWriter w = new ClassWriter(0);
        w.visit(V21, ACC_PUBLIC, KEY, null, "java/lang/Object", null);
        for (String desc : new String[] {"onHold(" + NOW + ")V", "onPress(" + OLD + ")V", "onTurn(" + NOW + ")V", "onTurn(I)V", "onGrow(" + OLD + "I)V"}) {
            var m = w.visitMethod(ACC_PUBLIC | ACC_STATIC, desc.substring(0, desc.indexOf('(')), desc.substring(desc.indexOf('(')), null, null);
            m.visitCode();
            m.visitInsn(RETURN);
            m.visitMaxs(0, 1);
            m.visitEnd();
        }
        w.visitEnd();
        Path jar = dir.resolve("guns.jar");
        try (JarOutputStream out = new JarOutputStream(Files.newOutputStream(jar))) {
            out.putNextEntry(new JarEntry(KEY + ".class"));
            out.write(w.toByteArray());
            out.closeEntry();
        }
        NativeClasses1201.setJars(List.of(jar));
    }

    @AfterEach
    void noNativeBuild() {
        NativeClasses1201.setJars(List.of());
    }

    private static MethodNode hook(ClassNode n, String target, boolean readsTheEvent) {
        n.name = "mod/mixin/HoldKeyMixin";
        MethodNode m = new MethodNode(ACC_PRIVATE | ACC_STATIC, "cancel", "(" + OLD + "L" + CI + ";)V", null, null);
        AnnotationNode inject = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/Inject;");
        inject.values = new ArrayList<>(List.of("method", new ArrayList<>(List.of(target)), "cancellable", true));
        m.visibleAnnotations = new ArrayList<>(List.of(inject));
        if (readsTheEvent) {
            m.instructions.add(new VarInsnNode(ALOAD, 0));
            m.instructions.add(new InsnNode(POP));
        }
        m.instructions.add(new VarInsnNode(ALOAD, 1));
        m.instructions.add(new MethodInsnNode(INVOKEVIRTUAL, CI, "cancel", "()V", false));
        m.instructions.add(new InsnNode(RETURN));
        m.maxStack = 1;
        m.maxLocals = 2;
        n.methods.add(m);
        return m;
    }

    @Test
    void anUnreadEventOfAnotherTypeIsLeftOut() throws Exception {
        ClassNode n = new ClassNode();
        MethodNode m = hook(n, "onHold", false);
        assertEquals(1, UnreadArguments1201.apply(n, KEY));
        assertEquals("(L" + CI + ";)V", m.desc);
        new Analyzer<>(new BasicVerifier()).analyze(n.name, m);
        assertEquals(0, ((VarInsnNode) m.instructions.getFirst()).var);
    }

    @Test
    void aHookThatFitsOrReadsTheEventStays() {
        ClassNode n = new ClassNode();
        MethodNode fits = hook(n, "onPress", false), reads = hook(n, "onHold", true), gone = hook(n, "onRelease", false);
        assertEquals(0, UnreadArguments1201.apply(n, KEY));
        assertEquals(0, UnreadArguments1201.apply(n, "guns/client/TranslatedKey"), "no native build of the class");
        for (MethodNode m : List.of(fits, reads, gone)) assertEquals("(" + OLD + "L" + CI + ";)V", m.desc);
    }

    @Test
    void theSelectorNamesTheMethodAlone() {
        ClassNode n = new ClassNode();
        MethodNode old = hook(n, "L" + KEY + ";onHold(" + OLD + ")V", false), grown = hook(n, "onGrow", false), several = hook(n, "onTurn", false);
        assertEquals(2, UnreadArguments1201.apply(n, KEY));
        assertEquals(List.of("L" + KEY + ";onHold"), InjectorCopy.selectors(old.visibleAnnotations.get(0)));
        assertEquals(List.of("onGrow"), InjectorCopy.selectors(grown.visibleAnnotations.get(0)), "the native descriptor would be read as 1.20.1's by the passes after this");
        assertEquals("(" + OLD + "L" + CI + ";)V", several.desc, "two native methods of the name: which one is meant is not known");
    }
}
