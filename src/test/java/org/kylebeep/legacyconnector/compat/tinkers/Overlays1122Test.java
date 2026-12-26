package org.kylebeep.legacyconnector.compat.tinkers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.List;
import java.util.Set;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import org.junit.jupiter.api.Test;

class Overlays1122Test {
    static class Broadsword {}

    static class LumberAxe {}

    static class Weapon {}

    static class Dagger extends Weapon {}

    @Test
    void theLayersAfterTheToolsOwnEffectsAreUsed() {
        CompoundTag infi = new CompoundTag();
        assertEquals(0, Overlays1122On1710.layer(infi, 0));
        infi.putInt("Effect1", 3);
        infi.putInt("Effect2", 7);
        assertEquals(0, Overlays1122On1710.layer(infi, 2));
        assertEquals(1, Overlays1122On1710.layer(infi, 3));
    }

    @Test
    void onlyModifiersWithAPictureTakeALayer() {
        CompoundTag tag = new CompoundTag(), data = new CompoundTag();
        ListTag names = new ListTag();
        for (String s : List.of("plain", "sharp", "sharp", "wet")) names.add(StringTag.valueOf(s));
        data.put("Modifiers", names);
        tag.put("TinkerData", data);
        assertEquals(List.of("sharp", "wet"), Overlays1122On1710.shown(tag, Set.of("wet", "sharp", "unused")));
        assertEquals(List.of(), Overlays1122On1710.shown(new CompoundTag(), Set.of("wet")));
    }

    @Test
    void namesOfBothReleases() {
        assertEquals("addon:modifiers/sharp", Overlays1122On1710.iconName("addon:items/modifiers/sharp"));
        assertNull(Overlays1122On1710.iconName("addon:blocks/sharp"));
        assertEquals("broadsword", ToolStandIns1122.pictureKind(Broadsword.class));
        assertEquals("lumberaxe", ToolStandIns1122.pictureKind(LumberAxe.class));
        assertNull(ToolStandIns1122.pictureKind(Dagger.class), "no 1.12.2 tool has its shape");
    }
}
