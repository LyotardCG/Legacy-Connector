package org.kylebeep.legacyconnector.v1_16_5.client;

/**
 * Whether a model cube still has the faces its constructor made. Mods written for 1.14 to 1.20.1 build a cube and then give it their own
 * {@code polygons} (per-face texture coordinates, meshes: models read from Blockbench or GeckoLib files). The game draws the cube's {@code polygons}; a
 * renderer that draws from the constructor's arguments instead shows a plain box with the wrong part of the texture.
 */
public final class ReplacedPolygons {
    private ReplacedPolygons() {}

    /** {@code made}: a copy of the array as the constructor left it (null: not known, taken as unchanged). */
    public static boolean replaced(Object[] made, Object[] now) {
        if (made == null || now == null) return false;
        if (made.length != now.length) return true;
        for (int i = 0; i < made.length; i++) if (made[i] != now[i]) return true;
        return false;
    }
}
