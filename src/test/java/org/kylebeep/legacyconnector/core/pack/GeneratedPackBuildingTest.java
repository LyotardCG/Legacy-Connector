package org.kylebeep.legacyconnector.core.pack;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.PackSource;
import org.junit.jupiter.api.Test;

/**
 * A data pack is built on the server thread while the render thread draws: it must not put off the textures bound there (a mod's image was
 * uploaded into the block atlas instead of its own texture). Resource packs do: their handlers run before the resources are visible.
 */
class GeneratedPackBuildingTest {
    @Test
    void onlyAResourcePackCountsAsBuilding() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
        Map<PackType, Boolean> seen = new EnumMap<>(PackType.class);
        GeneratedPack.addContributor((type, files) -> seen.put(type, GeneratedPack.building()));
        var constructor = GeneratedPack.class.getDeclaredConstructor(PackLocationInfo.class, PackType.class, boolean.class);
        constructor.setAccessible(true);
        var location = new PackLocationInfo("test", Component.literal("test"), PackSource.BUILT_IN, Optional.empty());
        for (PackType type : PackType.values()) constructor.newInstance(location, type, false);
        assertEquals(Map.of(PackType.CLIENT_RESOURCES, true, PackType.SERVER_DATA, false), seen);
        assertFalse(GeneratedPack.building());
    }
}
