package org.kylepitcock.legacyconnector.v1_19_2.migrate;

import javax.annotation.Nullable;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParam;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSet;

/**
 * 1.19.2's {@code LootContext.Builder} (stage C renames the class to this one for 1.19.2 jars only): 1.20 split it into {@link LootParams.Builder}
 * (the parameters, what {@code Block.getDrops} takes) and a new {@code LootContext.Builder} (random and the context). This one keeps the old API over a
 * {@link LootParams.Builder}, which {@link #params()} hands to 1.21.1 code; a mod's {@code getDrops(state, builder)} override receives one made around
 * the builder vanilla passes ({@link Loot1192#wrap}).
 */
public class LegacyLootContextBuilder1192 {
    private final LootParams.Builder params;
    @Nullable
    private RandomSource random;
    private long seed;

    public LegacyLootContextBuilder1192(ServerLevel level) {
        this(new LootParams.Builder(level));
    }

    LegacyLootContextBuilder1192(LootParams.Builder params) {
        this.params = params;
    }

    /** The 1.21.1 builder holding the parameters. */
    public LootParams.Builder params() {
        return params;
    }

    public LegacyLootContextBuilder1192 withRandom(RandomSource random) {
        this.random = random;
        return this;
    }

    public LegacyLootContextBuilder1192 withOptionalRandomSeed(long seed) {
        if (seed != 0L) this.random = RandomSource.create(seed);
        this.seed = seed;
        return this;
    }

    public LegacyLootContextBuilder1192 withOptionalRandomSeed(long seed, RandomSource fallback) {
        this.random = seed == 0L ? fallback : RandomSource.create(seed);
        this.seed = seed;
        return this;
    }

    public LegacyLootContextBuilder1192 withLuck(float luck) {
        params.withLuck(luck);
        return this;
    }

    public <T> LegacyLootContextBuilder1192 withParameter(LootContextParam<T> param, T value) {
        params.withParameter(param, value);
        return this;
    }

    public <T> LegacyLootContextBuilder1192 withOptionalParameter(LootContextParam<T> param, @Nullable T value) {
        params.withOptionalParameter(param, value);
        return this;
    }

    public LegacyLootContextBuilder1192 withDynamicDrop(ResourceLocation id, LootParams.DynamicDrop drop) {
        params.withDynamicDrop(id, drop);
        return this;
    }

    public ServerLevel getLevel() {
        return params.getLevel();
    }

    public <T> T getParameter(LootContextParam<T> param) {
        return params.getParameter(param);
    }

    @Nullable
    public <T> T getOptionalParameter(LootContextParam<T> param) {
        return params.getOptionalParameter(param);
    }

    /** The random a context made now uses: the one set, else one from the seed, else the level's (1.19.2's fallback). */
    RandomSource random() {
        if (random != null) return random;
        return seed != 0L ? RandomSource.create(seed) : params.getLevel().getRandom();
    }

    /** {@code builder.create(paramSet)}: the parameters checked against the set, then a 1.21.1 context with this builder's random. */
    public LootContext create(LootContextParamSet set) {
        return new LootContext.Builder(params.create(set)).withOptionalRandomSource(random()).create(java.util.Optional.empty());
    }
}
