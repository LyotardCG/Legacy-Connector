package org.kylepitcock.legacyconnector.mixin;

import net.minecraft.world.level.saveddata.SavedData;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * Names the saved data whose file failed to write. NeoForge writes it on the I/O pool, so a runtime exception there (a null key in the tag the
 * mod built: {@code DataOutputStream.writeUTF(null)}) reached the server's stop with no trace of which mod's data it was. The write still fails as
 * before; this only logs its class first (a handler of {@code @ModifyArg} sees the call's arguments only, not the file).
 */
@Mixin(SavedData.class)
public abstract class SavedDataWriteAttributionMixin {
    private static final Logger LEGACYCONNECTOR$LOG = LoggerFactory.getLogger("LegacyConnector/SavedData");

    @ModifyArg(method = "save(Ljava/io/File;Lnet/minecraft/core/HolderLookup$Provider;)V",
            at = @At(value = "INVOKE", target = "Lnet/neoforged/neoforge/common/IOUtilities;withIOWorker(Ljava/lang/Runnable;)V"))
    private Runnable legacyconnector$nameTheFailingData(Runnable write) {
        String owner = getClass().getName();
        return () -> {
            try {
                write.run();
            } catch (RuntimeException e) {
                LEGACYCONNECTOR$LOG.error("Saved data {} could not be written: {}", owner, e.toString());
                throw e;
            }
        };
    }
}
