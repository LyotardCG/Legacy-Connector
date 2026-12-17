package legacyconnector.v1_20_1;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class IsolatedConfigName1201Test {
    @Test
    void isolatedCopyGetsItsOwnFile() {
        assertEquals("ars_nouveau_l1201/glyph_projectile.toml", ForgeApi1201.isolatedConfigName("ars_nouveau_l1201", "ars_nouveau/glyph_projectile.toml"));
        assertEquals("ae2_l1201-common.toml", ForgeApi1201.isolatedConfigName("ae2_l1201", "ae2-common.toml"));
        assertEquals("ae2_l1201-client.toml", ForgeApi1201.isolatedConfigName("ae2_l1201", "client.toml"));
        // the base id only counts as a whole name: "ae2things" is not "ae2"
        assertEquals("ae2_l1201-ae2things.toml", ForgeApi1201.isolatedConfigName("ae2_l1201", "ae2things.toml"));
    }

    @Test
    void otherModsKeepTheirName() {
        assertEquals("ars_nouveau/glyph_projectile.toml", ForgeApi1201.isolatedConfigName("ars_nouveau", "ars_nouveau/glyph_projectile.toml"));
        assertEquals("mymod_lib.toml", ForgeApi1201.isolatedConfigName("mymod_lib", "mymod_lib.toml"));
    }
}
