package com.ic2port.fabric.v116.screen;

import com.ic2port.fabric.v116.machine.ReplicatorBlockEntity1201;
import com.ic2port.fabric.v116.machine.ScannerBlockEntity1201;
import com.ic2port.fabric.v116.network.Ic2ClientPackets1201;
import net.fabricmc.loader.api.FabricLoader;
import com.ic2port.fabric.v116.util.Draw119;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.fluid.Fluid;
import net.minecraft.fluid.Fluids;
import com.ic2port.fabric.v116.util.Reg119;
import com.ic2port.fabric.v116.util.Text119;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import com.ic2port.core.recipe.ReplicationRecipes;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

/** Client GUI for Mass Fabricator (guimatter.png), Scanner (guiscanner.png), and Replicator (guireplicator.png). */
public final class MatterScreen1201 extends HandledScreen<MatterScreenHandler1201> {
    private static final Identifier SCANNER_TEX = OriginalGui1201.texture("guiscanner.png");
    private static final Identifier REPLICATOR_TEX = OriginalGui1201.texture("guireplicator.png");

    public MatterScreen1201(MatterScreenHandler1201 handler, PlayerInventory inventory, Text title) {
        super(handler, inventory, title);
        backgroundWidth = 176;
        backgroundHeight = isReplicator() ? 184 : 166;
    }

    public boolean isReplicator() {
        return handler.machineKind() == 2
                || Text119.translationKey(title).endsWith(".replicator");
    }

    public boolean isScanner() {
        return handler.machineKind() == 1
                || Text119.translationKey(title).endsWith(".scanner");
    }

    @Override protected void init() {
        super.init();
        if (isReplicator()) {
            int x = (width - backgroundWidth) / 2, y = (height - backgroundHeight) / 2;
            // Note: button dimensions are 18x16 at y+81 so active borders stay inside y+81..y+97
            addButton(com.ic2port.fabric.v116.util.Btn119.builder(com.ic2port.fabric.v116.util.Text119.translatable("screen.ic2port.pattern_prev"), btn ->
                    Ic2ClientPackets1201.sendMachineAction(BlockPos.ORIGIN, ReplicatorBlockEntity1201.ACTION_PREV_PATTERN, 0))
                    .dimensions(x + 73, y + 17, 14, 16).build());
            addButton(com.ic2port.fabric.v116.util.Btn119.builder(com.ic2port.fabric.v116.util.Text119.translatable("screen.ic2port.pattern_next"), btn ->
                    Ic2ClientPackets1201.sendMachineAction(BlockPos.ORIGIN, ReplicatorBlockEntity1201.ACTION_NEXT_PATTERN, 0))
                    .dimensions(x + 111, y + 17, 14, 16).build());
            addButton(com.ic2port.fabric.v116.util.Btn119.builder(com.ic2port.fabric.v116.util.Text119.literal("X"), btn ->
                    Ic2ClientPackets1201.sendMachineAction(BlockPos.ORIGIN, ReplicatorBlockEntity1201.ACTION_SET_MODE, ReplicatorBlockEntity1201.MODE_STOP))
                    .tooltip(/*fq*/com.ic2port.fabric.v116.util.Btn119.tooltipOf(com.ic2port.fabric.v116.util.Text119.translatable("screen.ic2port.stop")))
                    .dimensions(x + 72, y + 81, 18, 16).build());
            addButton(com.ic2port.fabric.v116.util.Btn119.builder(com.ic2port.fabric.v116.util.Text119.literal("1x"), btn ->
                    Ic2ClientPackets1201.sendMachineAction(BlockPos.ORIGIN, ReplicatorBlockEntity1201.ACTION_SET_MODE, ReplicatorBlockEntity1201.MODE_SINGLE))
                    .dimensions(x + 90, y + 81, 18, 16).build());
            addButton(com.ic2port.fabric.v116.util.Btn119.builder(com.ic2port.fabric.v116.util.Text119.literal("\u21BB"), btn ->
                    Ic2ClientPackets1201.sendMachineAction(BlockPos.ORIGIN, ReplicatorBlockEntity1201.ACTION_SET_MODE, ReplicatorBlockEntity1201.MODE_REPEAT))
                    .tooltip(/*fq*/com.ic2port.fabric.v116.util.Btn119.tooltipOf(com.ic2port.fabric.v116.util.Text119.translatable("screen.ic2port.repeat")))
                    .dimensions(x + 108, y + 81, 18, 16).build());
        } else if (isScanner()) {
            int x = (width - backgroundWidth) / 2, y = (height - backgroundHeight) / 2;
            // Inside guiscanner.png bottom dark bar
            addButton(com.ic2port.fabric.v116.util.Btn119.builder(com.ic2port.fabric.v116.util.Text119.translatable("screen.ic2port.scanner_save"), btn ->
                    Ic2ClientPackets1201.sendMachineAction(BlockPos.ORIGIN, ScannerBlockEntity1201.ACTION_SCANNER_SAVE, 0))
                    .dimensions(x + 72, y + 66, 38, 14).build());
            addButton(com.ic2port.fabric.v116.util.Btn119.builder(com.ic2port.fabric.v116.util.Text119.translatable("screen.ic2port.scanner_delete"), btn ->
                    Ic2ClientPackets1201.sendMachineAction(BlockPos.ORIGIN, ScannerBlockEntity1201.ACTION_SCANNER_DELETE, 0))
                    .dimensions(x + 112, y + 66, 36, 14).build());
        }
    }

