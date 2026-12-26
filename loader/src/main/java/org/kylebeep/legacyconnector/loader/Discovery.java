package org.kylebeep.legacyconnector.loader;

import java.nio.file.Path;
import java.util.Optional;
import net.minecraftforge.forgespi.locating.IModFile;

/**
 * Forge 1.20.1 port: what {@link LegacyModLocator} hands its results to. Stands in for NeoForge's {@code IDiscoveryPipeline} and
 * {@code ILaunchContext} (same method names, so the locator's logic is unchanged); {@link LegacyModLocator#scanMods()} implements it on
 * top of Forge's pull-style {@code IModLocator}.
 */
interface Discovery {
    /** Offers a jar to FML as a mod file; empty when FML did not accept it. */
    Optional<IModFile> addPath(Path path);

    void addIssue(LoadingIssue issue);

    /** Marks a file as handled by Legacy Connector. */
    void addLocated(Path path);

    boolean isLocated(Path path);
}
