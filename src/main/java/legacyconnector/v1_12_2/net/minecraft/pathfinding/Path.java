package legacyconnector.v1_12_2.net.minecraft.pathfinding;

import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.util.math.Vec3d;

/** A path: a view of the modern path (or a list of points a mod built itself). */
public class Path {
    private final net.minecraft.world.level.pathfinder.Path mcc$path;
    private final PathPoint[] points;
    private int currentPathIndex;
    // what a path read from a debug packet says about the search; nothing else fills them, as in 1.12.2
    private PathPoint[] openSet = new PathPoint[0];
    private PathPoint[] closedSet = new PathPoint[0];
    private PathPoint target;

    public Path(PathPoint[] points) {
        this.points = points;
        java.util.List<net.minecraft.world.level.pathfinder.Node> nodes = new java.util.ArrayList<>();
        for (PathPoint p : points) nodes.add(node(p));
        PathPoint last = points.length == 0 ? null : points[points.length - 1];
        this.mcc$path = new net.minecraft.world.level.pathfinder.Path(nodes,
                last == null ? net.minecraft.core.BlockPos.ZERO : new net.minecraft.core.BlockPos(last.x, last.y, last.z), true);
    }

    /** The points a mod put into this path, by their modern node: it gets back the ones it gave, as in 1.12.2. */
    private final java.util.Map<net.minecraft.world.level.pathfinder.Node, PathPoint> mcc$given = new java.util.IdentityHashMap<>();

    private net.minecraft.world.level.pathfinder.Node node(PathPoint point) {
        var node = point.mcc$node();
        mcc$given.put(node, point);
        return node;
    }

    private PathPoint point(net.minecraft.world.level.pathfinder.Node node) {
        PathPoint given = mcc$given.get(node);
        return given != null ? given : PathPoint.mcc$of(node);
    }

    private Path(net.minecraft.world.level.pathfinder.Path modern) {
        this.mcc$path = modern;
        this.points = null;
    }

    /** Reads a path in the form of 1.12.2's path finding debug packet: the index, the target, the points and the two sets of the search. */
    public static Path read(legacyconnector.v1_12_2.net.minecraft.network.PacketBuffer buf) {
        int index = buf.readInt();
        PathPoint target = PathPoint.createFromBuffer(buf);
        PathPoint[] points = readPoints(buf);
        PathPoint[] open = readPoints(buf);
        PathPoint[] closed = readPoints(buf);
        Path path = new Path(points);
        path.openSet = open;
        path.closedSet = closed;
        path.target = target;
        path.setCurrentPathIndex(index);
        return path;
    }

    private static PathPoint[] readPoints(legacyconnector.v1_12_2.net.minecraft.network.PacketBuffer buf) {
        PathPoint[] out = new PathPoint[buf.readInt()];
        for (int i = 0; i < out.length; ++i) out[i] = PathPoint.createFromBuffer(buf);
        return out;
    }

    /** The points still open when the search ended (a path read from a debug packet). */
    public PathPoint[] getOpenSet() {
        return openSet;
    }

    /** The points the search was done with (a path read from a debug packet). */
    public PathPoint[] getClosedSet() {
        return closedSet;
    }

    /** Where the search was to go (a path read from a debug packet). */
    public PathPoint getTarget() {
        return target;
    }

    public static Path mcc$of(net.minecraft.world.level.pathfinder.Path modern) {
        return modern == null ? null : new Path(modern);
    }

    public net.minecraft.world.level.pathfinder.Path mcc$modern() {
        return mcc$path;
    }

    public void incrementPathIndex() {
        mcc$path.advance();
    }

    public boolean isFinished() {
        return mcc$path.isDone();
    }

    public PathPoint getFinalPathPoint() {
        return point(mcc$path.getEndNode());
    }

    public PathPoint getPathPointFromIndex(int index) {
        return point(mcc$path.getNode(index));
    }

    public void setPoint(int index, PathPoint point) {
        mcc$path.replaceNode(index, node(point));
    }

    public int getCurrentPathLength() {
        return mcc$path.getNodeCount();
    }

    public void setCurrentPathLength(int length) {
        mcc$path.truncateNodes(length);
    }

    public int getCurrentPathIndex() {
        return mcc$path.getNextNodeIndex();
    }

    public void setCurrentPathIndex(int index) {
        mcc$path.setNextNodeIndex(index);
    }

    public Vec3d getVectorFromIndex(Entity entity, int index) {
        var node = mcc$path.getNode(index);
        double w = (int) (Entity.mcc$get$width(entity) + 1.0F) * 0.5D;
        return new Vec3d(node.x + w, node.y, node.z + w);
    }

    public Vec3d getPosition(Entity entity) {
        return getVectorFromIndex(entity, getCurrentPathIndex());
    }

    public Vec3d getCurrentPos() {
        var node = mcc$path.getNextNode();
        return new Vec3d(node.x, node.y, node.z);
    }

    public boolean isSamePath(Path other) {
        return other != null && mcc$path.sameAs(other.mcc$path);
    }

    public boolean isDestinationSame(Vec3d vec) {
        PathPoint p = getFinalPathPoint();
        return p != null && p.x == (int) vec.x && p.z == (int) vec.z;
    }
}
