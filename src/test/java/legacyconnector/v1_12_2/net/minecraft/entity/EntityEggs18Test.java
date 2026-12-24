package legacyconnector.v1_12_2.net.minecraft.entity;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Map;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import legacyconnector.v1_12_2.net.minecraftforge.fml.common.registry.EntityEntry;
import legacyconnector.v1_12_2.net.minecraftforge.fml.common.registry.EntityRegistry;
import legacyconnector.v1_12_2.net.minecraftforge.fml.common.registry.ForgeRegistries;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.loading.FMLLoader;
import net.neoforged.fml.loading.LoadingModList;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** 1.8 mods key EntityList.entityEggs by the numeric global entity id (#711 McFood); 1.9/1.10 by the string name. */
class EntityEggs18Test {
    @BeforeAll
    static void bootstrap() throws ReflectiveOperationException {
        var dist = FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, Dist.CLIENT);
        LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    /** A mod entity class nobody registers in this test. */
    abstract static class Ronald18 extends Entity {
        Ronald18() {
            super((legacyconnector.v1_12_2.net.minecraft.world.World) null);
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static Map<Object, Object> raw() {
        return (Map) EntityList.ENTITY_EGGS;
    }

    private static String activeMod() {
        return legacyconnector.v1_12_2.net.minecraftforge.registries.IForgeRegistryEntry.Impl.mcc$activeModId();
    }

    @Test
    void anEggPutByTheGlobalIdOfAnUnregisteredClassWaitsAndNeverShowsAnIntegerKey() {
        int id = EntityRegistry.findGlobalUniqueEntityId();
        assertTrue(id > 200);
        EntityRegistry.registerGlobalEntityID(Ronald18.class, "Ronald", id);
        var egg = new EntityList.EntityEggInfo(id, 0xFF00CC, 0xFFFFFF);
        assertEquals(new ResourceLocation(activeMod(), "ronald"), egg.spawnedID, "the name the mod gave, until the class is registered");
        assertDoesNotThrow(() -> raw().put(id, egg), "1.8: entityEggs.put(Integer.valueOf(id), egg) threw ClassCastException");
        assertSame(egg, raw().get(id));
        assertTrue(raw().containsKey(id));
        for (Object k : EntityList.ENTITY_EGGS.keySet()) assertInstanceOf(ResourceLocation.class, k);
        for (var e : EntityList.ENTITY_EGGS.entrySet()) assertInstanceOf(ResourceLocation.class, e.getKey());
        assertSame(egg, raw().remove(id));
        assertFalse(raw().containsKey(id));
    }

    @Test
    void anEggForAnIdNobodyNamedIsKeptUnderTheId() {
        assertDoesNotThrow(() -> raw().put(9999, new EntityList.EntityEggInfo(9999, 1, 2)));
        assertNotNull(raw().get(9999));
        raw().remove(9999);
    }

    @Test
    void anEggOfARegisteredClassGoesUnderItsRegistryName() {
        EntityEntry pig = null;
        for (EntityEntry e : ForgeRegistries.ENTITIES.getValues()) {
            if (e.getEntityClass() != null && e.getRegistryName() != null && "pig".equals(e.getRegistryName().getPath())) pig = e;
        }
        Assumptions.assumeTrue(pig != null, "no vanilla pig entry in this test environment");
        int id = EntityRegistry.findGlobalUniqueEntityId();
        EntityRegistry.registerGlobalEntityID(pig.getEntityClass(), "Pig", id);
        var egg = new EntityList.EntityEggInfo(id, 1, 2);
        raw().put(id, egg);
        var stored = EntityList.ENTITY_EGGS.get(pig.getRegistryName());
        assertNotNull(stored, "read by the ResourceLocation");
        assertEquals(pig.getRegistryName(), stored.spawnedID);
        EntityList.ENTITY_EGGS.remove(pig.getRegistryName());
    }

    @Test
    void stringKeysOfOneNineAndOneTenAreRegistryNames() {
        var egg = new EntityList.EntityEggInfo(new ResourceLocation("lceggs", "walker"), 1, 2);
        raw().put("lceggs.Walker", egg);
        assertSame(egg, EntityList.ENTITY_EGGS.get(new ResourceLocation("lceggs", "walker")));
        assertSame(egg, raw().get("lceggs:walker"));
        EntityList.ENTITY_EGGS.remove(new ResourceLocation("lceggs", "walker"));
    }
}
