package legacyconnector.v1_12_2.net.minecraft.entity.passive;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.entity.SharedMonsterAttributes;
import legacyconnector.v1_12_2.net.minecraft.entity.ai.EntityAITasks;
import legacyconnector.v1_12_2.net.minecraft.init.Items;
import legacyconnector.v1_12_2.net.minecraft.item.EnumDyeColor;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** What a mod's own llama gets from 1.12.2's class: its goals, its caravan, its carpet and its numbers. */
class Llama1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
        GameForTests.living();
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta();
    }

    private static final class Own extends EntityLlama {
        Own() {
            super((World) null);
        }
    }

    private static List<String> goals(EntityAITasks tasks) {
        List<String> out = new ArrayList<>();
        for (var entry : EntityAITasks.mcc$get$taskEntries(tasks)) out.add(entry.priority + " " + entry.action.getClass().getSimpleName());
        return out;
    }

    @Test
    void itsGoals() {
        var llama = new Own();
        EntityAITasks.mcc$get$taskEntries(llama.tasks).clear();
        EntityAITasks.mcc$get$taskEntries(llama.targetTasks).clear();
        llama.initEntityAI();
        assertEquals(List.of("0 EntityAISwimming", "1 EntityAIRunAroundLikeCrazy", "2 EntityAILlamaFollowCaravan", "3 EntityAIAttackRanged", "3 EntityAIPanic",
                "4 EntityAIMate", "5 EntityAIFollowParent", "6 EntityAIWanderAvoidWater", "7 EntityAIWatchClosest", "8 EntityAILookIdle"), goals(llama.tasks));
        assertEquals(List.of("1 AIHurtByTarget", "2 AIDefendTarget"), goals(llama.targetTasks));
    }

    @Test
    void aCaravan() {
        var first = new Own();
        var second = new Own();
        second.joinCaravan(first);
        assertTrue(second.inCaravan());
        assertTrue(first.hasCaravanTrail());
        assertFalse(first.inCaravan());
        assertSame(first, second.getCaravanHead());
        second.leaveCaravan();
        assertFalse(second.inCaravan());
        assertFalse(first.hasCaravanTrail());
    }

    @Test
    void itsNumbers() {
        var llama = new Own();
        assertEquals(40.0D, llama.getEntityAttribute(SharedMonsterAttributes.FOLLOW_RANGE).getBaseValue());
        assertEquals(30, llama.getMaxTemper());
        assertEquals(2.0D, llama.followLeashSpeed());
        assertFalse(llama.canEatGrass());
        assertFalse(llama.canBeSteered());
        assertFalse(llama.canBeSaddled());
        assertTrue(llama.wearsArmor());
        llama.setStrength(9);
        assertEquals(5, llama.getStrength(), "five at most");
        llama.setStrength(3);
        assertEquals(2, llama.getInventorySize());
        llama.setChested(true);
        assertEquals(11, llama.getInventorySize());
    }

    @Test
    void itsCarpet() {
        var llama = new Own();
        assertNull(llama.getColor());
        var red = new ItemStack(legacyconnector.v1_12_2.net.minecraft.init.Blocks.CARPET, 1, EnumDyeColor.RED.getMetadata());
        assertTrue(llama.isArmor(red));
        assertFalse(llama.isArmor(new ItemStack(Items.SADDLE)));
        llama.initHorseChest();
        llama.horseChest.setInventorySlotContents(1, red);
        assertEquals(EnumDyeColor.RED, llama.getColor());
        llama.horseChest.setInventorySlotContents(1, ItemStack.EMPTY);
        assertNull(llama.getColor());
    }
}
