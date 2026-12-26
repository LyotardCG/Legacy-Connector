package legacyconnector.v1_7_10.codechicken.lib.vec;

import java.util.ArrayList;
import java.util.List;

/** Several transformations applied one after the other. */
public class TransformationList extends Transformation {
    private final ArrayList<Transformation> transformations = new ArrayList<>();
    private Matrix4 mat;

    public TransformationList(Transformation... transforms) {
        for (Transformation t : transforms) append(t);
    }

    /** Adds at the end, joined with the last one where the two make a single transformation. */
    private void append(Transformation t) {
        if (t instanceof TransformationList l) {
            for (Transformation part : new ArrayList<>(l.transformations)) append(part);
            return;
        }
        if (t.isRedundant()) return;
        mat = null;
        int last = transformations.size() - 1;
        Transformation merged = last < 0 ? null : transformations.get(last).merge(t);
        if (merged == null) transformations.add(t);
        else if (merged.isRedundant()) transformations.remove(last);
        else transformations.set(last, merged);
    }

    public Matrix4 compile() {
        if (mat == null) {
            Matrix4 m = new Matrix4();
            for (int i = transformations.size() - 1; i >= 0; i--) transformations.get(i).apply(m);
            mat = m;
        }
        return mat;
    }

    public List<Transformation> list() {
        return transformations;
    }

    public void apply(Vector3 vec) {
        for (Transformation t : transformations) t.apply(vec);
    }

    public void applyN(Vector3 normal) {
        for (Transformation t : transformations) t.applyN(normal);
    }

    /** The matrix form: the combined transformation multiplied in, so it acts on vectors in list order. */
    public void apply(Matrix4 m) {
        m.multiply(compile());
    }

    /** Adds the transformation to the end of this list, which is returned (the library's lists grow; others make a new list). */
    @Override
    public TransformationList with(Transformation t) {
        append(t);
        return this;
    }

    /** Puts the transformation in front of this list, which is returned. */
    public TransformationList prepend(Transformation t) {
        ArrayList<Transformation> rest = new ArrayList<>(transformations);
        transformations.clear();
        mat = null;
        append(t);
        for (Transformation r : rest) append(r);
        return this;
    }

    /** The matrix that applies the list from its end to its start. */
    public Matrix4 reverseCompile() {
        Matrix4 m = new Matrix4();
        for (Transformation t : transformations) t.apply(m);
        return m;
    }

    public Transformation inverse() {
        Transformation[] inv = new Transformation[transformations.size()];
        for (int i = 0; i < inv.length; i++) inv[i] = transformations.get(inv.length - 1 - i).inverse();
        return new TransformationList(inv);
    }

    public boolean isRedundant() {
        return transformations.isEmpty();
    }

    public void glApply() {
        // each multiplies the current matrix from the right, so what is called last acts on the vertices first
        for (int i = transformations.size() - 1; i >= 0; i--) transformations.get(i).glApply();
    }

    public String toString() {
        return transformations.toString();
    }
}
