package org.kylebeep.legacyconnector.v1_6_4.bridge;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import legacyconnector.v1_6_4.net.minecraft.src.RenderPlayerAPI;
import legacyconnector.v1_6_4.net.minecraft.src.RenderPlayerBase;
import legacyconnector.v1_7_10.net.minecraft.client.renderer.entity.RenderPlayer;
import legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayer;
import org.kylebeep.legacyconnector.v1_7_10.client.RenderContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Runs the callbacks of the 1.3 to 1.4.7 player renderer hook API ({@link RenderPlayerAPI}). Client only, render thread.
 *
 * <p>{@code renderSpecials} runs from the layer that posts 1.7.10's {@code RenderPlayerEvent.Specials}: after the game drew the player, in the model's matrix, where
 * {@code RenderPlayer.renderSpecials} ran. The callbacks that replace how the player is drawn, turned, placed or named need the legacy renderer: with an add-on that
 * overrides one of them, players of the world are drawn through it ({@code LegacyPlayerRendererOverride.drawHooked}), and the renderer asks here at each of those
 * steps. As with a mod's own player renderer, a renderer that still has the stock model only adds to the player the game draws, which has the whole skin and the
 * other mods' layers. An add-on that fails is left out from then on, so the player is drawn without it.
 */
public final class RenderPlayerHooks {
    private static final Logger LOG = LoggerFactory.getLogger("Legacy Connector");
    private static final Map<String, Class<?>> TYPES = new LinkedHashMap<>();
    private static final Set<String> REPORTED = ConcurrentHashMap.newKeySet();
    private static volatile int size;

    private RenderPlayerHooks() {}

    public static void register(String id, Class<?> type) {
        if (id == null) throw new NullPointerException("Argument 'id' can not be null");
        if (type == null) throw new NullPointerException("Argument 'baseClass' can not be null");
        if (!RenderPlayerBase.class.isAssignableFrom(type)) throw new IllegalArgumentException(type.getName() + " is no RenderPlayerBase");
        synchronized (TYPES) {
            Class<?> before = TYPES.putIfAbsent(id, type);
            if (before == type) return;
            if (before != null) {
                LOG.warn("Player renderer hook API: the id {} is taken by {}; {} is not registered", id, before.getName(), type.getName());
                return;
            }
            size = TYPES.size();
        }
        LOG.info("Player renderer hook API: {} ({}) takes part in drawing the players", id, type.getSimpleName());
    }

    /** For tests: takes a registration back. */
    static void unregister(String id) {
        synchronized (TYPES) {
            TYPES.remove(id);
            size = TYPES.size();
        }
    }

    /** Whether an add-on is registered (the specials layer does its work then). */
    public static boolean active() {
        return size > 0;
    }

    @SuppressWarnings("unchecked")
    private static Map<String, RenderPlayerBase> bases(RenderPlayer renderer) {
        Object[] held = (Object[]) renderer.mcc$hookBases;
        if (held != null && (Integer) held[0] == size) return (Map<String, RenderPlayerBase>) held[1];
        Map<String, RenderPlayerBase> bases = held == null ? new LinkedHashMap<>() : (Map<String, RenderPlayerBase>) held[1];
        Map<String, Class<?>> types;
        synchronized (TYPES) {
            types = new LinkedHashMap<>(TYPES);
        }
        renderer.mcc$hookBases = new Object[] {types.size(), bases}; // first: a constructor may ask for getRenderPlayerBase
        RenderPlayerAPI api = new RenderPlayerAPI(renderer);
        List<RenderPlayerBase> made = new ArrayList<>();
        for (var e : types.entrySet()) {
            if (bases.containsKey(e.getKey())) continue;
            try {
                Constructor<?> c;
                boolean named = true;
                try {
                    c = e.getValue().getDeclaredConstructor(RenderPlayerAPI.class, String.class);
                } catch (NoSuchMethodException none) {
                    c = e.getValue().getDeclaredConstructor(RenderPlayerAPI.class);
                    named = false;
                }
                c.setAccessible(true);
                RenderPlayerBase base = (RenderPlayerBase) (named ? c.newInstance(api, e.getKey()) : c.newInstance(api));
                bases.put(e.getKey(), base);
                made.add(base);
            } catch (InvocationTargetException ex) {
                report(e.getValue(), "constructor", ex.getCause());
            } catch (ReflectiveOperationException | RuntimeException | LinkageError ex) {
                report(e.getValue(), "constructor", ex);
            }
        }
        // the API called these around the rest of the renderer's constructor; the renderer is made by now, so both follow each other
        for (RenderPlayerBase base : made) construct(base, "beforeLocalConstructing", base::beforeLocalConstructing);
        for (RenderPlayerBase base : made) construct(base, "afterLocalConstructing", base::afterLocalConstructing);
        return bases;
    }

