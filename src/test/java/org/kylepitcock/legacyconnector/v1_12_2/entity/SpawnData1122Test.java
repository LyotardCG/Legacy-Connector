package org.kylepitcock.legacyconnector.v1_12_2.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.util.List;
import java.util.Map;
import legacyconnector.v1_12_2.net.minecraft.entity.passive.EntityVillager;
import legacyconnector.v1_12_2.net.minecraftforge.fml.common.registry.IEntityAdditionalSpawnData;
import legacyconnector.v1_12_2.net.minecraftforge.fml.common.registry.IThrowableEntity;
import net.minecraft.SharedConstants;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.entity.EntityType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.loading.FMLLoader;
import net.neoforged.fml.loading.LoadingModList;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class SpawnData1122Test {
    @BeforeAll
    static void bootstrap() throws ReflectiveOperationException {
        var dist = FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, Dist.CLIENT);
        LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void initialMetadataArrivesBeforeTheModsAdditionalSpawnPayload() throws ReflectiveOperationException {
        var source = new SpawnVillager();
        source.setProfession(42);
        var target = new SpawnVillager();
        var host = host();
        var buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY));
        try {
            SpawnData1122.write(host, source, buf);
            assertSame(target, SpawnData1122.read(host, target, buf));
            assertEquals(42, target.professionAtRead);
            assertEquals(42, target.getProfession());
            assertEquals(12345, target.payload);
            assertEquals(0, buf.readableBytes());
        } finally {
            buf.release();
        }
    }

    @Test
    void anUnboundHostStillConsumesItsEntireSpawnRecord() throws ReflectiveOperationException {
        var host = host();
        var buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY));
        try {
            SpawnData1122.write(host, null, buf);
            assertNull(SpawnData1122.read(host, null, buf));
            assertEquals(0, buf.readableBytes());
        } finally {
            buf.release();
        }
    }

    @Test
    void aThrowableIsSentWithItsThrowerAndGetsSetThrowerBeforeItsSpawnPayload() throws ReflectiveOperationException {
        var thrower = new SpawnVillager();
        thrower.setEntityId(77);
        var source = new SpawnThrowable();
        source.thrower = thrower;
        assertEquals(77, SpawnData1122.throwerId(source));
        assertEquals(-2, SpawnData1122.throwerId(new SpawnThrowable()));
        assertEquals(-1, SpawnData1122.throwerId(new SpawnVillager()));

        var target = new SpawnThrowable();
        target.thrower = thrower;
        var host = host();
        var buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY));
        try {
            SpawnData1122.write(host, source, buf);
            assertSame(target, SpawnData1122.read(host, target, buf));
            // FML resolved the id in the client world and called setThrower with what it found (here no world: null), before readSpawnData
            assertTrue(target.setThrowerCalled);
            assertTrue(target.setThrowerBeforeRead);
            assertNull(target.thrower);
            assertEquals(12345, target.payload);
            assertEquals(0, buf.readableBytes());
        } finally {
            buf.release();
        }
    }

    private static final class SpawnThrowable extends EntityVillager implements IEntityAdditionalSpawnData, IThrowableEntity {
        legacyconnector.v1_12_2.net.minecraft.entity.Entity thrower;
        boolean setThrowerCalled;
        boolean setThrowerBeforeRead;
        int payload;

        SpawnThrowable() {
            super((net.minecraft.world.entity.LivingEntity) null);
            entityInit();
        }

        @Override
        public legacyconnector.v1_12_2.net.minecraft.entity.Entity getThrower() {
            return thrower;
        }

        @Override
        public void setThrower(legacyconnector.v1_12_2.net.minecraft.entity.Entity entity) {
            setThrowerCalled = true;
            thrower = entity;
        }

        @Override
        public void writeSpawnData(ByteBuf buf) {
            buf.writeInt(12345);
        }

        @Override
        public void readSpawnData(ByteBuf buf) {
            setThrowerBeforeRead = setThrowerCalled;
            payload = buf.readInt();
        }
    }

    private static EntityHost1122 host() throws ReflectiveOperationException {
        var unsafeField = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
        unsafeField.setAccessible(true);
        var host = (EntityHost1122) ((sun.misc.Unsafe) unsafeField.get(null)).allocateInstance(EntityHost1122.class);
        var type = net.minecraft.world.entity.Entity.class.getDeclaredField("type");
        type.setAccessible(true);
        type.set(host, EntityType.PIG);
        return host;
    }

    private static final class SpawnVillager extends EntityVillager implements IEntityAdditionalSpawnData {
        int professionAtRead;
        int payload;

        SpawnVillager() {
            super((net.minecraft.world.entity.LivingEntity) null);
            entityInit();
        }

        @Override
        public void writeSpawnData(ByteBuf buf) {
            buf.writeInt(12345);
        }

        @Override
        public void readSpawnData(ByteBuf buf) {
            professionAtRead = getProfession();
            payload = buf.readInt();
        }
    }
}
