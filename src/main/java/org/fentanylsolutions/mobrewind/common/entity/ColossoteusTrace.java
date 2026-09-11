package org.fentanylsolutions.mobrewind.common.entity;

import java.util.Locale;

import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.pathfinding.PathEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;

import org.fentanylsolutions.mobrewind.MobRewind;
import org.fentanylsolutions.mobrewind.config.DebugConfig;

/** Read-only session diagnostics. Naming a single subject opts it in on both sides; no global AI logging. */
public final class ColossoteusTrace {

    public static final String NAME = "ColossTrace";
    private final EntityColossoteus mob;
    private long lastTickNanos, lastFrameNanos;

    public ColossoteusTrace(EntityColossoteus mob) {
        this.mob = mob;
    }

    public static boolean matches(String name) {
        return NAME.equals(name);
    }

    public boolean enabled() {
        return mob.hasCustomNameTag() && matches(mob.getCustomNameTag()) || (mob.worldObj.isRemote
            ? mob.getDataWatcher()
                .getWatchableObjectByte(26) != 0
            : DebugConfig.colossoteusTraceAll || matchesUuid(
                mob.getUniqueID()
                    .toString(),
                DebugConfig.colossoteusTraceUuid));
    }

    public static boolean matchesUuid(String actual, String configured) {
        return actual != null && configured != null && !configured.isEmpty() && actual.equalsIgnoreCase(configured);
    }

    public void event(String event, String detail) {
        if (!enabled()) return;
        MobRewind.LOG.info(
            "[COLOSS-SESSION] side={} event={} id={} uuid={} tick={} worldTick={} ms={} {}",
            mob.worldObj.isRemote ? "C" : "S",
            event,
            mob.getEntityId(),
            mob.getUniqueID(),
            mob.ticksExisted,
            mob.worldObj.getTotalWorldTime(),
            System.currentTimeMillis(),
            detail);
    }

    public static String point(double x, double y, double z) {
        return String.format(Locale.ROOT, "%.4f,%.4f,%.4f", x, y, z);
    }

    public String subject(Entity entity) {
        if (entity == null) return "none";
        return entity.getEntityId() + ":"
            + entity.getClass()
                .getSimpleName()
            + "@"
            + point(entity.posX, entity.posY, entity.posZ)
            + ":distance="
            + Math.sqrt(mob.getDistanceSqToEntity(entity))
            + ":wet="
            + entity.isInWater()
            + ":alive="
            + entity.isEntityAlive()
            + (entity instanceof EntityPlayer ? ":creative=" + ((EntityPlayer) entity).capabilities.isCreativeMode
                + ":boat="
                + (ColossoteusBoatCombat.boat((EntityPlayer) entity) == null ? "none"
                    : ColossoteusBoatCombat.boat((EntityPlayer) entity)
                        .getEntityId())
                : "");
    }