    @Override protected void drawBackground(MatrixStack matrices, float delta, int mouseX, int mouseY) {
        Draw119 context = Draw119.of(matrices);
        int x = (width - backgroundWidth) / 2, y = (height - backgroundHeight) / 2;
        if (isScanner()) {
            OriginalGui1201.drawMachine(context, SCANNER_TEX, x, y, backgroundWidth, backgroundHeight);
            double progressRatio = (double) Math.max(0, handler.progress()) / (double) Math.max(1, handler.duration());
            if (progressRatio > 0.0) {
                context.drawTexture(SCANNER_TEX, x + 36, y + 20, 0, 190.0f, 16.0f, 54, 41, 256, 256);
            }
            double energyRatio = handler.energy() > 0L
                    ? Math.max(0.0, (double) handler.energy() / (double) Math.max(1L, handler.energyCapacity()))
                    : 0.0;
            GuiWidgets1201.drawEnergyBolt(context, x + 8, y + 25, energyRatio);
            return;
        }
        if (isReplicator()) {
            OriginalGui1201.drawMachine(context, REPLICATOR_TEX, x, y, backgroundWidth, backgroundHeight);
            // Mask the 2px green baked indicator strip under the mode buttons
            context.fill(x + 71, y + 95, x + 127, y + 100, 0xFFC6C6C6);
            Identifier uuId = new Identifier("ic2port", "uu_matter");
            Fluid uuFluid = com.ic2port.fabric.v116.util.Reg119.containsId(Reg119.FLUID, uuId) ? Reg119.FLUID.get(uuId) : Fluids.WATER;
            double uuRatio = (double) Math.max(0, handler.matter()) / 16000.0;
            GuiWidgets1201.drawFluidTank(context, x + 28, y + 26, uuFluid, uuRatio);
            double energyRatio = handler.energy() > 0L
                    ? Math.max(0.0, (double) handler.energy() / (double) Math.max(1L, handler.energyCapacity()))
                    : 0.0;
            GuiWidgets1201.drawEnergyBolt(context, x + 131, y + 81, energyRatio);
            return;
        }
        Identifier texture = OriginalGui1201.machineTexture(title);
        if (texture == null) {
            OriginalGui1201.drawDefault(context, x, y, backgroundWidth, backgroundHeight);
            OriginalGui1201.drawSlotFrames(context, x, y, handler);
        } else {
            OriginalGui1201.drawMachine(context, texture, x, y, backgroundWidth, backgroundHeight);
        }
        Identifier uuId = new Identifier("ic2port", "uu_matter");
        Fluid uuFluid = com.ic2port.fabric.v116.util.Reg119.containsId(Reg119.FLUID, uuId) ? Reg119.FLUID.get(uuId) : Fluids.WATER;
        GuiWidgets1201.drawFluidBar(context, x + 100, y + 26, 12, 47, uuFluid,
                (double) Math.max(0, handler.matter()) / 8000.0);
        double energyRatio = handler.energy() > 0L
                ? Math.max(0.0, (double) handler.energy() / (double) Math.max(1L, handler.energyCapacity()))
                : 0.0;
        GuiWidgets1201.drawEnergyBolt(context, x + 48, y + 39, energyRatio);
    }

