package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import legacyconnector.v1_7_10.cpw.mods.fml.common.event.FMLModIdMappingEvent;
import legacyconnector.v1_7_10.net.minecraft.block.Block;
import legacyconnector.v1_7_10.net.minecraft.init.Blocks;
import legacyconnector.v1_7_10.net.minecraft.item.Item;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import legacyconnector.v1_7_10.net.minecraftforge.oredict.OreDictionary;
import net.minecraft.core.registries.BuiltInRegistries;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.core.numbers.WorldNumbers;

/** The 1.7.10 shim's numbers while a world is open. */
@org.junit.jupiter.api.extension.ExtendWith(org.kylebeep.legacyconnector.NumberTablesReset.class)
class Numbers1710Test {
    private final List<FMLModIdMappingEvent> events = new ArrayList<>();
    private final Numbers1710 lane = new Numbers1710(events::add);

    @BeforeAll
    static void boot() throws Exception {
        GameForTests.boot();
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta();
    }

    @AfterEach
    void leave() {
        lane.use(null, false);
    }

    private static Item wrapper(net.minecraft.world.item.Item modern) {
        return ItemStack.mcc$wrap(new net.minecraft.world.item.ItemStack(modern)).getItem();
    }

    @Test
    void theOldGamesNumbersNeverMove() {
        lane.use(lane.build(Map.of(), false), true);
        assertEquals(1, Block.getIdFromBlock(Blocks.stone));
        assertSame(Blocks.stone, Block.getBlockById(1));
        assertEquals(264, Item.getIdFromItem(Item.getItemById(264)));
        assertNull(Item.getItemById(-1));
    }

    @Test
    void whatTheModernGameAddedFitsAShortInANewWorld() {
        Item elytra = wrapper(net.minecraft.world.item.Items.ELYTRA);
        int before = Item.getIdFromItem(elytra);
        assertEquals(20000 + BuiltInRegistries.ITEM.getId(net.minecraft.world.item.Items.ELYTRA), before);
        lane.use(lane.build(Map.of(), false), true);
        int now = Item.getIdFromItem(elytra);
        assertTrue(now >= 4096 && now < 20000, "" + now);
        assertSame(elytra, Item.getItemById(now));
        lane.use(null, true);
        assertEquals(before, Item.getIdFromItem(elytra));
        assertSame(elytra, Item.getItemById(before));
    }

    @Test
    void anOlderWorldKeepsTheNumbersItsModsSaved() {
        Item elytra = wrapper(net.minecraft.world.item.Items.ELYTRA);
        int before = Item.getIdFromItem(elytra);
        lane.use(lane.build(Map.of(), true), true);
        assertEquals(before, Item.getIdFromItem(elytra));
        Block deepslate = BlockBridge.legacyBlock(net.minecraft.world.level.block.Blocks.CALCITE.defaultBlockState());
        assertSame(Item.getItemFromBlock(deepslate), Item.getItemById(20000 + BuiltInRegistries.ITEM.getId(net.minecraft.world.item.Items.CALCITE)));
    }

    @Test
    void aBlocksNumberDoesNotDependOnWhoIsAskedFirst() {
        lane.use(lane.build(Map.of(), false), true);
        var bush = net.minecraft.world.level.block.Blocks.SWEET_BERRY_BUSH;
        int number = lane.build(Map.of(), false).get("block").modern(BuiltInRegistries.BLOCK.getId(bush));
        assertTrue(number > 0 && number < 4096, "" + number);
        assertEquals(number, Block.getIdFromBlock(BlockBridge.legacyBlock(bush.defaultBlockState())));
        Item.getIdFromItem(wrapper(net.minecraft.world.item.Items.SWEET_BERRIES));
        IdCache.invalidate();
        assertEquals(number, Block.getIdFromBlock(BlockBridge.legacyBlock(bush.defaultBlockState())));
    }

    @Test
    void everyBlockIsFoundByItsNumber() {
        lane.use(lane.build(Map.of(), false), true);
        Map<Integer, Block> seen = new HashMap<>();
        for (var modern : BuiltInRegistries.BLOCK) {
            Block b = BlockBridge.legacyBlock(modern.defaultBlockState());
            int id = Block.getIdFromBlock(b);
            assertSame(b, Block.getBlockById(id), modern + " " + id);
            Block other = seen.put(id, b);
            assertTrue(other == null || other == b, modern + " " + id);
            if (BuiltInRegistries.BLOCK.getKey(modern).getNamespace().equals("minecraft")) assertTrue(id < 4096, modern + " " + id);
        }
    }

    @Test
    void everyItemIsFoundByItsNumberAlsoThroughAShort() {
        for (boolean older : new boolean[] {false, true}) {
            lane.use(lane.build(Map.of(), older), true);
            for (var modern : BuiltInRegistries.ITEM) {
                if (modern == net.minecraft.world.item.Items.AIR) continue;
                Item item = wrapper(modern);
                // another test put its item into the registry past the layer, which numbers what a mod registers
                if (modern instanceof org.kylebeep.legacyconnector.v1_7_10.adapter.LegacyItemHolder && ItemBridge.nameOf(item) == null) continue;
                int id = Item.getIdFromItem(item);
                assertNotEquals(65535, id);
                assertSame(item, Item.getItemById(id), modern + " " + id);
                assertSame(item, Item.getItemById((short) id), modern + " " + id);
            }
        }
    }

