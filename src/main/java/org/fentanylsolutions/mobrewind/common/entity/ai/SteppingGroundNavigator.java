package org.fentanylsolutions.mobrewind.common.entity.ai;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.pathfinding.PathEntity;
import net.minecraft.pathfinding.PathNavigate;
import net.minecraft.pathfinding.PathPoint;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

/** Bounded grounded A* respecting the mob's modern step height rather than legacy's hard-coded one block. */
public final class SteppingGroundNavigator extends PathNavigate {

    public interface CollisionQuery {

        List<AxisAlignedBB> blockCollisions(AxisAlignedBB bounds);
    }

    private List<AxisAlignedBB> collisions(AxisAlignedBB bounds) {
        return mob instanceof CollisionQuery ? ((CollisionQuery) mob).blockCollisions(bounds)
            : world.func_147461_a(bounds);
    }

    private final EntityLiving mob;
    private final World world;
    private final float climbHeight;
    private PathEntity path;
    private double speed;
    private boolean straightShortcuts;
    private boolean surfaceSwimming;
    private int age, lastRequest = -100, gx, gy, gz;
    private static final int[][] NEIGHBORS = { { 1, 0 }, { -1, 0 }, { 0, 1 }, { 0, -1 } };

    public SteppingGroundNavigator(EntityLiving mob, World world) {
        this(mob, world, 0);
    }

    /** Hopping animals can plan a one-block ascent without silently increasing their physical step height. */
    public SteppingGroundNavigator(EntityLiving mob, World world, float climbHeight) {
        super(mob, world);
        this.mob = mob;
        this.world = world;
        this.climbHeight = climbHeight;
        setCanSwim(true);
    }

    /** Opt-in level corridor smoothing, matching native navigation's direct-path simplification. */
    public void setStraightShortcuts(boolean value) {
        straightShortcuts = value;
    }

    /** Deep swimmers follow water-surface waypoints horizontally, not with their submerged feet. */
    public void setSurfaceSwimming(boolean value) {
        surfaceSwimming = value;
    }

    private void shortcut() {
        if (!straightShortcuts || !(path instanceof CenteredPath) || !mob.onGround) return;
        int current = path.getCurrentPathIndex();
        for (int i = Math.min(path.getCurrentPathLength() - 1, current + 6); i > current; i--) {
            Vec3 v = path.getVectorFromIndex(mob, i);
            double dx = v.xCoord - mob.posX, dz = v.zCoord - mob.posZ;
            if (Math.abs(v.yCoord - mob.boundingBox.minY) > .05 || dx * dx + dz * dz > 64) continue;
            if (!collisions(
                mob.boundingBox.getOffsetBoundingBox(0, .001, 0)
                    .addCoord(dx, 0, dz)).isEmpty())
                continue;
            boolean supported = true;
            int steps = Math.max(1, (int) Math.ceil(Math.sqrt(dx * dx + dz * dz) * 2));
            for (int s = 1; s <= steps; s++) {
                AxisAlignedBB feet = mob.boundingBox.getOffsetBoundingBox(dx * s / steps, -.05, dz * s / steps);
                if (collisions(feet).isEmpty()) {
                    supported = false;
                    break;
                }
            }
            if (supported) {
                path.setCurrentPathIndex(i);
                return;
            }
        }
    }

    @Override
    public PathEntity getPathToEntityLiving(Entity e) {
        return getPathToXYZ(e.posX, e.boundingBox.minY, e.posZ);
    }

    @Override
    public PathEntity getPathToXYZ(double x, double y, double z) {
        if (mob.isInWater()) return super.getPathToXYZ(x, y, z);
        int tx = MathHelper.floor_double(x), ty = MathHelper.floor_double(y), tz = MathHelper.floor_double(z);
        if (mob.ticksExisted - lastRequest < 10 && tx == gx
            && ty == gy
            && tz == gz
            && path != null
            && !path.isFinished()) return path;
        lastRequest = mob.ticksExisted;
        gx = tx;
        gy = ty;
        gz = tz;
        Node start = new Node(
            MathHelper.floor_double(mob.posX),
            MathHelper.floor_double(mob.boundingBox.minY + .01),
            MathHelper.floor_double(mob.posZ),
            null,
            0,
            tx,
            ty,
            tz);
        PriorityQueue<Node> open = new PriorityQueue<>((a, b) -> Double.compare(a.score, b.score));
        Map<Long, Node> seen = new HashMap<>();
        open.add(start);
        seen.put(key(start.x, start.y, start.z), start);
        for (int count = 0; count < 768 && !open.isEmpty(); count++) {
            Node n = open.poll();
            if (n.closed) continue;
            n.closed = true;
            if (n.x == tx && n.z == tz && Math.abs(n.y - ty) <= 1) {
                List<PathPoint> result = new ArrayList<>();
                while (n.parent != null) {
                    result.add(new PathPoint(n.x, n.y, n.z));
                    n = n.parent;
                }
                if (result.isEmpty()) result.add(new PathPoint(tx, ty, tz));
                Collections.reverse(result);
                return new CenteredPath(result.toArray(new PathPoint[result.size()]));
            }
            for (int[] dir : NEIGHBORS) {
                int nx = n.x + dir[0], nz = n.z + dir[1];
                if (Math.abs(nx - start.x) > 32 || Math.abs(nz - start.z) > 32) continue;
                int ny = Integer.MIN_VALUE;
                for (int dy = 0; dy <= Math.min(3, (int) (climbHeight > 0 ? climbHeight : mob.stepHeight)); dy++)
                    if (standable(nx, n.y + dy, nz) && clearStep(n.x, n.y, n.z, nx, n.y + dy, nz)) {
                        ny = n.y + dy;
                        break;
                    }
                if (ny == Integer.MIN_VALUE) for (int dy = 1; dy <= 3; dy++)
                    if (standable(nx, n.y - dy, nz) && clearStep(n.x, n.y, n.z, nx, n.y - dy, nz)) {
                        ny = n.y - dy;
                        break;
                    }
                if (ny == Integer.MIN_VALUE || Math.abs(ny - start.y) > 16) continue;
                double cost = n.cost + 1 + Math.abs(ny - n.y) * .25;
                long key = key(nx, ny, nz);
                Node old = seen.get(key);
                if (old != null && old.cost <= cost) continue;
                Node next = new Node(nx, ny, nz, n, cost, tx, ty, tz);
                seen.put(key, next);
                open.add(next);
            }
        }
        return super.getPathToXYZ(x, y, z);
    }

