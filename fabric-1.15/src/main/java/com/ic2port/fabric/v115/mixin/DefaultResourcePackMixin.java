package com.ic2port.fabric.v115.mixin;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.FileSystem;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.Map;
import net.minecraft.resource.DefaultResourcePack;
import net.minecraft.resource.ResourceType;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Fixes Fabric API 0.28.5's MixinDefaultResourcePack (fabric-resource-loader-v0 0.1.11) on modern Fabric Loader 0.16+:
 * FAPI's older mixin scans ClassLoader.getResources(path) and picks the LAST candidate, which returns mod resources
 * (e.g. data/minecraft/tags/blocks/logs.json) instead of vanilla's jar entry, wiping vanilla tags when a mod appends to them.
 * Running at priority 900 reads minecraft-namespace resources directly from Minecraft's jar FileSystem first, matching FAPI 1.16+.
 */
@Mixin(value = DefaultResourcePack.class, priority = 900)
public abstract class DefaultResourcePackMixin {
    @Shadow
    @Final
    private static Map<ResourceType, FileSystem> typeToFileSystem;

    @Inject(method = "findInputStream", at = @At("HEAD"), cancellable = true)
    private void ic2port$findVanillaInputStream(ResourceType type, Identifier id, CallbackInfoReturnable<InputStream> cir) {
        if (DefaultResourcePack.resourcePath != null || !"minecraft".equals(id.getNamespace())) {
            return;
        }
        FileSystem fs = typeToFileSystem.get(type);
        if (fs == null || !fs.isOpen()) {
            return;
        }
        try {
            Path p = fs.getPath("/" + type.getDirectory() + "/" + id.getNamespace() + "/" + id.getPath());
            if (Files.isRegularFile(p)) {
                cir.setReturnValue(Files.newInputStream(p));
            } else {
                cir.setReturnValue(null);
            }
        } catch (InvalidPathException | IOException e) {
            cir.setReturnValue(null);
        }
    }

    @Inject(method = "contains", at = @At("HEAD"), cancellable = true)
    private void ic2port$containsVanilla(ResourceType type, Identifier id, CallbackInfoReturnable<Boolean> cir) {
        if (DefaultResourcePack.resourcePath != null || !"minecraft".equals(id.getNamespace())) {
            return;
        }
        FileSystem fs = typeToFileSystem.get(type);
        if (fs == null || !fs.isOpen()) {
            return;
        }
        try {
            Path p = fs.getPath("/" + type.getDirectory() + "/" + id.getNamespace() + "/" + id.getPath());
            cir.setReturnValue(Files.isRegularFile(p));
        } catch (InvalidPathException e) {
            cir.setReturnValue(false);
        }
    }
}
