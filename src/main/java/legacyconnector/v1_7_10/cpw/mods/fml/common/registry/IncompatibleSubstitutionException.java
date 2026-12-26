package legacyconnector.v1_7_10.cpw.mods.fml.common.registry;

/** The substitute is not of a subclass of the object it replaces. */
public class IncompatibleSubstitutionException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public IncompatibleSubstitutionException(String fromName, Object replacement, Object original) {
        super(String.format("The substitute %s for %s (type %s) is type incompatible.", replacement.getClass().getName(), fromName, original.getClass().getName()));
    }
}
