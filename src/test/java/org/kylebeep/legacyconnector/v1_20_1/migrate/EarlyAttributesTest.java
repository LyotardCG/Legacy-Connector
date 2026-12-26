package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** NeoForge's own attributes read before they are registered. */
class EarlyAttributesTest {
    @BeforeAll
    static void bootstrap() {
        GameForTests.boot();
    }

    @Test
    void theEarlyObjectIsTheOneRegisteredLater() throws Exception {
        Assumptions.assumeFalse(NeoForgeMod.SWIM_SPEED.isBound(), "another test gave it a value");
        Attribute early = EarlyAttributes.swimSpeed();
        assertEquals("neoforge.swim_speed", early.getDescriptionId());
        assertSame(early, EarlyAttributes.swimSpeed());
        var register = NeoForgeMod.class.getDeclaredField("ATTRIBUTES");
        register.setAccessible(true);
        var entries = DeferredRegister.class.getDeclaredField("entries");
        entries.setAccessible(true);
        assertSame(early, ((Supplier<?>) ((Map<?, ?>) entries.get(register.get(null))).get(NeoForgeMod.SWIM_SPEED)).get(), "what NeoForge registers");
        Holder<Attribute> holder = HolderCompat.holder(early);
        assertEquals(NeoForgeMod.SWIM_SPEED, holder);
        assertEquals(NeoForgeMod.SWIM_SPEED.hashCode(), holder.hashCode());
    }

    @Test
    void aRegisteredAttributeKeepsItsOwnHolder() {
        assertSame(Holder.Kind.REFERENCE, HolderCompat.holder(Attributes.ARMOR.value()).kind());
        assertEquals(Attributes.ARMOR, HolderCompat.holder(Attributes.ARMOR.value()));
    }
}
