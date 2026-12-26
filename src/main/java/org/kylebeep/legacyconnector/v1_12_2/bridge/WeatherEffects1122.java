package org.kylebeep.legacyconnector.v1_12_2.bridge;

import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.WeakHashMap;
import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.server.ServerStoppedEvent;
import org.kylebeep.legacyconnector.forge.compat.event.TickEvents.LevelTickEvent;

/**
 * {@code World.weatherEffects} of 1.12.2 forgets what has died, as the world's own tick did ({@code World.updateEntities}). The game ticks the bolts
 * themselves; without this every bolt of a session stayed in the list, and a mod that looks through it each tick found lightning that was long over.
 */
public final class WeatherEffects1122 {
    private static final Set<World> WORLDS = Collections.newSetFromMap(new WeakHashMap<>());
    private static boolean listening;

    private WeatherEffects1122() {}

    /** The level's world has something in its list from now on. A generation region's view of the world is gone after the step: it is not kept. */
    public static synchronized void track(World world, net.minecraft.world.level.Level level) {
        if (level == null || WorldBridge1122.wrap(level) != world) return;
        if (!listening) {
            listening = true;
            // before the mods' own end of the world tick
            net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(EventPriority.HIGHEST, (LevelTickEvent.Post e) -> tick(e.getLevel()));
            net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener((ServerStoppedEvent e) -> clear());
        }
        WORLDS.add(world);
    }

    private static synchronized void clear() {
        for (World w : WORLDS) w.weatherEffects.clear();
        WORLDS.clear();
    }

    private static synchronized void tick(net.minecraft.world.level.Level level) {
        if (WORLDS.isEmpty()) return;
        World world = WorldBridge1122.wrap(level);
        if (WORLDS.contains(world) && prune(world.weatherEffects)) WORLDS.remove(world);
    }

    /** Takes out what is dead; whether nothing is left. */
    static boolean prune(List<Entity> effects) {
        effects.removeIf(e -> e == null || Entity.mcc$get$isDead(e));
        return effects.isEmpty();
    }
}
