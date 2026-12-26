package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.List;
import java.util.Map;
import net.minecraft.core.Holder;
import net.minecraft.world.level.gameevent.GameEvent;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** What a mod's {@code @WrapMethod} of the old parameters hands on reaches the 1.21.1 method with the new ones. */
class MethodWraps1201Test {
    private Object[] called;
    private final Operation<Object> method = args -> {
        called = args;
        return "answer";
    };

    @BeforeAll
    static void bootstrap() {
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    @Test
    void aGameEventGoesBackIntoItsHolder() {
        Holder<GameEvent> step = GameEvent.STEP;
        GameEvent old = MixinTargetCompat.gameEventOf(step);
        Operation<Object> op = MethodWraps1201.oldArguments(method, new Object[] {old, "here"}, new Object[] {step, "here"}, "~0,1", new Object[2]);
        assertEquals("answer", op.call(old, "here"));
        assertSame(step, called[0]);
        // another event and another place: the event's registered holder
        op.call(GameEvent.SPLASH.value(), "there");
        assertArrayEquals(new Object[] {GameEvent.SPLASH, "there"}, called);
    }

    @Test
    void aRebuiltValueGoesBackThroughTheRowsHelper() throws Exception {
        var back = MethodHandles.lookup().findStatic(MethodWraps1201Test.class, "red", MethodType.methodType(int.class, int.class, float.class));
        // old (red, dropped, green as it is), new (colour, count)
        Operation<Object> op = MethodWraps1201.oldArguments(method, new Object[] {1.0F, true, 3L}, new Object[] {0xFF1122, 3L}, "~0,-,1", new Object[] {back, null, null});
        op.call(1.0F, true, 3L);
        assertArrayEquals(new Object[] {0xFF1122, 3L}, called);
        op.call(0.0F, false, 4L);
        assertArrayEquals(new Object[] {0x001122, 4L}, called);
    }

    static int red(int colour, float red) {
        return colour & 0xFFFF | (int) (red * 255) << 16;
    }
}
