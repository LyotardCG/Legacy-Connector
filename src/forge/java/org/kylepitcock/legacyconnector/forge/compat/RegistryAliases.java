package org.kylepitcock.legacyconnector.forge.compat;

import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.registries.ForgeRegistry;
import net.minecraftforge.registries.RegistryManager;

/** NeoForge 1.21 keeps aliases on the vanilla registry ({@code Registry.addAlias/resolve}); Forge 1.20.1 keeps them on the ForgeRegistry behind it. */
public final class RegistryAliases {
    private RegistryAliases() {}

    private static ForgeRegistry<?> forge(Registry<?> registry) {
        return RegistryManager.ACTIVE.getRegistry(registry.key().location());
    }

    /** Old id -> new id. A registry Forge does not manage (no ForgeRegistry) takes no alias. */
    public static void add(Registry<?> registry, ResourceLocation from, ResourceLocation to) {
        ForgeRegistry<?> forge = forge(registry);
        if (forge == null) throw new IllegalStateException("not a Forge registry: " + registry.key());
        forge.addAlias(from, to);
    }

    /** The id an alias chain ends at, or {@code id} itself. */
    public static ResourceLocation resolve(Registry<?> registry, ResourceLocation id) {
        ForgeRegistry<?> forge = forge(registry);
        if (forge == null) return id;
        ResourceLocation now = id;
        for (int i = 0; i < 32; i++) { // the same loop guard as the registry's own lookups
            var next = forge.aliases.get(now);
            if (next == null || next.equals(now)) return now;
            now = next;
        }
        return now;
    }
}
