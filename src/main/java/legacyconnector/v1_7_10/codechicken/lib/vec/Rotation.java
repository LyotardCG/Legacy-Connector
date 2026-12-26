package legacyconnector.v1_7_10.codechicken.lib.vec;

import legacyconnector.v1_7_10.net.minecraft.entity.EntityLivingBase;
import legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_7_10.org.lwjgl.opengl.GL11;

/** A rotation by an angle (radians) around an axis; also holds the helper tables for the six block sides. */
public class Rotation extends Transformation {
    public double angle;
    public Vector3 axis;

    /** The direction of each side (0 down, 1 up, 2 north, 3 south, 4 west, 5 east). */
    public static Vector3[] axes = new Vector3[] {
        new Vector3(0, -1, 0), new Vector3(0, 1, 0), new Vector3(0, 0, -1), new Vector3(0, 0, 1), new Vector3(-1, 0, 0), new Vector3(1, 0, 0)};

    /** Rotates the bottom face onto each side. */
    public static Transformation[] sideRotations = new Transformation[] {
        new RedundantTransformation(), new AxisTransformation(1, -2, -3), new AxisTransformation(1, -3, 2),
        new AxisTransformation(1, 3, -2), new AxisTransformation(2, -1, 3), new AxisTransformation(-2, 1, 3)};

    /** Quarter turns around the vertical axis. */
    public static Transformation[] quarterRotations = new Transformation[] {
        new RedundantTransformation(), new AxisTransformation(-3, 2, 1), new AxisTransformation(-1, 2, -3), new AxisTransformation(3, 2, -1)};

    /** For something lying on side s, turned r quarter turns: the side it points to (s * 4 + r). */
    public static int[] sideRotMap = new int[] {
        3, 4, 2, 5,
        3, 5, 2, 4,
        1, 5, 0, 4,
        1, 4, 0, 5,
        1, 2, 0, 3,
        1, 3, 0, 2};

    /** The reverse of {@link #sideRotMap}: the quarter turns with which something on side s points to side t (s * 6 + t), -1 for its own axis. */
    public static int[] rotSideMap = new int[36];

    /** The quarter turns {@link #sideRotations} leave between a side's rotation 0 and the one {@link #sideRotMap} counts from. */
    public static int[] sideRotOffsets = new int[] {0, 2, 2, 0, 1, 3};

    static {
        java.util.Arrays.fill(rotSideMap, -1);
        for (int s = 0; s < 6; s++) for (int r = 0; r < 4; r++) rotSideMap[s * 6 + sideRotMap[s * 4 + r]] = r;
    }

    public Rotation(double angle, Vector3 axis) {
        this.angle = angle;
        this.axis = axis;
    }

    public Rotation(double angle, double x, double y, double z) {
        this(angle, new Vector3(x, y, z));
    }

    public Rotation(Quat q) {
        quat = q;
        angle = Math.acos(q.s) * 2;
        double sin = Math.sin(angle / 2);
        axis = angle == 0 ? new Vector3(0, 1, 0) : new Vector3(q.x / sin, q.y / sin, q.z / sin);
    }

    /** Set when the rotation was made from one, or once asked for. */
    private Quat quat;

    public Quat toQuat() {
        if (quat == null) quat = Quat.aroundAxis(axis, angle);
        return quat;
    }

    /** The rotation of something lying on the bottom, turned r quarter turns, onto the side s with the same turns there. */
    public static Transformation sideOrientation(int s, int r) {
        return quarterRotations[(r + sideRotOffsets[s]) % 4].with(sideRotations[s]);
    }

    /** The side that something lying on side s and turned r quarter turns points to. */
    public static int rotateSide(int s, int r) {
        return sideRotMap[s << 2 | r];
    }

    /** The quarter turns with which something on side s1 points to side s2. */
    public static int rotationTo(int s1, int s2) {
        if ((s1 & 6) == (s2 & 6)) throw new IllegalArgumentException("Faces " + s1 + " and " + s2 + " are opposites");
        return rotSideMap[s1 * 6 + s2];
    }

    /** The quarter turns on the side for something that is to point where the player looks. */
    public static int getSidedRotation(EntityPlayer player, int side) {
        Vector3 look = new Vector3(player.getLook(1.0F));
        double best = 0;
        int rotation = 0;
        for (int r = 0; r < 4; r++) {
            double d = look.scalarProject(axes[rotateSide(side ^ 1, r)]);
            if (d > best) {
                best = d;
                rotation = r;
            }
        }
        return rotation;
    }

    /** The side the entity looks towards. */
    public static int getSideFromLookAngle(EntityLivingBase entity) {
        Vector3 look = new Vector3(entity.getLook(1.0F));
        double best = 0;
        int side = 0;
        for (int s = 0; s < 6; s++) {
            double d = look.scalarProject(axes[s]);
            if (d > best) {
                best = d;
                side = s;
            }
        }
        return side;
    }

    public void apply(Vector3 v) {
        v.rotate(angle, axis);
    }

    public void apply(Matrix4 mat) {
        mat.rotate(angle, axis);
    }

    public Rotation inverse() {
        return new Rotation(-angle, axis);
    }

    public boolean isRedundant() {
        return Math.abs(angle) <= 1e-5;
    }

    public Transformation merge(Transformation next) {
        if (!(next instanceof Rotation r)) return null;
        return r.axis.equals(axis) ? new Rotation(angle + r.angle, axis) : new Rotation(toQuat().copy().multiply(r.toQuat()));
    }

    public void glApply() {
        GL11.glRotated(angle * 180.0 / Math.PI, axis.x, axis.y, axis.z);
    }

    public String toString() {
        return "Rotation(" + angle + ", " + axis + ")";
    }
}
