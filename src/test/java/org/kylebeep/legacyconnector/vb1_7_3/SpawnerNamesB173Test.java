package org.kylebeep.legacyconnector.vb1_7_3;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.world.entity.EntityType;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** A spawner's Beta entity name, also of an entity the game renamed since. */
class SpawnerNamesB173Test {
    @BeforeAll static void bootstrap() throws Exception { FurnaceAndHoeB173Test.bootstrap(); }

    @Test void everyBetaMobNameIsAnEntityOfTheGame() {
        for (String name : new String[] {"Creeper", "Skeleton", "Spider", "Giant", "Zombie", "Slime", "Ghast", "PigZombie", "Pig", "Sheep", "Cow", "Chicken", "Squid", "Wolf", "Minecart"}) {
            var type = EntityType.byString(NativeEntityNamesB173.nativeId(name));
            assertTrue(type.isPresent(), name);
            assertEquals(name, NativeEntityNamesB173.name(EntityType.getKey(type.get()).toString()));
        }
        assertEquals(EntityType.ZOMBIFIED_PIGLIN, EntityType.byString(NativeEntityNamesB173.nativeId("PigZombie")).get());
        assertEquals("mymod:thing", NativeEntityNamesB173.nativeId("mymod:thing"));
        assertNull(NativeEntityNamesB173.name("minecraft:allay"));
    }

    @Test void anUnknownNameLeavesTheSpawnerAlone() {
        var view = new legacyconnector.vb1_7_3.net.minecraft.block.entity.MobSpawnerBlockEntity();
        assertEquals("Pig", view.getSpawnedEntityId());
        view.setSpawnedEntityId("PigZombie");
        assertEquals("PigZombie", view.getSpawnedEntityId());
    }
}
