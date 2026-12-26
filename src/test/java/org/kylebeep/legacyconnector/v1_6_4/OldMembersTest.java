package org.kylebeep.legacyconnector.v1_6_4;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.lang.reflect.Proxy;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import legacyconnector.v1_6_4.net.minecraft.network.packet.Packet130UpdateSign;
import legacyconnector.v1_6_4.net.minecraft.network.packet.Packet39AttachEntity;
import legacyconnector.v1_6_4.net.minecraft.util.Ids;
import legacyconnector.v1_6_4.net.minecraftforge.liquids.LiquidStack;
import legacyconnector.v1_6_4.net.minecraftforge.liquids.LiquidTank;
import legacyconnector.v1_7_10.codechicken.nei.api.IHighlightHandler;
import legacyconnector.v1_7_10.codechicken.nei.api.ItemInfo;
import legacyconnector.v1_7_10.cpw.mods.fml.common.DummyModContainer;
import legacyconnector.v1_7_10.cpw.mods.fml.common.LoadController;
import legacyconnector.v1_7_10.cpw.mods.fml.common.Loader;
import legacyconnector.v1_7_10.cpw.mods.fml.common.LoaderState.ModState;
import legacyconnector.v1_7_10.cpw.mods.fml.common.ModMetadata;
import legacyconnector.v1_7_10.forestry.api.recipes.ICentrifugeManager;
import legacyconnector.v1_7_10.net.minecraft.block.Block;
import legacyconnector.v1_7_10.net.minecraft.block.BlockPistonBase;
import legacyconnector.v1_7_10.net.minecraft.init.Blocks;
import legacyconnector.v1_7_10.net.minecraft.init.Items;
import legacyconnector.v1_7_10.net.minecraft.item.ItemHangingEntity;
import legacyconnector.v1_7_10.net.minecraft.item.ItemSeeds;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagCompound;
import legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagList;
import legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagString;
import legacyconnector.v1_7_10.net.minecraft.util.MovingObjectPosition;
import legacyconnector.v1_7_10.net.minecraft.util.StringTranslate;
import legacyconnector.v1_7_10.net.minecraft.world.World;
import legacyconnector.v1_7_10.net.minecraft.world.WorldProvider;
import legacyconnector.v1_7_10.net.minecraft.world.WorldSettings;
import legacyconnector.v1_7_10.net.minecraft.world.WorldType;
import legacyconnector.v1_7_10.net.minecraft.world.biome.BiomeGenBase;
import legacyconnector.v1_7_10.net.minecraft.world.gen.ChunkProviderGenerate;
import legacyconnector.v1_7_10.net.minecraftforge.event.terraingen.BiomeEvent;
import net.neoforged.fml.loading.FMLPaths;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import testmod1710.OldIcons1710;
import testmod1710.OwnProvider1710;

/** Members of 1.2.5 to 1.7.2 that single mods use, on the 1.7.10 shim. */
class OldMembersTest {
    @TempDir
    static Path gameDir;

    @BeforeAll
    static void game() {
        if (FMLPaths.GAMEDIR.get() == null) FMLPaths.loadAbsolutePaths(gameDir); // FML's Loader keeps the game folder
        org.kylebeep.legacyconnector.GameForTests.boot();
    }

