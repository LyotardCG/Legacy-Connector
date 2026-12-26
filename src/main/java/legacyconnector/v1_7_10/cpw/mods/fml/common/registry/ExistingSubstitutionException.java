package legacyconnector.v1_7_10.cpw.mods.fml.common.registry;

/** The name has a substitute already, or the object is one. */
public class ExistingSubstitutionException extends Exception {
    private static final long serialVersionUID = 1L;

    public ExistingSubstitutionException(String fromName, Object toReplace) {
    }
}
