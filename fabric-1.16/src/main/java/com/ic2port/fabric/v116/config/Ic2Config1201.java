package com.ic2port.fabric.v116.config;

import com.ic2port.core.config.PortConfig;
import com.ic2port.fabric.v116.Ic2PortFabric1201;
import com.ic2port.fabric.v116.energy.WorldEnergyNetworks1201;
import net.fabricmc.loader.api.FabricLoader;
import org.apache.logging.log4j.Logger;
import org.apache.logging.log4j.LogManager;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;

/** Loads and persists {@code config/ic2port.ini} for the 1.20.1 adapter. */
public final class Ic2Config1201 {
    private static final Logger LOGGER = LogManager.getLogger(Ic2PortFabric1201.MOD_ID);
    private static volatile PortConfig current = PortConfig.defaults();

    private Ic2Config1201() { }

    public static PortConfig get() {
        return current;
    }

    public static Path configFile() {
        return FabricLoader.getInstance().getConfigDir().resolve("ic2port.ini");
    }

    public static void setForTests(PortConfig config) {
        if (config != null) {
            current = config;
            WorldEnergyNetworks1201.invalidateAll();
        }
    }

    public static void initialize() {
        Path file = configFile();
        Path configDir = file.getParent();
        try {
            if (configDir != null) Files.createDirectories(configDir);
            if (Files.exists(file)) {
                List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
                current = PortConfig.parseIni(lines);
            } else {
                current = PortConfig.defaults();
                Files.write(file, current.toIni(), StandardCharsets.UTF_8);
            }
        } catch (IOException | RuntimeException ex) {
            LOGGER.warn("Failed to load {}, falling back to defaults: {}", file, ex.getMessage());
            current = PortConfig.defaults();
        }
    }

    public static void save(PortConfig next) {
        if (next == null) return;
        current = next;
        WorldEnergyNetworks1201.invalidateAll();
        Path file = configFile();
        Path configDir = file.getParent();
        try {
            if (configDir != null) Files.createDirectories(configDir);
            Path tmp = configDir != null ? configDir.resolve("ic2port.ini.tmp") : file;
            Files.write(tmp, next.toIni(), StandardCharsets.UTF_8);
            if (!tmp.equals(file)) {
                try {
                    Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
                } catch (IOException ignored) {
                    Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
                }
            }
        } catch (IOException ex) {
            LOGGER.warn("Failed to save {}: {}", file, ex.getMessage());
        }
    }

    public static void reload() {
        initialize();
        WorldEnergyNetworks1201.invalidateAll();
    }
}
