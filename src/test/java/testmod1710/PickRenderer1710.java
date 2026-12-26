package testmod1710;

import java.util.function.Consumer;
import legacyconnector.v1_7_10.net.minecraft.client.renderer.EntityRenderer;

/** A mod's game renderer with its own search for what the crosshair is on. */
public class PickRenderer1710 extends EntityRenderer {
    private final Consumer<Float> search;

    public PickRenderer1710(Consumer<Float> search) {
        this.search = search;
    }

    @Override
    public void getMouseOver(float partialTicks) {
        search.accept(partialTicks);
    }
}
