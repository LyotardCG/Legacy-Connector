package legacyconnector.v1_12_2.net.minecraftforge.fml.common.registry;

import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;

/** 1.8 to 1.11: the substitute does not extend the class of what it replaces. */
public class IncompatibleSubstitutionException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public IncompatibleSubstitutionException(ResourceLocation fromName, Object replacement, Object original) {
        super(String.format("The substitute %s for %s (type %s) is type incompatible.", replacement.getClass().getName(), fromName, original.getClass().getName()));
    }
}
