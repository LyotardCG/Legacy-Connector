package org.kylepitcock.legacyconnector.v1_19_2.migrate;

import java.util.Optional;
import java.util.function.Supplier;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackSelectionConfig;
import net.minecraft.server.packs.metadata.pack.PackMetadataSection;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackCompatibility;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.world.flag.FeatureFlagSet;

/**
 * Minecraft 1.18.2 / 1.19.2's {@code Pack.PackConstructor}: what a repository source used to make its packs (1.19.3 dropped it; a source makes them
 * itself). {@link #DEFAULT} makes a 1.21.1 pack that opens the mod's resources whenever the game asks.
 */
@FunctionalInterface
public interface PackConstructor1192 {
    Pack create(String id, Component title, boolean required, Supplier<PackResources> resources, PackMetadataSection metadata, Pack.Position position,
            PackSource source, boolean hidden);

    /** 1.18.2's {@code create} (no {@code hidden} flag yet) and vanilla 1.19.2's seven-argument one (Forge kept it beside its own): the pack is shown. */
    default Pack create(String id, Component title, boolean required, Supplier<PackResources> resources, PackMetadataSection metadata,
            Pack.Position position, PackSource source) {
        return create(id, title, required, resources, metadata, position, source, false);
    }

    PackConstructor1192 DEFAULT = (id, title, required, resources, metadata, position, source, hidden) -> new Pack(
            new PackLocationInfo(id, title, source, Optional.empty()),
            new Pack.ResourcesSupplier() {
                @Override
                public PackResources openPrimary(PackLocationInfo location) {
                    return resources.get();
                }

                @Override
                public PackResources openFull(PackLocationInfo location, Pack.Metadata meta) {
                    return resources.get();
                }
            },
            new Pack.Metadata(metadata.description(), PackCompatibility.COMPATIBLE, FeatureFlagSet.of(), java.util.List.of(), hidden),
            new PackSelectionConfig(required, position, false));
}
