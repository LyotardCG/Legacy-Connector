package legacyconnector.v1_6_4.net.minecraftforge.client;

/** Forge 1.4.7: what a mod sets up before, and puts back after, the draws made under a sheet it bound with a sub id. */
public interface IRenderContextHandler {
    void beforeRenderContext();

    void afterRenderContext();
}
