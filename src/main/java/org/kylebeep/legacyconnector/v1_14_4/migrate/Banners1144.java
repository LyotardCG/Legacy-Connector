package org.kylebeep.legacyconnector.v1_14_4.migrate;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.entity.BannerBlockEntity;
import net.minecraft.world.level.block.entity.BannerPattern;
import org.kylebeep.legacyconnector.v1_16_5.migrate.BannerData1165;
import org.kylebeep.legacyconnector.v1_20_1.migrate.Round9Compat;

/** 1.14's banner block entity: its layers as a list of patterns and one of colours, base layer first, and their hash (1.15: one list of pairs). */
public final class Banners1144 {
    private Banners1144() {}

    public static List<BannerPattern> getPatterns(BannerBlockEntity banner) {
        List<BannerPattern> out = new ArrayList<>();
        for (var layer : Round9Compat.getPatternsList(banner)) out.add(layer.getFirst().value());
        return out;
    }

    public static List<DyeColor> getColors(BannerBlockEntity banner) {
        List<DyeColor> out = new ArrayList<>();
        for (var layer : Round9Compat.getPatternsList(banner)) out.add(layer.getSecond());
        return out;
    }

    /** "b" and the base colour, then each pattern's code and colour: the key of 1.14's banner texture cache. */
    public static String getTextureHashName(BannerBlockEntity banner) {
        StringBuilder out = new StringBuilder();
        for (var layer : Round9Compat.getPatternsList(banner)) out.append(BannerData1165.hashname(layer.getFirst().value())).append(layer.getSecond().getId());
        return out.toString();
    }
}
