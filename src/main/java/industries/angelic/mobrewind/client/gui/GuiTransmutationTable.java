/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.client.gui;

import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.mobrewind.common.block.TileEntityTransmutationTable;
import industries.angelic.mobrewind.common.transmutation.ContainerTransmutationTable;

/**
 * Alex's Mobs' transmutation table screen: the stack's slot under three buttons, each showing an offer and the
 * experience it costs, green when affordable, red when not.
 */
@SideOnly(Side.CLIENT)
public final class GuiTransmutationTable extends GuiContainer {

    private static final ResourceLocation TEXTURE = new ResourceLocation(
        "mobrewind:textures/gui/transmutation_table.png");
    private static final int BUTTON_X = 30, BUTTON_Y = 16, BUTTON_W = 117, BUTTON_H = 19;

    /** The offers the server last showed this player. */
    private static final ItemStack[] RESULTS = new ItemStack[3];

    private final ContainerTransmutationTable container;

    public GuiTransmutationTable(InventoryPlayer inventory, TileEntityTransmutationTable table) {
        super(new ContainerTransmutationTable(inventory, table));
        container = (ContainerTransmutationTable) inventorySlots;
        ySize = 201;
    }

    public static void setResults(ItemStack a, ItemStack b, ItemStack c) {
        RESULTS[0] = a;
        RESULTS[1] = b;
        RESULTS[2] = c;
    }

    public static ItemStack getResult(int i) {
        return RESULTS[i];
    }

    private boolean thingIn() {
        return container.transmuteSlot()
            .getHasStack();
    }

    private boolean affordable() {
        return mc.thePlayer.experienceLevel >= ContainerTransmutationTable.COST
            || mc.thePlayer.capabilities.isCreativeMode;
    }

    private boolean shown(int i) {
        return thingIn() && RESULTS[i] != null;
    }

    private int buttonAt(int mouseX, int mouseY) {
        int x = mouseX - guiLeft - BUTTON_X, y = mouseY - guiTop - BUTTON_Y;
        if (x < 0 || x >= BUTTON_W || y < 0) return -1;
        int i = y / BUTTON_H;
        return i < 3 && shown(i) ? i : -1;
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) {
        int i = buttonAt(mouseX, mouseY);
        if (button == 0 && i >= 0 && affordable()) {
            mc.getSoundHandler()
                .playSound(
                    net.minecraft.client.audio.PositionedSoundRecord
                        .func_147674_a(new ResourceLocation("gui.button.press"), 1));
            mc.playerController.sendEnchantPacket(container.windowId, i);
            return;
        }
        super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partial, int mouseX, int mouseY) {
        GL11.glColor4f(1, 1, 1, 1);
        mc.getTextureManager()
            .bindTexture(TEXTURE);
        drawTexturedModalRect(guiLeft, guiTop, 0, 0, xSize, ySize);
        int hovered = buttonAt(mouseX, mouseY);
        if (hovered >= 0 && affordable()) drawTexturedModalRect(
            guiLeft + BUTTON_X,
            guiTop + BUTTON_Y + hovered * BUTTON_H,
            0,
            201,
            BUTTON_W,
            BUTTON_H);
    }

    @Override
    protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY) {
        String title = StatCollector.translateToLocal("container.mobrewind.transmutation_table");
        fontRendererObj.drawString(title, (xSize - fontRendererObj.getStringWidth(title)) / 2, 6, 5177121);
        int hovered = buttonAt(mouseX, mouseY);
        String cost = StatCollector.translateToLocal("container.mobrewind.transmutation_table.cost") + " "
            + ContainerTransmutationTable.COST;
        RenderHelper.enableGUIStandardItemLighting();
        GL11.glEnable(GL12.GL_RESCALE_NORMAL);
        for (int i = 0; i < 3; i++) {
            if (!shown(i)) continue;
            int y = BUTTON_Y + i * BUTTON_H;
            itemRender
                .renderItemAndEffectIntoGUI(fontRendererObj, mc.getTextureManager(), RESULTS[i], BUTTON_X + 1, y + 1);
            itemRender
                .renderItemOverlayIntoGUI(fontRendererObj, mc.getTextureManager(), RESULTS[i], BUTTON_X + 1, y + 1);
        }
        RenderHelper.disableStandardItemLighting();
        GL11.glDisable(GL11.GL_LIGHTING);
        for (int i = 0; i < 3; i++) {
            if (!shown(i)) continue;
            int color = !affordable() ? 16736352 : hovered == i ? 13107152 : 8453920;
            fontRendererObj.drawString(cost, BUTTON_X + 21, BUTTON_Y + i * BUTTON_H + (BUTTON_H - 8) / 2, color);
        }
        GL11.glEnable(GL11.GL_LIGHTING);
    }
}
