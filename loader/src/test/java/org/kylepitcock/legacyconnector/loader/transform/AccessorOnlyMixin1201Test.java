package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

/** A side-by-side copy beside its native build keeps its accessor mixins (its own code calls them) and drops every mixin that changes code. */
class AccessorOnlyMixin1201Test {
    private static byte[] mixin(boolean isInterface, String... methodAnnotations) {
        ClassWriter cw = new ClassWriter(0);
        int access = Opcodes.ACC_PUBLIC | (isInterface ? Opcodes.ACC_INTERFACE | Opcodes.ACC_ABSTRACT : 0);
        cw.visit(Opcodes.V17, access, "lib/mixin/SomeMixin", null, "java/lang/Object", null);
        cw.visitAnnotation("Lorg/spongepowered/asm/mixin/Mixin;", false).visitEnd();
        int i = 0;
        for (String desc : methodAnnotations) {
            MethodVisitor mv = cw.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_ABSTRACT, "m" + i++, "()Z", null, null);
            mv.visitAnnotation(desc, true).visitEnd();
            mv.visitEnd();
        }
        cw.visitEnd();
        return cw.toByteArray();
    }

    @Test
    void accessorsAndInvokersAreKept() {
        assertTrue(Forge1201Transformer.accessorOnly(mixin(true, "Lorg/spongepowered/asm/mixin/gen/Accessor;", "Lorg/spongepowered/asm/mixin/gen/Invoker;")));
    }

    @Test
    void anythingElseIsLeftOut() {
        assertFalse(Forge1201Transformer.accessorOnly(mixin(true, "Lorg/spongepowered/asm/mixin/gen/Accessor;", "Lorg/spongepowered/asm/mixin/injection/Inject;")));
        assertFalse(Forge1201Transformer.accessorOnly(mixin(false, "Lorg/spongepowered/asm/mixin/gen/Accessor;")));
        assertFalse(Forge1201Transformer.accessorOnly(mixin(true)));
        assertFalse(Forge1201Transformer.accessorOnly(null));
    }
}
