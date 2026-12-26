package org.kylebeep.legacyconnector.mixin;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.MobCategory;
import org.kylebeep.legacyconnector.v1_20_1.migrate.MobCategoryNames1201;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The name lookup follows the names the mods' {@code MobCategory.create} calls gave: see {@link MobCategoryNames1201}. */
@Mixin(MobCategory.class)
public abstract class MobCategoryNamesLegacy1201Mixin {
    @Shadow @Final @Mutable public static Codec<MobCategory> CODEC;

    @Inject(method = "<clinit>", at = @At("TAIL"))
    private static void legacyconnector$namesAsTheyAre(CallbackInfo ci) {
        CODEC = new StringRepresentable.EnumCodec<>(MobCategory.values(), MobCategoryNames1201::byName);
    }
}
