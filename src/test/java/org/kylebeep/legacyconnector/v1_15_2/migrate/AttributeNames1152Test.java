package org.kylebeep.legacyconnector.v1_15_2.migrate;

import static org.junit.jupiter.api.Assertions.*;

import net.minecraft.world.entity.ai.attributes.AttributeMap;
import net.minecraft.world.entity.ai.attributes.Attributes;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The attribute names of 1.15 and the registry entries they became. */
class AttributeNames1152Test {
    @BeforeAll
    static void bootstrap() {
        net.neoforged.fml.loading.LoadingModList.of(java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    @Test
    void gameAndForgeNames() {
        assertEquals(Attributes.MAX_HEALTH, AttributeNames1152.find("generic.maxHealth"));
        assertEquals(Attributes.KNOCKBACK_RESISTANCE, AttributeNames1152.find("generic.knockbackResistance"));
        assertEquals(Attributes.JUMP_STRENGTH, AttributeNames1152.find("horse.jumpStrength"));
        assertEquals(Attributes.SPAWN_REINFORCEMENTS_CHANCE, AttributeNames1152.find("zombie.spawnReinforcements"));
        assertEquals(Attributes.GRAVITY, AttributeNames1152.find("forge.entity_gravity"));
        assertEquals("neoforge:swim_speed", AttributeNames1152.id("forge.swimSpeed").toString());
        assertNull(AttributeNames1152.find("some.mod's own"));
        assertNull(AttributeNames1152.find(null));
    }

    @Test
    void aMapOfItsOwn() {
        AttributeMap map = AttributeNames1152.newMap();
        AttributeNames1152.getInstance(map, "generic.attackDamage").setBaseValue(1);
        assertEquals(1, map.getValue(Attributes.ATTACK_DAMAGE));
        assertEquals(20, map.getValue(Attributes.MAX_HEALTH));
        assertNull(AttributeNames1152.getInstance(map, "nothing"));
    }
}
