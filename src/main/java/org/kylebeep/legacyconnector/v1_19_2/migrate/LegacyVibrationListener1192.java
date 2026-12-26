package org.kylebeep.legacyconnector.v1_19_2.migrate;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.GameEventTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.gameevent.GameEventListener;
import net.minecraft.world.level.gameevent.PositionSource;
import net.minecraft.world.level.gameevent.vibrations.VibrationInfo;
import net.minecraft.world.level.gameevent.vibrations.VibrationSystem;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * 1.19.2's {@code VibrationListener} (gone since 1.19.4, whose blocks and entities implement {@code VibrationSystem} instead): a listener an entity or
 * block of a 1.19.2 mod builds itself ({@code new VibrationListener(source, range, config, null, 0, 0)}, wrapped in a {@code DynamicGameEventListener}),
 * ticked by the owner ({@code tick(level)}) and saved through {@code codec(config)}. It runs on 1.21.1's vibration system: the selection of the nearest
 * vibration, its travel time, occlusion, the particle and the delivery are 1.21.1's ({@link VibrationSystem.Listener} and
 * {@link VibrationSystem.Ticker}); the mod's {@link Config} answers which vibrations count and receives them, as in 1.19.2.
 *
 * <p>1.19.2's {@code handleGameEvent(ServerLevel, GameEvent.Message)} stays a method of this class (the message is {@link GameEventMessage1192}), so a
 * 1.19.2 hook into it still sees every vibration that reaches a listener of a 1.19.2 mod.
 */
public class LegacyVibrationListener1192 implements GameEventListener, VibrationSystem {

    /** 1.19.2's {@code VibrationListener.VibrationListenerConfig}: implemented by the mod's entity or block entity. */
    public interface Config {
        default TagKey<GameEvent> getListenableEvents() {
            return GameEventTags.VIBRATIONS;
        }

        default boolean canTriggerAvoidVibration() {
            return false;
        }

        /** 1.19.2's rule (1.21.1's {@code VibrationSystem.User.isValidVibration} is the same): spectators, sneaking and dampening blocks and wool. */
        default boolean isValidVibration(GameEvent event, GameEvent.Context context) {
            if (!holder(event).is(getListenableEvents())) return false;
            Entity entity = context.sourceEntity();
            if (entity != null) {
                if (entity.isSpectator()) return false;
                if (entity.isSteppingCarefully() && holder(event).is(GameEventTags.IGNORE_VIBRATIONS_SNEAKING)) {
                    if (canTriggerAvoidVibration() && entity instanceof ServerPlayer player) CriteriaTriggers.AVOID_VIBRATION.trigger(player);
                    return false;
                }
                if (entity.dampensVibrations()) return false;
            }
            return context.affectedState() == null || !context.affectedState().is(BlockTags.DAMPENS_VIBRATIONS);
        }

        boolean shouldListen(ServerLevel level, GameEventListener listener, BlockPos pos, GameEvent event, GameEvent.Context context);

        void onSignalReceive(ServerLevel level, GameEventListener listener, BlockPos pos, GameEvent event, @Nullable Entity entity,
                @Nullable Entity projectileOwner, float distance);

        default void onSignalSchedule() {
        }
    }

    /** 1.19.2's {@code VibrationListener.ReceivingEvent}: the vibration on its way (1.21.1's {@link VibrationInfo}). */
    public record ReceivingEvent(GameEvent gameEvent, float distance, Vec3 pos, @Nullable UUID uuid, @Nullable UUID projectileOwnerUuid,
            @Nullable Entity entity) {
        public ReceivingEvent(GameEvent gameEvent, float distance, Vec3 pos, @Nullable UUID uuid, @Nullable UUID projectileOwnerUuid) {
            this(gameEvent, distance, pos, uuid, projectileOwnerUuid, null);
        }

        public ReceivingEvent(GameEvent gameEvent, float distance, Vec3 pos, @Nullable Entity entity) {
            this(gameEvent, distance, pos, entity == null ? null : entity.getUUID(), owner(entity), entity);
        }

        private static UUID owner(@Nullable Entity entity) {
            return entity instanceof Projectile p && p.getOwner() != null ? p.getOwner().getUUID() : null;
        }

        public Optional<Entity> getEntity(ServerLevel level) {
            return info().getEntity(level);
        }

        public Optional<Entity> getProjectileOwner(ServerLevel level) {
            return info().getProjectileOwner(level);
        }

        VibrationInfo info() {
            return new VibrationInfo(holder(gameEvent), distance, pos, uuid, projectileOwnerUuid, entity);
        }

        static ReceivingEvent of(VibrationInfo info) {
            return new ReceivingEvent(info.gameEvent().value(), info.distance(), info.pos(), info.uuid(), info.projectileOwnerUuid(), info.entity());
        }
    }

