package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import org.kylebeep.legacyconnector.v1_12_2.dimension.DimensionLooks1122;
import org.kylebeep.legacyconnector.v1_7_10.dimension.DimensionLooks1710;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * A map's markers spin when the map is of the Nether; Forge asked the dimension's provider ({@code shouldMapSpin}). The game's own
 * formula follows for a mod's dimension that says yes.
 */
@Mixin(MapItemSavedData.class)
public abstract class LegacyMapSpinMixin {
    @ModifyExpressionValue(method = "addDecoration", at = @At(value = "FIELD", opcode = Opcodes.GETFIELD,
            target = "Lnet/minecraft/world/level/saveddata/maps/MapItemSavedData;dimension:Lnet/minecraft/resources/ResourceKey;"))
    private ResourceKey<Level> legacyconnector$askProvider(ResourceKey<Level> dimension, @Local(argsOnly = true) LevelAccessor access,
            @Local(argsOnly = true) String entity, @Local(argsOnly = true, ordinal = 0) double x, @Local(argsOnly = true, ordinal = 1) double z,
            @Local(argsOnly = true, ordinal = 2) double rotation) {
        if (!(access instanceof Level level)) return dimension;
        Boolean spins = DimensionLooks1122.mapSpin(level, entity, x, z, rotation);
        if (spins == null) spins = DimensionLooks1710.mapSpin(level, entity, x, z, rotation);
        return spins == null ? dimension : spins ? Level.NETHER : Level.OVERWORLD;
    }
}
