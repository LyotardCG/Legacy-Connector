package org.kylepitcock.legacyconnector.core;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.OnDatapackSyncEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * A recipe the client cannot decode (an ingredient or result that is an empty stack, e.g. from a legacy item that did
 * not translate) makes the whole recipe sync fail and disconnects every player. Such recipes are dropped before
 * recipes are sent, with a warning naming them.
 */
public final class RecipeSyncGuard {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/Recipes");

    private RecipeSyncGuard() {}

    private static boolean registered;

    /** Once, for every legacy version (the main mod class registers it; a platform's own call is then a no-op). */
    public static synchronized void register() {
        if (registered) return;
        registered = true;
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener((OnDatapackSyncEvent e) -> clean(e.getPlayerList().getServer().getRecipeManager(),
                e.getPlayerList().getServer().registryAccess()));
    }

    private static void clean(RecipeManager manager, net.minecraft.core.RegistryAccess access) {
        List<net.minecraft.world.item.crafting.Recipe<?>> keep = new ArrayList<>();
        List<String> dropped = new ArrayList<>();
        for (net.minecraft.world.item.crafting.Recipe<?> holder : manager.getRecipes()) {
            RuntimeException failure = failure(holder, access);
            if (failure == null) keep.add(holder);
            else {
                if (dropped.size() < 20) LOG.warn("Recipe {} (serializer {}) cannot be encoded: {}", holder.getId(), serializerName(holder), failure.toString());
                dropped.add(holder.getId().toString());
            }
        }
        if (dropped.isEmpty()) return;
        manager.replaceRecipes(keep);
        LOG.warn("Dropped {} recipe(s) that cannot be encoded (empty item stacks; clients cannot receive them): {}", dropped.size(), dropped);
    }

    /** A recipe is sendable when it encodes with its own serializer: the true test, and it keeps recipes of other mods
     * whose results are not item stacks (CustomMachinery machine recipes have an empty result item). */
    static boolean sendable(net.minecraft.world.item.crafting.Recipe<?> holder, net.minecraft.core.RegistryAccess access) {
        return failure(holder, access) == null;
    }

    private static String serializerName(net.minecraft.world.item.crafting.Recipe<?> holder) {
        try {
            return String.valueOf(net.minecraft.core.registries.BuiltInRegistries.RECIPE_SERIALIZER.getKey(holder.getSerializer()));
        } catch (RuntimeException e) {
            return "?";
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    static RuntimeException failure(net.minecraft.world.item.crafting.Recipe<?> holder, net.minecraft.core.RegistryAccess access) {
        try {
            var recipe = holder;
            var buf = new net.minecraft.network.FriendlyByteBuf(io.netty.buffer.Unpooled.buffer());
            try {
                ((net.minecraft.world.item.crafting.RecipeSerializer) recipe.getSerializer()).toNetwork(buf, recipe);
            } finally {
                buf.release();
            }
            return null;
        } catch (RuntimeException e) {
            return e;
        }
    }
}
