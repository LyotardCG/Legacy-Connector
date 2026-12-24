package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.MigrateContext;

/**
 * Block entities of Forge 1.16.5 mods (forward stage A1, docs/wiki/Legacy-1.16.5.md).
 *
 * <p>Until 1.16 a block entity was made without a place: {@code new MyTile()} called {@code super(TYPE)}, the world set its level and position afterwards
 * ({@code setLevelAndPosition}) and {@code getBlockState()} read the block from the level when first asked. Since 1.17 the constructor takes the position
 * and the block state ({@code BlockEntity(type, pos, state)}) and the type's factory receives both. The stage keeps the mods' constructors as they are and
 * hands the position and state over beside them:</p>
 * <ul>
 *   <li>every place that makes a block entity for a known position (the type's factory from {@link #builder}, the {@code newBlockEntity(pos, state)} that the
 *       stage gives a mod's block, {@link #create}) first {@link #next records} the position and state for this thread;</li>
 *   <li>the legacy {@code super(TYPE)} call (and {@code new ChestBlockEntity()} and the like) becomes the 1.17 constructor with {@link #pos} and
 *       {@link #state}, which take what was recorded; with nothing recorded (a block entity made for an item renderer, say) the origin and a state of one of
 *       the type's blocks stand in, as the block entity gets its real place when the world adds it;</li>
 *   <li>{@code load(BlockState, CompoundTag)} overrides are called from 1.21.1's {@code loadAdditional} with the block entity's own state
 *       ({@link #blockState}).</li>
 * </ul>
 * <p>Ticking: a 1.16 block entity ticked by implementing {@code ITickableTileEntity}; 1.17 asks the block for a ticker. The interface becomes
 * {@link TickableBlockEntity1165}, and a block that returns no ticker gets {@link #TICKER} for such a block entity (LevelChunk mixin).</p>
 */
public final class BlockEntity1165 {
    private BlockEntity1165() {}

    private record Place(BlockPos pos, BlockState state) {}

    private static final ThreadLocal<Place> NEXT = new ThreadLocal<>();

    /** Records the position and state of the block entity about to be made on this thread. */
    public static void next(BlockPos pos, BlockState state) {
        NEXT.set(new Place(pos == null ? BlockPos.ZERO : pos.immutable(), state));
    }

    /** Forgets the recorded place (a factory that made no block entity), and answers {@code made}. */
    public static BlockEntity done(BlockEntity made) {
        NEXT.remove();
        return made;
    }

    /** The position for the legacy constructor: the recorded one, else the origin. Asked before {@link #state}, which consumes the record. */
    public static BlockPos pos(Object typeOrClass) {
        Place p = NEXT.get();
        return p != null ? p.pos() : BlockPos.ZERO;
    }

    /** {@link #pos(Object)} as {@code =args} rows call it: with the constructor's type argument as typed (forward/1.16.5 mc-calls). */
    public static BlockPos pos(net.minecraft.world.level.block.entity.BlockEntityType<?> type) {
        return pos((Object) type);
    }

    /**
     * The block state for the legacy constructor: the recorded one when the type accepts it, else the default state of one of the type's blocks (1.21.1's
     * constructor refuses a state the type does not list), else air. {@code typeOrClass} is the constructor's type argument, or the vanilla block entity
     * class being made when the constructor has none ({@code new ChestBlockEntity()}: its type is found among {@code BlockEntityType}'s constants).
     * Consumes the record.
     */
    public static BlockState state(Object typeOrClass) {
        Place p = NEXT.get();
        NEXT.remove();
        BlockEntityType<?> type = typeOrClass instanceof BlockEntityType<?> t ? t : typeOrClass instanceof Class<?> c ? typeOf(c) : null;
        if (p != null && p.state() != null && (type == null || type.isValid(p.state()))) return p.state();
        if (type != null) {
            for (Block b : type.getValidBlocks()) return b.defaultBlockState();
        }
        return p != null && p.state() != null ? p.state() : Blocks.AIR.defaultBlockState();
    }

    private static final java.util.Map<Class<?>, BlockEntityType<?>> VANILLA_TYPES = new java.util.concurrent.ConcurrentHashMap<>();

