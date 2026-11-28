package industries.angelic.mobrewind.client.gui;

import net.minecraft.client.gui.GuiScreen;

import com.gtnewhorizon.gtnhlib.config.ConfigException;
import com.gtnewhorizon.gtnhlib.config.SimpleGuiConfig;
import com.gtnewhorizon.gtnhlib.config.SimpleGuiFactory;

import industries.angelic.mobrewind.MobRewind;
import industries.angelic.mobrewind.config.DebugConfig;
import industries.angelic.mobrewind.config.MobConfig;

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
