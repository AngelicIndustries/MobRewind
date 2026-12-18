package industries.angelic.mobrewind.common.event;

import net.minecraft.entity.item.EntityItem;
import net.minecraft.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingDropsEvent;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import industries.angelic.mobrewind.api.mantisshrimp.MantisShrimpRegistry;
import industries.angelic.mobrewind.common.entity.EntityMantisShrimp;

/** Change only an accepted lethal hit's drops, never the victim's persistent loot before damage. */
public final class MantisShrimpEcologyHandler {

    @SubscribeEvent
    public void chunkUnload(net.minecraftforge.event.world.ChunkEvent.Unload event) {
        if (!event.world.isRemote) industries.angelic.mobrewind.common.entity.ai.MantisShrimpWork
            .unload(event.world, event.getChunk().xPosition, event.getChunk().zPosition);
    }

    @SubscribeEvent
    public void worldUnload(net.minecraftforge.event.world.WorldEvent.Unload event) {
        if (!event.world.isRemote)
            industries.angelic.mobrewind.common.entity.ai.MantisShrimpWork.unload(event.world, null, null);
    }

    public static void register() {
        MinecraftForge.EVENT_BUS.register(new MantisShrimpEcologyHandler());
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void drops(LivingDropsEvent event) {
        if (event.entityLiving.worldObj.isRemote || event.entityLiving.getHealth() > 0
            || !(event.source.getEntity() instanceof EntityMantisShrimp)) return;
        EntityMantisShrimp shrimp = (EntityMantisShrimp) event.source.getEntity();
        if (cpw.mods.fml.common.Loader.isModLoaded("etfuturum")
            && event.entityLiving instanceof ganymedes01.etfuturum.entities.EntityShulker) {
            if (!ganymedes01.etfuturum.configuration.configs.ConfigBlocksItems.enableShulkerBoxes) return;
            event.drops.clear();
            event.drops.add(
                new EntityItem(
                    event.entityLiving.worldObj,
                    event.entityLiving.posX,
                    event.entityLiving.posY,
                    event.entityLiving.posZ,
                    new ItemStack(ganymedes01.etfuturum.ModItems.SHULKER_SHELL.get())));
        } else if (!shrimp.isTamed() && MantisShrimpRegistry.fishEntity(event.entityLiving)) event.drops.clear();
    }
}
