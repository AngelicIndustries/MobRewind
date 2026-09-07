package org.fentanylsolutions.mobrewind.common.entity;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;

/** Versioned head-owned state. In particular, a saved empty chain is not an uninitialized chain. */
final class VoidWormChainIO {

    static NBTTagCompound write(VoidWormChain chain) {
        NBTTagCompound n = new NBTTagCompound();
        n.setInteger("Version", 1);
        n.setInteger("Tails", chain.tailCount());
        NBTTagList list = new NBTTagList();
        for (VoidWormChain.Node node : chain.nodes()) {
            NBTTagCompound part = new NBTTagCompound();
            part.setLong("UUIDMost", node.id.getMostSignificantBits());
            part.setLong("UUIDLeast", node.id.getLeastSignificantBits());
            part.setFloat("Health", node.health());
            part.setDouble("X", node.x);
            part.setDouble("Y", node.y);
            part.setDouble("Z", node.z);
            part.setFloat("Yaw", node.yaw);
            part.setFloat("Pitch", node.pitch);
            part.setFloat("Bank", node.bank);
            part.setInteger("PortalTicks", node.portalTicks);
            part.setBoolean("Positioned", node.positioned);
            part.setBoolean("Severed", node.severed);
            list.appendTag(part);
        }
        n.setTag("Nodes", list);
        return n;
    }

    static VoidWormChain read(NBTTagCompound n) {
        NBTTagList list = n.getTagList("Nodes", 10);
        List<VoidWormChain.Node> nodes = new ArrayList<>();
        for (int i = 0; i < Math.min(list.tagCount(), VoidWormChain.MAX_SEGMENTS); i++) {
            NBTTagCompound part = list.getCompoundTagAt(i);
            UUID id = part.hasKey("UUIDMost", 4) && part.hasKey("UUIDLeast", 4)
                ? new UUID(part.getLong("UUIDMost"), part.getLong("UUIDLeast"))
                : UUID.randomUUID();
            VoidWormChain.Node node = new VoidWormChain.Node(
                id,
                part.hasKey("Health", 99) ? part.getFloat("Health") : VoidWormChain.MAX_HEALTH);
            node.x = part.getDouble("X");
            node.y = part.getDouble("Y");
            node.z = part.getDouble("Z");
            node.positioned = part.getBoolean("Positioned") && Double.isFinite(node.x + node.y + node.z)
                && Math.abs(node.x) <= 29999980
                && Math.abs(node.z) <= 29999980
                && Math.abs(node.y) <= 4096;
            if (!node.positioned) node.x = node.y = node.z = 0;
            node.yaw = VoidWormMath.wrap(part.getFloat("Yaw"));
            node.pitch = VoidWormMath.clamp(part.getFloat("Pitch"), -90, 90);
            node.bank = VoidWormMath.clamp(part.getFloat("Bank"), -60, 60);
            node.portalTicks = Math.max(0, Math.min(1024, part.getInteger("PortalTicks")));
            node.severed = part.getBoolean("Severed") && node.health() <= 0;
            nodes.add(node);
        }
        return VoidWormChain.restore(nodes, n.getInteger("Tails"));
    }

    private VoidWormChainIO() {}
}
