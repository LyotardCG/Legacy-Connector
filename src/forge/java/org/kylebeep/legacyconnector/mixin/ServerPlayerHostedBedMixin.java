package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A legacy mod's bed has no {@code FACING} property (see {@code core.HostedBeds}): lying down asks the block for its direction. */
@Mixin(ServerPlayer.class)
public abstract class ServerPlayerHostedBedMixin {
    @WrapOperation(method = "startSleepInBed", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/state/BlockState;getValue(Lnet/minecraft/world/level/block/state/properties/Property;)Ljava/lang/Comparable;"))
    private Comparable<?> legacyconnector$hostedBed(BlockState state, Property<?> facing, Operation<Comparable<?>> original, BlockPos pos) {
        return state.hasProperty(facing) ? original.call(state, facing) : state.getBedDirection(((ServerPlayer) (Object) this).level(), pos);
    }
}
