package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * Survey r21 worldgen rows of stage A1 through the whole 1.16.5 chain: BiomeLoadingEvent depth/scale, start storage per feature,
 * LocationPredicate.inFeature, the locate command helpers, NoiseGeneratorSettings presets and constructor, FOREST_FLOWER_PROVIDER and the fields
 * of built biomes. Each old-shape access becomes one static call of the layer helper.
 */
class Worldgen1165R21Test {
    private static final Mc1201Tables CHAIN = Mc1201Tables.loadChain(ForwardStage.chainFrom("1.16.5"));
    private static final String W = "org/kylepitcock/legacyconnector/v1_16_5/world/";
    private static final String F71 = "Lorg/kylepitcock/legacyconnector/v1_17_1/world/structure/StructureFeature1171;";
    private static final String S71 = "Lorg/kylepitcock/legacyconnector/v1_17_1/world/structure/StructureStart1171;";
    private static final String SS = "Lorg/kylepitcock/legacyconnector/v1_17_1/world/structure/StructureSettings1171;";
    private static final String BS = "Lnet/minecraft/world/level/block/state/BlockState;";
    private static final String RL = "Lnet/minecraft/resources/ResourceLocation;";
    private static final String NGS = "net/minecraft/world/level/levelgen/NoiseGeneratorSettings";

