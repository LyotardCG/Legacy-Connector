package org.kylebeep.legacyconnector.v1_20_1.migrate;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.valueproviders.FloatProviderType;
import net.minecraft.util.valueproviders.IntProviderType;
import net.minecraft.world.level.levelgen.blockpredicates.BlockPredicateType;
import net.minecraft.world.level.levelgen.feature.featuresize.FeatureSizeType;
import net.minecraft.world.level.levelgen.feature.foliageplacers.FoliagePlacerType;
import net.minecraft.world.level.levelgen.feature.rootplacers.RootPlacerType;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProviderType;
import net.minecraft.world.level.levelgen.feature.treedecorators.TreeDecoratorType;
import net.minecraft.world.level.levelgen.feature.trunkplacers.TrunkPlacerType;
import net.minecraft.world.level.levelgen.heightproviders.HeightProviderType;
import net.minecraft.world.level.levelgen.placement.PlacementModifierType;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacementType;
import net.minecraft.world.level.levelgen.structure.templatesystem.PosRuleTestType;
import net.minecraft.world.level.levelgen.structure.templatesystem.RuleTestType;
import net.minecraft.world.level.levelgen.structure.templatesystem.rule.blockentity.RuleBlockEntityModifierType;

/**
 * {@code register(name, codec)} of the game's codec types up to 1.20.4 (trunk placers, foliage placers, tree decorators, placement modifiers, ...). 1.20.5 made the
 * parameter a {@code MapCodec}, so a mod's {@code @Invoker} of one (most are private) found no target, its interface left the config, and the first call ended the
 * mod's whole registration. Same work as the game's method: the type is registered under the name, a bare name in the game's namespace. The map codec is the one a
 * later {@code codec()} gives back ({@link EntityCompat#toMapCodec}), as a dispatch codec wrote it in 1.20.1: a codec that is no map goes under "value".
 */
@SuppressWarnings({"unchecked", "rawtypes"})
public final class CodecTypes1201 {
    private CodecTypes1201() {}

    private static <T> T add(Registry registry, String name, T type) {
        return (T) MiscCompat.registerLate(registry, name, type);
    }

    private static MapCodec map(Codec codec) {
        return EntityCompat.toMapCodec(codec);
    }

    public static IntProviderType intProvider(String name, Codec codec) {
        MapCodec map = map(codec);
        return add(BuiltInRegistries.INT_PROVIDER_TYPE, name, (IntProviderType) () -> map);
    }

    public static FloatProviderType floatProvider(String name, Codec codec) {
        MapCodec map = map(codec);
        return add(BuiltInRegistries.FLOAT_PROVIDER_TYPE, name, (FloatProviderType) () -> map);
    }

    public static StructurePlacementType structurePlacement(String name, Codec codec) {
        MapCodec map = map(codec);
        return add(BuiltInRegistries.STRUCTURE_PLACEMENT, name, (StructurePlacementType) () -> map);
    }

    public static PlacementModifierType placementModifier(String name, Codec codec) {
        MapCodec map = map(codec);
        return add(BuiltInRegistries.PLACEMENT_MODIFIER_TYPE, name, (PlacementModifierType) () -> map);
    }

    public static HeightProviderType heightProvider(String name, Codec codec) {
        MapCodec map = map(codec);
        return add(BuiltInRegistries.HEIGHT_PROVIDER_TYPE, name, (HeightProviderType) () -> map);
    }

    public static BlockPredicateType blockPredicate(String name, Codec codec) {
        MapCodec map = map(codec);
        return add(BuiltInRegistries.BLOCK_PREDICATE_TYPE, name, (BlockPredicateType) () -> map);
    }

    public static RuleTestType ruleTest(String name, Codec codec) {
        MapCodec map = map(codec);
        return add(BuiltInRegistries.RULE_TEST, name, (RuleTestType) () -> map);
    }

    public static PosRuleTestType posRuleTest(String name, Codec codec) {
        MapCodec map = map(codec);
        return add(BuiltInRegistries.POS_RULE_TEST, name, (PosRuleTestType) () -> map);
    }

    public static RuleBlockEntityModifierType ruleBlockEntityModifier(String name, Codec codec) {
        MapCodec map = map(codec);
        return add(BuiltInRegistries.RULE_BLOCK_ENTITY_MODIFIER, name, (RuleBlockEntityModifierType) () -> map);
    }

    public static BlockStateProviderType blockStateProvider(String name, Codec codec) {
        return add(BuiltInRegistries.BLOCKSTATE_PROVIDER_TYPE, name, new BlockStateProviderType(map(codec)));
    }

    public static FeatureSizeType featureSize(String name, Codec codec) {
        return add(BuiltInRegistries.FEATURE_SIZE_TYPE, name, new FeatureSizeType(map(codec)));
    }

    public static RootPlacerType rootPlacer(String name, Codec codec) {
        return add(BuiltInRegistries.ROOT_PLACER_TYPE, name, new RootPlacerType(map(codec)));
    }

    public static FoliagePlacerType foliagePlacer(String name, Codec codec) {
        return add(BuiltInRegistries.FOLIAGE_PLACER_TYPE, name, new FoliagePlacerType(map(codec)));
    }

    public static TrunkPlacerType trunkPlacer(String name, Codec codec) {
        return add(BuiltInRegistries.TRUNK_PLACER_TYPE, name, new TrunkPlacerType(map(codec)));
    }

    public static TreeDecoratorType treeDecorator(String name, Codec codec) {
        return add(BuiltInRegistries.TREE_DECORATOR_TYPE, name, new TreeDecoratorType(map(codec)));
    }
}