    /** The vanilla type whose constant in {@code BlockEntityType} is declared for exactly this block entity class ({@code BlockEntityType<ChestBlockEntity> CHEST}). */
    static BlockEntityType<?> typeOf(Class<?> beClass) {
        BlockEntityType<?> known = VANILLA_TYPES.get(beClass);
        if (known != null) return known;
        for (java.lang.reflect.Field f : BlockEntityType.class.getFields()) {
            if (!java.lang.reflect.Modifier.isStatic(f.getModifiers()) || f.getType() != BlockEntityType.class) continue;
            if (f.getGenericType() instanceof java.lang.reflect.ParameterizedType pt && pt.getActualTypeArguments()[0] == beClass) {
                try {
                    BlockEntityType<?> t = (BlockEntityType<?>) f.get(null);
                    VANILLA_TYPES.put(beClass, t);
                    return t;
                } catch (IllegalAccessException e) {
                    return null;
                }
            }
        }
        return null;
    }

    /** {@code BlockEntityType.Builder.of(Supplier, Block...)}: the supplier becomes a 1.17 factory that records the place before it runs. */
    public static <T extends BlockEntity> BlockEntityType.Builder<T> builder(Supplier<? extends T> supplier, Block... blocks) {
        return BlockEntityType.Builder.of((pos, state) -> {
            next(pos, state);
            try {
                return supplier.get();
            } finally {
                NEXT.remove();
            }
        }, blocks);
    }

    /** {@code new BlockEntityType(supplier, blocks, dataType)}: the supplier as a 1.17 factory, as {@link #builder} makes it. */
    public static <T extends BlockEntity> BlockEntityType.BlockEntitySupplier<T> factory(Supplier<? extends T> supplier) {
        return (pos, state) -> {
            next(pos, state);
            try {
                return supplier.get();
            } finally {
                NEXT.remove();
            }
        };
    }

    /**
     * {@code type.create()}: inside the {@code newBlockEntity(pos, state)} the stage gives a block whose {@code createTileEntity} calls {@code type.create()}
     * (the usual Forge 1.16 way), the recorded place; otherwise (an item renderer's block entity, say) the origin and a state of the type's first block, as
     * the world sets the real place when it adds the block entity.
     * <p>The place matters: 1.21.1's {@code LevelChunk.setBlockEntity} binds a block entity to the level at {@code getBlockPos()}, and refuses one whose
     * position holds no block entity block. A tile made at the origin was handed to the mod unbound ({@code getLevel()} null), where 1.16's
     * {@code World.getBlockEntity} from a block's {@code onPlace} gave a tile with its level and position set (Forge 36 {@code Chunk.getBlockEntity(pos,
     * IMMEDIATE)} -> {@code World.setBlockEntity} -> {@code setLevelAndPosition}, {@code clearRemoved}; {@code onLoad} through the fresh block entity list).</p>
     */
    public static BlockEntity create(BlockEntityType<?> type) {
        BlockPos pos = pos((Object) type);
        BlockState state = state((Object) type);
        return type.create(pos, state);
    }

    /** Bridge argument of {@code load(BlockState, CompoundTag)}: the block entity's own state. */
    public static BlockState blockState(Object blockEntity) {
        return ((BlockEntity) blockEntity).getBlockState();
    }

    /**
     * {@code BlockEntity.setLevelAndPosition(level, pos)} called by a mod (its own {@code super.setLevelAndPosition} included): the position (fixed at
     * construction since 1.17; opened by the layer's access transformer), then the level through 1.21.1's {@code setLevel}. A call from outside the mod's
     * override thus reaches the override ({@link #legacySetLevel}); the override's own super call, made inside it, sets the level.
     */
    public static void setLevelAndPosition(BlockEntity be, Level level, BlockPos pos) {
        if (pos != null && !pos.equals(be.getBlockPos())) be.worldPosition = pos.immutable();
        be.setLevel(level);
    }

    /** Per block entity class: its {@code setLevelAndPosition(Level, BlockPos)} override (a 1.16 mod's), or null. */
    private static final ClassValue<java.lang.invoke.MethodHandle> LEGACY_SET_LEVEL = new ClassValue<>() {
        @Override
        protected java.lang.invoke.MethodHandle computeValue(Class<?> type) {
            for (Class<?> c = type; c != null && c != Object.class && !c.getName().startsWith("net.minecraft."); c = c.getSuperclass()) {
                java.lang.reflect.Method m;
                try {
                    m = c.getDeclaredMethod("setLevelAndPosition", Level.class, BlockPos.class);
                } catch (NoSuchMethodException | LinkageError e) {
                    continue;
                }
                if (java.lang.reflect.Modifier.isStatic(m.getModifiers())) continue;
                try {
                    m.setAccessible(true);
                    return java.lang.invoke.MethodHandles.lookup().unreflect(m);
                } catch (RuntimeException | IllegalAccessException e) {
                    return null;
                }
            }
            return null;
        }
    };

