package org.kylebeep.legacyconnector.mixin;

import java.util.Map;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.functions.CommandFunction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.ServerFunctionLibrary;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The loaded functions, a map 1.15 mods replace with one that answers functions of their own too. */
@Mixin(ServerFunctionLibrary.class)
public interface FunctionLibraryFunctionsAccess {
    @Accessor("functions")
    void legacyconnector$setFunctions(Map<ResourceLocation, CommandFunction<CommandSourceStack>> functions);
}
