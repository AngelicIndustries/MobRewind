package org.fentanylsolutions.mobrewind.client.gui;

import net.minecraft.client.gui.GuiScreen;

import org.fentanylsolutions.mobrewind.MobRewind;
import org.fentanylsolutions.mobrewind.config.DebugConfig;
import org.fentanylsolutions.mobrewind.config.MobConfig;

import com.gtnewhorizon.gtnhlib.config.ConfigException;
import com.gtnewhorizon.gtnhlib.config.SimpleGuiConfig;
import com.gtnewhorizon.gtnhlib.config.SimpleGuiFactory;

public class GuiFactory implements SimpleGuiFactory {

    @Override
    public Class<? extends GuiScreen> mainConfigGuiClass() {
        return ConfigGui.class;
    }

    public static final class ConfigGui extends SimpleGuiConfig {

        public ConfigGui(GuiScreen parent) throws ConfigException {
            super(parent, MobRewind.MODID, MobRewind.MODNAME, true, MobConfig.class, DebugConfig.class);
        }
    }
}
