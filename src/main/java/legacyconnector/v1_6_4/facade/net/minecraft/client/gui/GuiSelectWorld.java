package legacyconnector.v1_6_4.facade.net.minecraft.client.gui;

/** Facade of the 1.7.10 shim's {@code GuiSelectWorld} for 1.6.4 mods. See {@code Hierarchy.facadeOf}. Never instantiated. */
public final class GuiSelectWorld {
    private GuiSelectWorld() {}

    /** 1.6.4 {@code getDeleteWorldScreen(asking, world, id)}: the "delete this world?" question; the asking screen gets the answer (1.7.10 made it a callback). */
    public static legacyconnector.v1_7_10.net.minecraft.client.gui.GuiYesNo getDeleteWorldScreen(legacyconnector.v1_7_10.net.minecraft.client.gui.GuiScreen asking,
            String world, int id) {
        return legacyconnector.v1_7_10.net.minecraft.client.gui.GuiSelectWorld.func_152129_a(asking, world, id);
    }
}
