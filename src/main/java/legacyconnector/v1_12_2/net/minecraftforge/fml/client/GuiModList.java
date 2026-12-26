package legacyconnector.v1_12_2.net.minecraftforge.fml.client;

import legacyconnector.v1_12_2.net.minecraft.client.gui.GuiScreen;

/** FML's mod list; displaying it opens NeoForge's mod list with the open screen as its parent. Mods subclass it for their own mod lists. */
public class GuiModList extends GuiScreen {
    protected GuiScreen mainMenu;
    /** The mod chosen in the list; the list shown is NeoForge's, so a mod's own list has to choose it. */
    private legacyconnector.v1_12_2.net.minecraftforge.fml.common.ModContainer selectedMod;

    public GuiModList(GuiScreen mainMenu) {
        this.mainMenu = mainMenu;
    }

    public GuiScreen mcc$parent() {
        return mainMenu;
    }
}
