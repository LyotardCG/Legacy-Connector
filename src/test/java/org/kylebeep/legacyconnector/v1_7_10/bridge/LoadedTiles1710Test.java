package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import legacyconnector.v1_7_10.net.minecraft.tileentity.TileEntity;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.core.HostedTiles;

/** {@code World.loadedTileEntityList} on 1.7.10: a live view of the hosted tile entities (it was always empty). */
class LoadedTiles1710Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    static final class Tile extends TileEntity {}

    private static final class World implements LoadedTiles1710.Source {
        final List<TileEntity> tiles = new ArrayList<>();
        long version;
        int builds;
        boolean own = true;
        Runnable whileCreating = () -> {};

        void place(TileEntity te) {
            tiles.add(te);
            version++;
        }

        @Override
        public long version() {
            return version;
        }

        @Override
        public boolean mayCreate() {
            return own;
        }

        @Override
        public List<TileEntity> tiles(boolean create) {
            if (create) {
                builds++;
                whileCreating.run();
            }
            return new ArrayList<>(tiles);
        }

        @Override
        public boolean lists(TileEntity te) {
            return tiles.contains(te);
        }

        @Override
        public void list(TileEntity te, boolean on) {
            tiles.remove(te);
            if (on) tiles.add(te);
            version++;
        }
    }

    private final World world = new World();
    private final LoadedTiles1710 list = new LoadedTiles1710(world);

    @Test
    void aListAModKeepsShowsLaterTiles() {
        assertEquals(0, list.size());
        Tile te = new Tile();
        world.place(te);
        assertEquals(1, list.size());
        assertSame(te, list.get(0));
        assertTrue(list.contains(te));
    }

    @Test
    void anUnchangedListIsBuiltOnce() {
        world.place(new Tile());
        for (int i = 0; i < list.size(); i++) list.get(i);
        for (Object ignored : list) list.size();
        assertEquals(1, world.builds);
    }

    @Test
    void tilesMayComeAndGoDuringAnIteration() {
        for (int i = 0; i < 3; i++) world.place(new Tile());
        int seen = 0;
        for (Object te : list) {
            seen++;
            list.remove(te);
            world.place(new Tile());
        }
        assertEquals(3, seen);
        assertEquals(3, list.size());
    }

    @Test
    void addAndRemoveReachTheWorld() {
        Tile te = new Tile();
        assertTrue(list.add(te));
        assertEquals(List.of(te), list);
        Iterator<Object> it = list.iterator();
        it.next();
        it.remove();
        assertTrue(world.tiles.isEmpty());
        assertFalse(list.remove(te));
        list.add(te);
        list.removeAll(List.of(te));
        assertTrue(list.isEmpty());
    }

    @Test
    void aTileThatReadsTheListWhileItIsCreatedEndsTheRecursion() {
        world.whileCreating = () -> assertEquals(0, list.size());
        assertEquals(0, list.size());
    }

    @Test
    void anotherThreadsReadCreatesNothing() {
        world.place(new Tile());
        world.own = false;
        assertEquals(1, list.size());
        assertEquals(0, world.builds);
    }

    @Test
    void hostsAreListedInTheOrderTheyCame() {
        HostedTiles<Object> hosts = new HostedTiles<>();
        Object level = new Object();
        List<Object> added = new ArrayList<>();
        for (int i = 0; i < 50; i++) {
            Object host = new Object();
            added.add(host);
            hosts.add(level, host);
        }
        int before = hosts.changes(level);
        hosts.add(level, added.get(0));
        assertEquals(before, hosts.changes(level));
        assertEquals(added, hosts.hosts(level));
        hosts.remove(level, added.remove(7));
        assertEquals(added, hosts.hosts(level));
        assertTrue(hosts.changes(level) != before);
        assertTrue(hosts.hosts(new Object()).isEmpty());
    }
}
