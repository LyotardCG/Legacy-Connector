package org.kylebeep.legacyconnector.v1_7_10.bridge;

import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import legacyconnector.v1_7_10.net.minecraftforge.common.MinecraftForge;
import net.neoforged.neoforge.event.brewing.PotionBrewEvent;

/**
 * The brewing stand's events for 1.7.10 mods. They saw four stacks (the bottles and the ingredient); the fuel slot the stand has since is not shown.
 * A canceled {@code Pre} stops the brew and leaves what the listeners put in, as NeoForge does itself then (it also posts {@code Post} if that changed
 * anything).
 */
final class BrewEvents1710 {
    private static final int SLOTS = 4;

    private BrewEvents1710() {}

    static void before(PotionBrewEvent.Pre e) {
        if (!MinecraftForge.EVENT_BUS.mcc$hasListeners(legacyconnector.v1_7_10.net.minecraftforge.event.brewing.PotionBrewEvent.Pre.class)) return;
        ItemStack[] stacks = stacks(e), before = stacks.clone();
        if (!MinecraftForge.EVENT_BUS.post(new legacyconnector.v1_7_10.net.minecraftforge.event.brewing.PotionBrewEvent.Pre(stacks))) return;
        write(e, stacks, before);
        e.setCanceled(true);
    }

    static void after(PotionBrewEvent.Post e) {
        if (!MinecraftForge.EVENT_BUS.mcc$hasListeners(legacyconnector.v1_7_10.net.minecraftforge.event.brewing.PotionBrewEvent.Post.class)) return;
        ItemStack[] stacks = stacks(e), before = stacks.clone();
        MinecraftForge.EVENT_BUS.post(new legacyconnector.v1_7_10.net.minecraftforge.event.brewing.PotionBrewEvent.Post(stacks));
        write(e, stacks, before);
    }

    private static ItemStack[] stacks(PotionBrewEvent e) {
        ItemStack[] stacks = new ItemStack[Math.min(SLOTS, e.getLength())];
        for (int i = 0; i < stacks.length; i++) stacks[i] = e.getItem(i).isEmpty() ? null : ItemStack.mcc$wrap(e.getItem(i));
        return stacks;
    }

    /** Untouched slots keep their modern stack and its components. */
    private static void write(PotionBrewEvent e, ItemStack[] stacks, ItemStack[] before) {
        for (int i = 0; i < stacks.length; i++) {
            if (stacks[i] == before[i]) continue;
            var back = ItemStack.mcc$toModern(stacks[i]);
            e.setItem(i, back == null ? net.minecraft.world.item.ItemStack.EMPTY : back);
        }
    }
}
