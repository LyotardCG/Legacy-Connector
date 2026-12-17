package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import java.util.function.DoubleSupplier;

/**
 * GeckoLib 4.8's molang variable ({@code com.eliotlash.mclib.math.Variable}, bundled in GeckoLib 4.8, gone from GeckoLib 4.9): a named value a mod
 * registers once ({@code MolangParser.register}) and sets as its model animates. Registered, it is read live through GeckoLib 4.9's
 * {@code MathParser} variable of the same name ({@link GeckoMolangParser#register}).
 */
public class GeckoMolangVariable implements DoubleSupplier {
    private final String name;
    private volatile double value;

    public GeckoMolangVariable(String name, double value) {
        this.name = name;
        this.value = value;
    }

    public void set(double value) {
        this.value = value;
    }

    public double get() {
        return value;
    }

    public String getName() {
        return name;
    }

    @Override
    public double getAsDouble() {
        return value;
    }

    @Override
    public String toString() {
        return name;
    }
}