    private final PositionSource listenerSource;
    private final int listenerRange;
    private final Config config;
    private final Data data;
    private final User user = new ConfigUser();
    private final VibrationSystem.Listener delegate;

    public LegacyVibrationListener1192(PositionSource listenerSource, int listenerRange, Config config, @Nullable ReceivingEvent receivingEvent,
            float receivingDistance, int travelTimeInTicks) {
        this(listenerSource, listenerRange, config, new Data());
        if (receivingEvent != null) {
            data.setCurrentVibration(receivingEvent.info());
            data.setTravelTimeInTicks(travelTimeInTicks);
        }
    }

    private LegacyVibrationListener1192(PositionSource listenerSource, int listenerRange, Config config, Data data) {
        this.listenerSource = listenerSource;
        this.listenerRange = listenerRange;
        this.config = config;
        this.data = data;
        this.delegate = new VibrationSystem.Listener(this);
    }

    /** 1.19.2's {@code VibrationListener.codec(config)}: the source and range as 1.19.2 saved them, the vibration on its way as 1.21.1 saves it. */
    public static Codec<LegacyVibrationListener1192> codec(Config config) {
        return RecordCodecBuilder.create(i -> i.group(
                PositionSource.CODEC.fieldOf("source").forGetter(l -> l.listenerSource),
                Codec.intRange(1, Integer.MAX_VALUE).fieldOf("range").forGetter(l -> l.listenerRange),
                withBuiltIns(Data.CODEC).optionalFieldOf("vibration_data").forGetter(l -> Optional.of(l.data)))
                .apply(i, (source, range, saved) -> new LegacyVibrationListener1192(source, range, config, saved.orElseGet(Data::new))));
    }

    /**
     * 1.21.1's vibration data names its game event through the registry, which needs registry ops; a 1.19.2 mod saves its listener with plain
     * {@code NbtOps} (its codec did not need them). Game events are a built-in registry, so plain ops get the built-in registries.
     */
    private static <T> Codec<T> withBuiltIns(Codec<T> codec) {
        return new Codec<>() {
            @Override
            public <O> com.mojang.serialization.DataResult<com.mojang.datafixers.util.Pair<T, O>> decode(com.mojang.serialization.DynamicOps<O> ops, O input) {
                return codec.decode(registryOps(ops), input);
            }

            @Override
            public <O> com.mojang.serialization.DataResult<O> encode(T input, com.mojang.serialization.DynamicOps<O> ops, O prefix) {
                return codec.encode(input, registryOps(ops), prefix);
            }
        };
    }

