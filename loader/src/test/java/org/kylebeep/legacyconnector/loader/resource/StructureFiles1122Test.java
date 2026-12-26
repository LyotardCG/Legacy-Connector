package org.kylebeep.legacyconnector.loader.resource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

/** 1.12.2 structure templates also lie where the modern game looks for them, in the same subfolders. */
class StructureFiles1122Test {
    @Test
    void theFoldersAreKept() {
        assertEquals("data/forest/structure/landscape/well/well_top.nbt", StructureFiles1122.modernPath("assets/forest/structures/landscape/well/well_top.nbt"));
        assertEquals("data/forest/structure/tower.nbt", StructureFiles1122.modernPath("assets/Forest/structures/Tower.nbt"));
    }

    @Test
    void otherFilesStayWhereTheyAre() {
        assertNull(StructureFiles1122.modernPath("assets/forest/structures/readme.txt"));
        assertNull(StructureFiles1122.modernPath("assets/forest/ponder/tower.nbt"));
        assertNull(StructureFiles1122.modernPath("data/forest/structure/tower.nbt"));
        assertNull(StructureFiles1122.modernPath("assets/forest/structures/t\u00f6wer.nbt"));
    }
}