    private AxisAlignedBB box(int x, int y, int z) {
        double h = mob.width * .5;
        return AxisAlignedBB.getBoundingBox(x + .5 - h, y + .001, z + .5 - h, x + .5 + h, y + mob.height, z + .5 + h);
    }

    private boolean standable(int x, int y, int z) {
        if (y < 1 || y > 253
            || !world.blockExists(x, y, z)
            || world.getBlock(x, y, z)
                .getMaterial()
                .isLiquid())
            return false;
        AxisAlignedBB b = box(x, y, z);
        return collisions(b).isEmpty() && !collisions(b.getOffsetBoundingBox(0, -.05, 0)).isEmpty();
    }

    private boolean clearStep(int x, int y, int z, int nx, int ny, int nz) {
        int top = Math.max(y, ny);
        return collisions(box(x, y, z).addCoord(0, top - y, 0)).isEmpty()
            && collisions(box(nx, ny, nz).addCoord(0, top - ny, 0)).isEmpty()
            && collisions(box(x, top, z).addCoord(nx - x, 0, nz - z)).isEmpty();
    }

    @Override
    public boolean setPath(PathEntity path, double speed) {
        if (this.path != path) age = 0;
        this.path = path;
        this.speed = speed;
        return path != null && !path.isFinished();
    }

    @Override
    public void onUpdateNavigation() {
        if (noPath()) return;
        if (++age > 200) {
            clearPathEntity();
            return;
        }
        shortcut();
        Vec3 p = path.getPosition(mob);
        double dx = p.xCoord - mob.posX, dz = p.zCoord - mob.posZ;
        int px = MathHelper.floor_double(p.xCoord), py = MathHelper.floor_double(p.yCoord) - 1,
            pz = MathHelper.floor_double(p.zCoord);
        boolean waterNode = surfaceSwimming && mob.isInWater()
            && world.blockExists(px, py, pz)
            && world.getBlock(px, py, pz)
                .getMaterial() == net.minecraft.block.material.Material.water;
        if (dx * dx + dz * dz < (waterNode ? mob.width * mob.width : .16)
            && (waterNode || Math.abs(p.yCoord - mob.boundingBox.minY) < .6)) {
            path.incrementPathIndex();
            age = 0;
            if (noPath()) return;
            p = path.getPosition(mob);
        }
        mob.getMoveHelper()
            .setMoveTo(p.xCoord, p.yCoord, p.zCoord, speed);
    }

    @Override
    public boolean noPath() {
        return path == null || path.isFinished();
    }

    @Override
    public PathEntity getPath() {
        return path;
    }

    @Override
    public void clearPathEntity() {
        path = null;
        super.clearPathEntity();
    }

    @Override
    public void setSpeed(double speed) {
        this.speed = speed;
    }

    private static long key(int x, int y, int z) {
        return ((long) x & 0x3ffffffL) << 38 | ((long) z & 0x3ffffffL) << 12 | (y & 0xfff);
    }

    private static final class Node {

        final int x, y, z;
        final Node parent;
        final double cost, score;
        boolean closed;

        Node(int x, int y, int z, Node parent, double cost, int gx, int gy, int gz) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.parent = parent;
            this.cost = cost;
            score = cost + Math.abs(gx - x) + Math.abs(gz - z) + Math.abs(gy - y) * .25;
        }
    }

    private static final class CenteredPath extends PathEntity {

        CenteredPath(PathPoint[] points) {
            super(points);
        }

        @Override
        public Vec3 getVectorFromIndex(Entity e, int i) {
            PathPoint p = getPathPointFromIndex(i);
            return Vec3.createVectorHelper(p.xCoord + .5, p.yCoord, p.zCoord + .5);
        }
    }
}
