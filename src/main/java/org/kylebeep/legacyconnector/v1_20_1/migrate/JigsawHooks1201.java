package org.kylebeep.legacyconnector.v1_20_1.migrate;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import java.util.Optional;
import net.minecraft.world.level.levelgen.structure.pools.DimensionPadding;
import net.minecraft.world.level.levelgen.structure.pools.alias.PoolAliasLookup;
import net.minecraft.world.level.levelgen.structure.structures.JigsawStructure;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;

/** Hooks of 1.20.1's eight-argument {@code JigsawPlacement.addPieces} in {@code JigsawStructure}. */
public final class JigsawHooks1201 {
    private JigsawHooks1201() {}

    /** The old call as a {@code @WrapOperation} handler's operation: the three new arguments are the call's own. */
    public static Operation<Optional<?>> addPieces(Operation<Optional<?>> original, PoolAliasLookup aliases, DimensionPadding padding, LiquidSettings liquids) {
        return a -> original.call(a[0], a[1], a[2], a[3], a[4], a[5], a[6], a[7], aliases, padding, liquids);
    }

    /** Whether a structure uses what 1.20.1 did not have: an old generator would ignore it. */
    public static boolean modern(PoolAliasLookup aliases, DimensionPadding padding, LiquidSettings liquids) {
        return aliases != PoolAliasLookup.EMPTY || !JigsawStructure.DEFAULT_DIMENSION_PADDING.equals(padding) || liquids != JigsawStructure.DEFAULT_LIQUID_SETTINGS;
    }
}
