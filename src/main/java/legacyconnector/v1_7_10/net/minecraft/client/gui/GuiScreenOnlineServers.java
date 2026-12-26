package legacyconnector.v1_7_10.net.minecraft.client.gui;

/** 1.6.4's list of Realms (1.7 moved it into the Realms library); displaying it opens the modern Realms screen (see ClientGui). */
public class GuiScreenOnlineServers extends GuiScreen implements MccParented {
    private final GuiScreen field_96188_a;

    public GuiScreenOnlineServers(GuiScreen parent) {
        this.field_96188_a = parent;
    }

    public GuiScreen mcc$parent() {
        return field_96188_a;
    }
}
