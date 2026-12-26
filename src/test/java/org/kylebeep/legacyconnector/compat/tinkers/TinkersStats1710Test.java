package org.kylebeep.legacyconnector.compat.tinkers;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.kylebeep.legacyconnector.compat.tinkers.TinkersStats1710.Stats1122;
import org.kylebeep.legacyconnector.compat.tinkers.TinkersStats1710.Stats1710;

class TinkersStats1710Test {
    /** Every material of Tinkers' Construct 1.7.10: name, harvest level, durability, mining speed, attack, handle modifier. */
    @ParameterizedTest
    @CsvSource({"Wood,1,97,350,0,1.0", "Stone,1,131,400,1,0.5", "Iron,2,250,600,2,1.3", "Flint,1,171,525,2,0.7", "Cactus,1,150,500,2,1.0",
            "Bone,1,200,400,1,1.0", "Obsidian,3,89,700,2,0.8", "Netherrack,2,131,400,1,1.2", "Slime,0,500,150,0,1.5", "Paper,0,30,200,0,0.3",
            "Cobalt,4,800,1400,3,1.75", "Ardite,4,500,800,3,2.0", "Manyullyn,5,1200,900,4,2.5", "Copper,1,180,500,2,1.15", "Bronze,2,550,800,2,1.3",
            "Alumite,4,700,800,3,1.3", "Steel,4,750,1000,4,1.3", "BlueSlime,0,1200,150,0,2.0", "PigIron,3,250,600,2,1.3"})
    void thereAndBack(String name, int level, int durability, int speed, int attack, float handle) {
        Stats1710 original = new Stats1710(level, durability, speed, attack, handle);
        Stats1122 there = TinkersStats1710.to1122(original);
        assertEquals(original, TinkersStats1710.to1710(there), name);
        // the extra stat alone says the same as the handle, within its whole numbers
        assertEquals(handle, TinkersStats1710.extra(there.extraDurability()), 0.5F / TinkersStats1710.HANDLE_REFERENCE + 1.0E-4F, name);
        // 1.12.2's own arithmetic (heads times modifier plus durability) gives 1.7.10's durability
        assertEquals(durability * handle, there.durability() * there.handleModifier() + there.handleDurability(), 0.01F, name);
    }

    @Test
    void ironOf1122IsCloseToIronOf1710() {
        // Tinkers' Construct 1.12.2: iron head 204, 6.0, 4.0, level 2; handle 0.85 and 60; extra 50
        Stats1710 iron = TinkersStats1710.to1710(new Stats1122(2, 204, 6.0F, 4.0F, 0.85F, 60, 50));
        assertEquals(2, iron.harvestLevel());
        assertEquals(204, iron.durability());
        assertEquals(600, iron.miningSpeed());
        assertEquals(2, iron.attack());
        assertEquals(1.15F, iron.handleModifier(), 1.0E-4F);
    }

    @Test
    void aBowDrawsAndShootsAsItsFactorsSay() {
        // the wood of both releases
        assertEquals(18, TinkersStats1710.bowDraw(1.0F));
        assertEquals(3.0F, TinkersStats1710.bowShot(1.0F));
        // twice the time to draw, half as far again
        assertEquals(36, TinkersStats1710.bowDraw(0.5F));
        assertEquals(4.5F, TinkersStats1710.bowShot(1.5F));
        assertEquals(1, TinkersStats1710.bowDraw(100.0F));
    }

    @Test
    void handleStaysInRange() {
        assertEquals(0.1F, TinkersStats1710.handle(0.1F, -500));
        assertEquals(2.5F, TinkersStats1710.handle(0.5F, 500));
    }
}
