/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.event;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.passive.EntitySquid;
import net.minecraftforge.event.entity.EntityStruckByLightningEvent;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import industries.angelic.mobrewind.api.cachalot.CachalotRegistry;
import industries.angelic.mobrewind.common.entity.EntityCachalotWhale;
import industries.angelic.mobrewind.common.entity.EntityGiantSquid;

/**
 * Alex's Mobs' giant squid outside its own class: lightning turns a squid into a blue giant squid, as it does Alex's
 * Mobs' glow squids, which 1.7.10 lacks; and cachalot whales hunt giant squids and catch them in their jaws.
 */
public final class GiantSquidEvents {

    public static void register() {
        CachalotRegistry.registerPrey(v -> v instanceof EntityGiantSquid);
        CachalotRegistry.registerCapturable(new CachalotRegistry.Capturable() {

            @Override
            public boolean accepts(EntityLivingBase squid) {
                return squid instanceof EntityGiantSquid;
            }

            @Override
            public boolean tickCaptured(EntityLivingBase squid, EntityCachalotWhale whale) {
                return ((EntityGiantSquid) squid).tickCaptured(whale);
            }
        });
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(new GiantSquidEvents());
    }

    @SubscribeEvent
    public void onLightning(EntityStruckByLightningEvent event) {
        if (!(event.entity instanceof EntitySquid) || event.entity.worldObj.isRemote || event.entity.isDead) return;
        EntitySquid squid = (EntitySquid) event.entity;
        event.setCanceled(true);
        EntityGiantSquid giant = new EntityGiantSquid(squid.worldObj);
        giant.setLocationAndAngles(squid.posX, squid.posY, squid.posZ, squid.rotationYaw, squid.rotationPitch);
        giant.onSpawnWithEgg(null);
        if (squid.hasCustomNameTag()) {
            giant.setCustomNameTag(squid.getCustomNameTag());
            giant.setAlwaysRenderNameTag(squid.getAlwaysRenderNameTag());
        }
        giant.setBlue(true);
        giant.func_110163_bv();
        squid.worldObj.spawnEntityInWorld(giant);
        squid.setDead();
    }
}
