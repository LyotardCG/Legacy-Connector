package org.kylepitcock.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import org.kylepitcock.legacyconnector.v1_12_2.entity.Host1122;
import org.kylepitcock.legacyconnector.v1_12_2.entity.HostForwards1122;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * 1.12's {@code EntityLiving.canBeLeashedTo(player)}: when a player uses a lead on a hosted 1.12 mob whose class overrides it, the mob
 * decides (a boss that cannot be led, a tamed creature only its owner may lead). The modern check takes no player, so the answer is asked
 * where the lead is used; it is never leashed twice.
 */
@Mixin(Mob.class)
public abstract class EntityLeashHook1122Mixin {
    @WrapOperation(method = "checkAndHandleImportantInteractions", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/Mob;canBeLeashed(Lnet/minecraft/world/entity/player/Player;)Z"))
    private boolean legacyconnector$leashableBy(Mob mob, Player player, Operation<Boolean> original) {
        if (mob instanceof Host1122 host) {
            Boolean answer = HostForwards1122.leashableBy(host.mcc$legacy(), player);
            if (answer != null) return answer && !mob.isLeashed();
        }
        return original.call(mob, player);
    }
}
