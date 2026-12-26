package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import legacyconnector.v1_7_10.net.minecraft.block.Block;
import legacyconnector.v1_7_10.net.minecraft.block.BlockChest;
import legacyconnector.v1_7_10.net.minecraft.block.BlockDispenser;
import legacyconnector.v1_7_10.net.minecraft.block.BlockFurnace;
import legacyconnector.v1_7_10.net.minecraft.block.BlockTorch;
import legacyconnector.v1_7_10.net.minecraft.block.material.Material;
import legacyconnector.v1_7_10.net.minecraft.entity.Entity;
import legacyconnector.v1_7_10.net.minecraft.entity.EntityLivingBase;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import legacyconnector.v1_7_10.net.minecraft.tileentity.TileEntity;
import legacyconnector.v1_7_10.net.minecraft.world.World;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.v1_6_4.bridge.Torches125;

/**
 * What a mod's own block inherits from 1.7.10's furnace, dispenser and chest: exactly the metadata writes of the original {@code onBlockAdded} and
 * {@code onBlockPlacedBy} (order, value and flags read in its bytecode), nothing written to a tile entity.
 */
class ModFrontBlocks1710Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    private static final class Fake extends World {
        final Map<String, Block> blocks = new HashMap<>();
        final Map<String, Integer> metas = new HashMap<>();
        final List<String> writes = new ArrayList<>();
        final Block air = new Clear(), wall = new Solid();

        Fake() {
            super((net.minecraft.world.level.LevelAccessor) null);
        }

        void put(int x, int z, Block b, int meta) {
            blocks.put(x + "," + z, b);
            metas.put(x + "," + z, meta);
        }

        @Override
        public Block getBlock(int x, int y, int z) {
            return blocks.getOrDefault(x + "," + z, air);
        }

        @Override
        public int getBlockMetadata(int x, int y, int z) {
            return metas.getOrDefault(x + "," + z, 0);
        }

        @Override
        public boolean setBlockMetadataWithNotify(int x, int y, int z, int meta, int flags) {
            metas.put(x + "," + z, meta);
            writes.add(x + "," + z + "=" + meta + "/" + flags);
            return true;
        }

