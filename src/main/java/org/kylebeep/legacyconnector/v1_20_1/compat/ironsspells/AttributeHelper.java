package org.kylebeep.legacyconnector.v1_20_1.compat.ironsspells;

import java.util.UUID;
import net.minecraft.resources.ResourceLocation;

/** Stands in for {@code AttributeHelper} of 1.20.1: the modifier UUID the mod made from an id. */
public class AttributeHelper {
    public static UUID uuidFromId(ResourceLocation id) {
        return UUID.nameUUIDFromBytes(id.toString().getBytes());
    }
}
