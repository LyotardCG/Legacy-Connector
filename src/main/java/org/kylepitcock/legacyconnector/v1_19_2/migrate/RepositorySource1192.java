package org.kylepitcock.legacyconnector.v1_19_2.migrate;

import java.util.function.Consumer;
import net.minecraft.server.packs.repository.Pack;

/** Minecraft 1.18.2 / 1.19.2's {@code RepositorySource}: it was handed the pack constructor too ({@link Packs1192#addRepositorySource} passes the default). */
@FunctionalInterface
public interface RepositorySource1192 {
    void loadPacks(Consumer<Pack> consumer, PackConstructor1192 constructor);
}
