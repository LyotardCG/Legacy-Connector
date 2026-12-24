package legacyconnector.v1_20_1.net.minecraftforge.common.capabilities;

import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.fml.event.IModBusEvent;

/**
 * Forge 1.20.1's event for registering a mod's own capability interfaces. Forge needed it to create the capability objects; here they exist as soon as
 * {@code CapabilityManager.get} names them, so the event only has to be fired for the mods that listen to it.
 */
public class RegisterCapabilitiesEvent extends Event implements IModBusEvent {
    /** The capability exists once named; registering it here (Forge 37) also fills the 1.17 {@code @CapabilityInject} targets of its type. */
    public void register(Class<?> type) {
        // the capability exists once named; one that waited for its interface counts as registered from now on
        CapabilityManager.registered(type);
        CapabilityManager.mcc$markRegistered(type.getName());
    }
}