    private static byte[] written(NBTTagList list) throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        legacyconnector.v1_6_4.facade.net.minecraft.nbt.NBTTagList.write(list, new DataOutputStream(out));
        return out.toByteArray();
    }

    @Test
    void aTagListOnItsOwn() throws Exception {
        assertArrayEquals(new byte[] {1, 0, 0, 0, 0}, written(new NBTTagList()));
        NBTTagList words = new NBTTagList();
        words.appendTag(new NBTTagString("ab"));
        words.appendTag(new NBTTagString("c"));
        byte[] bytes = written(words);
        assertArrayEquals(new byte[] {8, 0, 0, 0, 2, 0, 2, 'a', 'b', 0, 1, 'c'}, bytes);
        NBTTagList read = new NBTTagList();
        read.appendTag(new NBTTagCompound());
        legacyconnector.v1_6_4.facade.net.minecraft.nbt.NBTTagList.load(read, new DataInputStream(new ByteArrayInputStream(bytes)));
        assertEquals(2, read.tagCount());
        assertEquals("c", read.getStringTagAt(1));
    }

    @Test
    void theSignPacketKeepsItsOwnLines() throws Exception {
        String[] lines = {"a", "", "c", "d"};
        Packet130UpdateSign packet = new Packet130UpdateSign(-3, 70, 9, lines);
        lines[0] = "changed";
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        packet.writePacketData(new DataOutputStream(out));
        Packet130UpdateSign read = new Packet130UpdateSign();
        read.readPacketData(new DataInputStream(new ByteArrayInputStream(out.toByteArray())));
        assertEquals(List.of(-3, 70, 9), List.of(read.xPosition, read.yPosition, read.zPosition));
        assertArrayEquals(new String[] {"a", "", "c", "d"}, read.signLines);
        assertEquals(130, read.getPacketId());
        assertEquals(3, read.getPacketSize());
    }

    @Test
    void theAttachPacketOnTheWire() throws Exception {
        Packet39AttachEntity packet = new Packet39AttachEntity();
        packet.ridingEntityId = 5;
        packet.vehicleEntityId = -1;
        packet.attachState = 1;
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        packet.writePacketData(new DataOutputStream(out));
        assertArrayEquals(new byte[] {0, 0, 0, 5, -1, -1, -1, -1, 1}, out.toByteArray());
        assertEquals(39, packet.getPacketId());
    }

    @Test
    void theStateOfAMod() {
        ModMetadata meta = new ModMetadata();
        meta.modId = "statetest";
        DummyModContainer mod = new DummyModContainer(meta);
        assertEquals(ModState.AVAILABLE, Loader.instance().getModState(mod));
        LoadController.mcc$modState("statetest", ModState.PREINITIALIZED);
        assertEquals(ModState.PREINITIALIZED, Loader.instance().getModState(mod));
        LoadController.mcc$modState("statetest", ModState.ERRORED);
        assertEquals(ModState.ERRORED, Loader.instance().getModState(mod));
    }

    private static World ownWorld(WorldProvider provider) {
        return new World(null, "ship", new WorldSettings(77L, WorldSettings.GameType.SURVIVAL, false, false, WorldType.DEFAULT), provider, null);
    }

    /** A world a mod builds has the provider and the info the mod gave it. */
    @Test
    void aWorldKeepsTheProviderItWasGiven() {
        OwnProvider1710 provider = new OwnProvider1710();
        World world = ownWorld(provider);
        assertSame(provider, World.mcc$get$provider(world));
        assertSame(world, provider.worldObj);
        assertEquals("ship", world.getWorldInfo().getWorldName());
        assertEquals(77L, world.getWorldInfo().getSeed());
        // the provider of a world in play stays with that world
        World second = ownWorld(provider);
        assertSame(provider, World.mcc$get$provider(second));
        assertSame(world, provider.worldObj);
    }

    /** The info a save handler has comes before one made of the settings. */
    @Test
    void aWorldTakesTheInfoItsSaveHandlerHas() {
        var saved = new legacyconnector.v1_7_10.net.minecraft.world.storage.WorldInfo(new WorldSettings(5L, WorldSettings.GameType.SURVIVAL, false, false, WorldType.DEFAULT), "old");
        var handler = new legacyconnector.v1_7_10.net.minecraft.world.storage.SaveHandlerMP() {
            @Override
            public legacyconnector.v1_7_10.net.minecraft.world.storage.WorldInfo loadWorldInfo() {
                return saved;
            }
        };
        World world = new World(handler, "ship", new WorldSettings(77L, WorldSettings.GameType.SURVIVAL, false, false, WorldType.DEFAULT), new OwnProvider1710(), null);
        assertSame(saved, world.getWorldInfo());
        assertEquals("ship", world.getWorldInfo().getWorldName());
        assertEquals(5L, world.getWorldInfo().getSeed());
    }

    private static IHighlightHandler naming(ItemStack stack) {
        return (IHighlightHandler) Proxy.newProxyInstance(IHighlightHandler.class.getClassLoader(), new Class<?>[] {IHighlightHandler.class}, (p, m, a) -> stack);
    }

    /** Block id 0 stands for every block, and those handlers are asked first. */
    @Test
    void whoNamesTheBlockUnderTheCursor() {
        ItemStack ofAir = new ItemStack(Items.apple), ofAll = new ItemStack(Items.arrow);
        ItemInfo.highlightIdentifiers.clear();
        try {
            legacyconnector.v1_7_10.codechicken.nei.api.API.registerHighlightIdentifier(Blocks.air, naming(ofAir));
            legacyconnector.v1_6_4.facade.codechicken.nei.api.API.registerHighlightIdentifier(0, naming(ofAll));
            MovingObjectPosition hit = new MovingObjectPosition(0, 64, 0, 1, legacyconnector.v1_7_10.net.minecraft.util.Vec3.createVectorHelper(0, 64, 0));
            World empty = new World(null, "empty", (WorldSettings) null, (WorldProvider) null, null) {
                @Override
                public Block getBlock(int x, int y, int z) {
                    return Blocks.air;
                }
            };
            assertEquals(List.of(ofAll, ofAir), ItemInfo.getIdentifierItems(empty, null, hit));
        } finally {
            ItemInfo.highlightIdentifiers.clear();
        }
    }

    @Test
    void aRangeOfDamagesOfABlock() {
        var range = new legacyconnector.v1_7_10.codechicken.nei.MultiItemRange();
        assertSame(range, legacyconnector.v1_6_4.facade.codechicken.nei.MultiItemRange.add(range, Blocks.wool, 3, 5));
        assertEquals(3, range.mcc$stacks().size());
    }

    @Test
    void thePistonHeadTiles() {
        assertEquals(106, legacyconnector.v1_6_4.facade.net.minecraft.block.BlockPistonBase.getPistonExtensionTexture((BlockPistonBase) (Block) Blocks.sticky_piston));
        assertEquals(107, legacyconnector.v1_6_4.facade.net.minecraft.block.BlockPistonBase.getPistonExtensionTexture((BlockPistonBase) (Block) Blocks.piston));
    }

    @Test
    void theCropOfSeeds() {
        assertEquals(59, legacyconnector.v1_6_4.forward.Forward164.seedsBlockType((ItemSeeds) Items.wheat_seeds));
    }

    /** The third argument is the starting value, until a listener sets a block. */
    @Test
    void theVillageBlockEventInIds() {
        var event = new BiomeEvent.GetVillageBlockID(null, Blocks.log, 2);
        assertEquals(17, legacyconnector.v1_6_4.facade.net.minecraftforge.event.terraingen.BiomeEvent$GetVillageBlockID.mcc$get$original(event));
        assertEquals(2, legacyconnector.v1_6_4.facade.net.minecraftforge.event.terraingen.BiomeEvent$GetVillageBlockID.mcc$get$replacement(event));
        legacyconnector.v1_6_4.facade.net.minecraftforge.event.terraingen.BiomeEvent$GetVillageBlockID.mcc$set$replacement(event, 24);
        assertSame(Blocks.sandstone, event.replacement);
        assertEquals(24, legacyconnector.v1_6_4.facade.net.minecraftforge.event.terraingen.BiomeEvent$GetVillageBlockID.mcc$get$replacement(event));
    }

    @Test
    void theNameOfATanksLiquid() {
        LiquidTank tank = new LiquidTank(1000);
        assertNull(tank.getLiquidName());
        tank.setLiquid(new LiquidStack(9, 500));
        assertEquals("Water", tank.getLiquidName());
    }

    /** The old arrays hold 128 blocks a column, the generator 256. */
    @Test
    void terrainAsBlockIds() {
        ChunkProviderGenerate generator = new ChunkProviderGenerate(null, 1L, false) {
            @Override
            public void func_147424_a(int cx, int cz, Block[] blocks) {
                blocks[256 * 5 + 127] = Blocks.stone;
                blocks[256 * 5 + 128] = Blocks.stone;
                blocks[256 * 6] = Blocks.water;
            }

            @Override
            public void replaceBlocksForBiome(int cx, int cz, Block[] blocks, byte[] meta, BiomeGenBase[] biomes) {
                blocks[128 * 5 + 127] = Blocks.grass;
                blocks[128 * 6] = null;
            }
        };
        byte[] ids = new byte[32768];
        ids[3] = 7;
        legacyconnector.v1_6_4.facade.net.minecraft.world.gen.ChunkProviderGenerate.generateTerrain(generator, 0, 0, ids);
        byte[] expected = new byte[32768];
        expected[128 * 5 + 127] = 1;
        expected[128 * 6] = 9;
        assertArrayEquals(expected, ids);
        legacyconnector.v1_6_4.facade.net.minecraft.world.gen.ChunkProviderGenerate.replaceBlocksForBiome(generator, 0, 0, ids, null);
        expected[128 * 5 + 127] = 2;
        expected[128 * 6] = 0;
        assertArrayEquals(expected, ids);
    }

    @Test
    void theIconOfAnItemInUse() {
        ItemStack stack = new ItemStack(Items.apple);
        assertEquals(107, legacyconnector.v1_6_4.facade.net.minecraft.item.Item.getIconIndex(new OldIcons1710(), stack, 2, null, stack, 5));
        // an override that asks its super class does not end up in itself again
        assertEquals(1000, legacyconnector.v1_6_4.facade.net.minecraft.item.Item.getIconIndex(new OldIcons1710.Asking(), null, 2, null, null, 5));
    }

    @Test
    void theTranslationTable() throws Exception {
        var instance = StringTranslate.class.getDeclaredMethod("getInstance");
        instance.setAccessible(true);
        StringTranslate translate = (StringTranslate) instance.invoke(null);
        legacyconnector.v1_6_4.facade.net.minecraft.util.StringTranslate.mcc$get$translateTable(translate).setProperty("old.members.test", "Wort");
        assertEquals("Wort", translate.translateKey("old.members.test"));
    }

    @Test
    void vanillasHangingItemsAreOfTheirClass() {
        assertEquals(ItemHangingEntity.class, Items.painting.getClass());
        assertEquals(ItemHangingEntity.class, Items.item_frame.getClass());
        new ItemHangingEntity(String.class); // any class: it hangs nothing
    }

    /** Forestry's chances were whole percents. */
    @Test
    void theCentrifugesPercents() {
        Map<ItemStack, Float> got = new HashMap<>();
        ICentrifugeManager manager = (ICentrifugeManager) Proxy.newProxyInstance(ICentrifugeManager.class.getClassLoader(), new Class<?>[] {ICentrifugeManager.class}, (p, m, a) -> {
            if (m.getName().equals("addRecipe")) for (Object o : a) if (o instanceof Map<?, ?> products) products.forEach((k, v) -> got.put((ItemStack) k, (Float) v));
            return null;
        });
        ItemStack comb = new ItemStack(Items.apple), wax = new ItemStack(Items.arrow), honey = new ItemStack(Items.sugar);
        legacyconnector.v1_6_4.facade.forestry.api.recipes.ICentrifugeManager.addRecipe(manager, 20, comb, new ItemStack[] {wax, honey}, new int[] {100, 35});
        assertEquals(Map.of(wax, 1.0F, honey, 0.35F), got);
    }

    @Test
    void idsUsedAboveAreVanillas() {
        assertEquals(1, Ids.blockId(Blocks.stone));
    }
}
