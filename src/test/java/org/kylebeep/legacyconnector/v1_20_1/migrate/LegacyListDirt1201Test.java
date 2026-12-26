package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.v1_20_1.migrate.LegacyListDirt1201.Tiles;

/** Where an old mod's list has its dirt: the numbers are those of {@code AbstractSelectionList.render} in the versions' own bytecode. */
class LegacyListDirt1201Test {
    @Test
    void eachVersionHasItsLook() {
        for (String v : new String[] {"1.14.4", "1.15.2"}) assertEquals(LegacyListDirt1201.HOLES, LegacyListDirt1201.era(v), v);
        for (String v : new String[] {"1.16.5", "1.17.1", "1.18.2", "1.19.2"}) assertEquals(LegacyListDirt1201.SWITCHES, LegacyListDirt1201.era(v), v);
        assertEquals(LegacyListDirt1201.CLIPPED, LegacyListDirt1201.era("1.20.1"));
        for (String v : new String[] {"", "1.", "b1.7.3", "1.7.10", "1.12.2", "1.13.2", "1.21.1", null}) assertEquals(LegacyListDirt1201.NONE, LegacyListDirt1201.era(v), v);
        assertEquals(LegacyListDirt1201.NONE, LegacyListDirt1201.era(net.minecraft.client.gui.components.OptionsList.class), "the game's own list");
        assertEquals(LegacyListDirt1201.NONE, LegacyListDirt1201.era(LegacyListDirt1201Test.class), "a class of no old jar");
    }

    @Test
    void theTilesBehindTheRowsScrollWithThem() {
        assertEquals(new Tiles(10, 32, 200, 148, 10, 39), LegacyListDirt1201.behind(LegacyListDirt1201.HOLES, 10, 32, 210, 180, 7));
        assertEquals(new Tiles(10, 32, 200, 148, 10, 39), LegacyListDirt1201.behind(LegacyListDirt1201.SWITCHES, 10, 32, 210, 180, 7));
        assertEquals(new Tiles(10, 32, 200, 148, 210, 187), LegacyListDirt1201.behind(LegacyListDirt1201.CLIPPED, 10, 32, 210, 180, 7));
    }

    @Test
    void theStripsReachTheTopAndTheHeightTheListWasBuiltWith() {
        assertEquals(new Tiles(10, 0, 320, 32, 0, 0), LegacyListDirt1201.above(10, 32, 320));
        assertEquals(new Tiles(10, 180, 320, 60, 0, 180), LegacyListDirt1201.below(10, 180, 320, 240));
    }

    @Test
    void theHeightGoesToTheNextListOnly() {
        assertEquals(148, Round12ClientCompat.listHeight(240, 32, 180));
        assertEquals(240, LegacyListDirt1201.takeHeight());
        assertEquals(-1, LegacyListDirt1201.takeHeight());
    }

    @Test
    void theScrollBarStandsFromTheMiddleOfTheWidth() {
        assertEquals(284, LegacyListDirt1201.scrollbar(320, 0));
        assertEquals(316, LegacyListDirt1201.scrollbar(320, 32));
        assertEquals(32, LegacyListDirt1201.scrollbarShift(net.minecraft.client.gui.components.OptionsList.class));
        assertEquals(0, LegacyListDirt1201.scrollbarShift(Rows.class));
        assertEquals(15, LegacyListDirt1201.scrollbarShift(Keys.class));
        assertEquals(30, LegacyListDirt1201.scrollbarShift(net.minecraft.client.gui.screens.multiplayer.ServerSelectionList.class));
        assertEquals(20, LegacyListDirt1201.scrollbarShift(net.minecraft.client.gui.screens.worldselection.WorldSelectionList.class));
        assertEquals(-1, LegacyListDirt1201.scrollbarShift(net.minecraft.client.gui.screens.packs.TransferableSelectionList.class), "it still places its bar itself");
    }

    @Test
    void theLanguageListIsStillCalledSo() throws Exception {
        assertEquals(20, LegacyListDirt1201.scrollbarShift(Class.forName("net.minecraft.client.gui.screens.options.LanguageSelectScreen$LanguageSelectionList",
                false, getClass().getClassLoader())));
    }

    private abstract static class Rows extends net.minecraft.client.gui.components.ObjectSelectionList<Rows.Row> {
        Rows() {
            super(null, 0, 0, 0, 0);
        }

        abstract static class Row extends Entry<Row> {}
    }

    private abstract static class Keys extends net.minecraft.client.gui.screens.options.controls.KeyBindsList {
        Keys() {
            super(null, null);
        }
    }
}
