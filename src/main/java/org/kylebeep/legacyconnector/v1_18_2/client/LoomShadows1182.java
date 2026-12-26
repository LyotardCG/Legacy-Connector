package org.kylebeep.legacyconnector.v1_18_2.client;

import com.mojang.datafixers.util.Pair;
import java.util.List;
import net.minecraft.client.gui.screens.inventory.LoomScreen;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.entity.BannerPattern;
import org.kylebeep.legacyconnector.v1_20_1.migrate.LegacyLoomScreen1201;

/**
 * 1.18.2's {@code LoomScreen.resultBannerPatterns}: the layers as {@code Pair<BannerPattern, DyeColor>}, the base layer first; 1.19 made the first element
 * a holder, which {@link LegacyLoomScreen1201} answers. Null when the loom has no result, as before.
 */
public final class LoomShadows1182 {
    private LoomShadows1182() {}

    public static List<Pair<BannerPattern, DyeColor>> resultBannerPatterns(LoomScreen screen) {
        var layers = LegacyLoomScreen1201.resultBannerPatterns(screen);
        return layers == null ? null : new java.util.ArrayList<>(layers.stream().map(l -> Pair.of(l.getFirst().value(), l.getSecond())).toList());
    }
}
