/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.block;

import java.util.Random;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;

import industries.angelic.mobrewind.common.entity.EntityTerrapin;
import industries.angelic.mobrewind.common.entity.TerrapinTypes;

/** Alex's Mobs' terrapin egg: what each parent looked like, for the young to take after. */
public final class TileEntityTerrapinEgg extends TileEntity {

    public ParentData parent1, parent2;

    @Override
    public boolean canUpdate() {
        return false;
    }

    /**
     * Each trait from one parent or the other, colours between theirs; and one time in seven or so a young one with
     * patterned layers and one colour all its own.
     */
    public void addAttributesToOffspring(EntityTerrapin baby, Random random) {
        if (parent1 == null || parent2 == null) return;
        baby.setTurtleType(random.nextBoolean() ? parent1.type : parent2.type);
        baby.setShellType(random.nextBoolean() ? parent1.shellType : parent2.shellType);
        baby.setSkinType(random.nextBoolean() ? parent1.skinType : parent2.skinType);
        baby.setTurtleColor((parent1.turtleColor + parent2.turtleColor) / 2);
        baby.setShellColor((parent1.shellColor + parent2.shellColor) / 2);
        baby.setSkinColor((parent1.skinColor + parent2.skinColor) / 2);
        if (random.nextFloat() < .15F) {
            baby.setTurtleType(TerrapinTypes.OVERLAY);
            // Alex's Mobs rolls two of three here and never recolours the skin; this rolls all three.
            switch (random.nextInt(3)) {
                case 0:
                    baby.setTurtleColor(random.nextInt(0x1000000));
                    break;
                case 1:
                    baby.setShellColor(random.nextInt(0x1000000));
                    break;
                default:
                    baby.setSkinColor(random.nextInt(0x1000000));
            }
        }
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        parent1 = tag.hasKey("Parent1Data") ? new ParentData(tag.getCompoundTag("Parent1Data")) : null;
        parent2 = tag.hasKey("Parent2Data") ? new ParentData(tag.getCompoundTag("Parent2Data")) : null;
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        if (parent1 != null) tag.setTag("Parent1Data", parent1.write());
        if (parent2 != null) tag.setTag("Parent2Data", parent2.write());
    }

    /** A terrapin's looks. */
    public static final class ParentData {

        public final TerrapinTypes type;
        public final int shellType, skinType, turtleColor, shellColor, skinColor;

        public ParentData(EntityTerrapin terrapin) {
            type = terrapin.getTurtleType();
            shellType = terrapin.getShellType();
            skinType = terrapin.getSkinType();
            turtleColor = terrapin.getTurtleColor();
            shellColor = terrapin.getShellColor();
            skinColor = terrapin.getSkinColor();
        }

        ParentData(NBTTagCompound tag) {
            type = TerrapinTypes.of(tag.getInteger("TerrapinType"));
            shellType = tag.getInteger("ShellType");
            skinType = tag.getInteger("SkinType");
            turtleColor = tag.getInteger("TurtleColor");
            shellColor = tag.getInteger("ShellColor");
            skinColor = tag.getInteger("SkinColor");
        }

        NBTTagCompound write() {
            NBTTagCompound tag = new NBTTagCompound();
            tag.setInteger("TerrapinType", type.ordinal());
            tag.setInteger("ShellType", shellType);
            tag.setInteger("SkinType", skinType);
            tag.setInteger("TurtleColor", turtleColor);
            tag.setInteger("ShellColor", shellColor);
            tag.setInteger("SkinColor", skinColor);
            return tag;
        }
    }
}
