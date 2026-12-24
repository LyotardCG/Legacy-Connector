package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import java.util.function.Predicate;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;

/**
 * Forge 36's {@code ISelectiveResourceReloadListener} (removed in Forge 37): a reload listener told which kinds of resources reload. Every reload
 * of the game reloads all of them (Forge 36 narrowed it only for its own {@code refreshResources(types)}), so the plain reload passes a predicate
 * that accepts every type, as Forge's default did outside such a call.
 */
public interface SelectiveReloadListener1165 extends ResourceManagerReloadListener {
    @Override
    default void onResourceManagerReload(ResourceManager manager) {
        onResourceManagerReload(manager, type -> true);
    }

    void onResourceManagerReload(ResourceManager manager, Predicate<ResourceType1165> types);

    /**
     * Forge 36's {@code IResourceManagerReloadListener.getResourceType()}, inherited here: the kind of resource the listener reloads with, null by
     * default. Nothing in the game asks it any more; 1.16 listeners override it or call it (Scala objects forward it as a static method).
     */
    default ResourceType1165 getResourceType() {
        return null;
    }
}
