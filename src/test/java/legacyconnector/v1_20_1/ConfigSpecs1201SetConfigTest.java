package legacyconnector.v1_20_1;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.electronwill.nightconfig.core.CommentedConfig;
import net.neoforged.neoforge.common.ModConfigSpec;
import org.junit.jupiter.api.Test;

/**
 * Forge's {@code ForgeConfigSpec.setConfig(config)}: a mod loading its own config file by hand, as Supplementaries does in its mixin config plugin
 * (before any mod is constructed: no active mod container) on a file that does not exist yet (an empty config). The values must be readable
 * afterwards with the spec's defaults, and with the file's values where it has them.
 */
class ConfigSpecs1201SetConfigTest {
    private static ModConfigSpec spec(ModConfigSpec.BooleanValue[] out) {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        b.push("blocks");
        out[0] = b.define("lantern", true);
        out[1] = b.define("sconce", false);
        b.pop();
        return b.build();
    }

    @Test
    void anEmptyConfigOutsideAnyModGivesTheDefaults() {
        ModConfigSpec.BooleanValue[] v = new ModConfigSpec.BooleanValue[2];
        ModConfigSpec spec = spec(v);
        CommentedConfig config = CommentedConfig.inMemory();
        ConfigSpecs1201.specSetConfig(spec, config);
        assertTrue(spec.isLoaded());
        assertEquals(true, v[0].get());
        assertEquals(false, v[1].get());
    }

    @Test
    void theFilesValuesAreRead() {
        ModConfigSpec.BooleanValue[] v = new ModConfigSpec.BooleanValue[2];
        ModConfigSpec spec = spec(v);
        CommentedConfig config = CommentedConfig.inMemory();
        config.set(java.util.List.of("blocks", "lantern"), false);
        config.set(java.util.List.of("blocks", "sconce"), true);
        ConfigSpecs1201.specSetConfig(spec, config);
        assertEquals(false, v[0].get());
        assertEquals(true, v[1].get());
    }
}
