package legacyconnector.v1_6_4.facade.cpw.mods.fml.common;

/** Facade of the 1.7.10 shim's {@code ObfuscationReflectionHelper} for 1.6.4 and older mods. See {@code Hierarchy.facadeOf}. Never instantiated. */
public final class ObfuscationReflectionHelper {
    private ObfuscationReflectionHelper() {}

    /** The FML 1.4 form {@code setPrivateValue(class, instance, fieldIndex, value)} (index before the value), deprecated but still in 1.6.4. */
    public static void setPrivateValue(Class<?> cls, Object instance, int fieldIndex, Object value) {
        legacyconnector.v1_7_10.cpw.mods.fml.relauncher.ReflectionHelper.setPrivateValue((Class) cls, instance, value, fieldIndex);
    }
}
