package com.ic2port.fabric.v114.compat;

import com.ic2port.fabric.v114.Ic2PortFabric1201;
import com.ic2port.fabric.v114.screen.Ic2ConfigScreen1201;
import io.github.prospector.modmenu.api.ModMenuApi;
import java.util.function.Function;
import net.minecraft.client.gui.screen.Screen;

/** Optional ModMenu 1.7.x integration entrypoint for Minecraft 1.14.4. */
public final class Ic2ModMenuApi1201 implements ModMenuApi {
    @Override
    public String getModId() {
        return Ic2PortFabric1201.MOD_ID;
    }

    @Override
    public Function<Screen, ? extends Screen> getConfigScreenFactory() {
        return Ic2ConfigScreen1201::new;
    }
}
