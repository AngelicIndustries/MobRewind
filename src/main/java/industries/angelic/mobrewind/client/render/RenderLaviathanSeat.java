package industries.angelic.mobrewind.client.render;

import net.minecraft.client.renderer.entity.Render;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** A laviathan's seat shows nothing: its rider sits on the laviathan's back. */
@SideOnly(Side.CLIENT)
public final class RenderLaviathanSeat extends Render {

    @Override
    public void doRender(Entity entity, double x, double y, double z, float yaw, float partial) {}

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return null;
    }
}
