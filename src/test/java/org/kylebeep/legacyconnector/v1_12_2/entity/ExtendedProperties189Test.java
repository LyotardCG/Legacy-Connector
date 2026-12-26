package org.kylebeep.legacyconnector.v1_12_2.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import legacyconnector.v1_12_2.net.minecraftforge.common.IExtendedEntityProperties;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.loading.FMLLoader;
import net.neoforged.fml.loading.LoadingModList;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Forge 1.8.9's entity properties: found again by their id, and saved and loaded with the entity. */
class ExtendedProperties189Test {
    static final class Mana implements IExtendedEntityProperties {
        int value, air, loads;
        Entity owner;

        @Override
        public void saveNBTData(NBTTagCompound compound) {
            compound.setInteger("mana", value);
        }

        @Override
        public void loadNBTData(NBTTagCompound compound) {
            value = compound.getInteger("mana");
            air = compound.getInteger("Air");
            loads++;
        }

        @Override
        public void init(Entity entity, World world) {
            owner = entity;
        }
    }

    @BeforeAll
    static void bootstrap() throws ReflectiveOperationException {
        var dist = FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, Dist.CLIENT);
        LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    private static Entity entity() throws ReflectiveOperationException {
        var unsafeField = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
        unsafeField.setAccessible(true);
        var unsafe = (sun.misc.Unsafe) unsafeField.get(null);
        return new testmod1122.HookEntity((net.minecraft.world.entity.Entity) unsafe.allocateInstance(EntityHost1122.class));
    }

    @Test
    void propertiesAreFoundByTheirId() throws ReflectiveOperationException {
        Entity entity = entity();
        assertNull(entity.getExtendedProperties("mod:mana"));
        Mana a = new Mana(), b = new Mana();
        assertEquals("mod:mana", entity.registerExtendedProperties("mod:mana", a));
        assertEquals("mod:mana1", entity.registerExtendedProperties("mod:mana", b));
        assertEquals("", entity.registerExtendedProperties(null, b));
        assertSame(a, entity.getExtendedProperties("mod:mana"));
        assertTrue(entity.mcc$hasExtended());
        assertNull(a.owner, "Forge calls init after EntityConstructing, not on registration");
    }

    @Test
    void theyShareTheEntitysOwnTag() throws ReflectiveOperationException {
        Entity first = entity();
        Mana a = new Mana();
        a.value = 7;
        first.registerExtendedProperties("mod:mana", a);
        NBTTagCompound tag = new NBTTagCompound();
        tag.setInteger("Air", 300);
        first.mcc$saveExtended(tag);
        assertEquals(7, tag.getInteger("mana"));

        Entity second = entity();
        Mana b = new Mana();
        second.registerExtendedProperties("mod:mana", b);
        second.mcc$loadExtended(tag);
        assertEquals(7, b.value);
        assertEquals(300, b.air, "the entity's own keys are there");
    }

    /** Forge's EntityPlayer.clonePlayer: back from the End, the same objects belong to the new player. */
    @Test
    void theNextPlayerTakesThemOver() throws ReflectiveOperationException {
        Entity old = entity(), next = entity();
        Mana a = new Mana(), fresh = new Mana();
        old.registerExtendedProperties("mod:mana", a);
        next.registerExtendedProperties("mod:mana", fresh);
        next.mcc$takeOverExtended(old);
        assertSame(a, next.getExtendedProperties("mod:mana"));
        assertSame(next, a.owner);
    }

    @Test
    void aLoadAsksThemAlsoWhenNothingWasSaved() throws ReflectiveOperationException {
        Entity entity = entity();
        Mana a = new Mana();
        entity.registerExtendedProperties("mod:mana", a);
        entity.mcc$loadExtended(new NBTTagCompound());
        assertEquals(1, a.loads);
    }
}
