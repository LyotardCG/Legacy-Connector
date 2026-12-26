package org.kylebeep.legacyconnector.mixin;

import net.minecraft.server.ServerFunctionLibrary;
import net.minecraft.server.ServerFunctionManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The function manager's library: up to 1.15 the manager held the functions itself, and mods replace its map. */
@Mixin(ServerFunctionManager.class)
public interface FunctionManagerLibraryAccess {
    @Accessor("library")
    ServerFunctionLibrary legacyconnector$library();
}
