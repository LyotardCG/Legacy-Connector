package legacyconnector.v1_20_1.net.minecraftforge.fml.javafmlmod;

import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModLoadingContext;

/**
 * Keeps {@code getContainer()} linkable with both return types: Forge 1.20.1 declared it as returning its {@code FMLModContainer} (NeoForge's
 * {@code net.neoforged.fml.javafmlmod.FMLModContainer} after the renames), and code built against this layer's earlier signature links to
 * {@code ModContainer}. {@link FMLJavaModLoadingContext} overrides it covariantly, so javac adds the {@code ModContainer} bridge.
 */
public abstract class FMLJavaModLoadingContextBase extends ModLoadingContext {
    protected FMLJavaModLoadingContextBase() {
    }

    public abstract ModContainer getContainer();
}
