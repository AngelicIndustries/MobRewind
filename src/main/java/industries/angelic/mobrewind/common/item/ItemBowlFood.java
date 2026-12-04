package industries.angelic.mobrewind.common.item;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemFood;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

/** Modern's bowl food: one to a stack, and the bowl comes back once it is eaten. */
public class ItemBowlFood extends ItemFood {

    public ItemBowlFood(String name, int heal, float saturation) {
        super(heal, saturation, false);
        setUnlocalizedName(name);
        setTextureName("mobrewind:" + name);
        setMaxStackSize(1);
    }

    @Override
    public ItemStack onEaten(ItemStack stack, World world, EntityPlayer player) {
        super.onEaten(stack, world, player);
        return new ItemStack(Items.bowl);
    }
}
