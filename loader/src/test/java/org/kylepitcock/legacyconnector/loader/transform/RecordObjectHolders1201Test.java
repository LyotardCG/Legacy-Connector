package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldNode;

/** Static final {@code @ObjectHolder} fields of a record lose final (Unsafe cannot write them); other fields and other classes keep it. */
class RecordObjectHolders1201Test implements Opcodes {
    private static FieldNode field(ClassNode n, int access, String name, String desc, boolean holder) {
        FieldNode f = new FieldNode(access, name, desc, null, null);
        if (holder) f.visibleAnnotations = new ArrayList<>(List.of(new AnnotationNode(RecordObjectHolders1201.HOLDER)));
        n.fields.add(f);
        return f;
    }

    private static ClassNode cls(String sup) {
        ClassNode n = new ClassNode();
        n.name = "m/Recipe";
        n.superName = sup;
        return n;
    }

    @Test
    void aRecordsHolderFieldLosesFinal() {
        ClassNode rec = cls("java/lang/Record");
        FieldNode serializer = field(rec, ACC_PUBLIC | ACC_STATIC | ACC_FINAL, "SERIALIZER", "Lnet/minecraft/world/item/crafting/RecipeSerializer;", true);
        FieldNode other = field(rec, ACC_PUBLIC | ACC_STATIC | ACC_FINAL, "CODEC", "Lcom/mojang/serialization/Codec;", false);
        FieldNode instance = field(rec, ACC_PRIVATE | ACC_FINAL, "id", "Lnet/minecraft/resources/ResourceLocation;", true);
        assertEquals(1, RecordObjectHolders1201.apply(rec));
        assertEquals(0, serializer.access & ACC_FINAL);
        assertEquals(ACC_FINAL, other.access & ACC_FINAL);
        assertEquals(ACC_FINAL, instance.access & ACC_FINAL);

        ClassNode plain = cls("java/lang/Object");
        FieldNode kept = field(plain, ACC_PUBLIC | ACC_STATIC | ACC_FINAL, "SERIALIZER", "Lnet/minecraft/world/item/crafting/RecipeSerializer;", true);
        assertEquals(0, RecordObjectHolders1201.apply(plain), "a plain class is written through Unsafe as before");
        assertEquals(ACC_FINAL, kept.access & ACC_FINAL);
    }

    @Test
    void aClassLevelHolderOpensItsPublicStaticReferenceFields() {
        ClassNode rec = cls("java/lang/Record");
        rec.invisibleAnnotations = new ArrayList<>(List.of(new AnnotationNode("Llegacyconnector/v1_20_1/net/minecraftforge/registries/ObjectHolder;")));
        FieldNode pub = field(rec, ACC_PUBLIC | ACC_STATIC | ACC_FINAL, "TYPE", "Lnet/minecraft/world/item/crafting/RecipeType;", false);
        FieldNode prim = field(rec, ACC_PUBLIC | ACC_STATIC | ACC_FINAL, "COUNT", "I", false);
        assertEquals(1, RecordObjectHolders1201.apply(rec));
        assertEquals(0, pub.access & ACC_FINAL);
        assertEquals(ACC_FINAL, prim.access & ACC_FINAL);
    }
}
