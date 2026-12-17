package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import java.util.Optional;
import java.util.stream.Stream;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;

/**
 * A mod's own {@code CommandBuildContext} (often a wrapper that filters the items a command argument offers). In 1.20.1 the interface had one method,
 * {@code holderLookup(key)}; in 1.21.1 it is a {@code HolderLookup.Provider} with {@code lookup(key)} and {@code listRegistries()} abstract, so the mod's class failed with AbstractMethodError the first time commands were built (the server stopped loading datapacks). The class implements
 * this interface (mc-bridges.tsv, {@code self:} rows) and both methods are answered by {@link LegacyCommandBuildContexts}: {@code lookup} from the mod's {@code holderLookup}, {@code listRegistries}
 * from a context the class wraps (a field holding another provider), else the built-in registries.
 */
public interface LegacyCommandBuildContext {
    <T> HolderLookup<T> holderLookup(ResourceKey<? extends Registry<T>> key);
}
