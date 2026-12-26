package testmod1710;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import legacyconnector.v1_7_10.com.gtnewhorizon.gtnhmixins.IEarlyMixinLoader;
import legacyconnector.v1_7_10.cpw.mods.fml.relauncher.IFMLLoadingPlugin;

/** A coremod that reads its config where GTNH Mixins asks it for its mixins. */
public class ConfigInGetMixins1710 implements IFMLLoadingPlugin, IEarlyMixinLoader {
    public static final List<String> CALLS = new ArrayList<>();
    public static Set<String> loaded;

    @Override public String getMixinConfig() { return "mixins.some.early.json"; }

    @Override
    public List<String> getMixins(Set<String> loadedCoreMods) {
        CALLS.add("getMixins");
        loaded = loadedCoreMods;
        return List.of("MixinWorld");
    }

    @Override public String[] getASMTransformerClass() { return null; }
    @Override public String getModContainerClass() { return null; }
    @Override public String getSetupClass() { return null; }
    @Override public void injectData(Map<String, Object> data) { CALLS.add("injectData"); }
    @Override public String getAccessTransformerClass() { return null; }
}
