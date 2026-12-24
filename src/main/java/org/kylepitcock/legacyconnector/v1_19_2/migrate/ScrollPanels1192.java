package org.kylepitcock.legacyconnector.v1_19_2.migrate;

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Forge 1.19.2's {@code ScrollPanel} took the colors of its background gradient ({@code bgColorFrom}, {@code bgColorTo}) and drew it while a world
 * was open; NeoForge 1.21.1 dropped both parameters and draws the menu background texture. A 1.19.2 panel's constructor call keeps the other
 * parameters (forward/1.19.2/mc-calls.tsv) and leaves its colors here; ScrollPanelGradient1192Mixin draws them in place of the texture.
 */
public final class ScrollPanels1192 {
    private ScrollPanels1192() {}

    private static final Map<Object, int[]> GRADIENTS = Collections.synchronizedMap(new WeakHashMap<>());

    /** Post hook of the 1.19.2 constructors: the panel and its gradient colors. */
    public static void gradient(Object panel, int from, int to) {
        GRADIENTS.put(panel, new int[] {from, to});
    }

    /** The 1.19.2 gradient of {@code panel} ({@code from}, {@code to}), or null for a panel made the 1.21.1 way. */
    public static int[] gradientOf(Object panel) {
        return GRADIENTS.get(panel);
    }
}
