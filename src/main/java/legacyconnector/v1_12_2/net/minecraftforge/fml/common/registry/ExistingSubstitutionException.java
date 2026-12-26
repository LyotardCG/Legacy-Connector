package legacyconnector.v1_12_2.net.minecraftforge.fml.common.registry;

import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;

/** 1.8 to 1.11: the name has a substitute already, or the object is one. */
public class ExistingSubstitutionException extends Exception {
    private static final long serialVersionUID = 1L;

    public ExistingSubstitutionException(ResourceLocation fromName, Object toReplace) {
    }
}
