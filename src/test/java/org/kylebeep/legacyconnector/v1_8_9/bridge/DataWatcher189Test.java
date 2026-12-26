package org.kylebeep.legacyconnector.v1_8_9.bridge;

import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.lang.ref.WeakReference;
import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import org.junit.jupiter.api.Test;

/** {@code entity.dataWatcher}: one for each entity object, and gone with it. */
class DataWatcher189Test {
    private static final class Thing extends Entity {
        Thing() {
            super((World) null);
        }

        @Override
        public void entityInit() {}

        @Override
        public void readEntityFromNBT(NBTTagCompound tag) {}

        @Override
        public void writeEntityToNBT(NBTTagCompound tag) {}
    }

    @Test
    void eachEntityHasItsOwn() {
        Thing server = new Thing(), client = new Thing();
        assertSame(Redirects189.dataWatcher(server), Redirects189.dataWatcher(server));
        assertNotSame(Redirects189.dataWatcher(server), Redirects189.dataWatcher(client));
    }

    @Test
    void theWatcherDoesNotKeepItsEntity() throws Exception {
        Thing thing = new Thing();
        Redirects189.dataWatcher(thing);
        WeakReference<Thing> left = new WeakReference<>(thing);
        thing = null;
        for (int i = 0; i < 50 && left.get() != null; i++) {
            System.gc();
            Thread.sleep(20);
        }
        assertNull(left.get());
    }
}
