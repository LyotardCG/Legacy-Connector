package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.MethodNode;

/** A mod model with a field "head" of its own that also uses the game's head by its SRG id: two fields before the rename, and after it. */
class HidingFieldsTest implements Opcodes {
    private static final String GAME = "net/minecraft/client/renderer/entity/model/BipedModel", PART = "Lnet/minecraft/client/renderer/model/ModelRenderer;";

    private static ClassNode cls(String name, String superName, String... fields) {
        ClassNode n = new ClassNode();
        n.version = V1_8;
        n.access = ACC_PUBLIC;
        n.name = name;
        n.superName = superName;
        for (String f : fields) n.fields.add(new FieldNode(ACC_PUBLIC, f, PART, null, null));
        return n;
    }

    private static MethodNode reads(String owner, String... fields) {
        MethodNode m = new MethodNode(ACC_PUBLIC | ACC_ABSTRACT, "f", "()V", null, null);
        m.access = ACC_PUBLIC;
        for (String f : fields) m.instructions.add(new FieldInsnNode(GETFIELD, owner, f, PART));
        return m;
    }

    private static byte[] bytes(ClassNode n) {
        ClassWriter w = new ClassWriter(0);
        n.accept(w);
        return w.toByteArray();
    }

    private static List<String> owners(byte[] data) {
        ClassNode n = new ClassNode();
        new ClassReader(data).accept(n, 0);
        return Arrays.stream(n.methods.get(0).instructions.toArray()).map(i -> ((FieldInsnNode) i).owner + "." + ((FieldInsnNode) i).name).toList();
    }

    @Test
    void theInheritedFieldIsReadPastTheModsOwn() {
        for (String id : List.of("field_78116_c", "f_102808_")) {
            Map<String, byte[]> jar = new HashMap<>();
            ClassNode base = cls("mod/Base", GAME);
            ClassNode model = cls("mod/Model", "mod/Base", "head");
            model.methods.add(reads("mod/Model", id, "head"));
            ClassNode sub = cls("mod/Sub", "mod/Model");
            sub.methods.add(reads("mod/Sub", id, "head"));
            ClassNode other = cls("mod/Other", "mod/Base");
            other.methods.add(reads("mod/Other", id));
            for (ClassNode n : List.of(base, model, sub, other)) jar.put(n.name, bytes(n));
            byte[] untouched = jar.get("mod/Other");

            assertEquals(2, HidingFields.apply(jar, n -> n.equals(id) ? "head" : null));

            assertEquals(List.of("mod/Base." + id, "mod/Model.head"), owners(jar.get("mod/Model")));
            assertEquals(List.of("mod/Base." + id, "mod/Sub.head"), owners(jar.get("mod/Sub")));
            assertArrayEquals(untouched, jar.get("mod/Other"));
        }
    }

    @Test
    void aClassWhoseCodeCannotBeReadIsLeftAlone() {
        ClassNode broken = cls("mod/Broken", GAME, "head"), model = cls("mod/Model", GAME, "head");
        broken.methods.add(reads("mod/Broken", "field_78116_c"));
        for (int i = 0; i < 3; i++) broken.methods.get(0).instructions.add(new org.objectweb.asm.tree.InsnNode(DCMPG));
        model.methods.add(reads("mod/Model", "field_78116_c"));
        byte[] data = bytes(broken);
        int at = 0;
        while (data[at] != (byte) DCMPG || data[at + 1] != (byte) DCMPG || data[at + 2] != (byte) DCMPG) at++;
        data[at + 2] = (byte) 0xFF; // no such instruction
        byte[] before = data.clone();
        Map<String, byte[]> jar = new HashMap<>(Map.of(broken.name, data, model.name, bytes(model)));

        assertEquals(1, HidingFields.apply(jar, n -> n.equals("field_78116_c") ? "head" : null));

        assertArrayEquals(before, jar.get("mod/Broken"));
        assertEquals(List.of(GAME + ".field_78116_c"), owners(jar.get("mod/Model")));
    }

    @Test
    void aFieldOfAnotherTypeHidesNothing() {
        ClassNode model = cls("mod/Model", GAME);
        model.fields.add(new FieldNode(ACC_PUBLIC, "head", "I", null, null));
        model.methods.add(reads("mod/Model", "field_78116_c"));
        Map<String, byte[]> jar = new HashMap<>(Map.of(model.name, bytes(model)));
        assertEquals(0, HidingFields.apply(jar, n -> n.equals("field_78116_c") ? "head" : null));
    }
}
