package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import org.junit.jupiter.api.Test;

/** 1.16's {@code Tag.getPrettyDisplay} ({@link NbtDisplay1165}): one line without an indent, the indent's lines with one. */
class NbtDisplay1165Test {
    @Test
    void prettyDisplayOnOneLineOrIndented() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("a", 1);
        ListTag list = new ListTag();
        list.add(StringTag.valueOf("x"));
        tag.put("b", list);
        String flat = NbtDisplay1165.getPrettyDisplay(tag).getString();
        assertFalse(flat.contains("\n"), flat);
        assertTrue(flat.contains("a: 1") && flat.contains("\"x\""), flat);
        String indented = NbtDisplay1165.getPrettyDisplay(tag, "  ", 0).getString();
        assertTrue(indented.contains("\n  "), indented);
        assertEquals(flat, NbtDisplay1165.getPrettyDisplay(tag, "", 0).getString());
    }
}
