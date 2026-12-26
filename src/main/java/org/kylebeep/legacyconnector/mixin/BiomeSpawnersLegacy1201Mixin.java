package org.kylebeep.legacyconnector.mixin;

import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.biome.MobSpawnSettings;
import org.kylebeep.legacyconnector.v1_20_1.migrate.MobCategoryNames1201;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A biome's {@code spawners} under a legacy mod's own mob category: see {@link MobCategoryNames1201}. */
@Mixin(MobSpawnSettings.class)
public abstract class BiomeSpawnersLegacy1201Mixin {
    @Shadow @Final @Mutable public static MapCodec<MobSpawnSettings> CODEC;

    @Inject(method = "<clinit>", at = @At("TAIL"))
    private static void legacyconnector$categoriesOfLegacyMods(CallbackInfo ci) {
        CODEC = MobCategoryNames1201.reading(CODEC, "spawners");
    }
}
