package legacyconnector.v1_7_10.codechicken.nei.config;

import java.util.List;
import legacyconnector.v1_7_10.codechicken.lib.config.ConfigTag;
import legacyconnector.v1_7_10.codechicken.nei.NEIClientUtils;
import legacyconnector.v1_7_10.net.minecraft.util.StatCollector;

/**
 * An entry of NEI's options screen. There is no such screen here (the recipe viewers have their own settings), so options mods add
 * ({@code API.addOption}) are kept, with their names and their values in NEI's config file, but never drawn. Real class so that mods' subclasses
 * (data dumpers, buttons) are options where NEI's API asks for one; a synthesized stand-in would not know its subclasses and the passing code
 * failed verification.
 */
public abstract class Option {
    /** The place in the open options screen; null, as none is ever open. */
    public GuiOptionList.OptionScrollSlot slot;
    /** The full name of the list the option was added to, null before. */
    public String namespace = null;
    public final String name;
    public OptionList parent;

    public Option(String name) {
        this.name = name;
    }

    public static void playClickSound() {
        NEIClientUtils.playClickSound();
    }

    public String fullName() {
        return namespaced(name);
    }

    /** The name in the config file: the full one without that of the list that has the config. */
    public String configName() {
        OptionList base = parent == null ? null : parent.configBase();
        return base == null ? fullName() : fullName().substring(base.fullName().length() + 1);
    }

    public String namespaced(String name) {
        return namespace == null ? name : namespace + "." + name;
    }

    public String translateN(String s, Object... args) {
        return StatCollector.translateToLocalFormatted(namespaced(s), args);
    }

    private <T> T inherited(T fromParent) {
        if (fromParent == null) {
            throw new IllegalStateException("Option " + fullName() + " does not have a defined parent list. Use OptionList.setOptionList to insert a parent");
        }
        return fromParent;
    }

    public ConfigSet globalConfigSet() {
        return inherited(parent == null ? null : parent.globalConfigSet());
    }

    public ConfigSet worldConfigSet() {
        return inherited(parent == null ? null : parent.worldConfigSet());
    }

    public OptionList configBase() {
        return inherited(parent == null ? null : parent.configBase());
    }

    public boolean worldSpecific() {
        return worldSpecific(configName());
    }

    /** Whether the world has a value of its own. */
    public boolean worldSpecific(String s) {
        ConfigTag tag = worldConfigSet().config.getTag(s, false);
        return tag != null && tag.value != null;
    }

    public ConfigSet configSet() {
        return worldConfig() ? worldConfigSet() : globalConfigSet();
    }

    /** The tag whose value counts: the world's when it has one and the screen shows the world's settings, else the global one. */
    public ConfigTag renderTag() {
        return renderTag(configName());
    }

    public ConfigTag renderTag(String s) {
        return (worldConfig() && worldSpecific(s) ? worldConfigSet() : globalConfigSet()).config.getTag(s);
    }

    public ConfigTag getTag() {
        return getTag(configName());
    }

    public ConfigTag getTag(String s) {
        return configSet().config.getTag(s);
    }

    public ConfigTag activeTag() {
        return activeTag(configName());
    }

    public ConfigTag activeTag(String s) {
        return (worldSpecific() ? worldConfigSet() : globalConfigSet()).config.getTag(s);
    }

    /** Whether the options screen shows the world's settings. Without a screen (NEI threw then) the global ones count. */
    public boolean worldConfig() {
        return slot != null && slot.getGui().worldConfig();
    }

    public boolean defaulting() {
        return defaulting(configName());
    }

    public boolean defaulting(String s) {
        return worldConfig() && !worldSpecific(s);
    }

    public void onAdded(GuiOptionList.OptionScrollSlot slot) {
        this.slot = slot;
    }

    public void onAdded(OptionList list) {
        this.parent = list;
    }

    public void onMouseClicked(int mx, int my, int button) {}

    public void mouseClicked(int mx, int my, int button) {}

    public void draw(int mouseX, int mouseY, float frame) {}

    public int getHeight() {
        return 20;
    }

    public boolean onClick(int mouseX, int mouseY, int button) {
        return false;
    }

    public void update() {}

    public void keyTyped(char c, int keycode) {}

    public List<String> handleTooltip(int mx, int my, List<String> currenttip) {
        return currenttip;
    }

    public boolean showWorldSelector() {
        return true;
    }

    public boolean hasWorldOverride() {
        return worldSpecific();
    }
}
