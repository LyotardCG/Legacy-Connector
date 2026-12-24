package org.kylepitcock.legacyconnector.v1_18_2.migrate;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.MappedRegistry;

/**
 * Forge 1.18.2's registry wrapper kept the holders of its entries in a helper object, field {@code holders}, whose own field {@code holders} mapped each
 * object to its holder. A mod that builds a block it never registers (a stand-in used only for rendering) read that map by reflection,
 * {@code getPrivateValue(..., "holders")} twice, and removed its block, so the registry freeze would not report an unregistered intrusive holder. On
 * 1.21.1 that map is {@code MappedRegistry.unregisteredIntrusiveHolders}: the first read answers with this view, the second with that map
 * ({@code ReflectiveFields1201}).
 */
public final class RegistryHolders1182 {
    /** The map a second {@code getPrivateValue(view.getClass(), view, "holders")} reads (the field keeps the old name for NeoForge's helper too). */
    public final Map<Object, Object> holders;

    @SuppressWarnings({"unchecked", "rawtypes"})
    private RegistryHolders1182(MappedRegistry<?> registry) {
        Map map = registry.unregisteredIntrusiveHolders;
        // a frozen registry makes no intrusive holders: nothing left to remove
        this.holders = map != null ? map : new HashMap<>();
    }

    /** The view of a registry's holders, as Forge 1.18.2's {@code holders} field held it. */
    public static RegistryHolders1182 of(MappedRegistry<?> registry) {
        return new RegistryHolders1182(registry);
    }
}
