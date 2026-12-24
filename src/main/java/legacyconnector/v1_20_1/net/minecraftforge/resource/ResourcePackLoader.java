package legacyconnector.v1_20_1.net.minecraftforge.resource;

/**
 * Forge 1.20.1's {@code ResourcePackLoader} as a script reaches it by name ({@code Java.loadClass("net.minecraftforge.resource.ResourcePackLoader")}):
 * code that names it is mapped to NeoForge's class; a name read at runtime finds this one ({@code Early1201.classForName}).
 */
public final class ResourcePackLoader {
    private ResourcePackLoader() {}

    /** The mod's own resources as a pack (NeoForge answers a resources supplier). */
    public static java.util.Optional<PathPackResources> getPackFor(String modId) {
        var file = net.neoforged.fml.ModList.get().getModFileById(modId);
        return file == null ? java.util.Optional.empty() : java.util.Optional.of(legacyconnector.v1_20_1.ForgeApi1201.createPackForMod(file));
    }

    /**
     * Forge 1.20.1's {@code loadResourcePacks(repository, packFinder)}: adds the mods' resources to the repository as one source, built by
     * {@code packFinder} from Forge's per-mod packs (an author tool's own data pack reload). NeoForge adds the mods' packs itself, for the data pack
     * type a server repository holds.
     */
    public static void loadResourcePacks(net.minecraft.server.packs.repository.PackRepository repository, java.util.function.Function<?, ?> packFinder) {
        net.neoforged.neoforge.resource.ResourcePackLoader.populatePackRepository(repository, net.minecraft.server.packs.PackType.SERVER_DATA, false);
    }

    public static PathPackResources createPackForMod(net.neoforged.neoforgespi.language.IModFileInfo modFileInfo) {
        return legacyconnector.v1_20_1.ForgeApi1201.createPackForMod(modFileInfo);
    }
}
