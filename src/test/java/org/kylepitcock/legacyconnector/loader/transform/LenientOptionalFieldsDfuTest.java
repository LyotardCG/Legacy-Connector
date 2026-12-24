package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.MapCodec;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * A legacy call of {@code Codec.INT.optionalFieldOf(name[, default])} (owner {@code PrimitiveCodec}, as javac writes it), translated by
 * {@link LenientOptionalFields1201} and run on the game's real DataFixerUpper: a value that fails to parse reads as absent / the default, as in DFU 4-6.
 * The untranslated twin shows the strict 1.21.1 behaviour the translation avoids.
 */
class LenientOptionalFieldsDfuTest {
    private static final String PRIMITIVE = "com/mojang/serialization/codecs/PrimitiveCodec";

    /** A class with {@code static MapCodec one()} = INT.optionalFieldOf("n") and {@code static MapCodec def()} = INT.optionalFieldOf("n", 7). */
    private static Class<?> legacy(boolean translate) throws Exception {
        ClassNode c = new ClassNode();
        c.version = Opcodes.V17;
        c.access = Opcodes.ACC_PUBLIC;
        c.name = "lcdfu/Legacy" + (translate ? "Translated" : "Strict");
        c.superName = "java/lang/Object";
        for (boolean withDefault : new boolean[] {false, true}) {
            MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, withDefault ? "def" : "one", "()Lcom/mojang/serialization/MapCodec;", null, null);
            m.instructions.add(new FieldInsnNode(Opcodes.GETSTATIC, "com/mojang/serialization/Codec", "INT", "L" + PRIMITIVE + ";"));
            m.instructions.add(new LdcInsnNode("n"));
            String desc = "(Ljava/lang/String;)Lcom/mojang/serialization/MapCodec;";
            if (withDefault) {
                m.instructions.add(new LdcInsnNode(7));
                m.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "java/lang/Integer", "valueOf", "(I)Ljava/lang/Integer;", false));
                desc = "(Ljava/lang/String;Ljava/lang/Object;)Lcom/mojang/serialization/MapCodec;";
            }
            m.instructions.add(new MethodInsnNode(Opcodes.INVOKEINTERFACE, PRIMITIVE, "optionalFieldOf", desc, true));
            m.instructions.add(new InsnNode(Opcodes.ARETURN));
            c.methods.add(m);
        }
        if (translate) assertEquals(2, LenientOptionalFields1201.apply(c, new Mc1201Hierarchy(), Set.of()));
        ClassWriter w = new ClassWriter(ClassWriter.COMPUTE_FRAMES | ClassWriter.COMPUTE_MAXS);
        c.accept(w);
        byte[] bytes = w.toByteArray();
        return new ClassLoader(LenientOptionalFieldsDfuTest.class.getClassLoader()) {
            Class<?> define() {
                return defineClass(null, bytes, 0, bytes.length);
            }
        }.define();
    }

    private static JsonObject bad() {
        JsonObject o = new JsonObject();
        o.add("n", new JsonPrimitive("not a number"));
        return o;
    }

    private static <A> com.mojang.serialization.DataResult<A> decode(Class<?> c, String method) throws Exception {
        @SuppressWarnings("unchecked")
        MapCodec<A> codec = (MapCodec<A>) c.getMethod(method).invoke(null);
        return codec.codec().parse(JsonOps.INSTANCE, bad());
    }

    @Test
    void aTranslatedCallReadsABadValueAsAbsentOrTheDefault() throws Exception {
        Class<?> t = legacy(true);
        assertEquals(Optional.of(Optional.empty()), decode(t, "one").result());
        assertEquals(Optional.of(7), decode(t, "def").result());
        // a good value still reads, and the default is still left out when encoding (DFU 4-6 did the same)
        JsonObject good = new JsonObject();
        good.add("n", new JsonPrimitive(3));
        @SuppressWarnings("unchecked")
        MapCodec<Integer> def = (MapCodec<Integer>) t.getMethod("def").invoke(null);
        assertEquals(Optional.of(3), def.codec().parse(JsonOps.INSTANCE, good).result());
        assertEquals(Optional.of(new JsonObject()), def.codec().encodeStart(JsonOps.INSTANCE, 7).result());
    }

    @Test
    void untranslatedTheSameCallFailsTheDecodeOn121() throws Exception {
        Class<?> s = legacy(false);
        assertTrue(decode(s, "one").error().isPresent());
        assertTrue(decode(s, "def").error().isPresent());
    }

    @Test
    void theStaticFormIsLenientToo() {
        var codec = Codec.optionalField("n", Codec.INT, true).codec();
        assertEquals(Optional.of(Optional.empty()), codec.parse(JsonOps.INSTANCE, bad()).result());
    }
}
