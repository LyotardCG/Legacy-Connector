package org.kylebeep.legacyconnector;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** A server level that is nothing but the blocks put into it; made without its constructor. */
public final class BlocksLevel extends ServerLevel implements org.kylebeep.legacyconnector.core.perf.LegacySlot {
    /** The mixin that gives levels and entities their view slot is not applied in a unit test. */
    private Object view;
    private Map<BlockPos, BlockState> blocks;
    /** The entities the level holds: what a search finds. */
    public java.util.List<net.minecraft.world.entity.Entity> entities;
    private net.minecraft.server.ServerScoreboard teams;
    /** What was put into the world, in order: the same list. */
    public java.util.List<net.minecraft.world.entity.Entity> added;

    private BlocksLevel() {
        super(null, null, null, null, null, null, null, false, 0, null, false, null);
    }

    public static BlocksLevel of(Map<BlockPos, BlockState> blocks) throws ReflectiveOperationException {
        var level = Allocated.of(BlocksLevel.class);
        level.blocks = new HashMap<>(blocks);
        level.entities = new java.util.ArrayList<>();
        level.teams = new net.minecraft.server.ServerScoreboard(null);
        Allocated.set(level, net.minecraft.world.level.Level.class, "random", net.minecraft.util.RandomSource.create(0));
        Allocated.set(level, net.minecraft.world.level.Level.class, "threadSafeRandom", net.minecraft.util.RandomSource.createThreadSafe());
        Allocated.set(level, net.minecraft.world.level.Level.class, "dimensionTypeRegistration", net.minecraft.core.Holder.direct(
                new net.minecraft.world.level.dimension.DimensionType(java.util.OptionalLong.empty(), true, false, false, true, 1.0, true, false, -64, 384, 384,
                        net.minecraft.tags.BlockTags.INFINIBURN_OVERWORLD, net.minecraft.world.level.dimension.BuiltinDimensionTypes.OVERWORLD_EFFECTS, 0.0F,
                        new net.minecraft.world.level.dimension.DimensionType.MonsterSettings(false, true, net.minecraft.util.valueproviders.ConstantInt.of(0), 0))));
        level.added = level.entities;
        return level;
    }

    /** Puts a block into the level, without telling anything about it. */
    public void put(BlockPos pos, BlockState state) {
        blocks.put(pos.immutable(), state);
    }

    @Override
    public boolean isLoaded(BlockPos pos) {
        return true;
    }

    private net.minecraft.server.MinecraftServer server;
    private net.minecraft.server.level.ServerChunkCache chunks;

    /** Also has a server, whose thread the test's is, and chunks that are all there. */
    public BlocksLevel withServer() throws ReflectiveOperationException {
        server = Allocated.of(net.minecraft.server.dedicated.DedicatedServer.class);
        Allocated.set(server, net.minecraft.server.MinecraftServer.class, "serverThread", Thread.currentThread());
        Allocated.set(server, net.minecraft.server.MinecraftServer.class, "potionBrewing", net.minecraft.world.item.alchemy.PotionBrewing.EMPTY);
        Allocated.set(this, ServerLevel.class, "server", server);
        var source = Allocated.of(Chunks.class);
        source.chunk = Allocated.of(OfBlocks.class);
        source.chunk.in = this;
        chunks = source;
        return this;
    }

    /** Also has a server (see {@link #withServer}) whose data packs hold one loot table: {@code block} drops one {@code drop}. */
    public BlocksLevel withDrops(net.minecraft.world.level.block.Block block, net.minecraft.world.item.Item drop) throws ReflectiveOperationException {
        withServer();
        var tables = new net.minecraft.core.MappedRegistry<>(net.minecraft.core.registries.Registries.LOOT_TABLE, com.mojang.serialization.Lifecycle.stable());
        tables.register(block.getLootTable(), net.minecraft.world.level.storage.loot.LootTable.lootTable().withPool(net.minecraft.world.level.storage.loot.LootPool.lootPool()
                .add(net.minecraft.world.level.storage.loot.entries.LootItem.lootTableItem(drop))).build(), net.minecraft.core.RegistrationInfo.BUILT_IN);
        var data = Allocated.of(net.minecraft.server.ReloadableServerResources.class);
        Allocated.set(data, net.minecraft.server.ReloadableServerResources.class, "fullRegistryHolder", new net.minecraft.server.ReloadableServerRegistries.Holder(
                new net.minecraft.core.RegistryAccess.ImmutableRegistryAccess(java.util.List.of(tables.freeze())).freeze()));
        var packs = Class.forName("net.minecraft.server.MinecraftServer$ReloadableResources")
                .getDeclaredConstructor(net.minecraft.server.packs.resources.CloseableResourceManager.class, net.minecraft.server.ReloadableServerResources.class);
        packs.setAccessible(true);
        Allocated.set(server, net.minecraft.server.MinecraftServer.class, "resources", packs.newInstance(null, data));
        var modifiers = Class.forName("net.neoforged.neoforge.common.NeoForgeEventHandler").getDeclaredField("INSTANCE");
        modifiers.setAccessible(true);
        if (modifiers.get(null) == null) modifiers.set(null, new net.neoforged.neoforge.common.loot.LootModifierManager());
        return this;
    }

