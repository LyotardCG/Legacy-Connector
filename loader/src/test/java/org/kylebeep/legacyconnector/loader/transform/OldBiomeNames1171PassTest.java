package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.loader.resource.VanillaBiomes;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** The text of a biome's name reads as the mod knew it; the text of any other id stays. Also the rows for 1.17's biome lookups and saved pieces. */
class OldBiomeNames1171PassTest implements Opcodes {
    private static final String ID = OldBiomeNames1171Pass.ID;

    private static MethodInsnNode[] text(String owner, String name, String desc, int opcode, String read, boolean nether) {
        ClassNode n = node();
        MethodNode m = new MethodNode(ACC_STATIC, "read", "(Ljava/lang/Object;)Ljava/lang/String;", null, null);
        MethodInsnNode ask = new MethodInsnNode(opcode, owner, name, desc, false);
        MethodInsnNode text = new MethodInsnNode(INVOKEVIRTUAL, ID, read, "()Ljava/lang/String;", false);
        m.instructions.add(new VarInsnNode(ALOAD, 0));
        m.instructions.add(ask);
        m.instructions.add(text);
        m.instructions.add(new InsnNode(ARETURN));
        n.methods.add(m);
        OldBiomeNames1171Pass.apply(n, nether);
        return new MethodInsnNode[] {ask, text};
    }

    private static ClassNode node() {
        ClassNode n = new ClassNode();
        n.version = V1_8;
        n.name = "test/Biomes";
        n.superName = "java/lang/Object";
        return n;
    }

    @Test
    void theEventsNameIsReadInTheOldSpelling() {
        MethodInsnNode t = text(OldBiomeNames1171Pass.EVENT, "getName", "()L" + ID + ";", INVOKEVIRTUAL, "getPath", false)[1];
        assertEquals(OldBiomeNames1171Pass.HELPER + ".oldPath(L" + ID + ";)Ljava/lang/String;", t.owner + "." + t.name + t.desc);
        assertEquals(INVOKESTATIC, t.getOpcode());
    }

    @Test
    void aRegistryNameIsReadInTheOldSpelling() {
        MethodInsnNode t = text(OldBiomeNames1171Pass.NAMES, "getRegistryName", "(Ljava/lang/Object;)L" + ID + ";", INVOKESTATIC, "toString", true)[1];
        assertEquals("oldString1152", t.name);
    }

    @Test
    void anotherIdStays() {
        MethodInsnNode t = text("test/Thing", "id", "()L" + ID + ";", INVOKEVIRTUAL, "getPath", false)[1];
        assertEquals(ID + ".getPath", t.owner + "." + t.name);
    }

    @Test
    void oldNames() {
        assertEquals("minecraft:giant_tree_taiga", VanillaBiomes.old("minecraft:old_growth_pine_taiga", false));
        assertEquals("minecraft:nether_wastes", VanillaBiomes.old("minecraft:nether_wastes", false));
        assertEquals("minecraft:nether", VanillaBiomes.old("minecraft:nether_wastes", true));
        assertEquals("minecraft:plains", VanillaBiomes.old("minecraft:plains", true));
        assertEquals("m:windswept_hills", VanillaBiomes.old("m:windswept_hills", false));
    }

    /** Dungeon Crawl 1.17.1 asks {@code generator.getBiomeSource().getNoiseBiome(x, y, z)} for the biome; the row was 1.16.5's only. */
    @Test
    void biomeLookupsAreRowsOf1171() {
        String biome = "Lnet/minecraft/world/level/biome/Biome;";
        String manager = "net/minecraft/world/level/biome/BiomeManager";
        for (String key : new String[] {"net/minecraft/world/level/biome/BiomeSource.getNoiseBiome(III)", manager + "$NoiseBiomeSource.getNoiseBiome(III)",
                "net/minecraft/world/level/LevelReader.getUncachedNoiseBiome(III)", manager + ".getNoiseBiomeAtPosition(DDD)",
                manager + ".getNoiseBiomeAtPosition(Lnet/minecraft/core/BlockPos;)", manager + ".getNoiseBiomeAtQuart(III)"}) {
            org.junit.jupiter.api.Assertions.assertTrue(Mc1201Tables.load(ForwardStage.A2_1171).calls.containsKey(key + biome), key);
        }
    }

    @Test
    void aPieceFromATagWithoutABoxGetsOne() {
        org.junit.jupiter.api.Assertions.assertTrue(Mc1201Tables.load(ForwardStage.A1_1165).calls.containsKey("net/minecraft/world/level/levelgen/structure/StructurePiece"
                + ".<init>(Lnet/minecraft/world/level/levelgen/structure/pieces/StructurePieceType;Lnet/minecraft/nbt/CompoundTag;)V"));
    }
}