    private static void construct(RenderPlayerBase base, String step, Runnable call) {
        try {
            call.run();
        } catch (RuntimeException | LinkageError e) {
            drop(base, step, e);
        }
    }

    /** Add-ons one of whose callbacks failed: not asked again for the player's drawing. */
    private static final Set<RenderPlayerBase> DROPPED = Collections.newSetFromMap(new IdentityHashMap<>());

    private static void drop(RenderPlayerBase base, String hook, Throwable error) {
        DROPPED.add(base);
        report(base.getClass(), hook, error);
    }

    /** The steps of the renderer an add-on may take over. */
    public enum Step {
        DRAW("renderPlayer", EntityPlayer.class, double.class, double.class, double.class, float.class, float.class),
        ROTATE("rotatePlayer", EntityPlayer.class, float.class, float.class, float.class),
        PLACE("renderPlayerSleep", EntityPlayer.class, double.class, double.class, double.class),
        NAME("renderName", EntityPlayer.class, double.class, double.class, double.class),
        HAND("drawFirstPersonHand", EntityPlayer.class);

        private final String method;
        private final Class<?>[] parameters;
        private final ClassValue<Boolean> overridden = new ClassValue<>() {
            @Override
            protected Boolean computeValue(Class<?> type) {
                var found = org.kylebeep.legacyconnector.util.OwnMethods.find(type, method, java.lang.invoke.MethodType.methodType(void.class, parameters));
                return found != null && found.declaredBy() != RenderPlayerBase.class;
            }
        };

        Step(String method, Class<?>... parameters) {
            this.method = method;
            this.parameters = parameters;
        }

        boolean overridden(Class<?> base) {
            return overridden.get(base);
        }
    }

    /** Whether an add-on that still works overrides the step. */
    public static boolean takes(RenderPlayer renderer, Step step) {
        if (size == 0) return false;
        for (RenderPlayerBase base : bases(renderer).values()) if (!DROPPED.contains(base) && step.overridden(base.getClass())) return true;
        return false;
    }

    /** Whether the player's own drawing goes through the add-ons, so that the legacy renderer has to run for it. */
    public static boolean drawsPlayers(RenderPlayer renderer) {
        return size > 0 && (takes(renderer, Step.DRAW) || takes(renderer, Step.ROTATE) || takes(renderer, Step.PLACE) || takes(renderer, Step.NAME));
    }

    public static void player(RenderPlayer renderer, EntityPlayer player, double x, double y, double z, float yaw, float partialTicks) {
        nextPlayer(renderer, null, player, x, y, z, yaw, partialTicks);
    }

    public static void rotate(RenderPlayer renderer, EntityPlayer player, float age, float bodyYaw, float partialTicks) {
        nextRotate(renderer, null, player, age, bodyYaw, partialTicks);
    }

    public static void place(RenderPlayer renderer, EntityPlayer player, double x, double y, double z) {
        nextPlace(renderer, null, player, x, y, z);
    }

    public static void name(RenderPlayer renderer, EntityPlayer player, double x, double y, double z) {
        nextName(renderer, null, player, x, y, z);
    }

    public static void hand(RenderPlayer renderer, EntityPlayer player) {
        boolean outer = inHand;
        inHand = true;
        try {
            nextHand(renderer, null, player);
        } finally {
            inHand = outer;
        }
    }

    /** While the arm is drawn: the game's arm posts its event again, which must not start over. */
    private static boolean inHand;

    public static boolean takesHand(RenderPlayer renderer) {
        return !inHand && takes(renderer, Step.HAND);
    }

    public static void nextPlayer(RenderPlayer renderer, RenderPlayerBase from, EntityPlayer player, double x, double y, double z, float yaw, float partialTicks) {
        next(renderer, from, Step.DRAW, b -> b.renderPlayer(player, x, y, z, yaw, partialTicks), () -> renderer.mcc$ownPlayer(player, x, y, z, yaw, partialTicks));
    }

    public static void nextRotate(RenderPlayer renderer, RenderPlayerBase from, EntityPlayer player, float age, float bodyYaw, float partialTicks) {
        next(renderer, from, Step.ROTATE, b -> b.rotatePlayer(player, age, bodyYaw, partialTicks), () -> renderer.mcc$ownRotate(player, age, bodyYaw, partialTicks));
    }

    public static void nextPlace(RenderPlayer renderer, RenderPlayerBase from, EntityPlayer player, double x, double y, double z) {
        next(renderer, from, Step.PLACE, b -> b.renderPlayerSleep(player, x, y, z), () -> renderer.mcc$ownPlace(player, x, y, z));
    }

