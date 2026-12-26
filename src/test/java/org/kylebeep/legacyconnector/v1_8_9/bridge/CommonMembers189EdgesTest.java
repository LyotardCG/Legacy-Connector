package org.kylebeep.legacyconnector.v1_8_9.bridge;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.block.BlockGrass;
import legacyconnector.v1_12_2.net.minecraft.block.BlockLeaves;
import legacyconnector.v1_12_2.net.minecraft.block.BlockLilyPad;
import legacyconnector.v1_12_2.net.minecraft.block.BlockTallGrass;
import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.entity.item.EntityItem;
import legacyconnector.v1_12_2.net.minecraft.entity.monster.EntityCreeper;
import legacyconnector.v1_12_2.net.minecraft.init.Items;
import legacyconnector.v1_12_2.net.minecraft.item.ItemBucketMilk;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.network.play.server.SPacketEntityMetadata;
import legacyconnector.v1_12_2.net.minecraft.tileentity.TileEntityBrewingStand;
import legacyconnector.v1_12_2.net.minecraft.util.NonNullList;
import legacyconnector.v1_12_2.net.minecraft.util.WeightedRandomFishable;
import legacyconnector.v1_12_2.net.minecraft.world.ColorizerGrass;
import legacyconnector.v1_12_2.net.minecraftforge.common.FishingHooks;
import legacyconnector.v1_12_2.net.minecraftforge.common.MinecraftForge;
import legacyconnector.v1_12_2.net.minecraftforge.event.ForgeEventFactory;
import legacyconnector.v1_12_2.net.minecraftforge.event.brewing.PotionBrewEvent;
import legacyconnector.v1_12_2.net.minecraftforge.event.entity.player.PlayerInteractEvent;
import legacyconnector.v1_12_2.net.minecraftforge.fml.common.eventhandler.Event;
import legacyconnector.v1_12_2.net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** What the 1.8.9 members do besides answering: who is asked, what stays, what a refusal leaves behind. */
class CommonMembers189EdgesTest {
    private static sun.misc.Unsafe unsafe;

    @BeforeAll
    static void boot() throws ReflectiveOperationException {
        org.kylebeep.legacyconnector.GameForTests.boot();
        var f = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
        f.setAccessible(true);
        unsafe = (sun.misc.Unsafe) f.get(null);
    }

    /** An entity nothing of the game stands behind: only the values a mod added. */
    private static Watching alone() {
        return new Watching(null);
    }

    /** An entity with a host but without a world. */
    private static Watching entity() throws ReflectiveOperationException {
        return new Watching((net.minecraft.world.entity.Entity) unsafe.allocateInstance(org.kylebeep.legacyconnector.v1_12_2.entity.EntityHost1122.class));
    }

    static class Watching extends testmod1122.HookEntity {
        int told = -1;

        Watching(net.minecraft.world.entity.Entity modern) {
            super(modern);
        }

        @Override
        public void onDataWatcherUpdate(int id) {
            told = id;
        }
    }

    @Test
    void theCatchesAPredicateAcceptsAreKept() {
        var before = List.copyOf(FishingHooks.fish);
        try {
            var mine = new WeightedRandomFishable(new ItemStack(Items.APPLE), 7);
            FishingHooks.addFish(mine);
            FishingHooks.removeFish(w -> w == mine);
            assertEquals(List.of(mine), FishingHooks.fish);
        } finally {
            FishingHooks.fish.clear();
            FishingHooks.fish.addAll(before);
        }
    }

