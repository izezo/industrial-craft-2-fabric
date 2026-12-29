package com.ic2port.fabric.v115.screen;

import com.ic2port.fabric.v115.machine.ReplicatorBlockEntity1201;
import com.ic2port.fabric.v115.machine.ScannerBlockEntity1201;
import com.ic2port.fabric.v115.network.Ic2ClientPackets1201;
import net.fabricmc.loader.api.FabricLoader;
import com.ic2port.fabric.v115.util.Draw119;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.gui.screen.ingame.ContainerScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.fluid.Fluid;
import net.minecraft.fluid.Fluids;
import com.ic2port.fabric.v115.util.Reg119;
import com.ic2port.fabric.v115.util.Text119;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import com.ic2port.core.recipe.ReplicationRecipes;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

/** Client GUI for Mass Fabricator (guimatter.png), Scanner (guiscanner.png), and Replicator (guireplicator.png). */
public final class MatterScreen1201 extends ContainerScreen<MatterScreenHandler1201> {
    private static final Identifier SCANNER_TEX = OriginalGui1201.texture("guiscanner.png");
    private static final Identifier REPLICATOR_TEX = OriginalGui1201.texture("guireplicator.png");

    public MatterScreen1201(MatterScreenHandler1201 container, PlayerInventory inventory, Text title) {
        super(container, inventory, title);
        containerWidth = 176;
        containerHeight = isReplicator() ? 184 : 166;
    }

    public boolean isReplicator() {
        return container.machineKind() == 2
                || Text119.translationKey(title).endsWith(".replicator");
    }

    public boolean isScanner() {
        return container.machineKind() == 1
                || Text119.translationKey(title).endsWith(".scanner");
    }

    @Override protected void init() {
        super.init();
        if (isReplicator()) {
            int x = (width - containerWidth) / 2, y = (height - containerHeight) / 2;
            // Note: button dimensions are 18x16 at y+81 so active borders stay inside y+81..y+97
            addButton(com.ic2port.fabric.v115.util.Btn119.builder(com.ic2port.fabric.v115.util.Text119.translatable("screen.ic2port.pattern_prev"), btn ->
                    Ic2ClientPackets1201.sendMachineAction(BlockPos.ORIGIN, ReplicatorBlockEntity1201.ACTION_PREV_PATTERN, 0))
                    .dimensions(x + 73, y + 17, 14, 16).build());
            addButton(com.ic2port.fabric.v115.util.Btn119.builder(com.ic2port.fabric.v115.util.Text119.translatable("screen.ic2port.pattern_next"), btn ->
                    Ic2ClientPackets1201.sendMachineAction(BlockPos.ORIGIN, ReplicatorBlockEntity1201.ACTION_NEXT_PATTERN, 0))
                    .dimensions(x + 111, y + 17, 14, 16).build());
            addButton(com.ic2port.fabric.v115.util.Btn119.builder(com.ic2port.fabric.v115.util.Text119.literal("X"), btn ->
                    Ic2ClientPackets1201.sendMachineAction(BlockPos.ORIGIN, ReplicatorBlockEntity1201.ACTION_SET_MODE, ReplicatorBlockEntity1201.MODE_STOP))
                    .tooltip(/*fq*/com.ic2port.fabric.v115.util.Btn119.tooltipOf(com.ic2port.fabric.v115.util.Text119.translatable("screen.ic2port.stop")))
                    .dimensions(x + 72, y + 81, 18, 16).build());
            addButton(com.ic2port.fabric.v115.util.Btn119.builder(com.ic2port.fabric.v115.util.Text119.literal("1x"), btn ->
                    Ic2ClientPackets1201.sendMachineAction(BlockPos.ORIGIN, ReplicatorBlockEntity1201.ACTION_SET_MODE, ReplicatorBlockEntity1201.MODE_SINGLE))
                    .dimensions(x + 90, y + 81, 18, 16).build());
            addButton(com.ic2port.fabric.v115.util.Btn119.builder(com.ic2port.fabric.v115.util.Text119.literal("\u21BB"), btn ->
                    Ic2ClientPackets1201.sendMachineAction(BlockPos.ORIGIN, ReplicatorBlockEntity1201.ACTION_SET_MODE, ReplicatorBlockEntity1201.MODE_REPEAT))
                    .tooltip(/*fq*/com.ic2port.fabric.v115.util.Btn119.tooltipOf(com.ic2port.fabric.v115.util.Text119.translatable("screen.ic2port.repeat")))
                    .dimensions(x + 108, y + 81, 18, 16).build());
        } else if (isScanner()) {
            int x = (width - containerWidth) / 2, y = (height - containerHeight) / 2;
            // Inside guiscanner.png bottom dark bar
            addButton(com.ic2port.fabric.v115.util.Btn119.builder(com.ic2port.fabric.v115.util.Text119.translatable("screen.ic2port.scanner_save"), btn ->
                    Ic2ClientPackets1201.sendMachineAction(BlockPos.ORIGIN, ScannerBlockEntity1201.ACTION_SCANNER_SAVE, 0))
                    .dimensions(x + 72, y + 66, 38, 14).build());
            addButton(com.ic2port.fabric.v115.util.Btn119.builder(com.ic2port.fabric.v115.util.Text119.translatable("screen.ic2port.scanner_delete"), btn ->
                    Ic2ClientPackets1201.sendMachineAction(BlockPos.ORIGIN, ScannerBlockEntity1201.ACTION_SCANNER_DELETE, 0))
                    .dimensions(x + 112, y + 66, 36, 14).build());
        }
    }