    public void tick(String combat) {
        if (!enabled()) return;
        long now = System.nanoTime();
        double elapsed = lastTickNanos == 0 ? 0 : (now - lastTickNanos) / 1E6;
        lastTickNanos = now;
        event(
            "TICK",
            "dtMs=" + elapsed
                + " pos="
                + point(mob.posX, mob.posY, mob.posZ)
                + " step="
                + point(mob.posX - mob.prevPosX, mob.posY - mob.prevPosY, mob.posZ - mob.prevPosZ)
                + " motion="
                + point(mob.motionX, mob.motionY, mob.motionZ)
                + " yaw="
                + mob.rotationYaw
                + " dYaw="
                + MathHelper.wrapAngleTo180_float(mob.rotationYaw - mob.prevRotationYaw)
                + " pitch="
                + mob.rotationPitch
                + " dPitch="
                + (mob.rotationPitch - mob.prevRotationPitch)
                + " bodyYaw="
                + mob.renderYawOffset
                + " headYaw="
                + mob.rotationYawHead
                + " wet="
                + mob.isInWater()
                + " ground="
                + mob.onGround
                + " collided="
                + mob.isCollidedHorizontally
                + ","
                + mob.isCollidedVertically
                + " hp="
                + mob.getHealth()
                + " hurt="
                + mob.hurtResistantTime
                + " noAI="
                + mob.isNoAI()
                + " action="
                + mob.getActionAnimation()
                + " "
                + combat);
        if (!mob.worldObj.isRemote) {
            event(
                "CONTROL",
                mob.mover()
                    .diagnosticState() + " "
                    + mob.brain()
                        .diagnosticState());
            if (mob.ticksExisted % 5 == 0) {
                EntityLivingBase target = mob.getAttackTarget();
                event("TARGET", subject(target) + " sight=" + (target != null && mob.canEntityBeSeen(target)));
                for (Object value : mob.worldObj.playerEntities) event("PLAYER", subject((Entity) value));
                int arrows = 0;
                for (Object value : mob.worldObj
                    .getEntitiesWithinAABB(EntityArrow.class, mob.boundingBox.expand(40, 24, 40))) {
                    EntityArrow arrow = (EntityArrow) value;
                    if (arrow.getDistanceSq(arrow.prevPosX, arrow.prevPosY, arrow.prevPosZ) < .0001) continue;
                    event(
                        "ARROW_NEAR",
                        subject(arrow) + " motion="
                            + point(arrow.motionX, arrow.motionY, arrow.motionZ)
                            + " shooter="
                            + subject(arrow.shootingEntity));
                    if (++arrows == 16) break;
                }
                PathEntity path = mob.getNavigator()
                    .getPath();
                event(
                    "PATH",
                    path == null ? "none"
                        : "index=" + path.getCurrentPathIndex()
                            + "/"
                            + path.getCurrentPathLength()
                            + " finished="
                            + path.isFinished()
                            + " end="
                            + path.getFinalPathPoint());
            }
        }
        if (mob.ticksExisted % 5 == 0) {
            StringBuilder parts = new StringBuilder();
            for (EntityColossoteusPart part : mob.getBodyParts()) {
                if (!part.canBeCollidedWith()) continue;
                AxisAlignedBB b = part.boundingBox;
                double x = (b.minX + b.maxX) * .5, z = (b.minZ + b.maxZ) * .5;
                parts.append(' ')
                    .append(part.field_146032_b)
                    .append("=[")
                    .append(point(b.minX, b.minY, b.minZ))
                    .append("..")
                    .append(point(b.maxX, b.maxY, b.maxZ))
                    .append("]water=")
                    .append(water(x, b.minY + .05, z))
                    .append(',')
                    .append(water(x, (b.minY + b.maxY) * .5, z))
                    .append(',')
                    .append(water(x, b.maxY, z));
            }
            event("BODY", parts.toString());
        }
    }

    private boolean water(double x, double y, double z) {
        int bx = MathHelper.floor_double(x), by = MathHelper.floor_double(y), bz = MathHelper.floor_double(z);
        return mob.worldObj.blockExists(bx, by, bz) && mob.worldObj.getBlock(bx, by, bz)
            .getMaterial() == Material.water;
    }

    public void frame(double x, double y, double z, float yaw, float partial) {
        if (!enabled()) return;
        long now = System.nanoTime();
        if (now - lastFrameNanos < 100_000_000L) return; // At most ten samples/sec, not every rendered frame.
        double elapsed = lastFrameNanos == 0 ? 0 : (now - lastFrameNanos) / 1E6;
        lastFrameNanos = now;
        event(
            "FRAME",
            "dtMs=" + elapsed
                + " partial="
                + partial
                + " cameraRelative="
                + point(x, y, z)
                + " renderedYaw="
                + yaw
                + " previousYaw="
                + mob.prevRotationYaw
                + " currentYaw="
                + mob.rotationYaw
                + " previous="
                + point(mob.lastTickPosX, mob.lastTickPosY, mob.lastTickPosZ)
                + " current="
                + point(mob.posX, mob.posY, mob.posZ));
    }
}
