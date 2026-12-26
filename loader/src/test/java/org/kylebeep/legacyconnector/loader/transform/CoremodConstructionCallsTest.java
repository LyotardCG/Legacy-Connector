package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Label;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;

/** A mod that registers an interface for another mod's class with a transformer while it is constructed: the transformer must know it before the first class. */
class CoremodConstructionCallsTest {
    private static final String WORKER = CoremodConstructionCallsTest.class.getName().replace('.', '/') + "$Worker";
    private static final String EVENT = "(Lcpw/mods/fml/common/event/FMLConstructionEvent;)V";
    private static final String TWO = "(Ljava/lang/String;Ljava/lang/String;)V";

    /** The transformer's side. */
    public static final class Worker {
        static final List<String> SEEN = new ArrayList<>();

        public static void register(String target, String type) {
            SEEN.add(target + "+" + type);
        }

        static void many(boolean a, int b, long c, String d) {
            SEEN.add(a + " " + b + " " + c + " " + d);
        }

        public boolean work(ClassNode node) {
            return false;
        }
    }

    private static byte[] mod(String handlerDesc, Consumer<MethodVisitor> body) {
        ClassWriter w = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        w.visit(Opcodes.V1_6, Opcodes.ACC_PUBLIC, "test/Mod", null, "java/lang/Object", null);
        MethodVisitor m = w.visitMethod(Opcodes.ACC_PUBLIC, "construct", handlerDesc, null, null);
        m.visitCode();
        body.accept(m);
        m.visitInsn(Opcodes.RETURN);
        m.visitMaxs(0, 0);
        m.visitEnd();
        w.visitEnd();
        return w.toByteArray();
    }

    private static void register(MethodVisitor m, String target) {
        m.visitLdcInsn(target);
        m.visitLdcInsn("api/Gear");
        m.visitMethodInsn(Opcodes.INVOKESTATIC, WORKER, "register", TWO, false);
    }

    private static void ask(MethodVisitor m, String id) {
        m.visitLdcInsn(id);
        m.visitMethodInsn(Opcodes.INVOKESTATIC, "cpw/mods/fml/common/Loader", "isModLoaded", "(Ljava/lang/String;)Z", false);
    }

    private static byte[] file(String name) {
        try (var in = CoremodConstructionCallsTest.class.getClassLoader().getResourceAsStream(name + ".class")) {
            return in == null ? null : in.readAllBytes();
        } catch (java.io.IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    }

    private static List<String> targets(byte[] mod, String... ids) {
        return CoremodConstructionCalls.read(mod, Set.of(ids), CoremodConstructionCallsTest::file).stream().map(c -> (String) c.args().get(0)).toList();
    }

    /** Kotlin's null check of the parameter, {@code if (!Loader.isModLoaded("Magic")) return}, then the registrations. */
    @Test
    void registrationsBehindALoadedModAreFound() {
        byte[] mod = mod(EVENT, m -> {
            m.visitVarInsn(Opcodes.ALOAD, 1);
            m.visitLdcInsn("e");
            m.visitMethodInsn(Opcodes.INVOKESTATIC, "kotlin/jvm/internal/Intrinsics", "checkNotNullParameter", "(Ljava/lang/Object;Ljava/lang/String;)V", false);
            ask(m, "Magic");
            Label go = new Label();
            m.visitJumpInsn(Opcodes.IFNE, go);
            m.visitInsn(Opcodes.RETURN);
            m.visitLabel(go);
            register(m, "other/HelmA");
            register(m, "other/HelmB");
        });
        assertEquals(List.of("other/HelmA", "other/HelmB"), targets(mod, "Magic", "Other"));
        assertEquals(List.of(), targets(mod, "Other"), "FML would have answered that the mod is missing");
        assertEquals(List.of(), targets(mod, "magic"), "ids are compared as FML did, with their case");
    }

    @Test
    void codeAfterABranchThatIsNotKnownIsLeftAlone() {
        byte[] mod = mod(EVENT, m -> {
            register(m, "other/First");
            m.visitMethodInsn(Opcodes.INVOKESTATIC, "test/Config", "enabled", "()Z", false);
            Label off = new Label();
            m.visitJumpInsn(Opcodes.IFEQ, off);
            register(m, "other/Second");
            m.visitLabel(off);
        });
        assertEquals(List.of("other/First"), targets(mod));
    }

    @Test
    void onlyConstructionHandlersConstantsAndClassPatchersCount() {
        assertEquals(List.of(), targets(mod("(Lcpw/mods/fml/common/event/FMLInitializationEvent;)V", m -> register(m, "other/Late"))));
        assertEquals(List.of(), targets(mod(EVENT, m -> {
            m.visitMethodInsn(Opcodes.INVOKESTATIC, "test/Config", "target", "()Ljava/lang/String;", false);
            m.visitLdcInsn("api/Gear");
            m.visitMethodInsn(Opcodes.INVOKESTATIC, WORKER, "register", TWO, false);
        })), "an argument that is not a constant");
        assertEquals(List.of(), targets(mod(EVENT, m -> {
            m.visitLdcInsn("a");
            m.visitLdcInsn("b");
            m.visitMethodInsn(Opcodes.INVOKESTATIC, "test/Registry", "register", TWO, false);
        })), "a class that patches nothing");
        assertTrue(CoremodConstructionCalls.patchesClasses(file(WORKER)));
        assertFalse(CoremodConstructionCalls.patchesClasses(file("org/kylebeep/legacyconnector/loader/LegacyModDecl")));
        assertFalse(CoremodConstructionCalls.patchesClasses(null));
    }

    /** Hook libraries register their second transformer from a hook into FML's loader, which never runs here. */
    @Test
    void hooksIntoFmlsLoaderAreRecognised() {
        int hook = Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC;
        assertTrue(LegacyCoreModTransformers.loaderHook(hook | Opcodes.ACC_VARARGS, "injectData", "(Lcpw/mods/fml/common/Loader;[Ljava/lang/Object;)V"));
        assertTrue(LegacyCoreModTransformers.loaderHook(hook, "injectData", "(Lnet/minecraftforge/fml/common/Loader;[Ljava/lang/Object;)V"));
        assertFalse(LegacyCoreModTransformers.loaderHook(Opcodes.ACC_PUBLIC, "injectData", "(Ljava/util/Map;)V"), "the plugin's own injectData");
        assertFalse(LegacyCoreModTransformers.loaderHook(hook, "other", "(Lcpw/mods/fml/common/Loader;)V"));
    }

    @Test
    void callsAreMadeOnTheLoadersClass() throws Exception {
        byte[] mod = mod(EVENT, m -> {
            register(m, "other/Helm");
            m.visitInsn(Opcodes.ICONST_1);
            m.visitIntInsn(Opcodes.BIPUSH, 42);
            m.visitInsn(Opcodes.LCONST_1);
            m.visitLdcInsn("x");
            m.visitMethodInsn(Opcodes.INVOKESTATIC, WORKER, "many", "(ZIJLjava/lang/String;)V", false);
        });
        Worker.SEEN.clear();
        for (var c : CoremodConstructionCalls.read(mod, Set.of(), CoremodConstructionCallsTest::file)) c.replay(getClass().getClassLoader());
        assertEquals(List.of("other/Helm+api/Gear", "true 42 1 x"), Worker.SEEN);
    }
}
