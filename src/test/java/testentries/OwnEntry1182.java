package testentries;

import net.minecraft.resources.ResourceLocation;

/** A mod's own registry entry type, as a 1.16 mod wrote it (its own field and setter); used by DeferredEntryName1182Test. */
public class OwnEntry1182 {
    private ResourceLocation name;

    public final OwnEntry1182 setRegistryName(ResourceLocation name) {
        if (this.name != null) throw new IllegalStateException("Attempted to set registry name with existing registry name!");
        this.name = name;
        return this;
    }

    public ResourceLocation id() {
        return name;
    }
}
