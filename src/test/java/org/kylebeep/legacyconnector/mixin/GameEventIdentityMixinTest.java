package org.kylebeep.legacyconnector.mixin;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.gameevent.GameEvent;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Mixins do not run in a unit test: this holds the game class to what {@link GameEventIdentityMixin} replaces. */
class GameEventIdentityMixinTest {
    /** GameEvent's constants are registry entries. */
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        if (net.neoforged.fml.loading.LoadingModList.get() == null) {
            net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        }
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void theRecordStillComparesByItsRadiusAlone() throws Exception {
        assertTrue(GameEvent.class.isRecord());
        assertEquals(1, GameEvent.class.getRecordComponents().length, "an event with more than its radius may compare by value again");
        assertEquals(new GameEvent(16), new GameEvent(16));
        for (Method own : new Method[] {GameEventIdentityMixin.class.getDeclaredMethod("equals", Object.class), GameEventIdentityMixin.class.getDeclaredMethod("hashCode")}) {
            Method game = GameEvent.class.getDeclaredMethod(own.getName(), own.getParameterTypes());
            assertEquals(game.getReturnType(), own.getReturnType());
            assertEquals(game.getModifiers(), own.getModifiers());
        }
    }

    @Test
    void theMixinIsRegistered() throws Exception {
        try (var in = new InputStreamReader(getClass().getResourceAsStream("/legacyconnector.mixins.json"), StandardCharsets.UTF_8)) {
            assertTrue(JsonParser.parseReader(in).getAsJsonObject().getAsJsonArray("mixins").toString().contains("\"GameEventIdentityMixin\""));
        }
    }
}
