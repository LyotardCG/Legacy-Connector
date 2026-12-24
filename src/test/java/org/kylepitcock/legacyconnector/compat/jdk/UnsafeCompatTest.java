package org.kylepitcock.legacyconnector.compat.jdk;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;

/** The Unsafe methods the JDK removed, as legacy mods' bundled class generators call them (Valkyrien Skies' Objenesis). */
class UnsafeCompatTest {
    private static byte[] emptyClass(String internalName) {
        ClassWriter cw = new ClassWriter(0);
        cw.visit(Opcodes.V1_8, Opcodes.ACC_PUBLIC | Opcodes.ACC_SUPER, internalName, null, "java/lang/Object", null);
        cw.visitEnd();
        return cw.toByteArray();
    }

    @Test void defineClassDefinesInTheGivenLoader() {
        ClassLoader loader = new ClassLoader(getClass().getClassLoader()) {};
        byte[] bytes = emptyClass("t/unsafe/Generated");
        Class<?> c = UnsafeCompat.defineClass(null, "t.unsafe.Generated", bytes, 0, bytes.length, loader, null);
        assertEquals("t.unsafe.Generated", c.getName());
        assertSame(loader, c.getClassLoader());
        assertThrows(UnsupportedOperationException.class, () -> UnsafeCompat.defineClass(null, "t.unsafe.Boot", bytes, 0, bytes.length, null, null));
    }

    @Test void defineAnonymousClassIsAHiddenClassOfTheHost() {
        byte[] bytes = emptyClass("org/kylepitcock/legacyconnector/compat/jdk/UnsafeCompatTest$Anon");
        Class<?> c = UnsafeCompat.defineAnonymousClass(null, UnsafeCompatTest.class, bytes, null);
        assertTrue(c.isHidden());
        assertSame(UnsafeCompatTest.class.getClassLoader(), c.getClassLoader());
    }
}