        @Override
        public TileEntity getTileEntity(int x, int y, int z) {
            return null;
        }
    }

    private static class Solid extends Block {
        Solid() {
            super(Material.rock);
        }
    }

    private static final class Clear extends Block {
        Clear() {
            super(Material.rock);
        }

        @Override
        public boolean isOpaqueCube() {
            return false;
        }
    }

    private static class Oven extends BlockFurnace {
        Oven() {
            super(false);
        }
    }

    private static final class Shooter extends BlockDispenser {}

    private static final class Crate extends BlockChest {
        Crate() {
            super(0);
        }
    }

    private static final class Placer extends EntityLivingBase {
        Placer(float yaw) {
            super((World) null);
            Entity.mcc$set$rotationYaw(this, yaw);
        }

        @Override
        public void applyEntityAttributes() {}
    }

    private static final float[] YAWS = {0, 90, 180, 270};
    private static final int[] FACINGS = {2, 5, 3, 4};

    @Test
    void furnaceAndDispenserTurnFromTheWallOnce() {
        for (Block block : new Block[] {new Oven(), new Shooter()}) {
            Fake w = new Fake();
            w.put(0, 0, block, 7);
            block.onBlockAdded(w, 0, 64, 0);
            assertEquals(List.of("0,0=3/2"), w.writes, "no wall: south, whatever was written");
            w.writes.clear();
            w.put(1, 0, w.wall, 0);
            block.onBlockAdded(w, 0, 64, 0);
            assertEquals(List.of("0,0=4/2"), w.writes);
        }
    }

    @Test
    void placerTurnsTheFront() {
        for (int i = 0; i < 4; i++) {
            for (Block block : new Block[] {new Oven(), new Shooter()}) {
                Fake w = new Fake();
                w.put(0, 0, block, 0);
                EntityLivingBase placer = new Placer(YAWS[i]);
                Entity.mcc$set$posX(placer, 50); // far away: the dispenser then looks at the yaw only
                block.onBlockPlacedBy(w, 0, 64, 0, placer, null);
                assertEquals(List.of("0,0=" + FACINGS[i] + "/2"), w.writes);
            }
        }
    }

    @Test
    void chestAddedOrientsItselfAndItsNeighbour() {
        Fake w = new Fake();
        Block crate = new Crate();
        w.put(0, 0, crate, 0);
        crate.onBlockAdded(w, 0, 64, 0);
        assertEquals(List.of("0,0=3/3"), w.writes);
        w.writes.clear();
        w.put(1, 0, crate, 0);
        w.put(1, 1, w.wall, 0); // a wall south of the new half only
        crate.onBlockAdded(w, 1, 64, 0);
        assertEquals(List.of("1,0=2/3", "0,0=2/3"), w.writes, "both halves turn from the wall behind one");
    }

    @Test
    void placedChestTurnsThePairOnlyWhenItCanFaceThatWay() {
        Block crate = new Crate();
        for (int i = 0; i < 4; i++) {
            Fake alone = new Fake();
            alone.put(0, 0, crate, 0);
            crate.onBlockPlacedBy(alone, 0, 64, 0, new Placer(YAWS[i]), null);
            assertEquals(List.of("0,0=" + FACINGS[i] + "/3"), alone.writes);
            Fake pair = new Fake();
            pair.put(0, 0, crate, 0);
            pair.put(-1, 0, crate, 0);
            crate.onBlockPlacedBy(pair, 0, 64, 0, new Placer(YAWS[i]), null);
            assertEquals(FACINGS[i] > 3 ? List.of() : List.of("-1,0=" + FACINGS[i] + "/3", "0,0=" + FACINGS[i] + "/3"), pair.writes);
        }
    }

    /** A mod that calls super and then keeps the facing in its tile entity and a variant in the metadata: its own write comes last and stays. */
    @Test
    void overridesThatCallSuperKeepTheLastWord() {
        List<String> stored = new ArrayList<>();
        Block variant = new Oven() {
            @Override
            public void onBlockAdded(World world, int x, int y, int z) {
                int kind = world.getBlockMetadata(x, y, z);
                super.onBlockAdded(world, x, y, z);
                world.setBlockMetadataWithNotify(x, y, z, kind, 2);
            }

            @Override
            public void onBlockPlacedBy(World world, int x, int y, int z, EntityLivingBase placer, ItemStack stack) {
                int kind = world.getBlockMetadata(x, y, z);
                super.onBlockPlacedBy(world, x, y, z, placer, stack);
                stored.add("facing " + world.getBlockMetadata(x, y, z));
                world.setBlockMetadataWithNotify(x, y, z, kind, 2);
            }
        };
        Fake w = new Fake();
        w.put(0, 0, variant, 9);
        variant.onBlockAdded(w, 0, 64, 0);
        variant.onBlockPlacedBy(w, 0, 64, 0, new Placer(90), null);
        assertEquals(9, w.getBlockMetadata(0, 64, 0));
        assertEquals(List.of("facing 5"), stored);
        assertEquals(List.of("0,0=3/2", "0,0=9/2", "0,0=5/2", "0,0=9/2"), w.writes);
    }

    /** An override without super (Minechem, Chisel's present) never reaches the inherited method. */
    @Test
    void overridesWithoutSuperWriteNothingElse() {
        Block own = new Oven() {
            @Override
            public void onBlockAdded(World world, int x, int y, int z) {}
        };
        Fake w = new Fake();
        w.put(0, 0, own, 6);
        own.onBlockAdded(w, 0, 64, 0);
        assertEquals(List.of(), w.writes);
    }

    /** A trapped chest of a 1.4.7 mod keeps "powered" in bit 8: its orientation method masks the bit out, calls super and puts it back, for both halves. */
    @Test
    void chestWithAFlagInItsMetadataKeepsIt() {
        Block trap = new BlockChest(0) {
            @Override
            public void initMetadata(World world, int x, int y, int z) {
                int before = world.getBlockMetadata(x, y, z);
                world.setBlockMetadataWithNotify(x, y, z, before & 7, 3);
                super.initMetadata(world, x, y, z);
                world.setBlockMetadataWithNotify(x, y, z, before & 8 | world.getBlockMetadata(x, y, z), 3);
            }
        };
        Fake w = new Fake();
        w.put(0, 0, trap, 8 | 2);
        w.put(1, 0, trap, 0);
        trap.onBlockAdded(w, 1, 64, 0);
        assertEquals(3, w.getBlockMetadata(1, 64, 0) & 7 | 1, "a pair along x faces north or south");
        assertEquals(w.getBlockMetadata(1, 64, 0) & 7, w.getBlockMetadata(0, 64, 0) & 7);
        assertEquals(8, w.getBlockMetadata(0, 64, 0) & 8);
        assertEquals(0, w.getBlockMetadata(1, 64, 0) & 8);
    }

    @Test
    void torchesOf125LoseTheirMetadataUnlessTheModDecides() {
        Block torch = new BlockTorch() {};
        assertEquals(0, Torches125.meta(torch, 5));
        Block own = new BlockTorch() {
            @Override
            public void onBlockAdded(World world, int x, int y, int z) {}
        };
        assertEquals(5, Torches125.meta(own, 5));
        assertEquals(3, Torches125.meta(new Oven(), 3));
        assertEquals(4, Torches125.meta(new legacyconnector.v1_7_10.net.minecraft.block.BlockRedstoneTorch(true) {}, 4));
    }
}
