package org.kylebeep.legacyconnector.core;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * The legacy containers that show a modern menu ({@code player.openContainer} while one of the game's windows is open), one per menu and legacy family.
 * The menu itself keeps them ({@code MenuViewsMixin}): a view holds its menu, so a map from menus to views would never let either go.
 */
public final class MenuViews {
    public static final int V1_7_10 = 0;
    public static final int V1_12_2 = 1;
    public static final int B1_7_3 = 2;
    private static final int FAMILIES = 3;

    /** A menu with room for its views. */
    public interface Holder {
        Object[] legacyconnector$views();

        void legacyconnector$views(Object[] views);
    }

    /** Menus without the mixin (unit tests). */
    private static final Map<Object, Object[]> OTHERS = new WeakHashMap<>();

    private MenuViews() {}

    private static Object[] views(Object menu, boolean make) {
        if (menu instanceof Holder h) {
            Object[] views = h.legacyconnector$views();
            if (views == null && make) h.legacyconnector$views(views = new Object[FAMILIES]);
            return views;
        }
        synchronized (OTHERS) {
            return make ? OTHERS.computeIfAbsent(menu, k -> new Object[FAMILIES]) : OTHERS.get(menu);
        }
    }

    /** The view already made, or null. */
    public static Object get(Object menu, int family) {
        Object[] views = views(menu, false);
        return views == null ? null : views[family];
    }

    public static void put(Object menu, int family, Object view) {
        views(menu, true)[family] = view;
    }
}
