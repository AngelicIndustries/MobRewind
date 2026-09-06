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

/** Bounded full-body water/lava/ground paths. One path survives crossing the fluid surface. */
public final class AmphibiousPathNavigator extends PathNavigate {

    private final EntityLiving owner;
    private final World world;
    private PathEntity waterPath;
    private double speed;
    private int lastRequest = -100, lastX, lastY, lastZ, pathAge;

    public AmphibiousPathNavigator(EntityLiving owner, World world) {
        super(owner, world);
        this.owner = owner;
        this.world = world;
        setAvoidsWater(false);
        setCanSwim(true);
    }

    @Override
    public PathEntity getPathToEntityLiving(Entity target) {
        return getPathToXYZ(target.posX, target.posY, target.posZ);
    }

    @Override
    public PathEntity getPathToXYZ(double x, double y, double z) {
        int gx = MathHelper.floor_double(x), gy = MathHelper.floor_double(y), gz = MathHelper.floor_double(z);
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
        PriorityQueue<Node> open = new PriorityQueue<>((a, b) -> Double.compare(a.score, b.score));
        Map<Long, Node> visited = new HashMap<>();
        open.add(start);
        visited.put(key(start.x, start.y, start.z), start);
        int[][] neighbors = { { 1, 0, 0 }, { -1, 0, 0 }, { 0, 0, 1 }, { 0, 0, -1 }, { 0, 1, 0 }, { 0, -1, 0 },
            { 1, 1, 0 }, { -1, 1, 0 }, { 0, 1, 1 }, { 0, 1, -1 }, { 1, -1, 0 }, { -1, -1, 0 }, { 0, -1, 1 },
            { 0, -1, -1 } };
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
                    || !clearWater(nx, ny, nz)
                    || !transition(n.x, n.y, n.z, nx, ny, nz)) continue;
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
        if (y < 1 || y > 254 || !world.blockExists(x, y, z) || !supported(x, y, z)) return false;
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

    public boolean isFluid(int x, int y, int z) {
        Material m = world.getBlock(x, y, z)
            .getMaterial();
        return m == Material.water || m == Material.lava;
    }

    private boolean supported(int x, int y, int z) {
        return isFluid(x, y, z) || (world.isAirBlock(x, y, z)
            && (World.doesBlockHaveSolidTopSurface(world, x, y - 1, z) || isFluid(x, y - 1, z)));
    }

    private boolean transition(int x, int y, int z, int nx, int ny, int nz) {
        if (nx == x && nz == z && !isFluid(x, y, z) && !isFluid(nx, ny, nz)) return false;
        // Step up before crossing the riser, down after clearing it. Full-body collision, not point rays.
        double half = owner.width * .5, high = Math.max(y, ny);
        AxisAlignedBB sweep = AxisAlignedBB.getBoundingBox(
            Math.min(x, nx) + .5 - half,
            high + .01,
            Math.min(z, nz) + .5 - half,
            Math.max(x, nx) + .5 + half,
            high + owner.height,
            Math.max(z, nz) + .5 + half);
        return world.getCollidingBoundingBoxes(owner, sweep)
            .isEmpty();
    }

    private boolean clearSegment(double x, double y, double z, double tx, double ty, double tz) {
        double dx = tx - x, dy = ty - y, dz = tz - z;
        int steps = (int) Math.ceil(Math.sqrt(dx * dx + dy * dy + dz * dz) * 2);
        if (steps > 80) return false;
        for (int i = 1; i <= steps; i++) if (!clearWater(
            MathHelper.floor_double(x + dx * i / steps),
            MathHelper.floor_double(y + dy * i / steps),
            MathHelper.floor_double(z + dz * i / steps))) return false;
        return true;
    }

    @Override
    public boolean setPath(PathEntity path, double speed) {
        if (waterPath != path) pathAge = 0;
        waterPath = path;
        this.speed = speed;
        return path != null && !path.isFinished();
    }

    @Override
    public void onUpdateNavigation() {
        if (waterPath == null || waterPath.isFinished()) return;
        if (++pathAge > 200) {
            clearPathEntity();
            return;
        }
        net.minecraft.util.Vec3 p = waterPath.getPosition(owner);
        if (owner.getDistanceSq(p.xCoord, p.yCoord, p.zCoord) < .25) {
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
        return waterPath;
    }

    @Override
    public boolean noPath() {
        return waterPath == null || waterPath.isFinished();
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
    private static final class CenteredPath extends PathEntity {

        CenteredPath(PathPoint[] points) {
            super(points);
        }

        @Override
        public net.minecraft.util.Vec3 getVectorFromIndex(Entity entity, int index) {
            PathPoint p = getPathPointFromIndex(index);
            return net.minecraft.util.Vec3.createVectorHelper(p.xCoord + .5, p.yCoord, p.zCoord + .5);
        }
    }
}