    @Override protected void drawBackground(float delta, int mouseX, int mouseY) {
        Draw119 context = Draw119.of();
        int x = (width - containerWidth) / 2, y = (height - containerHeight) / 2;
        if (isScanner()) {
            OriginalGui1201.drawMachine(context, SCANNER_TEX, x, y, containerWidth, containerHeight);
            double progressRatio = (double) Math.max(0, container.progress()) / (double) Math.max(1, container.duration());
            if (progressRatio > 0.0) {
                context.drawTexture(SCANNER_TEX, x + 36, y + 20, 0, 190.0f, 16.0f, 54, 41, 256, 256);
            }
            double energyRatio = container.energy() > 0L
                    ? Math.max(0.0, (double) container.energy() / (double) Math.max(1L, container.energyCapacity()))
                    : 0.0;
            GuiWidgets1201.drawEnergyBolt(context, x + 8, y + 25, energyRatio);
            return;
        }
        if (isReplicator()) {
            OriginalGui1201.drawMachine(context, REPLICATOR_TEX, x, y, containerWidth, containerHeight);
            // Mask the 2px green baked indicator strip under the mode buttons
            context.fill(x + 71, y + 95, x + 127, y + 100, 0xFFC6C6C6);
            Identifier uuId = new Identifier("ic2port", "uu_matter");
            Fluid uuFluid = com.ic2port.fabric.v115.util.Reg119.containsId(Reg119.FLUID, uuId) ? Reg119.FLUID.get(uuId) : Fluids.WATER;
            double uuRatio = (double) Math.max(0, container.matter()) / 16000.0;
            GuiWidgets1201.drawFluidTank(context, x + 28, y + 26, uuFluid, uuRatio);
            double energyRatio = container.energy() > 0L
                    ? Math.max(0.0, (double) container.energy() / (double) Math.max(1L, container.energyCapacity()))
                    : 0.0;
            GuiWidgets1201.drawEnergyBolt(context, x + 131, y + 81, energyRatio);
            return;
        }
        Identifier texture = OriginalGui1201.machineTexture(title);
        if (texture == null) {
            OriginalGui1201.drawDefault(context, x, y, containerWidth, containerHeight);
            OriginalGui1201.drawSlotFrames(context, x, y, container);
        } else {
            OriginalGui1201.drawMachine(context, texture, x, y, containerWidth, containerHeight);
        }
        Identifier uuId = new Identifier("ic2port", "uu_matter");
        Fluid uuFluid = com.ic2port.fabric.v115.util.Reg119.containsId(Reg119.FLUID, uuId) ? Reg119.FLUID.get(uuId) : Fluids.WATER;
        GuiWidgets1201.drawFluidBar(context, x + 100, y + 26, 12, 47, uuFluid,
                (double) Math.max(0, container.matter()) / 8000.0);
        double energyRatio = container.energy() > 0L
                ? Math.max(0.0, (double) container.energy() / (double) Math.max(1L, container.energyCapacity()))
                : 0.0;
        GuiWidgets1201.drawEnergyBolt(context, x + 48, y + 39, energyRatio);
    }

