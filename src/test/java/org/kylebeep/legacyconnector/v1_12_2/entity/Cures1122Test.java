package org.kylebeep.legacyconnector.v1_12_2.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import legacyconnector.v1_12_2.net.minecraft.init.Items;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import net.neoforged.neoforge.common.EffectCure;
import net.neoforged.neoforge.common.EffectCures;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import testmod1122.HostHooks1122;
import testmod1122.HookPotions;

/** The items a 1.12.2 potion or effect names as its cures, as NeoForge's cures. */
class Cures1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    private static Set<EffectCure> defaults() {
        return new HashSet<>(Set.of(EffectCures.MILK, EffectCures.HONEY));
    }

    @Test
    void milkIsTheGamesMilkAndAnotherItemACureOfItsOwn() {
        assertSame(EffectCures.MILK, Cures1122.cure(new ItemStack(Items.MILK_BUCKET)));
        assertEquals("legacyconnector:item/minecraft:apple", Cures1122.cure(new ItemStack(Items.APPLE)).name());
        assertNull(Cures1122.cure(ItemStack.EMPTY));
        assertNull(Cures1122.cure(null));
    }

    @Test
    void thePotionNamesItsCures() {
        var cures = defaults();
        var potion = new HostHooks1122.CuredBy();
        potion.items = List.of(new ItemStack(Items.APPLE));
        Cures1122.fill(cures, potion);
        assertEquals(Set.of(EffectCures.HONEY, Cures1122.cure(new ItemStack(Items.APPLE))), cures);
        potion.items = List.of();
        Cures1122.fill(cures, potion);
        assertEquals(Set.of(EffectCures.HONEY), cures, "nothing the mod names ends it");
        cures = defaults();
        Cures1122.fill(cures, new HookPotions.Registered() {});
        assertEquals(defaults(), cures, "a potion that says nothing");
    }

    /** Forge copied an effect's own cures with it and saved them. */
    @Test
    void aCopyAndASavedEffectKeepTheirCures() {
        var effect = new legacyconnector.v1_12_2.net.minecraft.potion.PotionEffect(legacyconnector.v1_12_2.net.minecraft.init.MobEffects.POISON, 100);
        effect.setCurativeItems(new java.util.ArrayList<>(List.of(new ItemStack(Items.APPLE))));
        var copy = new legacyconnector.v1_12_2.net.minecraft.potion.PotionEffect(effect);
        effect.addCurativeItem(new ItemStack(Items.MILK_BUCKET));
        assertEquals(1, copy.getCurativeItems().size(), "a list of its own");
        assertSame(Items.APPLE, copy.getCurativeItems().get(0).getItem());
        var tag = copy.writeCustomPotionEffectToNBT(new legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound());
        var read = legacyconnector.v1_12_2.net.minecraft.potion.PotionEffect.readCustomPotionEffectFromNBT(tag);
        assertEquals(1, read.getCurativeItems().size());
        assertSame(Items.APPLE, read.getCurativeItems().get(0).getItem());
    }

    @Test
    void theItemsComeBack() {
        assertNull(Cures1122.own(defaults()), "milk alone is the default");
        var cures = defaults();
        Cures1122.name(cures, List.of(new ItemStack(Items.MILK_BUCKET), new ItemStack(Items.APPLE)));
        var items = Cures1122.own(cures);
        assertEquals(2, items.size());
        assertSame(Items.MILK_BUCKET, items.get(0).getItem());
        assertSame(Items.APPLE, items.get(1).getItem());
        assertEquals(List.of(), Cures1122.own(new HashSet<>(Set.of(EffectCures.HONEY))));
    }
}
