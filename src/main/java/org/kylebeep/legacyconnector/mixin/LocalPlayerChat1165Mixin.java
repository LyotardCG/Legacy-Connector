package org.kylebeep.legacyconnector.mixin;

import net.minecraft.client.player.LocalPlayer;
import org.kylebeep.legacyconnector.v1_16_5.migrate.ChatLine1165;
import org.spongepowered.asm.mixin.Mixin;

/**
 * {@code LocalPlayer.chat(message)} of 1.18.2 and older, put back so that those mods' injections into it still have a target ({@code E} row of
 * {@code forward/1.20.1/mixin-targets.tsv}); the connection sends through it ({@link ChatLine1165}). Applied before mods' mixins.
 */
@Mixin(value = LocalPlayer.class, priority = 100)
public abstract class LocalPlayerChat1165Mixin implements ChatLine1165.Player {
    @Override
    public void chat(String message) {
        ChatLine1165.send((LocalPlayer) (Object) this, message);
    }
}