    private static final class Chunks extends net.minecraft.server.level.ServerChunkCache {
        private Chunks() {
            super(null, null, null, null, null, null, 0, 0, false, null, null, null);
        }

        @Override
        public boolean hasChunk(int x, int z) {
            return true;
        }

        private OfBlocks chunk;

        @Override
        public net.minecraft.server.level.ChunkHolder getVisibleChunkIfPresent(long pos) {
            return null;
        }

        @Override
        public net.minecraft.world.level.chunk.LevelChunk getChunkNow(int x, int z) {
            return chunk;
        }

        @Override
        public net.minecraft.world.level.chunk.ChunkAccess getChunk(int x, int z, net.minecraft.world.level.chunk.status.ChunkStatus status, boolean load) {
            return chunk;
        }
    }

    /** Every chunk of the level: it reads the level's blocks. */
    private static final class OfBlocks extends net.minecraft.world.level.chunk.LevelChunk {
        private BlocksLevel in;

        private OfBlocks() {
            super(null, null);
        }

        @Override
        public BlockState getBlockState(BlockPos pos) {
            return in.getBlockState(pos);
        }

        @Override
        public net.minecraft.world.level.Level getLevel() {
            return in;
        }

        @Override
        public long getInhabitedTime() {
            return 0L;
        }
    }

    @Override
    public net.minecraft.server.MinecraftServer getServer() {
        return server;
    }

    @Override
    public net.minecraft.server.level.ServerChunkCache getChunkSource() {
        return chunks != null ? chunks : super.getChunkSource(); // a test may set its own
    }

    /** The list of portals and the builder of new ones, for tests that need them. */
    public net.minecraft.world.entity.ai.village.poi.PoiManager places;
    public net.minecraft.world.level.portal.PortalForcer builder;

    @Override
    public net.minecraft.world.entity.ai.village.poi.PoiManager getPoiManager() {
        return places;
    }

    @Override
    public net.minecraft.world.level.portal.PortalForcer getPortalForcer() {
        return builder;
    }

    private net.minecraft.core.RegistryAccess registries;

    /** Also knows the game's kinds of damage. */
    public BlocksLevel withDamage() throws ReflectiveOperationException {
        var kinds = new net.minecraft.core.MappedRegistry<>(net.minecraft.core.registries.Registries.DAMAGE_TYPE, com.mojang.serialization.Lifecycle.stable());
        net.minecraft.data.registries.VanillaRegistries.createLookup().lookupOrThrow(net.minecraft.core.registries.Registries.DAMAGE_TYPE).listElements()
                .forEach(t -> kinds.register(t.key(), t.value(), net.minecraft.core.RegistrationInfo.BUILT_IN));
        Allocated.set(this, net.minecraft.world.level.Level.class, "damageSources", new net.minecraft.world.damagesource.DamageSources(
                new net.minecraft.core.RegistryAccess.ImmutableRegistryAccess(java.util.List.of(kinds.freeze()))));
        return this;
    }

