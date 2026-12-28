package com.ic2port.fabric.v115.util;

import net.fabricmc.fabric.api.container.ContainerProviderRegistry;
import net.minecraft.container.Container;
import net.minecraft.container.ContainerType;
import net.minecraft.container.NameableContainerFactory;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.PacketByteBuf;
import net.minecraft.util.registry.Registry;

import java.util.IdentityHashMap;
import java.util.Map;

/**
 * Common MC 1.14/1.15 screen/container registration bridge replacing Fabric ScreenHandlerRegistry
 * and ExtendedScreenHandlerFactory on top of vanilla ContainerType + fabric-containers-v0.
 */
public final class ScreenCompat115 {
    @FunctionalInterface
    public interface SimpleFactory<C extends Container> {
        C create(int syncId, PlayerInventory inventory);
    }

    @FunctionalInterface
    public interface ExtendedClientFactory<C extends Container> {
        C create(int syncId, PlayerInventory inventory, PacketByteBuf buf);
    }

    public interface ExtendedScreenFactory extends NameableContainerFactory {
        void writeScreenOpeningData(ServerPlayerEntity player, PacketByteBuf buf);
    }

    private static final Map<ContainerType<?>, Identifier> EXTENDED_IDS = new IdentityHashMap<ContainerType<?>, Identifier>();
    private static final Map<ContainerType<?>, ExtendedClientFactory<?>> EXTENDED_FACTORIES =
            new IdentityHashMap<ContainerType<?>, ExtendedClientFactory<?>>();
    private static final ThreadLocal<ExtendedScreenFactory> PENDING_SERVER_FACTORY =
            new ThreadLocal<ExtendedScreenFactory>();

    private ScreenCompat115() { }

    public static <C extends Container> ContainerType<C> registerSimple(Identifier id, SimpleFactory<C> factory) {
        ContainerType<C> type = new ContainerType<C>(factory::create);
        return Registry.register(Registry.CONTAINER, id, type);
    }

    public static <C extends Container> ContainerType<C> registerExtended(Identifier id, ExtendedClientFactory<C> clientFactory) {
        ContainerType<C> type = new ContainerType<C>((syncId, inv) -> {
            throw new UnsupportedOperationException("Extended container " + id + " requires PacketByteBuf");
        });
        Registry.register(Registry.CONTAINER, id, type);
        EXTENDED_IDS.put(type, id);
        EXTENDED_FACTORIES.put(type, clientFactory);
        ContainerProviderRegistry.INSTANCE.registerFactory(id, (syncId, ignoredId, player, buf) -> {
            ExtendedScreenFactory pending = PENDING_SERVER_FACTORY.get();
            if (pending != null) {
                return pending.createMenu(syncId, player.inventory, player);
            }
            // Fallback when constructed directly from buf (skip title written first)
            buf.readText();
            return clientFactory.create(syncId, player.inventory, buf);
        });
        return type;
    }

    public static Identifier extendedId(ContainerType<?> type) {
        return EXTENDED_IDS.get(type);
    }

    @SuppressWarnings("unchecked")
    public static <C extends Container> ExtendedClientFactory<C> extendedClientFactory(ContainerType<C> type) {
        return (ExtendedClientFactory<C>) EXTENDED_FACTORIES.get(type);
    }

    public static void openExtended(PlayerEntity player, ContainerType<?> type, ExtendedScreenFactory factory) {
        if (player == null || factory == null) return;
        Identifier id = EXTENDED_IDS.get(type);
        if (player instanceof ServerPlayerEntity && id != null) {
            ServerPlayerEntity sp = (ServerPlayerEntity) player;
            ExtendedScreenFactory prev = PENDING_SERVER_FACTORY.get();
            PENDING_SERVER_FACTORY.set(factory);
            try {
                ContainerProviderRegistry.INSTANCE.openContainer(id, sp, buf -> {
                    Text title = factory.getDisplayName();
                    buf.writeText(title != null ? title : Text119.literal(""));
                    factory.writeScreenOpeningData(sp, buf);
                });
            } finally {
                if (prev == null) PENDING_SERVER_FACTORY.remove();
                else PENDING_SERVER_FACTORY.set(prev);
            }
        } else {
            player.openContainer(factory);
        }
    }
}
