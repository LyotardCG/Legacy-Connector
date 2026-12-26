package legacyconnector.v1_7_10.codechicken.lib.vec;

import legacyconnector.v1_7_10.net.minecraft.util.Vec3;

/** CodeChickenLib's double vector (the common arithmetic; mutating methods return this, as in the original). */
public class Vector3 implements Cloneable {
    public static final Vector3 zero = new Vector3();
    public static final Vector3 one = new Vector3(1, 1, 1);
    public static final Vector3 center = new Vector3(0.5, 0.5, 0.5);

    public double x;
    public double y;
    public double z;

    public Vector3() {
    }

    public Vector3(double d, double d1, double d2) {
        x = d;
        y = d1;
        z = d2;
    }

    public Vector3(Vector3 v) {
        this(v.x, v.y, v.z);
    }

    public Vector3(Vec3 v) {
        this(v.xCoord, v.yCoord, v.zCoord);
    }

    public static Vector3 fromBlockCoord(BlockCoord c) {
        return new Vector3(c.x, c.y, c.z);
    }

    public static Vector3 fromEntity(legacyconnector.v1_7_10.net.minecraft.entity.Entity e) {
        return new Vector3(legacyconnector.v1_7_10.net.minecraft.entity.Entity.mcc$get$posX(e),
                legacyconnector.v1_7_10.net.minecraft.entity.Entity.mcc$get$posY(e),
                legacyconnector.v1_7_10.net.minecraft.entity.Entity.mcc$get$posZ(e));
    }

    /** Half way up the entity's box. */
    public static Vector3 fromEntityCenter(legacyconnector.v1_7_10.net.minecraft.entity.Entity e) {
        return fromEntity(e).add(0, legacyconnector.v1_7_10.net.minecraft.entity.Entity.mcc$get$height(e) / 2 - e.yOffset, 0);
    }

    public static Vector3 fromTileEntity(legacyconnector.v1_7_10.net.minecraft.tileentity.TileEntity e) {
        return new Vector3(e.xCoord, e.yCoord, e.zCoord);
    }

    public static Vector3 fromTileEntityCenter(legacyconnector.v1_7_10.net.minecraft.tileentity.TileEntity e) {
        return new Vector3(e.xCoord + 0.5, e.yCoord + 0.5, e.zCoord + 0.5);
    }

    public Vector3 copy() {
        return new Vector3(this);
    }

    public Vector3 set(double d, double d1, double d2) {
        x = d;
        y = d1;
        z = d2;
        return this;
    }

    public Vector3 set(Vector3 v) {
        return set(v.x, v.y, v.z);
    }

    public Vector3 add(double dx, double dy, double dz) {
        x += dx;
        y += dy;
        z += dz;
        return this;
    }

    public Vector3 add(Vector3 v) {
        return add(v.x, v.y, v.z);
    }

    public Vector3 add(double d) {
        return add(d, d, d);
    }

    public Vector3 subtract(Vector3 v) {
        return add(-v.x, -v.y, -v.z);
    }

    public Vector3 sub(Vector3 v) {
        return subtract(v);
    }

    public Vector3 multiply(double d) {
        x *= d;
        y *= d;
        z *= d;
        return this;
    }

    public Vector3 multiply(double fx, double fy, double fz) {
        x *= fx;
        y *= fy;
        z *= fz;
        return this;
    }

    public Vector3 multiply(Vector3 v) {
        return multiply(v.x, v.y, v.z);
    }

    public Vector3 negate() {
        return multiply(-1);
    }

    public double mag() {
        return Math.sqrt(x * x + y * y + z * z);
    }

    public double magSquared() {
        return x * x + y * y + z * z;
    }

    public Vector3 normalize() {
        double d = mag();
        if (d != 0) multiply(1 / d);
        return this;
    }

    public double dotProduct(Vector3 v) {
        double d = v.x * x + v.y * y + v.z * z;
        if (d > 1 && d < 1.00001) d = 1;
        else if (d < -1 && d > -1.00001) d = -1;
        return d;
    }

    public Vector3 crossProduct(Vector3 v) {
        double nx = y * v.z - z * v.y;
        double ny = z * v.x - x * v.z;
        double nz = x * v.y - y * v.x;
        return set(nx, ny, nz);
    }

    public Vector3 perpendicular() {
        if (z == 0) return zCrossProduct();
        return xCrossProduct();
    }

    public Vector3 xCrossProduct() {
        double d = z;
        double d1 = -y;
        x = 0;
        y = d;
        z = d1;
        return this;
    }

    public Vector3 zCrossProduct() {
        double d = y;
        double d1 = -x;
        x = d;
        y = d1;
        z = 0;
        return this;
    }

    public Vector3 yCrossProduct() {
        return set(-z, 0, x);
    }

    /** Where the line from here to {@code end} meets the plane x = px, or null when it runs along the plane. */
    public Vector3 YZintercept(Vector3 end, double px) {
        return intercept(end, px - x, end.x - x);
    }

    /** Where the line meets the plane y = py, or null. */
    public Vector3 XZintercept(Vector3 end, double py) {
        return intercept(end, py - y, end.y - y);
    }

    /** Where the line meets the plane z = pz, or null. */
    public Vector3 XYintercept(Vector3 end, double pz) {
        return intercept(end, pz - z, end.z - z);
    }

