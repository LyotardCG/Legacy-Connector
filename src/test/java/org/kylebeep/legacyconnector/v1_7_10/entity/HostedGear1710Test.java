package org.kylebeep.legacyconnector.v1_7_10.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import legacyconnector.v1_7_10.net.minecraft.init.Items;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.BlocksLevel;
import org.kylebeep.legacyconnector.GameForTests;
import testmod1710.Guard1710;

/** What a mod's own mob (one the layer hosts) holds and wears, and how likely that drops: the mod's array decides. */
class HostedGear1710Test {
    @BeforeAll
    static void boot() throws Exception {
        GameForTests.living();
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta();
    }

    /** The mixin that gives entities their view slot is not applied in a unit test. */
    static final class Host extends LegacyMobHost implements org.kylebeep.legacyconnector.core.perf.LegacySlot {
        private Object view; // no initial value: set while the super constructor runs

        @SuppressWarnings({"unchecked", "rawtypes"})
        Host(Guard1710 guard) throws ReflectiveOperationException {
            super((EntityType) EntityType.PIG, BlocksLevel.of(Map.of()), guard);
        }

        @Override
        public Object legacyconnector$slot1710() {
            return view;
        }

        @Override
        public void legacyconnector$setSlot1710(Object value) {
            view = value;
        }
    }

    static LegacyMobHost host(Guard1710 guard) throws ReflectiveOperationException {
        return new Host(guard);
    }

    private static NBTTagCompound tagOf(Guard1710 guard) {
        var tag = new NBTTagCompound();
        guard.writeToNBT(tag);
        return tag;
    }

    /** 1.7.10 left the chances alone when the tag did not name them. */
    @Test
    void theModsChanceStaysWhenTheTagDoesNotNameIt() throws Exception {
        var guard = new Guard1710();
        host(guard);
        var tag = tagOf(guard);
        tag.removeTag("DropChances");
        guard.chances()[0] = 0.5F;
        guard.readEntityFromNBT(tag);
        assertEquals(0.5F, guard.chances()[0]);
    }

    /** An item a mob only shows is none it has: it would be saved and dropped as one. */
    @Test
    void anItemThatIsOnlyShownDoesNotBecomeReal() throws Exception {
        var guard = new Guard1710();
        var host = host(guard);
        var tag = tagOf(guard);
        tag.removeTag("Equipment");
        guard.shown = new ItemStack(Items.iron_sword);
        assertSame(net.minecraft.world.item.Items.IRON_SWORD, host.getItemBySlot(EquipmentSlot.MAINHAND).getItem(), "shown");
        guard.readEntityFromNBT(tag);
        assertTrue(host.getHandSlots().iterator().next().isEmpty(), "in the hand");
    }

    /** A stack too large to save does not stop a mob from reading a tag that says what it holds. */
    @Test
    void aStackTooLargeToSaveDoesNotStopReading() throws Exception {
        var guard = new Guard1710();
        var host = host(guard);
        var tag = tagOf(guard);
        tag.removeTag("DropChances");
        host.setItemSlot(EquipmentSlot.MAINHAND, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.STICK, 100));
        assertEquals(100, host.getHandSlots().iterator().next().getCount());
        guard.readEntityFromNBT(tag);
        guard.readEntityFromNBT(new NBTTagCompound());
    }

    private static void near(double expected, double actual, String what) {
        assertEquals(expected, actual, 1.0E-6, what);
    }

    /** The mod writes its array whenever it likes: in the constructor, after the mob has spawned. */
    @Test
    void theModsArrayDecidesWhatDrops() throws Exception {
        var guard = new Guard1710();
        var host = host(guard);
        near(0.0, host.getEquipmentDropChance(EquipmentSlot.HEAD), "set in the constructor");
        near(0.085, host.getEquipmentDropChance(EquipmentSlot.MAINHAND), "the usual one");
        guard.chances()[0] = 0.0F;
        guard.chances()[1] = 1.0F;
        near(0.0, host.getEquipmentDropChance(EquipmentSlot.MAINHAND), "changed later");
        near(1.0, host.getEquipmentDropChance(EquipmentSlot.FEET), "changed later");
        assertTrue(host.getEquipmentDropChance(EquipmentSlot.MAINHAND) != 0.0F, "the game leaves out exactly 0, the old one rolled with looting added");
    }

    /** What a mob picks up drops for certain: the game says so, and the mod reads it. */
    @Test
    void whatTheGameSetsReachesTheMod() throws Exception {
        var guard = new Guard1710();
        var host = host(guard);
        host.setGuaranteedDrop(EquipmentSlot.MAINHAND);
        host.setDropChance(EquipmentSlot.FEET, 0.25F);
        assertEquals(2.0F, guard.chances()[0]);
        assertEquals(0.25F, guard.chances()[1]);
        near(2.0, host.getEquipmentDropChance(EquipmentSlot.MAINHAND), "for certain");
    }

    @Test
    void theChancesAreSavedWithTheMob() throws Exception {
        var guard = new Guard1710();
        var host = host(guard);
        guard.chances()[0] = 2.0F;
        guard.chances()[1] = 0.0F;
        var tag = new net.minecraft.nbt.CompoundTag();
        host.addAdditionalSaveData(tag);
        assertEquals(2.0F, tag.getList("HandDropChances", 5).getFloat(0));
        var again = new Guard1710();
        var back = host(again);
        back.readAdditionalSaveData(tag);
        assertEquals(2.0F, again.chances()[0]);
        assertEquals(0.0F, again.chances()[1]);
        near(2.0, back.getEquipmentDropChance(EquipmentSlot.MAINHAND), "after loading");
    }

    /** A build before this one saved the game's own chances: the usual one there does not take the place of what the mob chose. */
    @Test
    void aSaveOfAnEarlierBuildKeepsTheMobsChoice() throws Exception {
        var guard = new Guard1710();
        var host = host(guard);
        var tag = new net.minecraft.nbt.CompoundTag();
        host.addAdditionalSaveData(tag);
        tag.remove("LegacyConnectorDropChances");
        var hands = new net.minecraft.nbt.ListTag();
        hands.add(net.minecraft.nbt.FloatTag.valueOf(2.0F));
        hands.add(net.minecraft.nbt.FloatTag.valueOf(0.085F));
        var armour = new net.minecraft.nbt.ListTag();
        for (int i = 0; i < 4; i++) armour.add(net.minecraft.nbt.FloatTag.valueOf(0.085F));
        tag.put("HandDropChances", hands);
        tag.put("ArmorDropChances", armour);
        var again = new Guard1710();
        host(again).readAdditionalSaveData(tag);
        assertEquals(0.0F, again.chances()[4], "its own");
        assertEquals(2.0F, again.chances()[0], "picked up then");
        tag.remove("HurtByTimestamp");
        var summoned = new Guard1710();
        host(summoned).readAdditionalSaveData(tag);
        assertEquals(0.085F, summoned.chances()[4], "a command means what it says");
    }
}
