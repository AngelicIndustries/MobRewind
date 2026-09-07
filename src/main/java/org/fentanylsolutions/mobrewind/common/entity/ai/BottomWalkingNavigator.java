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
import net.minecraft.world.World;

/** Bounded amphibious floor graph. No unsupported vertical waypoints that a bottom-walker cannot reach. */
public final class BottomWalkingNavigator extends PathNavigate {

    private final EntityLiving owner;
    private final World world;
    private PathEntity bottomPath;
    private double speed;
    private int age, requestTick = -100, destX, destY, destZ;

    public BottomWalkingNavigator(EntityLiving e, World w) {
        super(e, w);
        owner = e;
        world = w;
        setAvoidsWater(false);
        setCanSwim(true);
    }

    private static long key(int x, int y, int z) {
        return ((long) x & 0x3ffffff) << 38 | ((long) z & 0x3ffffff) << 12 | y & 0xfff;
    }

    private static final class Node {

        final int x, y, z;
        final Node parent;
        final double cost, score;

        Node(int x, int y, int z, Node p, double cost, int gx, int gy, int gz) {
            this.x = x;
            this.y = y;
            this.z = z;
            parent = p;
            this.cost = cost;
            score = cost + Math.abs(gx - x) + Math.abs(gz - z) + Math.abs(gy - y) * .25;
        }
    }

    private int floor(int x, int y, int z) {
        if (!world.blockExists(x, y, z)) return -1;
        for (int foot = Math.min(254, y + 1); foot >= Math.max(1, y - 3); foot--) {
            double half = owner.width * .5;
            AxisAlignedBB box = AxisAlignedBB.getBoundingBox(
                x + .5 - half,
                foot + .001,
                z + .5 - half,
                x + .5 + half,
                foot + owner.height,
                z + .5 + half);
            if (world.getCollidingBoundingBoxes(owner, box)
                .isEmpty()
                && !world
                    .func_147461_a(
                        AxisAlignedBB.getBoundingBox(box.minX, foot - .02, box.minZ, box.maxX, foot + .001, box.maxZ))
                    .isEmpty())
                return foot;
        }
        return -1;
    }

    @Override
    public PathEntity getPathToXYZ(double x, double y, double z) {
        if (!owner.isInWater()) return super.getPathToXYZ(x, y, z);
        int gx = MathHelper.floor_double(x), gy = MathHelper.floor_double(y), gz = MathHelper.floor_double(z);
        if (bottomPath != null && !bottomPath.isFinished()
            && gx == destX
            && gy == destY
            && gz == destZ
            && owner.ticksExisted - requestTick < 20) return bottomPath;
        destX = gx;
        destY = gy;
        destZ = gz;
        requestTick = owner.ticksExisted;
        int sx = MathHelper.floor_double(owner.posX), sy = MathHelper.floor_double(owner.boundingBox.minY + .01),
            sz = MathHelper.floor_double(owner.posZ);
        int goalY = floor(gx, gy, gz);
        if (goalY < 0) return null;
        Node start = new Node(sx, sy, sz, null, 0, gx, goalY, gz);
        PriorityQueue<Node> open = new PriorityQueue<>((a, b) -> Double.compare(a.score, b.score));
        Map<Long, Double> best = new HashMap<>();
        open.add(start);
        best.put(key(sx, sy, sz), 0D);
        int[][] directions = { { 1, 0 }, { -1, 0 }, { 0, 1 }, { 0, -1 } };
        for (int checked = 0; checked < 512 && !open.isEmpty(); checked++) {
            Node n = open.poll();
            if (n.cost > best.get(key(n.x, n.y, n.z))) continue;
            if (n.x == gx && n.z == gz) {
                List<PathPoint> points = new ArrayList<>();
                while (n.parent != null) {
                    points.add(new PathPoint(n.x, n.y, n.z));
                    n = n.parent;
                }
                Collections.reverse(points);
                if (points.isEmpty()) points.add(new PathPoint(gx, goalY, gz));
                return new PathEntity(points.toArray(new PathPoint[points.size()]));
            }
            for (int[] d : directions) {
                int nx = n.x + d[0], nz = n.z + d[1], ny = floor(nx, n.y, nz);
                if (ny < 0 || Math.abs(nx - sx) > 24 || Math.abs(nz - sz) > 24) continue;
                double cost = n.cost + 1 + Math.abs(ny - n.y) * .25;
                long key = key(nx, ny, nz);
                Double old = best.get(key);
                if (old != null && old <= cost) continue;
                best.put(key, cost);
                open.add(new Node(nx, ny, nz, n, cost, gx, goalY, gz));
            }
        }
        return null;
    }

    @Override
    public PathEntity getPathToEntityLiving(Entity target) {
        return owner.isInWater() ? getPathToXYZ(target.posX, target.posY, target.posZ)
            : super.getPathToEntityLiving(target);
    }

    @Override
    public boolean tryMoveToEntityLiving(Entity target, double speed) {
        return setPath(getPathToEntityLiving(target), speed);
    }

    @Override
    public boolean setPath(PathEntity path, double speed) {
        if (!owner.isInWater()) {
            bottomPath = null;
            return super.setPath(path, speed);
        }
        if (path == null || path.isFinished()) {
            clearPathEntity();
            return false;
        }
        if (bottomPath != path) age = 0;
        bottomPath = path;
        this.speed = speed;
        return true;
    }

    @Override
    public void onUpdateNavigation() {
        if (!owner.isInWater()) {
            bottomPath = null;
            super.onUpdateNavigation();
            return;
        }
        if (bottomPath == null || bottomPath.isFinished()) return;
        if (++age > 600) {
            clearPathEntity();
            return;
        }
        PathPoint p = bottomPath.getPathPointFromIndex(bottomPath.getCurrentPathIndex());
        double dx = p.xCoord + .5 - owner.posX, dz = p.zCoord + .5 - owner.posZ;
        if (dx * dx + dz * dz < .12 && Math.abs(owner.posY - p.yCoord) < .65) {
            bottomPath.incrementPathIndex();
            if (bottomPath.isFinished()) {
                clearPathEntity();
                return;
            }
            p = bottomPath.getPathPointFromIndex(bottomPath.getCurrentPathIndex());
        }
        owner.getMoveHelper()
            .setMoveTo(p.xCoord + .5, p.yCoord, p.zCoord + .5, speed);
    }

    @Override
    public void clearPathEntity() {
        bottomPath = null;
        super.clearPathEntity();
    }

    @Override
    public boolean noPath() {
        return owner.isInWater() ? bottomPath == null || bottomPath.isFinished() : super.noPath();
    }

    @Override
    public PathEntity getPath() {
        return owner.isInWater() ? bottomPath : super.getPath();
    }

    @Override
    public void setSpeed(double speed) {
        this.speed = speed;
        super.setSpeed(speed);
    }
}
