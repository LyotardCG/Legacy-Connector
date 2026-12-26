package org.kylebeep.legacyconnector.core.worldgen;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;

/**
 * Ends a legacy generator's run at the write that settles that nothing of it stays. Mods note down what they build as they build it, in lists of their own
 * that no block's removal clears (ChromatiCraft's list of pylons, which its finder and its markers read): a run that went on to its end left a note of a
 * structure that never stood. Thrown out of the generator and caught by the code that started the run, never further.
 *
 * <p>An {@code Error} without a stack trace, so that a mod's {@code catch (Exception)} does not take it for a failure of its own.
 */
public final class StoppedRun extends Error {
    private static final long serialVersionUID = 1L;

    /** The run this ends: its journal or its marker, compared by identity. */
    final transient Object run;

    public StoppedRun(Object run) {
        super("legacy generation stopped: nothing of it stays", null, false, false);
        this.run = run;
    }

    public boolean ends(Object run) {
        return this.run == run;
    }

    /**
     * The mod's own call of a run that may be stopped: its on/off fields are read before it and put back when it is stopped. Belongs inside the mod's lock,
     * right around the call: other threads run the same generator object, and outside the lock one would read or reset the flags of another's run.
     */
    public static void generating(Object generator, Runnable call) {
        var before = new Switches(generator);
        try {
            call.run();
        } catch (StoppedRun stop) {
            before.restore();
            throw stop;
        }
    }

    /**
     * The on/off fields of a generator before a run. One that sets a flag for the time of its run (Mariculture's coral reefs) does not come to clear it when
     * the run is stopped: {@link #restore} does.
     */
    static final class Switches {
        private static final ClassValue<List<Field>> FIELDS = new ClassValue<>() {
            @Override
            protected List<Field> computeValue(Class<?> type) {
                List<Field> out = new ArrayList<>();
                for (Class<?> c = type; c != null && c != Object.class; c = c.getSuperclass()) {
                    try {
                        for (Field f : c.getDeclaredFields()) {
                            if (f.getType() != boolean.class || Modifier.isFinal(f.getModifiers())) continue;
                            f.setAccessible(true);
                            out.add(f);
                        }
                    } catch (RuntimeException | LinkageError e) {
                        // a class whose fields cannot be listed: its flags stay as the run left them
                    }
                }
                return List.copyOf(out);
            }
        };

        private final Object generator;
        private final List<Field> fields;
        private final boolean[] before;

        Switches(Object generator) {
            this.generator = generator;
            this.fields = FIELDS.get(generator.getClass());
            this.before = new boolean[fields.size()];
            for (int i = 0; i < before.length; i++) {
                try {
                    before[i] = fields.get(i).getBoolean(generator);
                } catch (IllegalAccessException e) {
                    throw new IllegalStateException(e); // made accessible above
                }
            }
        }

        void restore() {
            for (int i = 0; i < before.length; i++) {
                try {
                    if (fields.get(i).getBoolean(generator) != before[i]) fields.get(i).setBoolean(generator, before[i]);
                } catch (IllegalAccessException e) {
                    throw new IllegalStateException(e);
                }
            }
        }
    }
}
