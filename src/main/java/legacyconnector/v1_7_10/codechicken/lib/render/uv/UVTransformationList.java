package legacyconnector.v1_7_10.codechicken.lib.render.uv;

import java.util.ArrayList;

/** Several texture transformations one after the other. */
public class UVTransformationList extends UVTransformation {
    private final ArrayList<UVTransformation> list = new ArrayList<>();

    public UVTransformationList(UVTransformation... transforms) {
        for (UVTransformation t : transforms) append(t);
    }

    /** Adds at the end, joined with the last one where the two make a single transformation. */
    private void append(UVTransformation t) {
        if (t instanceof UVTransformationList l) {
            for (UVTransformation part : new ArrayList<>(l.list)) append(part);
            return;
        }
        if (t.isRedundant()) return;
        int last = list.size() - 1;
        UVTransformation merged = last < 0 ? null : list.get(last).merge(t);
        if (merged == null) list.add(t);
        else if (merged.isRedundant()) list.remove(last);
        else list.set(last, merged);
    }

    public void apply(UV uv) {
        for (UVTransformation t : list) t.apply(uv);
    }

    /** Adds the transformation to the end of this list, which is returned. */
    @Override
    public UVTransformationList with(UVTransformation t) {
        append(t);
        return this;
    }

    /** Puts the transformation in front of this list, which is returned. */
    public UVTransformationList prepend(UVTransformation t) {
        ArrayList<UVTransformation> rest = new ArrayList<>(list);
        list.clear();
        append(t);
        for (UVTransformation r : rest) append(r);
        return this;
    }

    public UVTransformation inverse() {
        UVTransformation[] inv = new UVTransformation[list.size()];
        for (int i = 0; i < inv.length; i++) inv[i] = list.get(inv.length - 1 - i).inverse();
        return new UVTransformationList(inv);
    }

    public boolean isRedundant() {
        return list.isEmpty();
    }
}
