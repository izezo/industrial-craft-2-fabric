package com.ic2port.fabric.v115.client;

import com.ic2port.fabric.v115.util.ScreenCompat115;
import net.fabricmc.fabric.api.client.screen.ScreenProviderRegistry;
import net.minecraft.client.gui.screen.Screens;
import net.minecraft.client.gui.screen.ingame.ContainerScreen;
import net.minecraft.container.Container;
import net.minecraft.container.ContainerType;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

/** Client-only screen factory registration for MC 1.14/1.15. */
public final class ScreenCompat115Client {
    @FunctionalInterface
    public interface Factory<C extends Container, S extends ContainerScreen<C>> {
        S create(C container, PlayerInventory inventory, Text title);
    }

    private ScreenCompat115Client() { }

    public static <C extends Container, S extends ContainerScreen<C>> void register(
            ContainerType<C> type, Factory<C, S> factory) {
        Identifier extId = ScreenCompat115.extendedId(type);
        if (extId != null) {
            ScreenCompat115.ExtendedClientFactory<C> clientFactory = ScreenCompat115.extendedClientFactory(type);
            ScreenProviderRegistry.INSTANCE.registerFactory(extId, (syncId, id, player, buf) -> {
                Text title = buf.readText();
                C container = clientFactory.create(syncId, player.inventory, buf);
                return factory.create(container, player.inventory, title);
            });
        } else {
            Screens.register(type, factory::create);
        }
    }
}
