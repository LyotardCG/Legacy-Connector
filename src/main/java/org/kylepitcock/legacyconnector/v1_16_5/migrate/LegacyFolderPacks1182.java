package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import java.nio.file.FileSystems;
import java.nio.file.Path;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.repository.Pack;

/**
 * A pack folder the game found, opened as 1.16-1.19.2's {@code FolderPackResources} ({@link FolderPackResources1165}) so legacy mixins of that class
 * read it ({@code FolderPacksLegacy1182Mixin}). A pack with overlays (1.20.2+, which the old class never read) or one off the default file system
 * opens as 1.21.1 opens it.
 */
public final class LegacyFolderPacks1182 implements Pack.ResourcesSupplier {
    private final Path path;
    private final Pack.ResourcesSupplier modern;

    public LegacyFolderPacks1182(Path path, Pack.ResourcesSupplier modern) {
        this.path = path;
        this.modern = modern;
    }

    private boolean legacy() {
        return path.getFileSystem() == FileSystems.getDefault();
    }

    @Override
    public PackResources openPrimary(PackLocationInfo location) {
        return legacy() ? new FolderPackResources1165(location, path.toFile()) : modern.openPrimary(location);
    }

    @Override
    public PackResources openFull(PackLocationInfo location, Pack.Metadata metadata) {
        return legacy() && metadata.overlays().isEmpty() ? openPrimary(location) : modern.openFull(location, metadata);
    }
}
