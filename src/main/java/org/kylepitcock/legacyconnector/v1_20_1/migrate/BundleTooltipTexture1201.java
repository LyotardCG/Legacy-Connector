package org.kylepitcock.legacyconnector.v1_20_1.migrate;

/**
 * 1.20.1's {@code ClientBundleTooltip.Texture}: the regions of the 128x128 bundle sheet ({@code textures/gui/container/bundle.png}) that mods' own
 * container tooltips blit (slot, blocked slot, border pieces). 1.21.1 draws the bundle tooltip from GUI sprites and dropped the enum; the sheet is
 * composed at the same places from those sprites ({@code Round12ClientCompat}). Constants, order and values are 1.20.1's.
 */
public enum BundleTooltipTexture1201 {
    SLOT(0, 0, 18, 20),
    BLOCKED_SLOT(0, 40, 18, 20),
    BORDER_VERTICAL(0, 18, 1, 20),
    BORDER_HORIZONTAL_TOP(0, 20, 18, 1),
    BORDER_HORIZONTAL_BOTTOM(0, 60, 18, 1),
    BORDER_CORNER_TOP(0, 20, 1, 1),
    BORDER_CORNER_BOTTOM(0, 60, 1, 1);

    public final int x;
    public final int y;
    public final int w;
    public final int h;

    BundleTooltipTexture1201(int x, int y, int w, int h) {
        this.x = x;
        this.y = y;
        this.w = w;
        this.h = h;
    }
}