    private static <O> com.mojang.serialization.DynamicOps<O> registryOps(com.mojang.serialization.DynamicOps<O> ops) {
        if (ops instanceof net.minecraft.resources.RegistryOps<O>) return ops;
        return net.minecraft.resources.RegistryOps.create(ops, net.minecraft.core.RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY));
    }

    /** 1.19.2: the owner ticks its listener; the vibration on its way arrives here. */
    public void tick(Level level) {
        VibrationSystem.Ticker.tick(level, data, user);
    }

    @Override
    public PositionSource getListenerSource() {
        return listenerSource;
    }

    @Override
    public int getListenerRadius() {
        return listenerRange;
    }

    /** The 1.19.2 message being handled, for {@link #dispatch}: 1.18.2's parameters do not hold all of it. */
    private GameEventMessage1192 pending;

    /**
     * 1.18.2's entry point ({@code handleGameEvent(level, event, entity, position)}): its hooks see every event that reaches the listener, and may refuse it.
     * Declared before the other two on purpose: a 1.18.2 mixin names the method without a descriptor, and Mixin takes the first method of that name (1.19.2's
     * hooks move to {@code VibrationSystem.Listener}, mixin-targets.tsv).
     */
    public boolean handleGameEvent(Level level, GameEvent event, @Nullable Entity entity, BlockPos pos) {
        return dispatch(level, event, entity, pos, pending);
    }

    /** The listener's own work, after the hooks; {@code message} is null when a 1.18.2 mod called {@code handleGameEvent} itself. */
    protected boolean dispatch(Level level, GameEvent event, @Nullable Entity entity, BlockPos pos, @Nullable GameEventMessage1192 message) {
        if (!(level instanceof ServerLevel server)) return false;
        if (message != null) return delegate.handleGameEvent(server, holder(message.gameEvent()), message.context(), message.source());
        return delegate.handleGameEvent(server, holder(event), GameEvent.Context.of(entity), Vec3.atCenterOf(pos));
    }

    /** 1.19.2's entry point. */
    public boolean handleGameEvent(ServerLevel level, GameEventMessage1192 message) {
        GameEventMessage1192 before = pending;
        pending = message;
        try {
            return handleGameEvent((Level) level, message.gameEvent(), message.context().sourceEntity(), BlockPos.containing(message.source()));
        } finally {
            pending = before; // (a hook that refuses the event leaves before dispatch)
        }
    }

    @Override
    public boolean handleGameEvent(ServerLevel level, Holder<GameEvent> event, GameEvent.Context context, Vec3 pos) {
        return handleGameEvent(level, GameEventMessage1192.of(this, level, event, context, pos));
    }

    @Override
    public Data getVibrationData() {
        return data;
    }

    @Override
    public User getVibrationUser() {
        return user;
    }

    /** The vibration on its way, as 1.19.2's {@code receivingEvent} (null when none). */
    @Nullable
    public ReceivingEvent receivingEvent() {
        VibrationInfo info = data.getCurrentVibration();
        return info == null ? null : ReceivingEvent.of(info);
    }

    static Holder<GameEvent> holder(GameEvent event) {
        return BuiltInRegistries.GAME_EVENT.wrapAsHolder(event);
    }

    /** 1.21.1's user of the vibration system, answered by the mod's config the way 1.19.2's listener asked it. */
    private final class ConfigUser implements User {
        private VibrationInfo scheduled;

        @Override
        public int getListenerRadius() {
            return listenerRange;
        }

        @Override
        public PositionSource getPositionSource() {
            return listenerSource;
        }

        @Override
        public boolean canReceiveVibration(ServerLevel level, BlockPos pos, Holder<GameEvent> event, GameEvent.Context context) {
            return config.shouldListen(level, LegacyVibrationListener1192.this, pos, event.value(), context);
        }

        /** 1.21.1 reports a newly scheduled vibration here (after the occlusion check), where 1.19.2 called {@code onSignalSchedule}. */
        @Override
        public void onDataChanged() {
            VibrationInfo now = data.getCurrentVibration();
            if (now != null && now != scheduled) config.onSignalSchedule();
            scheduled = now;
        }

        @Override
        public void onReceiveVibration(ServerLevel level, BlockPos pos, Holder<GameEvent> event, @Nullable Entity entity, @Nullable Entity projectileOwner,
                float distance) {
            config.onSignalReceive(level, LegacyVibrationListener1192.this, pos, event.value(), entity, projectileOwner, distance);
        }

        @Override
        public TagKey<GameEvent> getListenableEvents() {
            return config.getListenableEvents();
        }

        @Override
        public boolean canTriggerAvoidVibration() {
            return config.canTriggerAvoidVibration();
        }

        @Override
        public boolean isValidVibration(Holder<GameEvent> event, GameEvent.Context context) {
            return config.isValidVibration(event.value(), context);
        }
    }
}
