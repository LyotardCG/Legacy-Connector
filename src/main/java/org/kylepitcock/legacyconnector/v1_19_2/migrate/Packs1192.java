package org.kylepitcock.legacyconnector.v1_19_2.migrate;

import java.util.function.Supplier;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.metadata.pack.PackMetadataSection;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Pack calls of 1.18.2 / 1.19.2 jars whose shape 1.19.3 changed (forward stage C). */
public final class Packs1192 {
    private Packs1192() {}

    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/1.19.2");

    /** {@code AddPackFindersEvent.addRepositorySource(source)} with a source of the old shape. */
    public static void addRepositorySource(net.neoforged.neoforge.event.AddPackFindersEvent event, RepositorySource1192 source) {
        event.addRepositorySource(consumer -> source.loadPacks(consumer, PackConstructor1192.DEFAULT));
    }

    /**
     * {@code Pack.create(id, required, resources, constructor, position, source)}: reads the pack's {@code pack.mcmeta} and makes the pack with the
     * constructor, or answers null when the resources have no pack metadata (as 1.19.2 did).
     */
    public static Pack create(String id, boolean required, Supplier<PackResources> resources, PackConstructor1192 constructor, Pack.Position position,
            PackSource source) {
        PackMetadataSection metadata;
        try (PackResources pack = resources.get()) {
            metadata = pack.getMetadataSection(PackMetadataSection.TYPE);
        } catch (Exception e) {
            LOG.warn("Legacy Connector: pack {} could not be read: {}", id, e.toString());
            return null;
        }
        if (metadata == null) {
            LOG.warn("Legacy Connector: pack {} has no pack metadata; it is left out", id);
            return null;
        }
        return constructor.create(id, Component.literal(id), required, resources, metadata, position, source, false);
    }

    /**
     * 1.19.2's {@code new Pack(id, required, resources, title, description, compatibility, position, fixedPosition, source)} (1.19.3 replaced the
     * constructor; Moonlight's dynamic packs use it): the 1.21.1 pack with the same location, selection and description, opening the mod's resources
     * whenever the game asks. The compatibility the mod passed is kept.
     */
    public static Pack newPack(String id, boolean required, Supplier<PackResources> resources, Component title, Component description,
            net.minecraft.server.packs.repository.PackCompatibility compatibility, Pack.Position position, boolean fixedPosition, PackSource source) {
        return newPack(id, required, resources, title, description, compatibility, position, fixedPosition, source, false);
    }

    /**
     * 1.19.2's {@code new Pack(id, required, resources, title, description, compatibility, position, fixedPosition, source, hidden)}: the constructor 1.19.3
     * removed; the 1.21.1 pack opens the mod's resources whenever the game asks, as {@link PackConstructor1192#DEFAULT} does.
     */
    public static Pack newPack(String id, boolean required, Supplier<PackResources> resources, Component title, Component description,
            net.minecraft.server.packs.repository.PackCompatibility compatibility, Pack.Position position, boolean fixedPosition, PackSource source,
            boolean hidden) {
        return new Pack(
                new net.minecraft.server.packs.PackLocationInfo(id, title, source, java.util.Optional.empty()),
                new Pack.ResourcesSupplier() {
                    @Override
                    public PackResources openPrimary(net.minecraft.server.packs.PackLocationInfo location) {
                        return resources.get();
                    }

                    @Override
                    public PackResources openFull(net.minecraft.server.packs.PackLocationInfo location, Pack.Metadata meta) {
                        return resources.get();
                    }
                },
                new Pack.Metadata(description, compatibility, net.minecraft.world.flag.FeatureFlagSet.of(), java.util.List.of(), hidden),
                new net.minecraft.server.packs.PackSelectionConfig(required, position, fixedPosition));
    }

}
