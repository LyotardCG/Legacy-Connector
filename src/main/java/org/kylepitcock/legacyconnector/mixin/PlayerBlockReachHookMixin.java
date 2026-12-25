package org.kylepitcock.legacyconnector.mixin;

import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.common.extensions.IForgePlayer;
import org.kylepitcock.legacyconnector.v1_7_10.bridge.CoremodSites;
import org.spongepowered.asm.mixin.Mixin;
import org.kylepitcock.legacyconnector.mixinplugin.CoremodHook;

/**
 * Coremod hook site (generic, {@code CoremodSites.Client.BLOCK_REACH}): 1.7.10 coremods changed the distance at which the client reaches blocks
 * ({@code PlayerControllerMP.getBlockReachDistance}). Client players only. A no-op without such a hook. Forge 1.20.1 answers the
 * reach from a default method of {@link IForgePlayer}, so the hook is an override of it in the player.
 */
@CoremodHook
@Mixin(Player.class)
public abstract class PlayerBlockReachHookMixin implements IForgePlayer {
    @Override
    public double getBlockReach() {
        Player self = (Player) (Object) this;
        // IForgePlayer.getBlockReach's own answer: Mixin turns IForgePlayer.super into a call of this method on the player itself
        double reach = self.getAttributeValue(ForgeMod.BLOCK_REACH.get());
        if (reach != 0.0 && self.isCreative()) reach += 0.5;
        if (!self.level().isClientSide) return reach;
        if (CoremodSites.Client.BLOCK_REACH.listed()) reach = CoremodSites.Client.blockReach(reach);
        // a mod's PlayerControllerMP subclass answers the client reach itself
        return self == net.minecraft.client.Minecraft.getInstance().player ? org.kylepitcock.legacyconnector.v1_7_10.client.LegacyRendererOverrides.blockReach(reach) : reach;
    }
}
