package org.kylebeep.legacyconnector.v1_7_10.block;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;
import legacyconnector.v1_7_10.net.minecraft.block.Block;
import legacyconnector.v1_7_10.net.minecraft.block.BlockBush;
import legacyconnector.v1_7_10.net.minecraft.creativetab.CreativeTabs;
import legacyconnector.v1_7_10.net.minecraft.init.Blocks;
import legacyconnector.v1_7_10.net.minecraftforge.common.EnumPlantType;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.Allocated;
import testmod1710.GridWorld1710;
import testmod1710.BareKinds1710;

/**
 * What 1.7.10's constructors gave a mod's block that is built on a vanilla one and sets nothing itself: its creative tab, whether it ticks at random, its
 * hardness and sound. The game's registration set more on its own blocks; none of that reaches a mod's.
 */
class ConstructorValues1710Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    private static void is(Block block, CreativeTabs tab, boolean ticks) {
        String kind = block.getClass().getSimpleName();
        assertSame(tab, block.getCreativeTabToDisplayOn(), kind);
        assertEquals(ticks, block.getTickRandomly(), kind);
    }

    @Test
    void tabAndTicks() {
        is(new BareKinds1710.Bush(), CreativeTabs.tabDecorations, true);
        is(new BareKinds1710.Crop(), null, true);
        is(new BareKinds1710.Beacon(), CreativeTabs.tabMisc, false);
        is(new BareKinds1710.Colored(), CreativeTabs.tabBlock, false);
        is(new BareKinds1710.Glow(), CreativeTabs.tabBlock, false);
        is(new BareKinds1710.Grass(), CreativeTabs.tabBlock, true);
        is(new BareKinds1710.Mycelium(), CreativeTabs.tabBlock, true);
        is(new BareKinds1710.Log(), CreativeTabs.tabBlock, false);
        is(new BareKinds1710.Ore(), CreativeTabs.tabBlock, false);
        is(new BareKinds1710.Sand(), CreativeTabs.tabBlock, false);
        is(new BareKinds1710.Stairs(Blocks.stone), CreativeTabs.tabBlock, false);
        is(new BareKinds1710.Powered(), CreativeTabs.tabRedstone, false);
        is(new BareKinds1710.Hook(), CreativeTabs.tabRedstone, true);
        is(new BareKinds1710.Pane(), CreativeTabs.tabDecorations, false);
        is(new BareKinds1710.Vine(), CreativeTabs.tabDecorations, true);
        is(new BareKinds1710.Web(), CreativeTabs.tabDecorations, false);
        is(new BareKinds1710.Flowing(), null, true);
        is(new BareKinds1710.Fire(), null, true);
        is(new BareKinds1710.Portal(), null, true);
    }

    private static void hard(Block block, float hardness, Block.SoundType sound) {
        String kind = block.getClass().getSimpleName();
        assertEquals(hardness, block.getBlockHardness(null, 0, 0, 0), kind);
        assertSame(sound, block.stepSound, kind);
    }

    @Test
    void hardnessAndSound() {
        hard(new BareKinds1710.Beacon(), 3, Block.soundTypeStone);
        hard(new BareKinds1710.PistonHead(), 0.5F, Block.soundTypePiston);
        hard(new BareKinds1710.Moving(), -1, Block.soundTypeStone);
        hard(new BareKinds1710.Hay(), 0, Block.soundTypeStone);
        hard(new BareKinds1710.Melon(), 0, Block.soundTypeStone);
        hard(new BareKinds1710.SandStone(), 0, Block.soundTypeStone);
        hard(new BareKinds1710.SoulSand(), 0, Block.soundTypeStone);
        // the registration's values stay with the game's own
        hard(Blocks.soul_sand, 0.5F, Block.soundTypeSand);
        hard(Blocks.melon_block, 1, Block.soundTypeWood);
    }

    @Test
    void bothSlabsStopTheLight() {
        assertEquals(255, new BareKinds1710.Slab(false).getLightOpacity());
        assertEquals(255, new BareKinds1710.Slab(true).getLightOpacity());
    }

    @Test
    void theGamesPlantsNameTheirKind() {
        assertSame(EnumPlantType.Crop, ((BlockBush) Blocks.wheat).getPlantType(null, 0, 0, 0));
        assertSame(EnumPlantType.Nether, ((BlockBush) Blocks.nether_wart).getPlantType(null, 0, 0, 0));
        assertSame(EnumPlantType.Desert, ((BlockBush) Blocks.deadbush).getPlantType(null, 0, 0, 0));
        assertSame(EnumPlantType.Water, ((BlockBush) Blocks.waterlily).getPlantType(null, 0, 0, 0));
        assertSame(EnumPlantType.Cave, ((BlockBush) Blocks.red_mushroom).getPlantType(null, 0, 0, 0));
        assertSame(EnumPlantType.Plains, ((BlockBush) Blocks.sapling).getPlantType(null, 0, 0, 0));
        assertSame(EnumPlantType.Plains, new BareKinds1710.Bush().getPlantType(null, 0, 0, 0));
    }

    /** A world with this much light everywhere. */
    public static class LitWorld extends GridWorld1710 {
        public int light;
        @Override public int getBlockLightValue(int x, int y, int z) { return light; }
        @Override public int getBlockLightOpacity(int x, int y, int z) { return getBlock(x, y, z) == Blocks.air ? 0 : 255; }
    }

    @Test
    void aModsMyceliumSpreadsAsItselfAndDiesInTheDark() throws Exception {
        LitWorld world = Allocated.of(LitWorld.class);
        world.reset();
        Block mycelium = new BareKinds1710.Mycelium();
        world.setBlock(0, 10, 0, mycelium);
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) if (x != 0 || z != 0) world.setBlock(x, 10, z, Blocks.dirt);
        world.light = 15;
        Random random = new Random(1);
        for (int i = 0; i < 200; i++) mycelium.updateTick(world, 0, 10, 0, random);
        assertSame(mycelium, world.getBlock(1, 10, 1));
        world.light = 0;
        mycelium.updateTick(world, 0, 10, 0, random);
        assertSame(mycelium, world.getBlock(0, 10, 0), "nothing lies on it");
        world.setBlock(0, 11, 0, Blocks.stone);
        mycelium.updateTick(world, 0, 10, 0, random);
        assertSame(Blocks.dirt, world.getBlock(0, 10, 0));
        assertTrue(world.log.isEmpty());
    }
}
