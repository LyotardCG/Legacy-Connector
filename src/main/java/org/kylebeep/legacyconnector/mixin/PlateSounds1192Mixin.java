package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BasePressurePlateBlock;
import org.kylebeep.legacyconnector.v1_19_2.migrate.PlateSounds1192;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The plates of 1.13 to 1.19.2 mods that play their own click ({@link PlateSounds1192}). */
@Mixin(BasePressurePlateBlock.class)
public abstract class PlateSounds1192Mixin {
    private static final String PLAY = "Lnet/minecraft/world/level/Level;playSound(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/core/BlockPos;"
            + "Lnet/minecraft/sounds/SoundEvent;Lnet/minecraft/sounds/SoundSource;)V";

    @WrapOperation(method = "checkPressed", at = @At(value = "INVOKE", target = PLAY, ordinal = 0), require = 0)
    private void legacyconnector$off(Level level, Player player, BlockPos pos, SoundEvent sound, SoundSource source, Operation<Void> original) {
        if (!PlateSounds1192.played(this, false, level, pos)) original.call(level, player, pos, sound, source);
    }

    @WrapOperation(method = "checkPressed", at = @At(value = "INVOKE", target = PLAY, ordinal = 1), require = 0)
    private void legacyconnector$on(Level level, Player player, BlockPos pos, SoundEvent sound, SoundSource source, Operation<Void> original) {
        if (!PlateSounds1192.played(this, true, level, pos)) original.call(level, player, pos, sound, source);
    }
}
