package org.kylebeep.legacyconnector.v1_18_2.migrate;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.ArrayList;
import net.minecraft.network.chat.ComponentContents;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.contents.PlainTextContents;
import org.kylebeep.legacyconnector.util.Declared;

/**
 * The class a mod's own text component becomes when it implemented 1.16-1.18.2's {@code MutableComponent} interface ({@code IFormattableTextComponent}
 * in MCP names) directly: 1.19 made {@code MutableComponent} a class, so such a class no longer was a component, and a method of it answering itself
 * as one (a wrapper's {@code copy()}) failed to verify. Forward stage B's {@code mc-uninterfaces.txt} names this class as the adapter: the mod class
 * extends it instead ({@code StageInterfaces.adopt}).
 * <p>
 * The mod's own methods keep their 1.16 names and descriptors, which are 1.21.1's: {@code visit}, {@code getStyle}, {@code getSiblings},
 * {@code getVisualOrderText}, {@code copy}, {@code plainCopy}, {@code setStyle}, {@code append}, {@code getString} override this class's, so Font, tooltips
 * and chat draw the mod's text the way the mod produces it. What a mod class does not declare answers as an empty literal component would. The
 * component's own contents (what 1.21.1 serializes) are the mod's 1.16 {@code getContents()} text, when it declares that method. Equality is identity,
 * as for the 1.16 class, which declared none.
 */
public class LegacyMutableComponent1182 extends MutableComponent {
    public LegacyMutableComponent1182() {
        super(PlainTextContents.EMPTY, new ArrayList<>(), Style.EMPTY);
    }

    /** The mod's 1.16 {@code getContents()} (its own text), or null when it declares none. */
    public String legacyContents() {
        MethodHandle own = OWN_CONTENTS.get(getClass());
        if (own == null) return null;
        try {
            return (String) own.invoke(this);
        } catch (RuntimeException | Error e) {
            throw e;
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    @Override
    public ComponentContents getContents() {
        String text = legacyContents();
        return text == null || text.isEmpty() ? PlainTextContents.EMPTY : PlainTextContents.create(text);
    }

    @Override
    public boolean equals(Object other) {
        return this == other;
    }

    @Override
    public int hashCode() {
        return System.identityHashCode(this);
    }

    @Override
    public String toString() {
        return getClass().getSimpleName() + "[" + getString() + "]";
    }

    /** Per class: the {@code String getContents()} a mod class (below this one) declares, bound for an instance of it. */
    private static final ClassValue<MethodHandle> OWN_CONTENTS = new ClassValue<>() {
        @Override
        protected MethodHandle computeValue(Class<?> type) {
            for (Class<?> c = type; c != null && c != LegacyMutableComponent1182.class; c = c.getSuperclass()) {
                for (java.lang.reflect.Method m : Declared.methods(c)) {
                    if (!m.getName().equals("getContents") || m.getParameterCount() != 0 || m.getReturnType() != String.class) continue;
                    try {
                        m.setAccessible(true);
                        return MethodHandles.lookup().unreflect(m).asType(MethodType.methodType(Object.class, Object.class));
                    } catch (ReflectiveOperationException | RuntimeException e) {
                        return null;
                    }
                }
            }
            return null;
        }
    };
}
