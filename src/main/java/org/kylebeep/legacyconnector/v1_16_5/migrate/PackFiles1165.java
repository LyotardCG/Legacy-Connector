package org.kylebeep.legacyconnector.v1_16_5.migrate;

import java.io.File;
import java.util.Optional;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.FilePackResources;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.repository.PackSource;

/**
 * 1.16's {@code new FilePackResources(file)} (forward stage A1, mc-calls.tsv; 1.21.1 opens a zip through its resources supplier; the folder pack is
 * {@link FolderPackResources1165}). Mods build them to hand to a pack finder; the pack id is the file's name, as 1.16's {@code getName()} answered.
 */
public final class PackFiles1165 {
    /** 1.16's FilePackResources.LOGGER was a log4j logger (1.21.1's is slf4j and package-private): the same logger name, log4j. */
    private static final org.apache.logging.log4j.Logger FILE_PACK_LOGGER = org.apache.logging.log4j.LogManager.getLogger(FilePackResources.class);

    private PackFiles1165() {
    }

    public static org.apache.logging.log4j.Logger filePackLogger() {
        return FILE_PACK_LOGGER;
    }

    /** 1.17's {@code ServerAddressResolver.LOGGER}. */
    public static org.apache.logging.log4j.Logger addressLogger() {
        return org.apache.logging.log4j.LogManager.getLogger("net.minecraft.client.multiplayer.resolver.ServerAddressResolver");
    }

    /** 1.16's {@code super(file)} of a subclass, first argument of the host constructor: the pack named after its file. */
    public static PackLocationInfo location(File file) {
        String name = file.getName();
        return new PackLocationInfo(name, Component.literal(name), PackSource.DEFAULT, Optional.empty());
    }

    /** 1.16's {@code new FilePackResources(file)}: a zip pack. */
    public static FilePackResources zip(File file) {
        return (FilePackResources) new FilePackResources.FileResourcesSupplier(file).openPrimary(location(file));
    }

    /** 1.16's {@code super(file)} of a subclass, second argument: the zip the pack reads. */
    public static FilePackResources.SharedZipFileAccess zipAccess(File file) {
        return new FilePackResources.SharedZipFileAccess(file);
    }

    /** 1.16's {@code super(file)} of a subclass, third argument: no overlay prefix (1.16 packs had no overlays). */
    public static String noPrefix(File file) {
        return "";
    }
}
