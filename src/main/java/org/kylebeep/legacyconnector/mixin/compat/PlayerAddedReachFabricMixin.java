package org.kylebeep.legacyconnector.mixin.compat;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.entity.player.Player;
import org.kylebeep.legacyconnector.compat.fabric.AddedAttributes;
import org.kylebeep.legacyconnector.mixinplugin.OnlyWithMod;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The reach and attack range of Reach Entity Attributes ({@link AddedAttributes}). */
@OnlyWithMod("reach_entity_attributes")
@Mixin(Player.class)
public abstract class PlayerAddedReachFabricMixin {
    @ModifyReturnValue(method = "blockInteractionRange", at = @At("RETURN"), require = 0)
    private double legacyconnector$addedReach(double range) {
        return AddedAttributes.BLOCK_REACH.add((Player) (Object) this, range);
    }

    @ModifyReturnValue(method = "entityInteractionRange", at = @At("RETURN"), require = 0)
    private double legacyconnector$addedAttackRange(double range) {
        return AddedAttributes.ENTITY_REACH.add((Player) (Object) this, range);
    }
}
