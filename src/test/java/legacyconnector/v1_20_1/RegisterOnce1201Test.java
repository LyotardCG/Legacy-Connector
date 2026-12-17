package legacyconnector.v1_20_1;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import net.minecraft.core.registries.Registries;
import net.neoforged.bus.api.BusBuilder;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.junit.jupiter.api.Test;

/**
 * {@code DeferredRegister.register(IEventBus)} of a translated 1.20.1 mod goes through {@link ForgeApi1201#registerOnce}: Forge 1.20.1 let a mod attach
 * one register twice, NeoForge throws "Cannot register DeferredRegister to more than one event bus".
 */
class RegisterOnce1201Test {
    @Test
    void neoForgeRefusesASecondAttach() {
        IEventBus bus = BusBuilder.builder().build();
        DeferredRegister<?> register = DeferredRegister.create(Registries.ITEM, "registeronce_native");
        register.register(bus);
        assertThrows(IllegalStateException.class, () -> register.register(bus));
    }

    @Test
    void theSecondAttachOfALegacyModIsSkipped() {
        IEventBus bus = BusBuilder.builder().build();
        DeferredRegister<?> register = DeferredRegister.create(Registries.ITEM, "registeronce_legacy");
        ForgeApi1201.registerOnce(register, bus);
        assertDoesNotThrow(() -> ForgeApi1201.registerOnce(register, bus));
        // a different register still attaches
        DeferredRegister<?> other = DeferredRegister.create(Registries.BLOCK, "registeronce_legacy");
        assertDoesNotThrow(() -> ForgeApi1201.registerOnce(other, bus));
    }
}