    /** The block entities whose {@code setLevelAndPosition} override runs on this thread (its super call then sets the level itself). */
    private static final ThreadLocal<java.util.Set<Object>> IN_LEGACY_SET_LEVEL =
            ThreadLocal.withInitial(() -> java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>()));

    /**
     * 1.21.1's {@code BlockEntity.setLevel(level)} (a chunk binding a block entity it loads or a structure places, the level adding one): until 1.17
     * the world called {@code setLevelAndPosition(level, pos)}, which Forge 1.16 mods override to join the level's state (Immersive Engineering's
     * connectors find their wire network there). True when the block entity's class has such an override and it ran (with the block entity's own
     * position); false inside that override (its {@code super.setLevelAndPosition}), so vanilla sets the level, and for every other block entity.
     */
    public static boolean legacySetLevel(Object be, Level level, BlockPos pos) {
        java.lang.invoke.MethodHandle override = LEGACY_SET_LEVEL.get(be.getClass());
        if (override == null) return false;
        java.util.Set<Object> running = IN_LEGACY_SET_LEVEL.get();
        if (!running.add(be)) return false;
        try {
            override.invoke(be, level, pos);
        } catch (RuntimeException | Error e) {
            throw e;
        } catch (Throwable t) {
            throw new RuntimeException(t);
        } finally {
            running.remove(be);
        }
        return true;
    }

    /** The registry access a 1.21.1 load needs ({@code super.load(state, tag)} became {@code super.loadAdditional(tag, provider)}). */
    public static HolderLookup.Provider provider(BlockEntity be) {
        Level level = be.getLevel();
        return level != null ? level.registryAccess() : MigrateContext.provider();
    }

    /** {@code be.load(state, tag)} called from outside: 1.21.1's public load (the state is the block entity's own since 1.17). */
    public static void load(BlockEntity be, BlockState state, CompoundTag tag) {
        be.loadWithComponents(tag, provider(be));
    }

    /** The ticker of a legacy ticking block entity whose block supplies none. */
    public static final BlockEntityTicker<BlockEntity> TICKER = (level, pos, state, be) -> {
        if (be instanceof TickableBlockEntity1165 t) t.tick();
    };

    /** The ticker the block gives, or {@link #TICKER} for a legacy ticking block entity when the block gives none. */
    @SuppressWarnings("unchecked")
    public static <T extends BlockEntity> BlockEntityTicker<T> tickerFor(BlockEntityTicker<T> fromBlock, BlockEntity be) {
        if (!(be instanceof TickableBlockEntity1165)) return fromBlock;
        // a 1.16 furnace, hive or chest subclass that overrides tick() (and may call super.tick()) is ticked through it, as 1.16 did, not by the game's
        // ticker (a chest's lid: a mod chest counting its own viewers opened its lid in its tick, the game's lid controller never hears of them)
        if (fromBlock != null && !(be instanceof net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity)
                && !(be instanceof net.minecraft.world.level.block.entity.BeehiveBlockEntity)
                && !(be instanceof net.minecraft.world.level.block.entity.ChestBlockEntity)) return fromBlock;
        return (BlockEntityTicker<T>) TICKER;
    }

    /** {@code be.handleUpdateTag(state, tag)}: 1.21.1 reads it with the registries (the state is the block entity's own since 1.17). */
    public static void handleUpdateTag(BlockEntity be, BlockState state, CompoundTag tag) {
        be.handleUpdateTag(tag, provider(be));
    }

    /** {@code BlockEntity.loadStatic(state, tag)}: the place comes from the tag since 1.17. */
    public static BlockEntity loadStatic(BlockState state, CompoundTag tag) {
        return BlockEntity.loadStatic(BlockEntity.getPosFromTag(tag), state, tag, MigrateContext.provider());
    }

    /** {@code be.getUpdatePacket()} called from outside: 1.21.1 types it as any packet; a 1.16 caller expects the block entity data packet. */
    public static net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket updatePacket(BlockEntity be) {
        return be.getUpdatePacket() instanceof net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket p ? p : null;
    }

    /** {@code super.getUpdatePacket()} of a 1.16 block entity: 1.16's own answered none. */
    public static net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket noUpdatePacket(Object be) {
        return null;
    }
}
