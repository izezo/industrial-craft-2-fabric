package com.ic2port.fabric.v116.screen;

import com.ic2port.core.config.PortConfig;
import com.ic2port.fabric.v116.config.Ic2Config1201;
import com.ic2port.fabric.v116.util.Draw119;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.gui.screen.Screen;
/* tooltip */
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Clean native Minecraft configuration screen for IC2 Port, opened optionally
 * from ModMenu (or directly in tests) without requiring external config libs.
 */
public final class Ic2ConfigScreen1201 extends Screen {
    public enum Category {
        SAFETY("config.ic2port.category.safety"),
        GENERATORS("config.ic2port.category.generators"),
        WORLDGEN("config.ic2port.category.worldgen"),
        BALANCE("config.ic2port.category.balance");

        private final String translationKey;

        Category(String translationKey) {
            this.translationKey = translationKey;
        }

        public String translationKey() { return translationKey; }
    }

    private static final class OptionRow {
    private final Text label;
    private final ClickableWidget control;
    private final int baseY;
    private final String tooltipKey;
    private OptionRow(Text label, ClickableWidget control, int baseY, String tooltipKey) {
        this.label = label;
        this.control = control;
        this.baseY = baseY;
        this.tooltipKey = tooltipKey;
    }
    public Text label() { return this.label; }
    public ClickableWidget control() { return this.control; }
    public int baseY() { return this.baseY; }
    public String tooltipKey() { return this.tooltipKey; }
    @Override public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof OptionRow)) return false;
        OptionRow that = (OptionRow) o;
        return java.util.Objects.equals(this.label, that.label) && java.util.Objects.equals(this.control, that.control) && java.util.Objects.equals(this.baseY, that.baseY);
    }
    @Override public int hashCode() { return java.util.Objects.hash(this.label, this.control, this.baseY); }
    @Override public String toString() { return "OptionRow[label=" + this.label + ", control=" + this.control + ", baseY=" + this.baseY + "]"; }
}

    private static final int ROW_H = 24;
    private static final int ROW_STEP = 26;

    private final Screen parent;
    private PortConfig.Builder draft;
    private Category activeCategory = Category.SAFETY;
    private final List<OptionRow> rows = new ArrayList<>();
    private final List<ButtonWidget> tabButtons = new ArrayList<>();
    private double scrollOffset;
    private int listTop;
    private int listBottom;
    private int panelLeft;
    private int panelWidth;

    public Ic2ConfigScreen1201(Screen parent) {
        super(com.ic2port.fabric.v116.util.Text119.translatable("config.ic2port.title"));
        this.parent = parent;
        this.draft = Ic2Config1201.get().toBuilder();
    }

    public Category activeCategory() { return activeCategory; }

    public void selectCategory(Category category) {
        if (category == null || category == activeCategory) return;
        this.activeCategory = category;
        this.scrollOffset = 0;
        /*? >=1.19 {*//*clearAndInit();*//*?} else {*/buttons.clear(); children.clear(); init();/*?}*/
    }

    @Override
    protected void init() {
        super.init();
        rows.clear();
        tabButtons.clear();

        panelWidth = Math.min(460, Math.max(300, width - 16));
        panelLeft = (width - panelWidth) / 2;

        // Top category tabs
        Category[] cats = Category.values();
        int tabGap = 4;
        int tabW = (panelWidth - tabGap * (cats.length - 1)) / cats.length;
        for (int i = 0; i < cats.length; i++) {
            Category cat = cats[i];
            int x = panelLeft + i * (tabW + tabGap);
            String fullLabel = com.ic2port.fabric.v116.util.Text119.translatable(cat.translationKey()).getString();
            int maxLabelW = Math.max(12, tabW - 6);
            String shownLabel = textRenderer.getWidth(fullLabel) > maxLabelW
                    ? textRenderer.trimToWidth(fullLabel, Math.max(4, maxLabelW - textRenderer.getWidth(".."))) + ".."
                    : fullLabel;
            ButtonWidget tab = com.ic2port.fabric.v116.util.Btn119.builder(com.ic2port.fabric.v116.util.Text119.literal(shownLabel), b -> selectCategory(cat))
                    .dimensions(x, 26, tabW, 20)
                    .build();
            tab.active = cat != activeCategory;
            tabButtons.add(tab);
            addButton(tab);
        }

        boolean remoteMultiplayer = client != null && client.world != null && !client.isIntegratedServerRunning();
        boolean worldgenNotice = activeCategory == Category.WORLDGEN;
        int noticeCount = (remoteMultiplayer ? 1 : 0) + (worldgenNotice ? 1 : 0);
        listTop = 52 + noticeCount * 14;
        listBottom = height - 36;

        buildCategoryRows();
        clampScroll();
        layoutRows();

        // Bottom footer buttons
        int btnW = Math.min(130, (panelWidth - 16) / 3);
        int footerY = height - 28;
        int totalFooterW = btnW * 3 + 16;
        int startX = (width - totalFooterW) / 2;

        addButton(com.ic2port.fabric.v116.util.Btn119.builder(com.ic2port.fabric.v116.util.Text119.translatable("config.ic2port.reset"), b -> {
            this.draft = PortConfig.defaults().toBuilder().recyclerBlacklist(this.draft.build().recyclerBlacklist());
            this.scrollOffset = 0;
            /*? >=1.19 {*//*clearAndInit();*//*?} else {*/buttons.clear(); children.clear(); init();/*?}*/
        }).dimensions(startX, footerY, btnW, 20).build());

        addButton(com.ic2port.fabric.v116.util.Btn119.builder(com.ic2port.fabric.v116.util.Text119.translatable("config.ic2port.cancel"), b -> close())
                .dimensions(startX + btnW + 8, footerY, btnW, 20).build());

        addButton(com.ic2port.fabric.v116.util.Btn119.builder(com.ic2port.fabric.v116.util.Text119.translatable("config.ic2port.save"), b -> {
            Ic2Config1201.save(draft.build());
            close();
        }).dimensions(startX + (btnW + 8) * 2, footerY, btnW, 20).build());
    }

    private void buildCategoryRows() {
        PortConfig current = draft.build();
        switch (activeCategory) {
    case SAFETY:
        {
            addToggle("enable_overvoltage_explosions", current.enableOvervoltageExplosions(),
                        v -> draft.enableOvervoltageExplosions(v));
                addToggle("enable_cable_electrocution", current.enableCableElectrocution(),
                        v -> draft.enableCableElectrocution(v));
                addToggle("enable_cable_loss", current.enableCableLoss(),
                        v -> draft.enableCableLoss(v));
                addDoubleSlider("cable_loss_factor", current.cableLossFactor(), 0.0, 5.0, 0.05,
                        v -> String.format(Locale.ROOT, "%.2fx", v), v -> draft.cableLossFactor(v));
                addDoubleSlider("cable_loss_per_block", current.cableLossPerBlock(), 0.0, 10.0, 1.0,
                        v -> String.format(Locale.ROOT, "+%.0f EU/b", v),
                        v -> draft.cableLossPerBlock(Math.max(0L, Math.round(v))));
                addToggle("enable_radiation", current.enableRadiation(),
                        v -> draft.enableRadiation(v));
                addToggle("enable_reactor_meltdown", current.enableReactorMeltdown(),
                        v -> draft.enableReactorMeltdown(v));
                addToggle("enable_steam_boiler_explosions", current.enableSteamBoilerExplosions(),
                        v -> draft.enableSteamBoilerExplosions(v));
                addToggle("enable_nuke", current.enableNuke(),
                        v -> draft.enableNuke(v));
                addDoubleSlider("explosion_power_limit", current.explosionPowerLimit(), 0.0, 100.0, 1.0,
                        v -> String.format(Locale.ROOT, "%.0f", v), v -> draft.explosionPowerLimit(v.floatValue()));
                addDoubleSlider("nuke_explosion_power_limit", current.nukeExplosionPowerLimit(), 0.0, 150.0, 1.0,
                        v -> String.format(Locale.ROOT, "%.0f", v), v -> draft.nukeExplosionPowerLimit(v.floatValue()));
                addToggle("quantum_speed_on_sprint", current.quantumSpeedOnSprint(),
                        v -> draft.quantumSpeedOnSprint(v));
        }
        break;
    case GENERATORS:
        {
            addDoubleSlider("global_eu_generation_factor", current.globalEuGenerationFactor(), 0.0, 10.0, 0.1,
                        v -> String.format(Locale.ROOT, "%.1fx", v), v -> draft.globalEuGenerationFactor(v));
                addDoubleSlider("coal_factor", current.coalFactor(), 0.0, 5.0, 0.1,
                        v -> String.format(Locale.ROOT, "%.1fx", v), v -> draft.coalFactor(v));
                addDoubleSlider("geothermal_factor", current.geothermalFactor(), 0.0, 5.0, 0.1,
                        v -> String.format(Locale.ROOT, "%.1fx", v), v -> draft.geothermalFactor(v));
                addDoubleSlider("solar_factor", current.solarFactor(), 0.0, 5.0, 0.1,
                        v -> String.format(Locale.ROOT, "%.1fx", v), v -> draft.solarFactor(v));
                addDoubleSlider("wind_factor", current.windFactor(), 0.0, 5.0, 0.1,
                        v -> String.format(Locale.ROOT, "%.1fx", v), v -> draft.windFactor(v));
                addDoubleSlider("water_factor", current.waterFactor(), 0.0, 5.0, 0.1,
                        v -> String.format(Locale.ROOT, "%.1fx", v), v -> draft.waterFactor(v));
                addDoubleSlider("nuclear_factor", current.nuclearFactor(), 0.0, 5.0, 0.1,
                        v -> String.format(Locale.ROOT, "%.1fx", v), v -> draft.nuclearFactor(v));
                addDoubleSlider("rtg_factor", current.rtgFactor(), 0.0, 5.0, 0.1,
                        v -> String.format(Locale.ROOT, "%.1fx", v), v -> draft.rtgFactor(v));
                addDoubleSlider("semifluid_factor", current.semifluidFactor(), 0.0, 5.0, 0.1,
                        v -> String.format(Locale.ROOT, "%.1fx", v), v -> draft.semifluidFactor(v));
                addDoubleSlider("kinetic_factor", current.kineticFactor(), 0.0, 5.0, 0.1,
                        v -> String.format(Locale.ROOT, "%.1fx", v), v -> draft.kineticFactor(v));
                addDoubleSlider("stirling_factor", current.stirlingFactor(), 0.0, 5.0, 0.1,
                        v -> String.format(Locale.ROOT, "%.1fx", v), v -> draft.stirlingFactor(v));
        }
        break;
    case WORLDGEN:
        {
            addToggle("enable_world_generation", current.enableWorldGeneration(),
                        v -> draft.enableWorldGeneration(v));
                addToggle("generate_tin_ore", current.generateTinOre(),
                        v -> draft.generateTinOre(v));
                addToggle("generate_lead_ore", current.generateLeadOre(),
                        v -> draft.generateLeadOre(v));
                addToggle("generate_silver_ore", current.generateSilverOre(),
                        v -> draft.generateSilverOre(v));
                addToggle("generate_uranium_ore", current.generateUraniumOre(),
                        v -> draft.generateUraniumOre(v));
                addToggle("generate_rubber_trees", current.generateRubberTrees(),
                        v -> draft.generateRubberTrees(v));
                addDoubleSlider("rubber_tree_chance_factor", current.rubberTreeChanceFactor(), 0.0, 4.0, 0.1,
                        v -> String.format(Locale.ROOT, "%.1fx", v), v -> draft.rubberTreeChanceFactor(v));
        }
        break;
    case BALANCE:
        {
            addDoubleSlider("network_node_limit", current.networkNodeLimit(), 16.0, 65536.0, 16.0,
                        v -> String.format(Locale.ROOT, "%.0f", v),
                        v -> draft.networkNodeLimit(Math.max(1, (int) Math.round(v))));
                addDoubleSlider("uu_energy_cost", current.uuEnergyCost() / 1000.0, 1.0, 50000.0, 1.0,
                        v -> String.format(Locale.ROOT, "%.0fk EU", v),
                        v -> draft.uuEnergyCost(Math.max(1000L, Math.round(v) * 1000L)));
                addDoubleSlider("recycler_chance_denominator", current.recyclerChanceDenominator(), 1.0, 64.0, 1.0,
                        v -> "1 / " + (int) Math.round(v),
                        v -> draft.recyclerChanceDenominator(Math.max(1, (int) Math.round(v))));
                addDoubleSlider("energy_retained_storage_drops", current.energyRetainedInStorageBlockDrops(), 0.0, 1.0, 0.05,
                        v -> String.format(Locale.ROOT, "%.0f%%", v * 100.0),
                        v -> draft.energyRetainedInStorageBlockDrops(v));
                addDoubleSlider("chunk_loader_eu_per_chunk", current.chunkLoaderEuPerChunk(), 0.0, 10.0, 0.25,
                        v -> String.format(Locale.ROOT, "%.2f EU/t", v),
                        v -> draft.chunkLoaderEuPerChunk(v));
        }
        break;
}
    }

    private void addToggle(String keySuffix, boolean initial, Consumer<Boolean> setter) {
        String baseKey = "config.ic2port.option." + keySuffix;
        int controlW = Math.min(130, panelWidth / 3);
        int controlX = panelLeft + panelWidth - controlW - 12;
        int baseY = rows.size() * ROW_STEP;
        final boolean[] val = new boolean[] { initial };
        final net.minecraft.text.Text baseText = com.ic2port.fabric.v116.util.Text119.translatable(baseKey);
        ButtonWidget btn = new ButtonWidget(controlX, 0, controlW, 20,
                com.ic2port.fabric.v116.util.Text119.translatable(val[0] ? "options.on" : "options.off"),
                button -> {
                    val[0] = !val[0];
                    button.setMessage(com.ic2port.fabric.v116.util.Text119.translatable(val[0] ? "options.on" : "options.off"));
                    setter.accept(val[0]);
                });
        children.add(btn);
        rows.add(new OptionRow(baseText, btn, baseY, baseKey + ".tooltip"));
    }

    private void addDoubleSlider(String keySuffix, double initial, double min, double max, double step,
                                 Function<Double, String> formatter, Consumer<Double> setter) {
        String baseKey = "config.ic2port.option." + keySuffix;
        int controlW = Math.min(130, panelWidth / 3);
        int controlX = panelLeft + panelWidth - controlW - 12;
        int baseY = rows.size() * ROW_STEP;
        SteppedSlider slider = new SteppedSlider(
                controlX, 0, controlW, 20, min, max, step, initial, formatter, setter);
        //? if >=1.19.3 {
        /*slider.setTooltip(com.ic2port.fabric.v116.util.Btn119.tooltipOf(com.ic2port.fabric.v116.util.Text119.translatable(baseKey + ".tooltip")));
        *///?}
        children.add(slider);
        rows.add(new OptionRow(com.ic2port.fabric.v116.util.Text119.translatable(baseKey), slider, baseY, baseKey + ".tooltip"));
    }

    private int maxScroll() {
        int contentHeight = rows.size() * ROW_STEP + 6;
        int viewHeight = Math.max(1, listBottom - listTop);
        return Math.max(0, contentHeight - viewHeight);
    }

    private void clampScroll() {
        scrollOffset = MathHelper.clamp(scrollOffset, 0.0, maxScroll());
    }

    private void layoutRows() {
        int scroll = (int) Math.round(scrollOffset);
        for (OptionRow row : rows) {
            int y = listTop + 4 + row.baseY() - scroll;
            row.control().y = y + 2;
            boolean vis = (y + ROW_H) > listTop && y < listBottom;
            row.control().visible = vis;
            row.control().active = vis;
            if (!vis && getFocused() == row.control()) setFocused(null);
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double amount) {
        if (mouseY >= listTop && mouseY <= listBottom && maxScroll() > 0) {
            scrollOffset = MathHelper.clamp(scrollOffset - amount * 18.0, 0.0, maxScroll());
            layoutRows();
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, amount);
    }

    private boolean isRowControl(Object child) {
        for (OptionRow row : rows) {
            if (row.control() == child) return true;
        }
        return false;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        boolean inList = mouseY >= listTop && mouseY < listBottom;
        for (net.minecraft.client.gui.Element child : children()) {
            if (!inList && isRowControl(child)) continue;
            if (child.mouseClicked(mouseX, mouseY, button)) {
                setFocused(child);
                if (button == 0) setDragging(true);
                return true;
            }
        }
        setFocused(null);
        return false;
    }

    @Override
    public void render(MatrixStack matrices, int mouseX, int mouseY, float delta) {
        Draw119 context = Draw119.of(matrices);
        renderBackground(context.getMatrices());
        context.drawCenteredTextWithShadow(textRenderer, title, width / 2, 10, 0xFFFFFF);

        int noticeY = 50;
        if (client != null && client.world != null && !client.isIntegratedServerRunning()) {
            OriginalGui1201.drawFittedTitle(context, textRenderer,
                    com.ic2port.fabric.v116.util.Text119.translatable("config.ic2port.dedicated_server_notice"),
                    panelLeft, noticeY, panelWidth, 0xFFBB44);
            noticeY += 14;
        }
        if (activeCategory == Category.WORLDGEN) {
            OriginalGui1201.drawFittedTitle(context, textRenderer,
                    com.ic2port.fabric.v116.util.Text119.translatable("config.ic2port.worldgen_restart_notice"),
                    panelLeft, noticeY, panelWidth, 0xFFCC55);
        }

        // Scrollable background box
        context.fill(panelLeft, listTop, panelLeft + panelWidth, listBottom, 0x77000000);
        context.drawBorder(panelLeft, listTop, panelWidth, listBottom - listTop, 0xFF555555);

        int scroll = (int) Math.round(scrollOffset);
        int labelMaxW = panelWidth - Math.min(130, panelWidth / 3) - 24;
        boolean inList = mouseY >= listTop && mouseY < listBottom;
        int rowMouseX = inList ? mouseX : -1;
        int rowMouseY = inList ? mouseY : -1;
        if (listBottom > listTop + 2) {
            context.enableScissor(panelLeft + 1, listTop + 1, panelLeft + panelWidth - 1, listBottom - 1);
            try {
            for (OptionRow row : rows) {
                int y = listTop + 4 + row.baseY() - scroll;
                if (y + ROW_H <= listTop || y >= listBottom) continue;
                context.fill(panelLeft + 4, y, panelLeft + panelWidth - 10, y + ROW_H, 0x33222222);
                OriginalGui1201.drawFittedTitle(context, textRenderer, row.label(),
                        panelLeft + 10, y + 8, labelMaxW, 0xEAEAEA);
                row.control().render(context.getMatrices(), rowMouseX, rowMouseY, delta);
            }
            } finally {
                context.disableScissor();
            }
        }

        // Scrollbar
        int maxS = maxScroll();
        if (maxS > 0) {
            int trackX = panelLeft + panelWidth - 6;
            int trackH = listBottom - listTop - 4;
            int thumbH = Math.max(18, (int) (trackH * (double) trackH / (trackH + maxS)));
            int thumbY = listTop + 2 + (int) ((trackH - thumbH) * (scrollOffset / maxS));
            context.fill(trackX, listTop + 2, trackX + 4, listBottom - 2, 0xFF222222);
            context.fill(trackX, thumbY, trackX + 4, thumbY + thumbH, 0xFFAAAAAA);
        }

        super.render(context.getMatrices(), mouseX, mouseY, delta);

        if (inList) {
            for (OptionRow row : rows) {
                int y = listTop + 4 + row.baseY() - scroll;
                if (y + ROW_H <= listTop || y >= listBottom) continue;
                if (mouseX >= panelLeft + 4 && mouseX < panelLeft + panelWidth - 10
                        && mouseY >= y && mouseY < y + ROW_H) {
                    context.drawTooltip(textRenderer, com.ic2port.fabric.v116.util.Text119.translatable(row.tooltipKey()), mouseX, mouseY);
                    break;
                }
            }
        }
    }

    public void close() {
        if (client != null) {
            client.openScreen(parent);
        }
    }

    private static final class SteppedSlider extends SliderWidget {
        private final double min;
        private final double max;
        private final double step;
        private final Function<Double, String> formatter;
        private final Consumer<Double> setter;

        SteppedSlider(int x, int y, int width, int height,
                      double min, double max, double step, double initial,
                      Function<Double, String> formatter, Consumer<Double> setter) {
            super(x, y, width, height, com.ic2port.fabric.v116.util.Text119.empty(),
                    MathHelper.clamp((initial - min) / Math.max(1e-9, max - min), 0.0, 1.0));
            this.min = min;
            this.max = max;
            this.step = step;
            this.formatter = formatter;
            this.setter = setter;
            updateMessage();
        }

        private double snappedValue() {
            double raw = min + this.value * (max - min);
            if (step > 0) {
                raw = Math.round(raw / step) * step;
            }
            return MathHelper.clamp(raw, min, max);
        }

        @Override
        protected void updateMessage() {
            setMessage(com.ic2port.fabric.v116.util.Text119.literal(formatter.apply(snappedValue())));
        }

        @Override
        protected void applyValue() {
            setter.accept(snappedValue());
        }
    }
}
