package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import org.kylebeep.legacyconnector.v1_20_1.migrate.ForgeReach1201;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A player reaches as far as Forge's {@code getBlockReach()} and {@code getEntityReach()} answered ({@link ForgeReach1201}). */
@Mixin(Player.class)
public abstract class PlayerReach1201Mixin implements ForgeReach1201 {
    @ModifyReturnValue(method = "blockInteractionRange", at = @At("RETURN"))
    private double legacyconnector$blockReach(double range) {
        return ForgeReach1201.blockRange((Player) (Object) this, range);
    }

    @ModifyReturnValue(method = "entityInteractionRange", at = @At("RETURN"))
    private double legacyconnector$entityReach(double range) {
        return ForgeReach1201.entityRange((Player) (Object) this, range);
    }

    /** What an open menu asks each tick with its fixed margin ({@code Container.DEFAULT_DISTANCE_BUFFER}). */
    @ModifyReturnValue(method = "canInteractWithBlock", at = @At("RETURN"))
    private boolean legacyconnector$menuInReach(boolean game, BlockPos pos, double margin) {
        return game || margin == Container.DEFAULT_DISTANCE_BUFFER && ForgeReach1201.menuInReach((Player) (Object) this, pos);
    }
}
