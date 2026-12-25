package org.kylepitcock.legacyconnector.mixin;

import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.common.extensions.IForgePlayer;
import org.kylepitcock.legacyconnector.v1_7_10.bridge.CoremodSites;
import org.spongepowered.asm.mixin.Mixin;
import org.kylepitcock.legacyconnector.mixinplugin.CoremodHook;

/**
 * Coremod hook site (generic, {@code CoremodSites.USE_ENTITY_REACH}): 1.7.10 coremods changed the squared distance within which the server lets a player
 * use or attack an entity. Server side only, as in 1.7.10: the client picks its target with this range too, and a hook that widens what the
 * server accepts (to 36 blocks, for heroes that reach far) must not let every player hit from that far. A no-op without such a hook. Forge 1.20.1 answers the
 * reach from a default method of {@link IForgePlayer}, so the hook is an override of it in the player.
 */
@CoremodHook
@Mixin(Player.class)
public abstract class PlayerEntityReachHookMixin implements IForgePlayer {
    @Override
    public double getEntityReach() {
        Player self = (Player) (Object) this;
        // IForgePlayer.getEntityReach's own answer: Mixin turns IForgePlayer.super into a call of this method on the player itself
        double reach = self.getAttributeValue(ForgeMod.ENTITY_REACH.get());
        if (reach != 0.0 && self.isCreative()) reach += 3.0;
        return CoremodSites.USE_ENTITY_REACH.listed() && !self.level().isClientSide ? CoremodSites.useEntityReach(self, reach) : reach;
    }
}
