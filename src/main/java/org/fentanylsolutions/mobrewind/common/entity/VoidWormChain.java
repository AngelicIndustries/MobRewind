package org.fentanylsolutions.mobrewind.common.entity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * The head's biological segments, not a list of independently saved entity links. Missing render/hitbox projections
 * cannot regrow segments. A split is planned without mutation and committed only after its new head is accepted.
 */
final class VoidWormChain {

    static final int MAX_SEGMENTS = 64;
    static final float MAX_HEALTH = 30;

    static final class Node {

        final UUID id;
        private float health;
        private float scale;
        private boolean tail;
        double x, y, z;
        float yaw, pitch, bank;
        int portalTicks;
        boolean positioned;
        boolean severed;

        Node(UUID id, float health) {
            this.id = id == null ? UUID.randomUUID() : id;
            this.health = validHealth(health);
        }

        float health() {
            return health;
        }

        float scale() {
            return scale;
        }

        boolean tail() {
            return tail;
        }

        Node copy() {
            Node n = new Node(id, health);
            n.scale = scale;
            n.tail = tail;
            n.x = x;
            n.y = y;
            n.z = z;
            n.yaw = yaw;
            n.pitch = pitch;
            n.bank = bank;
            n.portalTicks = portalTicks;
            n.positioned = positioned;
            n.severed = severed;
            return n;
        }
    }

    static final class Split {

        final UUID cut;
        final int index;
        final VoidWormChain descendants;
        private final VoidWormChain owner;
        private final long revision;
        private boolean committed;

        private Split(VoidWormChain owner, int index) {
            this.owner = owner;
            this.revision = owner.revision;
            this.index = index;
            this.cut = owner.get(index).id;
            this.descendants = restore(owner.nodes.subList(index + 1, owner.size()), owner.tailCount);
        }
    }

    private final List<Node> nodes = new ArrayList<>();
    private int tailCount;
    private long revision;

    static VoidWormChain create(int count, int tails) {
        VoidWormChain c = new VoidWormChain();
        c.tailCount = Math.max(0, Math.min(4, tails));
        for (int i = 0; i < Math.max(0, Math.min(MAX_SEGMENTS, count)); i++)
            c.nodes.add(new Node(UUID.randomUUID(), MAX_HEALTH));
        c.rescale();
        return c;
    }

    static VoidWormChain restore(List<Node> saved, int tails) {
        VoidWormChain c = new VoidWormChain();
        c.tailCount = Math.max(0, Math.min(4, tails));
        Set<UUID> seen = new HashSet<>();
        for (Node n : saved) {
            if (c.size() >= MAX_SEGMENTS) break;
            if (n != null && seen.add(n.id)) c.nodes.add(n.copy());
        }
        c.rescale();
        return c;
    }

    int size() {
        return nodes.size();
    }

    int tailCount() {
        return tailCount;
    }

    Node get(int index) {
        return nodes.get(index);
    }

    List<Node> nodes() {
        return Collections.unmodifiableList(nodes);
    }

    int indexOf(UUID id) {
        if (id != null) for (int i = 0; i < size(); i++) if (id.equals(get(i).id)) return i;
        return -1;
    }

    boolean contains(Node node) {
        int i = node == null ? -1 : indexOf(node.id);
        return i >= 0 && get(i) == node;
    }

    boolean setHealth(Node node, float health) {
        if (!contains(node)) return false;
        float h = validHealth(health);
        if (node.health != h) {
            node.health = h;
            revision++;
        }
        return true;
    }

    void regenerate() {
        for (Node n : nodes) if (n.health > 0 && n.health < MAX_HEALTH) {
            n.health = Math.min(MAX_HEALTH, n.health + 1);
            revision++;
        }
    }

    boolean sever(Node node) {
        if (!contains(node) || node.health > 0 || node.severed) return false;
        node.severed = true;
        revision++;
        return true;
    }

    Split planSplit(Node cut) {
        if (!contains(cut) || cut.health > 0) return null;
        return new Split(this, indexOf(cut.id));
    }

    boolean isFresh(Split split) {
        return split != null && split.owner == this
            && !split.committed
            && revision == split.revision
            && split.index < size()
            && split.cut.equals(get(split.index).id)
            && get(split.index).health <= 0;
    }

    boolean commit(Split split) {
        if (!isFresh(split)) return false;
        nodes.subList(split.index, size())
            .clear();
        rescale();
        revision++;
        split.committed = true;
        return true;
    }

    private void rescale() {
        for (int i = 0; i < size(); i++) {
            Node n = get(i);
            n.tail = i >= size() - Math.min(tailCount, size());
            n.scale = (1 + i / (float) size() * .5F) * (n.tail ? .85F : 1);
        }
    }

    private static float validHealth(float h) {
        return Float.isFinite(h) ? Math.max(0, Math.min(MAX_HEALTH, h)) : MAX_HEALTH;
    }
}
