package com.ic2port.fabric.v116.screen;

import com.ic2port.fabric.v116.Ic2PortFabric1201;
import com.ic2port.fabric.v116.screen.GuideBookData1201.ChapterSpec;
import com.ic2port.fabric.v116.screen.GuideBookData1201.FlowStep;
import com.ic2port.fabric.v116.screen.GuideBookData1201.LayerSpec;
import com.ic2port.fabric.v116.screen.GuideBookData1201.PageSpec;
import com.ic2port.fabric.v116.screen.GuideBookData1201.TableRow;
import com.ic2port.fabric.v116.screen.GuideBookData1201.VisualKind;
import com.ic2port.fabric.v116.screen.GuideBookData1201.VisualSpec;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import com.ic2port.fabric.v116.util.Draw119;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.resource.language.I18n;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import com.ic2port.fabric.v116.util.Reg119;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import org.lwjgl.glfw.GLFW;

/**
 * Interactive 12-chapter (36-page) IC2 Engineer's Manual GUI with searchable chapter list,
 * 6 visual diagram renderers (crafting 3x3, flow chains, spec tables, reactor grid, multiblock layers,
 * showcase pedestals), live item tooltips, mouse-wheel scroll, and keyboard navigation.
 */
public final class GuideBookScreen1201 extends Screen {
    public static final int PANEL_W = 392;
    public static final int PANEL_H = 228;
    public static final int CHAPTERS = GuideBookData1201.CHAPTERS.size();
    public static final int PAGES_PER_CHAPTER = GuideBookData1201.PAGES_PER_CHAPTER;

    private static final int SIDEBAR_X_OFF = 6;
    private static final int SIDEBAR_W = 122;
    private static final int VISIBLE_SIDEBAR_ROWS = 9;
    private static final int ROW_H = 21;

    private static final int PANE_X_OFF = 132;
    private static final int VIS_X_OFF = 138;
    private static final int VIS_Y_OFF = 43;
    private static final int VIS_W = 240;
    private static final int VIS_H = 66;

    private static final int BODY_X_OFF = 138;
    private static final int BODY_Y_OFF = 114;
    private static final int BODY_W = 236;
    private static final int BODY_MAX_LINES = 8;

    private static int lastChapter;
    private static int lastPage;

    private final Map<String, ItemStack> stackCache = new HashMap<>();
    private final List<SearchHit> searchHits = new ArrayList<>();

    private int chapter;
    private int page;
    private int bodyScrollLines;
    private int sidebarScroll;
    private String lastQuery = "";
    private TextFieldWidget searchField;
    private ButtonWidget prevBtn;
    private ButtonWidget nextBtn;