    @Test
    void theOreDictionaryAndTheModsLearnOfIt() {
        Item elytra = wrapper(net.minecraft.world.item.Items.ELYTRA);
        OreDictionary.registerOre("testWings", new ItemStack(elytra, 1, 0));
        int ore = OreDictionary.getOreID("testWings");
        lane.use(lane.build(Map.of(), false), true);
        assertTrue(java.util.Arrays.stream(OreDictionary.getOreIDs(new ItemStack(elytra, 1, 0))).anyMatch(i -> i == ore));
        var event = events.get(0);
        int now = Item.getIdFromItem(elytra);
        var moved = event.remappedIds.stream().filter(r -> r.newId == now && r.remapTarget == FMLModIdMappingEvent.RemapTarget.ITEM).findFirst().orElseThrow();
        assertEquals("minecraft:elytra", moved.tag);
        for (int i = 1; i < event.remappedIds.size(); i++) assertTrue(event.remappedIds.get(i - 1).newId <= event.remappedIds.get(i).newId);
        lane.use(null, true);
        assertTrue(events.get(1).remappedIds.isEmpty());
        assertTrue(java.util.Arrays.stream(OreDictionary.getOreIDs(new ItemStack(elytra, 1, 0))).anyMatch(i -> i == ore));
    }

    @Test
    void aModsBlocksAndItemsFollowTheWorldsList() {
        var blocks = List.of(new WorldNumbers.Entry("a:one", false, 423, 423, WorldNumbers.Place.LOW), new WorldNumbers.Entry("b:two", false, 424, 424, WorldNumbers.Place.LOW));
        var saved = Numbers1710.build(blocks, List.of(), Map.of(), false);
        var turned = List.of(new WorldNumbers.Entry("b:two", false, 423, 423, WorldNumbers.Place.LOW), new WorldNumbers.Entry("a:one", false, 424, 424, WorldNumbers.Place.LOW));
        var slab = new WorldNumbers.Entry("minecraft:new_slab", true, 3, 20003, WorldNumbers.Place.LOW);
        var w = Numbers1710.build(turned, List.of(slab), Map.of("block", saved.get("block").saved()), false);
        assertEquals(424, w.get("block").own(423));
        assertEquals(423, w.get("block").own(424));
        assertEquals(425, w.get("item").modern(3), "not a number of a block");
        var later = Numbers1710.build(List.of(blocks.get(0), blocks.get(1), new WorldNumbers.Entry("c:three", false, 425, 425, WorldNumbers.Place.LOW)), List.of(slab),
                Map.of("block", w.get("block").saved(), "item", w.get("item").saved()), false);
        assertEquals(426, later.get("block").own(425), "425 is an item's");
    }

    /** Another thread may be reading the ore dictionary while a world opens or closes: the map it holds stays whole, a finished one takes its place. */
    @Test
    void theOreDictionarysMapIsReplacedNotEmptied() throws ReflectiveOperationException {
        Item elytra = wrapper(net.minecraft.world.item.Items.ELYTRA);
        OreDictionary.registerOre("itemNumbersTestWings", new ItemStack(elytra, 1, OreDictionary.WILDCARD_VALUE));
        int id = OreDictionary.getOreID("itemNumbersTestWings");
        var field = OreDictionary.class.getDeclaredField("stackToId");
        field.setAccessible(true);
        var held = (Map<?, ?>) field.get(null);
        int before = Item.getIdFromItem(elytra);
        lane.use(lane.build(Map.of(), false), true);
        int now = Item.getIdFromItem(elytra);
        assertNotEquals(before, now);
        assertTrue(((List<?>) held.get(before)).contains(id), "what a reader holds");
        var baked = (Map<?, ?>) field.get(null);
        assertTrue(((List<?>) baked.get(now)).contains(id));
        assertFalse(baked.containsKey(before) && ((List<?>) baked.get(before)).contains(id));
        assertTrue(java.util.Arrays.stream(OreDictionary.getOreIDs(new ItemStack(elytra))).anyMatch(i -> i == id));
    }

    /** Builds from before the tables answered the numbers of the start in every world: such a world goes on with them, the modern blocks too. */
    @Test
    void aWorldOfAnEarlierBuildKeepsTheNumbersItHad() {
        Map<Object, Integer> before = new java.util.IdentityHashMap<>();
        for (var modern : BuiltInRegistries.BLOCK) {
            Block b = BlockBridge.legacyBlock(modern.defaultBlockState());
            if (b != null) before.put(b, Block.getIdFromBlock(b));
        }
        for (var modern : BuiltInRegistries.ITEM) {
            if (modern != net.minecraft.world.item.Items.AIR) before.put(wrapper(modern), Item.getIdFromItem(wrapper(modern)));
        }
        lane.use(lane.build(Map.of(), true), true);
        java.util.List<String> wrong = new java.util.ArrayList<>();
        before.forEach((o, n) -> {
            int now = o instanceof Block b ? Block.getIdFromBlock(b) : Item.getIdFromItem((Item) o);
            if (now != n) wrong.add(o + " " + n + " " + now);
        });
        assertEquals(java.util.List.of(), wrong);
    }
}
