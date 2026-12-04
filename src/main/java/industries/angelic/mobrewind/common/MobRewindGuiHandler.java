package industries.angelic.mobrewind.common;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import cpw.mods.fml.common.network.IGuiHandler;
import industries.angelic.mobrewind.MobRewind;
import industries.angelic.mobrewind.common.block.TileEntityTransmutationTable;
import industries.angelic.mobrewind.common.transmutation.ContainerTransmutationTable;

/** Mob Rewind's screens; the client's come from the proxy. */
public final class MobRewindGuiHandler implements IGuiHandler {

    public static final int TRANSMUTATION_TABLE = 0;

    @Override
    public Object getServerGuiElement(int id, EntityPlayer player, World world, int x, int y, int z) {
        TileEntity tile = world.getTileEntity(x, y, z);
        if (id == TRANSMUTATION_TABLE && tile instanceof TileEntityTransmutationTable)
            return new ContainerTransmutationTable(player.inventory, (TileEntityTransmutationTable) tile);
        return null;
    }

    @Override
    public Object getClientGuiElement(int id, EntityPlayer player, World world, int x, int y, int z) {
        return MobRewind.proxy.clientGui(id, player, world, x, y, z);
    }
}