    private static final class SearchHit {
    private final int chapter;
    private final int page;
    private final String iconId;
    private final Text label;
    private SearchHit(int chapter, int page, String iconId, Text label) {
        this.chapter = chapter;
        this.page = page;
        this.iconId = iconId;
        this.label = label;
    }
    public int chapter() { return this.chapter; }
    public int page() { return this.page; }
    public String iconId() { return this.iconId; }
    public Text label() { return this.label; }
    @Override public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof SearchHit)) return false;
        SearchHit that = (SearchHit) o;
        return java.util.Objects.equals(this.chapter, that.chapter) && java.util.Objects.equals(this.page, that.page) && java.util.Objects.equals(this.iconId, that.iconId) && java.util.Objects.equals(this.label, that.label);
    }
    @Override public int hashCode() { return java.util.Objects.hash(this.chapter, this.page, this.iconId, this.label); }
    @Override public String toString() { return "SearchHit[chapter=" + this.chapter + ", page=" + this.page + ", iconId=" + this.iconId + ", label=" + this.label + "]"; }
}

    public GuideBookScreen1201() {
        super(com.ic2port.fabric.v116.util.Text119.translatable("guide.ic2port.title"));
        this.chapter = MathHelper.clamp(lastChapter, 0, CHAPTERS - 1);
        this.page = MathHelper.clamp(lastPage, 0, PAGES_PER_CHAPTER - 1);
        ensureSelectedChapterVisible();
    }

    public int chapterCount() { return CHAPTERS; }
    public int pageCount() { return PAGES_PER_CHAPTER; }

    public void select(int ch, int pg) {
        this.chapter = MathHelper.clamp(ch, 0, CHAPTERS - 1);
        this.page = MathHelper.clamp(pg, 0, PAGES_PER_CHAPTER - 1);
        this.bodyScrollLines = 0;
        lastChapter = this.chapter;
        lastPage = this.page;
        if (!isSearchActive()) {
            ensureSelectedChapterVisible();
        }
        updateNavButtons();
    }

    private void ensureSelectedChapterVisible() {
        int maxScroll = Math.max(0, CHAPTERS - VISIBLE_SIDEBAR_ROWS);
        if (chapter < sidebarScroll) {
            sidebarScroll = chapter;
        } else if (chapter >= sidebarScroll + VISIBLE_SIDEBAR_ROWS) {
            sidebarScroll = chapter - VISIBLE_SIDEBAR_ROWS + 1;
        }
        sidebarScroll = MathHelper.clamp(sidebarScroll, 0, maxScroll);
    }

    public int currentWrappedLineCount() {
        if (textRenderer == null) return 0;
        return textRenderer.wrapLines(com.ic2port.fabric.v116.util.Text119.translatable(currentPage().bodyKey()), BODY_W).size();
    }

    private PageSpec currentPage() {
        return GuideBookData1201.CHAPTERS.get(chapter).pages().get(page);
    }

    @Override
    protected void init() {
        super.init();
        int x = (width - PANEL_W) / 2;
        int y = (height - PANEL_H) / 2;

        searchField = addButton(new TextFieldWidget(
                textRenderer, x + 216, y + 6, 150, 15, com.ic2port.fabric.v116.util.Text119.translatable("guide.ic2port.search")));
        searchField.setMaxLength(48);
        searchField.setText(lastQuery);
        searchField.setChangedListener(text -> {
            lastQuery = text;
            rebuildSearchHits();
        });

        addButton(com.ic2port.fabric.v116.util.Btn119.builder(com.ic2port.fabric.v116.util.Text119.literal("\u00D7"), b -> onClose())
                .dimensions(x + PANEL_W - 21, y + 5, 16, 16).build());
        prevBtn = addButton(com.ic2port.fabric.v116.util.Btn119.builder(com.ic2port.fabric.v116.util.Text119.literal("<"), b -> turnPage(-1))
                .dimensions(x + VIS_X_OFF, y + 201, 22, 16).build());
        nextBtn = addButton(com.ic2port.fabric.v116.util.Btn119.builder(com.ic2port.fabric.v116.util.Text119.literal(">"), b -> turnPage(1))
                .dimensions(x + VIS_X_OFF + VIS_W - 22, y + 201, 22, 16).build());

        rebuildSearchHits();
        sidebarScroll = Math.max(0, sidebarScroll);
        updateNavButtons();
    }

    private boolean isSearchActive() {
        return lastQuery != null && !com.ic2port.fabric.v116.util.Col116.isBlank(lastQuery);
    }

    private void rebuildSearchHits() {
        searchHits.clear();
        sidebarScroll = 0;
        if (!isSearchActive()) {
            ensureSelectedChapterVisible();
            return;
        }
        String needle = lastQuery.trim().toLowerCase(Locale.ROOT);
        for (int c = 0; c < CHAPTERS; c++) {
            ChapterSpec ch = GuideBookData1201.CHAPTERS.get(c);
            String chName = I18n.translate(ch.nameKey());
            for (int p = 0; p < ch.pages().size(); p++) {
                PageSpec pg = ch.pages().get(p);
                String title = I18n.translate(pg.titleKey());
                String body = I18n.translate(pg.bodyKey());
                boolean match = chName.toLowerCase(Locale.ROOT).contains(needle)
                        || title.toLowerCase(Locale.ROOT).contains(needle)
                        || body.toLowerCase(Locale.ROOT).contains(needle)
                        || matchesVisualItems(pg.visual(), needle);
                if (match) {
                    String icon = primaryIconForPage(ch, pg);
                    searchHits.add(new SearchHit(c, p, icon, com.ic2port.fabric.v116.util.Text119.translatable(pg.titleKey())));
                }
            }
        }
    }

    private boolean matchesVisualItems(VisualSpec v, String needle) {
        for (String id : v.showcaseIds()) {
            if (itemNameMatches(id, needle)) return true;
        }
        for (FlowStep s : v.steps()) {
            if (itemNameMatches(s.itemId(), needle)) return true;
        }
        for (TableRow r : v.rows()) {
            if (itemNameMatches(r.iconId(), needle)) return true;
        }
        for (String g : v.grid()) {
            if (g != null && itemNameMatches(g, needle)) return true;
        }
        return v.outputId() != null && itemNameMatches(v.outputId(), needle);
    }

    private boolean itemNameMatches(String id, String needle) {
        if (id == null) return false;
        if (id.toLowerCase(Locale.ROOT).contains(needle)) return true;
        ItemStack st = iconStack(id);
        return !st.isEmpty() && st.getName().getString().toLowerCase(Locale.ROOT).contains(needle);
    }

    private static String primaryIconForPage(ChapterSpec ch, PageSpec pg) {
        VisualSpec v = pg.visual();
        if (v.outputId() != null) return v.outputId();
        if (!v.showcaseIds().isEmpty()) return v.showcaseIds().get(0);
        if (!v.steps().isEmpty()) return v.steps().get(0).itemId();
        if (!v.rows().isEmpty()) return v.rows().get(0).iconId();
        return ch.iconId();
    }

    private void updateNavButtons() {
        if (prevBtn != null) prevBtn.active = page > 0 || chapter > 0;
        if (nextBtn != null) nextBtn.active = page < PAGES_PER_CHAPTER - 1 || chapter < CHAPTERS - 1;
    }

    private void turnPage(int delta) {
        int nextPg = page + delta;
        int nextCh = chapter;
        if (nextPg < 0 && nextCh > 0) {
            nextCh--;
            nextPg = PAGES_PER_CHAPTER - 1;
        } else if (nextPg >= PAGES_PER_CHAPTER && nextCh < CHAPTERS - 1) {
            nextCh++;
            nextPg = 0;
        }
        select(nextCh, nextPg);
        playPageTurn();
    }

    private void playPageTurn() {
        if (client != null && client.player != null) {
            client.player.playSound(SoundEvents.ITEM_BOOK_PAGE_TURN, 0.5f, 1.0f);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            int x = (width - PANEL_W) / 2;
            int y = (height - PANEL_H) / 2;
            int rowX = x + 8;
            if (mouseX >= rowX && mouseX < rowX + 114) {
                int entryCount = isSearchActive() ? searchHits.size() : CHAPTERS;
                for (int r = 0; r < VISIBLE_SIDEBAR_ROWS; r++) {
                    int idx = sidebarScroll + r;
                    if (idx >= entryCount) break;
                    int rowY = y + 30 + r * ROW_H;
                    if (mouseY >= rowY && mouseY < rowY + 20) {
                        if (searchField != null) searchField.setTextFieldFocused(false);
                        setFocused(null);
                        if (isSearchActive()) {
                            SearchHit hit = searchHits.get(idx);
                            select(hit.chapter(), hit.page());
                        } else {
                            select(idx, 0);
                        }
                        playPageTurn();
                        return true;
                    }
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double amount) {
        int x = (width - PANEL_W) / 2;
        if (mouseX < x + PANE_X_OFF) {
            int total = isSearchActive() ? searchHits.size() : CHAPTERS;
            int maxSideScroll = Math.max(0, total - VISIBLE_SIDEBAR_ROWS);
            if (maxSideScroll > 0) {
                sidebarScroll = MathHelper.clamp(sidebarScroll + (amount > 0 ? -1 : 1), 0, maxSideScroll);
                return true;
            }
        } else {
            int total = currentWrappedLineCount();
            int maxScroll = Math.max(0, total - BODY_MAX_LINES);
            if (maxScroll > 0) {
                bodyScrollLines = MathHelper.clamp(bodyScrollLines + (amount > 0 ? -1 : 1), 0, maxScroll);
                return true;
            }
        }
        return super.mouseScrolled(mouseX, mouseY, amount);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (searchField != null && searchField.isFocused()) {
            if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
                if (!searchField.getText().isEmpty()) {
                    searchField.setText("");
                } else {
                    //? if >=1.19.4 {
        /*searchField.setFocused(false);
        *///?} else {
        searchField.setTextFieldFocused(false);
        //?}
                }
                return true;
            }
            return super.keyPressed(keyCode, scanCode, modifiers);
        }
        if (keyCode == GLFW.GLFW_KEY_LEFT) { turnPage(-1); return true; }
        if (keyCode == GLFW.GLFW_KEY_RIGHT) { turnPage(1); return true; }
        if (keyCode == GLFW.GLFW_KEY_UP && chapter > 0) { select(chapter - 1, 0); playPageTurn(); return true; }
        if (keyCode == GLFW.GLFW_KEY_DOWN && chapter < CHAPTERS - 1) { select(chapter + 1, 0); playPageTurn(); return true; }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void render(MatrixStack matrices, int mouseX, int mouseY, float delta) {
        Draw119 context = Draw119.of(matrices);
        renderBackground(context.getMatrices());
        int x = (width - PANEL_W) / 2;
        int y = (height - PANEL_H) / 2;

        // Outer beveled industrial frame
        context.fill(x, y, x + PANEL_W, y + PANEL_H, 0xFF1F2329);
        context.fill(x + 1, y + 1, x + PANEL_W - 1, y + PANEL_H - 1, 0xFF5A626E);
        context.fill(x + 3, y + 3, x + PANEL_W - 3, y + PANEL_H - 3, 0xFF3A3F47);

        // Header bar
        context.fill(x + 4, y + 4, x + PANEL_W - 4, y + 24, 0xFF272C34);
        context.drawItem(iconStack("wrench"), x + 7, y + 6);
        OriginalGui1201.drawFittedTitle(context, textRenderer, title, x + 26, y + 10, 184, 0xFFF3F6FA);

        renderSidebar(context, x, y, mouseX, mouseY);

        // Right reading pane (parchment inset)
        context.fill(x + PANE_X_OFF - 1, y + 26, x + PANEL_W - 5, y + PANEL_H - 5, 0xFF525861);
        context.fill(x + PANE_X_OFF, y + 27, x + PANEL_W - 6, y + PANEL_H - 6, 0xFFEAE5D6);

        PageSpec pg = currentPage();
        OriginalGui1201.drawFittedTitle(context, textRenderer, com.ic2port.fabric.v116.util.Text119.translatable(pg.titleKey()),
                x + VIS_X_OFF, y + 31, VIS_W, 0xFF1E2D42);

        // Visual diagram panel
        int visX = x + VIS_X_OFF;
        int visY = y + VIS_Y_OFF;
        context.fill(visX, visY, visX + VIS_W, visY + VIS_H, 0xFF9C9584);
        context.fill(visX + 1, visY + 1, visX + VIS_W - 1, visY + VIS_H - 1, 0xFFDFD9C8);
        ItemStack hoveredItem = renderVisual(context, pg.visual(), visX, visY, mouseX, mouseY);

        // Body text box (no enableScissor — clean line-sliced paging)
        int bodyX = x + BODY_X_OFF;
        int bodyY = y + BODY_Y_OFF;
        int bodyH = BODY_MAX_LINES * 10;
        List<OrderedText> lines = textRenderer.wrapLines(com.ic2port.fabric.v116.util.Text119.translatable(pg.bodyKey()), BODY_W);
        int maxScroll = Math.max(0, lines.size() - BODY_MAX_LINES);
        bodyScrollLines = MathHelper.clamp(bodyScrollLines, 0, maxScroll);

        for (int i = bodyScrollLines; i < lines.size() && i - bodyScrollLines < BODY_MAX_LINES; i++) {
            int ly = bodyY + (i - bodyScrollLines) * 10;
            context.drawText(textRenderer, lines.get(i), bodyX, ly, 0xFF22252A, false);
        }

        if (maxScroll > 0) {
            int barX = x + PANEL_W - 11;
            context.fill(barX, bodyY, barX + 3, bodyY + bodyH, 0xFFCFC9B8);
            int thumbH = Math.max(12, bodyH * BODY_MAX_LINES / lines.size());
            int thumbY = bodyY + (bodyH - thumbH) * bodyScrollLines / maxScroll;
            context.fill(barX, thumbY, barX + 3, thumbY + thumbH, 0xFF5D6674);
            if (bodyScrollLines < maxScroll) {
                context.drawText(textRenderer, com.ic2port.fabric.v116.util.Text119.literal("\u25BC"), barX - 2, bodyY + bodyH - 8, 0xFF5D6674, false);
            }
        }

        // Bottom page counter
        Text counter = com.ic2port.fabric.v116.util.Text119.translatable("guide.ic2port.page_counter", page + 1, PAGES_PER_CHAPTER);
        int cw = Math.min(180, textRenderer.getWidth(counter));
        OriginalGui1201.drawFittedTitle(context, textRenderer, counter,
                visX + 26 + (188 - cw) / 2, y + 205, 180, 0xFF30353D);

        super.render(context.getMatrices(), mouseX, mouseY, delta);

        // Search placeholder overlay when unfocused and empty
        if (searchField != null && !searchField.isFocused() && searchField.getText().isEmpty()) {
            OriginalGui1201.drawFittedTitle(context, textRenderer, com.ic2port.fabric.v116.util.Text119.translatable("guide.ic2port.search"),
                    x + 221, y + 10, 140, 0xFF7D8592);
        }

        if (!hoveredItem.isEmpty()) {
            context.drawItemTooltip(textRenderer, hoveredItem, mouseX, mouseY);
        }
    }

    private void renderSidebar(Draw119 context, int x, int y, int mouseX, int mouseY) {
        int sbX = x + SIDEBAR_X_OFF;
        int sbY = y + 27;
        int sbH = PANEL_H - 33;
        context.fill(sbX, sbY, sbX + SIDEBAR_W, sbY + sbH, 0xFF2B3038);

        boolean searching = isSearchActive();
        int total = searching ? searchHits.size() : CHAPTERS;
        int maxScroll = Math.max(0, total - VISIBLE_SIDEBAR_ROWS);
        sidebarScroll = MathHelper.clamp(sidebarScroll, 0, maxScroll);

        if (searching && searchHits.isEmpty()) {
            List<OrderedText> none = textRenderer.wrapLines(com.ic2port.fabric.v116.util.Text119.translatable("guide.ic2port.no_results"), SIDEBAR_W - 12);
            for (int i = 0; i < none.size() && i < 3; i++) {
                context.drawText(textRenderer, none.get(i), sbX + 6, sbY + 10 + i * 10, 0xFF9EA6B2, false);
            }
            return;
        }

        for (int r = 0; r < VISIBLE_SIDEBAR_ROWS; r++) {
            int idx = sidebarScroll + r;
            if (idx >= total) break;
            int rowX = x + 8;
            int rowY = y + 30 + r * ROW_H;
            int rowW = 114;

            boolean sel;
            String iconId;
            Text rowLabel;
            if (searching) {
                SearchHit hit = searchHits.get(idx);
                sel = hit.chapter() == chapter && hit.page() == page;
                iconId = hit.iconId();
                rowLabel = hit.label();
            } else {
                ChapterSpec ch = GuideBookData1201.CHAPTERS.get(idx);
                sel = idx == chapter;
                iconId = ch.iconId();
                rowLabel = com.ic2port.fabric.v116.util.Text119.translatable(ch.nameKey());
            }

            boolean hov = mouseX >= rowX && mouseX < rowX + rowW && mouseY >= rowY && mouseY < rowY + 20;
            int bg = sel ? 0xFF456684 : (hov ? 0xFF3A424E : 0xFF23272E);
            context.fill(rowX, rowY, rowX + rowW, rowY + 20, bg);
            if (sel) {
                context.fill(rowX, rowY, rowX + 2, rowY + 20, 0xFFE8A938);
            }
            context.drawItem(iconStack(iconId), rowX + 3, rowY + 2);
            OriginalGui1201.drawFittedTitle(context, textRenderer, rowLabel,
                    rowX + 21, rowY + 6, 88, sel ? 0xFFFFFFFF : 0xFFD0D6DE);
        }

        if (maxScroll > 0) {
            int barX = sbX + SIDEBAR_W - 4;
            int barY = sbY + 3;
            int barH = sbH - 6;
            context.fill(barX, barY, barX + 3, barY + barH, 0xFF1F2329);
            int thumbH = Math.max(14, barH * VISIBLE_SIDEBAR_ROWS / total);
            int thumbY = barY + (barH - thumbH) * sidebarScroll / maxScroll;
            context.fill(barX, thumbY, barX + 3, thumbY + thumbH, 0xFF6B778A);
        }
    }

    private ItemStack renderVisual(Draw119 context, VisualSpec vis, int vx, int vy, int mouseX, int mouseY) {
        switch (vis.kind()) {
    case CRAFTING_3X3:
return renderCrafting3x3(context, vis, vx, vy, mouseX, mouseY);
    case FLOW_CHAIN:
return renderFlowChain(context, vis, vx, vy, mouseX, mouseY);
    case SPEC_TABLE:
return renderSpecTable(context, vis, vx, vy, mouseX, mouseY);
    case REACTOR_GRID:
return renderReactorGrid(context, vis, vx, vy, mouseX, mouseY);
    case MULTIBLOCK_LAYERS:
return renderMultiblockLayers(context, vis, vx, vy, mouseX, mouseY);
    case SHOWCASE_STRIP:
return renderShowcaseStrip(context, vis, vx, vy, mouseX, mouseY);
    default:
return ItemStack.EMPTY;
}
    }

    private ItemStack renderCrafting3x3(Draw119 context, VisualSpec vis, int vx, int vy, int mouseX, int mouseY) {
        ItemStack hovered = ItemStack.EMPTY;
        int gx = vx + 10;
        int gy = vy + 6;
        String[] grid = vis.grid();
        for (int r = 0; r < 3; r++) {
            for (int c = 0; c < 3; c++) {
                int sx = gx + c * 18;
                int sy = gy + r * 18;
                drawSlotBox(context, sx, sy, 18, false);
                int idx = r * 3 + c;
                if (idx < grid.length && grid[idx] != null) {
                    ItemStack st = iconStack(grid[idx]);
                    context.drawItem(st, sx + 1, sy + 1);
                    if (!st.isEmpty() && isInside(mouseX, mouseY, sx, sy, 18, 18)) hovered = st;
                }
            }
        }

        // Arrow
        context.drawText(textRenderer, com.ic2port.fabric.v116.util.Text119.literal("->"), gx + 60, vy + 29, 0xFF424852, false);

        // Output slot
        int ox = gx + 78;
        int oy = vy + 22;
        drawSlotBox(context, ox, oy, 22, true);
        ItemStack out = iconStack(vis.outputId());
        if (!out.isEmpty()) {
            if (vis.outputCount() > 1) out = com.ic2port.fabric.v116.util.Misc119.copyWithCount(out, vis.outputCount());
            context.drawItem(out, ox + 3, oy + 3);
            context.drawItemInSlot(textRenderer, out, ox + 3, oy + 3);
            if (isInside(mouseX, mouseY, ox, oy, 22, 22)) hovered = out;
        }

        // Right-side caption + output name
        int infoX = ox + 28;
        int infoW = VIS_W - (infoX - vx) - 6;
        if (vis.captionKey() != null) {
            drawScaledText(context, com.ic2port.fabric.v116.util.Text119.translatable(vis.captionKey()), infoX, vy + 10, 0.85f, infoW, 0xFF5A6270);
        }
        if (!out.isEmpty()) {
            List<OrderedText> nameLines = textRenderer.wrapLines(out.getName(), infoW);
            for (int i = 0; i < nameLines.size() && i < 3; i++) {
                context.drawText(textRenderer, nameLines.get(i), infoX, vy + 23 + i * 10, 0xFF1E2D42, false);
            }
        }
        return hovered;
    }

    private ItemStack renderFlowChain(Draw119 context, VisualSpec vis, int vx, int vy, int mouseX, int mouseY) {
        ItemStack hovered = ItemStack.EMPTY;
        List<FlowStep> steps = vis.steps();
        int count = Math.min(4, steps.size());
        if (count == 0) return hovered;

        int colW = (VIS_W - 12) / count;
        for (int i = 0; i < count; i++) {
            FlowStep step = steps.get(i);
            int cx = vx + 6 + i * colW;
            int sx = cx + (colW - 20) / 2;
            int sy = vy + 10;
            drawSlotBox(context, sx, sy, 20, i == count - 1);
            ItemStack st = iconStack(step.itemId());
            context.drawItem(st, sx + 2, sy + 2);
            if (!st.isEmpty() && isInside(mouseX, mouseY, sx, sy, 20, 20)) hovered = st;

            if (i < count - 1) {
                context.drawText(textRenderer, com.ic2port.fabric.v116.util.Text119.literal("->"), cx + colW - 6, sy + 6, 0xFF424852, false);
            }
            if (step.badgeKey() != null) {
                Text badge = com.ic2port.fabric.v116.util.Text119.translatable(step.badgeKey());
                int maxUnscaled = (int) ((colW - 4) / 0.78f);
                List<OrderedText> lines = textRenderer.wrapLines(badge, maxUnscaled);
                for (int li = 0; li < lines.size() && li < 2; li++) {
                    int tw = Math.round(textRenderer.getWidth(lines.get(li)) * 0.78f);
                    int tx = cx + Math.max(0, (colW - tw) / 2);
                    drawScaledOrdered(context, lines.get(li), tx, vy + 34 + li * 9, 0.78f, 0xFF282D36);
                }
            }
        }
        return hovered;
    }

    private ItemStack renderSpecTable(Draw119 context, VisualSpec vis, int vx, int vy, int mouseX, int mouseY) {
        ItemStack hovered = ItemStack.EMPTY;
        int hdrY = vy + 2;
        context.fill(vx + 2, hdrY, vx + VIS_W - 2, hdrY + 11, 0xFF333A44);
        List<String> hdrs = vis.headers();
        if (hdrs.size() >= 3) {
            drawScaledText(context, com.ic2port.fabric.v116.util.Text119.translatable(hdrs.get(0)), vx + 6, hdrY + 2, 0.8f, 106, 0xFFF2F5F8);
            drawScaledText(context, com.ic2port.fabric.v116.util.Text119.translatable(hdrs.get(1)), vx + 116, hdrY + 2, 0.8f, 56, 0xFFF2F5F8);
            drawScaledText(context, com.ic2port.fabric.v116.util.Text119.translatable(hdrs.get(2)), vx + 174, hdrY + 2, 0.8f, 62, 0xFFF2F5F8);
        }

        List<TableRow> rows = vis.rows();
        int maxRows = Math.min(5, rows.size());
        for (int r = 0; r < maxRows; r++) {
            TableRow row = rows.get(r);
            int ry = vy + 14 + r * 10;
            context.fill(vx + 2, ry, vx + VIS_W - 2, ry + 10, (r % 2 == 0) ? 0xFFDAD3C1 : 0xFFCEC7B4);

            ItemStack st = iconStack(row.iconId());
            if (!st.isEmpty()) {
                drawScaledItem(context, st, vx + 4, ry + 0.5f, 0.5625f);
                if (isInside(mouseX, mouseY, vx + 2, ry, VIS_W - 4, 10)) hovered = st;
            }
            Text itemLabel = st.isEmpty() ? com.ic2port.fabric.v116.util.Text119.empty() : st.getName();
            drawScaledText(context, itemLabel, vx + 16, ry + 1.5f, 0.74f, 97, 0xFF1F2329);
            drawScaledText(context, com.ic2port.fabric.v116.util.Text119.translatable(row.col1Key()), vx + 116, ry + 1.5f, 0.74f, 56, 0xFF1E3A5F);
            drawScaledText(context, com.ic2port.fabric.v116.util.Text119.translatable(row.col2Key()), vx + 174, ry + 1.5f, 0.74f, 62, 0xFF2D333B);
        }
        return hovered;
    }

    private ItemStack renderReactorGrid(Draw119 context, VisualSpec vis, int vx, int vy, int mouseX, int mouseY) {
        ItemStack hovered = ItemStack.EMPTY;
        int gx = vx + 6;
        int gy = vy + 5;
        int cell = 14;
        context.fill(gx - 1, gy - 1, gx + 9 * cell + 1, gy + 4 * cell + 1, 0xFF343A43);
        String[] grid = vis.grid();
        for (int r = 0; r < 4; r++) {
            for (int c = 0; c < 9; c++) {
                int sx = gx + c * cell;
                int sy = gy + r * cell;
                context.fill(sx, sy, sx + cell - 1, sy + cell - 1, 0xFF8C929C);
                context.fill(sx + 1, sy + 1, sx + cell - 1, sy + cell - 1, 0xFFAEB4BE);
                int idx = r * 9 + c;
                if (idx < grid.length && grid[idx] != null) {
                    ItemStack st = iconStack(grid[idx]);
                    if (!st.isEmpty()) {
                        drawScaledItem(context, st, sx + 1, sy + 1, 0.75f);
                        if (isInside(mouseX, mouseY, sx, sy, cell, cell)) hovered = st;
                    }
                }
            }
        }

        if (vis.captionKey() != null) {
            int infoX = gx + 9 * cell + 7;
            int infoW = VIS_W - (infoX - vx) - 5;
            int unscaledW = (int) (infoW / 0.80f);
            List<OrderedText> lines = textRenderer.wrapLines(com.ic2port.fabric.v116.util.Text119.translatable(vis.captionKey()), unscaledW);
            for (int i = 0; i < lines.size() && i < 6; i++) {
                drawScaledOrdered(context, lines.get(i), infoX, vy + 7 + i * 9, 0.80f, 0xFF1F2329);
            }
        }
        return hovered;
    }

    private ItemStack renderMultiblockLayers(Draw119 context, VisualSpec vis, int vx, int vy, int mouseX, int mouseY) {
        ItemStack hovered = ItemStack.EMPTY;
        List<LayerSpec> layers = vis.layers();
        int count = Math.min(3, layers.size());
        if (count == 0) return hovered;

        int cell = 14;
        int layerW = 3 * cell;
        int spacing = (VIS_W - count * layerW) / (count + 1);
        for (int l = 0; l < count; l++) {
            LayerSpec layer = layers.get(l);
            int lx = vx + spacing + l * (layerW + spacing);
            Text label = com.ic2port.fabric.v116.util.Text119.translatable(layer.labelKey());
            int lw = Math.round(textRenderer.getWidth(label) * 0.82f);
            drawScaledText(context, label, lx + Math.max(0, (layerW - lw) / 2), vy + 4, 0.82f, layerW + 12, 0xFF1E2D42);

            int gy = vy + 15;
            context.fill(lx - 1, gy - 1, lx + layerW + 1, gy + layerW + 1, 0xFF424852);
            String[] g = layer.grid9();
            for (int r = 0; r < 3; r++) {
                for (int c = 0; c < 3; c++) {
                    int sx = lx + c * cell;
                    int sy = gy + r * cell;
                    int idx = r * 3 + c;
                    String id = idx < g.length ? g[idx] : null;
                    if (id == null) {
                        // Air block indicator (center of 3x3x3 hollow multiblock)
                        context.fill(sx, sy, sx + cell - 1, sy + cell - 1, 0xFFC5C0B0);
                        context.fill(sx + 4, sy + 4, sx + cell - 5, sy + cell - 5, 0xFFA29D8E);
                    } else {
                        context.fill(sx, sy, sx + cell - 1, sy + cell - 1, 0xFF8B8576);
                        ItemStack st = iconStack(id);
                        if (!st.isEmpty()) {
                            drawScaledItem(context, st, sx + 1, sy + 1, 0.75f);
                            if (isInside(mouseX, mouseY, sx, sy, cell, cell)) hovered = st;
                        }
                    }
                }
            }
        }
        return hovered;
    }

    private ItemStack renderShowcaseStrip(Draw119 context, VisualSpec vis, int vx, int vy, int mouseX, int mouseY) {
        ItemStack hovered = ItemStack.EMPTY;
        if (vis.captionKey() != null) {
            OriginalGui1201.drawFittedTitle(context, textRenderer, com.ic2port.fabric.v116.util.Text119.translatable(vis.captionKey()),
                    vx + 8, vy + 6, VIS_W - 16, 0xFF1E2D42);
        }
        context.fill(vx + 6, vy + 17, vx + VIS_W - 6, vy + 18, 0xFFB8B1A0);

        List<String> ids = vis.showcaseIds();
        int count = Math.min(6, ids.size());
        if (count > 0) {
            int slotW = 24;
            int step = (VIS_W - 16) / count;
            int sy = vy + 23;
            for (int i = 0; i < count; i++) {
                int sx = vx + 8 + i * step + (step - slotW) / 2;
                drawSlotBox(context, sx, sy, slotW, false);
                ItemStack st = iconStack(ids.get(i));
                if (!st.isEmpty()) {
                    context.drawItem(st, sx + 4, sy + 4);
                    if (isInside(mouseX, mouseY, sx, sy, slotW, slotW)) hovered = st;
                }
            }
        }
        drawScaledText(context, com.ic2port.fabric.v116.util.Text119.translatable("guide.ic2port.vis.hover_hint"),
                vx + 8, vy + 53, 0.78f, VIS_W - 16, 0xFF5A5E66);
        return hovered;
    }

    private static void drawSlotBox(Draw119 context, int sx, int sy, int size, boolean accent) {
        context.fill(sx, sy, sx + size, sy + size, accent ? 0xFFB8862B : 0xFF7B776B);
        context.fill(sx + 1, sy + 1, sx + size - 1, sy + size - 1, accent ? 0xFFE5DCB9 : 0xFFCFC8B6);
    }

    private static void drawScaledItem(Draw119 context, ItemStack stack, float x, float y, float scale) {
        context.getMatrices().push();
        context.getMatrices().translate(x, y, 0.0f);
        context.getMatrices().scale(scale, scale, 1.0f);
        context.drawItem(stack, 0, 0);
        context.getMatrices().pop();
    }

    private void drawScaledText(Draw119 context, Text text, float x, float y, float scale, int maxScaledWidth, int color) {
        int maxUnscaled = Math.max(8, Math.round(maxScaledWidth / scale));
        context.getMatrices().push();
        context.getMatrices().translate(x, y, 0.0f);
        context.getMatrices().scale(scale, scale, 1.0f);
        OriginalGui1201.drawFittedTitle(context, textRenderer, text, 0, 0, maxUnscaled, color);
        context.getMatrices().pop();
    }

    private void drawScaledOrdered(Draw119 context, OrderedText ordered, float x, float y, float scale, int color) {
        context.getMatrices().push();
        context.getMatrices().translate(x, y, 0.0f);
        context.getMatrices().scale(scale, scale, 1.0f);
        context.drawText(textRenderer, ordered, 0, 0, color, false);
        context.getMatrices().pop();
    }

    private static boolean isInside(int mx, int my, int rx, int ry, int rw, int rh) {
        return mx >= rx && mx < rx + rw && my >= ry && my < ry + rh;
    }

    private ItemStack iconStack(String pathOrFullId) {
        if (pathOrFullId == null) return ItemStack.EMPTY;
        return stackCache.computeIfAbsent(pathOrFullId, key -> {
            Identifier id = key.indexOf(':') >= 0
                    ? Identifier.tryParse(key)
                    : new Identifier(Ic2PortFabric1201.MOD_ID, key);
            if (id == null) return ItemStack.EMPTY;
            Item item = Reg119.ITEM.get(id);
            return item == Items.AIR ? ItemStack.EMPTY : new ItemStack(item);
        });
    }
}
