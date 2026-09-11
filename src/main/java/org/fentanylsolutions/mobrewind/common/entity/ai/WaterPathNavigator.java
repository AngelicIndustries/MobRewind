package org.fentanylsolutions.mobrewind.common.entity.ai;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;

import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.pathfinding.PathEntity;
import net.minecraft.pathfinding.PathNavigate;
import net.minecraft.pathfinding.PathPoint;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

/** Bounded full-body 3D water paths; legacy ground navigation remains available out of water. */
public final class WaterPathNavigator extends PathNavigate {

    private final EntityLiving owner;
    private final World world;
    private final double entityApproachReach;
    private final double entityApproachHeight;
    private final java.util.function.ToDoubleFunction<net.minecraft.util.Vec3> targetHeight;
    private PathEntity waterPath;
    private double speed;
    private int lastRequest = -100, lastX, lastY, lastZ, pathAge;

    public WaterPathNavigator(EntityLiving owner, World world) {
        this(owner, world, 0);
    }

    public WaterPathNavigator(EntityLiving owner, World world, double entityApproachReach) {
        this(owner, world, entityApproachReach, 0);
    }

    public WaterPathNavigator(EntityLiving owner, World world, double entityApproachReach,
        double entityApproachHeight) {
        this(owner, world, entityApproachReach, entityApproachHeight, null);
    }

    public WaterPathNavigator(EntityLiving owner, World world, double entityApproachReach, double entityApproachHeight,
        java.util.function.ToDoubleFunction<net.minecraft.util.Vec3> targetHeight) {
        super(owner, world);
        this.owner = owner;
        this.world = world;
        this.entityApproachReach = entityApproachReach;
        this.entityApproachHeight = entityApproachHeight;
        this.targetHeight = targetHeight;
        setAvoidsWater(false);
        setCanSwim(true);
    }

    @Override
    public PathEntity getPathToEntityLiving(Entity target) {
        PathEntity exact = getPathToXYZ(target.posX, target.posY, target.posZ);
        if (exact != null || !owner.isInWater() || entityApproachReach <= 0) return exact;
        // Prey can fit beside a shelf or in a pocket that cannot hold the attacker's whole body.
        // Select a collision-free endpoint close enough to bite, with a visible target from that endpoint.
        int gx = MathHelper.floor_double(target.posX), gy = MathHelper.floor_double(target.posY - entityApproachHeight),
            gz = MathHelper.floor_double(target.posZ);
        List<PathPoint> candidates = new ArrayList<>();
        int radius = entityApproachHeight == 0 ? 2 : (int) Math.ceil(entityApproachReach);
        for (int dx = -radius; dx <= radius; dx++)
            for (int dy = -2; dy <= 2; dy++) for (int dz = -radius; dz <= radius; dz++) {
                int x = gx + dx, y = gy + dy, z = gz + dz;
                if (target.getDistanceSq(x + .5, y + entityApproachHeight, z + .5)
                    > entityApproachReach * entityApproachReach || !clearWater(x, y, z)) continue;
                if (targetHeight != null && y
                    > targetHeight.applyAsDouble(net.minecraft.util.Vec3.createVectorHelper(x + .5, y, z + .5)) + .01)
                    continue;
                if (world.rayTraceBlocks(
                    net.minecraft.util.Vec3.createVectorHelper(x + .5, y + owner.getEyeHeight(), z + .5),
                    net.minecraft.util.Vec3
                        .createVectorHelper(target.posX, target.posY + target.getEyeHeight(), target.posZ),
                    false) == null) candidates.add(new PathPoint(x, y, z));
            }
        Collections.sort(
            candidates,
            (a, b) -> Double.compare(
                owner.getDistanceSq(a.xCoord + .5, a.yCoord, a.zCoord + .5),
                owner.getDistanceSq(b.xCoord + .5, b.yCoord, b.zCoord + .5)));
        // Try unobstructed approaches first without repeating A*. At most four bounded searches remain.
        for (PathPoint point : candidates)
            if (clearSegment(owner.posX, owner.posY, owner.posZ, point.xCoord + .5, point.yCoord, point.zCoord + .5))
                return new CenteredPath(new PathPoint[] { point }, .4);
        for (int i = 0; i < Math.min(4, candidates.size()); i++) {
            PathPoint point = candidates.get(i);
            PathEntity path = getPathToXYZ(point.xCoord + .5, point.yCoord, point.zCoord + .5);
            if (path instanceof CenteredPath) {
                ((CenteredPath) path).finalTolerance = .4;
                return path;
            }
        }
        return null;
    }

    @Override
    public boolean tryMoveToEntityLiving(Entity target, double speed) {
        if (!owner.isInWater()) return super.tryMoveToEntityLiving(target, speed);
        // Vanilla's convenience method leaves an old path active when a new entity path is null.
        return setPath(getPathToEntityLiving(target), speed);
    }

