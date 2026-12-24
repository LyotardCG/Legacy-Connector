package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.objectweb.asm.Opcodes.ACC_PUBLIC;
import static org.objectweb.asm.Opcodes.ALOAD;
import static org.objectweb.asm.Opcodes.INVOKESPECIAL;
import static org.objectweb.asm.Opcodes.INVOKESTATIC;
import static org.objectweb.asm.Opcodes.RETURN;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** 1.16 subclasses of classes that are records in 1.21.1 get a generated base class with the 1.16 constructors (RecordStandIns1165). */
class RecordStandIns1165Test {
    private static final String DIM = "net/minecraft/world/level/dimension/DimensionType";
    private static final String DIM14 = "(Ljava/util/OptionalLong;ZZZZDZZZZILnet/minecraft/resources/ResourceLocation;Lnet/minecraft/resources/ResourceLocation;F)V";

    private static ClassNode subclass(String name, String superName, String ctorDesc) {
        ClassNode sub = new ClassNode();
        sub.version = Opcodes.V1_8;
        sub.access = ACC_PUBLIC;
        sub.name = name;
        sub.superName = superName;
        MethodNode init = new MethodNode(ACC_PUBLIC, "<init>", ctorDesc, null, null);
        init.instructions.add(new VarInsnNode(ALOAD, 0));
        init.instructions.add(new MethodInsnNode(INVOKESPECIAL, superName, "<init>", ctorDesc, false));
        init.instructions.add(new InsnNode(RETURN));
        sub.methods.add(init);
        return sub;
    }

    @Test
    void aDimensionTypeSubclassExtendsTheGeneratedBase() {
        ClassNode sub = subclass("mod/world/ModDimensionType", DIM, DIM14);
        String standIn = RecordStandIns1165.swapSuper(sub);
        assertEquals("mod/world/$LegacyDimensionType", standIn);
        assertEquals(standIn, sub.superName);
        assertEquals(standIn, ((MethodInsnNode) sub.methods.get(0).instructions.get(1)).owner, "the super constructor call follows the new superclass");
        assertEquals(DIM, RecordStandIns1165.hostOf(standIn));

        ClassNode base = new ClassNode();
        new ClassReader(RecordStandIns1165.generate(standIn, DIM)).accept(base, 0);
        assertEquals(DIM, base.superName);
        MethodNode ctor = base.methods.stream().filter(m -> m.desc.equals(DIM14)).findFirst().orElseThrow();
        boolean factory = false, canonical = false, adopt = false;
        for (AbstractInsnNode in : ctor.instructions.toArray()) {
            if (!(in instanceof MethodInsnNode call)) continue;
            if (call.getOpcode() == INVOKESTATIC && call.name.equals("create")) factory = true;
            if (call.getOpcode() == INVOKESPECIAL && call.owner.equals(DIM) && call.desc.endsWith(";FLnet/minecraft/world/level/dimension/DimensionType$MonsterSettings;)V")) canonical = true;
            if (call.getOpcode() == INVOKESTATIC && call.name.equals("adopt")) adopt = true;
        }
        assertTrue(factory && canonical && adopt, "factory, the record's own constructor, then adopt");
        assertTrue(base.methods.stream().anyMatch(m -> m.desc.contains("BiomeZoomer1171")), "the sixteen-part constructor too");
    }

    @Test
    void aWorldSettingsSubclassGetsItsBaseAndOtherClassesKeepTheirs() {
        ClassNode sub = subclass("mod/world/HiddenSettings", "net/minecraft/world/level/levelgen/WorldGenSettings", "(JZZLnet/minecraft/core/MappedRegistry;)V");
        assertEquals("mod/world/$LegacyWorldGenSettings", RecordStandIns1165.swapSuper(sub));
        ClassNode base = new ClassNode();
        new ClassReader(RecordStandIns1165.generate("mod/world/$LegacyWorldGenSettings", "net/minecraft/world/level/levelgen/WorldGenSettings")).accept(base, 0);
        assertTrue(base.methods.stream().anyMatch(m -> m.desc.equals("(JZZLnet/minecraft/core/MappedRegistry;)V")));

        ClassNode other = subclass("mod/world/Plain", "java/lang/Object", "()V");
        assertNull(RecordStandIns1165.swapSuper(other));
        assertEquals("java/lang/Object", other.superName);
    }

