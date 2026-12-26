package org.kylebeep.legacyconnector.v1_20_1;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.neoforged.bus.api.Event;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;

/**
 * Adds the listeners of 1.13.2 to 1.20.1 mods to a bus. A listener of Forge's background event ({@code GuiScreenEvent.BackgroundDrawnEvent},
 * {@code ScreenEvent.BackgroundRendered}) also hears about the screens NeoForge posts none for ({@code ContainerBackgrounds}), with the same priority and
 * an event of the class it knows. Nothing here loads a client class unless such a listener comes.
 */
public final class ScreenBackgrounds1201 {
    private static final String EVENT = "net.neoforged.neoforge.client.event.ScreenEvent$BackgroundRendered";
    /** What was added beside a registered object, for its {@code unregister} (identity). */
    private static final Map<Object, List<Object>> ADDED = new IdentityHashMap<>();

    private ScreenBackgrounds1201() {}

    /** {@code bus.addListener(...)}, and the background listener where the type asks for it; a listener of the HUD's events only runs while the HUD is shown. {@code owner}: what the mod would unregister. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void addListener(IEventBus bus, EventPriority priority, boolean receiveCanceled, Class<? extends Event> type, Consumer<?> listener, Object owner) {
        EventCensus1201.subscribed(bus, type, owner);
        if (org.kylebeep.legacyconnector.core.client.HudShown.isHudEvent(type)) {
            Consumer<?> shown = org.kylebeep.legacyconnector.core.client.HudShown.listener(listener);
            bus.addListener(priority, receiveCanceled, (Class) type, (Consumer) shown);
            if (owner != null) synchronized (ADDED) {
                ADDED.computeIfAbsent(owner, o -> new ArrayList<>()).add(shown);
            }
            return;
        }
        bus.addListener(priority, receiveCanceled, (Class) type, (Consumer) listener);
        also(priority, type, listener, owner);
    }

    /** After {@code bus.register(target)}, which reads the handlers itself. */
    public static void registered(IEventBus bus, Object target) {
        boolean isClass = target instanceof Class<?>;
        for (var m : (isClass ? (Class<?>) target : target.getClass()).getMethods()) {
            var sub = m.getAnnotation(SubscribeEvent.class);
            if (sub == null || m.getParameterCount() != 1 || java.lang.reflect.Modifier.isStatic(m.getModifiers()) != isClass) continue;
            if (Event.class.isAssignableFrom(m.getParameterTypes()[0])) EventCensus1201.subscribed(bus, m.getParameterTypes()[0].asSubclass(Event.class), target);
            if (!m.getParameterTypes()[0].getName().equals(EVENT)) continue;
            m.setAccessible(true);
            also(sub.priority(), m.getParameterTypes()[0], event -> {
                try {
                    m.invoke(isClass ? null : target, event);
                } catch (java.lang.reflect.InvocationTargetException e) {
                    throw e.getCause() instanceof RuntimeException r ? r : new RuntimeException(e.getCause());
                } catch (IllegalAccessException e) {
                    throw new IllegalStateException(e);
                }
            }, target);
        }
    }

    public static void unregistered(Object target) {
        List<Object> added;
        synchronized (ADDED) {
            added = ADDED.remove(target);
        }
        if (added != null) added.forEach(net.neoforged.neoforge.common.NeoForge.EVENT_BUS::unregister);
    }

    private static void also(EventPriority priority, Class<?> type, Consumer<?> listener, Object owner) {
        if (!type.getName().equals(EVENT)) return;
        var dist = net.neoforged.fml.loading.FMLEnvironment.dist;
        if (dist != null && !dist.isClient()) return;
        Object added = Client.listen(priority, listener);
        if (owner == null) return;
        synchronized (ADDED) {
            ADDED.computeIfAbsent(owner, o -> new ArrayList<>()).add(added);
        }
    }

    /** Client classes, loaded on the first background listener only. */
    private static final class Client {
        @SuppressWarnings({"unchecked", "removal"})
        static Object listen(EventPriority priority, Consumer<?> listener) {
            Consumer<org.kylebeep.legacyconnector.core.client.ContainerBackgrounds.Drawn> drawn = e -> {
                org.kylebeep.legacyconnector.v1_19_2.migrate.Gui1192.pose(e.getGuiGraphics()); // what a handler of 1.15.2 and older draws with
                ((Consumer<Event>) listener).accept(new net.neoforged.neoforge.client.event.ScreenEvent.BackgroundRendered(e.getScreen(), e.getGuiGraphics()));
            };
            org.kylebeep.legacyconnector.core.client.ContainerBackgrounds.listen(priority, drawn);
            return drawn;
        }
    }
}