    @Override
    public PathEntity getPathToXYZ(double x, double y, double z) {
        if (!owner.isInWater()) return super.getPathToXYZ(x, y, z);
        if (targetHeight != null) y = targetHeight.applyAsDouble(net.minecraft.util.Vec3.createVectorHelper(x, y, z));
        int gx = MathHelper.floor_double(x), gy = MathHelper.floor_double(y), gz = MathHelper.floor_double(z);
        if (!clearWater(gx, gy, gz)) return null;
        if (owner.ticksExisted - lastRequest < 10 && gx == lastX && gy == lastY && gz == lastZ && waterPath != null)
            return waterPath;
        lastRequest = owner.ticksExisted;
        lastX = gx;
        lastY = gy;
        lastZ = gz;
        if (clearSegment(owner.posX, owner.posY, owner.posZ, gx + .5, gy, gz + .5))
            return new CenteredPath(new PathPoint[] { new PathPoint(gx, gy, gz) });
        Node start = new Node(
            MathHelper.floor_double(owner.posX),
            MathHelper.floor_double(owner.posY),
            MathHelper.floor_double(owner.posZ),
            null,
            0,
            gx,
            gy,
            gz);
        PriorityQueue<Node> open = new PriorityQueue<>((a, b) -> {
            int order = Double.compare(a.score, b.score);
            // Manhattan paths around a shelf have many equal-f-score nodes. Prefer progress toward the
            // goal on ties instead of spending the entire bounded search expanding a wide shallow fan.
            return order == 0 && targetHeight != null ? Integer.compare(b.cost, a.cost) : order;
        });
        Map<Long, Node> visited = new HashMap<>();
        open.add(start);
        visited.put(key(start.x, start.y, start.z), start);
        int[][] neighbors = { { 1, 0, 0 }, { -1, 0, 0 }, { 0, 1, 0 }, { 0, -1, 0 }, { 0, 0, 1 }, { 0, 0, -1 } };
        for (int checks = 0; checks < 768 && !open.isEmpty(); checks++) {
            Node n = open.poll();
            if (n.closed) continue;
            n.closed = true;
            if (n.x == gx && n.y == gy && n.z == gz) {
                List<PathPoint> points = new ArrayList<>();
                while (n.parent != null) {
                    points.add(new PathPoint(n.x, n.y, n.z));
                    n = n.parent;
                }
                if (points.isEmpty()) points.add(new PathPoint(gx, gy, gz));
                Collections.reverse(points);
                return new CenteredPath(points.toArray(new PathPoint[points.size()]));
            }
            for (int[] d : neighbors) {
                int nx = n.x + d[0], ny = n.y + d[1], nz = n.z + d[2];
                if (Math.abs(nx - start.x) > 32 || Math.abs(ny - start.y) > 16
                    || Math.abs(nz - start.z) > 32
                    || !clearWater(nx, ny, nz)) continue;
                long key = key(nx, ny, nz);
                Node old = visited.get(key);
                if (old != null && old.cost <= n.cost + 1) continue;
                Node next = new Node(nx, ny, nz, n, n.cost + 1, gx, gy, gz);
                visited.put(key, next);
                open.add(next);
            }
        }
        return null;
    }

    public boolean clearWater(int x, int y, int z) {
        if (y < 1 || y > 254
            || !world.blockExists(x, y, z)
            || world.getBlock(x, y, z)
                .getMaterial() != Material.water)
            return false;
        if (targetHeight != null) {
            // A huge swimmer must keep a water margin ABOVE its collider, not merely fit inside it. Nodes with
            // only collider-deep water let the body ride at the surface on shelves and then trap it there:
            // no neighbouring node is valid at that level, and below is solid. Refuse such nodes outright.
            int top = y + MathHelper.ceiling_float_int(owner.height);
            for (int yy = top; yy <= top + 2; yy++) if (!world.blockExists(x, yy, z) || world.getBlock(x, yy, z)
                .getMaterial() != Material.water) return false;
        }
        double half = owner.width * .5;
        AxisAlignedBB box = AxisAlignedBB
            .getBoundingBox(x + .5 - half, y + .01, z + .5 - half, x + .5 + half, y + owner.height, z + .5 + half);
        return world.checkChunksExist(
            MathHelper.floor_double(box.minX),
            y,
            MathHelper.floor_double(box.minZ),
            MathHelper.floor_double(box.maxX),
            y + 2,
            MathHelper.floor_double(box.maxZ))
            && world.getCollidingBoundingBoxes(owner, box)
                .isEmpty();
    }

