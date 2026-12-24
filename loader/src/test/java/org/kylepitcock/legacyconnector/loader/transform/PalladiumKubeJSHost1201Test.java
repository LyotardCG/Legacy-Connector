package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.kylepitcock.legacyconnector.loader.LegacyJar;
import org.kylepitcock.legacyconnector.loader.LegacyModDecl;
import org.kylepitcock.legacyconnector.loader.LegacyVersion;
import org.kylepitcock.legacyconnector.loader.transform.compat.PalladiumKubeJSHost1201;

class PalladiumKubeJSHost1201Test {
    private static LegacyJar jar(String id) {
        LegacyJar j = new LegacyJar(Path.of(id + ".jar"));
        j.version = LegacyVersion.V1_20_1;
        LegacyModDecl d = new LegacyModDecl();
        d.legacyId = id;
        j.mods.add(d);
        return j;
    }

    @Test
    void hostedKubeJsAndRhinoAreLeftOutNextToPalladium() {
        LegacyJar kube = jar("kubejs"), rhino = jar("rhino"), pal = jar("palladium"), other = jar("geckolib");
        var out = PalladiumKubeJSHost1201.refusedHostedJars(List.of(kube, rhino, pal, other), Set.of());
        assertEquals(2, out.size());
        assertTrue(out.containsKey(kube) && out.containsKey(rhino));
    }

    @Test
    void nothingChangesWithoutPalladiumOrWithNativeKubeJs() {
        assertTrue(PalladiumKubeJSHost1201.refusedHostedJars(List.of(jar("kubejs"), jar("rhino")), Set.of()).isEmpty());
        assertTrue(PalladiumKubeJSHost1201.refusedHostedJars(List.of(jar("kubejs"), jar("palladium")), Set.of("kubejs")).isEmpty());
    }
}
