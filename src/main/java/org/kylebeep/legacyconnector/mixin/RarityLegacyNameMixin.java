package org.kylebeep.legacyconnector.mixin;

import net.minecraft.world.item.Rarity;
import org.kylebeep.legacyconnector.v1_20_1.migrate.LegacyRarityNames;
import org.spongepowered.asm.mixin.Mixin;

/**
 * A rarity a 1.14.4 to 1.20.1 mod created prints as the name the mod gave it. The loader redirects the calls {@code rarity.name()} and
 * {@code rarity.toString()}; a string concatenation ({@code "shader_bag_" + rarity}), {@code String.valueOf} or a formatter call {@code toString()} out of
 * its reach, and mods build registry names that way too. {@code name()} stays the declared field name for the game, and every other rarity answers as before.
 */
@Mixin(Rarity.class)
public abstract class RarityLegacyNameMixin {
    @Override
    public String toString() {
        Rarity self = (Rarity) (Object) this;
        String legacy = LegacyRarityNames.get(self);
        return legacy != null ? legacy : self.name();
    }
}
