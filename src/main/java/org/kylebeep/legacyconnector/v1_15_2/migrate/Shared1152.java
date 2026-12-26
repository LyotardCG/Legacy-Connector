package org.kylebeep.legacyconnector.v1_15_2.migrate;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

/** Small members 1.14 and 1.15 share and later versions dropped (rows of forward/1.15.2/mc-calls.tsv, which 1.14.4 jars pass too). */
public final class Shared1152 {
    private Shared1152() {}

    /** Forge's {@code state.isFoliage(level, pos)}: leaves. */
    public static boolean isFoliage(net.minecraft.world.level.block.state.BlockState state, net.minecraft.world.level.LevelReader level, net.minecraft.core.BlockPos pos) {
        return state.is(net.minecraft.tags.BlockTags.LEAVES);
    }

    /** Forge's {@code state.canBeReplacedByLeaves(level, pos)}: air, leaves, and blocks that are no full cube. */
    public static boolean canBeReplacedByLeaves(net.minecraft.world.level.block.state.BlockState state, net.minecraft.world.level.LevelReader level, net.minecraft.core.BlockPos pos) {
        return state.isAir() || state.is(net.minecraft.tags.BlockTags.LEAVES) || !state.isSolidRender(level, pos);
    }

    /** Forge's {@code state.canBeReplacedByLogs(level, pos)}: what a trunk may grow through. */
    public static boolean canBeReplacedByLogs(net.minecraft.world.level.block.state.BlockState state, net.minecraft.world.level.LevelReader level, net.minecraft.core.BlockPos pos) {
        return state.isAir() || state.is(net.minecraft.tags.BlockTags.LEAVES) || state.is(net.minecraft.tags.BlockTags.DIRT)
                || state.is(net.minecraft.tags.BlockTags.LOGS) || state.is(net.minecraft.tags.BlockTags.SAPLINGS) || state.is(net.minecraft.world.level.block.Blocks.VINE);
    }

    /** {@code template.placeInWorld(level, pos, settings)} and {@code placeInWorldChunk}: the settings' own random, block updates to clients (flag 2). */
    public static void placeInWorld(StructureTemplate template, LevelAccessor level, BlockPos pos, StructurePlaceSettings settings) {
        placeInWorld(template, level, pos, settings, 2);
    }

    public static boolean placeInWorld(StructureTemplate template, LevelAccessor level, BlockPos pos, StructurePlaceSettings settings, int flags) {
        // a client level placed nothing useful in 1.15 either (the server's blocks replace it)
        return level instanceof ServerLevelAccessor server && template.placeInWorld(server, pos, pos, settings, settings.getRandom(pos), flags);
    }

    /** {@code entity.getWaterHeight()}: how deep the entity stands in water. */
    public static double waterHeight(Entity entity) {
        return entity.getFluidHeight(FluidTags.WATER);
    }

    /** {@code biome.getTemperatureNoCache(pos)}: the temperature at a height. */
    public static float temperature(Biome biome, BlockPos pos) {
        return biome.getTemperature(pos);
    }

    /** {@code color.getTextureDiffuseColorBGR()}: 0xBBGGRR. */
    public static int textureColor(DyeColor color) {
        int rgb = color.getTextureDiffuseColor();
        return (rgb & 0xFF) << 16 | rgb & 0xFF00 | rgb >> 16 & 0xFF;
    }

    /** The level of a feature placement as the type 1.14 and 1.15 features take ({@code Feature1165.level} answers 1.16's {@code WorldGenLevel}). */
    public static net.minecraft.world.level.LevelAccessor level(net.minecraft.world.level.levelgen.feature.FeaturePlaceContext<?> context) {
        return context.level();
    }

    /** The shade of a face in a mod's own level view (1.16 asked the view; before, the renderer used these values for every level). */
    public static float shade(Object view, net.minecraft.core.Direction face, boolean shaded) {
        if (!shaded) return 1.0F;
        return switch (face) {
            case DOWN -> 0.5F;
            case UP -> 1.0F;
            case NORTH, SOUTH -> 0.8F;
            case WEST, EAST -> 0.6F;
        };
    }

    /** {@code Mth.colorMultiply(a, b)}: the product of two RGB colours, channel by channel. */
    public static int colorMultiply(int a, int b) {
        int red = (int) ((float) (a >> 16 & 255) * (float) (b >> 16 & 255) / 255.0F);
        int green = (int) ((float) (a >> 8 & 255) * (float) (b >> 8 & 255) / 255.0F);
        int blue = (int) ((float) (a & 255) * (float) (b & 255) / 255.0F);
        return a & 0xFF000000 | red << 16 | green << 8 | blue;
    }
}
