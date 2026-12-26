package org.kylebeep.legacyconnector.v1_13_2.migrate;

import com.google.common.util.concurrent.ListenableFuture;
import com.google.common.util.concurrent.SettableFuture;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.util.thread.BlockableEventLoop;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.configurations.OreConfiguration;
import net.minecraft.world.level.levelgen.structure.templatesystem.RuleTest;
import net.minecraft.world.level.levelgen.structure.templatesystem.RuleTestType;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParam;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSet;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import org.kylebeep.legacyconnector.v1_16_5.migrate.BlockEntity1165;
import org.kylebeep.legacyconnector.v1_19_2.migrate.LegacyLootContextBuilder1192;

/** World, ray trace, loot and scheduling members 1.14 removed or reshaped (forward stage Y0, forward/1.13.2/mc-calls.tsv names each). */
public final class World1132 {
    private World1132() {}

    // ------------------------------------------------------------------ scheduled tasks (Guava futures until 1.13)

    /** {@code addScheduledTask(Runnable)} of the client and the server: at once on their own thread, else queued. */
    public static ListenableFuture<Object> schedule(Object executor, Runnable task) {
        return listenable(((BlockableEventLoop<?>) executor).submit(task));
    }

    /** {@code callFromMainThread(Callable)}. */
    public static <V> ListenableFuture<V> schedule(Object executor, Callable<V> task) {
        SettableFuture<V> out = SettableFuture.create();
        ((BlockableEventLoop<?>) executor).submit(() -> {
            try {
                out.set(task.call());
            } catch (Exception e) {
                out.setException(e);
            }
        });
        return out;
    }

    /** Forge 25's {@code NetworkEvent.Context.enqueueWork}. */
    public static ListenableFuture<Object> enqueueWork(legacyconnector.v1_20_1.net.minecraftforge.network.NetworkEvent.Context context, Runnable task) {
        return listenable(context.enqueueWork(task));
    }

    private static ListenableFuture<Object> listenable(CompletableFuture<?> future) {
        SettableFuture<Object> out = SettableFuture.create();
        future.whenComplete((value, error) -> {
            if (error != null) out.setException(error);
            else out.set(value);
        });
        return out;
    }

    // ------------------------------------------------------------------ entities and players of a level

    /** {@code world.spawnEntity(entity)}: a client world took it too (a mod's client-only visual). */
    public static boolean addEntity(Level level, Entity entity) {
        if (!level.isClientSide()) return level.addFreshEntity(entity);
        ClientWorld1132.addEntity(level, entity);
        return true;
    }

    public static boolean addEntity(LevelAccessor level, Entity entity) {
        return level instanceof Level real ? addEntity(real, entity) : level.addFreshEntity(entity);
    }

    /** {@code world.playerEntities}. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static List<Player> players(Level level) {
        return (List) level.players();
    }

    /** {@code world.loadedEntityList}: a copy, as the game keeps its entities in sections now. */
    public static List<Entity> loadedEntities(Level level) {
        List<Entity> out = new ArrayList<>();
        (level instanceof ServerLevel server ? server.getAllEntities() : ClientWorld1132.entities(level)).forEach(out::add);
        return out;
    }

    /** {@code createExplosion(source, x, y, z, strength, damagesTerrain)}. */
    public static Explosion explode(Level level, Entity source, double x, double y, double z, float strength, boolean damagesTerrain) {
        return level.explode(source, x, y, z, strength, damagesTerrain ? Level.ExplosionInteraction.BLOCK : Level.ExplosionInteraction.NONE);
    }

    private static final Map<String, GameRules.Key<?>> RULES = new ConcurrentHashMap<>();

