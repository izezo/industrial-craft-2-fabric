package com.ic2port.fabric.v26.world;

import java.util.Optional;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.grower.TreeGrower;

public final class RubberSaplingGenerator1201 {
    //? if <26.3 {
    public static final TreeGrower INSTANCE = new TreeGrower(
            "ic2port:rubber_tree",
            Optional.empty(),
            Optional.of(ResourceKey.create(Registries.CONFIGURED_FEATURE, Identifier.parse("ic2port:rubber_tree"))),
            Optional.empty());
    //? } else if <26.4 {
    /*public static final TreeGrower INSTANCE = new TreeGrower(
            "ic2port:rubber_tree",
            net.minecraft.util.random.WeightedList.of(ResourceKey.create(Registries.FEATURE, Identifier.parse("ic2port:rubber_tree"))),
            net.minecraft.util.random.WeightedList.of(),
            net.minecraft.util.random.WeightedList.of(),
            null);*///? } else {
    /*public static final TreeGrower INSTANCE = new TreeGrower(
            net.minecraft.util.random.WeightedList.of(ResourceKey.create(Registries.FEATURE, Identifier.parse("ic2port:rubber_tree"))),
            net.minecraft.util.random.WeightedList.of(),
            net.minecraft.util.random.WeightedList.of(),
            null);*///? }

    private RubberSaplingGenerator1201() { }
}