    /** Moves to the point {@code part / whole} of the way to the end; null outside the stretch, and unmoved when it starts on the plane. */
    private Vector3 intercept(Vector3 end, double part, double whole) {
        if (whole == 0) return null;
        double d = part / whole;
        if (Math.abs(d) <= 1e-5) return this;
        return d < 0 || d > 1 ? null : lerp(end, d);
    }

    // Scala's operators

    public Vector3 $tilde() {
        return normalize();
    }

    public Vector3 unary_$tilde() {
        return normalize();
    }

    public Vector3 $plus(Vector3 v) {
        return add(v);
    }

    public Vector3 $minus(Vector3 v) {
        return subtract(v);
    }

    public Vector3 $times(double d) {
        return multiply(d);
    }

    public Vector3 $times(Vector3 v) {
        return crossProduct(v);
    }

    public Vector3 $div(double d) {
        return multiply(1 / d);
    }

    public double $dot$times(Vector3 v) {
        return dotProduct(v);
    }

    /** Rotates by a quaternion. */
    public Vector3 rotate(Quat q) {
        q.rotate(this);
        return this;
    }

    public double angle(Vector3 v) {
        return Math.acos(copy().normalize().dotProduct(v.copy().normalize()));
    }

    public Vector3 project(Vector3 v) {
        double d = v.magSquared();
        if (d == 0) return set(0, 0, 0);
        double f = dotProduct(v) / d;
        return set(v.x * f, v.y * f, v.z * f);
    }

    public Vector3 lerp(Vector3 to, double t) {
        return set(x + (to.x - x) * t, y + (to.y - y) * t, z + (to.z - z) * t);
    }

    public Vector3 floor() {
        return set(Math.floor(x), Math.floor(y), Math.floor(z));
    }

    public Vector3 ceil() {
        return set(Math.ceil(x), Math.ceil(y), Math.ceil(z));
    }

    /** Rotates around the axis (Rodrigues' formula). */
    public Vector3 rotate(double angle, Vector3 axis) {
        double c = Math.cos(angle);
        double s = Math.sin(angle);
        Vector3 a = axis.copy().normalize();
        Vector3 cross = a.copy().crossProduct(this);
        double dot = a.dotProduct(this);
        return set(x * c + cross.x * s + a.x * dot * (1 - c), y * c + cross.y * s + a.y * dot * (1 - c), z * c + cross.z * s + a.z * dot * (1 - c));
    }

    public boolean isZero() {
        return x == 0 && y == 0 && z == 0;
    }

    public boolean isAxial() {
        return x == 0 ? (y == 0 || z == 0) : (y == 0 && z == 0);
    }

    public Vec3 toVec3D() {
        return Vec3.createVectorHelper(x, y, z);
    }

    public BlockCoord pos() {
        return new BlockCoord((int) Math.floor(x), (int) Math.floor(y), (int) Math.floor(z));
    }

    public double scalarProject(Vector3 b) {
        double l = b.mag();
        return l == 0 ? 0 : dotProduct(b) / l;
    }

    public Translation translation() {
        return new Translation(this);
    }

    public Vector3 apply(Transformation t) {
        t.apply(this);
        return this;
    }

    public Vector3 apply(Matrix4 m) {
        m.apply(this);
        return this;
    }

    public Vector3 subtract(double d) {
        return add(-d);
    }

    public double distance(Vector3 v) {
        return Math.sqrt((x - v.x) * (x - v.x) + (y - v.y) * (y - v.y) + (z - v.z) * (z - v.z));
    }

    public double getSide(int side) {
        return switch (side) {
            case 0, 1 -> y;
            case 2, 3 -> z;
            default -> x;
        };
    }

    public Vector3 setSide(int side, double d) {
        switch (side) {
            case 0, 1 -> y = d;
            case 2, 3 -> z = d;
            default -> x = d;
        }
        return this;
    }

    public Vector3 clone() {
        return copy();
    }

    public boolean equals(Object o) {
        return o instanceof Vector3 v && v.x == x && v.y == y && v.z == z;
    }

    public int hashCode() {
        long l = Double.doubleToLongBits(x) * 31 + Double.doubleToLongBits(y);
        l = l * 31 + Double.doubleToLongBits(z);
        return (int) (l ^ (l >>> 32));
    }

    public String toString() {
        return "Vector3(" + x + ", " + y + ", " + z + ")";
    }

    public Vector3(BlockCoord c) {
        this(c.x, c.y, c.z);
    }

    public Vector3(double[] axes) {
        this(axes[0], axes[1], axes[2]);
    }

    public static Vector3 fromAxes(double[] axes) {
        return new Vector3(axes);
    }

    public double dotProduct(double dx, double dy, double dz) {
        return dx * x + dy * y + dz * z;
    }

    /** The library's own form: turns this vector around, whatever the argument is. */
    public Vector3 negate(Vector3 unused) {
        return negate();
    }

    /** Equal but for rounding. */
    public boolean equalsT(Vector3 v) {
        return Math.abs(x - v.x) < 1.0E-5 && Math.abs(y - v.y) < 1.0E-5 && Math.abs(z - v.z) < 1.0E-5;
    }

    public void glVertex() {
        legacyconnector.v1_7_10.org.lwjgl.opengl.GL11.glVertex3d(x, y, z);
    }
}
