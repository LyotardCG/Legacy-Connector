package org.kylebeep.legacyconnector.v1_12_2.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.BlocksLevel;
import org.kylebeep.legacyconnector.GameForTests;
import testmod1122.Guard1122;

/** How likely the gear of a mod's own mob (one the layer hosts) drops: the mod's two arrays decide. */
class HostedGear1122Test {
    @BeforeAll
    static void boot() throws Exception {
        GameForTests.living();
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta();
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    static MobHost1122 host(Guard1122 guard) throws ReflectiveOperationException {
        return new MobHost1122((EntityType) EntityType.PIG, BlocksLevel.of(Map.of()), guard);
    }

    private static void near(double expected, double actual, String what) {
        assertEquals(expected, actual, 1.0E-6, what);
    }

    /** The mod writes its array whenever it likes: in the constructor, after the mob has spawned. */
    @Test
    void theModsArrayDecidesWhatDrops() throws Exception {
        var guard = new Guard1122();
        var host = host(guard);
        near(0.0, host.getEquipmentDropChance(EquipmentSlot.HEAD), "set in the constructor");
        near(0.085, host.getEquipmentDropChance(EquipmentSlot.MAINHAND), "the usual one");
        guard.chances()[0] = 0.0F;
        guard.worn()[0] = 1.0F;
        near(0.0, host.getEquipmentDropChance(EquipmentSlot.MAINHAND), "changed later");
        near(1.0, host.getEquipmentDropChance(EquipmentSlot.FEET), "changed later");
        assertTrue(host.getEquipmentDropChance(EquipmentSlot.MAINHAND) != 0.0F, "the game leaves out exactly 0, the old one rolled with looting added");
    }

    /** What a mob picks up drops for certain: the game says so, and the mod reads it. */
    @Test
    void whatTheGameSetsReachesTheMod() throws Exception {
        var guard = new Guard1122();
        var host = host(guard);
        host.setGuaranteedDrop(EquipmentSlot.MAINHAND);
        host.setDropChance(EquipmentSlot.FEET, 0.25F);
        assertEquals(2.0F, guard.chances()[0]);
        assertEquals(0.25F, guard.worn()[0]);
        near(2.0, host.getEquipmentDropChance(EquipmentSlot.MAINHAND), "for certain");
    }

    @Test
    void theChancesAreSavedWithTheMob() throws Exception {
        var guard = new Guard1122();
        var host = host(guard);
        guard.chances()[0] = 2.0F;
        guard.worn()[0] = 0.0F;
        var tag = new net.minecraft.nbt.CompoundTag();
        host.addAdditionalSaveData(tag);
        assertEquals(2.0F, tag.getList("HandDropChances", 5).getFloat(0));
        var again = new Guard1122();
        var back = host(again);
        back.readAdditionalSaveData(tag);
        assertEquals(2.0F, again.chances()[0]);
        assertEquals(0.0F, again.worn()[0]);
        near(2.0, back.getEquipmentDropChance(EquipmentSlot.MAINHAND), "after loading");
    }

    /** A build before this one saved the game's own chances: the usual one there does not take the place of what the mob chose. */
    @Test
    void aSaveOfAnEarlierBuildKeepsTheMobsChoice() throws Exception {
        var guard = new Guard1122();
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
        var again = new Guard1122();
        host(again).readAdditionalSaveData(tag);
        assertEquals(0.0F, again.worn()[3], "its own");
        assertEquals(2.0F, again.chances()[0], "picked up then");
        tag.remove("HurtByTimestamp");
        var summoned = new Guard1122();
        host(summoned).readAdditionalSaveData(tag);
        assertEquals(0.085F, summoned.worn()[3], "a command means what it says");
    }
}
