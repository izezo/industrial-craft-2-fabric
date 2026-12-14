package com.ic2port.fabric.v1201.config;

import com.ic2port.core.config.PortConfig;
import com.ic2port.fabric.v1201.Ic2PortFabric1201;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/** Loads and persists {@code config/ic2port.ini} for the 1.20.1 adapter. */
public final class Ic2Config1201 {
    private static final Logger LOGGER = LoggerFactory.getLogger(Ic2PortFabric1201.MOD_ID);
    private static volatile PortConfig current = PortConfig.defaults();

    private Ic2Config1201() { }

    public static PortConfig get() {
        return current;
    }

    public static void setForTests(PortConfig config) {
        if (config != null) current = config;
    }

    public static void initialize() {
        Path configDir = FabricLoader.getInstance().getConfigDir();
        Path file = configDir.resolve("ic2port.ini");
        try {
            Files.createDirectories(configDir);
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
}
