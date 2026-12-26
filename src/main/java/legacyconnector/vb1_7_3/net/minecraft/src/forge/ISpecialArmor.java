package legacyconnector.vb1_7_3.net.minecraft.src.forge;

import legacyconnector.vb1_7_3.net.minecraft.entity.player.PlayerEntity;

/** Forge for Beta: an armour item with its own rule for a hit on the player wearing it. */
public interface ISpecialArmor {
    /** Asked for each worn piece: the hit as it came in, and what the pieces asked before left of it (both in half hearts). */
    ArmorProperties getProperties(PlayerEntity player, int initialDamage, int currentDamage);
}