    @Test
    void recordsSince1205GetBasesWithTheir1192Constructors() {
        String[][] cases = {
                {"net/minecraft/world/food/FoodProperties", "(IFZZZLjava/util/List;)V", "food", "(IFZFLjava/util/Optional;Ljava/util/List;)V"},
                {"net/minecraft/advancements/critereon/EntityFlagsPredicate",
                        "(Ljava/lang/Boolean;Ljava/lang/Boolean;Ljava/lang/Boolean;Ljava/lang/Boolean;Ljava/lang/Boolean;)V", "entityFlags",
                        "(Ljava/util/Optional;Ljava/util/Optional;Ljava/util/Optional;Ljava/util/Optional;Ljava/util/Optional;Ljava/util/Optional;Ljava/util/Optional;)V"},
                {"net/minecraft/advancements/critereon/EntityTypePredicate", "()V", "entityTypes", "(Lnet/minecraft/core/HolderSet;)V"}};
        for (String[] c : cases) {
            String simple = c[0].substring(c[0].lastIndexOf('/') + 1);
            ClassNode sub = subclass("mod/data/Mod" + simple, c[0], c[1]);
            String standIn = RecordStandIns1165.swapSuper(sub);
            assertEquals("mod/data/$Legacy" + simple, standIn);
            ClassNode base = new ClassNode();
            new ClassReader(RecordStandIns1165.generate(standIn, c[0])).accept(base, 0);
            MethodNode ctor = base.methods.stream().filter(m -> m.desc.equals(c[1])).findFirst().orElseThrow();
            boolean factory = false, canonical = false;
            for (AbstractInsnNode in : ctor.instructions.toArray()) {
                if (!(in instanceof MethodInsnNode call)) continue;
                if (call.getOpcode() == INVOKESTATIC && call.name.equals(c[2]) && call.owner.endsWith("/RecordFactories1201")) factory = true;
                if (call.getOpcode() == INVOKESPECIAL && call.owner.equals(c[0]) && call.desc.equals(c[3])) canonical = true;
            }
            assertTrue(factory && canonical, simple + ": the factory, then the record's canonical constructor");
        }
    }

    @Test
    void aClassWithoutSuperclassIsLeftAlone() {
        ClassNode moduleInfo = new ClassNode();
        moduleInfo.name = "module-info";
        moduleInfo.access = Opcodes.ACC_MODULE;
        assertNull(moduleInfo.superName);
        assertNull(RecordStandIns1165.swapSuper(moduleInfo));
        assertNull(moduleInfo.superName);
    }
    /**
     * A 1.16 DimensionType subclass reads the inherited DEFAULT_END through its own class (javac names the subclass as the owner); its superclass is the
     * generated base by the time the body is rewritten, and the hierarchy answers the record above that base, so the field row still applies.
     */
    @Test
    void aSubclassReadingAnInheritedConstantThroughItselfGetsTheRow() {
        ClassNode sub = subclass("mod/world/ModDimensionType", DIM, DIM14);
        MethodNode read = new MethodNode(ACC_PUBLIC | Opcodes.ACC_STATIC, "end", "()L" + DIM + ";", null, null);
        read.instructions.add(new FieldInsnNode(Opcodes.GETSTATIC, sub.name, "DEFAULT_END", "L" + DIM + ";"));
        read.instructions.add(new InsnNode(Opcodes.ARETURN));
        sub.methods.add(read);
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(sub);
        Mc1201Migration.apply(sub, h, Mc1201Tables.loadChain(ForwardStage.chainFrom("1.16.5")));   // the row may sit in any later stage with the shape
        assertEquals("mod/world/$LegacyDimensionType", sub.superName);
        assertEquals(DIM, Mc1201Hierarchy.generatedRecordBase(sub.superName));
        assertTrue(h.minecraftAncestors(sub.name).contains(DIM), h.minecraftAncestors(sub.name).toString());
        boolean helper = false, field = false;
        for (AbstractInsnNode in : read.instructions.toArray()) {
            if (in instanceof MethodInsnNode call && call.owner.equals("org/kylepitcock/legacyconnector/v1_16_5/world/RegistrySuppliers1165")
                    && call.name.equals("dimensionType")) helper = true;
            if (in instanceof FieldInsnNode f && f.name.equals("DEFAULT_END")) field = true;
        }
        assertTrue(helper && !field, "DEFAULT_END comes from the row's helper");
        assertEquals("net/minecraft/advancements/critereon/ItemPredicate", Mc1201Hierarchy.generatedRecordBase("mod/x/$LegacyItemPredicate"));
        assertNull(Mc1201Hierarchy.generatedRecordBase("mod/x/$LegacyNothing"));
    }
}
