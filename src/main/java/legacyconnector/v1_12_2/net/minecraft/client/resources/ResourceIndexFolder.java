package legacyconnector.v1_12_2.net.minecraft.client.resources;

import java.io.File;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;

/** Assets lying in a folder under their own names (a game started without an asset index). */
public class ResourceIndexFolder extends ResourceIndex {
    private final File baseDir;

    public ResourceIndexFolder(File folder) {
        baseDir = folder;
    }

    @Override
    public File getFile(ResourceLocation location) {
        return new File(baseDir, location.toString().replace(':', '/'));
    }

    @Override
    public File getPackMcmeta() {
        return new File(baseDir, "pack.mcmeta");
    }
}