    @Test
    void onlyTheOldIdsAndNamesAreTaken() {
        assertTrue(assertThrows(IllegalArgumentException.class, () -> EntityIds189.add(Entity.class, "edges.one", 50)).getMessage().endsWith("50"));
        assertThrows(IllegalArgumentException.class, () -> EntityIds189.add(Entity.class, "Creeper", 239));
        assertThrows(IllegalArgumentException.class, () -> EntityIds189.add(Entity.class, "edges.two", 256));
        assertThrows(IllegalArgumentException.class, () -> EntityIds189.add(Entity.class, "edges.zero", 0));
        // 1.9's stray has 6, which was free
        EntityIds189.add(testmod1122.HookEntity.class, "edges.three", 6);
        assertSame(testmod1122.HookEntity.class, EntityIds189.ID_TO_CLASS.get(6));
        assertThrows(IllegalArgumentException.class, () -> EntityIds189.add(Entity.class, "edges.four", 6));
        assertThrows(IllegalArgumentException.class, () -> EntityIds189.add(Entity.class, "edges.three", 238));
        assertNull(EntityIds189.ID_TO_CLASS.get(238));
        EntityIds189.ID_TO_CLASS.put(238, testmod1122.HookEntity.class);
        assertSame(testmod1122.HookEntity.class, EntityIds189.ID_TO_CLASS.get(238));
        assertSame(EntityItem.class, EntityIds189.ID_TO_CLASS.get(1));
        assertSame(EntityCreeper.class, EntityIds189.ID_TO_CLASS.get(50));
        assertEquals(50, EntityIds189.number(EntityCreeper.class));
    }

    @Test
    void aCancelledClickDeniesTheItem() {
        var event = new PlayerInteractEvent.RightClickItem(testmod1122Player(), legacyconnector.v1_12_2.net.minecraft.util.EnumHand.MAIN_HAND);
        assertEquals(Event.Result.DEFAULT, Redirects189.useItem(event));
        event.setCanceled(true);
        assertEquals(Event.Result.DENY, Redirects189.useItem(event));
        assertTrue(event.isCanceled());
    }

