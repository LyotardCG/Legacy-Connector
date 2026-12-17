package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import legacyconnector.v1_20_1.net.minecraftforge.common.capabilities.Capability;
import legacyconnector.v1_20_1.net.minecraftforge.common.capabilities.CapabilityManager;
import legacyconnector.v1_20_1.net.minecraftforge.common.capabilities.CapabilityToken;

/**
 * Forge 36/37 {@code @CapabilityInject(IFoo.class)}: Forge set the annotated static field (or called the annotated static method) once the capability
 * of that interface was registered, and never when it was not, so mods test the field for null to see whether an optional mod is there. The loader
 * ({@code CapabilityInjectPass}) fills the fields at the end of the class initializer through {@link #inject}: the capability of that interface, or
 * null when the interface cannot be loaded (its mod is not installed).
 */
public final class CapabilityInject1165 {
    private CapabilityInject1165() {}

    /** {@code type}: the interface's binary name ({@code a.b.IFoo$Bar}); {@code caller}: the class holding the annotation, whose loader resolves it. */
    public static Capability<?> inject(String type, Class<?> caller) {
        try {
            Class.forName(type, false, caller.getClassLoader());
        } catch (ClassNotFoundException | LinkageError absent) {
            return null;
        }
        return CapabilityManager.get(new CapabilityToken<Object>() {
            @Override
            protected String getType() {
                return type;
            }
        });
    }
}
