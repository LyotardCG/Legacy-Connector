package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Map;
import legacyconnector.v1_7_10.net.minecraftforge.oredict.OreDictionary;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The names Forge 1.7.10 (10.13.4.1614) registers itself in {@code OreDictionary.initVanillaEntries}: mods read their lists while they load. */
class VanillaOreNames1710Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta(); // OreDictionary makes its vanilla stacks while it initializes
    }

    @Test
    void everyNameForgeRegistersHasAnItem() {
        String names = "logWood plankWood slabWood stairWood stickWood treeSapling treeLeaves oreGold oreIron oreLapis oreDiamond oreRedstone oreEmerald "
                + "oreQuartz oreCoal blockGold blockIron blockLapis blockDiamond blockRedstone blockEmerald blockQuartz blockCoal blockGlassColorless blockGlass "
                + "paneGlassColorless paneGlass ingotIron ingotGold ingotBrick ingotBrickNether nuggetGold gemDiamond gemEmerald gemQuartz dustRedstone "
                + "dustGlowstone gemLapis slimeball glowstone cropWheat cropPotato cropCarrot stone cobblestone sandstone sand dye record";
        for (String name : names.split(" ")) assertFalse(OreDictionary.mcc$registrations().getOrDefault(name, new java.util.ArrayList<>()).isEmpty(), name);
        assertEquals(12, OreDictionary.mcc$registrations().get("record").size());
    }

    @Test
    void theFirstItemIsVanillas() {
        assertEquals(net.minecraft.world.item.Items.GOLD_NUGGET, OreDictionary.getOres("nuggetGold").get(0).mcc$modern().getItem());
        // the glass colour counts from white, the dye from black
        assertEquals(net.minecraft.world.item.Items.BLACK_STAINED_GLASS, OreDictionary.getOres("blockGlassBlack").get(0).mcc$modern().getItem());
        assertEquals(net.minecraft.world.item.Items.LIGHT_BLUE_STAINED_GLASS_PANE, OreDictionary.getOres("paneGlassLightBlue").get(0).mcc$modern().getItem());
    }

    @Test
    void stainedGlassIsNoStorageBlock() {
        assertEquals("legacyconnector:oredict/block_glass_light_blue", OreDictBridge.tagFor("blockGlassLightBlue").toString());
        assertEquals("c:storage_blocks/quartz", OreDictBridge.tagFor("blockQuartz").toString());
    }
}
