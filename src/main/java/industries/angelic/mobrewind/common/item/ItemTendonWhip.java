/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.item;

import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumAction;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemSword;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;

import com.google.common.collect.HashMultimap;
import com.google.common.collect.Multimap;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.mobrewind.common.entity.EntityTendonSegment;

/**
 * Alex's Mobs' tendon whip: a sword that deals five, and whose hits, or swings at nothing, lash a tendon at a mob up
 * to 12 blocks off that chains on to others. Elastic tendons mend it. Unlike a 1.7.10 sword it doesn't block.
 */
public final class ItemTendonWhip extends ItemSword {

    private IIcon active;

    public ItemTendonWhip() {
        super(ToolMaterial.IRON);
        setUnlocalizedName("tendon_whip");
        setTextureName("mobrewind:tendon_whip");
        setMaxDamage(450);
    }

    @Override
    @SuppressWarnings({ "rawtypes", "unchecked" })
    public Multimap getItemAttributeModifiers() {
        Multimap modifiers = HashMultimap.create();
        modifiers.put(
            SharedMonsterAttributes.attackDamage.getAttributeUnlocalizedName(),
            new AttributeModifier(field_111210_e, "Weapon modifier", 4, 0));
        return modifiers;
    }

    @Override
    public EnumAction getItemUseAction(ItemStack stack) {
        return EnumAction.none;
    }

    @Override
    public int getMaxItemUseDuration(ItemStack stack) {
        return 0;
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
        return stack;
    }

    @Override
    public boolean hitEntity(ItemStack stack, EntityLivingBase target, EntityLivingBase attacker) {
        EntityTendonSegment.launch(attacker, target, stack);
        return super.hitEntity(stack, target, attacker);
    }

    /**
     * A swing at nothing: a tendon at the nearest mob within 12 blocks the swinger can see and isn't allied with.
     * Server side.
     */
    public static boolean swing(ItemStack stack, EntityLivingBase swinger) {
        if (stack == null || !(stack.getItem() instanceof ItemTendonWhip)) return false;
        Entity closest = null;
        for (Object o : swinger.worldObj
            .getEntitiesWithinAABB(EntityLiving.class, swinger.boundingBox.expand(12, 12, 12))) {
            EntityLiving entity = (EntityLiving) o;
            if (entity != swinger && !swinger.isOnSameTeam(entity)
                && !entity.isOnSameTeam(swinger)
                && swinger.canEntityBeSeen(entity)
                && (closest == null || swinger.getDistanceToEntity(entity) < swinger.getDistanceToEntity(closest)))
                closest = entity;
        }
        if (closest != null && EntityTendonSegment.canLaunch(swinger)) stack.damageItem(1, swinger);
        return EntityTendonSegment.launch(swinger, closest, stack);
    }

    /** Whether a holder's tendons are out, which shows the whip without its claw. */
    public static boolean isActive(EntityLivingBase holder) {
        return holder != null && !EntityTendonSegment.canLaunch(holder);
    }

    @Override
    public boolean getIsRepairable(ItemStack stack, ItemStack material) {
        return material.getItem() == ModItems.ELASTIC_TENDON;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister register) {
        super.registerIcons(register);
        active = register.registerIcon(getIconString() + "_active");
    }

    @Override
    public IIcon getIcon(ItemStack stack, int pass, EntityPlayer player, ItemStack using, int useRemaining) {
        return isActive(player) ? active : itemIcon;
    }
}
