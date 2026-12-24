package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.AnnotationVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

/** Handlers of a dropped mixin into a 1.20.1 loot Serializer are listed for the runtime's loot codecs; a live mixin or another target is not. */
class LootSerializerMixins1201Test {
    private static final String FN = "net/minecraft/world/level/storage/loot/functions/SomeFunction";
    private static final String SERIALIZE = "serialize(Lcom/google/gson/JsonObject;L" + FN + ";Lcom/google/gson/JsonSerializationContext;)V";
    private static final String DESERIALIZE = "deserialize(Lcom/google/gson/JsonObject;Lcom/google/gson/JsonDeserializationContext;"
            + "[Lnet/minecraft/world/level/storage/loot/predicates/LootItemCondition;)L" + FN + ";";
    private static final String SAVE_DESC = "(Lcom/google/gson/JsonObject;L" + FN
            + ";Lcom/google/gson/JsonSerializationContext;Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;)V";
    private static final String READ_DESC = "(L" + FN + ";Lcom/google/gson/JsonObject;Lcom/google/gson/JsonDeserializationContext;"
            + "[Lnet/minecraft/world/level/storage/loot/predicates/LootItemCondition;)L" + FN + ";";

    private static byte[] handlers(boolean stillMixin, String saveSelector, String readSelector) {
        ClassWriter cw = new ClassWriter(0);
        cw.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, "lib/mixin/FunctionSerializerMixin", null, "java/lang/Object", null);
        if (stillMixin) cw.visitAnnotation("Lorg/spongepowered/asm/mixin/Mixin;", false).visitEnd();
        method(cw, "saveExtra", SAVE_DESC, "Lorg/spongepowered/asm/mixin/injection/Inject;", saveSelector);
        method(cw, "readExtra", READ_DESC, "Lcom/llamalad7/mixinextras/injector/ModifyReturnValue;", readSelector);
        cw.visitEnd();
        return cw.toByteArray();
    }

    private static void method(ClassWriter cw, String name, String desc, String annotation, String selector) {
        MethodVisitor mv = cw.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_ABSTRACT, name, desc, null, null);
        AnnotationVisitor av = mv.visitAnnotation(annotation, true);
        AnnotationVisitor methods = av.visitArray("method");
        methods.visit(null, selector);
        methods.visitEnd();
        av.visitEnd();
        mv.visitEnd();
    }

    private static byte[] apply(byte[] handlerClass) {
        return LootSerializerMixins1201.apply(new java.util.HashMap<>(java.util.Map.of("lib/mixin/FunctionSerializerMixin.class", handlerClass)));
    }

    @Test
    void aDroppedSerializerMixinListsItsSaveAndReadHandlers() {
        java.util.Map<String, byte[]> classes = new java.util.HashMap<>(java.util.Map.of("lib/mixin/FunctionSerializerMixin.class", handlers(false, SERIALIZE, DESERIALIZE)));
        byte[] list = LootSerializerMixins1201.apply(classes);
        String fn = FN.replace('/', '.');
        assertEquals("lib.mixin_lchooks.FunctionSerializerMixin\treadExtra\t" + READ_DESC + "\tread\t" + fn + "\n"
                + "lib.mixin_lchooks.FunctionSerializerMixin\tsaveExtra\t" + SAVE_DESC + "\tsave\t" + fn + "\n", new String(list, StandardCharsets.UTF_8));
        // the copy outside the mixin package, which Mixin would refuse to load
        org.junit.jupiter.api.Assertions.assertEquals("lib/mixin_lchooks/FunctionSerializerMixin",
                new org.objectweb.asm.ClassReader(classes.get("lib/mixin_lchooks/FunctionSerializerMixin.class")).getClassName());
    }

    @Test
    void aSelectorWithoutDescriptorTakesTheLootClassFromTheHandler() {
        byte[] list = apply(handlers(false, "serialize", "deserialize"));
        assertEquals(2, new String(list, StandardCharsets.UTF_8).lines().count());
    }

    @Test
    void aMixinThatStillAppliesOrAnotherMethodIsNotListed() {
        assertNull(apply(handlers(true, SERIALIZE, DESERIALIZE)));
        assertNull(apply(handlers(false, "write(Lcom/google/gson/JsonObject;)V", "tick()V")));
    }
}
