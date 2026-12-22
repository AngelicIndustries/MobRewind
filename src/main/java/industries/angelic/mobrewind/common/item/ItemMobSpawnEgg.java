package industries.angelic.mobrewind.common.item;

import java.util.function.Function;

import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

/** New ports share liquid/dispenser/permissions handling without consuming global egg IDs. */
public final class ItemMobSpawnEgg extends industries.angelic.behavioral.entity.ItemMobSpawnEgg {

    public ItemMobSpawnEgg(String name, int primary, int secondary, Function<World, EntityLiving> factory) {
        this(name, primary, secondary, factory, () -> true);
    }

    public ItemMobSpawnEgg(String name, int primary, int secondary, Function<World, EntityLiving> factory,
        java.util.function.BooleanSupplier available) {
        this("mobrewind", name, primary, secondary, factory, available);
    }

    /** An egg for another mod's mob, registered under that mod's id, as Mob Rewind add-ons use it. */
    public ItemMobSpawnEgg(String modid, String name, int primary, int secondary, Function<World, EntityLiving> factory,
        java.util.function.BooleanSupplier available) {
        super(modid, name, primary, secondary, factory, available);
    }

    @Override
    protected void onSpawn(EntityLiving entity) {
        if (entity instanceof industries.angelic.mobrewind.common.entity.EntityMantisShrimp)
            ((industries.angelic.mobrewind.common.entity.EntityMantisShrimp) entity).randomizeEggVariant();
    }

    @Override
    public boolean itemInteractionForEntity(ItemStack stack, EntityPlayer player,
        net.minecraft.entity.EntityLivingBase target) {
        if (!(target instanceof net.minecraft.entity.EntityAgeable)
            || !entityName.equals(net.minecraft.entity.EntityList.getEntityString(target))) return false;
        if (target.worldObj.isRemote) return true;
        net.minecraft.entity.EntityAgeable parent = (net.minecraft.entity.EntityAgeable) target;
        net.minecraft.entity.EntityAgeable baby = parent.createChild(parent);
        if (baby == null) return false;
        baby.setGrowingAge(-24000);
        baby.setLocationAndAngles(parent.posX, parent.posY, parent.posZ, parent.rotationYaw, 0);
        if (stack.hasDisplayName()) baby.setCustomNameTag(stack.getDisplayName());
        if (!target.worldObj.spawnEntityInWorld(baby)) return false;
        if (!player.capabilities.isCreativeMode) --stack.stackSize;
        return true;
    }

}
