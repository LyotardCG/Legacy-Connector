package legacyconnector.v1_12_2.net.minecraftforge.client.model;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** Only models with a file are handed to the game to bake; a name without one answers the missing model, as in Forge. */
class RequestedModelFiles1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @Test
    void aNameWithoutAModelFileIsNotAskedOfTheGame() throws Exception {
        var there = new ResourceLocation("testmod", "block/requested_there");
        var absent = new ResourceLocation("testmod", "shelf_parts/requested_absent");
        ModelLoaderRegistry.getModel(there);
        ModelLoaderRegistry.getModel(absent);
        var resources = (ResourceManager) java.lang.reflect.Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[] {ResourceManager.class}, (proxy, method, args) ->
                method.getName().equals("getResource") && args[0].toString().equals("testmod:models/block/requested_there.json")
                        ? Optional.of(new Resource(null, () -> java.io.InputStream.nullInputStream())) : Optional.empty());
        var files = ModelLoaderRegistry.mcc$requestedFiles(resources);
        assertTrue(files.contains(there));
        assertFalse(files.contains(absent));
        assertTrue(ModelLoaderRegistry.mcc$requested().contains(absent));
    }
}
