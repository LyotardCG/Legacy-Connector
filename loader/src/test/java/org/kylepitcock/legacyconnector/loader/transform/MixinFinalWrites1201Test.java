package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;
import org.junit.jupiter.api.Test;

/** Legacy mixins that write a field 1.21.1 declares final get Mixin's {@code @Mutable} (against the real 1.21.1 member index). */
class MixinFinalWrites1201Test {
    private static final String ITEM = "net/minecraft/world/item/Item";
    private static final String ITEM_DESC = "L" + ITEM + ";";
    private static final String ACCESSOR = "Lorg/spongepowered/asm/mixin/gen/Accessor;";
    private static final String SHADOW = "Lorg/spongepowered/asm/mixin/Shadow;";

    private static MethodNode accessor(String name, String desc, String field) {
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_ABSTRACT, name, desc, null, null);
        AnnotationNode a = new AnnotationNode(ACCESSOR);
        if (field != null) {
            a.values = new ArrayList<>(List.of("value", field));
        }
        m.invisibleAnnotations = new ArrayList<>(List.of(a));
        return m;
    }

    private static ClassNode mixin(String name, int access) {
        ClassNode c = new ClassNode();
        c.name = name;
        c.access = access;
        return c;
    }

    private static boolean mutable(List<AnnotationNode> list) {
        return list != null && list.stream().anyMatch(a -> Mixin1201.MUTABLE.equals(a.desc));
    }

    /** FTB Library's ItemMixin: {@code @Accessor("craftingRemainingItem") void setCraftingRemainingItemFTBL(Item)}. */
    @Test
    void aSetterAccessorOfAFinalFieldIsMarkedMutable() {
        ClassNode c = mixin("my/ItemMixin", Opcodes.ACC_PUBLIC | Opcodes.ACC_INTERFACE | Opcodes.ACC_ABSTRACT);
        MethodNode setter = accessor("setCraftingRemainingItemFTBL", "(" + ITEM_DESC + ")V", "craftingRemainingItem");
        MethodNode getter = accessor("getCraftingRemainingItemFTBL", "()" + ITEM_DESC, "craftingRemainingItem");
        MethodNode implied = accessor("setCraftingRemainingItem", "(" + ITEM_DESC + ")V", null);
        MethodNode plain = accessor("setDescriptionId", "(Ljava/lang/String;)V", "descriptionId");
        c.methods.addAll(List.of(setter, getter, implied, plain));
        assertEquals(2, Mixin1201.markFinalWritesMutable(c, List.of(ITEM)));
        assertEquals(true, mutable(setter.visibleAnnotations));
        assertEquals(true, mutable(implied.visibleAnnotations), "a setter named after the field");
        assertEquals(false, mutable(getter.visibleAnnotations), "a getter reads only");
        assertEquals(false, mutable(plain.visibleAnnotations), "descriptionId is not final in 1.21.1");
        assertEquals(0, Mixin1201.markFinalWritesMutable(c, List.of(ITEM)), "marked once");
    }

    /** BYG 1.3.5: {@code @Accessor("NETHERRACK") static void setNetherFillerType(RuleTest)} on 1.16's FillerBlockType, hosted as a layer class. */
    @Test
    void aSetterIntoALayerStandInIsMarkedMutable() {
        ClassNode c = mixin("my/FillerAccess", Opcodes.ACC_PUBLIC | Opcodes.ACC_INTERFACE | Opcodes.ACC_ABSTRACT);
        String rule = "Lnet/minecraft/world/level/levelgen/structure/templatesystem/RuleTest;";
        MethodNode setter = accessor("setNetherFillerType", "(" + rule + ")V", "NETHERRACK");
        setter.access |= Opcodes.ACC_STATIC;
        MethodNode getter = accessor("getNetherFillerType", "()" + rule, "NETHERRACK");
        c.methods.addAll(List.of(setter, getter));
        assertEquals(1, Mixin1201.markFinalWritesMutable(c, List.of("org/kylepitcock/legacyconnector/v1_17_1/world/OrePredicates1171")));
        assertEquals(true, mutable(setter.visibleAnnotations));
        assertEquals(false, mutable(getter.visibleAnnotations));
        assertEquals(0, Mixin1201.markFinalWritesMutable(c, List.of("my/OtherModsClass")), "another mod's class is not the layer's");
    }

    @Test
    void aShadowOfAFinalFieldWrittenOutsideAConstructorIsMarkedMutable() {
        ClassNode c = mixin("my/ItemClassMixin", Opcodes.ACC_PUBLIC | Opcodes.ACC_ABSTRACT);
        FieldNode written = new FieldNode(Opcodes.ACC_PRIVATE, "craftingRemainingItem", ITEM_DESC, null, null);
        written.visibleAnnotations = new ArrayList<>(List.of(new AnnotationNode(SHADOW)));
        c.fields.add(written);
        MethodNode set = new MethodNode(Opcodes.ACC_PUBLIC, "setRemainder", "(" + ITEM_DESC + ")V", null, null);
        set.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        set.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
        set.instructions.add(new FieldInsnNode(Opcodes.PUTFIELD, c.name, "craftingRemainingItem", ITEM_DESC));
        set.instructions.add(new InsnNode(Opcodes.RETURN));
        c.methods.add(set);
        assertEquals(1, Mixin1201.markFinalWritesMutable(c, List.of(ITEM)));
        assertEquals(true, mutable(written.visibleAnnotations));
    }

    @Test
    void aShadowOfAFinalFieldThatIsOnlyReadStaysAsItIs() {
        ClassNode c = mixin("my/ReadingMixin", Opcodes.ACC_PUBLIC | Opcodes.ACC_ABSTRACT);
        FieldNode read = new FieldNode(Opcodes.ACC_PRIVATE, "craftingRemainingItem", ITEM_DESC, null, null);
        read.visibleAnnotations = new ArrayList<>(List.of(new AnnotationNode(SHADOW)));
        c.fields.add(read);
        MethodNode get = new MethodNode(Opcodes.ACC_PUBLIC, "remainder", "()" + ITEM_DESC, null, null);
        get.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        get.instructions.add(new FieldInsnNode(Opcodes.GETFIELD, c.name, "craftingRemainingItem", ITEM_DESC));
        get.instructions.add(new InsnNode(Opcodes.ARETURN));
        c.methods.add(get);
        assertEquals(0, Mixin1201.markFinalWritesMutable(c, List.of(ITEM)));
        assertEquals(false, mutable(read.visibleAnnotations));
    }

    /** A public final field of 1.21.1 ({@code Level.isClientSide}) is known final too (the index of public final fields). */
    @Test
    void aSetterAccessorOfAPublicFinalFieldIsMarkedMutable() {
        ClassNode c = mixin("my/LevelMixin", Opcodes.ACC_PUBLIC | Opcodes.ACC_INTERFACE | Opcodes.ACC_ABSTRACT);
        MethodNode setter = accessor("setClientSide", "(Z)V", "isClientSide");
        c.methods.add(setter);
        assertEquals(1, Mixin1201.markFinalWritesMutable(c, List.of("net/minecraft/world/level/Level")));
        assertEquals(true, mutable(setter.visibleAnnotations));
    }

    @Test
    void aModTargetIsLeftAlone() {
        ClassNode c = mixin("my/OtherMixin", Opcodes.ACC_PUBLIC | Opcodes.ACC_INTERFACE | Opcodes.ACC_ABSTRACT);
        c.methods.add(accessor("setX", "(I)V", "x"));
        assertEquals(0, Mixin1201.markFinalWritesMutable(c, List.of("other/Thing")));
    }
}
