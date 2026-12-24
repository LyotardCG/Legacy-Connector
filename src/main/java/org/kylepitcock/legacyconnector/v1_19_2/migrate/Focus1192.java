package org.kylepitcock.legacyconnector.v1_19_2.migrate;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.reflect.Method;
import java.util.List;
import java.util.ListIterator;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.ContainerEventHandler;
import net.minecraft.client.gui.components.events.GuiEventListener;

/**
 * Keyboard focus of Minecraft 1.16-1.19.2 widgets (forward stage C, {@code forward/1.19.2/mc-calls.tsv}); 1.19.4 moved tab navigation into the screen
 * ({@code ComponentPath}, {@code FocusNavigationEvent}) and dropped these members:
 * <ul>
 *   <li>{@code GuiEventListener.changeFocus(forward)}: moved the focus one step and answered whether the listener kept it. A plain listener (a list
 *       entry) refused it; a widget toggled it ({@link Gui1192#changeFocus}); a container passed it to its focused child, then to the next child that
 *       took it, and cleared it when none did. A mod class's own {@code changeFocus} answers for itself, also when the call is made on the interface.</li>
 *   <li>{@code AbstractWidget.onFocusedChanged(focused)}: the hook {@code changeFocus} called; empty, and the edit box restarted its cursor blink.</li>
 * </ul>
 */
public final class Focus1192 {
    private Focus1192() {}

    public static boolean changeFocus(GuiEventListener listener, boolean forward) {
        if (listener == null) return false;
        MethodHandle own = OWN_CHANGE_FOCUS.get(listener.getClass());
        if (own != null) {
            try {
                return (boolean) own.invoke(listener, forward);
            } catch (RuntimeException | Error e) {
                throw e;
            } catch (Throwable t) {
                throw new IllegalStateException(t);
            }
        }
        return superChangeFocus(listener, forward);
    }

    /** {@code super.changeFocus(forward)} reaching a vanilla class: its own answer, never the calling mod class's override again. */
    public static boolean superChangeFocus(GuiEventListener listener, boolean forward) {
        if (listener instanceof AbstractWidget widget) return Gui1192.changeFocus(widget, forward);
        if (listener instanceof ContainerEventHandler container) return containerChangeFocus(container, forward);
        return false;
    }

    /** 1.16-1.19.2's {@code ContainerEventHandler.changeFocus}. */
    static boolean containerChangeFocus(ContainerEventHandler container, boolean forward) {
        GuiEventListener focused = container.getFocused();
        boolean hadFocus = focused != null;
        if (hadFocus && changeFocus(focused, forward)) return true;
        List<? extends GuiEventListener> children = container.children();
        int at = children.indexOf(focused);
        int start = hadFocus && at >= 0 ? at + (forward ? 1 : 0) : forward ? 0 : children.size();
        ListIterator<? extends GuiEventListener> it = children.listIterator(start);
        while (forward ? it.hasNext() : it.hasPrevious()) {
            GuiEventListener next = forward ? it.next() : it.previous();
            if (changeFocus(next, forward)) {
                container.setFocused(next);
                return true;
            }
        }
        container.setFocused(null);
        return false;
    }

    /** {@code super.onFocusedChanged(focused)} / a call on a vanilla widget: the widget's hook did nothing. */
    public static void onFocusedChanged(AbstractWidget widget, boolean focused) {}

    /** {@code EditBox.onFocusedChanged(focused)}: gaining the focus restarted the cursor blink, which 1.21.1's {@code setFocused(true)} does. */
    public static void onFocusedChanged(EditBox box, boolean focused) {
        if (focused && box.isFocused()) box.setFocused(true);
    }

    /** {@code AbstractWidget.getYImage(hovered)}: the button texture row, 0 inactive, 2 hovered, 1 otherwise. */
    public static int getYImage(AbstractWidget widget, boolean hovered) {
        if (!widget.active) return 0;
        return hovered ? 2 : 1;
    }

    /** Per class: the {@code changeFocus(boolean)} a mod class declares (it keeps its 1.19.2 signature), unbound, or null. */
    private static final ClassValue<MethodHandle> OWN_CHANGE_FOCUS = new ClassValue<>() {
        @Override
        protected MethodHandle computeValue(Class<?> type) {
            for (Class<?> c = type; c != null && c != Object.class; c = c.getSuperclass()) {
                if (c.getName().startsWith("net.minecraft.")) return null;
                try {
                    Method m = c.getDeclaredMethod("changeFocus", boolean.class);
                    if (m.getReturnType() != boolean.class) continue;
                    Focus1192.class.getModule().addReads(c.getModule());
                    return MethodHandles.privateLookupIn(c, MethodHandles.lookup()).unreflect(m)
                            .asType(MethodType.methodType(boolean.class, Object.class, boolean.class));
                } catch (NoSuchMethodException e) {
                    // look further up
                } catch (ReflectiveOperationException | RuntimeException e) {
                    return null;
                }
            }
            return null;
        }
    };
}
