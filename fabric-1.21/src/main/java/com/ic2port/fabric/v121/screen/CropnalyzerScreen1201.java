package com.ic2port.fabric.v121.screen;

import com.ic2port.core.crop.CropRegistry;
import com.ic2port.core.crop.CropSpec;
import com.ic2port.fabric.v121.network.Ic2ClientPackets1201;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.client.resource.language.I18n;

/** Client GUI for Cropnalyzer showing progressive scan levels 1..4 on seed bags. */
public final class CropnalyzerScreen1201 extends HandledScreen<CropnalyzerScreenHandler1201> {
    private static final Identifier TEXTURE = OriginalGui1201.texture("guicropnalyzer.png");

    public CropnalyzerScreen1201(CropnalyzerScreenHandler1201 handler, PlayerInventory inventory, Text title) {
        super(handler, inventory, title);
        backgroundWidth = 176;
        backgroundHeight = 223;
    }

    @Override
    protected void init() {
        super.init();
        int x = (width - backgroundWidth) / 2;
        int y = (height - backgroundHeight) / 2;
        addDrawableChild(ButtonWidget.builder(Text.translatable("screen.ic2port.scan"), btn ->
                Ic2ClientPackets1201.sendMachineAction(BlockPos.ORIGIN, CropnalyzerScreenHandler1201.ACTION_SCAN, 0))
                .dimensions(x + 114, y + 112, 48, 16).build());
    }

    @Override
    protected void drawBackground(DrawContext context, float delta, int mouseX, int mouseY) {
        int x = (width - backgroundWidth) / 2;
        int y = (height - backgroundHeight) / 2;
        com.ic2port.fabric.v121.util.Draw121.tex(context, TEXTURE, x, y, 0, 0.0f, 0.0f, backgroundWidth, backgroundHeight, 256, 256);
    }

    @Override
    protected void drawForeground(DrawContext context, int mouseX, int mouseY) {
        if (textRenderer.getWidth(title) <= 91) {
            int tx = 59 + Math.max(0, (91 - textRenderer.getWidth(title)) / 2);
            context.drawText(textRenderer, title, tx, 10, 0xFF404040, false);
        } else {
            OriginalGui1201.drawFittedTitle(context, textRenderer, title, 59, 10, 91, 0xFF404040);
        }
        int scan = handler.scanLevel();
        ItemStack seed = handler.slots.get(0).getStack();
        NbtCompound nbt = com.ic2port.fabric.v121.util.ItemNbt1206.get(seed);
        Text speciesText;
        int cropTier = -1;
        if (scan >= 1 && nbt != null && nbt.contains("crop")) {
            String cropId = com.ic2port.fabric.v121.util.Nbt121.getString(nbt, "crop");
            String cropKey = "crop.ic2port." + cropId;
            speciesText = I18n.hasTranslation(cropKey)
                    ? Text.translatable(cropKey) : Text.literal(cropId);
            CropSpec spec = CropRegistry.find(cropId);
            if (spec != null) cropTier = spec.tier();
        } else {
            speciesText = Text.translatable("screen.ic2port.unknown");
        }
        if (cropTier >= 0) {
            OriginalGui1201.drawFittedTitle(context, textRenderer,
                    Text.translatable("screen.ic2port.cropnalyzer.level", scan)
                            .append(Text.literal("  "))
                            .append(Text.translatable("screen.ic2port.cropnalyzer.tier", cropTier)),
                    10, 42, 156, 0xFF00ff44);
        } else {
            OriginalGui1201.drawFittedTitle(context, textRenderer,
                    Text.translatable("screen.ic2port.cropnalyzer.level", scan), 10, 42, 156, 0xFF00ff44);
        }
        OriginalGui1201.drawFittedTitle(context, textRenderer, Text.translatable("screen.ic2port.cropnalyzer.species", speciesText), 10, 56, 156, 0xFF00ff44);
        if (scan >= 2) {
            OriginalGui1201.drawFittedTitle(context, textRenderer, Text.translatable("screen.ic2port.cropnalyzer.growth", handler.growth()), 10, 72, 156, 0xFF88ff88);
        }
        if (scan >= 3) {
            OriginalGui1201.drawFittedTitle(context, textRenderer, Text.translatable("screen.ic2port.cropnalyzer.gain", handler.gain()), 10, 86, 156, 0xFF88ff88);
        }
        if (scan >= 4) {
            OriginalGui1201.drawFittedTitle(context, textRenderer, Text.translatable("screen.ic2port.cropnalyzer.resistance", handler.resistance()), 10, 100, 156, 0xFF88ff88);
        }
        OriginalGui1201.drawFittedTitle(context, textRenderer, Text.translatable("screen.ic2port.cropnalyzer.battery", handler.batteryEu()), 10, 116, 100, 0xFF44ccff);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        drawMouseoverTooltip(context, mouseX, mouseY);
    }
}
