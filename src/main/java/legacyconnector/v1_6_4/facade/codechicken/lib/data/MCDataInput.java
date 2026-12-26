package legacyconnector.v1_6_4.facade.codechicken.lib.data;

/** Facade of the 1.7.10 shim's {@code MCDataInput} for 1.6.4 mods. See {@code Hierarchy.facadeOf}. Never instantiated. */
public final class MCDataInput {
    private MCDataInput() {}

    /** An int then, a short in 1.7.10. */
    public static int readUByte(legacyconnector.v1_7_10.codechicken.lib.data.MCDataInput self) {
        return self.readUByte();
    }
}
