package org.kylepitcock.legacyconnector.mixin;

import net.minecraft.commands.synchronization.ArgumentTypeInfos;
import org.kylepitcock.legacyconnector.core.CommandArgumentValidation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * See {@link CommandArgumentValidation}: during {@code Commands.validate()} a mod's own argument type counts as registered; and when the command tree is
 * sent, a translated mod's argument type that was never registered goes to the client as a word argument
 * ({@link CommandArgumentValidation#unregisteredFallback}).
 */
@Mixin(ArgumentTypeInfos.class)
public abstract class ArgumentTypeInfosValidateMixin {
    @Inject(method = "isClassRecognized", at = @At("HEAD"), cancellable = true, require = 0)
    private static void legacyconnector$lenientDuringValidate(Class<?> clazz, CallbackInfoReturnable<Boolean> cir) {
        if (CommandArgumentValidation.inValidate && CommandArgumentValidation.deferredToModLoading(clazz)) cir.setReturnValue(true);
    }

    @Inject(method = "unpack", at = @At("HEAD"), cancellable = true, require = 0)
    private static void legacyconnector$unregisteredLegacyArgument(com.mojang.brigadier.arguments.ArgumentType<?> argument,
            CallbackInfoReturnable<net.minecraft.commands.synchronization.ArgumentTypeInfo.Template<?>> cir) {
        com.mojang.brigadier.arguments.ArgumentType<?> fallback = CommandArgumentValidation.unregisteredFallback(argument);
        if (fallback != null) cir.setReturnValue(ArgumentTypeInfos.unpack(fallback));
    }
}
