package org.kylebeep.legacyconnector.v1_19_2.migrate;

import net.minecraft.server.packs.repository.PackSource;

/**
 * A {@code PackSource} written as a lambda: up to 1.19.2 the interface had {@code decorate} alone. 1.19.3 asks each source whether a new world turns its
 * packs on by itself, which every pack before it did (forward/1.19.2/lib-lambdas.tsv makes the lambda an instance of this interface).
 */
public interface OldPackSource1192 extends PackSource {
    @Override
    default boolean shouldAddAutomatically() {
        return true;
    }
}
