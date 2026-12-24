package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import java.util.function.Predicate;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;

/**
 * Forge 36's {@code SelectiveReloadStateHandler} (removed in Forge 37): the resource types the current reload covers, set around Forge 36's
 * {@code refreshResources(types)}. Every reload of the game covers all types, so outside a mod's own {@link #beginReload}/{@link #endReload} pair
 * the answer is {@link ReloadRequirements1165#all()}, as Forge's was.
 */
public enum SelectiveReloadState1165 {
    INSTANCE;

    private volatile Predicate<ResourceType1165> current = ReloadRequirements1165.all();

    public void beginReload(Predicate<ResourceType1165> types) {
        current = types == null ? ReloadRequirements1165.all() : types;
    }

    public Predicate<ResourceType1165> get() {
        return current;
    }

    public void endReload() {
        current = ReloadRequirements1165.all();
    }

    /** Whether the listener reloads now: a listener of no particular type always does. */
    public boolean test(ResourceManagerReloadListener listener) {
        ResourceType1165 type = listener instanceof SelectiveReloadListener1165 selective ? selective.getResourceType() : null;
        return type == null || current.test(type);
    }
}
