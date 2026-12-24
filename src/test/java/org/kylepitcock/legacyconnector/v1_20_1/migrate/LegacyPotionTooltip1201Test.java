package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * The put-back {@code PotionUtils.addPotionTooltip} keeps 1.19.2's body so mods' injections into it apply (the attribute lines' formatting, hiding them);
 * the lines it writes are 1.21.1's own, and the potion items take it only when a translated mixin hooks it.
 */
class LegacyPotionTooltip1201Test {
    @BeforeAll
    static void boot() throws ReflectiveOperationException {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    private static ItemStack potion(net.minecraft.core.Holder<net.minecraft.world.item.alchemy.Potion> p) {
        ItemStack stack = new ItemStack(Items.POTION);
        stack.set(DataComponents.POTION_CONTENTS, new PotionContents(p));
        return stack;
    }

    private static List<String> vanilla(ItemStack stack, float factor) {
        List<Component> lines = new ArrayList<>();
        stack.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY).addPotionTooltip(lines::add, factor, 20.0f);
        return lines.stream().map(Component::getString).toList();
    }

    private static List<String> putBack(ItemStack stack, float factor) {
        List<Component> lines = new ArrayList<>();
        LegacyPotionUtils.addPotionTooltip(stack, lines, factor);
        return lines.stream().map(Component::getString).toList();
    }

    @Test
    void thePutBackWritesTheLines1211Writes() {
        // an amplifier (strong regeneration), a long duration (long fire resistance), none (water). Potions with attribute lines are left to the client
        // scenarios (quark1192, apotheosis1192): NeoForge's attribute lines read the client options, and which side
        // NeoForge believes it runs on is fixed by the first test class of the JVM
        for (var p : List.of(Potions.NIGHT_VISION, Potions.STRONG_REGENERATION, Potions.LONG_FIRE_RESISTANCE, Potions.WATER)) {
            ItemStack stack = potion(p);
            assertEquals(vanilla(stack, 1.0f), putBack(stack, 1.0f), p.getRegisteredName());
            assertEquals(vanilla(stack, 0.125f), putBack(stack, 0.125f), p.getRegisteredName() + " as a tipped arrow");
        }
        assertTrue(putBack(potion(Potions.NIGHT_VISION)).stream().anyMatch(l -> !l.isEmpty()));
    }

    private static List<String> putBack(ItemStack stack) {
        return putBack(stack, 1.0f);
    }

    @Test
    void theEffectListOverloadWritesTheSame() {
        ItemStack stack = potion(Potions.STRONG_REGENERATION);
        List<Component> lines = new ArrayList<>();
        LegacyPotionUtils.addPotionTooltip(LegacyPotionUtils.getMobEffects(stack), lines, 1.0f);
        assertEquals(vanilla(stack, 1.0f), lines.stream().map(Component::getString).toList());
    }

    @Test
    void withoutAHookingMixinThePotionItemsKeep1211sPath() {
        List<Component> lines = new ArrayList<>();
        assertFalse(LegacyPotionUtils.legacyTooltip(potion(Potions.STRENGTH), lines::add, 1.0f, 20.0f));
        assertTrue(lines.isEmpty());
    }
}
