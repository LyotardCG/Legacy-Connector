package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/** Which optionalFieldOf calls become the lenient form: DFU codecs and classes that are codecs, nothing else (shapes from the ATM6-9 jars). */
class LenientOptionalFields1201Test {
    private static final String ONE = "(Ljava/lang/String;)Lcom/mojang/serialization/MapCodec;";
    private static final String DEF = "(Ljava/lang/String;Ljava/lang/Object;)Lcom/mojang/serialization/MapCodec;";

    private static MethodInsnNode call(int op, String owner, String name, String desc) {
        return new MethodInsnNode(op, owner, name, desc, op == Opcodes.INVOKEINTERFACE);
    }

    private static ClassNode modCodec(String name, boolean ownOptionalFieldOf) {
        ClassNode c = new ClassNode();
        c.version = Opcodes.V17;
        c.access = Opcodes.ACC_PUBLIC;
        c.name = name;
        c.superName = "java/lang/Object";
        c.interfaces.add(LenientOptionalFields1201.CODEC);
        if (ownOptionalFieldOf) c.methods.add(new MethodNode(Opcodes.ACC_PUBLIC, "optionalFieldOf", ONE, null, null));
        return c;
    }

    @Test
    void dfuCodecsAndCodecClassesQualify() {
        Mc1201Hierarchy h = new Mc1201Hierarchy().add(modCodec("m/TagAndListSetCodec", false));
        assertTrue(LenientOptionalFields1201.qualifies(call(Opcodes.INVOKEINTERFACE, "com/mojang/serialization/Codec", "optionalFieldOf", ONE), h, Set.of()));
        assertTrue(LenientOptionalFields1201.qualifies(call(Opcodes.INVOKEINTERFACE, "com/mojang/serialization/codecs/PrimitiveCodec", "optionalFieldOf", DEF), h, Set.of()));
        assertTrue(LenientOptionalFields1201.qualifies(call(Opcodes.INVOKEVIRTUAL, "com/mojang/serialization/codecs/UnboundedMapCodec", "optionalFieldOf", DEF), h, Set.of()));
        assertTrue(LenientOptionalFields1201.qualifies(call(Opcodes.INVOKEVIRTUAL, "net/minecraft/util/StringRepresentable$EnumCodec", "optionalFieldOf", ONE), h, Set.of()),
                "a game class that is a codec (through the 1.21.1 class tree)");
        assertTrue(LenientOptionalFields1201.qualifies(call(Opcodes.INVOKEVIRTUAL, "m/TagAndListSetCodec", "optionalFieldOf", ONE), h, Set.of()), "a mod's codec class");
        assertTrue(LenientOptionalFields1201.qualifies(call(Opcodes.INVOKEINTERFACE, "com/mojang/serialization/Codec", "optionalFieldOf",
                "(Ljava/lang/String;Lcom/mojang/serialization/Lifecycle;Ljava/lang/Object;Lcom/mojang/serialization/Lifecycle;)Lcom/mojang/serialization/MapCodec;"), h, Set.of()));
    }

    @Test
    void lookAlikesRowsAndOwnOverridesStay() {
        Mc1201Hierarchy h = new Mc1201Hierarchy().add(modCodec("m/OwnCodec", true));
        // a byte codec's optionalFieldOf(Function), a static helper's optionalFieldOf(Codec, String): other shapes
        assertFalse(LenientOptionalFields1201.qualifies(call(Opcodes.INVOKEINTERFACE, "com/teamresourceful/bytecodecs/base/ByteCodec", "optionalFieldOf",
                "(Ljava/util/function/Function;)Lcom/teamresourceful/bytecodecs/base/ObjectEntryByteCodec;"), h, Set.of()));
        assertFalse(LenientOptionalFields1201.qualifies(call(Opcodes.INVOKESTATIC, "org/moddingx/libx/codec/MoreCodecs", "optionalFieldOf",
                "(Lcom/mojang/serialization/Codec;Ljava/lang/String;)Lcom/mojang/serialization/MapCodec;"), h, Set.of()));
        // a class that is no codec, with the codec shape
        assertFalse(LenientOptionalFields1201.qualifies(call(Opcodes.INVOKEVIRTUAL, "net/minecraft/world/item/Item", "optionalFieldOf", ONE), h, Set.of()));
        // a call a row already rewrites (1.16's registry was its own codec)
        assertFalse(LenientOptionalFields1201.qualifies(call(Opcodes.INVOKEVIRTUAL, "net/minecraft/core/DefaultedRegistry", "optionalFieldOf", ONE), h,
                Set.of("net/minecraft/core/DefaultedRegistry.optionalFieldOf" + ONE)));
        // a mod codec class with its own optionalFieldOf
        assertFalse(LenientOptionalFields1201.qualifies(call(Opcodes.INVOKEVIRTUAL, "m/OwnCodec", "optionalFieldOf", ONE), h, Set.of()));
    }

    @Test
    void applyRenamesInPlace() {
        ClassNode c = new ClassNode();
        c.name = "m/Data";
        MethodNode m = new MethodNode(Opcodes.ACC_STATIC, "codec", "()V", null, null);
        MethodInsnNode strict = call(Opcodes.INVOKEINTERFACE, "com/mojang/serialization/Codec", "optionalFieldOf", DEF);
        m.instructions.add(strict);
        m.instructions.add(new InsnNode(Opcodes.RETURN));
        c.methods.add(m);
        assertEquals(1, LenientOptionalFields1201.apply(c, new Mc1201Hierarchy(), Set.of()));
        assertEquals("lenientOptionalFieldOf", strict.name);
        assertEquals(DEF, strict.desc, "same descriptor: DFU 8 has a lenient twin of each form");
    }
}
