package org.kylebeep.legacyconnector.v1_12_2.entity;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;
import testmod1122.Healed1122;
import testmod1122.OwnSlots1122;

/** Every change in the slots a mod's mob keeps itself is told to the game, for one that waits to be told (Lithium) sent the first change only. */
class OwnSlots1122Test {
    static class Host extends MobHost1122 {
        List<String> told;
        ItemStack old, latest;

        Host() {
            super(null, null, null);
        }

        @Override
        public void onEquipItem(EquipmentSlot slot, ItemStack before, ItemStack now) {
            assertTrue(isSilent(), "the mod plays its own sound");
            assertFalse(doesEmitEquipEvent(slot));
            old = before;
            latest = now;
            told.add(slot.getName() + " " + before + " > " + now);
        }

        List<String> look() {
            told = new ArrayList<>();
            reportEquipment();
            return told;
        }
    }

    @BeforeAll
    static void boot() {
        GameForTests.boot();
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta();
    }

    private static Host host(Entity legacy) throws ReflectiveOperationException {
        Host host = Allocated.of(Host.class);
        Allocated.set(host, MobHost1122.class, "legacy", legacy);
        Allocated.set(legacy, Entity.class, "mcc$entity", host);
        return host;
    }

    @Test
    void everyChangeIsToldOnce() throws ReflectiveOperationException {
        var mob = Allocated.of(OwnSlots1122.class);
        mob.worn = new EnumMap<>(EntityEquipmentSlot.class);
        Host host = host(mob);
        assertEquals(List.of(), host.look());
        host.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
        assertEquals(List.of("head 0 minecraft:air > 1 minecraft:iron_helmet"), host.look());
        assertEquals(List.of(), host.look());
        host.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
        assertEquals(List.of("chest 0 minecraft:air > 1 minecraft:iron_chestplate"), host.look());
        mob.worn.remove(EntityEquipmentSlot.HEAD); // behind everyone's back
        assertEquals(List.of("head 1 minecraft:iron_helmet > 0 minecraft:air"), host.look());
        host.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.ARROW, 3));
        host.look();
        mob.worn.get(EntityEquipmentSlot.MAINHAND).setCount(2); // the same stack, one less
        assertEquals(List.of("mainhand 0 minecraft:air > 2 minecraft:arrow"), host.look());
        assertEquals(List.of(), host.look());
    }

    /** Whoever follows the reported stacks (Lithium does, by instance) leaves each one again: the next report names it as the old one. */
    @Test
    void theSameStackChangedTwiceIsReportedAsCopies() throws ReflectiveOperationException {
        var mob = Allocated.of(OwnSlots1122.class);
        mob.worn = new EnumMap<>(EntityEquipmentSlot.class);
        Host host = host(mob);
        var live = new ItemStack(Items.IRON_SWORD);
        mob.worn.put(EntityEquipmentSlot.MAINHAND, org.kylebeep.legacyconnector.v1_12_2.bridge.Stacks1122.view(live));
        assertSame(live, host.getItemBySlot(EquipmentSlot.MAINHAND));
        host.look();
        assertNotSame(live, host.latest);
        for (int hit = 1; hit <= 2; hit++) {
            var reported = host.latest;
            live.setDamageValue(hit);
            assertEquals(1, host.look().size());
            assertSame(reported, host.old);
            assertNotSame(live, host.latest);
            assertEquals(hit, host.latest.getDamageValue());
        }
    }

    @Test
    void aMobThatLeavesItsSlotsToTheGameIsNotAsked() throws ReflectiveOperationException {
        assertEquals(List.of(), host(Allocated.of(Healed1122.Plain.class)).look());
    }
}
