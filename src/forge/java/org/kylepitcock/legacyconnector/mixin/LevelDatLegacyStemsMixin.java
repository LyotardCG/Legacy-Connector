package org.kylepitcock.legacyconnector.mixin;

import com.mojang.serialization.Dynamic;
import net.minecraft.world.level.storage.LevelStorageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * level.dat keeps every dimension the world had, with its dimension type. A legacy mod dimension's key or type can change between
 * versions of the layer (0.6.0: {@code legacyconnector:dim_<id>} became {@code dim/<id>} or the mod's name), and an unknown type makes
 * the whole world unloadable. The layer's data pack adds its dimensions again on every load, so the saved ones of its namespace are dropped.
 */
@Mixin(LevelStorageSource.class)
public abstract class LevelDatLegacyStemsMixin {
    @ModifyVariable(method = "readWorldGenSettings", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private static <T> Dynamic<T> legacyconnector$dropLegacyStems(Dynamic<T> data) {
        return data.update("WorldGenSettings", settings -> settings.update("dimensions", LevelDatLegacyStemsMixin::legacyconnector$withoutLegacy));
    }

    private static <U> Dynamic<U> legacyconnector$withoutLegacy(Dynamic<U> dims) {
        return dims.getMapValues().result().map(map -> {
            Map<Dynamic<U>, Dynamic<U>> kept = new LinkedHashMap<>();
            map.forEach((k, v) -> {
                if (!k.asString("").startsWith("legacyconnector:")) kept.put(k, v);
            });
            return kept.size() == map.size() ? dims : dims.createMap(kept);
        }).orElse(dims);
    }
}
