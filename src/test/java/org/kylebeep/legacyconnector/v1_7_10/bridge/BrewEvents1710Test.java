package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_7_10.cpw.mods.fml.common.eventhandler.SubscribeEvent;
import legacyconnector.v1_7_10.net.minecraftforge.common.MinecraftForge;
import legacyconnector.v1_7_10.net.minecraftforge.event.brewing.PotionBrewEvent;
import legacyconnector.v1_7_10.net.minecraftforge.event.brewing.PotionBrewedEvent;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** What a 1.7.10 listener puts into the brewing stand's stacks arrives in the stand. */
class BrewEvents1710Test {
    public static class Brewer {
        boolean stop;
        final List<Object> brewed = new ArrayList<>();

        @SubscribeEvent
        public void before(PotionBrewEvent.Pre event) {
            assertNull(event.getItem(1), "an empty slot");
            event.setItem(0, null);
            if (stop) event.setCanceled(true);
        }

        @SubscribeEvent
        public void after(PotionBrewedEvent event) {
            brewed.add(event);
            event.brewingStacks[2] = null;
        }
    }

    private final Brewer brewer = new Brewer();

    @BeforeAll static void boot() {
        GameForTests.boot();
    }

    @BeforeEach void listen() {
        MinecraftForge.EVENT_BUS.register(brewer);
    }

    @AfterEach void leave() {
        MinecraftForge.EVENT_BUS.unregister(brewer);
    }

    private static NonNullList<ItemStack> stand() {
        var stacks = NonNullList.withSize(5, ItemStack.EMPTY);
        stacks.set(0, new ItemStack(Items.GLASS_BOTTLE));
        stacks.set(2, new ItemStack(Items.GLASS_BOTTLE));
        stacks.set(3, new ItemStack(Items.SUGAR));
        stacks.set(4, new ItemStack(Items.BLAZE_POWDER));
        return stacks;
    }

    @Test void aStoppedBrewKeepsWhatTheListenerPutIn() {
        brewer.stop = true;
        var stacks = stand();
        var event = new net.neoforged.neoforge.event.brewing.PotionBrewEvent.Pre(stacks);
        BrewEvents1710.before(event);
        assertTrue(event.isCanceled());
        assertTrue(event.getItem(0).isEmpty());
        assertSame(stacks.get(3), event.getItem(3), "untouched");
    }

    @Test void aBrewThatGoesOnIsLeftAlone() {
        var event = new net.neoforged.neoforge.event.brewing.PotionBrewEvent.Pre(stand());
        BrewEvents1710.before(event);
        assertFalse(event.isCanceled());
        assertFalse(event.getItem(0).isEmpty(), "Forge read the stacks back only from a canceled event");
    }

    @Test void theBrewedStacksAreWrittenBackAndTheOldEventHearsIt() {
        var event = new net.neoforged.neoforge.event.brewing.PotionBrewEvent.Post(stand());
        BrewEvents1710.after(event);
        assertEquals(1, brewer.brewed.size());
        assertTrue(event.getItem(2).isEmpty());
        assertFalse(event.getItem(0).isEmpty());
        assertTrue(event.getItem(4).is(Items.BLAZE_POWDER));
    }
}