    @Override protected void drawForeground(int mouseX, int mouseY) {
        Draw119 context = Draw119.of();
        if (isReplicator()) {
            OriginalGui1201.drawCenteredTitle(context, font, title, containerWidth, 6, 0x404040);
            int pct = Math.min(100, container.progress() * 100 / Math.max(1, container.duration()));
            String[] modeKeys = {"screen.ic2port.rep_mode_stop", "screen.ic2port.rep_mode_single", "screen.ic2port.rep_mode_repeat"};
            String key = modeKeys[Math.max(0, Math.min(2, container.extraMetric()))];
            String scanned = "";
            net.minecraft.item.ItemStack patStack = container.slots.get(0).getStack();
            if (!patStack.isEmpty() && patStack.getTag() != null && patStack.getTag().contains("scanned")) {
                scanned = patStack.getTag().getString("scanned");
            } else if (container.selectedItemRawId() > 0) {
                net.minecraft.item.Item rawItem = Reg119.ITEM.get(container.selectedItemRawId());
                if (rawItem != Items.AIR) scanned = Reg119.ITEM.getId(rawItem).toString();
            }
            OriginalGui1201.drawFittedTitle(context, font,
                    com.ic2port.fabric.v115.util.Text119.literal(pct + "% | ").append(com.ic2port.fabric.v115.util.Text119.translatable(key)), 52, 40, 52, 0x55FF88);
            if (!scanned.isEmpty()) {
                Identifier sid = Identifier.tryParse(com.ic2port.fabric.v115.util.Misc116.remap116ItemId(scanned));
                String coreScanned = com.ic2port.fabric.v115.util.Misc116.toCoreItemId(scanned);
                net.minecraft.item.Item sItem = sid == null ? Items.AIR : Reg119.ITEM.get(sid);
                if (sItem != Items.AIR && ReplicationRecipes.canReplicate(coreScanned)) {
                    int uuCost = ReplicationRecipes.getCost(coreScanned);
                    OriginalGui1201.drawFittedTitle(context, font,
                            com.ic2port.fabric.v115.util.Text119.translatable("screen.ic2port.mb_value", uuCost),
                            108, 40, 36, 0x55DDFF);
                }
            }
            context.drawText(font, com.ic2port.fabric.v115.util.Text119.translatable("container.inventory"), 8, 90, 0x404040, false);
        } else if (isScanner()) {
            OriginalGui1201.drawCenteredTitle(context, font, title, containerWidth, 6, 0x404040);
            int pct = Math.min(100, container.progress() * 100 / Math.max(1, container.duration()));
            String stateKey = container.extraMetric() > 0 ? "screen.ic2port.scanner_stored" : "screen.ic2port.scanner_ready";
            OriginalGui1201.drawFittedTitle(context, font, com.ic2port.fabric.v115.util.Text119.translatable(stateKey), 104, 27, 62, 0x55FF88);
            OriginalGui1201.drawFittedTitle(context, font, com.ic2port.fabric.v115.util.Text119.literal(pct + "%"), 104, 38, 62, 0x55FF88);
            if (container.selectedItemRawId() > 0) {
                net.minecraft.item.Item rawItem = Reg119.ITEM.get(container.selectedItemRawId());
                if (rawItem != Items.AIR) {
                    String sid = com.ic2port.fabric.v115.util.Misc116.toCoreItemId(Reg119.ITEM.getId(rawItem).toString());
                    if (ReplicationRecipes.canReplicate(sid)) {
                        int uuCost = ReplicationRecipes.getCost(sid);
                        OriginalGui1201.drawFittedTitle(context, font,
                                com.ic2port.fabric.v115.util.Text119.translatable("screen.ic2port.mb_value", uuCost), 104, 50, 62, 0x55DDFF);
                    }
                }
            }
            OriginalGui1201.drawFittedTitle(context, font,
                    com.ic2port.fabric.v115.util.Text119.translatable("tooltip.ic2port.progress", pct), 12, 69, 58, 0x55FF88);
        } else {
            OriginalGui1201.drawFittedTitle(context, font, title, 8, 6, 160, 0x404040);
            int pct = Math.min(100, container.progress() * 100 / Math.max(1, container.duration()));
            context.drawText(font, com.ic2port.fabric.v115.util.Text119.literal(pct + "%"), 8, 19, 0x404040, false);
            OriginalGui1201.drawFittedTitle(context, font, com.ic2port.fabric.v115.util.Text119.translatable("screen.ic2port.amp", container.extraMetric()), 8, 29, 86, 0x404040);
            context.drawText(font, com.ic2port.fabric.v115.util.Text119.translatable("container.inventory"), 8, 72, 0x404040, false);
        }
    }

    @Override
    public void render(int mouseX, int mouseY, float delta) {
        Draw119 context = Draw119.of();
        renderBackground();
        super.render(mouseX, mouseY, delta);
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
                context.drawTooltip(font,
                        com.ic2port.fabric.v115.util.Text119.translatable("tooltip.ic2port.energy", container.energy(), container.energyCapacity()), mouseX, mouseY);
            } else if (isScanner() && GuiWidgets1201.inRect(mouseX, mouseY, x + 50, y + 30, 26, 26)) {
                int pct = Math.min(100, container.progress() * 100 / Math.max(1, container.duration()));
                context.drawTooltip(font, com.ic2port.fabric.v115.util.Text119.translatable("tooltip.ic2port.progress", pct), mouseX, mouseY);
            } else if (!isScanner() && GuiWidgets1201.inRect(mouseX, mouseY, barX, barY, barW, barH)) {
                Identifier uuId = new Identifier("ic2port", "uu_matter");
                Fluid uuFluid = com.ic2port.fabric.v115.util.Reg119.containsId(Reg119.FLUID, uuId) ? Reg119.FLUID.get(uuId) : Fluids.WATER;
                context.drawTooltip(font,
                        GuiWidgets1201.fluidAmountTooltip(uuFluid, container.matter(), maxMb), mouseX, mouseY);
            } else {
                drawMouseoverTooltip(mouseX, mouseY);
            }
        } else {
            drawMouseoverTooltip(mouseX, mouseY);
        }
    }
}
