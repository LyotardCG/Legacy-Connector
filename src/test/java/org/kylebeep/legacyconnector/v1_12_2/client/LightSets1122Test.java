package org.kylebeep.legacyconnector.v1_12_2.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import it.unimi.dsi.fastutil.longs.LongArrayList;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.IWorldEventListener;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;
import testmod1122.WatchfulMobs1122;

class LightSets1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    private static IWorldEventListener listener(List<Object> heard) {
        return (IWorldEventListener) Proxy.newProxyInstance(LightSets1122Test.class.getClassLoader(), new Class<?>[] {IWorldEventListener.class},
                (self, method, args) -> {
                    if (method.getDeclaringClass() == Object.class) return method.getName().equals("equals") ? self == args[0] : (Object) 1;
                    heard.add(method.getName() + (World.mcc$dispatching() ? " played " : " ") + args[0]);
                    return null;
                });
    }

    @Test
    void everyListenerHearsOfEveryBlockOnce() throws Exception {
        World world = Allocated.of(WatchfulMobs1122.OwnWorld.class);
        Allocated.set(world, World.class, "eventListeners", new ArrayList<Object>());
        List<Object> first = new ArrayList<>(), second = new ArrayList<>();
        world.addEventListener(listener(first));
        world.addEventListener(listener(second));
        assertTrue(LightSets1122.listening);
        LightSets1122.tell(world, LongArrayList.of(net.minecraft.core.BlockPos.asLong(-3, -60, 17), net.minecraft.core.BlockPos.asLong(1, 200, -1)));
        assertEquals(List.of("notifyLightSet played " + new BlockPos(-3, -60, 17), "notifyLightSet played " + new BlockPos(1, 200, -1)), first);
        assertEquals(first, second);
    }
}
