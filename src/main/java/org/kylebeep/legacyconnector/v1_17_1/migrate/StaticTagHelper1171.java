package org.kylebeep.legacyconnector.v1_17_1.migrate;

import java.util.List;
import java.util.Set;
import java.util.function.Supplier;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;

/**
 * 1.16/1.17's {@code StaticTagHelper} (SRG {@code TagRegistry}): the object behind a tags class ({@code BlockTags.HELPER}, ...) that bound the game's and
 * the mods' named tags and swapped their contents on every reload. 1.18 replaced it with {@code TagKey}s, whose contents the registries hold. This
 * stand-in answers with the stage's named tags ({@link Tags1171}): {@code bind} and Forge's {@code createOptional} name a tag of its registry (the
 * defaults of an optional tag are dropped: a 1.18+ tag nobody fills is empty, which is what 1.16 used the defaults for until data packs loaded),
 * {@code getWrappers}/{@code getStaticTags} list the bound tags, {@code getAllTags} is the registry's tag collection, and {@code resetToEmpty}/{@code reset}
 * do nothing (the registries own tag contents and reload them themselves).
 */
public final class StaticTagHelper1171<T> {
    private final ResourceKey<? extends Registry<T>> registry;
    private final Class<?> owner;

    private final String directory;

    private StaticTagHelper1171(ResourceKey<? extends Registry<T>> registry, Class<?> owner, String directory) {
        this.registry = registry;
        this.owner = owner;
        this.directory = directory;
    }

    public static final StaticTagHelper1171<net.minecraft.world.level.block.Block> BLOCKS = new StaticTagHelper1171<>(Registries.BLOCK, net.minecraft.tags.BlockTags.class, "tags/blocks");
    public static final StaticTagHelper1171<net.minecraft.world.item.Item> ITEMS = new StaticTagHelper1171<>(Registries.ITEM, net.minecraft.tags.ItemTags.class, "tags/items");
    public static final StaticTagHelper1171<net.minecraft.world.level.material.Fluid> FLUIDS = new StaticTagHelper1171<>(Registries.FLUID, net.minecraft.tags.FluidTags.class, "tags/fluids");
    public static final StaticTagHelper1171<net.minecraft.world.entity.EntityType<?>> ENTITY_TYPES = new StaticTagHelper1171<>(Registries.ENTITY_TYPE, net.minecraft.tags.EntityTypeTags.class, "tags/entity_types");
    public static final StaticTagHelper1171<net.minecraft.world.level.gameevent.GameEvent> GAME_EVENTS = new StaticTagHelper1171<>(Registries.GAME_EVENT, net.minecraft.tags.GameEventTags.class, "tags/game_events");

    /** The {@code HELPER} fields of the tags classes (the loader reads them through these). */
    public static StaticTagHelper1171<net.minecraft.world.level.block.Block> blocks() {
        return BLOCKS;
    }

    public static StaticTagHelper1171<net.minecraft.world.item.Item> items() {
        return ITEMS;
    }

    public static StaticTagHelper1171<net.minecraft.world.level.material.Fluid> fluids() {
        return FLUIDS;
    }

    public static StaticTagHelper1171<net.minecraft.world.entity.EntityType<?>> entityTypes() {
        return ENTITY_TYPES;
    }

    public static StaticTagHelper1171<net.minecraft.world.level.gameevent.GameEvent> gameEvents() {
        return GAME_EVENTS;
    }

    /** The data pack folder of 1.17's tags of this registry. */
    public String getDirectory() {
        return directory;
    }

    public Tag1171.Named<T> bind(String id) {
        return Tags1171.bound(Tags1171.named(registry, id));
    }

    public Tag1171.Named<T> createOptional(ResourceLocation id) {
        return Tags1171.bound(NamedTag1171.of(registry, id));
    }

    public Tag1171.Named<T> createOptional(ResourceLocation id, Set<Supplier<T>> defaults) {
        return createOptional(id);
    }

    public List<Tag1171.Named<T>> getWrappers() {
        return Tags1171.wrappers(owner, registry);
    }

    public List<Tag1171.Named<T>> getStaticTags() {
        return getWrappers();
    }

    public TagCollection1171<T> getAllTags() {
        return TagCollection1171.of(registry);
    }

    public ResourceKey<? extends Registry<T>> getKey() {
        return registry;
    }

    public void resetToEmpty() {
    }

    public void reset(Object container) {
    }

    /** 1.16/1.17's {@code StaticTags} (SRG {@code TagRegistryManager}): its reset and check calls, which the registries' own tags do now. */
    public static final class All {
        private All() {}

        /** The helpers Forge 37 made for its own registries with a tag folder ({@code GameData}), which no class of the game names. */
        private static final List<StaticTagHelper1171<?>> KNOWN = List.of(BLOCKS, ITEMS, FLUIDS, ENTITY_TYPES, GAME_EVENTS,
                new StaticTagHelper1171<>(Registries.POTION, All.class, "tags/potions"),
                new StaticTagHelper1171<>(Registries.ENCHANTMENT, All.class, "tags/enchantments"),
                new StaticTagHelper1171<>(Registries.BLOCK_ENTITY_TYPE, All.class, "tags/block_entity_types"));

        /** Forge 37's {@code StaticTags.get(registry name)}: null for a registry without tags (a mod's own registry with a tag folder is not known here). */
        public static StaticTagHelper1171<?> get(ResourceLocation registry) {
            for (StaticTagHelper1171<?> helper : KNOWN) {
                if (helper.registry.location().equals(registry)) return helper;
            }
            return null;
        }

        public static void resetAllToEmpty() {
        }

        public static void resetAll(Object container) {
        }
    }
}
