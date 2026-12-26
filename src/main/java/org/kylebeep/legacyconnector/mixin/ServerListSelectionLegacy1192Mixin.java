package org.kylebeep.legacyconnector.mixin;

import net.minecraft.client.gui.components.AbstractSelectionList;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.client.gui.navigation.ScreenDirection;
import net.minecraft.client.gui.screens.multiplayer.ServerSelectionList;
import org.spongepowered.asm.mixin.Mixin;

/**
 * 1.19.2's {@code ServerSelectionList.moveSelection(direction)} named the entries the arrow keys stop at with a predicate, which mods narrow. 1.21.1 asks
 * {@code nextEntry(direction)}, whose body (every entry) is repeated here so that the call with the predicate is the server list's own ({@code E}, {@code S} rows).
 */
@SuppressWarnings({"rawtypes", "unchecked"})
@Mixin(value = ServerSelectionList.class, priority = 100)
public abstract class ServerListSelectionLegacy1192Mixin extends ObjectSelectionList {
    private ServerListSelectionLegacy1192Mixin() {
        super(null, 0, 0, 0, 0);
    }

    @Override
    protected AbstractSelectionList.Entry nextEntry(ScreenDirection direction) {
        return this.nextEntry(direction, entry -> true);
    }
}
