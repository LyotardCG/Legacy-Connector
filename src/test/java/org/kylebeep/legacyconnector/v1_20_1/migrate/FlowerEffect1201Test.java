package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.component.SuspiciousStewEffects;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** A 1.20.1 flower's stew effect given as a supplier: the block is made before the mod's effects, so the supplier answers null at that moment. */
class FlowerEffect1201Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @Test
    void anEffectMadeAfterTheFlowerIsInItsStew() {
        AtomicReference<MobEffect> effect = new AtomicReference<>();
        Holder<MobEffect> holder = EntityCompat.effectHolder(effect::get);
        SuspiciousStewEffects stew = new SuspiciousStewEffects(List.of(new SuspiciousStewEffects.Entry(holder, 80)));
        effect.set(MobEffects.GLOWING.value());
        assertSame(MobEffects.GLOWING.value(), stew.effects().get(0).createEffectInstance().getEffect().value());
        JsonElement saved = SuspiciousStewEffects.CODEC.encodeStart(JsonOps.INSTANCE, stew).getOrThrow();
        assertEquals("minecraft:glowing", saved.getAsJsonArray().get(0).getAsJsonObject().get("id").getAsString());
    }

    @Test
    void anEffectThatIsThereIsItsRegisteredHolder() {
        assertSame(MobEffects.GLOWING, EntityCompat.effectHolder(() -> MobEffects.GLOWING.value()));
    }
}
