package org.kylepitcock.legacyconnector.mixin;

import java.util.Map;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Two registrations of client extensions for one object throw, which fails the whole mod loading. Legacy Connector registers extensions
 * for the legacy items it hosts (their Forge item renderers); a modern mod that registers for every item of a kind (vehicle items, ...)
 * then meets a legacy item it also matched, and whichever of the two comes second fails. When one side of such a duplicate is Legacy
 * Connector's, its extension stays (it is only used where the legacy item's model asks for a custom renderer) and nothing throws, so the
 * other mod's listener goes on with its own items. When both are Legacy Connector's (two hosted versions of one mod share a name: the item is the
 * first registration's), the first stays and a warning is logged. Duplicates between other mods still throw as before.
 */
@Mixin(targets = "net.neoforged.neoforge.client.extensions.common.ClientExtensionsManager")
public abstract class ClientExtensionsDuplicateMixin {
    @SuppressWarnings({"rawtypes", "unchecked"})
    @Redirect(method = "register", at = @At(value = "INVOKE", target = "Ljava/util/Map;put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;"), require = 0)
    private static Object legacyconnector$keepLegacy(Map target, Object object, Object extensions) {
        Object old = target.put(object, extensions);
        if (old == null || old == extensions) return null;
        boolean oldOurs = legacyconnector$ours(old), newOurs = legacyconnector$ours(extensions);
        if (!oldOurs && !newOurs) return old; // not ours: as before
        if (oldOurs && newOurs) {
            target.put(object, old);
            org.slf4j.LoggerFactory.getLogger("LegacyConnector/Client").warn("Client extensions for {} registered twice by hosted legacy content; the first ({}) kept",
                    object, old.getClass().getName());
            return null;
        }
        if (oldOurs) target.put(object, old);
        org.slf4j.LoggerFactory.getLogger("LegacyConnector/Client").info("Client extensions for {}: Legacy Connector's legacy renderer kept, {} not used",
                object, (oldOurs ? extensions : old).getClass().getName());
        return null;
    }

    private static boolean legacyconnector$ours(Object extensions) {
        String n = extensions.getClass().getName();
        return n.startsWith("org.kylepitcock.legacyconnector.") || n.startsWith("legacyconnector.");
    }
}
