package org.kylepitcock.legacyconnector.v1_18_2.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.contents.PlainTextContents;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

/**
 * Issue 659: a mod's own text component that implemented 1.16's {@code IFormattableTextComponent} runs as a subclass of {@link LegacyMutableComponent1182}
 * (forward stage B adopts it). The class here is what the loader makes of a delegating wrapper (Ripples of the Past's {@code JojoTextComponentWrapper}):
 * it loads and verifies, its own methods answer, and the component's contents follow its 1.16 {@code getContents()}.
 */
class LegacyMutableComponent1182Test implements Opcodes {
    private static final String SELF = "test/mod/TextWrapper";
    private static final String ADAPTER = "org/kylepitcock/legacyconnector/v1_18_2/migrate/LegacyMutableComponent1182";
    private static final String MUTABLE = "net/minecraft/network/chat/MutableComponent";
    private static final String COMPONENT = "net/minecraft/network/chat/Component";

    /** {@code class TextWrapper extends adapter { final MutableComponent inner; ... delegating methods, copy() = new TextWrapper(inner.copy()) }} */
    private static byte[] wrapper() {
        ClassWriter cw = new ClassWriter(ClassWriter.COMPUTE_FRAMES | ClassWriter.COMPUTE_MAXS);
        cw.visit(V17, ACC_PUBLIC, SELF, null, ADAPTER, null);
        cw.visitField(ACC_PRIVATE | ACC_FINAL, "inner", "L" + MUTABLE + ";", null, null).visitEnd();
        MethodVisitor m = cw.visitMethod(ACC_PUBLIC, "<init>", "(L" + MUTABLE + ";)V", null, null);
        m.visitCode();
        m.visitVarInsn(ALOAD, 0);
        m.visitMethodInsn(INVOKESPECIAL, ADAPTER, "<init>", "()V", false);
        m.visitVarInsn(ALOAD, 0);
        m.visitVarInsn(ALOAD, 1);
        m.visitFieldInsn(PUTFIELD, SELF, "inner", "L" + MUTABLE + ";");
        m.visitInsn(RETURN);
        m.visitMaxs(0, 0);
        m.visitEnd();
        delegate(cw, "getSiblings", "()Ljava/util/List;");
        delegate(cw, "getStyle", "()Lnet/minecraft/network/chat/Style;");
        delegate(cw, "getVisualOrderText", "()Lnet/minecraft/util/FormattedCharSequence;");
        // 1.16 getContents(): the wrapped component's own text (the loader sends the call to Chat1182.contents)
        m = cw.visitMethod(ACC_PUBLIC, "getContents", "()Ljava/lang/String;", null, null);
        m.visitCode();
        m.visitVarInsn(ALOAD, 0);
        m.visitFieldInsn(GETFIELD, SELF, "inner", "L" + MUTABLE + ";");
        m.visitMethodInsn(INVOKESTATIC, "org/kylepitcock/legacyconnector/v1_18_2/migrate/Chat1182", "contents", "(L" + COMPONENT + ";)Ljava/lang/String;", false);
        m.visitInsn(ARETURN);
        m.visitMaxs(0, 0);
        m.visitEnd();
        // copy(): a new wrapper, returned as a MutableComponent (what failed to verify before the class had a component super class)
        m = cw.visitMethod(ACC_PUBLIC, "copy", "()L" + MUTABLE + ";", null, null);
        m.visitCode();
        m.visitTypeInsn(NEW, SELF);
        m.visitInsn(DUP);
        m.visitVarInsn(ALOAD, 0);
        m.visitFieldInsn(GETFIELD, SELF, "inner", "L" + MUTABLE + ";");
        m.visitMethodInsn(INVOKEVIRTUAL, MUTABLE, "copy", "()L" + MUTABLE + ";", false);
        m.visitMethodInsn(INVOKESPECIAL, SELF, "<init>", "(L" + MUTABLE + ";)V", false);
        m.visitInsn(ARETURN);
        m.visitMaxs(0, 0);
        m.visitEnd();
        cw.visitEnd();
        return cw.toByteArray();
    }

    private static void delegate(ClassWriter cw, String name, String desc) {
        MethodVisitor m = cw.visitMethod(ACC_PUBLIC, name, desc, null, null);
        m.visitCode();
        m.visitVarInsn(ALOAD, 0);
        m.visitFieldInsn(GETFIELD, SELF, "inner", "L" + MUTABLE + ";");
        m.visitMethodInsn(INVOKEVIRTUAL, MUTABLE, name, desc, false);
        m.visitInsn(ARETURN);
        m.visitMaxs(0, 0);
        m.visitEnd();
    }

    private static Class<?> load() {
        byte[] bytes = wrapper();
        return new ClassLoader(LegacyMutableComponent1182Test.class.getClassLoader()) {
            Class<?> make() {
                return defineClass(SELF.replace('/', '.'), bytes, 0, bytes.length);
            }
        }.make();
    }

    @Test
    void anAdoptedWrapperIsAComponentThatAnswersWithTheModsOwnMethods() throws Exception {
        Class<?> type = load();
        MutableComponent inner = Component.literal("Stand").append(Component.literal(" arrow"));
        MutableComponent wrapper = (MutableComponent) type.getConstructor(MutableComponent.class).newInstance(inner);

        assertEquals("Stand arrow", wrapper.getString(), "drawn and read through the wrapped component's siblings");
        assertEquals(PlainTextContents.create("Stand"), wrapper.getContents(), "its contents are its 1.16 getContents() text");
        assertEquals("Stand", Chat1182.contents(wrapper));
        Component copy = wrapper.copy();
        assertInstanceOf(type, copy);
        assertNotSame(wrapper, copy);
        assertEquals("Stand arrow", copy.getString());
        assertNotEquals(wrapper, copy, "identity equality, as the 1.16 class had");
        assertEquals(wrapper, wrapper);
    }
}
