package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.Music;
import org.kylebeep.legacyconnector.v1_12_2.client.ClientEvents1122;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The music a 1.12.2 dimension's provider names; Forge 1.20.1 has no {@code SelectMusicEvent}. */
@Mixin(Minecraft.class)
public abstract class SituationalMusic1122Mixin {
    @ModifyReturnValue(method = "getSituationalMusic", at = @At("RETURN"))
    private Music legacyconnector$providerMusic(Music own) {
        return ClientEvents1122.situationalMusic(own);
    }
}
