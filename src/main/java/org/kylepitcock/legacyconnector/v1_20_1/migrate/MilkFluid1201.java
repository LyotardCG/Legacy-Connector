package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import java.nio.file.Files;

/**
 * NeoForge's milk fluid for in-place legacy mods that name it: the loader marks a translated jar whose data or code names the milk fluid
 * ({@code forge:milk}, Forge's {@code ForgeMod.MILK}, {@code Tags.Fluids.MILK}; loader {@code MilkFluid1201}), and this enables the fluid while the
 * mods are constructed, as a native mod that uses milk calls {@code NeoForgeMod.enableMilkFluid()} in its constructor.
 */
public final class MilkFluid1201 {
    private MilkFluid1201() {}

    public static final String RESOURCE = "META-INF/legacyconnector/milk-fluid.txt";

    /** Enables the milk fluid when a mod file carries the marker; true when it did. */
    public static boolean enableIfNamed() {
        for (net.neoforged.neoforgespi.language.IModFileInfo info : net.neoforged.fml.ModList.get().getModFiles()) {
            if (!Files.isRegularFile(info.getFile().findResource("META-INF", "legacyconnector", "milk-fluid.txt"))) continue;
            net.neoforged.neoforge.common.NeoForgeMod.enableMilkFluid();
            org.slf4j.LoggerFactory.getLogger("LegacyConnector/Forge1201").info("Milk fluid enabled: {} names it", info.getFile().getFileName());
            return true;
        }
        return false;
    }
}