    /** {@code gameRules.getBoolean("doMobSpawning")}: rules had string names; an unknown or number rule answers false. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static boolean gameRule(GameRules rules, String name) {
        GameRules.Key<?> key = RULES.get(name);
        if (key == null) {
            GameRules.visitGameRuleTypes(new GameRules.GameRuleTypeVisitor() {
                @Override
                public <T extends GameRules.Value<T>> void visit(GameRules.Key<T> rule, GameRules.Type<T> ruleType) {
                    RULES.put(rule.getId(), rule);
                }
            });
            key = RULES.get(name);
        }
        if (key == null) return false;
        Object value = rules.getRule((GameRules.Key) key);
        return value instanceof GameRules.BooleanValue flag && flag.get();
    }

    // ------------------------------------------------------------------ ray traces (one RayTraceResult class, null for a miss)

    public static HitResult.Type hitType(HitResult hit) {
        return hit.getType();
    }

    public static Entity hitEntity(HitResult hit) {
        return hit instanceof EntityHitResult entity ? entity.getEntity() : null;
    }

    public static Direction hitSide(HitResult hit) {
        return hit instanceof BlockHitResult block ? block.getDirection() : null;
    }

    public static BlockPos hitPos(HitResult hit) {
        return hit instanceof BlockHitResult block ? block.getBlockPos() : null;
    }

    public static HitResult rayTrace(Level level, Vec3 from, Vec3 to) {
        return rayTrace(level, from, to, ClipContext.Fluid.NONE, false, false);
    }

    public static HitResult rayTrace(Level level, Vec3 from, Vec3 to, ClipContext.Fluid fluids) {
        return rayTrace(level, from, to, fluids, false, false);
    }

    public static HitResult rayTrace(Level level, Vec3 from, Vec3 to, ClipContext.Fluid fluids, boolean ignoreWithoutCollision, boolean returnMiss) {
        if (isNaN(from) || isNaN(to)) return null;
        BlockHitResult hit = level.clip(new ClipContext(from, to, ignoreWithoutCollision ? ClipContext.Block.COLLIDER : ClipContext.Block.OUTLINE, fluids,
                CollisionContext.empty()));
        return hit.getType() == HitResult.Type.MISS && !returnMiss ? null : hit;
    }

    private static boolean isNaN(Vec3 v) {
        return Double.isNaN(v.x) || Double.isNaN(v.y) || Double.isNaN(v.z);
    }

    /** {@code box.calculateIntercept(from, to)}: the point and side, or null. */
    public static HitResult intercept(AABB box, Vec3 from, Vec3 to) {
        return AABB.clip(List.of(box), from, to, BlockPos.ZERO);
    }

    // ------------------------------------------------------------------ item use contexts (hit as three floats within the block)

    public static Level level(Player player) {
        return player.level();
    }

    public static InteractionHand hand(Player player, ItemStack stack) {
        return player != null && player.getOffhandItem() == stack && player.getMainHandItem() != stack ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
    }

    public static BlockHitResult hit(BlockPos pos, Direction side, float x, float y, float z) {
        return new BlockHitResult(new Vec3(pos.getX() + x, pos.getY() + y, pos.getZ() + z), side, pos, false);
    }

    public static float hitX(UseOnContext context) {
        return (float) (context.getClickLocation().x - context.getClickedPos().getX());
    }

    public static float hitY(UseOnContext context) {
        return (float) (context.getClickLocation().y - context.getClickedPos().getY());
    }

    public static float hitZ(UseOnContext context) {
        return (float) (context.getClickLocation().z - context.getClickedPos().getZ());
    }

    // ------------------------------------------------------------------ block entity types, ores, loot contexts

    /** {@code TileEntityType.Builder.create(supplier)}: 1.13 listed no blocks; a type without any accepts every block (BlockEntityTypeNoBlocks1165Mixin). */
    public static <T extends BlockEntity> BlockEntityType.Builder<T> blockEntityType(Supplier<? extends T> supplier) {
        return BlockEntity1165.builder(supplier, new Block[0]);
    }

    /** {@code chunk.x} and {@code chunk.z}. */
    public static int chunkX(net.minecraft.world.level.chunk.LevelChunk chunk) {
        return chunk.getPos().x;
    }

    public static int chunkZ(net.minecraft.world.level.chunk.LevelChunk chunk) {
        return chunk.getPos().z;
    }

    /** 1.13's {@code MinableConfig.IS_ROCK} (stone, granite, diorite, andesite; 1.14 has a filler enum): today's base stone, the deep half of the world included. */
    public static final Predicate<BlockState> IS_ROCK = state -> state != null && state.is(net.minecraft.tags.BlockTags.BASE_STONE_OVERWORLD);

    /** The read of that field (a row of {@code forward/1.13.2/mc-fields.tsv} names a method). */
    public static Predicate<BlockState> IS_ROCK() {
        return IS_ROCK;
    }

    /** The predicate of 1.13's {@code MinableConfig} (what an ore replaces). */
    public static RuleTest oreTarget(Predicate<BlockState> target) {
        return new RuleTest() {
            @Override
            public boolean test(BlockState state, RandomSource random) {
                return target.test(state);
            }

            @Override
            protected RuleTestType<?> getType() {
                return RuleTestType.ALWAYS_TRUE_TEST;   // only read when a feature is written out, which 1.13 had no format for
            }
        };
    }

    /** {@code new MinableConfig(target, state, size)}. */
    public static OreConfiguration ore(Predicate<BlockState> target, BlockState state, int size) {
        return new OreConfiguration(oreTarget(target), state, size);
    }

    private static volatile LootContextParamSet anyParams;

    /** {@code lootContextBuilder.build()}: 1.13 checked no parameter set. */
    public static LootContext buildLoot(LegacyLootContextBuilder1192 builder) {
        LootContextParamSet set = anyParams;
        if (set == null) {
            LootContextParamSet.Builder all = LootContextParamSet.builder();
            for (LootContextParam<?> p : LootContextParamSets.ALL_PARAMS.getAllowed()) all.optional(p);
            anyParams = set = all.build();
        }
        return builder.create(set);
    }
}