    private boolean clearSegment(double x, double y, double z, double tx, double ty, double tz) {
        double dx = tx - x, dy = ty - y, dz = tz - z;
        int steps = (int) Math.ceil(Math.sqrt(dx * dx + dy * dy + dz * dz) * 2);
        if (steps > 80) return false;
        for (int i = 1; i <= steps; i++) {
            double px = x + dx * i / steps, py = y + dy * i / steps, pz = z + dz * i / steps;
            if (!clearWater(MathHelper.floor_double(px), MathHelper.floor_double(py), MathHelper.floor_double(pz)))
                return false;
            if (targetHeight != null) {
                double half = owner.width * .5;
                if (!world.checkChunksExist(
                    MathHelper.floor_double(px - half),
                    MathHelper.floor_double(py),
                    MathHelper.floor_double(pz - half),
                    MathHelper.floor_double(px + half),
                    MathHelper.ceiling_double_int(py + owner.height),
                    MathHelper.floor_double(pz + half))) return false;
                if (!world
                    .getCollidingBoundingBoxes(
                        owner,
                        AxisAlignedBB
                            .getBoundingBox(px - half, py + .01, pz - half, px + half, py + owner.height, pz + half))
                    .isEmpty()) return false;
            }
        }
        return true;
    }

    @Override
    public boolean setPath(PathEntity path, double speed) {
        if (!owner.isInWater()) {
            waterPath = null;
            return super.setPath(path, speed);
        }
        if (path == null || path.isFinished()) {
            clearPathEntity();
            return false;
        }
        if (waterPath != path) pathAge = 0;
        waterPath = path;
        this.speed = speed;
        return path != null && !path.isFinished();
    }

    @Override
    public void onUpdateNavigation() {
        if (!owner.isInWater()) {
            waterPath = null;
            super.onUpdateNavigation();
            return;
        }
        if (waterPath == null || waterPath.isFinished()) return;
        if (targetHeight != null) {
            // Broad axial swimmers cannot follow one-block right-angle staircases. Skip only nodes
            // reachable by an actual full-collider straight segment, retaining bends around terrain.
            int start = waterPath.getCurrentPathIndex();
            for (int i = Math.min(waterPath.getCurrentPathLength() - 1, start + 16); i > start; i--) {
                net.minecraft.util.Vec3 point = waterPath.getVectorFromIndex(owner, i);
                if (clearSegment(owner.posX, owner.posY, owner.posZ, point.xCoord, point.yCoord, point.zCoord)) {
                    waterPath.setCurrentPathIndex(i);
                    pathAge = 0;
                    break;
                }
            }
        }
        if (++pathAge > 200) {
            clearPathEntity();
            return;
        }
        net.minecraft.util.Vec3 p = waterPath.getPosition(owner);
        double tolerance = waterPath instanceof CenteredPath
            && waterPath.getCurrentPathIndex() == waterPath.getCurrentPathLength() - 1
                ? ((CenteredPath) waterPath).finalTolerance
                : .8;
        if (owner.getDistanceSq(p.xCoord, p.yCoord, p.zCoord) < tolerance * tolerance) {
            waterPath.incrementPathIndex();
            pathAge = 0;
            if (waterPath.isFinished()) {
                clearPathEntity();
                return;
            }
            p = waterPath.getPosition(owner);
        }
        owner.getMoveHelper()
            .setMoveTo(p.xCoord, p.yCoord, p.zCoord, speed);
    }

    @Override
    public PathEntity getPath() {
        return owner.isInWater() ? waterPath : super.getPath();
    }

    @Override
    public boolean noPath() {
        return owner.isInWater() ? waterPath == null || waterPath.isFinished() : super.noPath();
    }

    @Override
    public void clearPathEntity() {
        waterPath = null;
        super.clearPathEntity();
        if (owner != null) owner.getMoveHelper()
            .setMoveTo(owner.posX, owner.posY, owner.posZ, 0);
    }

    private static long key(int x, int y, int z) {
        return ((long) x & 0x3FFFFFF) << 38 | ((long) z & 0x3FFFFFF) << 12 | y & 0xFFFL;
    }

    private static final class Node {

        final int x, y, z, cost;
        final double score;
        final Node parent;
        boolean closed;

        Node(int x, int y, int z, Node parent, int cost, int gx, int gy, int gz) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.parent = parent;
            this.cost = cost;
            score = cost + Math.abs(x - gx) + Math.abs(y - gy) + Math.abs(z - gz);
        }
    }

    /** Vanilla offsets broad mobs by width/2 instead of the cell center; water nodes already denote centers. */
    private final class CenteredPath extends PathEntity {

        private double finalTolerance;

        CenteredPath(PathPoint[] points) {
            this(points, .8);
        }

        CenteredPath(PathPoint[] points, double finalTolerance) {
            super(points);
            this.finalTolerance = finalTolerance;
        }

        @Override
        public net.minecraft.util.Vec3 getVectorFromIndex(Entity entity, int index) {
            PathPoint p = getPathPointFromIndex(index);
            // Aim just above a submerged step, not asymptotically at its exact collision surface.
            // Tiny upward velocities are zeroed by legacy living-entity travel before crossing that surface.
            return net.minecraft.util.Vec3
                .createVectorHelper(p.xCoord + .5, p.yCoord + (targetHeight == null ? 0 : .1), p.zCoord + .5);
        }
    }
}
