package org.kylebeep.legacyconnector.compat.tinkers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;

/** A trait class with a method that names a class of an absent mod: its hooks still run, through the interface that declares them. */
class LegacyTraitLookupTest {
    public interface Hooks {
        int onHit(int damage);
    }

    @Test
    void hookOfAClassThatCannotListItsMethods() throws Exception {
        Object trait = trait();
        assertThrows(NoClassDefFoundError.class, () -> trait.getClass().getMethods());
        assertEquals(7, LegacyTraits1122.find(trait.getClass(), "onHit", 1).invoke(trait, 7));
        assertEquals(null, LegacyTraits1122.find(trait.getClass(), "absent", 1));
    }

    private static Object trait() throws Exception {
        ClassWriter cw = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        cw.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, "test/ArmourTrait", null, "java/lang/Object", new String[] {Hooks.class.getName().replace('.', '/')});
        var init = cw.visitMethod(Opcodes.ACC_PUBLIC, "<init>", "()V", null, null);
        init.visitVarInsn(Opcodes.ALOAD, 0);
        init.visitMethodInsn(Opcodes.INVOKESPECIAL, "java/lang/Object", "<init>", "()V", false);
        init.visitInsn(Opcodes.RETURN);
        init.visitMaxs(0, 0);
        var hit = cw.visitMethod(Opcodes.ACC_PUBLIC, "onHit", "(I)I", null, null);
        hit.visitVarInsn(Opcodes.ILOAD, 1);
        hit.visitInsn(Opcodes.IRETURN);
        hit.visitMaxs(0, 0);
        var armour = cw.visitMethod(Opcodes.ACC_PUBLIC, "armour", "(Labsent/ArmourMod;)V", null, null);
        armour.visitInsn(Opcodes.RETURN);
        armour.visitMaxs(0, 0);
        byte[] bytes = cw.toByteArray();
        return new ClassLoader(LegacyTraitLookupTest.class.getClassLoader()) {
            Class<?> define() {
                return defineClass("test.ArmourTrait", bytes, 0, bytes.length);
            }
        }.define().getConstructor().newInstance();
    }
}
