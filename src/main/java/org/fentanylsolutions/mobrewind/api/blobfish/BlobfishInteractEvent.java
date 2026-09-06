package org.fentanylsolutions.mobrewind.api.blobfish;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraftforge.event.entity.living.LivingEvent;

import org.fentanylsolutions.mobrewind.common.entity.EntityBlobfish;

import cpw.mods.fml.common.eventhandler.Cancelable;

/** Server-side pre-commit veto, in addition to the normal player interaction event at the call site. */
@Cancelable
public final class BlobfishInteractEvent extends LivingEvent {

    public final EntityPlayer player;
    public final boolean capture;

    public BlobfishInteractEvent(EntityBlobfish fish, EntityPlayer player, boolean capture) {
        super(fish);
        this.player = player;
        this.capture = capture;
    }
}
