package legacyconnector.v1_12_2.net.minecraftforge.fml.common.asm;

import java.io.File;
import java.nio.file.FileSystems;
import java.nio.file.Path;

/**
 * FML's launch check of its own and Minecraft's jar signatures; there is no such jar here to check, so only the location is left. Mods with a
 * loading screen of their own open that file as a resource pack.
 */
public class FMLSanityChecker {
    /** Forge's own jar. Here the file of the layer, which takes Forge's place and has its {@code assets/forge}, or NeoForge's when the layer has no file of its own. */
    public static File fmlLocation = locate("legacyconnector", "neoforge");

    private static File locate(String... mods) {
        var list = net.minecraftforge.fml.ModList.get();
        for (String mod : mods) {
            var file = list == null ? null : list.getModFileById(mod);
            Path path = file == null ? null : file.getFile().getFilePath();
            // a jar inside another jar has a path in a file system of its own, which java.io.File cannot name
            if (path != null && path.getFileSystem() == FileSystems.getDefault() && java.nio.file.Files.exists(path)) return path.toFile();
        }
        return new File("minecraftforge-universal.jar"); // as Forge's container answers; it does not exist
    }
}
