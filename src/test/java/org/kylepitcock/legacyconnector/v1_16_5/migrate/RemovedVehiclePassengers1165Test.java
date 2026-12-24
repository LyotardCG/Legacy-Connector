package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.common.collect.ImmutableList;
import java.lang.reflect.Field;
import java.util.List;
import java.util.Set;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Marker;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * 1.16 left a removed entity's passengers on it until the next tick; 1.21.1 dismounts them in the removal. A 1.16 {@code remove()} records them, and 1.16
 * reads of {@code getPassengers()} / {@code getIndirectPassengers()} on the removed vehicle answer them (Quark's stoneling removes itself, then its riders).
 */
class RemovedVehiclePassengers1165Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), java.util.Map.of());
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    private static Field field(String name) throws ReflectiveOperationException {
        Field f = Entity.class.getDeclaredField(name);
        f.setAccessible(true);
        return f;
    }

    /**
     * A marker without a level (allocated without its constructor, which needs NeoForge's registries; only the passenger and removal fields are used)
     * whose removal does what 1.21.1's does to its riders (dismounts them) without the level's events.
     */
    private static final class Rider extends Marker {
        private static int ids;

        private Rider() {
            super(EntityType.MARKER, null);
        }

        static Rider create() {
            try {
                Field u = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
                u.setAccessible(true);
                Rider r = (Rider) ((sun.misc.Unsafe) u.get(null)).allocateInstance(Rider.class);
                field("passengers").set(r, ImmutableList.of());
                field("id").setInt(r, ++ids); // Entity.equals compares ids
                return r;
            } catch (ReflectiveOperationException e) {
                throw new AssertionError(e);
            }
        }

        @Override
        public void remove(Entity.RemovalReason reason) {
            try {
                field("removalReason").set(this, reason);
                for (Entity p : getPassengers()) field("vehicle").set(p, null);
                field("passengers").set(this, ImmutableList.of());
            } catch (ReflectiveOperationException e) {
                throw new AssertionError(e);
            }
        }
    }

    private static void mount(Entity passenger, Entity vehicle) throws ReflectiveOperationException {
        field("vehicle").set(passenger, vehicle);
        field("passengers").set(vehicle, ImmutableList.<Entity>builder().addAll(vehicle.getPassengers()).add(passenger).build());
    }

    @Test
    void aRemovedVehicleStillAnswersItsRidersToOneSixteenReads() throws Exception {
        Rider stoneling = Rider.create(), chicken = Rider.create(), baby = Rider.create();
        mount(chicken, stoneling);
        mount(baby, chicken);
        assertEquals(Set.of(chicken, baby), Set.copyOf(Entities1165.indirectPassengers(stoneling)));

        Entities1165.discard(stoneling); // 1.16 remove()
        assertTrue(stoneling.isRemoved());
        assertTrue(stoneling.getPassengers().isEmpty(), "1.21.1 dismounted them");
        assertEquals(List.of(chicken), Entities1165.passengers(stoneling));
        assertEquals(Set.of(chicken, baby), Set.copyOf(Entities1165.indirectPassengers(stoneling)));
        // the riders themselves are live: their reads answer the game's state
        assertEquals(List.of(baby), Entities1165.passengers(chicken));
    }

    @Test
    void aLiveVehicleAnswersItsCurrentRiders() throws Exception {
        Rider horse = Rider.create(), rider = Rider.create();
        assertTrue(Entities1165.passengers(horse).isEmpty());
        mount(rider, horse);
        assertEquals(List.of(rider), Entities1165.passengers(horse));
        Entities1165.discard(Rider.create()); // nothing recorded for a vehicle without riders
        assertTrue(Entities1165.passengers(Rider.create()).isEmpty());
    }
}
