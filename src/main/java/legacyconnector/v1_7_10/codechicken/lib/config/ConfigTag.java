package legacyconnector.v1_7_10.codechicken.lib.config;

import java.io.PrintWriter;

/** A tag of a CodeChickenLib config file: an optional value, comment and child tags. See {@link ConfigTagParent} for what it was read from. */
public class ConfigTag extends ConfigTagParent {
    public ConfigTagParent parent;
    public String name;
    public String qualifiedname;
    public String value;
    public boolean brace;
    /** Whether an empty line stands before the tag. */
    public boolean newline;
    public int position = Integer.MAX_VALUE;
    private int nextId;

    public ConfigTag(ConfigTagParent parent, String name) {
        this.parent = parent;
        this.name = name;
        qualifiedname = parent.getNameQualifier() + name;
        newline = parent.newlinemode == 2;
        parent.addChild(this);
    }

    @Override
    public String getNameQualifier() {
        return qualifiedname + ".";
    }

    @Override
    public void saveConfig() {
        parent.saveConfig();
    }

    public ConfigTag onLoaded() {
        return this;
    }

    /** Sets and writes the value. The setters return nothing: a call is linked by its return type too. */
    public void setValue(String value) {
        this.value = value;
        saveConfig();
    }

    public void setDefaultValue(String defaultValue) {
        if (value != null) return;
        value = defaultValue;
        saveConfig();
    }

    public void setIntValue(int i) {
        setValue(Integer.toString(i));
    }

    public void setBooleanValue(boolean b) {
        setValue(Boolean.toString(b));
    }

    public void setHexValue(int i) {
        setValue("0x" + Integer.toHexString(i));
    }

    public <T> void set(IConfigType<T> type, T entry) {
        setValue(type.configValue(entry));
    }

    public String getValue() {
        return value;
    }

    public String getValue(String defaultValue) {
        setDefaultValue(defaultValue);
        return value;
    }

    public int getIntValue() {
        return Integer.parseInt(getValue());
    }

    /** The default is written when the tag has no value or one that is no number (likewise below). */
    public int getIntValue(int defaultValue) {
        try {
            if (value != null) return getIntValue();
        } catch (NumberFormatException e) {
            // replaced by the default
        }
        setIntValue(defaultValue);
        return defaultValue;
    }

    public boolean getBooleanValue() {
        String text = getValue();
        if ("true".equalsIgnoreCase(text) || "yes".equalsIgnoreCase(text)) return true;
        if ("false".equalsIgnoreCase(text) || "no".equalsIgnoreCase(text)) return false;
        throw new NumberFormatException(qualifiedname + ".value=" + text);
    }

    public boolean getBooleanValue(boolean defaultValue) {
        try {
            if (value != null) return getBooleanValue();
        } catch (NumberFormatException e) {
            // replaced by the default
        }
        setBooleanValue(defaultValue);
        return defaultValue;
    }

    public int getHexValue() {
        return (int) Long.parseLong(getValue().replace("0x", ""), 16);
    }

    public int getHexValue(int defaultValue) {
        try {
            if (value != null) return getHexValue();
        } catch (NumberFormatException e) {
            // replaced by the default
        }
        setHexValue(defaultValue);
        return defaultValue;
    }

    public <T> T get(IConfigType<T> type) {
        try {
            return type.valueOf(getValue());
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    public <T> T get(IConfigType<T> type, T defaultValue) {
        try {
            if (value != null) return get(type);
        } catch (Exception e) {
            // replaced by the default
        }
        set(type, defaultValue);
        return defaultValue;
    }

    /** Writes the tag: its name is relative to the tag whose braces it stands in, a tag without braces writes its children beside itself. */
    public void save(PrintWriter writer, int tabs, String bracequalifier, boolean first) {
        String shown = qualifiedname.contains(".") && !bracequalifier.isEmpty() ? qualifiedname.substring(bracequalifier.length() + 1) : qualifiedname;
        if (newline && !first) ConfigFile.writeLine(writer, "", tabs);
        writeComment(writer, tabs);
        if (value != null) ConfigFile.writeLine(writer, shown + "=" + value, tabs);
        if (!hasChildTags()) return;
        if (!brace) {
            saveTagTree(writer, tabs, bracequalifier);
            return;
        }
        if (value == null) ConfigFile.writeLine(writer, shown, tabs);
        ConfigFile.writeLine(writer, "{", tabs);
        saveTagTree(writer, tabs + 1, qualifiedname);
        ConfigFile.writeLine(writer, "}", tabs);
    }

    @Override
    public ConfigTag setComment(String comment) {
        super.setComment(comment);
        return this;
    }

    @Override
    public ConfigTag setSortMode(int mode) {
        super.setSortMode(mode);
        return this;
    }

    public ConfigTag setNewLine(boolean b) {
        newline = b;
        saveConfig();
        return this;
    }

    public ConfigTag useBraces() {
        brace = true;
        if (parent.newlinemode == 1) newline = true;
        saveConfig();
        return this;
    }

    public ConfigTag setPosition(int pos) {
        position = pos;
        saveConfig();
        return this;
    }

    public int getId(String name, int defaultValue) {
        return getTag(name).getIntValue(defaultValue);
    }

    /** The id under the name; without a default the next one after the id asked for last. */
    public int getId(String name) {
        int id = getId(name, nextId);
        nextId = id + 1;
        return id;
    }

    /** The original's spelling. */
    public int getAcheivementId(String name, int defaultValue) {
        return getTag(name).getIntValue(defaultValue);
    }

    public ConfigTag setBaseID(int i) {
        nextId = i;
        return this;
    }

    public interface IConfigType<T> {
        String configValue(T entry);

        T valueOf(String text) throws Exception;
    }
}
