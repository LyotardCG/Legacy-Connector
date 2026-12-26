package legacyconnector.v1_12_2.net.minecraftforge.fml.relauncher.libraries;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.jar.Attributes.Name;
import legacyconnector.v1_12_2.net.minecraft.launchwrapper.Launch;
import legacyconnector.v1_12_2.net.minecraftforge.fml.common.FMLLog;

/** Where 1.12.2's mod loader found the files it looked for mods in; mods that scan the jars before the loader ask it. */
public class LibraryManager {
    public static final boolean DISABLE_EXTERNAL_MANIFEST = Boolean.parseBoolean(System.getProperty("forge.disable_external_manifest", "false"));
    public static final boolean ENABLE_AUTO_MOD_MOVEMENT = Boolean.parseBoolean(System.getProperty("forge.enable_auto_mod_movement", "false"));
    /** The manifest entry that keeps a jar to one side ({@code CLIENT}, {@code SERVER} or {@code BOTH}). */
    public static final Name MODSIDE = new Name("ModSide");

    /**
     * The libraries the mod lists ({@code mods/mod_list.json} and the like) name. The loader here reads no such list and extracts no contained
     * libraries into a repository, so none of the game's mods come from one.
     */
    public static List<Artifact> flattenLists(File mcDir) {
        return new ArrayList<>();
    }

    /** The mod files of the command line, {@code mods} and {@code mods/1.12.2}, by file name. */
    public static List<File> gatherLegacyCanidates(File mcDir) {
        String named = Launch.blackboard != null && Launch.blackboard.get("forgeLaunchArgs") instanceof Map<?, ?> args && args.get("--mods") instanceof String mods ? mods : null;
        return modFiles(mcDir, named);
    }

    static List<File> modFiles(File mcDir, String named) {
        List<File> found = new ArrayList<>();
        if (named != null) {
            for (String mod : named.split(",")) {
                File file = new File(mcDir, mod);
                if (!file.exists()) FMLLog.log.info("  Failed to find mod file {} ({})", mod, file.getAbsolutePath());
                else if (!found.contains(file)) found.add(file);
            }
        }
        for (String folder : new String[] {"mods", "mods" + File.separatorChar + "1.12.2"}) {
            File[] files = new File(mcDir, folder).listFiles((dir, name) -> name.endsWith(".jar") || name.endsWith(".zip"));
            if (files != null) Arrays.stream(files).filter(f -> !found.contains(f)).forEach(found::add);
        }
        found.sort(Comparator.comparing(f -> f.getName().toLowerCase(Locale.ENGLISH)));
        return found;
    }

    /** The game folder's {@code libraries} (1.12.2 took the launcher's, which holds no 1.12.2 libraries here). */
    public static Repository getDefaultRepo() {
        return Repository.create(new File(net.minecraftforge.fml.loading.FMLPaths.GAMEDIR.get().toFile(), "libraries"), "libraries");
    }
}
