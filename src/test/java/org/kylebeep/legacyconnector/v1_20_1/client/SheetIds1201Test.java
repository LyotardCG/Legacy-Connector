package org.kylebeep.legacyconnector.v1_20_1.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.SharedConstants;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The ids answered without making {@code Sheets} are the ones it holds. */
class SheetIds1201Test {
    @BeforeAll
    static void boot() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        if (net.neoforged.fml.loading.LoadingModList.get() == null) {
            net.neoforged.fml.loading.LoadingModList.of(java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.Map.of());
        }
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void theIdsAreSheets() {
        assertEquals(Sheets.SHULKER_SHEET, SheetIds1201.shulker());
        assertEquals(Sheets.BED_SHEET, SheetIds1201.bed());
        assertEquals(Sheets.BANNER_SHEET, SheetIds1201.banner());
        assertEquals(Sheets.SHIELD_SHEET, SheetIds1201.shield());
        assertEquals(Sheets.SIGN_SHEET, SheetIds1201.sign());
        assertEquals(Sheets.CHEST_SHEET, SheetIds1201.chest());
        assertEquals(Sheets.ARMOR_TRIMS_SHEET, SheetIds1201.armorTrims());
    }
}
