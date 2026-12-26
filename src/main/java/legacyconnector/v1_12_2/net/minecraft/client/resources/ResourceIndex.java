package legacyconnector.v1_12_2.net.minecraft.client.resources;

import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import java.io.File;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.Map;
import legacyconnector.v1_12_2.net.minecraft.util.JsonUtils;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/** The launcher's asset index: names of assets to the files of the object store. */
public class ResourceIndex {
    private static final Logger LOGGER = LogManager.getLogger();
    private final Map<String, File> resourceMap = new HashMap<>();

    protected ResourceIndex() {
    }

    public ResourceIndex(File assetsFolder, String indexName) {
        File objects = new File(assetsFolder, "objects");
        File index = new File(assetsFolder, "indexes/" + indexName + ".json");
        try (Reader reader = Files.newBufferedReader(index.toPath(), StandardCharsets.UTF_8)) {
            JsonObject listed = JsonUtils.getJsonObject(JsonParser.parseReader(reader).getAsJsonObject(), "objects", null);
            if (listed == null) return;
            for (var entry : listed.entrySet()) {
                String hash = JsonUtils.getString(entry.getValue().getAsJsonObject(), "hash");
                // "minecraft/lang/x.lang" is minecraft:lang/x.lang; a name without a folder (pack.mcmeta) stays as it is
                resourceMap.put(entry.getKey().replaceFirst("/", ":"), new File(objects, hash.substring(0, 2) + "/" + hash));
            }
        } catch (JsonParseException e) {
            LOGGER.error("Unable to parse resource index file: {}", index);
        } catch (IOException e) {
            LOGGER.error("Can't find the resource index file: {}", index);
        }
    }

    public File getFile(ResourceLocation location) {
        return resourceMap.get(location.toString());
    }

    public boolean isFileExisting(ResourceLocation location) {
        File file = getFile(location);
        return file != null && file.isFile();
    }

    public File getPackMcmeta() {
        return resourceMap.get("pack.mcmeta");
    }
}
