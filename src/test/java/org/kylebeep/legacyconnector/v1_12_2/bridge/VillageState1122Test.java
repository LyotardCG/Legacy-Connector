package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;
import legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.village.Village;
import legacyconnector.v1_12_2.net.minecraft.village.VillageCollection;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** What a 1.12.2 village remembers: who it likes, and when its villagers last stopped breeding. */
class VillageState1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @Test
    void afterAMonsterKilledAVillagerThereAreNoChildrenForThreeMinutes() {
        var village = Village.mcc$at(null, new BlockPos(1, 64, 2));
        village.tick(100);
        assertTrue(village.isMatingSeason());
        village.endMatingSeason();
        assertFalse(village.isMatingSeason());
        village.tick(3699);
        assertFalse(village.isMatingSeason());
        village.tick(3700);
        assertTrue(village.isMatingSeason());
    }

    @Test
    void aPlayerIsTheSameByNameAndById() {
        var village = Village.mcc$at(null, BlockPos.ORIGIN);
        UUID alex = EntityPlayer.getOfflineUUID("Alex");
        village.modifyPlayerReputation(alex, -14);
        assertEquals(-14, village.getPlayerReputation("Alex"));
        assertFalse(village.isPlayerReputationTooLow("Alex"));
        village.modifyPlayerReputation("Alex", -1);
        assertTrue(village.isPlayerReputationTooLow(alex));
        assertEquals(-30, village.modifyPlayerReputation(alex, -100));
        village.setDefaultPlayerReputation(5);
        assertEquals(-25, village.getPlayerReputation(alex));
    }

    @Test
    void anEmptyVillageForgetsWhatItThoughtOfThePlayers() {
        var village = Village.mcc$at(null, BlockPos.ORIGIN);
        village.modifyPlayerReputation("Alex", -20);
        village.tick(19);
        assertEquals(-20, village.getPlayerReputation("Alex"));
        village.tick(20);
        assertEquals(0, village.getPlayerReputation("Alex"));
        assertFalse(village.isPlayerReputationTooLow("Alex"));
    }

    @Test
    void anAggressorIsForgottenWhenItIsDeadWithoutAnybodyAsking() throws ReflectiveOperationException {
        var village = Village.mcc$at(null, BlockPos.ORIGIN);
        var field = Village.class.getDeclaredField("mcc$aggressors");
        field.setAccessible(true);
        @SuppressWarnings("unchecked")
        var known = (java.util.List<Object[]>) field.get(village);
        known.add(new Object[] {new Attacker(true), 0L});
        known.add(new Object[] {new Attacker(false), 0L});
        known.add(new Object[] {new Attacker(true), -301L});
        village.tick(1);
        assertEquals(1, known.size());
        assertTrue(((Attacker) known.get(0)[0]).alive);
    }

    static final class Attacker extends legacyconnector.v1_12_2.net.minecraft.entity.passive.EntityPig {
        final boolean alive;

        Attacker(boolean alive) {
            super((net.minecraft.world.entity.LivingEntity) null);
            this.alive = alive;
        }

        @Override
        public boolean isEntityAlive() {
            return alive;
        }
    }

    @Test
    void villagesAreSavedWithTheWorld() {
        var saved = new NBTTagCompound();
        var villages = new VillageCollection("villages");
        var one = Village.mcc$at(null, new BlockPos(8, 70, -8));
        one.tick(500);
        one.endMatingSeason();
        one.modifyPlayerReputation("Alex", -7);
        var list = new legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagList();
        var tag = new NBTTagCompound();
        one.writeVillageDataToNBT(tag);
        list.appendTag(tag);
        saved.setInteger("Tick", 500);
        saved.setTag("Villages", list);
        villages.readFromNBT(saved);
        for (int i = 0; i < 10; i++) villages.tick();
        var again = villages.writeToNBT(new NBTTagCompound());
        assertEquals(510, again.getInteger("Tick"));
        assertEquals(1, again.getTagList("Villages", 10).tagCount());
        var back = new Village();
        back.readVillageDataFromNBT(again.getTagList("Villages", 10).getCompoundTagAt(0));
        assertEquals(new BlockPos(8, 70, -8), back.getCenter());
        assertEquals(-7, back.getPlayerReputation("Alex"));
        assertFalse(back.isMatingSeason());
        back.tick(4100);
        assertTrue(back.isMatingSeason());
    }

    @Test
    void aChangedClockIsSaved() {
        var villages = new VillageCollection("villages");
        for (int i = 0; i < 399; i++) villages.tick();
        assertFalse(villages.isDirty());
        villages.tick();
        assertTrue(villages.isDirty());
    }
}