    /** The instructions of a static method that makes one access (its operands are the method's parameters), after migration. */
    private static List<AbstractInsnNode> migrated(AbstractInsnNode access, String paramsDesc) {
        ClassNode node = new ClassNode();
        node.version = Opcodes.V17;
        node.access = Opcodes.ACC_PUBLIC;
        node.name = "mod/Worldgen";
        node.superName = "java/lang/Object";
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "run", paramsDesc, null, null);
        int slot = 0;
        for (Type t : Type.getArgumentTypes(paramsDesc)) {
            m.instructions.add(new VarInsnNode(t.getOpcode(Opcodes.ILOAD), slot));
            slot += t.getSize();
        }
        m.instructions.add(access);
        m.instructions.add(new InsnNode(Type.getReturnType(paramsDesc).getOpcode(Opcodes.IRETURN)));
        m.maxStack = slot + 2;
        m.maxLocals = slot;
        node.methods.add(m);
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(node);
        Mc1201Migration.apply(node, h, CHAIN);
        return Arrays.stream(m.instructions.toArray()).toList();
    }

    /** {@code helper} (owner.name) is called, and no instruction names {@code oldOwner.oldName} any more. */
    private static void assertBecomes(List<AbstractInsnNode> insns, String oldOwner, String oldName, String helper) {
        List<String> calls = insns.stream().filter(i -> i instanceof MethodInsnNode).map(i -> ((MethodInsnNode) i).owner + "." + ((MethodInsnNode) i).name)
                .toList();
        assertEquals(true, calls.contains(helper), calls.toString());
        boolean left = insns.stream().anyMatch(i -> i instanceof MethodInsnNode c && c.owner.equals(oldOwner) && c.name.equals(oldName)
                || i instanceof FieldInsnNode f && f.owner.equals(oldOwner) && f.name.equals(oldName));
        assertEquals(false, left, calls.toString());
    }

    private static void call(int opcode, String owner, String name, String desc, String helper) {
        String params = opcode == Opcodes.INVOKESTATIC ? desc : "(L" + owner + ";" + desc.substring(1);
        if (name.equals("<init>")) {
            // new Owner(args): the operands come before the call, the object first
            List<AbstractInsnNode> insns = migratedNew(owner, desc);
            assertBecomes(insns, owner, name, helper);
            return;
        }
        assertBecomes(migrated(new MethodInsnNode(opcode, owner, name, desc, opcode == Opcodes.INVOKEINTERFACE), params), owner, name, helper);
    }

    private static List<AbstractInsnNode> migratedNew(String owner, String desc) {
        ClassNode node = new ClassNode();
        node.version = Opcodes.V17;
        node.access = Opcodes.ACC_PUBLIC;
        node.name = "mod/Worldgen";
        node.superName = "java/lang/Object";
        String params = desc.substring(0, desc.indexOf(')') + 1) + "L" + owner + ";";
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "make", params, null, null);
        m.instructions.add(new TypeInsnNode(Opcodes.NEW, owner));
        m.instructions.add(new InsnNode(Opcodes.DUP));
        int slot = 0;
        for (Type t : Type.getArgumentTypes(desc)) {
            m.instructions.add(new VarInsnNode(t.getOpcode(Opcodes.ILOAD), slot));
            slot += t.getSize();
        }
        m.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, owner, "<init>", desc, false));
        m.instructions.add(new InsnNode(Opcodes.ARETURN));
        m.maxStack = slot + 2;
        m.maxLocals = slot;
        node.methods.add(m);
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(node);
        Mc1201Migration.apply(node, h, CHAIN);
        return Arrays.stream(m.instructions.toArray()).toList();
    }

    @Test
    void biomeLoadingDepthAndScale() {
        String event = "org/kylepitcock/legacyconnector/v1_18_2/world/BiomeLoading1182";
        call(Opcodes.INVOKEVIRTUAL, event, "getDepth", "()F", W + "Biomes1165.loadingDepth");
        call(Opcodes.INVOKEVIRTUAL, event, "getScale", "()F", W + "Biomes1165.loadingScale");
        call(Opcodes.INVOKEVIRTUAL, event, "setDepth", "(F)V", W + "Biomes1165.setLoadingDepth");
        call(Opcodes.INVOKEVIRTUAL, event, "setScale", "(F)V", W + "Biomes1165.setLoadingScale");
    }

    @Test
    void startStorageLocateAndPredicate() {
        String sm = "net/minecraft/world/level/StructureManager";
        String chunk = "net/minecraft/world/level/chunk/ChunkAccess";
        call(Opcodes.INVOKEVIRTUAL, sm, "setStartForFeature", "(Lnet/minecraft/core/SectionPos;" + F71 + S71
                + "Lnet/minecraft/world/level/chunk/StructureAccess;)V", W + "Structures1165.setStartForFeature");
        call(Opcodes.INVOKEVIRTUAL, sm, "addReferenceForFeature", "(Lnet/minecraft/core/SectionPos;" + F71
                + "JLnet/minecraft/world/level/chunk/StructureAccess;)V", W + "Structures1165.addReferenceForFeature");
        call(Opcodes.INVOKEVIRTUAL, chunk, "setStartForFeature", "(" + F71 + S71 + ")V", W + "Structures1165.setStartForFeature");
        call(Opcodes.INVOKEVIRTUAL, chunk, "addReferenceForFeature", "(" + F71 + "J)V", W + "Structures1165.addReferenceForFeature");
        call(Opcodes.INVOKESTATIC, "net/minecraft/advancements/critereon/LocationPredicate", "inFeature",
                "(" + F71 + ")Lnet/minecraft/advancements/critereon/LocationPredicate;", W + "Structures1165.inFeature");
        call(Opcodes.INVOKESTATIC, "net/minecraft/server/commands/LocateCommand", "locate", "(Lnet/minecraft/commands/CommandSourceStack;" + F71 + ")I",
                W + "Structures1165.locate");
        call(Opcodes.INVOKESTATIC, "net/minecraft/server/commands/LocateCommand", "showLocateResult",
                "(Lnet/minecraft/commands/CommandSourceStack;Ljava/lang/String;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/BlockPos;Ljava/lang/String;)I",
                W + "Structures1165.showLocateResult");
    }

    @Test
    void noiseGeneratorSettingsPresetsAndConstructor() {
        call(Opcodes.INVOKESTATIC, NGS, "overworld", "(" + SS + "Z" + RL + ")L" + NGS + ";", W + "NoiseSettings1165.overworld");
        call(Opcodes.INVOKESTATIC, NGS, "nether", "(" + SS + BS + BS + RL + ")L" + NGS + ";", W + "NoiseSettings1165.nether");
        call(Opcodes.INVOKESTATIC, NGS, "end", "(" + SS + BS + BS + RL + "ZZ)L" + NGS + ";", W + "NoiseSettings1165.end");
        call(Opcodes.INVOKESPECIAL, NGS, "<init>", "(" + SS + "Lnet/minecraft/world/level/levelgen/NoiseSettings;" + BS + BS + "IIIZ)V",
                W + "NoiseSettings1165.create");
    }

    @Test
    void forestFlowerProviderAndBuiltBiomeFields() {
        String type = "net/minecraft/world/level/levelgen/feature/stateproviders/BlockStateProviderType";
        assertBecomes(migrated(new FieldInsnNode(Opcodes.GETSTATIC, type, "FOREST_FLOWER_PROVIDER", "L" + type + ";"), "()L" + type + ";"), type,
                "FOREST_FLOWER_PROVIDER", W + "ForestFlowerProvider1165.forestFlowerProvider");
        String biome = "net/minecraft/world/level/biome/Biome";
        String gs = "net/minecraft/world/level/biome/BiomeGenerationSettings";
        assertBecomes(migrated(new FieldInsnNode(Opcodes.GETFIELD, biome, "structuresByStep", "Ljava/util/Map;"), "(L" + biome + ";)Ljava/util/Map;"),
                biome, "structuresByStep", W + "BiomeFields1165.structuresByStep");
        assertBecomes(migrated(new FieldInsnNode(Opcodes.PUTFIELD, gs, "structureStarts", "Ljava/util/List;"), "(L" + gs + ";Ljava/util/List;)V"),
                gs, "structureStarts", W + "BiomeFields1165.setStructureStarts");
        assertBecomes(migrated(new FieldInsnNode(Opcodes.PUTFIELD, gs, "surfaceBuilder", "Ljava/util/function/Supplier;"),
                "(L" + gs + ";Ljava/util/function/Supplier;)V"), gs, "surfaceBuilder", W + "BiomeFields1165.setSurfaceBuilder");
        assertBecomes(migrated(new FieldInsnNode(Opcodes.GETFIELD, gs, "flowerFeatures", "Ljava/util/List;"), "(L" + gs + ";)Ljava/util/List;"),
                gs, "flowerFeatures", W + "BiomeFields1165.flowerFeatures");
    }
}
