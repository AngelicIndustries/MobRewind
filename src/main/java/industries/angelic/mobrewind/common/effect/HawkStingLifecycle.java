package industries.angelic.mobrewind.common.effect;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.EnumCreatureAttribute;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.world.WorldServer;
import net.minecraftforge.event.entity.living.LivingEvent;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import industries.angelic.mobrewind.common.entity.Entities;
import industries.angelic.mobrewind.common.entity.EntityTarantulaHawk;

/** Save-owned burial state is reversible after cure, interruption, expiry or reload. */
public final class HawkStingLifecycle {

    private static final String KEY = "MobRewindHawkBurial";
    private final java.util.Map<EntityLivingBase, EffectState> observed = new java.util.WeakHashMap<>();

    private static final class EffectState {

        final PotionEffect effect;
        final int amplifier, duration;

        EffectState(PotionEffect p) {
            effect = p;
            amplifier = p.getAmplifier();
            duration = p.getDuration();
        }
    }

    public static boolean stung(EntityLivingBase e) {
        return ModEffects.DEBILITATING_STING != null && e.getCreatureAttribute() == EnumCreatureAttribute.ARTHROPOD
            && e.isPotionActive(ModEffects.DEBILITATING_STING);
    }

    public static boolean buried(EntityLivingBase e) {
        return stung(e) && e.getEntityData()
            .hasKey(KEY, 10);
    }

    public static void beginBurial(EntityLivingBase e, EntityTarantulaHawk parent) {
        if (e.worldObj.isRemote || !stung(e)) return;
        if (!e.getEntityData()
            .hasKey(KEY, 10)) {
            NBTTagCompound n = new NBTTagCompound();
            n.setDouble("X", e.posX);
            n.setDouble("Y", e.posY);
            n.setDouble("Z", e.posZ);
            n.setBoolean("PreviousNoClip", e.noClip);
            n.setString(
                "Parent",
                parent.getUniqueID()
                    .toString());
            e.getEntityData()
                .setTag(KEY, n);
        }
        e.noClip = true;
        e.motionX = e.motionY = e.motionZ = 0;
    }

    public static void releaseBurial(EntityLivingBase e) {
        if (e.worldObj.isRemote || !e.getEntityData()
            .hasKey(KEY, 10)) return;
        NBTTagCompound n = e.getEntityData()
            .getCompoundTag(KEY);
        e.getEntityData()
            .removeTag(KEY);
        e.noClip = n.getBoolean("PreviousNoClip");
        e.motionX = e.motionY = e.motionZ = 0;
        e.fallDistance = 0;
        if (e.noClip || !e.isEntityAlive()) return;
        double x = n.getDouble("X"), y = n.getDouble("Y"), z = n.getDouble("Z");
        if (!Double.isFinite(x + y + z) || Math.abs(x) > 29999980 || Math.abs(z) > 29999980) return;
        // Prefer its own pre-burial position, then a tiny loaded surface neighborhood if terrain changed.
        for (int dy = 0; dy <= 5; dy++) for (int radius = 0; radius <= 2; radius++)
            for (int dx = -radius; dx <= radius; dx++) for (int dz = -radius; dz <= radius; dz++) {
                if (Math.max(Math.abs(dx), Math.abs(dz)) != radius) continue;
                AxisAlignedBB box = e.boundingBox
                    .getOffsetBoundingBox(x + dx - e.posX, y + dy - e.posY, z + dz - e.posZ);
                if (!clear(e, box)) continue;
                e.setPositionAndUpdate(x + dx, y + dy, z + dz);
                e.velocityChanged = true;
                return;
            }
    }

    private static boolean clear(EntityLivingBase e, AxisAlignedBB b) {
        return b.minY >= 0 && b.maxY < e.worldObj.getActualHeight()
            && e.worldObj.checkChunksExist(
                MathHelper.floor_double(b.minX),
                MathHelper.floor_double(b.minY),
                MathHelper.floor_double(b.minZ),
                MathHelper.floor_double(b.maxX),
                MathHelper.floor_double(b.maxY),
                MathHelper.floor_double(b.maxZ))
            && e.worldObj.func_147461_a(b)
                .isEmpty()
            && !e.worldObj.isAnyLiquid(b);
    }

    public static void sync(EntityLivingBase e, PotionEffect effect) {
        if (e.worldObj instanceof WorldServer) ((WorldServer) e.worldObj).getEntityTracker()
            .func_151248_b(e, new net.minecraft.network.play.server.S1DPacketEntityEffect(e.getEntityId(), effect));
    }

    @SubscribeEvent
    public void tick(LivingEvent.LivingUpdateEvent event) {
        EntityLivingBase e = event.entityLiving;
        if (e.worldObj.isRemote) return;
        PotionEffect effect = ModEffects.DEBILITATING_STING == null ? null
            : e.getActivePotionEffect(ModEffects.DEBILITATING_STING);
        EffectState previous = observed.get(e);
        if (effect != null) {
            if (previous == null || previous.effect != effect
                || previous.amplifier != effect.getAmplifier()
                || effect.getDuration() > previous.duration) sync(e, effect);
            observed.put(e, new EffectState(effect));
        } else if (previous != null) {
            observed.remove(e);
            if (e.worldObj instanceof WorldServer) ((WorldServer) e.worldObj).getEntityTracker()
                .func_151248_b(
                    e,
                    new net.minecraft.network.play.server.S1EPacketRemoveEntityEffect(
                        e.getEntityId(),
                        previous.effect));
        }
        NBTTagCompound data = Entities.existingData(e);
        if (data != null && data.hasKey(KEY, 10)) {
            if (!stung(e)) {
                releaseBurial(e);
            } else {
                e.noClip = true;
                e.motionX = e.motionY = e.motionZ = 0;
                e.setJumping(false);
            }
        }
    }
}
