package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.item.component.FireworkExplosion;
import org.junit.jupiter.api.Test;

/**
 * 1.20.1's firework members a recipe viewer calls: {@code Shape.getName()} as the shape's name string, and the static {@code FireworkStarItem.appendHoverText}
 * of an explosion tag, written as 1.21.1 writes the explosion component's lines.
 */
class FireworkCalls1201Test {
    @Test
    void shapeNameIsTheSerializedName() {
        assertEquals("small_ball", RemovedCalls1201.fireworkShapeName(FireworkExplosion.Shape.SMALL_BALL));
        assertEquals("creeper", RemovedCalls1201.fireworkShapeName(FireworkExplosion.Shape.CREEPER));
    }

    @Test
    void explosionTagReadsAsTheComponent() {
        CompoundTag tag = new CompoundTag();
        tag.putByte("Type", (byte) 1);
        tag.putIntArray("Colors", new int[] {0xB3312C});
        tag.putIntArray("FadeColors", new int[] {0x3B511A});
        tag.putBoolean("Trail", true);
        tag.putBoolean("Flicker", false);
        FireworkExplosion e = RemovedCalls1201.fireworkExplosion(tag);
        assertEquals(FireworkExplosion.Shape.LARGE_BALL, e.shape());
        assertEquals(List.of(0xB3312C), List.copyOf(e.colors()));
        assertEquals(List.of(0x3B511A), List.copyOf(e.fadeColors()));
        assertTrue(e.hasTrail());
        assertTrue(!e.hasTwinkle());
    }

    @Test
    void hoverTextStartsWithTheShapeLine() {
        CompoundTag tag = new CompoundTag();
        tag.putByte("Type", (byte) 3);
        tag.putBoolean("Trail", true);
        List<Component> lines = new ArrayList<>();
        RemovedCalls1201.fireworkStarHoverText(tag, lines);
        assertTrue(lines.size() >= 2, lines.toString());
        assertEquals("item.minecraft.firework_star.shape.creeper", ((TranslatableContents) lines.get(0).getContents()).getKey());
        RemovedCalls1201.fireworkStarHoverText(null, lines);
    }
}
