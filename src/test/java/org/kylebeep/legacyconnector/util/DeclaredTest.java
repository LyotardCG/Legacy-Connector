package org.kylebeep.legacyconnector.util;

import static org.junit.jupiter.api.Assertions.*;

import java.lang.invoke.MethodType;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.v1_20_1.migrate.OwnMethods1201;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Label;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.transformer.throwables.MixinTransformerError;

/** A mod's block entity that names a screen in one method; on a dedicated server Mixin gives up on that screen with an error of its own. */
class DeclaredTest {
    /** Loads the mod's class; for the screen it throws what the test asks for, and counts how often it was asked. */
    static final class Mod extends ClassLoader {
        final Error onScreen;
        int asked;

        Mod(Error onScreen) {
            super(DeclaredTest.class.getClassLoader());
            this.onScreen = onScreen;
        }

        @Override
        protected Class<?> findClass(String name) throws ClassNotFoundException {
            if (name.equals("testmod.Screen")) {
                asked++;
                throw onScreen;
            }
            if (!name.equals("testmod.Tile")) throw new ClassNotFoundException(name);
            byte[] b = tile();
            return defineClass(name, b, 0, b.length);
        }

        @Override
        public java.io.InputStream getResourceAsStream(String name) {
            return name.equals("testmod/Tile.class") ? new java.io.ByteArrayInputStream(tile()) : super.getResourceAsStream(name);
        }

        private static byte[] tile() {
            ClassWriter cw = new ClassWriter(0);
            cw.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, "testmod/Tile", null, "java/lang/Object", null);
            MethodVisitor init = cw.visitMethod(Opcodes.ACC_PUBLIC, "<init>", "()V", null, null);
            init.visitCode();
            init.visitVarInsn(Opcodes.ALOAD, 0);
            init.visitMethodInsn(Opcodes.INVOKESPECIAL, "java/lang/Object", "<init>", "()V", false);
            init.visitInsn(Opcodes.RETURN);
            init.visitMaxs(1, 1);
            init.visitEnd();
            MethodVisitor id = cw.visitMethod(Opcodes.ACC_PUBLIC, "id", "()I", null, null);
            id.visitCode();
            id.visitLabel(new Label());
            id.visitIntInsn(Opcodes.BIPUSH, 7);
            id.visitInsn(Opcodes.IRETURN);
            id.visitMaxs(1, 1);
            id.visitEnd();
            MethodVisitor open = cw.visitMethod(Opcodes.ACC_PRIVATE, "open", "(Ltestmod/Screen;)V", null, null);
            open.visitCode();
            open.visitInsn(Opcodes.RETURN);
            open.visitMaxs(0, 2);
            open.visitEnd();
            cw.visitEnd();
            return cw.toByteArray();
        }
    }

    private static Error mixinGaveUp() {
        return new MixinTransformerError("An unexpected critical error was encountered", new RuntimeException("Attach error"));
    }

    @Test
    void mixinsErrorIsAnUnloadableType() throws Exception {
        Error mixin = mixinGaveUp();
        Class<?> tile = new Mod(mixin).loadClass("testmod.Tile");
        assertThrows(MixinTransformerError.class, () -> tile.getDeclaredMethod("id"), "what the plain question does");
        assertSame(mixin, assertThrows(NoClassDefFoundError.class, () -> Declared.method(tile, "id")).getCause());
        assertThrows(NoClassDefFoundError.class, () -> Declared.methods(tile));
    }

    @Test
    void theAskedMethodIsStillFound() throws Exception {
        Mod mod = new Mod(mixinGaveUp());
        Class<?> tile = mod.loadClass("testmod.Tile");
        var id = OwnMethods1201.declared(tile, "id", int.class);
        assertNotNull(id);
        assertEquals(7, OwnMethods1201.invoke(id, tile.getConstructor().newInstance()));
        assertNull(OwnMethods1201.declared(tile, "missing", int.class));
        assertTrue(OwnMethods.declares(tile, "id"));
        assertEquals(2, OwnMethods.of(tile).size());
    }

    @Test
    void theFallbackDoesNotAskForTheScreenAgain() throws Exception {
        Mod mod = new Mod(mixinGaveUp());
        Class<?> tile = mod.loadClass("testmod.Tile");
        assertNotNull(OwnMethods1201.resolved(tile, "id", MethodType.methodType(int.class)));
        assertEquals(0, mod.asked);
    }

    @Test
    void aMethodThatTakesTheScreenItselfIsNotReached() throws Exception {
        Class<?> tile = new Mod(mixinGaveUp()).loadClass("testmod.Tile");
        assertNull(OwnMethods.own(tile, s -> s.name().equals("open")));
    }

    @Test
    void otherErrorsPass() throws Exception {
        for (Error e : new Error[] {new OutOfMemoryError(), new StackOverflowError(), new ThreadDeath()}) {
            Class<?> tile = new Mod(e).loadClass("testmod.Tile");
            assertSame(e, assertThrows(e.getClass(), () -> OwnMethods1201.declared(tile, "id", int.class)));
        }
    }
}
