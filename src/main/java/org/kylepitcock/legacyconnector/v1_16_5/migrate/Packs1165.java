package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import java.util.function.Supplier;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.metadata.pack.PackMetadataSection;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import org.kylepitcock.legacyconnector.v1_19_2.migrate.PackConstructor1192;

/**
 * 1.16's ways to make a repository pack from an opened pack: {@code new Pack(id, required, supplier, pack, metadata, position, source[, hidden])} and the
 * repository's factory {@code PackConstructor.create(id, required, supplier, pack, metadata, position, source)} (SRG {@code ResourcePackInfo$IFactory}).
 * 1.16 titled the pack with the opened pack's name and described it with its metadata; 1.17 gave the factory the title instead of the pack. Both go
 * to 1.19.2's constructor ({@link PackConstructor1192}, which makes the 1.21.1 pack) with that title.
 */
public final class Packs1165 {
    private Packs1165() {}

    public static Pack newPack(String id, boolean required, Supplier<PackResources> resources, PackResources pack, PackMetadataSection metadata,
            Pack.Position position, PackSource source) {
        return newPack(id, required, resources, pack, metadata, position, source, false);
    }

    /** Forge 36's variant with {@code hidden} (a pack the selection screen does not list). */
    public static Pack newPack(String id, boolean required, Supplier<PackResources> resources, PackResources pack, PackMetadataSection metadata,
            Pack.Position position, PackSource source, boolean hidden) {
        return PackConstructor1192.DEFAULT.create(id, title(pack, id), required, resources, metadata, position, source, hidden);
    }

    public static Pack create(PackConstructor1192 constructor, String id, boolean required, Supplier<PackResources> resources, PackResources pack,
            PackMetadataSection metadata, Pack.Position position, PackSource source) {
        return constructor.create(id, title(pack, id), required, resources, metadata, position, source, false);
    }

    /** 1.16's title of a pack: its name ({@code PackResources.getName()}, 1.21.1's {@code packId()}). */
    private static Component title(PackResources pack, String id) {
        String name = pack == null ? null : pack.packId();
        return Component.literal(name == null ? id : name);
    }
}
