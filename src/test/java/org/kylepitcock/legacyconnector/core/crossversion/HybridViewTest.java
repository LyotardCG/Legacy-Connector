package org.kylepitcock.legacyconnector.core.crossversion;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * A 1.12.2 add-on's block that extends a 1.7.10 mod's block ({@link Hybrid}) handed to 1.12.2 code travels as one view and comes back as
 * itself (the add-on's checkcast to its own class, its own fields); a block that is no hybrid keeps the conversion through the modern
 * block.
 */
class HybridViewTest {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.DEDICATED_SERVER);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    /** What the loader makes of an add-on's class whose superclass is a 1.7.10 mod's block. */
    static class AddonBlock extends legacyconnector.v1_7_10.net.minecraft.block.Block implements Hybrid {
        AddonBlock() {
            super(legacyconnector.v1_7_10.net.minecraft.block.material.Material.rock);
        }
    }

    /** The same block without the mark: a 1.7.10 mod's own block. */
    static class PlainBlock extends legacyconnector.v1_7_10.net.minecraft.block.Block {
        PlainBlock() {
            super(legacyconnector.v1_7_10.net.minecraft.block.material.Material.rock);
        }
    }

    @Test
    void aHybridBlockTravelsAsOneViewAndComesBackAsItself() {
        var addon = new AddonBlock();
        Object view = CrossVersion.convert(addon, legacyconnector.v1_12_2.net.minecraft.block.Block.class);
        assertInstanceOf(legacyconnector.v1_12_2.net.minecraft.block.Block.class, view);
        assertInstanceOf(Hybrid.View.class, view);
        assertSame(addon, ((Hybrid.View) view).mcc$hybrid());
        assertSame(view, CrossVersion.convert(addon, legacyconnector.v1_12_2.net.minecraft.block.Block.class), "one view per block");
        assertSame(addon, CrossVersion.convert(view, legacyconnector.v1_7_10.net.minecraft.block.Block.class), "back to the block itself");
        assertSame(addon, CrossVersion.cast(view, AddonBlock.class), "the add-on's cast to its own class");
        assertTrue(CrossVersion.is(view, AddonBlock.class));
        assertSame(addon, CrossVersion.unview(view));
        // the hybrid itself cast to its version's block (Botania Tweaks taking its replacement blocks out of a map of 1.12.2 blocks)
        assertSame(view, CrossVersion.cast(addon, legacyconnector.v1_12_2.net.minecraft.block.Block.class));
        assertTrue(CrossVersion.is(addon, legacyconnector.v1_12_2.net.minecraft.block.Block.class));
    }

    /** An add-on's tile entity whose class extends a 1.7.10 mod's tile. */
    static class AddonTile extends legacyconnector.v1_7_10.net.minecraft.tileentity.TileEntity implements Hybrid {
    }

    @Test
    void aHybridTileInNoWorldTravelsAndComesBackAsItself() {
        var tile = new AddonTile();
        Object carried = CrossVersion.convert(tile, legacyconnector.v1_12_2.net.minecraft.tileentity.TileEntity.class);
        assertInstanceOf(legacyconnector.v1_12_2.net.minecraft.tileentity.TileEntity.class, carried, "the add-on's createTileEntity returns it");
        assertSame(tile, CrossVersion.convert(carried, legacyconnector.v1_7_10.net.minecraft.tileentity.TileEntity.class), "the block's version gets the tile");
        assertSame(tile, CrossVersion.cast(carried, AddonTile.class));
    }

    @Test
    void aBlockThatIsNoHybridGetsNoView() {
        var plain = new PlainBlock();
        Object converted;
        try {
            converted = CrossVersion.convert(plain, legacyconnector.v1_12_2.net.minecraft.block.Block.class);
        } catch (RuntimeException notRegistered) {
            converted = null; // an unregistered block has no modern block to convert through: no view either
        }
        assertFalse(converted instanceof Hybrid.View, "a plain block converts through its modern block, as before");
        assertFalse(CrossVersion.is(plain, AddonBlock.class));
        assertSame(null, CrossVersion.viewOf(plain, legacyconnector.v1_12_2.net.minecraft.block.Block.class));
        // a plain 1.12.2 block is no hybrid either: no view toward 1.7.10
        var block1122 = new legacyconnector.v1_12_2.net.minecraft.block.Block(legacyconnector.v1_12_2.net.minecraft.block.material.Material.ROCK);
        assertSame(null, CrossVersion.viewOf(block1122, legacyconnector.v1_7_10.net.minecraft.block.Block.class));
    }

    @Test
    void anArrayTypedWithAnotherVersionsStacksBecomesOneOfThisVersionsStacks() {
        var stacks = new legacyconnector.v1_12_2.net.minecraft.item.ItemStack[2]; // empty slots: no item needs registering
        Object adapted = CrossVersion.adapt(stacks, "1.7.10");
        assertInstanceOf(legacyconnector.v1_7_10.net.minecraft.item.ItemStack[].class, adapted, "Botania's 1.7.10 recipe checks each input's type");
    }

    /** A 1.7.10 mod's block whose 1.12.2 release had states (registered by that mod's fills). */
    static class StatefulParent extends legacyconnector.v1_7_10.net.minecraft.block.Block {
        StatefulParent() {
            super(legacyconnector.v1_7_10.net.minecraft.block.material.Material.rock);
        }
    }

    static class StatefulAddon extends StatefulParent implements Hybrid {
    }

    @Test
    void aHybridsViewHasTheStatesOfItsParentsNewerReleaseOverTheParentsMetadata() {
        var power = legacyconnector.v1_12_2.net.minecraft.block.properties.PropertyInteger.create("power", 0, 3);
        org.kylepitcock.legacyconnector.v1_12_2.bridge.HybridStates1122.registerParent(StatefulParent.class.getName(),
                org.kylepitcock.legacyconnector.v1_12_2.bridge.HybridStates1122.byIndex(power));
        var view = (legacyconnector.v1_12_2.net.minecraft.block.Block) CrossVersion.convert(new StatefulAddon(), legacyconnector.v1_12_2.net.minecraft.block.Block.class);
        org.junit.jupiter.api.Assertions.assertEquals(4, view.getBlockState().getValidStates().size(), "the blockstate file's variants");
        var state = view.getStateFromMeta(2);
        org.junit.jupiter.api.Assertions.assertEquals(2, state.getValue(power));
        org.junit.jupiter.api.Assertions.assertEquals(2, view.getMetaFromState(state), "the parent's metadata, both ways");
        // a hybrid of a parent with no registered states keeps the one plain state
        var plain = (legacyconnector.v1_12_2.net.minecraft.block.Block) CrossVersion.convert(new AddonBlock(), legacyconnector.v1_12_2.net.minecraft.block.Block.class);
        org.junit.jupiter.api.Assertions.assertEquals(1, plain.getBlockState().getValidStates().size());
    }

    @Test
    void aHybridTileOfAnotherVersionsBlockIsHostedByItsOwnVersion() {
        // a 1.12.2 add-on's plain block made a tile on a 1.7.10 mod's tile: the 1.7.10 family's registrar is asked to host it
        Object outer = new Object();
        Object tile = new AddonTile();
        Hybrid.Host own = CrossVersion.hybridHost(tile);
        assertNotNull(own, "the 1.7.10 family registers its hybrid host");
        Object[] asked = new Object[2];
        Hybrid.Host spy = new Hybrid.Host() {
            public Object register(Object h, String n, String p) { return own.register(h, n, p); }
            public Object registerItemBlock(Object h, String n, String p) { return own.registerItemBlock(h, n, p); }
            public void registerTileClass(Class<?> c, String id) { own.registerTileClass(c, id); }
            public String defaultName(Object h) { return own.defaultName(h); }
            public void translationKey(Object h, String k) { own.translationKey(h, k); }
            public Hybrid.Hosted hostTile(Object o, Object t) { asked[0] = o; asked[1] = t; return null; }
        };
        String family = CrossVersion.kindOf(tile.getClass()).family();
        CrossVersion.registerHybridHost(family, spy);
        try {
            CrossVersion.hostTile(outer, tile);
            assertSame(outer, asked[0]);
            assertSame(tile, asked[1]);
            asked[0] = null;
            assertNull(CrossVersion.hostTile(outer, new legacyconnector.v1_7_10.net.minecraft.tileentity.TileEntity()), "a plain tile is no hybrid");
            assertNull(asked[0], "a plain tile never reaches the registrar");
        } finally {
            CrossVersion.registerHybridHost(family, own);
        }
    }

    @Test
    void aHybridReadsItsOwnVersionsFieldThroughItsView() throws Throwable {
        // a 1.12.2 add-on's tile on a 1.7.10 mod's tile reads 1.12.2's TileEntity.world on itself (1.7.10 calls it worldObj)
        var type = java.lang.invoke.MethodType.methodType(legacyconnector.v1_12_2.net.minecraft.world.World.class, AddonTile.class);
        var site = CrossCalls.link(java.lang.invoke.MethodHandles.lookup(), "world", type, AddonTile.class.getName().replace('.', '/'), "world",
                CrossCalls.GET_FIELD | 2 << 8);
        assertNull(site.dynamicInvoker().invoke(new AddonTile()), "a tile in no world has none");
    }
}