    public static void nextName(RenderPlayer renderer, RenderPlayerBase from, EntityPlayer player, double x, double y, double z) {
        next(renderer, from, Step.NAME, b -> b.renderName(player, x, y, z), () -> renderer.mcc$ownName(player, x, y, z));
    }

    public static void nextHand(RenderPlayer renderer, RenderPlayerBase from, EntityPlayer player) {
        next(renderer, from, Step.HAND, b -> b.drawFirstPersonHand(player), () -> renderer.mcc$ownHand(player));
    }

    /** The step of the add-on registered before {@code from} (null: of the last one), the renderer's own when there is none left. */
    private static void next(RenderPlayer renderer, RenderPlayerBase from, Step step, Consumer<RenderPlayerBase> call, Runnable own) {
        RenderPlayerBase base = before(renderer, from);
        if (base == null) {
            own.run();
            return;
        }
        try {
            call.accept(base);
        } catch (RuntimeException | LinkageError e) {
            drop(base, step.method, e);
            next(renderer, base, step, call, own);
        }
    }

    private static RenderPlayerBase before(RenderPlayer renderer, RenderPlayerBase from) {
        RenderPlayerBase found = null;
        for (RenderPlayerBase b : bases(renderer).values()) {
            if (b == from) break;
            if (!DROPPED.contains(b)) found = b;
        }
        return found;
    }

    /** {@code getRenderPlayerBase(id)}: the add-on's object for this renderer, or null. */
    public static RenderPlayerBase base(RenderPlayer renderer, String id) {
        return size == 0 ? null : bases(renderer).get(id);
    }

    /** The renderer's own specials while it draws the player itself; null when the game's renderer has drawn them. */
    private static Runnable ownSpecials;
    /** Counts the {@code super.renderSpecials} calls, to see whether an add-on that failed had passed on before. */
    private static int passedOn;

    /** {@link #renderSpecials} for a player this renderer draws: its own specials are what the last {@code super} call reaches. */
    public static void renderSpecials(RenderPlayer renderer, EntityPlayer player, float partialTicks, Runnable own) {
        Runnable outer = ownSpecials;
        ownSpecials = own;
        try {
            renderSpecials(renderer, player, partialTicks);
            if (bases(renderer).isEmpty()) own.run();
        } finally {
            ownSpecials = outer;
        }
    }

    /** Runs the registered {@code renderSpecials} callbacks in the API's order, each in a matrix of its own. */
    public static void renderSpecials(RenderPlayer renderer, EntityPlayer player, float partialTicks) {
        List<RenderPlayerBase> all = new ArrayList<>(bases(renderer).values());
        for (int i = all.size() - 1; i >= 0; i--) {
            RenderPlayerBase base = all.get(i);
            draw(base, "beforeRenderSpecials", () -> base.beforeRenderSpecials(player, partialTicks));
        }
        if (!all.isEmpty()) {
            RenderPlayerBase last = all.get(all.size() - 1);
            specials(renderer, last, player, partialTicks); // one without an override passes on to the one before it
        }
        for (RenderPlayerBase base : all) draw(base, "afterRenderSpecials", () -> base.afterRenderSpecials(player, partialTicks));
    }

    /** The {@code super.renderSpecials(...)} of an add-on. */
    public static void nextSpecials(RenderPlayer renderer, RenderPlayerBase base, EntityPlayer player, float partialTicks) {
        passedOn++;
        RenderPlayerBase before = null;
        for (RenderPlayerBase b : bases(renderer).values()) {
            if (b == base) break;
            before = b;
        }
        if (before == null) {
            if (ownSpecials != null) ownSpecials.run();
            return;
        }
        specials(renderer, before, player, partialTicks);
    }

    /** One add-on's {@code renderSpecials}; one that fails before it passed on is skipped, so it does not take the held item and the cape away. */
    private static void specials(RenderPlayer renderer, RenderPlayerBase base, EntityPlayer player, float partialTicks) {
        int before = passedOn;
        if (!draw(base, "renderSpecials", () -> base.renderSpecials(player, partialTicks)) && passedOn == before) nextSpecials(renderer, base, player, partialTicks);
    }

    /** Whether the callback went through. */
    private static boolean draw(RenderPlayerBase base, String hook, Runnable callback) {
        RenderContext.push();
        try {
            callback.run();
            return true;
        } catch (RuntimeException | LinkageError e) {
            report(base.getClass(), hook, e);
            return false;
        } finally {
            RenderContext.pop();
        }
    }

    private static void report(Class<?> type, String hook, Throwable error) {
        if (REPORTED.add(type.getName() + "#" + hook)) LOG.error("Player renderer hook API: {} of {} failed; the player is drawn without it (logged once)", hook, type.getName(), error);
    }
}
