package com.ic2port.fabric.v26.screen;

import com.ic2port.core.crop.CropRegistry;
import com.ic2port.core.crop.CropSpec;
import com.ic2port.fabric.v26.network.Ic2ClientPackets1201;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/** Client GUI for Cropnalyzer showing progressive scan levels 1..4 on seed bags. */
public final class CropnalyzerScreen1201 extends AbstractContainerScreen<CropnalyzerScreenHandler1201> {
    private static final Identifier TEXTURE = OriginalGui1201.texture("guicropnalyzer.png");

    public CropnalyzerScreen1201(CropnalyzerScreenHandler1201 handler, Inventory inventory, Component title) {
        super(handler, inventory, title, 176, 223);
    }

    @Override
    protected void init() {
        super.init();
        int x = (width - imageWidth) / 2;
        int y = (height - imageHeight) / 2;
        addRenderableWidget(Button.builder(Component.translatable("screen.ic2port.scan"), btn ->
                Ic2ClientPackets1201.sendMachineAction(BlockPos.ZERO, CropnalyzerScreenHandler1201.ACTION_SCAN, 0))
                .bounds(x + 114, y + 112, 48, 16).build());
    }

    //? if <26.4 {
    @Override public void extractBackground(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) { extractBackgroundImpl(context, mouseX, mouseY, delta); }
    //? } else {
    /*@Override public void extractBackground(GuiGraphicsExtractor context) { extractBackgroundImpl(context, context.mouseX(), context.mouseY(), context.partialTicks()); }*///? }
    private void extractBackgroundImpl(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
        //? if <26.4 {
        super.extractBackground(context, mouseX, mouseY, delta);
        //? } else {
        /*super.extractBackground(context);*///? }
        int x = (width - imageWidth) / 2;
        int y = (height - imageHeight) / 2;
        com.ic2port.fabric.v26.util.Draw121.tex(context, TEXTURE, x, y, 0, 0.0f, 0.0f, imageWidth, imageHeight, 256, 256);
    }

    //? if <26.4 {
    @Override protected void extractLabels(GuiGraphicsExtractor context, int mouseX, int mouseY) { extractLabelsImpl(context, mouseX, mouseY); }
    //? } else {
    /*@Override protected void extractLabels(GuiGraphicsExtractor context) { extractLabelsImpl(context, context.mouseX(), context.mouseY()); }*///? }
    private void extractLabelsImpl(GuiGraphicsExtractor context, int mouseX, int mouseY) {
        if (font.width(title) <= 91) {
            int tx = 59 + Math.max(0, (91 - font.width(title)) / 2);
            context.text(font, title, tx, 10, 0xFF404040, false);
        } else {
            OriginalGui1201.drawFittedTitle(context, font, title, 59, 10, 91, 0xFF404040);
        }
        int scan = menu.scanLevel();
        ItemStack seed = menu.slots.get(0).getItem();
        CompoundTag nbt = com.ic2port.fabric.v26.util.ItemNbt1206.get(seed);
        Component speciesText;
        int cropTier = -1;
        if (scan >= 1 && nbt != null && nbt.contains("crop")) {
            String cropId = com.ic2port.fabric.v26.util.Nbt121.getString(nbt, "crop");
            String cropKey = "crop.ic2port." + cropId;
            speciesText = net.minecraft.locale.Language.getInstance().has(cropKey)
                    ? Component.translatable(cropKey) : Component.literal(cropId);
            CropSpec spec = CropRegistry.find(cropId);
            if (spec != null) cropTier = spec.tier();
        } else {
            speciesText = Component.translatable("screen.ic2port.unknown");
        }
        if (cropTier >= 0) {
            OriginalGui1201.drawFittedTitle(context, font,
                    Component.translatable("screen.ic2port.cropnalyzer.level", scan)
                            .append(Component.literal("  "))
                            .append(Component.translatable("screen.ic2port.cropnalyzer.tier", cropTier)),
                    10, 42, 156, 0xFF00ff44);
        } else {
            OriginalGui1201.drawFittedTitle(context, font,
                    Component.translatable("screen.ic2port.cropnalyzer.level", scan), 10, 42, 156, 0xFF00ff44);
        }
        OriginalGui1201.drawFittedTitle(context, font, Component.translatable("screen.ic2port.cropnalyzer.species", speciesText), 10, 56, 156, 0xFF00ff44);
        if (scan >= 2) {
            OriginalGui1201.drawFittedTitle(context, font, Component.translatable("screen.ic2port.cropnalyzer.growth", menu.growth()), 10, 72, 156, 0xFF88ff88);
        }
        if (scan >= 3) {
            OriginalGui1201.drawFittedTitle(context, font, Component.translatable("screen.ic2port.cropnalyzer.gain", menu.gain()), 10, 86, 156, 0xFF88ff88);
        }
        if (scan >= 4) {
            OriginalGui1201.drawFittedTitle(context, font, Component.translatable("screen.ic2port.cropnalyzer.resistance", menu.resistance()), 10, 100, 156, 0xFF88ff88);
        }
        OriginalGui1201.drawFittedTitle(context, font, Component.translatable("screen.ic2port.cropnalyzer.battery", menu.batteryEu()), 10, 116, 100, 0xFF44ccff);
    }

    //? if <26.4 {
    @Override public void extractRenderState(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) { extractRenderStateImpl(context, mouseX, mouseY, delta); }
    //? } else {
    /*@Override public void extractRenderState(GuiGraphicsExtractor context) { extractRenderStateImpl(context, context.mouseX(), context.mouseY(), context.partialTicks()); }*///? }
    private void extractRenderStateImpl(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
        //? if <26.4 {
        super.extractRenderState(context, mouseX, mouseY, delta);
        //? } else {
        /*super.extractRenderState(context);*///? }
        //? if <26.4 {
        extractTooltip(context, mouseX, mouseY);
        //? }
    }
}
