package org.kylepitcock.legacyconnector.v1_19_2.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.server.Bootstrap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.gameevent.BlockPositionSource;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.gameevent.GameEventListener;
import net.minecraft.world.level.gameevent.vibrations.VibrationInfo;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * 1.19.2's VibrationListener on 1.21.1's vibration system: the mod's config is asked and told as in 1.19.2 (with the stand-in as the listener), the
 * vibration a 1.19.2 constructor passes is the one on its way, and the codec keeps the source, the range and that vibration. Delivery itself (selection,
 * travel, occlusion) is 1.21.1's code and needs a level.
 */
class LegacyVibrationListener1192Test {
    @BeforeAll
    static void bootstrap() {
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    private static final class Recording implements LegacyVibrationListener1192.Config {
        final List<String> calls = new ArrayList<>();
        boolean listen = true;

        @Override
        public boolean shouldListen(ServerLevel level, GameEventListener listener, BlockPos pos, GameEvent event, GameEvent.Context context) {
            calls.add("listen " + (listener instanceof LegacyVibrationListener1192) + " " + (event == GameEvent.STEP.value()));
            return listen;
        }

        @Override
        public void onSignalReceive(ServerLevel level, GameEventListener listener, BlockPos pos, GameEvent event, Entity entity, Entity owner, float distance) {
            calls.add("receive " + (listener instanceof LegacyVibrationListener1192) + " " + pos + " " + distance);
        }

        @Override
        public void onSignalSchedule() {
            calls.add("schedule");
        }
    }

    private static LegacyVibrationListener1192 listener(Recording config) {
        return new LegacyVibrationListener1192(new BlockPositionSource(new BlockPos(1, 2, 3)), 8, config, null, 0.0F, 0);
    }

    @Test
    void theConfigIsAskedAndToldWithTheListener() {
        Recording config = new Recording();
        var l = listener(config);
        var user = l.getVibrationUser();
        assertEquals(8, user.getListenerRadius());
        assertTrue(user.canReceiveVibration(null, BlockPos.ZERO, GameEvent.STEP, GameEvent.Context.of((Entity) null)));
        config.listen = false;
        assertTrue(!user.canReceiveVibration(null, BlockPos.ZERO, GameEvent.STEP, GameEvent.Context.of((Entity) null)));
        user.onReceiveVibration(null, new BlockPos(4, 5, 6), GameEvent.STEP, null, null, 3.0F);
        assertEquals(List.of("listen true true", "listen true true", "receive true BlockPos{x=4, y=5, z=6} 3.0"), config.calls);
    }

    @Test
    void scheduleIsReportedOncePerVibration() {
        Recording config = new Recording();
        var l = listener(config);
        var data = l.getVibrationData();
        data.setCurrentVibration(new VibrationInfo(GameEvent.STEP, 2.0F, Vec3.ZERO, null, null, null));
        l.getVibrationUser().onDataChanged();
        l.getVibrationUser().onDataChanged();   // the particle reload reports again: the same vibration
        data.setCurrentVibration(null);
        l.getVibrationUser().onDataChanged();   // received
        assertEquals(List.of("schedule"), config.calls);
    }

    @Test
    void aVibrationOnItsWayFromTheConstructorIsKept() {
        var event = new LegacyVibrationListener1192.ReceivingEvent(GameEvent.STEP.value(), 4.0F, new Vec3(1, 2, 3), null, null);
        var l = new LegacyVibrationListener1192(new BlockPositionSource(BlockPos.ZERO), 8, new Recording(), event, 4.0F, 7);
        assertEquals(7, l.getVibrationData().getTravelTimeInTicks());
        assertNotNull(l.receivingEvent());
        assertSame(GameEvent.STEP.value(), l.receivingEvent().gameEvent());
        assertNull(listener(new Recording()).receivingEvent());
    }

    @Test
    void theCodecKeepsSourceRangeAndTheVibration() {
        Recording config = new Recording();
        var event = new LegacyVibrationListener1192.ReceivingEvent(GameEvent.STEP.value(), 4.0F, new Vec3(1, 2, 3), null, null);
        var l = new LegacyVibrationListener1192(new BlockPositionSource(new BlockPos(1, 2, 3)), 12, config, event, 4.0F, 7);
        Tag saved = LegacyVibrationListener1192.codec(config).encodeStart(NbtOps.INSTANCE, l).getOrThrow();
        var back = LegacyVibrationListener1192.codec(config).parse(NbtOps.INSTANCE, saved).getOrThrow();
        assertEquals(12, back.getListenerRadius());
        assertEquals(new Vec3(1.5, 2.5, 3.5), back.getListenerSource().getPosition(null).orElseThrow());
        assertEquals(7, back.getVibrationData().getTravelTimeInTicks());
        assertSame(GameEvent.STEP.value(), back.receivingEvent().gameEvent());
    }
}
