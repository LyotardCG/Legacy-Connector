package org.kylebeep.legacyconnector.mixin;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import org.kylebeep.legacyconnector.v1_20_1.migrate.HorseInventory1201;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** A mod's horse that opens the game's horse screen hands over its inventory with the slots of 1.20.1; the screen takes the game's own. */
@Mixin(ServerPlayer.class)
public abstract class ServerPlayerHorseMenuLegacy1201Mixin {
    @ModifyVariable(method = "openHorseInventory", at = @At("HEAD"), argsOnly = true, require = 0)
    private Container legacyconnector$modernSlots(Container container) {
        return HorseInventory1201.modern(container);
    }
}
