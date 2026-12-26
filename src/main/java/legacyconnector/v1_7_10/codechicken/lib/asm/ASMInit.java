package legacyconnector.v1_7_10.codechicken.lib.asm;

import legacyconnector.v1_7_10.net.minecraft.launchwrapper.Launch;

/** Keeps the library's own classes away from the transformers, which would load them while they are being loaded. */
public class ASMInit {
    private static boolean initialised;

    public static void init() {
        if (initialised) return;
        Launch.classLoader.addTransformerExclusion("codechicken.lib.asm");
        Launch.classLoader.addTransformerExclusion("codechicken.lib.config");
        initialised = true;
    }
}
