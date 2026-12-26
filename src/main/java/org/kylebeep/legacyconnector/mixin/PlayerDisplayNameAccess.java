package org.kylebeep.legacyconnector.mixin;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The name NameFormat handlers left of a player's, which NeoForge keeps private: old mods read it without the team's parts. */
@Mixin(Player.class)
public interface PlayerDisplayNameAccess {
    @Accessor(value = "displayname", remap = false)
    Component legacyconnector$displayname();
}
