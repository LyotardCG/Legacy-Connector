package legacyconnector.v1_20_1.net.minecraftforge.common.capabilities;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Forge 1.20.1's capability registry: {@code CapabilityManager.get(new CapabilityToken<IFoo>(){})}. */
public final class CapabilityManager {
    private static final Map<String, Capability<?>> CAPABILITIES = new ConcurrentHashMap<>();

    /** Forge 36 (1.16.5): the registry was an object, {@code CapabilityManager.INSTANCE.register(...)}. */
    public static final CapabilityManager INSTANCE = new CapabilityManager();

    private CapabilityManager() {
    }

    /**
     * Forge 36 {@code register(Class, IStorage, Callable)}: the capability exists once named (as with {@link #get}); the storage and the default instance
     * factory are kept on it for {@code Capability.readNBT/writeNBT/getDefaultInstance}.
     */
    @SuppressWarnings("unchecked")
    public <T> void register(Class<T> type, Capability$IStorage<T> storage, java.util.concurrent.Callable<? extends T> factory) {
        ensureBuiltins();
        ((Capability<T>) CAPABILITIES.computeIfAbsent(internal(type.getName()), Capability::new)).mcc$registered(storage, factory);
    }

    @SuppressWarnings("unchecked")
    public static <T> Capability<T> get(CapabilityToken<T> token) {
        ensureBuiltins();
        // Forge named a capability by the internal name of its type (a/b/IFoo$Bar, as Type.getInternalName gives it): mods key their own tables on getName()
        String type = internal(token.getType());
        return (Capability<T>) CAPABILITIES.computeIfAbsent(type, Capability::new);
    }

    private static boolean builtins;

    private static void ensureBuiltins() {
        if (!builtins) {
            builtins = true;
            // touching the class registers the capabilities NeoForge has counterparts for
            ForgeCapabilities.ENERGY.getName();
        }
    }

    /** Capabilities that NeoForge has a counterpart for are put in by {@link ForgeCapabilities}. */
    static <T> Capability<T> builtin(String type, Capability<T> cap) {
        CAPABILITIES.put(internal(type), cap);
        return cap;
    }

    private static String internal(String type) {
        return type.replace('.', '/');
    }
}
