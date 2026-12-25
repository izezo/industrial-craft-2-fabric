package com.ic2port.fabric.v1206.compat;

import com.ic2port.fabric.v1206.screen.Ic2ConfigScreen1201;
import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;

/**
 * Optional ModMenu integration entrypoint. Only loaded by Fabric Loader when
 * ModMenu is installed; never referenced by core or client init classes.
 */
public final class Ic2ModMenuApi1201 implements ModMenuApi {
    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return Ic2ConfigScreen1201::new;
    }
}
