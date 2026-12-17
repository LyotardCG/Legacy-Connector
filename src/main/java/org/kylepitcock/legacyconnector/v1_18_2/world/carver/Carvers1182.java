package org.kylepitcock.legacyconnector.v1_18_2.world.carver;

import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.valueproviders.FloatProvider;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.VerticalAnchor;
import net.minecraft.world.level.levelgen.carver.CanyonCarverConfiguration;
import net.minecraft.world.level.levelgen.carver.CarverConfiguration;
import net.minecraft.world.level.levelgen.carver.CarverDebugSettings;
import net.minecraft.world.level.levelgen.carver.CaveCarverConfiguration;
import net.minecraft.world.level.levelgen.heightproviders.HeightProvider;
import org.kylepitcock.legacyconnector.v1_19_2.migrate.BuiltinRegistries1192;

/**
 * Carver configurations of 1.18.2 jars (forward stage B): 1.19 added the blocks a carver may replace. 1.18.2 carvers replaced the overworld's
 * carvable blocks, so the configuration gets {@code #minecraft:overworld_carver_replaceables}.
 */
public final class Carvers1182 {
    private Carvers1182() {}

    private static HolderSet<Block> replaceable() {
        return BuiltinRegistries1192.tag(Registries.BLOCK, BlockTags.OVERWORLD_CARVER_REPLACEABLES);
    }

    /** The debug settings of 1.18.2's constructors that took a boolean (the debug block was a crimson button). */
    private static CarverDebugSettings debug(boolean debug) {
        return debug ? CarverDebugSettings.of(true, Blocks.CRIMSON_BUTTON.defaultBlockState()) : CarverDebugSettings.DEFAULT;
    }

    public static CarverConfiguration newCarver(float probability, HeightProvider y, FloatProvider yScale, VerticalAnchor lavaLevel,
            CarverDebugSettings debug) {
        return new CarverConfiguration(probability, y, yScale, lavaLevel, debug, replaceable());
    }

    public static CaveCarverConfiguration newCave(float probability, HeightProvider y, FloatProvider yScale, VerticalAnchor lavaLevel,
            CarverDebugSettings debug, FloatProvider horizontal, FloatProvider vertical, FloatProvider floor) {
        return new CaveCarverConfiguration(probability, y, yScale, lavaLevel, debug, replaceable(), horizontal, vertical, floor);
    }

    public static CaveCarverConfiguration newCave(float probability, HeightProvider y, FloatProvider yScale, VerticalAnchor lavaLevel, boolean debug,
            FloatProvider horizontal, FloatProvider vertical, FloatProvider floor) {
        return newCave(probability, y, yScale, lavaLevel, debug(debug), horizontal, vertical, floor);
    }

    public static CanyonCarverConfiguration newCanyon(float probability, HeightProvider y, FloatProvider yScale, VerticalAnchor lavaLevel,
            CarverDebugSettings debug, FloatProvider verticalRotation, CanyonCarverConfiguration.CanyonShapeConfiguration shape) {
        return new CanyonCarverConfiguration(probability, y, yScale, lavaLevel, debug, replaceable(), verticalRotation, shape);
    }
}
