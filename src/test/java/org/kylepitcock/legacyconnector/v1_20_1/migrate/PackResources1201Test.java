package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackSelectionConfig;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackCompatibility;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.world.flag.FeatureFlagSet;
import org.junit.jupiter.api.Test;

/** 1.20.1's {@code Pack.resources} field as {@link RoundCompat#packResources} reads it. */
class PackResources1201Test {

    private static Pack pack(Pack.ResourcesSupplier supplier) {
        PackLocationInfo location = new PackLocationInfo("file/demo.zip", Component.literal("Demo"), PackSource.DEFAULT, Optional.empty());
        Pack.Metadata metadata = new Pack.Metadata(Component.literal("d"), PackCompatibility.COMPATIBLE, FeatureFlagSet.of(), List.of());
        return new Pack(location, supplier, metadata, new PackSelectionConfig(false, Pack.Position.TOP, false));
    }

    @Test
    void modernSupplierOpensTheFullPackUnderTheAskedId() {
        List<String> opened = new ArrayList<>();
        Pack pack = pack(new Pack.ResourcesSupplier() {
            @Override
            public PackResources openPrimary(PackLocationInfo info) {
                opened.add("primary " + info.id());
                return null;
            }

            @Override
            public PackResources openFull(PackLocationInfo info, Pack.Metadata metadata) {
                opened.add("full " + info.id() + " " + info.title().getString());
                return null;
            }
        });
        LegacyResourcesSupplier legacy = RoundCompat.packResources(pack);
        legacy.open("file/demo.zip");
        legacy.open("other");
        assertEquals(List.of("full file/demo.zip Demo", "full other Demo"), opened);
    }

    @Test
    void aModsOwnSupplierComesBack() {
        LegacyResourcesSupplier mine = id -> null;
        assertSame(mine, RoundCompat.packResources(pack(RoundCompat.packSupplier(mine))));
    }
}
