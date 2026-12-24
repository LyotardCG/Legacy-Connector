package org.kylepitcock.legacyconnector.mixin.mixinextras;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.brigadier.ResultConsumer;
import net.minecraft.commands.execution.tasks.ExecuteCommand;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.RemovedCalls1201;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * 1.20.1 handed a command result consumer ({@code CommandSourceStack.withCallback(ResultConsumer)}) the parsed context of the command that ran. 1.21.1
 * still builds that context and passes it to {@code ExecutionCommandSource.resultConsumer()}, which drops it and calls the source's
 * {@code CommandResultCallback(success, result)}. This keeps the context for the length of that call, so the legacy consumer gets it again
 * ({@link RemovedCalls1201#withCallback}). Callbacks of 1.21.1 code are not changed.
 */
@Mixin(ExecuteCommand.class)
public abstract class CommandResultContext1201Mixin {
    @WrapOperation(method = "execute(Lnet/minecraft/commands/ExecutionCommandSource;Lnet/minecraft/commands/execution/ExecutionContext;Lnet/minecraft/commands/execution/Frame;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/commands/ExecutionCommandSource;resultConsumer()Lcom/mojang/brigadier/ResultConsumer;"),
            require = 0)
    private ResultConsumer<?> legacyconnector$keepCommandContext(Operation<ResultConsumer<?>> original) {
        return RemovedCalls1201.withCommandContext(original.call());
    }
}
