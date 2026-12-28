package com.ic2port.fabric.v121.screen;

import com.ic2port.core.config.PortConfig;
import com.ic2port.fabric.v121.config.Ic2Config1201;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.tooltip.Tooltip;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.gui.widget.CyclingButtonWidget;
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

    private record OptionRow(Text label, ClickableWidget control, int baseY) { }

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
        super(Text.translatable("config.ic2port.title"));
        this.parent = parent;
        this.draft = Ic2Config1201.get().toBuilder();
    }

    public Category activeCategory() { return activeCategory; }

    public void selectCategory(Category category) {
        if (category == null || category == activeCategory) return;
        this.activeCategory = category;
        this.scrollOffset = 0;
        clearAndInit();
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
            String fullLabel = Text.translatable(cat.translationKey()).getString();
            int maxLabelW = Math.max(12, tabW - 6);
            String shownLabel = textRenderer.getWidth(fullLabel) > maxLabelW
                    ? textRenderer.trimToWidth(fullLabel, Math.max(4, maxLabelW - textRenderer.getWidth(".."))) + ".."
                    : fullLabel;
            ButtonWidget tab = ButtonWidget.builder(Text.literal(shownLabel), b -> selectCategory(cat))
                    .dimensions(x, 26, tabW, 20)
                    .build();
            tab.active = cat != activeCategory;
            tabButtons.add(tab);
            addDrawableChild(tab);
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

        addDrawableChild(ButtonWidget.builder(Text.translatable("config.ic2port.reset"), b -> {
            this.draft = PortConfig.defaults().toBuilder().recyclerBlacklist(this.draft.build().recyclerBlacklist());
            this.scrollOffset = 0;
            clearAndInit();
        }).dimensions(startX, footerY, btnW, 20).build());

        addDrawableChild(ButtonWidget.builder(Text.translatable("config.ic2port.cancel"), b -> close())
                .dimensions(startX + btnW + 8, footerY, btnW, 20).build());

        addDrawableChild(ButtonWidget.builder(Text.translatable("config.ic2port.save"), b -> {
            Ic2Config1201.save(draft.build());
            close();
        }).dimensions(startX + (btnW + 8) * 2, footerY, btnW, 20).build());
    }

    private void buildCategoryRows() {
        PortConfig current = draft.build();
        switch (activeCategory) {
            case SAFETY -> {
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
                addDoubleSlider("explosion_power_limit", current.explosionPowerLimit(), 5.0, 100.0, 1.0,
                        v -> String.format(Locale.ROOT, "%.0f", v), v -> draft.explosionPowerLimit(v.floatValue()));
                addDoubleSlider("nuke_explosion_power_limit", current.nukeExplosionPowerLimit(), 5.0, 150.0, 1.0,
                        v -> String.format(Locale.ROOT, "%.0f", v), v -> draft.nukeExplosionPowerLimit(v.floatValue()));
                addToggle("quantum_speed_on_sprint", current.quantumSpeedOnSprint(),
                        v -> draft.quantumSpeedOnSprint(v));
            }
            case GENERATORS -> {
                addDoubleSlider("global_eu_generation_factor", current.globalEuGenerationFactor(), 0.1, 10.0, 0.1,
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
            case WORLDGEN -> {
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
                addDoubleSlider("rubber_tree_chance_factor", current.rubberTreeChanceFactor(), 0.1, 4.0, 0.1,
                        v -> String.format(Locale.ROOT, "%.1fx", v), v -> draft.rubberTreeChanceFactor(v));
            }
            case BALANCE -> {
                addDoubleSlider("network_node_limit", current.networkNodeLimit(), 256.0, 32768.0, 256.0,
                        v -> String.format(Locale.ROOT, "%.0f", v),
                        v -> draft.networkNodeLimit(Math.max(256, (int) Math.round(v))));
                addDoubleSlider("uu_energy_cost", current.uuEnergyCost() / 1000.0, 100.0, 10000.0, 100.0,
                        v -> String.format(Locale.ROOT, "%.0fk EU", v),
                        v -> draft.uuEnergyCost(Math.max(1000L, Math.round(v) * 1000L)));
                addDoubleSlider("recycler_chance_denominator", current.recyclerChanceDenominator(), 1.0, 32.0, 1.0,
                        v -> "1 / " + (int) Math.round(v),
                        v -> draft.recyclerChanceDenominator(Math.max(1, (int) Math.round(v))));
                addDoubleSlider("energy_retained_storage_drops", current.energyRetainedInStorageBlockDrops(), 0.0, 1.0, 0.05,
                        v -> String.format(Locale.ROOT, "%.0f%%", v * 100.0),
                        v -> draft.energyRetainedInStorageBlockDrops(v));
                addDoubleSlider("chunk_loader_eu_per_chunk", current.chunkLoaderEuPerChunk(), 0.0, 10.0, 0.25,
                        v -> String.format(Locale.ROOT, "%.2f EU/t", v),
                        v -> draft.chunkLoaderEuPerChunk(v));
            }
        }
    }

    private void addToggle(String keySuffix, boolean initial, Consumer<Boolean> setter) {
        String baseKey = "config.ic2port.option." + keySuffix;
        int controlW = Math.min(130, panelWidth / 3);
        int controlX = panelLeft + panelWidth - controlW - 12;
        int baseY = rows.size() * ROW_STEP;
        CyclingButtonWidget<Boolean> btn = CyclingButtonWidget.onOffBuilder(initial)
                .omitKeyText()
                .tooltip(v -> Tooltip.of(Text.translatable(baseKey + ".tooltip")))
                .build(controlX, 0, controlW, 20, Text.translatable(baseKey), (button, val) -> setter.accept(val));
        addSelectableChild(btn);
        rows.add(new OptionRow(Text.translatable(baseKey), btn, baseY));
    }

    private void addDoubleSlider(String keySuffix, double initial, double min, double max, double step,
                                 Function<Double, String> formatter, Consumer<Double> setter) {
        String baseKey = "config.ic2port.option." + keySuffix;
        int controlW = Math.min(130, panelWidth / 3);
        int controlX = panelLeft + panelWidth - controlW - 12;
        int baseY = rows.size() * ROW_STEP;
        SteppedSlider slider = new SteppedSlider(
                controlX, 0, controlW, 20, min, max, step, initial, formatter, setter);
        slider.setTooltip(Tooltip.of(Text.translatable(baseKey + ".tooltip")));
        addSelectableChild(slider);
        rows.add(new OptionRow(Text.translatable(baseKey), slider, baseY));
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
            row.control().setY(y + 2);
            boolean vis = (y + ROW_H) > listTop && y < listBottom;
            row.control().visible = vis;
            row.control().active = vis;
            if (!vis && getFocused() == row.control()) setFocused(null);
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        double amount = verticalAmount;
        if (mouseY >= listTop && mouseY <= listBottom && maxScroll() > 0) {
            scrollOffset = MathHelper.clamp(scrollOffset - amount * 18.0, 0.0, maxScroll());
            layoutRows();
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    private boolean isRowControl(Object child) {
        for (OptionRow row : rows) {
            if (row.control() == child) return true;
        }
        return false;
    }

    //? if <1.21.9 {
    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        boolean inList = mouseY >= listTop && mouseY < listBottom;
        for (var child : children()) {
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
    //? } else {
    /*@Override
    public boolean mouseClicked(net.minecraft.client.gui.Click click, boolean doubled) {
        boolean inList = click.y() >= listTop && click.y() < listBottom;
        for (var child : children()) {
            if (!inList && isRowControl(child)) continue;
            if (child.mouseClicked(click, doubled)) {
                setFocused(child);
                if (click.button() == 0) setDragging(true);
                return true;
            }
        }
        setFocused(null);
        return false;
    }*/
    //? }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        super.renderBackground(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(textRenderer, title, width / 2, 10, 0xFFFFFFFF);

        int noticeY = 50;
        if (client != null && client.world != null && !client.isIntegratedServerRunning()) {
            OriginalGui1201.drawFittedTitle(context, textRenderer,
                    Text.translatable("config.ic2port.dedicated_server_notice"),
                    panelLeft, noticeY, panelWidth, 0xFFFFBB44);
            noticeY += 14;
        }
        if (activeCategory == Category.WORLDGEN) {
            OriginalGui1201.drawFittedTitle(context, textRenderer,
                    Text.translatable("config.ic2port.worldgen_restart_notice"),
                    panelLeft, noticeY, panelWidth, 0xFFFFCC55);
        }

        // Scrollable background box
        context.fill(panelLeft, listTop, panelLeft + panelWidth, listBottom, 0x77000000);
        //? if <1.21.9 {
        context.drawBorder(panelLeft, listTop, panelWidth, listBottom - listTop, 0xFF555555);
        //? } else {
        /*context.drawStrokedRectangle(panelLeft, listTop, panelWidth, listBottom - listTop, 0xFF555555);*/
        //? }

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
                        panelLeft + 10, y + 8, labelMaxW, 0xFFEAEAEA);
                row.control().render(context, rowMouseX, rowMouseY, delta);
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
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
    }

    @Override
    public void close() {
        if (client != null) {
            client.setScreen(parent);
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
            super(x, y, width, height, Text.empty(),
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
            setMessage(Text.literal(formatter.apply(snappedValue())));
        }

        @Override
        protected void applyValue() {
            setter.accept(snappedValue());
        }
    }
}