    @Override protected void drawForeground(MatrixStack matrices, int mouseX, int mouseY) {
        Draw119 context = Draw119.of(matrices);
        if (isReplicator()) {
            OriginalGui1201.drawCenteredTitle(context, textRenderer, title, backgroundWidth, 6, 0x404040);
            int pct = Math.min(100, handler.progress() * 100 / Math.max(1, handler.duration()));
            String[] modeKeys = {"screen.ic2port.rep_mode_stop", "screen.ic2port.rep_mode_single", "screen.ic2port.rep_mode_repeat"};
            String key = modeKeys[Math.max(0, Math.min(2, handler.extraMetric()))];
            String scanned = "";
            net.minecraft.item.ItemStack patStack = handler.slots.get(0).getStack();
            if (!patStack.isEmpty() && patStack.getTag() != null && patStack.getTag().contains("scanned")) {
                scanned = patStack.getTag().getString("scanned");
            } else if (handler.selectedItemRawId() > 0) {
                net.minecraft.item.Item rawItem = Reg119.ITEM.get(handler.selectedItemRawId());
                if (rawItem != Items.AIR) scanned = Reg119.ITEM.getId(rawItem).toString();
            }
            OriginalGui1201.drawFittedTitle(context, textRenderer,
                    com.ic2port.fabric.v116.util.Text119.literal(pct + "% | ").append(com.ic2port.fabric.v116.util.Text119.translatable(key)), 52, 40, 52, 0x55FF88);
            if (!scanned.isEmpty()) {
                Identifier sid = Identifier.tryParse(com.ic2port.fabric.v116.util.Misc116.remap116ItemId(scanned));
                String coreScanned = com.ic2port.fabric.v116.util.Misc116.toCoreItemId(scanned);
                net.minecraft.item.Item sItem = sid == null ? Items.AIR : Reg119.ITEM.get(sid);
                if (sItem != Items.AIR && ReplicationRecipes.canReplicate(coreScanned)) {
                    int uuCost = ReplicationRecipes.getCost(coreScanned);
                    OriginalGui1201.drawFittedTitle(context, textRenderer,
                            com.ic2port.fabric.v116.util.Text119.translatable("screen.ic2port.mb_value", uuCost),
                            108, 40, 36, 0x55DDFF);
                }
            }
            context.drawText(textRenderer, com.ic2port.fabric.v116.util.Text119.translatable("container.inventory"), 8, 90, 0x404040, false);
        } else if (isScanner()) {
            OriginalGui1201.drawCenteredTitle(context, textRenderer, title, backgroundWidth, 6, 0x404040);
            int pct = Math.min(100, handler.progress() * 100 / Math.max(1, handler.duration()));
            String stateKey = handler.extraMetric() > 0 ? "screen.ic2port.scanner_stored" : "screen.ic2port.scanner_ready";
            OriginalGui1201.drawFittedTitle(context, textRenderer, com.ic2port.fabric.v116.util.Text119.translatable(stateKey), 104, 27, 62, 0x55FF88);
            OriginalGui1201.drawFittedTitle(context, textRenderer, com.ic2port.fabric.v116.util.Text119.literal(pct + "%"), 104, 38, 62, 0x55FF88);
            if (handler.selectedItemRawId() > 0) {
                net.minecraft.item.Item rawItem = Reg119.ITEM.get(handler.selectedItemRawId());
                if (rawItem != Items.AIR) {
                    String sid = com.ic2port.fabric.v116.util.Misc116.toCoreItemId(Reg119.ITEM.getId(rawItem).toString());
                    if (ReplicationRecipes.canReplicate(sid)) {
                        int uuCost = ReplicationRecipes.getCost(sid);
                        OriginalGui1201.drawFittedTitle(context, textRenderer,
                                com.ic2port.fabric.v116.util.Text119.translatable("screen.ic2port.mb_value", uuCost), 104, 50, 62, 0x55DDFF);
                    }
                }
            }
            OriginalGui1201.drawFittedTitle(context, textRenderer,
                    com.ic2port.fabric.v116.util.Text119.translatable("tooltip.ic2port.progress", pct), 12, 69, 58, 0x55FF88);
        } else {
            OriginalGui1201.drawFittedTitle(context, textRenderer, title, 8, 6, 160, 0x404040);
            int pct = Math.min(100, handler.progress() * 100 / Math.max(1, handler.duration()));
            context.drawText(textRenderer, com.ic2port.fabric.v116.util.Text119.literal(pct + "%"), 8, 19, 0x404040, false);
            OriginalGui1201.drawFittedTitle(context, textRenderer, com.ic2port.fabric.v116.util.Text119.translatable("screen.ic2port.amp", handler.extraMetric()), 8, 29, 86, 0x404040);
            context.drawText(textRenderer, com.ic2port.fabric.v116.util.Text119.translatable("container.inventory"), 8, 72, 0x404040, false);
        }
    }

