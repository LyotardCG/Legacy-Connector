package legacyconnector.v1_12_2.net.minecraft.entity.item;

import static org.junit.jupiter.api.Assertions.*;

import legacyconnector.v1_12_2.net.minecraft.init.Items;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** What Mending takes from a mod's experience orb: two points of damage for one of experience, as each item says. */
class OrbMending1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta();
    }

    @Test
    void anOrbRepairsAndKeepsTheRest() {
        var sword = new ItemStack(Items.IRON_SWORD);
        sword.setItemDamage(100);
        assertEquals(0, EntityXPOrb.mcc$mend(sword, 10));
        assertEquals(80, sword.getItemDamage());
        sword.setItemDamage(8);
        assertEquals(6, EntityXPOrb.mcc$mend(sword, 10));
        assertEquals(0, sword.getItemDamage());
    }

    /** Half a point of experience for an odd point of damage: rounded up as often as down. */
    @Test
    void anOddPointIsRoundedBothWays() {
        var left = new java.util.TreeSet<Integer>();
        for (int i = 0; i < 200; i++) {
            var sword = new ItemStack(Items.IRON_SWORD);
            sword.setItemDamage(5);
            left.add(EntityXPOrb.mcc$mend(sword, 10));
            assertEquals(0, sword.getItemDamage());
        }
        assertEquals(java.util.Set.of(7, 8), left);
    }
}
