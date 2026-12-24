package org.kylepitcock.legacyconnector.v1_18_2.migrate;

import legacyconnector.v1_20_1.net.minecraftforge.registries.IForgeRegistryInternal;
import legacyconnector.v1_20_1.net.minecraftforge.registries.RegistryManager;

/**
 * Forge 36-40's {@code IForgeRegistry.AddCallback} (1.16.5-1.18.2): {@code onAdd(owner, stage, id, obj, oldObj)}. Forge 41 added the entry's
 * {@code ResourceKey} after the id, so a 1.18.2-or-older lambda does not implement the 1.20.1 interface (AbstractMethodError when the registry fills).
 * The loader renames the old interface to this one (forward/1.18.2/forge-classes.tsv) and {@code RegistryBuilder.add} adapts it.
 */
@FunctionalInterface
public interface AddCallback1182<V> {
    void onAdd(IForgeRegistryInternal<V> owner, RegistryManager stage, int id, V obj, V oldObj);
}