    @Override
    public void render(MatrixStack matrices, int mouseX, int mouseY, float delta) {
        Draw119 context = Draw119.of(matrices);
        renderBackground(context.getMatrices());
        super.render(context.getMatrices(), mouseX, mouseY, delta);
        int maxMb = isReplicator() ? 16000 : 8000;
        int boltX = isReplicator() ? x + 131 : (isScanner() ? x + 8 : x + 48);
        int boltY = isReplicator() ? y + 81 : (isScanner() ? y + 25 : y + 39);
        int barX = isReplicator() ? x + 28 : x + 100;
        int barY = isReplicator() ? y + 26 : y + 26;
        int barW = isReplicator() ? 20 : 12;
        int barH = isReplicator() ? 55 : 47;
        FabricLoader loader = FabricLoader.getInstance();
        boolean hasRecipeViewer = loader.isModLoaded("jei")
                || loader.isModLoaded("roughlyenoughitems");
        if (playerInventory.getCursorStack().isEmpty()) {
            if (GuiWidgets1201.inRect(mouseX, mouseY, boltX, boltY, 16, 16)) {
                context.drawTooltip(textRenderer,
                        com.ic2port.fabric.v116.util.Text119.translatable("tooltip.ic2port.energy", handler.energy(), handler.energyCapacity()), mouseX, mouseY);
            } else if (isScanner() && GuiWidgets1201.inRect(mouseX, mouseY, x + 50, y + 30, 26, 26)) {
                int pct = Math.min(100, handler.progress() * 100 / Math.max(1, handler.duration()));
                context.drawTooltip(textRenderer, com.ic2port.fabric.v116.util.Text119.translatable("tooltip.ic2port.progress", pct), mouseX, mouseY);
            } else if (!isScanner() && GuiWidgets1201.inRect(mouseX, mouseY, barX, barY, barW, barH)) {
                Identifier uuId = new Identifier("ic2port", "uu_matter");
                Fluid uuFluid = com.ic2port.fabric.v116.util.Reg119.containsId(Reg119.FLUID, uuId) ? Reg119.FLUID.get(uuId) : Fluids.WATER;
                context.drawTooltip(textRenderer,
                        GuiWidgets1201.fluidAmountTooltip(uuFluid, handler.matter(), maxMb), mouseX, mouseY);
            } else {
                drawMouseoverTooltip(context.getMatrices(), mouseX, mouseY);
            }
        } else {
            drawMouseoverTooltip(context.getMatrices(), mouseX, mouseY);
        }
    }
}
