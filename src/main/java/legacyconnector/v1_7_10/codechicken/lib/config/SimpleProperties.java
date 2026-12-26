package legacyconnector.v1_7_10.codechicken.lib.config;

import java.io.File;
import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

/** A file of key=value lines, written again on each change if asked to. */
public class SimpleProperties {
    public HashMap<String, String> propertyMap = new HashMap<>();
    public File propertyFile;
    public boolean saveOnChange;
    public String encoding;
    private boolean loading;

    public SimpleProperties(File file, boolean saveOnChange, String encoding) {
        this.propertyFile = file;
        this.saveOnChange = saveOnChange;
        this.encoding = encoding;
    }

    public SimpleProperties(File file, boolean saveOnChange) {
        this(file, saveOnChange, Charset.defaultCharset().name());
    }

    public SimpleProperties(File file) {
        this(file, true);
    }

    public void load() {
        clear();
        loading = true;
        try {
            // decoded without failing on a byte the encoding does not have
            for (String line : new String(Files.readAllBytes(propertyFile.toPath()), Charset.forName(encoding)).split("\\R")) {
                int eq = line.indexOf('=');
                if (eq >= 0) setProperty(line.substring(0, eq), line.substring(eq + 1));
            }
        } catch (IOException e) {
            throw new RuntimeException(e);
        } finally {
            loading = false;
        }
    }

    public void save() {
        List<String> lines = new ArrayList<>();
        propertyMap.forEach((k, v) -> lines.add(k + "=" + v));
        try {
            Files.write(propertyFile.toPath(), (String.join(System.lineSeparator(), lines) + System.lineSeparator()).getBytes(Charset.forName(encoding)));
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    private void changed() {
        if (saveOnChange && !loading) save();
    }

    public void clear() {
        propertyMap.clear();
    }

    public boolean hasProperty(String key) {
        return propertyMap.containsKey(key);
    }

    public void removeProperty(String key) {
        if (propertyMap.remove(key) != null) changed();
    }

    public void setProperty(String key, int value) {
        setProperty(key, Integer.toString(value));
    }

    public void setProperty(String key, boolean value) {
        setProperty(key, Boolean.toString(value));
    }

    public void setProperty(String key, String value) {
        propertyMap.put(key, value);
        changed();
    }

    public int getProperty(String property, int defaultValue) {
        try {
            return Integer.parseInt(getProperty(property, Integer.toString(defaultValue)));
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    public boolean getProperty(String property, boolean defaultValue) {
        return Boolean.parseBoolean(getProperty(property, Boolean.toString(defaultValue)));
    }

    /** The value; a missing one is set to the default. */
    public String getProperty(String property, String defaultValue) {
        String value = propertyMap.get(property);
        if (value != null) return value;
        setProperty(property, defaultValue);
        return defaultValue;
    }

    public String getProperty(String property) {
        return propertyMap.get(property);
    }
}
