package org.kylebeep.legacyconnector.v1_8_9.bridge;

import java.io.IOException;
import legacyconnector.v1_12_2.net.minecraft.block.Block;
import legacyconnector.v1_12_2.net.minecraft.client.gui.GuiWorldSelection;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import legacyconnector.v1_12_2.net.minecraftforge.client.event.EntityViewRenderEvent;
import legacyconnector.v1_12_2.net.minecraftforge.client.model.IModel;
import legacyconnector.v1_12_2.net.minecraftforge.client.model.ModelLoader;
import legacyconnector.v1_12_2.net.minecraftforge.client.model.ModelLoaderRegistry;
import legacyconnector.v1_12_2.net.minecraftforge.fml.client.FMLClientHandler;

/** The client half of {@link Members189}. */
public final class ClientMembers189 {
    private ClientMembers189() {}

    /** {@code event.block}: the block at the camera. */
    public static Block viewBlock(EntityViewRenderEvent event) {
        return event.getState() == null ? null : event.getState().getBlock();
    }

    /**
     * {@code loader.getModel(location)}, on the registry since 1.9. It declared IOException, which its callers catch; the custom loaders' other checked
     * exceptions of 1.12 arrive as one.
     */
    public static IModel loaderModel(ModelLoader loader, ResourceLocation location) throws IOException {
        try {
            return ModelLoaderRegistry.getModel(location);
        } catch (IOException | RuntimeException e) {
            throw e;
        } catch (Exception e) {
            throw new IOException("Could not load the model " + location, e);
        }
    }

    /** {@code tryLoadExistingWorld(gui, folder, name)}: 1.9 passes the world's summary instead of the two names. The game asks by itself about old worlds. */
    public static void loadExistingWorld(FMLClientHandler handler, GuiWorldSelection gui, String folder, String name) {
        handler.getClient().launchIntegratedServer(folder, name, null);
    }
}
