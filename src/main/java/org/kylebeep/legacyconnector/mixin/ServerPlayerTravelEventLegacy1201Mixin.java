package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.kylebeep.legacyconnector.v1_20_1.migrate.DimensionTravel1201;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** While a legacy teleporter places the player, the event that it changed dimension waits until the teleporter is done, as on Forge. Other travels: unchanged. */
@Mixin(ServerPlayer.class)
public abstract class ServerPlayerTravelEventLegacy1201Mixin {
    @WrapOperation(method = "changeDimension", require = 0, at = @At(value = "INVOKE",
            target = "Lnet/neoforged/neoforge/event/EventHooks;firePlayerChangedDimensionEvent(Lnet/minecraft/world/entity/player/Player;"
                    + "Lnet/minecraft/resources/ResourceKey;Lnet/minecraft/resources/ResourceKey;)V"))
    private void legacyconnector$afterTheTeleporter(Player player, ResourceKey<Level> from, ResourceKey<Level> to, Operation<Void> original) {
        if (!DimensionTravel1201.holdChangedEvent(player, () -> original.call(player, from, to))) original.call(player, from, to);
    }
}