    private static testmod1122.ClickingPlayer testmod1122Player() {
        try {
            return testmod1122.ClickingPlayer.of(new ItemStack(Items.APPLE));
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    @Test
    void receivedValuesCountAsAChangeUntilTaken() throws Exception {
        var entity = alone();
        var watcher = entity.getDataWatcher();
        watcher.addObject(20, 4);
        // a new object is marked, but that alone is no change
        assertFalse(watcher.hasObjectChanged());
        assertNull(watcher.getChanged());
        watcher.updateObject(20, 5);
        assertEquals(1, watcher.getChanged().size());
        assertFalse(watcher.hasObjectChanged());
        entity.told = -1;
        watcher.mcc$received();
        assertTrue(watcher.hasObjectChanged());
        assertNull(watcher.getChanged());
        assertFalse(watcher.hasObjectChanged());
        watcher.updateObject(20, 5);
        assertEquals(-1, entity.told);
        watcher.updateObject(20, 6);
        assertEquals(20, entity.told);
        assertTrue(watcher.hasObjectChanged());
        watcher.func_111144_e();
        assertFalse(watcher.hasObjectChanged());
    }

    /** The layer sends a mod's values itself, by their marks. */
    @Test
    void aPacketLeavesTheMarks() throws Exception {
        var entity = alone();
        var watcher = entity.getDataWatcher();
        watcher.addObject(20, 5);
        watcher.getChanged();
        watcher.updateObject(20, 6);
        var packet = new SPacketEntityMetadata(3, watcher, false);
        assertEquals(1, packet.mcc$watched().size());
        assertTrue(watcher.hasObjectChanged());
        assertEquals(1, watcher.getChanged().size());
        watcher.updateObject(20, 7);
        assertEquals(1, new SPacketEntityMetadata(3, entity.getDataManager(), false).getDataManagerEntries().size());
        new SPacketEntityMetadata(3, entity.getDataManager(), true);
        assertTrue(entity.getDataManager().isDirty());
    }

    @Test
    void theFireResistanceStays() throws Exception {
        var entity = entity();
        assertEquals(1, entity.getFireImmuneTicks());
        var field = Entity.class.getDeclaredField("mcc$fireResistance");
        field.setAccessible(true);
        var player = testmod1122Player();
        field.set(player, -1);
        assertEquals(20, player.getFireImmuneTicks());
        field.set(entity, 40);
        assertEquals(40, entity.getFireImmuneTicks());
        assertEquals(40, Entity.mcc$get$fireResistance(entity));
        // each host asks the legacy entity
        for (String host : List.of("EntityHost1122", "MobHost1122", "ProjectileHost1122")) {
            Class<?> c = Class.forName("org.kylebeep.legacyconnector.v1_12_2.entity." + host);
            Object o = unsafe.allocateInstance(c);
            var ask = c.getDeclaredMethod("getFireImmuneTicks");
            ask.setAccessible(true);
            assertEquals(ask.invoke(o), ask.invoke(o));
            var legacy = c.getDeclaredField("legacy");
            legacy.setAccessible(true);
            legacy.set(o, entity);
            assertEquals(40, ask.invoke(o), host);
        }
    }

    public static class Brews {
        boolean cancel, keep;
        ItemStack given;
        int done;

        @SubscribeEvent
        public void pre(PotionBrewEvent.Pre event) {
            given = event.getItem(0);
            if (!keep) for (int i = 0; i < event.getLength(); i++) event.setItem(i, new ItemStack(Items.STICK));
            else event.setItem(1, new ItemStack(Items.STICK));
            if (cancel) event.setCanceled(true);
        }

        @SubscribeEvent
        public void post(PotionBrewEvent.Post event) {
            done++;
        }
    }

    @Test
    void aRefusedBrewTakesWhatTheHandlerLeft() {
        var brews = new Brews();
        MinecraftForge.EVENT_BUS.register(brews);
        try {
            NonNullList<ItemStack> stacks = NonNullList.withSize(2, ItemStack.EMPTY);
            ItemStack apple = new ItemStack(Items.APPLE);
            stacks.set(0, apple);
            assertFalse(ForgeEventFactory.onPotionAttemptBrew(stacks));
            assertNotSame(apple, brews.given);
            assertSame(apple, stacks.get(0));
            brews.cancel = brews.keep = true;
            assertTrue(ForgeEventFactory.onPotionAttemptBrew(stacks));
            assertSame(Items.APPLE, stacks.get(0).getItem());
            assertSame(Items.STICK, stacks.get(1).getItem());
            assertEquals(1, brews.done);
            brews.keep = false;
            stacks.set(1, ItemStack.EMPTY);
            assertTrue(ForgeEventFactory.onPotionAttemptBrew(stacks));
            assertSame(Items.STICK, stacks.get(0).getItem());
            assertEquals(1, brews.done);
        } finally {
            MinecraftForge.EVENT_BUS.unregister(brews);
        }
    }

    @Test
    void aStandsBottles() {
        var stand = new TileEntityBrewingStand();
        stand.setInventorySlotContents(1, new ItemStack(Items.GLASS_BOTTLE));
        stand.setInventorySlotContents(3, new ItemStack(Items.APPLE));
        assertArrayEquals(new boolean[] {false, true, false}, stand.createFilledSlotsArray());
        assertEquals("container.brewing", stand.getName());
    }

    /** The game's stand answers for itself: its name, and what it takes by today's recipes. */
    @Test
    void theGamesStand() {
        var modern = new net.minecraft.world.level.block.entity.BrewingStandBlockEntity(net.minecraft.core.BlockPos.ZERO,
                net.minecraft.world.level.block.Blocks.BREWING_STAND.defaultBlockState());
        var view = new TileEntityBrewingStand(modern);
        assertFalse(view.hasCustomName());
        assertEquals("container.brewing", view.getName());
        assertTrue(view.isItemValidForSlot(4, new ItemStack(Items.BLAZE_POWDER)));
        view.setInventorySlotContents(0, new ItemStack(Items.GLASS_BOTTLE));
        assertEquals(net.minecraft.world.item.Items.GLASS_BOTTLE, modern.getItem(0).getItem());
        assertFalse(view.isItemValidForSlot(0, new ItemStack(Items.GLASS_BOTTLE)));
    }

    @Test
    void theGreenOfPlants() throws Exception {
        int green = ColorizerGrass.getGrassColor(0.5D, 1.0D);
        assertEquals(green, ((BlockGrass) unsafe.allocateInstance(BlockGrass.class)).getBlockColor());
        assertEquals(green, ((BlockTallGrass) unsafe.allocateInstance(BlockTallGrass.class)).getBlockColor());
        assertEquals(7455580, ((BlockLilyPad) unsafe.allocateInstance(BlockLilyPad.class)).getBlockColor());
        assertSame(BlockLeaves.class, BlockLeaves.class.getMethod("getBlockColor").getDeclaringClass());
    }

    @Test
    void aMilkBucketHoldsAFluidHandler() {
        assertNotNull(new ItemBucketMilk().initCapabilities(new ItemStack(Items.MILK_BUCKET), null));
    }
}
