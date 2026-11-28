package industries.angelic.mobrewind.common.event;

import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.EntityInteractEvent;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import industries.angelic.mobrewind.common.entity.IModernBabyGrowthAnimal;

/** Supplies modern baby-feeding behavior without allowing optional backports to apply it twice. */
public final class ModernBabyGrowthHandler {

    public static void register() {
        MinecraftForge.EVENT_BUS.register(new ModernBabyGrowthHandler());
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onEntityInteract(EntityInteractEvent event) {
        if (!(event.target instanceof EntityAnimal) || !(event.target instanceof IModernBabyGrowthAnimal)) return;
        EntityAnimal animal = (EntityAnimal) event.target;
        if (animal instanceof industries.angelic.mobrewind.common.entity.EntityCockroach
            && ((industries.angelic.mobrewind.common.entity.EntityCockroach) animal).hasMaracas()) return;
        EntityPlayer player = event.entityPlayer;
        ItemStack stack = player.getCurrentEquippedItem();
        if (!animal.isChild() || stack == null || !animal.isBreedingItem(stack)) return;

        event.setCanceled(true);
        player.swingItem();
        if (animal.worldObj.isRemote) return;

        int currentAge = animal.getGrowingAge();
        int growth = (int) (-currentAge * 0.1F);
        animal.setGrowingAge(Math.min(0, currentAge + growth));
        ((WorldServer) animal.worldObj).func_147487_a(
            "happyVillager",
            animal.posX,
            animal.posY + animal.height * 0.5D,
            animal.posZ,
            3,
            animal.width * 0.5D,
            animal.height * 0.25D,
            animal.width * 0.5D,
            0.02D);

        if (!player.capabilities.isCreativeMode && --stack.stackSize <= 0) {
            player.inventory.setInventorySlotContents(player.inventory.currentItem, null);
        }
    }

    private ModernBabyGrowthHandler() {}
}
