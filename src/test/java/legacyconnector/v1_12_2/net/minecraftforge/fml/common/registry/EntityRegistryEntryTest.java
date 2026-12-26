package legacyconnector.v1_12_2.net.minecraftforge.fml.common.registry;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.entity.EntityLiving;
import legacyconnector.v1_12_2.net.minecraft.entity.monster.EntityWitch;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** #337: EntityLiving has no entry of its own, whatever mobs of today are registered under it. */
class EntityRegistryEntryTest {
    @BeforeAll
    static void game() {
        GameForTests.boot();
    }

    private static EntityEntry entry(Class<? extends Entity> type, String id) {
        EntityEntry entry = new EntityEntry(type, id);
        entry.setRegistryName(new ResourceLocation(id));
        return entry;
    }

    @Test
    void aMobWithABorrowedClassDoesNotAnswerForIt() {
        var allay = entry(EntityLiving.class, "minecraft:allay");
        allay.mcc$setConcreteVanillaClass(false);
        var witch = entry(EntityWitch.class, "minecraft:witch");
        witch.mcc$setConcreteVanillaClass(true);
        assertNull(EntityRegistry.mcc$entry(EntityLiving.class, List.of(allay, witch)));
        assertSame(witch, EntityRegistry.mcc$entry(EntityWitch.class, List.of(allay, witch)));
        var own = entry(EntityLiving.class, "example:mob");
        assertSame(own, EntityRegistry.mcc$entry(EntityLiving.class, List.of(allay, own)), "a mod may register the class itself");
    }
}
