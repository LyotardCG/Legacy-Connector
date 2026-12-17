package legacyconnector.v1_20_1;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.mojang.serialization.Lifecycle;
import java.lang.reflect.Constructor;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.registries.RegisterEvent;
import org.junit.jupiter.api.Test;

/** Forge's tolerance of the same object registered twice under one name ({@link ForgeApi1201#alreadyRegistered}). */
class ForgeApiRegisterTwice1201Test {
    private static final ResourceKey<Registry<Object>> KEY = ResourceKey.createRegistryKey(ResourceLocation.fromNamespaceAndPath("lctest", "things"));

    private static RegisterEvent event(Registry<?> registry) throws ReflectiveOperationException {
        Constructor<RegisterEvent> c = RegisterEvent.class.getDeclaredConstructor(ResourceKey.class, Registry.class);
        c.setAccessible(true);
        return c.newInstance(KEY, registry);
    }

    @Test
    void theSameObjectTwiceIsRegisteredOnce() throws ReflectiveOperationException {
        MappedRegistry<Object> registry = new MappedRegistry<>(KEY, Lifecycle.stable());
        RegisterEvent event = event(registry);
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath("lctest", "thing");
        Object thing = new Object();
        // a DeferredRegister entry and a RegisterEvent handler of one mod, both registering the same object
        ForgeApi1201.registerEventValue(event, KEY, id, () -> thing);
        ForgeApi1201.registerEventHelper(event, KEY, helper -> ((RegisterEvent.RegisterHelper<Object>) helper).register(id, thing));
        assertSame(thing, registry.get(id));
        assertEquals(1, registry.size());
    }

    @Test
    void anotherObjectUnderATakenNameStillFails() throws ReflectiveOperationException {
        MappedRegistry<Object> registry = new MappedRegistry<>(KEY, Lifecycle.stable());
        RegisterEvent event = event(registry);
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath("lctest", "thing");
        ForgeApi1201.registerEventValue(event, KEY, id, Object::new);
        assertThrows(IllegalStateException.class, () -> ForgeApi1201.registerEventValue(event, KEY, id, Object::new));
    }

    @Test
    void anOverrideOfAVanillaNameKeepsTheVanillaEntryAndLetsTheRegistryFreeze() throws ReflectiveOperationException {
        // Forge 1.20.1 let a mod replace a vanilla entry; NeoForge has no overrides: the vanilla entry stays, the mod's object (whose construction made an
        // intrusive holder, as items and blocks do) is left out and its holder dropped, so the registry still freezes
        MappedRegistry<Object> registry = new MappedRegistry<>(KEY, Lifecycle.stable(), true);
        RegisterEvent event = event(registry);
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath("minecraft", "thing");
        Object vanilla = new Object();
        Object override = new Object();
        registry.createIntrusiveHolder(vanilla);
        registry.createIntrusiveHolder(override);
        ForgeApi1201.registerEventValue(event, KEY, id, () -> vanilla);
        ForgeApi1201.registerEventValue(event, KEY, id, () -> override);
        assertSame(vanilla, registry.get(id));
        assertEquals(1, registry.size());
        registry.freeze();
    }
}
