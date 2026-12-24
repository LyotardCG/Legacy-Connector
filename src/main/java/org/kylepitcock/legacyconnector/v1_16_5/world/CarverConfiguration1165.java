package org.kylepitcock.legacyconnector.v1_16_5.world;

import net.minecraft.core.registries.Registries;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.valueproviders.ConstantFloat;
import net.minecraft.world.level.levelgen.VerticalAnchor;
import net.minecraft.world.level.levelgen.carver.CarverConfiguration;
import net.minecraft.world.level.levelgen.carver.CarverDebugSettings;
import net.minecraft.world.level.levelgen.heightproviders.BiasedToBottomHeight;
import org.kylepitcock.legacyconnector.v1_19_2.migrate.BuiltinRegistries1192;

/**
 * The super class of a 1.16 mod's own carver configuration (forward stage A1; the loader's {@code Carver1165Pass} puts it in place of
 * {@code Object}). 1.16's {@code ICarverConfig} was an empty interface a mod's configuration class implemented; 1.17 made the carver configuration a
 * class, so the mod's class (whose fields and codec are its own) extends this one. Its 1.21.1 values are those of the layer's other 1.16
 * configurations ({@link NoneCarverConfiguration1165}): probability 1, since the mod's carver ({@code WorldCarver1165}) answers whether a chunk
 * starts a carve with its own 1.16 code and its own configuration.
 */
public class CarverConfiguration1165 extends CarverConfiguration {
    public CarverConfiguration1165() {
        super(1.0F, BiasedToBottomHeight.of(VerticalAnchor.absolute(0), VerticalAnchor.absolute(127), 8), ConstantFloat.of(1.0F),
                VerticalAnchor.aboveBottom(10), CarverDebugSettings.DEFAULT,
                BuiltinRegistries1192.tag(Registries.BLOCK, BlockTags.OVERWORLD_CARVER_REPLACEABLES));
    }
}
