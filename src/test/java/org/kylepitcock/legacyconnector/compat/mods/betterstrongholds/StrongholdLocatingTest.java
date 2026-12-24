package org.kylepitcock.legacyconnector.compat.mods.betterstrongholds;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import net.minecraft.server.packs.PackType;
import org.junit.jupiter.api.Test;

/** Better Strongholds' stronghold replaces the game's only when the mod is there. */
class StrongholdLocatingTest {
    @Test
    void withoutTheModNothingIsWritten() {
        Map<String, Supplier<byte[]>> out = new TreeMap<>();
        StrongholdLocating.contribute(PackType.SERVER_DATA, false, out);
        assertTrue(out.isEmpty());
    }

    @Test
    void clientResourcesGetNothing() {
        Map<String, Supplier<byte[]>> out = new TreeMap<>();
        StrongholdLocating.contribute(PackType.CLIENT_RESOURCES, true, out);
        assertTrue(out.isEmpty());
    }

    @Test
    void loadedButItsStrongholdNotRegisteredKeepsTheGamesStrongholds() {
        Map<String, Supplier<byte[]>> out = new TreeMap<>();
        StrongholdLocating.contribute(PackType.SERVER_DATA, true, out);
        assertTrue(out.isEmpty());
    }

    @Test
    void withTheModTheGamesStrongholdHasNoBiomesAndTheEyeFindsTheMods() {
        Map<String, Supplier<byte[]>> out = new TreeMap<>();
        out.put(StrongholdLocating.STRUCTURE_FILE, () -> "{}".getBytes(StandardCharsets.UTF_8));
        out.put(StrongholdLocating.VANILLA_BIOMES, () -> "{\"replace\":false,\"values\":[\"x:y\"]}".getBytes(StandardCharsets.UTF_8));
        StrongholdLocating.contribute(PackType.SERVER_DATA, true, out);
        assertEquals("{\"replace\":true,\"values\":[]}", new String(out.get(StrongholdLocating.VANILLA_BIOMES).get(), StandardCharsets.UTF_8));
        assertTrue(new String(out.get(StrongholdLocating.EYE_TAG).get(), StandardCharsets.UTF_8).contains("betterstrongholds:stronghold"));
    }
}
