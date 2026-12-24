package org.kylepitcock.legacyconnector.v1_16_5.newbiome.layer;

import org.kylepitcock.legacyconnector.v1_16_5.newbiome.context.Context;
import org.kylepitcock.legacyconnector.v1_16_5.newbiome.layer.traits.CastleTransformer;

/** 1.16's {@code BiomeEdgeLayer} (MCP EdgeBiomeLayer: mountain edges, badlands and giant tree taiga edges, desert/swamp borders), 1.16's algorithm. */
public enum BiomeEdgeLayer implements CastleTransformer {
    INSTANCE;

    @Override
    public int apply(Context context, int n, int e, int s, int w, int c) {
        int[] out = new int[1];
        if (checkEdge(out, c) || checkEdgeStrict(out, n, e, s, w, c, 38, 37) || checkEdgeStrict(out, n, e, s, w, c, 39, 37)
                || checkEdgeStrict(out, n, e, s, w, c, 32, 5)) {
            return out[0];
        }
        if (c == 2 && (n == 12 || e == 12 || w == 12 || s == 12)) return 34;
        if (c == 6) {
            if (n == 2 || e == 2 || w == 2 || s == 2 || n == 30 || e == 30 || w == 30 || s == 30 || n == 12 || e == 12 || w == 12 || s == 12) return 1;
            if (n == 21 || s == 21 || e == 21 || w == 21 || n == 168 || s == 168 || e == 168 || w == 168) return 23;
        }
        return c;
    }

    private boolean checkEdge(int[] out, int c) {
        if (!Layers.isSame(c, 3)) return false;
        out[0] = c;
        return true;
    }

    private boolean checkEdgeStrict(int[] out, int n, int e, int s, int w, int c, int from, int to) {
        if (c != from) return false;
        out[0] = Layers.isSame(n, from) && Layers.isSame(e, from) && Layers.isSame(w, from) && Layers.isSame(s, from) ? c : to;
        return true;
    }
}
