package legacyconnector.v1_6_4.facade.net.minecraft.server.dedicated;

/** Facade of the 1.7.10 shim's {@code PropertyManager} for 1.6.4 mods. See {@code Hierarchy.facadeOf}. Never instantiated. */
public final class PropertyManager {
    private PropertyManager() {}

    /** {@code getProperty(key, default)}: 1.7.10's {@code getStringProperty} (a missing key is written with the default and the file saved). */
    public static String getProperty(legacyconnector.v1_7_10.net.minecraft.server.dedicated.PropertyManager self, String key, String defaultValue) {
        return self.getStringProperty(key, defaultValue);
    }
}
