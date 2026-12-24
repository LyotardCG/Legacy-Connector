package org.kylepitcock.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.gui.components.ChatComponent;
import org.kylepitcock.legacyconnector.v1_19_2.migrate.ClientChat1192;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Marks the chat window's rebuild of its shown lines ({@code refreshTrimmedMessages}): 1.19.2 re-added each message through
 * {@code addMessage(..., refresh = true)}, 1.21.1 calls {@code addMessageToDisplayQueue(message)} with no such flag. A legacy mod's injection that read
 * the flag there gets it from {@link ClientChat1192#refreshing()}.
 */
@Mixin(ChatComponent.class)
public abstract class ChatRefreshLegacyFlagMixin {
    @WrapMethod(method = "refreshTrimmedMessages()V")
    private void legacyconnector$markRefresh(Operation<Void> original) {
        ClientChat1192.refreshStart();
        try {
            original.call();
        } finally {
            ClientChat1192.refreshDone();
        }
    }
}
