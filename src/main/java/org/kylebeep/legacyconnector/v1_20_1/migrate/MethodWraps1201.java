package org.kylebeep.legacyconnector.v1_20_1.migrate;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import java.lang.invoke.MethodHandle;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.Holder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The {@code Operation} of a mod's {@code @WrapMethod} of a method whose parameters 1.21.1 changed (an {@code M} row of {@code mixin-targets.tsv},
 * loader {@code TargetRemap.wrapMethod}): the mod calls it with the old parameters, the method runs with the new ones.
 */
public final class MethodWraps1201 {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/MethodWraps");
    private static final Set<String> LOST = ConcurrentHashMap.newKeySet();

    private MethodWraps1201() {}

    /**
     * The {@code Operation} of a mod's {@code @WrapMethod} of {@code levelEvent}: the handler has the numbers of its version ({@code era}) and hands those on.
     */
    public static Operation<Object> levelEvent(Operation<Object> original, int era) {
        return args -> original.call(gameEvent(args, args.length - 3, era));
    }

    /** The {@code Operation} of a {@code levelEvent} call or packet a mod wraps ({@code @WrapOperation}); argument {@code type} is the event's number. */
    public static Operation<Object> levelEventCall(Operation<Object> original, int type, int era) {
        return args -> original.call(gameEvent(args, type, era));
    }

    private static Object[] gameEvent(Object[] args, int type, int era) {
        Object[] now = args.clone();
        int data = type + 2;
        now[type] = LevelEvents1201.gameType(null, (Integer) args[type], (Integer) args[data], era);
        now[data] = LevelEvents1201.gameData(null, (Integer) args[type], (Integer) args[data], era);
        return now;
    }

    /**
     * {@code oldArgs}: what the handler was given; {@code newArgs}: what the method was called with. {@code map} has one entry per old parameter: the
     * index of the new parameter it is, {@code ~index} of the one it was made from, or {@code -} (made from none or several). {@code rewraps} holds the
     * row's {@code (new current, old replaced) -> new} helpers, or null. A value the mod passes on as it got it keeps the new argument, so nothing the
     * new one carries beside it is lost.
     */
    public static Operation<Object> oldArguments(Operation<Object> original, Object[] oldArgs, Object[] newArgs, String map, Object[] rewraps) {
        String[] from = map.split(",");
        return args -> {
            if (args.length != oldArgs.length) {
                throw new IllegalArgumentException("a wrapped method of " + oldArgs.length + " parameters was called with " + args.length);
            }
            Object[] now = newArgs.clone();
            for (int p = 0; p < args.length; p++) {
                if (same(args[p], oldArgs[p])) continue;
                String f = from[p];
                if (f.equals("-")) {
                    lost(args[p]);
                    continue;
                }
                boolean made = f.charAt(0) == '~';
                int i = Integer.parseInt(made ? f.substring(1) : f);
                now[i] = made ? back(now[i], args[p], (MethodHandle) rewraps[p]) : args[p];
            }
            return original.call(now);
        };
    }

    private static boolean same(Object a, Object b) {
        return a == b || (a instanceof Number || a instanceof Boolean || a instanceof Character) && a.equals(b);
    }

    /** The new argument that holds the old value {@code replaced}. */
    private static Object back(Object current, Object replaced, MethodHandle rewrap) {
        if (rewrap != null) {
            try {
                return (Object) rewrap.invoke(current, replaced);
            } catch (RuntimeException | Error e) {
                throw e;
            } catch (Throwable e) {
                throw new IllegalStateException(e);
            }
        }
        if (current instanceof Holder<?>) return HolderCompat.holderOf(replaced);
        lost(replaced);
        return current;
    }

    private static void lost(Object value) {
        String type = value == null ? "null" : value.getClass().getName();
        if (LOST.add(type)) LOG.warn("A mod's method wrapper passed on another value ({}) for a parameter 1.21.1 no longer takes; the method keeps its own", type);
    }
}
