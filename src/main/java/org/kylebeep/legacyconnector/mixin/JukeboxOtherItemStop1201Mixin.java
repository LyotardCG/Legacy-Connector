package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.JukeboxSongPlayer;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.entity.JukeboxBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.kylebeep.legacyconnector.v1_20_1.migrate.LevelEvents1201;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Up to 1.20.1 any item that left a jukebox stopped its record (1.19.2 {@code JukeboxBlock.dropRecording}: event 1010 with 0; 1.20.1
 * {@code JukeboxBlockEntity.removeItem}: {@code stopPlaying()}). 1.21.1 stops only a song its own player knows: an item that is no disc, put in by a mod
 * that plays the record with a level event, went on playing. Discs are left to 1.21.1.
 */
@Mixin(JukeboxBlockEntity.class)
public abstract class JukeboxOtherItemStop1201Mixin {
    @Unique
    private boolean legacyconnector$otherItemLeaves;

    @Inject(method = "setTheItem", at = @At("HEAD"))
    private void legacyconnector$leaving(ItemStack stack, CallbackInfo ci) {
        ItemStack before = ((JukeboxBlockEntity) (Object) this).getTheItem();
        this.legacyconnector$otherItemLeaves = stack.isEmpty() && !before.isEmpty() && !before.has(DataComponents.JUKEBOX_PLAYABLE);
    }

    @WrapOperation(method = "setTheItem", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/JukeboxSongPlayer;stop(Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/world/level/block/state/BlockState;)V"))
    private void legacyconnector$stopRecord(JukeboxSongPlayer player, LevelAccessor level, BlockState state, Operation<Void> original) {
        if (this.legacyconnector$otherItemLeaves && !player.isPlaying()) LevelEvents1201.stopPlaying((JukeboxBlockEntity) (Object) this);
        else original.call(player, level, state);
    }
}
