package legacyconnector.v1_7_10.codechicken.nei.config;

import java.util.ArrayList;
import java.util.HashMap;
import legacyconnector.v1_7_10.codechicken.nei.NEIClientConfig;
import legacyconnector.v1_7_10.net.minecraft.client.gui.GuiScreen;

/**
 * A page of options: a tree by the dots of the names ("tools.dump.items" is the option "items" of the list "dump" of the list "tools"). Its
 * screen is never opened, see {@link GuiOptionList}.
 */
public class OptionList extends OptionButton {
    public static final OptionList root = new RootOptionList();

    public ArrayList<Option> optionList = new ArrayList<>();
    public HashMap<String, Option> options = new HashMap<>();

    /** The list of that full name, made when there is none. */
    public static OptionList getOptionList(String fullName) {
        Option o = root.getOption(fullName);
        if (o == null) root.addOption(o = new OptionList(fullName));
        return (OptionList) o;
    }

    /** Puts the list in, with the options of the one that was there. */
    public static void setOptionList(OptionList list) {
        OptionList prev = (OptionList) root.getOption(list.fullName());
        if (prev == null) {
            root.addOption(list);
            return;
        }
        list.parent = prev.parent;
        list.options = prev.options;
        list.optionList = prev.optionList;
        for (Option o : list.optionList) o.parent = list;
        String name = list.fullName();
        list.parent.options.put(name.substring(name.lastIndexOf('.') + 1), list); // NEI put it under its full name, where nothing looks a list of a list up
        list.parent.optionList.remove(prev);
        list.parent.addSorted(list);
    }

    /** What stands before the first dot, the whole name without one. */
    public static String parent(String fullName) {
        int i = fullName.indexOf('.');
        return i < 0 ? fullName : fullName.substring(0, i);
    }

    /** What stands after the first dot, the whole name without one. */
    public static String child(String fullName) {
        return fullName.substring(fullName.indexOf('.') + 1);
    }

    public OptionList(String name) {
        super(name);
    }

    private OptionList subList(String name) {
        OptionList o = (OptionList) getOption(name);
        if (o == null) addOption(o = new OptionList(name));
        return o;
    }

    public Option getOption(String fullName) {
        return fullName.contains(".") ? subList(parent(fullName)).getOption(child(fullName)) : options.get(fullName);
    }

    public void addOption(Option o) {
        o.namespace = fullName();
        addOption(o, o.fullName(), o.name);
    }

    private void addOption(Option o, String fullName, String subName) {
        if (subName.contains(".")) {
            subList(parent(subName)).addOption(o, fullName, child(subName));
            return;
        }
        Option replaced = options.put(subName, o);
        if (replaced != null) {
            NEIClientConfig.logger.warn("Replacing option: {}", fullName);
            optionList.remove(replaced); // NEI listed the old one beside the new one: a mod that loads its config again doubled its rows
        }
        addSorted(o);
        o.onAdded(this);
    }

    public void addSorted(Option o) {
        optionList.add(o);
    }

    public GuiOptionList getGui(GuiScreen parent, OptionList list, boolean world) {
        return this.parent.getGui(parent, list, world);
    }

    /** NEI showed the page. There is none to show, and the button that opened it belonged to NEI's overlay. */
    public void openGui(GuiScreen parent, boolean world) {
    }

    @Override
    public boolean showWorldSelector() {
        return false;
    }

    private static final class RootOptionList extends OptionList {
        private RootOptionList() {
            super(null);
        }

        @Override
        public ConfigSet globalConfigSet() {
            return null;
        }

        @Override
        public ConfigSet worldConfigSet() {
            return null;
        }

        @Override
        public OptionList configBase() {
            return null;
        }

        @Override
        public GuiOptionList getGui(GuiScreen parent, OptionList list, boolean world) {
            return new GuiOptionList(parent, list, world);
        }
    }
}
