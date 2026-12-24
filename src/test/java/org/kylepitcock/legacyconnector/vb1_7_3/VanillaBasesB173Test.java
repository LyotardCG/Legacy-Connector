package org.kylepitcock.legacyconnector.vb1_7_3;

import static org.junit.jupiter.api.Assertions.*;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;

import legacyconnector.vb1_7_3.net.minecraft.block.Block;
import legacyconnector.vb1_7_3.net.minecraft.block.SaplingBlock;
import legacyconnector.vb1_7_3.net.minecraft.block.StoneBlock;
import legacyconnector.vb1_7_3.net.minecraft.block.material.Material;
import legacyconnector.vb1_7_3.net.minecraft.entity.player.PlayerEntity;
import legacyconnector.vb1_7_3.net.minecraft.item.DoorItem;
import legacyconnector.vb1_7_3.net.minecraft.item.ItemStack;
import legacyconnector.vb1_7_3.net.minecraft.item.MushroomStewItem;
import legacyconnector.vb1_7_3.net.minecraft.world.World;
import legacyconnector.vb1_7_3.net.minecraft.world.gen.feature.GlowstoneClusterFeature;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Beta vanilla classes small mods extend or construct: stone, sapling, glowstone cluster, mushroom stew, door item. */
class VanillaBasesB173Test {
    @BeforeAll static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
        VanillaB173.init();
    }

    private record Cell(int x, int y, int z) {}

    /** Stone below y 64, air above, plus what was written. */
    private static final class Scene extends World {
        final Map<Cell, int[]> blocks = new HashMap<>();
        void put(int x, int y, int z, int id) { blocks.put(new Cell(x, y, z), new int[]{id, 0}); }
        @Override public int getBlockId(int x, int y, int z) { int[] b = blocks.get(new Cell(x, y, z)); return b != null ? b[0] : y < 64 ? 1 : 0; }
        @Override public int getBlockMeta(int x, int y, int z) { int[] b = blocks.get(new Cell(x, y, z)); return b != null ? b[1] : 0; }
        @Override public boolean isAir(int x, int y, int z) { return getBlockId(x, y, z) == 0; }
        @Override public int getLightLevel(int x, int y, int z) { return 15; }
        @Override public boolean shouldSuffocate(int x, int y, int z) { return getBlockId(x, y, z) == 1; }
        @Override public boolean setBlock(int x, int y, int z, int id) { return setBlock(x, y, z, id, 0); }
        @Override public boolean setBlock(int x, int y, int z, int id, int meta) { blocks.put(new Cell(x, y, z), new int[]{id, meta}); return true; }
        @Override public boolean setBlockWithoutNotifyingNeighbors(int x, int y, int z, int id) { return setBlock(x, y, z, id, 0); }
        @Override public boolean setBlockWithoutNotifyingNeighbors(int x, int y, int z, int id, int meta) { return setBlock(x, y, z, id, meta); }
        @Override public void setBlockMeta(int x, int y, int z, int meta) { blocks.computeIfAbsent(new Cell(x, y, z), c -> new int[]{getBlockId(x, y, z), 0})[1] = meta; }
    }

    private static <T> T withFreeSlot(int slot, java.util.function.Supplier<T> body) {
        Block old = Block.BLOCKS[slot];
        try { Block.BLOCKS[slot] = null; return body.get(); } finally { Block.BLOCKS[slot] = old; }
    }

    @Test void aModStoneDropsCobblestone() {
        assertEquals(4, withFreeSlot(230, () -> new StoneBlock(230, 1)).getDroppedItemId(0, new Random(1)));
    }

    @Test void aModSaplingKeepsItsTypeAndGrowsAStageBeforeATree() {
        SaplingBlock sapling = withFreeSlot(231, () -> new SaplingBlock(231, 15));
        assertEquals(1, sapling.getDroppedItemMeta(9), "the stage bit is not dropped");
        assertEquals(63, sapling.getTexture(0, 9));
        assertEquals(79, sapling.getTexture(0, 2));
        assertEquals(15, sapling.getTexture(0, 0));
        var scene = new Scene();
        scene.put(0, 63, 0, 2);
        scene.put(0, 64, 0, 231);
        // full light: one random tick in 30 grows it a stage, the next such tick makes the tree
        Random random = new Random(5);
        for (int i = 0; i < 400 && scene.getBlockId(0, 64, 0) == 231; i++) sapling.onTick(scene, 0, 64, 0, random);
        assertEquals(17, scene.getBlockId(0, 64, 0), "a full stage then a tree: the trunk replaces the sapling");
    }

    @Test void glowstoneHangsOnlyFromNetherrack() {
        var bare = new Scene();
        assertFalse(new GlowstoneClusterFeature().generate(bare, new Random(3), 0, 80, 0));
        assertTrue(bare.blocks.isEmpty());
        var cave = new Scene();
        cave.put(0, 81, 0, 87);
        assertTrue(new GlowstoneClusterFeature().generate(cave, new Random(3), 0, 80, 0));
        assertEquals(89, cave.getBlockId(0, 80, 0));
        long glowstone = cave.blocks.values().stream().filter(b -> b[0] == 89).count();
        assertTrue(glowstone > 1, "the cluster grows beyond its seed: " + glowstone);
        cave.blocks.forEach((c, b) -> { if (b[0] == 89) assertTrue(c.y() <= 80 && c.y() > 80 - 12 && Math.abs(c.x()) < 8 && Math.abs(c.z()) < 8, c.toString()); });
    }

    @Test void stewHealsAndLeavesABowl() {
        var stew = new MushroomStewItem(3101, 10);
        var player = new PlayerEntity(null) {};
        player.health = 5;
        ItemStack left = stew.use(new ItemStack(stew, 1), null, player);
        assertEquals(281, left.itemId);
        assertEquals(1, left.count);
        assertEquals(15, player.health);
        assertEquals(1, stew.getMaxCount());
    }

    @Test void aModDoorItemPlacesBothHalvesOnTheTopFace() {
        var door = new DoorItem(3102, Material.METAL);
        var scene = new Scene();
        var player = new PlayerEntity(null) {};
        player.yaw = 0;
        var stack = new ItemStack(door, 1);
        assertFalse(door.useOnBlock(stack, player, scene, 0, 63, 0, 2), "only the top face");
        assertTrue(door.useOnBlock(stack, player, scene, 0, 63, 0, 1));
        assertEquals(71, scene.getBlockId(0, 64, 0));
        assertEquals(71, scene.getBlockId(0, 65, 0));
        assertEquals(scene.getBlockMeta(0, 64, 0) + 8, scene.getBlockMeta(0, 65, 0));
        assertEquals(0, stack.count);
    }
}
