package org.fentanylsolutions.mobrewind.client.render;

import net.minecraft.client.renderer.entity.RenderItem;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;

import org.fentanylsolutions.mobrewind.common.block.TileEntityCapsid;
import org.lwjgl.opengl.GL11;

import com.geckolib.renderer.base.GlStateSnapshot;

public final class RenderCapsid extends TileEntitySpecialRenderer {

    public RenderCapsid() {
        itemRenderer.setRenderManager(net.minecraft.client.renderer.entity.RenderManager.instance);
    }

    private final RenderItem itemRenderer = new RenderItem() {

        @Override
        public boolean shouldBob() {
            return false;
        }

        @Override
        public boolean shouldSpreadItems() {
            return false;
        }
    };

    @Override
    public void renderTileEntityAt(TileEntity tile, double x, double y, double z, float partial) {
        TileEntityCapsid c = (TileEntityCapsid) tile;
        ItemStack s = c.getStackInSlot(0);
        if (s == null) return;
        GlStateSnapshot state = GlStateSnapshot.capture();
        GL11.glPushMatrix();
        try {
            float rise = c.prevFloatUpProgress + (c.floatUpProgress - c.prevFloatUpProgress) * partial,
                yaw = c.prevYawSwitchProgress + (c.yawSwitchProgress - c.prevYawSwitchProgress) * partial;
            GL11.glTranslated(x + .5, y + .4 + rise, z + .5);
            GL11.glRotatef(c.getBlockAngle() + yaw, 0, 1, 0);
            if (c.vibratingThisTick) {
                double t = c.ticksExisted + partial;
                GL11.glTranslated(Math.sin(t * 2.17) * .025, Math.sin(t * 2.83) * .025, Math.sin(t * 3.41) * .025);
            }
            GL11.glScalef(1.3F, 1.3F, 1.3F);
            EntityItem item = new EntityItem(c.getWorldObj(), 0, 0, 0, s.copy());
            item.hoverStart = 0;
            itemRenderer.doRender(item, 0, 0, 0, 0, 0);
        } finally {
            GL11.glPopMatrix();
            state.restore();
        }
    }
}
