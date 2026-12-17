package legacyconnector.v1_6_4.facade.net.minecraft.server.dedicated;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/**
 * Facade of the 1.7.10 shim's {@code DedicatedServer} for 1.6.4 and older mods: the typed reads of server.properties. A key the file lacks is
 * set to the default, as the original did (it reaches the file with the next {@code saveProperties()}). See {@code Hierarchy.facadeOf}. Never instantiated.
 */
public final class DedicatedServer {
    private DedicatedServer() {}

    public static String getStringProperty(legacyconnector.v1_7_10.net.minecraft.server.dedicated.DedicatedServer self, String key, String fallback) {
        String value = read(self, key);
        if (value != null) return value;
        if (key != null && fallback != null) self.setProperty(key, fallback);
        return fallback;
    }

    public static int getIntProperty(legacyconnector.v1_7_10.net.minecraft.server.dedicated.DedicatedServer self, String key, int fallback) {
        String value = read(self, key);
        if (value != null) {
            try {
                return Integer.parseInt(value.trim());
            } catch (NumberFormatException e) {
                // the original replaced an unreadable value with the default
            }
        }
        if (key != null) self.setProperty(key, fallback);
        return fallback;
    }

    public static boolean getBooleanProperty(legacyconnector.v1_7_10.net.minecraft.server.dedicated.DedicatedServer self, String key, boolean fallback) {
        String value = read(self, key);
        if (value != null) {
            String v = value.trim();
            if (v.equalsIgnoreCase("true")) return true;
            if (v.equalsIgnoreCase("false")) return false;
        }
        if (key != null) self.setProperty(key, fallback);
        return fallback;
    }

    /** The value set in this run ({@code setProperty}), else the one in server.properties, else null. */
    private static String read(legacyconnector.v1_7_10.net.minecraft.server.dedicated.DedicatedServer self, String key) {
        if (key == null) return null;
        String changed = self.mcc$changedProperty(key);
        if (changed != null) return changed;
        Path file = Path.of("server.properties");
        if (!Files.isRegularFile(file)) return null;
        Properties properties = new Properties();
        try (var in = Files.newInputStream(file)) {
            properties.load(in);
        } catch (java.io.IOException e) {
            return null;
        }
        return properties.getProperty(key);
    }
}
