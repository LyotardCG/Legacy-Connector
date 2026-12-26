package org.kylebeep.legacyconnector.v1_6_4;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.File;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_6_4.net.minecraft.src.forge.Configuration;
import legacyconnector.v1_6_4.net.minecraft.src.forge.MinecraftForge;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** The members of Forge 1.x (Minecraft 1.0 and 1.1) that Forge 3.x no longer had or changed. */
class ForgeOneApiTest {
    @Test
    void numberedConfigurationCategories(@TempDir Path dir) {
        File file = dir.resolve("mod.cfg").toFile();
        Configuration c = new Configuration(file);
        assertEquals("150", c.getOrCreateIntProperty("block.x", Configuration.BLOCK_PROPERTY, 150).value);
        c.getOrCreateBooleanProperty("flag", Configuration.GENERAL_PROPERTY, true);
        c.getOrCreateProperty("name", Configuration.ITEM_PROPERTY, "abc");
        c.save();
        Configuration read = new Configuration(file);
        read.load();
        assertEquals("150", read.blockProperties.get("block.x").value);
        assertEquals("true", read.generalProperties.get("flag").value);
        assertEquals("abc", read.itemProperties.get("name").value);
        assertThrows(IllegalArgumentException.class, () -> c.getOrCreateIntProperty("x", 3, 1));
    }

    @Test
    void oreQueryGivesEveryCombination() {
        List<Object[]> rows = new ArrayList<>();
        for (Object[] row : MinecraftForge.generateRecipes("XY", 'X', List.of("a", "b"), 'Y', List.of(1, 2))) rows.add(row);
        assertEquals(4, rows.size());
        assertArrayEquals(new Object[] {"XY", 'X', "a", 'Y', 1}, rows.get(0));
        assertArrayEquals(new Object[] {"XY", 'X', "a", 'Y', 2}, rows.get(1));
        assertArrayEquals(new Object[] {"XY", 'X', "b", 'Y', 2}, rows.get(3));
        assertFalse(MinecraftForge.generateRecipes("X", 'X', List.of()).iterator().hasNext());
    }

    @Test
    void armourOfForgeOneTakesItsHalfHeartsOffTheHit() {
        legacyconnector.v1_6_4.net.minecraft.src.forge.ISpecialArmor armour = new legacyconnector.v1_6_4.net.minecraft.src.forge.ISpecialArmor() {
            @Override
            public legacyconnector.v1_6_4.net.minecraft.src.forge.ArmorProperties getProperties(legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayer player, int damage, int slot) {
                return new legacyconnector.v1_6_4.net.minecraft.src.forge.ArmorProperties(4, true); // the bare name is the inherited member class here
            }
        };
        // no player: the 1.x interface only knew players
        assertEquals(null, armour.getProperties(null, null, null, 10.0D, 0));
        assertEquals(4, armour.getProperties(null, 10, 0).damageRemove);
        assertEquals(0, armour.getArmorDisplay(null, null, 0));
    }
}
