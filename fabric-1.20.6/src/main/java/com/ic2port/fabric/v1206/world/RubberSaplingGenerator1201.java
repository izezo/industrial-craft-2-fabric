package com.ic2port.fabric.v1206.world;

import net.minecraft.block.SaplingGenerator;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Identifier;
import java.util.Optional;

public final class RubberSaplingGenerator1201 {
    public static final SaplingGenerator INSTANCE = new SaplingGenerator(
            "ic2port:rubber_tree",
            Optional.empty(),
            Optional.of(RegistryKey.of(RegistryKeys.CONFIGURED_FEATURE, new Identifier("ic2port:rubber_tree"))),
            Optional.empty());

    private RubberSaplingGenerator1201() { }
}
