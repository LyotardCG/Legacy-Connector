package org.kylebeep.legacyconnector.mixin.compat;

import net.neoforged.neoforge.event.TagsUpdatedEvent;
import org.kylebeep.legacyconnector.v1_20_1.migrate.ClientTagsAfterLogin1201;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Forgified Fabric API fires {@code CommonLifecycleEvents.TAGS_LOADED} from NeoForge's {@code TagsUpdatedEvent}. For Forge 1.20.1 mods the layer posts
 * that event a second time after a client logged in ({@link ClientTagsAfterLogin1201}); with both kinds of mods in a pack each Fabric listener ran twice
 * per login. The repeat is not passed on to Fabric's event.
 */
@Pseudo
@Mixin(targets = "net.fabricmc.fabric.impl.event.lifecycle.LifecycleEventsImpl", remap = false)
public abstract class FabricTagsLoadedOnceMixin {
    // the listener is a lambda, whose number may change: the only method of the class that takes the event
    @Inject(method = "desc=/^\\(Lnet\\/neoforged\\/neoforge\\/event\\/TagsUpdatedEvent;\\)V$/", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private static void legacyconnector$notTheRepeat(TagsUpdatedEvent event, CallbackInfo ci) {
        if (event.getUpdateCause() == TagsUpdatedEvent.UpdateCause.CLIENT_PACKET_RECEIVED && ClientTagsAfterLogin1201.isRepeating()) ci.cancel();
    }
}
