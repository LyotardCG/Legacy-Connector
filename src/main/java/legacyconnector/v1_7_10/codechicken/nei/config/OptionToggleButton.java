package legacyconnector.v1_7_10.codechicken.nei.config;

/** An on/off option: its value is the boolean of its config tag, its text the translation of the name with ".true" or ".false". */
public class OptionToggleButton extends OptionButton {
    /** Whether the name stands before the button. */
    public final boolean prefixed;

    public OptionToggleButton(String name, boolean prefixed) {
        super(name);
        this.prefixed = prefixed;
    }

    public OptionToggleButton(String name) {
        this(name, false);
    }

    public boolean state() {
        return renderTag().getBooleanValue();
    }

    @Override
    public String getButtonText() {
        return translateN(name + (state() ? ".true" : ".false"));
    }

    @Override
    public String getPrefix() {
        return prefixed ? translateN(name) : null;
    }

    @Override
    public boolean onClick(int button) {
        getTag().setBooleanValue(!state());
        return true;
    }
}