    /** Also answers the time, the seed, the enabled features and the wolves' variants, which some of the game's mobs ask for when they are made. */
    public BlocksLevel withWorldData() throws ReflectiveOperationException {
        var data = (net.minecraft.world.level.storage.WritableLevelData) java.lang.reflect.Proxy.newProxyInstance(BlocksLevel.class.getClassLoader(),
                new Class<?>[] {net.minecraft.world.level.storage.ServerLevelData.class}, (p, m, a) -> m.getReturnType() == long.class ? (Object) 0L
                        : m.getReturnType() == int.class ? (Object) 0 : m.getReturnType() == boolean.class ? (Object) false
                        : m.getReturnType() == net.minecraft.world.level.GameRules.class ? new net.minecraft.world.level.GameRules()
                        : m.getReturnType() == net.minecraft.world.Difficulty.class ? net.minecraft.world.Difficulty.NORMAL : null);
        Allocated.set(this, net.minecraft.world.level.Level.class, "levelData", data);
        var wolves = new net.minecraft.core.MappedRegistry<>(net.minecraft.core.registries.Registries.WOLF_VARIANT, com.mojang.serialization.Lifecycle.stable());
        net.minecraft.core.Registry.register(wolves, net.minecraft.world.entity.animal.WolfVariants.DEFAULT, new net.minecraft.world.entity.animal.WolfVariant(
                net.minecraft.resources.ResourceLocation.withDefaultNamespace("a"), net.minecraft.resources.ResourceLocation.withDefaultNamespace("b"),
                net.minecraft.resources.ResourceLocation.withDefaultNamespace("c"), net.minecraft.core.HolderSet.empty()));
        var all = new java.util.ArrayList<net.minecraft.core.Registry<?>>();
        net.minecraft.core.registries.BuiltInRegistries.REGISTRY.forEach(all::add);
        all.add(wolves.freeze());
        registries = new net.minecraft.core.RegistryAccess.ImmutableRegistryAccess(all); // not frozen: that would close the game's registries for later tests
        return this;
    }

    @Override
    public net.minecraft.world.flag.FeatureFlagSet enabledFeatures() {
        return net.minecraft.world.flag.FeatureFlags.DEFAULT_FLAGS;
    }

    /** Nobody hears it: there is no server to send it. */
    @Override
    public void playSeededSound(net.minecraft.world.entity.player.Player except, double x, double y, double z, net.minecraft.core.Holder<net.minecraft.sounds.SoundEvent> sound,
            net.minecraft.sounds.SoundSource source, float volume, float pitch, long seed) {}

    @Override
    public void playSeededSound(net.minecraft.world.entity.player.Player except, net.minecraft.world.entity.Entity at, net.minecraft.core.Holder<net.minecraft.sounds.SoundEvent> sound,
            net.minecraft.sounds.SoundSource source, float volume, float pitch, long seed) {}

    @Override
    public java.util.List<net.minecraft.server.level.ServerPlayer> players() {
        return java.util.List.of();
    }

    @Override
    public long getSeed() {
        return 0;
    }

    @Override
    public Object legacyconnector$slot1710() {
        return view;
    }

    @Override
    public void legacyconnector$setSlot1710(Object value) {
        view = value;
    }

    @Override
    public BlockState getBlockState(BlockPos pos) {
        return blocks.getOrDefault(pos, Blocks.AIR.defaultBlockState());
    }

    @Override
    public boolean addFreshEntity(net.minecraft.world.entity.Entity entity) {
        return added.add(entity);
    }

    @Override
    public net.minecraft.core.RegistryAccess registryAccess() {
        return registries != null ? registries : net.minecraft.core.RegistryAccess.fromRegistryOfRegistries(net.minecraft.core.registries.BuiltInRegistries.REGISTRY);
    }

    @Override
    @SuppressWarnings("deprecation")
    public boolean hasChunksAt(int fromX, int fromY, int fromZ, int toX, int toY, int toZ) {
        return true;
    }

    @Override
    public net.minecraft.world.entity.Entity getEntity(java.util.UUID id) {
        for (var e : entities) {
            if (e.getUUID().equals(id)) return e;
        }
        return null;
    }

    @Override
    public <T extends net.minecraft.world.entity.Entity> java.util.List<T> getEntities(net.minecraft.world.level.entity.EntityTypeTest<net.minecraft.world.entity.Entity, T> type,
            net.minecraft.world.phys.AABB box, java.util.function.Predicate<? super T> wanted) {
        var out = new java.util.ArrayList<T>();
        for (var e : entities) {
            T t = type.tryCast(e);
            if (t != null && box.intersects(e.getBoundingBox()) && wanted.test(t)) out.add(t);
        }
        return out;
    }

    @Override
    public net.minecraft.server.ServerScoreboard getScoreboard() {
        return teams;
    }

    /** Nobody is there to see or hear it. */
    @Override
    public void broadcastEntityEvent(net.minecraft.world.entity.Entity entity, byte state) {}

    @Override
    public void playSound(net.minecraft.world.entity.player.Player except, double x, double y, double z, net.minecraft.core.Holder<net.minecraft.sounds.SoundEvent> sound,
            net.minecraft.sounds.SoundSource source, float volume, float pitch) {}

    /** Every chunk is there: an item frame tells the comparators beside it when it is turned. */
    @Override
    public boolean hasChunk(int x, int z) {
        return true;
    }
}
