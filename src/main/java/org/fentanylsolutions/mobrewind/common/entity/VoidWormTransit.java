package org.fentanylsolutions.mobrewind.common.entity;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.Vec3;

/** Saved, bounded head/segment portal choreography. No delayed callback retains an independently saved entity. */
final class VoidWormTransit {

    final Vec3 from, to;
    private int elapsed;

    VoidWormTransit(Vec3 from, Vec3 to) {
        this.from = from;
        this.to = to;
    }

    void advance() {
        elapsed = Math.min(400, elapsed + 1);
    }

    int headTicks() {
        return Math.max(0, 10 - elapsed);
    }

    boolean headExited() {
        return elapsed >= 8;
    }

    int segmentAge(int index) {
        return elapsed - index * 5;
    }

    int segmentTicks(int index) {
        int age = segmentAge(index);
        return age < 0 ? 0 : Math.max(0, 10 - age);
    }

    boolean segmentExited(int index) {
        return segmentAge(index) >= 5;
    }

    boolean finished(int count) {
        return elapsed >= duration(count);
    }

    static int duration(int count) {
        return Math.max(10, (Math.max(0, Math.min(VoidWormChain.MAX_SEGMENTS, count)) - 1) * 5 + 10);
    }

    NBTTagCompound write() {
        NBTTagCompound n = new NBTTagCompound();
        n.setInteger("Elapsed", elapsed);
        n.setDouble("FromX", from.xCoord);
        n.setDouble("FromY", from.yCoord);
        n.setDouble("FromZ", from.zCoord);
        n.setDouble("ToX", to.xCoord);
        n.setDouble("ToY", to.yCoord);
        n.setDouble("ToZ", to.zCoord);
        return n;
    }

    static VoidWormTransit read(NBTTagCompound n) {
        if (!n.hasKey("ToX", 99)) return null;
        Vec3 from = Vec3.createVectorHelper(n.getDouble("FromX"), n.getDouble("FromY"), n.getDouble("FromZ"));
        Vec3 to = Vec3.createVectorHelper(n.getDouble("ToX"), n.getDouble("ToY"), n.getDouble("ToZ"));
        if (!valid(from) || !valid(to)) return null;
        VoidWormTransit t = new VoidWormTransit(from, to);
        t.elapsed = Math.max(0, Math.min(400, n.getInteger("Elapsed")));
        return t;
    }

    private static boolean valid(Vec3 v) {
        return Double.isFinite(v.xCoord + v.yCoord + v.zCoord) && Math.abs(v.xCoord) <= 29999980
            && Math.abs(v.zCoord) <= 29999980
            && v.yCoord >= 0
            && v.yCoord <= 4096;
    }
}
