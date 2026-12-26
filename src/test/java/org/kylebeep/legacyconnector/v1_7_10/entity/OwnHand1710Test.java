package org.kylebeep.legacyconnector.v1_7_10.entity;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import legacyconnector.v1_7_10.net.minecraft.init.Items;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.BlocksLevel;
import org.kylebeep.legacyconnector.GameForTests;
import testmod1710.OwnHand1710;

/** Every change of an item a mod's mob works out itself is told to the game, for one that waits to be told (Lithium) sent the first change only. */
class OwnHand1710Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
        GameForTests.living();
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta();
    }

    /** The mixin that gives entities their view slot is not applied in a unit test. */
    private static final class Host extends LegacyMobHost implements org.kylebeep.legacyconnector.core.perf.LegacySlot {
        private Object view;

        @SuppressWarnings({"unchecked", "rawtypes"})
        Host(Level level) {
            super((EntityType) EntityType.ZOMBIE, level, null);
        }

        /** Gives the mob's type its size through a mixin, which a unit test has not. */
        @Override
        public void mcc$setSize(float width, float height) {}

        @Override
        public Object legacyconnector$slot1710() {
            return view;
        }

        @Override
        public void legacyconnector$setSlot1710(Object value) {
            view = value;
        }

        private final List<String> told = new ArrayList<>();
        private ItemStack old, latest;

        @Override
        public void onEquipItem(EquipmentSlot slot, ItemStack before, ItemStack now) {
            assertTrue(isSilent());
            assertFalse(doesEmitEquipEvent(slot));
            old = before;
            latest = now;
            told.add(slot.getName() + " " + before + " > " + now);
        }

        List<String> look() {
            told.clear();
            reportEquipment();
            return told;
        }
    }

    @Test
    void everyChangeIsToldOnce() throws ReflectiveOperationException {
        var level = BlocksLevel.of(Map.of());
        var host = new Host(level);
        var mob = (OwnHand1710) LegacyHosts.construct(OwnHand1710.class, host, level);
        assertNotNull(mob);
        Allocated.set(host, LegacyMobHost.class, "legacy", mob);
        assertEquals(List.of(), host.look());
        mob.tool = new legacyconnector.v1_7_10.net.minecraft.item.ItemStack(Items.iron_pickaxe);
        assertEquals(List.of("mainhand 0 minecraft:air > 1 minecraft:iron_pickaxe"), host.look());
        assertEquals(List.of(), host.look());
        mob.tool = new legacyconnector.v1_7_10.net.minecraft.item.ItemStack(Items.iron_shovel);
        assertEquals(List.of("mainhand 1 minecraft:iron_pickaxe > 1 minecraft:iron_shovel"), host.look());
        assertNotSame(host.getMainHandItem(), host.latest);
        var reported = host.latest;
        mob.tool = null;
        assertEquals(List.of("mainhand 1 minecraft:iron_shovel > 0 minecraft:air"), host.look());
        assertSame(reported, host.old, "a copy, reported as new before");
    }
}
