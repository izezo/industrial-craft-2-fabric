package com.ic2port.fabric.v115.compat;

import com.ic2port.fabric.v115.screen.Ic2ConfigScreen1201;
import io.github.prospector.modmenu.api.ConfigScreenFactory;
import io.github.prospector.modmenu.api.ModMenuApi;

/** Optional ModMenu 1.10.x integration entrypoint for Minecraft 1.15.2. */
public final class Ic2ModMenuApi1201 implements ModMenuApi {
    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return Ic2ConfigScreen1201::new;
    }
}
