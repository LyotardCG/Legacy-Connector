package org.kylebeep.legacyconnector.v1_19_2.migrate;

import java.util.function.Consumer;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.RepositorySource;

/**
 * Minecraft 1.18.2 / 1.19.2's {@code RepositorySource}: it was handed the pack constructor too ({@link Packs1192#addRepositorySource} passes the default).
 * It is one of 1.21.1's as well, asked with the default constructor: a mod's hook may put its source straight into the repository's set.
 */
@FunctionalInterface
public interface RepositorySource1192 extends RepositorySource {
    void loadPacks(Consumer<Pack> consumer, PackConstructor1192 constructor);

    @Override
    default void loadPacks(Consumer<Pack> consumer) {
        loadPacks(Packs1192.skipNull(consumer), PackConstructor1192.DEFAULT);
    }
}
