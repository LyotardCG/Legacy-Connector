package legacyconnector.v1_20_1.net.minecraftforge.event;

import legacyconnector.v1_20_1.net.minecraftforge.eventbus.api.GenericEvent;
import legacyconnector.v1_20_1.net.minecraftforge.registries.IForgeRegistry;
import net.minecraft.resources.ResourceLocation;

/**
 * Forge 1.18.2's registry events (Forge 41 replaced them with {@code RegisterEvent}, {@code NewRegistryEvent} and {@code MissingMappingsEvent}).
 * {@link Register} is posted on the mod buses of the hosted mods during NeoForge's {@code RegisterEvent} of each registry
 * ({@code org.kylepitcock.legacyconnector.v1_18_2.Registry1182}); a handler declared for {@code RegistryEvent.Register<Block>} only gets the block one
 * (the generic guard of the 1.20.1 layer).
 */
// a mod-bus event, as Forge's was: NeoForge's mod buses take listeners only for IModBusEvent types
public class RegistryEvent<T> extends GenericEvent<T> implements net.minecraftforge.fml.event.IModBusEvent {
    RegistryEvent(Class<T> type) {
        super(type);
    }

    /** Posted once per registry; {@link #getRegistry()} takes the entries ({@code register(entry)}, {@code registerAll(...)}). */
    public static class Register<T> extends RegistryEvent<T> {
        private final IForgeRegistry<T> registry;
        private final ResourceLocation name;

        public Register(ResourceLocation name, Class<T> type, IForgeRegistry<T> registry) {
            super(type);
            this.name = name;
            this.registry = registry;
        }

        /** Forge 1.18.2's {@code new Register(name, registry)}: the entry type is the registry's. */
        public Register(ResourceLocation name, IForgeRegistry<T> registry) {
            this(name, registry.getRegistrySuperType(), registry);
        }

        public IForgeRegistry<T> getRegistry() {
            return registry;
        }

        public ResourceLocation getName() {
            return name;
        }

        @Override
        public String toString() {
            return "RegistryEvent.Register<" + name + ">";
        }
    }
}
