package org.superclient.superClient.client.gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;
import org.superclient.superClient.client.SuperClientClient;
import org.superclient.superClient.client.gui.utils.GuiUtils;
import org.superclient.superClient.client.managers.ConfigManager;
import org.superclient.superClient.client.managers.ModuleManager;
import org.superclient.superClient.client.managers.NotificationManager;
import org.superclient.superClient.client.managers.WindowManager;
import org.superclient.superClient.client.modules.Module;
import org.superclient.superClient.client.util.Debug;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
public class SuperClientScreen extends Screen {
    private int guiWidth = 450;
    private int guiHeight = 280;
    private int guiX, guiY;
    private float renderX, renderY, renderWidth, renderHeight;
    private static final int MIN_WIDTH = 350;
    private static final int MIN_HEIGHT = 220;
    private final int topBarHeight = 24;
    private final int navWidth = 110;
    private final int socialsHeight = 22;
    private boolean dragging = false;
    private int dragOffsetX, dragOffsetY;
    private boolean resizing = false;
    private int resizeStartMouseX, resizeStartMouseY;
    private int resizeStartWidth, resizeStartHeight;
    private int selectedTab = 0;
    private static final int CATEGORY_HEADER_H = 20;
    private static final int MODULE_ROW_H = 22;
    private static final int EMPTY_ROW_H = 18;
    private static final int SECTION_GAP = 6;
    private static final int SCROLLBAR_W = 4;
    private static final int SEARCH_H = 20;
    private static final class NavEntry {
        final String icon;
        final String label;
        final Module.Category category;
        NavEntry(String icon, String label, Module.Category category) {
            this.icon = icon;
            this.label = label;
            this.category = category;
        }
        String display() { return icon + " " + label; }
    }
    private static final class ModuleRow {
        final Module module;
        final int y;
        ModuleRow(Module module, int y) {
            this.module = module;
            this.y = y;
        }
    }
    private static final class SectionLayout {
        final String title;
        final Module.Category category;
        final int headerY;
        int height;
        final List<ModuleRow> modules = new ArrayList<>();
        SectionLayout(String title, Module.Category category, int headerY) {
            this.title = title;
            this.category = category;
            this.headerY = headerY;
        }
    }
    private static final class SettingsRow {
        final String label;
        final String value;
        final int y;
        final boolean keybind;
        final String id;
        final boolean toggle;
        SettingsRow(String label, String value, int y, boolean keybind, String id, boolean toggle) {
            this.label = label;
            this.value = value;
            this.y = y;
            this.keybind = keybind;
            this.id = id;
            this.toggle = toggle;
        }
    }
    private final List<NavEntry> navEntries = new ArrayList<>();
    private final List<SectionLayout> sections = new ArrayList<>();
    private final List<SettingsRow> settingsRows = new ArrayList<>();
    private final Map<Module, Float> moduleHoverProgress = new HashMap<>();
    private int totalContentHeight = 0;
    private int layoutModuleVersion = -1;
    private int layoutCategoryVersion = -1;
    private float[] hoverProgress = new float[0];
    private float[] navTextShift = new float[0];
    private boolean listeningForGuiKey = false;
    private String searchQuery = "";
    private boolean searchFocused = false;
    private float resizeHandleHover = 0f;
    private float closeButtonHover = 0f;
    private float logoHover = 0f;
    private float guiOpenAnimation = 0f;
    private float socialsButtonHover = 0f;
    private float glowPhase = 0f;
    private float logoFloatPhase = 0f;
    private float scrollOffset = 0f;
    private float scrollOffsetTarget = 0f;
    private float scrollBarHover = 0f;
    private boolean scrollBarDragging = false;
    private int scrollBarDragStartY;
    private float scrollBarDragStartOffset;
    private static final Identifier LOGO = Identifier.fromNamespaceAndPath("super-client", "textures/gui/logo.png");
    private static final int LOGO_SIZE = 16;
    private static final int COLOR_BACKGROUND = 0xD9050510;
    private static final int COLOR_TOPBAR = 0xFF0D0D2E;
    private static final int COLOR_TOPBAR_BORDER = 0xFF1a1aff;
    private static final int COLOR_CONTENT_BG = 0x99080818;
    private static final int COLOR_NAV_BG = 0x880A0A20;
    private static final int COLOR_TITLE = 0xFF4fc3f7;
    private static final int COLOR_CLOSE_NORMAL = 0xFFcc0000;
    private static final int COLOR_CLOSE_HOVER = 0xFFff1744;
    private static final int COLOR_NAV_TEXT = 0xFFCCCCCC;
    private static final int COLOR_NAV_HOVER = 0xFF4fc3f7;
    private static final int COLOR_BORDER_OUTER = 0xFF1a1aff;
    private static final int COLOR_BORDER_INNER = 0x661a1aff;
    private static final int COLOR_RESIZE_HANDLE = 0xFF4fc3f7;
    private static final int COLOR_SCROLLBAR_BG = 0x44FFFFFF;
    private static final int COLOR_SCROLLBAR_FG = 0xFF1a1aff;
    private static final int COLOR_CAT_HEADER = 0xFF0D0D2E;
    private static final int COLOR_CAT_TEXT = 0xFF4fc3f7;
    private static final int COLOR_CAT_LINE = 0x441a1aff;
    private static final int COLOR_MODULE_TEXT = 0xFFB8C2D8;
    private static final int COLOR_MODULE_TEXT_ENABLED = 0xFFE8F4FF;
    private static final int COLOR_MODULE_ON = 0xFF4fc3f7;
    private static final int COLOR_MODULE_OFF = 0xFF666688;
    private static final int COLOR_MODULE_KEY = 0xFF8A93AD;
    private static final int COLOR_MODULE_ENABLED_BG = 0x334fc3f7;
    private static final int COLOR_MODULE_ENABLED_HOVER = 0x554fc3f7;
    private static final int COLOR_MODULE_HOVER = 0x22FFFFFF;
    private final Screen parent;

    public SuperClientScreen() {
        this(null);
    }
    public SuperClientScreen(Screen parent) {
        super(Component.literal("SuperClient"));
        this.parent = parent;
    }
    @Override
    protected void init() {
        guiWidth = Math.min(450, this.width - 20);
        guiHeight = Math.min(280, this.height - 20);
        guiX = (this.width - guiWidth) / 2;
        guiY = (this.height - guiHeight) / 2;
        renderX = guiX;
        renderY = guiY;
        renderWidth = guiWidth;
        renderHeight = guiHeight;
        guiOpenAnimation = 0f;
        listeningForGuiKey = false;
        buildLayout();
        WindowManager.init(this.width, this.height);
    }
    private void buildLayout() {
        navEntries.clear();
        for (Module.Category category : Module.Category.values()) {
            navEntries.add(new NavEntry(category.getIcon(), category.getDisplayName(), category));
        }
        navEntries.add(new NavEntry("\u2637", "Settings", null));
        if (hoverProgress.length != navEntries.size()) {
            hoverProgress = new float[navEntries.size()];
            navTextShift = new float[navEntries.size()];
        }
        layoutCategoryVersion = Module.Category.getModificationCount();
        sections.clear();
        settingsRows.clear();
        moduleHoverProgress.clear();
        String query = searchQuery.trim().toLowerCase();
        boolean searching = !query.isEmpty();
        int y = 0;
        for (Module.Category category : Module.Category.values()) {
            List<Module> allModules = ModuleManager.getByCategory(category);
            List<Module> modules;
            if (searching) {
                modules = allModules.stream()
                        .filter(m -> matchesSearch(m, query))
                        .toList();
                if (modules.isEmpty()) continue;
            } else {
                modules = allModules;
            }
            SectionLayout section = new SectionLayout(category.getDisplayName(), category, y);
            int rowY = y + CATEGORY_HEADER_H + 2;
            for (Module module : modules) {
                section.modules.add(new ModuleRow(module, rowY));
                rowY += MODULE_ROW_H;
            }
            if (modules.isEmpty()) {
                rowY += EMPTY_ROW_H;
            }
            section.height = (rowY - y) + SECTION_GAP;
            y += section.height;
            sections.add(section);
        }
        if (!searching) {
            SectionLayout settingsSection = new SectionLayout("General Settings", null, y);
            int rowY = y + CATEGORY_HEADER_H + 2;
            settingsRows.add(new SettingsRow("Open GUI Key", "", rowY, true, "openKey", false));
            rowY += MODULE_ROW_H;
            settingsRows.add(new SettingsRow("Command Suggestions", "", rowY, false, "commandSuggestions", true));
            rowY += MODULE_ROW_H;
            settingsRows.add(new SettingsRow("Toggle Messages", "", rowY, false, "toggleMessages", true));
            rowY += MODULE_ROW_H;
            settingsRows.add(new SettingsRow("Message Location", "", rowY, false, "messageLocation", false));
            rowY += MODULE_ROW_H;
            settingsRows.add(new SettingsRow("Toggle Sound", "", rowY, false, "toggleSound", true));
            rowY += MODULE_ROW_H;
            settingsRows.add(new SettingsRow("Debug Mode", "", rowY, false, "debug", true));
            rowY += MODULE_ROW_H;
            settingsRows.add(new SettingsRow("Version", SuperClientClient.getVersion(), rowY, false, "version", false));
            rowY += MODULE_ROW_H;
            settingsSection.height = (rowY - y) + SECTION_GAP;
            y += settingsSection.height;
            sections.add(settingsSection);
        }
        totalContentHeight = y;
        layoutModuleVersion = ModuleManager.getModificationCount();
        if (selectedTab >= navEntries.size()) selectedTab = Math.max(0, navEntries.size() - 1);
    }
    private static boolean matchesSearch(Module module, String query) {
        String name = module.getName().toLowerCase();
        String description = module.getDescription() == null ? "" : module.getDescription().toLowerCase();
        return name.contains(query) || description.contains(query);
    }
    private void onSearchChanged() {
        buildLayout();
        scrollOffset = 0f;
        scrollOffsetTarget = 0f;
    }
    private SectionLayout findSectionByCategory(Module.Category category) {
        for (SectionLayout section : sections) {
            if (section.category == category) return section;
        }
        return null;
    }
    private void clearSearch() {
        searchQuery = "";
        onSearchChanged();
    }
    private static String keyName(int keyCode) {
        return org.superclient.superClient.client.modules.settings.KeySetting.keyName(keyCode);
    }
    private int getListTop(int ry) {
        return ry + topBarHeight + 4 + SEARCH_H + 5;
    }
    private int getListBottom(int ry, int rh) {
        return ry + rh - 4;
    }
    private int getContentAreaHeight() {
        int rh = (int) renderHeight;
        int ry = (int) renderY;
        return Math.max(1, getListBottom(ry, rh) - getListTop(ry));
    }
    private float getMaxScroll() {
        return Math.max(0, totalContentHeight - getContentAreaHeight());
    }
    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        if (ModuleManager.getModificationCount() != layoutModuleVersion
                || Module.Category.getModificationCount() != layoutCategoryVersion) {
            buildLayout();
        }
        glowPhase += 0.04f;
        logoFloatPhase += 0.025f;
        guiOpenAnimation += (1f - guiOpenAnimation) * 0.12f;
        renderX += (guiX - renderX) * 0.18f;
        renderY += (guiY - renderY) * 0.18f;
        renderWidth += (guiWidth - renderWidth) * 0.18f;
        renderHeight += (guiHeight - renderHeight) * 0.18f;
        scrollOffset += (scrollOffsetTarget - scrollOffset) * 0.2f;
        int rx = (int) renderX, ry = (int) renderY;
        int rw = (int) renderWidth, rh = (int) renderHeight;
        float openScale = 0.95f + guiOpenAnimation * 0.05f;
        int openAlpha = (int) (guiOpenAnimation * 255);
        float cx = rx + rw / 2f;
        float cy = ry + rh / 2f;
        var pose = graphics.pose();
        pose.pushMatrix();
        pose.translate(cx, cy);
        pose.scale(openScale, openScale);
        pose.translate(-cx, -cy);
        float gi = (float) (Math.sin(glowPhase) * 0.5 + 0.5);
        int glowA = (int) (40 + gi * 80);
        int glowCol = (glowA << 24) | 0x001a1aff;
        GuiUtils.drawRoundedRect(graphics, rx - 2, ry - 2, rx + rw + 2, ry + rh + 2, 9, glowCol);
        GuiUtils.drawRoundedRect(graphics, rx - 1, ry - 1, rx + rw + 1, ry + rh + 1, 9, COLOR_BORDER_OUTER);
        GuiUtils.drawRoundedRect(graphics, rx, ry, rx + rw, ry + rh, 8, GuiUtils.applyAlpha(COLOR_BACKGROUND, openAlpha));
        GuiUtils.drawRoundedRect(graphics, rx, ry, rx + rw, ry + topBarHeight, 8, GuiUtils.applyAlpha(COLOR_TOPBAR, openAlpha));
        graphics.fill(rx, ry + topBarHeight - 4, rx + rw, ry + topBarHeight, GuiUtils.applyAlpha(COLOR_TOPBAR, openAlpha));
        graphics.fill(rx, ry + topBarHeight, rx + rw, ry + topBarHeight + 1, GuiUtils.applyAlpha(COLOR_TOPBAR_BORDER, openAlpha));
        boolean hoveringLogo = mouseX >= rx + 3 && mouseX <= rx + 3 + LOGO_SIZE + 2
                && mouseY >= ry + 3 && mouseY <= ry + 3 + LOGO_SIZE;
        logoHover += ((hoveringLogo ? 1f : 0f) - logoHover) * 0.15f;
        float floatOff = (float) (Math.sin(logoFloatPhase) * 1.2f);
        float logoScale = 1f + logoHover * 0.12f;
        float logoX = rx + 5, logoY = ry + 4 + floatOff;
        float logoCX = logoX + LOGO_SIZE / 2f, logoCY = logoY + LOGO_SIZE / 2f;
        pose.pushMatrix();
        pose.translate(logoCX, logoCY);
        pose.scale(logoScale, logoScale);
        pose.translate(-logoCX, -logoCY);
        graphics.blit(RenderPipelines.GUI_TEXTURED, LOGO, (int) logoX, (int) logoY, 0, 0, LOGO_SIZE, LOGO_SIZE, LOGO_SIZE, LOGO_SIZE);
        pose.popMatrix();
        graphics.drawString(font, "SuperClient v" + SuperClientClient.getVersion(), rx + 6 + LOGO_SIZE + 4, ry + 8, GuiUtils.applyAlpha(COLOR_TITLE, openAlpha), false);
        boolean hoveringX = isHoveringCloseBtn(mouseX, mouseY, rx, ry, rw);
        closeButtonHover += ((hoveringX ? 1f : 0f) - closeButtonHover) * 0.15f;
        int closeBg = GuiUtils.blendColors(COLOR_CLOSE_NORMAL, COLOR_CLOSE_HOVER, closeButtonHover);
        int cX1 = rx + rw - 22, cX2 = rx + rw - 3, cY1 = ry + 3, cY2 = ry + topBarHeight - 3;
        GuiUtils.drawRoundedRect(graphics, cX1, cY1, cX2, cY2, 4, GuiUtils.applyAlpha(closeBg, openAlpha));
        graphics.drawString(font, "\u00D7", (cX1 + cX2) / 2 - 2, (cY1 + cY2) / 2 - 4, 0xFFFFFFFF, false);
        int navBottom = ry + rh - socialsHeight;
        GuiUtils.drawRoundedRect(graphics, rx, ry + topBarHeight, rx + navWidth, navBottom, 0, GuiUtils.applyAlpha(COLOR_NAV_BG, openAlpha));
        GuiUtils.drawRoundedRect(graphics, rx + navWidth + 4, ry + topBarHeight + 4, rx + rw - 4, ry + rh - 4, 6, GuiUtils.applyAlpha(COLOR_CONTENT_BG, openAlpha));
        graphics.fill(rx + navWidth, ry + topBarHeight, rx + navWidth + 1, ry + rh, GuiUtils.applyAlpha(COLOR_BORDER_INNER, openAlpha));
        for (int i = 0; i < navEntries.size(); i++) {
            int itemY = ry + topBarHeight + 8 + i * 24;
            boolean hovering = isHoveringNav(mouseX, mouseY, i, rx, ry, rh);
            boolean selected = (i == selectedTab);
            if (hovering || selected) hoverProgress[i] = Math.min(1f, hoverProgress[i] + 0.1f);
            else hoverProgress[i] = Math.max(0f, hoverProgress[i] - 0.1f);
            float tgt = selected ? 3f : 0f;
            navTextShift[i] += (tgt - navTextShift[i]) * 0.15f;
            if (hoverProgress[i] > 0.01f) {
                int lw = (int) ((navWidth - 8) * hoverProgress[i]);
                GuiUtils.drawGradientLine(graphics, rx + 4, itemY + 14, lw, 2, openAlpha);
            }
            if (selected) {
                GuiUtils.drawRoundedRect(graphics, rx + 2, itemY - 1, rx + navWidth - 2, itemY + 16, 4, GuiUtils.applyAlpha(0x221a1aff, openAlpha));
            }
            int textColor = (hovering || selected)
                    ? GuiUtils.applyAlpha(COLOR_NAV_HOVER, openAlpha)
                    : GuiUtils.applyAlpha(COLOR_NAV_TEXT, openAlpha);
            graphics.drawString(font, navEntries.get(i).display(), rx + 6 + (int) navTextShift[i], itemY + 4, textColor, false);
        }
        renderSocialsButton(graphics, mouseX, mouseY, rx, ry, rw, rh, openAlpha);
        renderCategoryArea(graphics, mouseX, mouseY, rx, ry, rw, rh, openAlpha);
        boolean hoveringResize = isHoveringResizeHandle(mouseX, mouseY, rx, ry, rw, rh);
        resizeHandleHover += ((hoveringResize || resizing ? 1f : 0f) - resizeHandleHover) * 0.15f;
        drawResizeHandle(graphics, rx + rw - 14, ry + rh - 14, resizeHandleHover, openAlpha);
        pose.popMatrix();
        WindowManager.renderAll(graphics, font, mouseX, mouseY);
        super.render(graphics, mouseX, mouseY, delta);
    }
    private void renderCategoryArea(GuiGraphics graphics, int mouseX, int mouseY, int rx, int ry, int rw, int rh, int openAlpha) {
        int cX1 = rx + navWidth + 4;
        int cY1 = getListTop(ry);
        int cX2 = rx + rw - 4;
        int cY2 = getListBottom(ry, rh);
        int cH = cY2 - cY1;
        renderSearchBar(graphics, mouseX, mouseY, rx, ry, rw, openAlpha);
        int totalContent = totalContentHeight;
        float maxScroll = Math.max(0, totalContent - cH);
        scrollOffsetTarget = Math.max(0, Math.min(scrollOffsetTarget, maxScroll));
        scrollOffset = Math.max(0, Math.min(scrollOffset, maxScroll));
        int drawAreaX2 = totalContent > cH ? cX2 - SCROLLBAR_W - 3 : cX2;
        graphics.enableScissor(cX1, cY1, cX2, cY2);
        if (sections.isEmpty()) {
            String msg = "No modules found";
            int msgX = cX1 + (cX2 - cX1 - font.width(msg)) / 2;
            graphics.drawString(font, msg, msgX, cY1 + 8, GuiUtils.applyAlpha(COLOR_MODULE_OFF, openAlpha), false);
        }
        int drawY = cY1 + 2 - (int) scrollOffset;
        for (int s = 0; s < sections.size(); s++) {
            SectionLayout section = sections.get(s);
            int hY1 = drawY + section.headerY;
            int hY2 = hY1 + CATEGORY_HEADER_H;
            boolean headerVisible = hY2 >= cY1 && hY1 <= cY2;
            if (headerVisible) {
                GuiUtils.drawRoundedRect(graphics, cX1 + 2, hY1 + 1, drawAreaX2 - 2, hY2 - 1, 4, GuiUtils.applyAlpha(COLOR_CAT_HEADER, openAlpha));
                float glowI = (float) (Math.sin(glowPhase + s * 0.8f) * 0.5 + 0.5);
                int lineAlp = (int) ((60 + glowI * 40) * (openAlpha / 255f));
                int lineCol = (lineAlp << 24) | (COLOR_TOPBAR_BORDER & 0x00FFFFFF);
                graphics.fill(cX1 + 2, hY1 + 1, cX1 + 4, hY2 - 1, lineCol);
                graphics.drawString(font, section.title, cX1 + 8, hY1 + (CATEGORY_HEADER_H - font.lineHeight) / 2, GuiUtils.applyAlpha(COLOR_CAT_TEXT, openAlpha), false);
                graphics.fill(cX1 + 2, hY2 - 1, drawAreaX2 - 2, hY2, GuiUtils.applyAlpha(COLOR_CAT_LINE, openAlpha));
            }
            if (section.category == null) {
                renderSettingsRows(graphics, mouseX, mouseY, cY1, cY2, drawAreaX2, drawY, openAlpha);
            } else {
                renderModuleRows(graphics, mouseX, mouseY, cX1, cY1, cY2, drawAreaX2, drawY, section, openAlpha);
            }
        }
        graphics.disableScissor();
        if (totalContent > cH) {
            float ratio = (float) cH / totalContent;
            int barH = Math.max(16, (int) (cH * ratio));
            float fraction = maxScroll > 0 ? scrollOffset / maxScroll : 0;
            int barY1 = cY1 + (int) ((cH - barH) * fraction);
            int barY2 = barY1 + barH;
            int barX1 = cX2 - SCROLLBAR_W - 1;
            int barX2 = cX2 - 1;
            boolean hovBar = mouseX >= barX1 - 2 && mouseX <= barX2 + 2 && mouseY >= cY1 && mouseY <= cY2;
            scrollBarHover += ((hovBar || scrollBarDragging ? 1f : 0f) - scrollBarHover) * 0.15f;
            graphics.fill(barX1, cY1, barX2, cY2, GuiUtils.applyAlpha(COLOR_SCROLLBAR_BG, openAlpha));
            int sbA = (int) (80 + scrollBarHover * 175);
            int sbCol = (sbA << 24) | (COLOR_SCROLLBAR_FG & 0x00FFFFFF);
            GuiUtils.drawRoundedRect(graphics, barX1, barY1, barX2, barY2, 2, sbCol);
        }
    }
    private void renderSearchBar(GuiGraphics graphics, int mouseX, int mouseY, int rx, int ry, int rw, int openAlpha) {
        int sx1 = rx + navWidth + 6;
        int sx2 = rx + rw - 6;
        int sy1 = ry + topBarHeight + 5;
        int sy2 = sy1 + SEARCH_H;
        int borderColor = searchFocused ? COLOR_NAV_HOVER : 0xFF2E2E6E;
        GuiUtils.drawRoundedRect(graphics, sx1, sy1, sx2, sy2, 5, GuiUtils.applyAlpha(borderColor, openAlpha));
        GuiUtils.drawRoundedRect(graphics, sx1 + 1, sy1 + 1, sx2 - 1, sy2 - 1, 4, GuiUtils.applyAlpha(0xFF0B0B1C, openAlpha));
        boolean hasQuery = !searchQuery.isEmpty();
        int textX = sx1 + 6;
        int textY = sy1 + (SEARCH_H - font.lineHeight) / 2;
        int maxWidth = Math.max(1, (sx2 - textX - 6) - (hasQuery ? 14 : 0));
        String shown;
        int textColor;
        if (hasQuery) {
            shown = fitTail(font, searchQuery, maxWidth);
            textColor = 0xFFE8F4FF;
        } else {
            shown = fitHead(font, "Search modules...", maxWidth);
            textColor = 0xFF666688;
        }
        graphics.drawString(font, shown, textX, textY, GuiUtils.applyAlpha(textColor, openAlpha), false);
        if (searchFocused && (System.currentTimeMillis() / 500) % 2 == 0) {
            int caretX = textX + (hasQuery ? font.width(shown) + 1 : 0);
            graphics.fill(caretX, sy1 + 4, caretX + 1, sy2 - 4, GuiUtils.applyAlpha(0xFFE8F4FF, openAlpha));
        }
        if (hasQuery) {
            int clearX1 = sx2 - 16, clearX2 = sx2 - 2;
            boolean clearHover = mouseX >= clearX1 && mouseX <= clearX2 && mouseY >= sy1 && mouseY <= sy2;
            int clearColor = clearHover ? 0xFFFFFFFF : 0xFF8A93AD;
            graphics.drawString(font, "\u00D7", clearX1 + 3, textY, GuiUtils.applyAlpha(clearColor, openAlpha), false);
        }
    }
    private static String fitTail(net.minecraft.client.gui.Font font, String text, int maxWidth) {
        String result = text;
        while (result.length() > 0 && font.width(result) > maxWidth) {
            int cp = result.codePointAt(0);
            result = result.substring(Character.charCount(cp));
        }
        return result;
    }
    private static String fitHead(net.minecraft.client.gui.Font font, String text, int maxWidth) {
        String result = text;
        while (result.length() > 0 && font.width(result) > maxWidth) {
            int cp = result.codePointBefore(result.length());
            result = result.substring(0, result.length() - Character.charCount(cp));
        }
        return result;
    }
    private boolean isHoveringSearchBox(int mx, int my, int rx, int ry, int rw) {
        int sx1 = rx + navWidth + 6;
        int sx2 = rx + rw - 6;
        int sy1 = ry + topBarHeight + 5;
        int sy2 = sy1 + SEARCH_H;
        return mx >= sx1 && mx <= sx2 && my >= sy1 && my <= sy2;
    }
    private boolean isHoveringSearchClear(int mx, int my, int rx, int ry, int rw) {
        int sx2 = rx + rw - 6;
        int sy1 = ry + topBarHeight + 5;
        int sy2 = sy1 + SEARCH_H;
        return mx >= sx2 - 16 && mx <= sx2 - 2 && my >= sy1 && my <= sy2;
    }
    private void renderModuleRows(GuiGraphics graphics, int mouseX, int mouseY, int cX1, int cY1, int cY2,
                                   int drawAreaX2, int drawY, SectionLayout section, int openAlpha) {
        int rowX1 = cX1 + 4;
        int rowX2 = drawAreaX2 - 4;
        if (section.modules.isEmpty()) {
            int y = drawY + section.headerY + CATEGORY_HEADER_H + 2;
            if (y + EMPTY_ROW_H >= cY1 && y <= cY2) {
                graphics.drawString(font, "No modules", rowX1 + 4, y + (EMPTY_ROW_H - font.lineHeight) / 2,
                        GuiUtils.applyAlpha(COLOR_MODULE_OFF, openAlpha), false);
            }
            return;
        }
        for (ModuleRow row : section.modules) {
            int rY1 = drawY + row.y;
            int rY2 = rY1 + MODULE_ROW_H;
            if (rY2 < cY1 || rY1 > cY2) continue;
            Module module = row.module;
            boolean hov = mouseX >= rowX1 && mouseX <= rowX2 && mouseY >= rY1 && mouseY <= rY2;
            float hover = moduleHoverProgress.getOrDefault(module, 0f);
            hover += ((hov ? 1f : 0f) - hover) * 0.2f;
            moduleHoverProgress.put(module, hover);
            int bg;
            if (module.isEnabled()) {
                bg = GuiUtils.blendColors(COLOR_MODULE_ENABLED_BG, COLOR_MODULE_ENABLED_HOVER, hover);
            } else {
                bg = GuiUtils.blendColors(0x00000000, COLOR_MODULE_HOVER, hover);
            }
            if ((bg >>> 24) != 0) {
                GuiUtils.drawRoundedRect(graphics, rowX1, rY1 + 1, rowX2, rY2 - 1, 4, GuiUtils.applyAlpha(bg, openAlpha));
            }
            int textY = rY1 + (MODULE_ROW_H - font.lineHeight) / 2;
            int nameColor = module.isEnabled() ? COLOR_MODULE_TEXT_ENABLED : COLOR_MODULE_TEXT;
            graphics.drawString(font, module.getName(), rowX1 + 6, textY, GuiUtils.applyAlpha(nameColor, openAlpha), false);
            String status = module.isEnabled() ? "ON" : "OFF";
            int statusColor = module.isEnabled() ? COLOR_MODULE_ON : COLOR_MODULE_OFF;
            int statusX = rowX2 - 6 - font.width(status);
            graphics.drawString(font, status, statusX, textY, GuiUtils.applyAlpha(statusColor, openAlpha), false);
            if (module.getKeyCode() != GLFW.GLFW_KEY_UNKNOWN) {
                String key = keyName(module.getKeyCode());
                int keyX = statusX - 10 - font.width(key);
                graphics.drawString(font, key, keyX, textY, GuiUtils.applyAlpha(COLOR_MODULE_KEY, openAlpha), false);
            }
        }
    }
    private void renderSettingsRows(GuiGraphics graphics, int mouseX, int mouseY, int cY1, int cY2,
                                    int drawAreaX2, int drawY, int openAlpha) {
        int rowX1 = (int) renderX + navWidth + 4 + 4;
        int rowX2 = drawAreaX2 - 4;
        for (SettingsRow row : settingsRows) {
            int rY1 = drawY + row.y;
            int rY2 = rY1 + MODULE_ROW_H;
            if (rY2 < cY1 || rY1 > cY2) continue;
            boolean hov = mouseX >= rowX1 && mouseX <= rowX2 && mouseY >= rY1 && mouseY <= rY2;
            String value;
            if (row.keybind) {
                value = listeningForGuiKey ? "Press a key..." : keyName(SuperClientClient.getOpenGuiKey());
            } else if (row.toggle) {
                value = isSettingsToggleOn(row.id) ? "ON" : "OFF";
            } else if (row.id.equals("messageLocation")) {
                value = NotificationManager.getMessageDestination().label();
            } else {
                value = row.value;
            }
            if (hov) {
                GuiUtils.drawRoundedRect(graphics, rowX1, rY1 + 1, rowX2, rY2 - 1, 4,
                        GuiUtils.applyAlpha(COLOR_MODULE_HOVER, openAlpha));
            }
            int textY = rY1 + (MODULE_ROW_H - font.lineHeight) / 2;
            graphics.drawString(font, row.label, rowX1 + 6, textY, GuiUtils.applyAlpha(COLOR_MODULE_TEXT, openAlpha), false);
            int valueColor;
            if (row.keybind) {
                valueColor = COLOR_MODULE_ON;
            } else if (row.toggle) {
                valueColor = isSettingsToggleOn(row.id) ? COLOR_MODULE_ON : COLOR_MODULE_OFF;
            } else {
                valueColor = COLOR_MODULE_TEXT;
            }
            graphics.drawString(font, value, rowX2 - 6 - font.width(value), textY, GuiUtils.applyAlpha(valueColor, openAlpha), false);
        }
    }
    private static boolean isSettingsToggleOn(String id) {
        return switch (id) {
            case "commandSuggestions" -> org.superclient.superClient.client.managers.CommandManager.areCommandsVisible();
            case "toggleMessages" -> NotificationManager.isChatMessagesEnabled();
            case "toggleSound" -> NotificationManager.isSoundEnabled();
            default -> Debug.isEnabled();
        };
    }
    private static void toggleSettingsRow(String id) {
        switch (id) {
            case "commandSuggestions" -> org.superclient.superClient.client.managers.CommandManager.setCommandsVisible(
                    !org.superclient.superClient.client.managers.CommandManager.areCommandsVisible());
            case "toggleMessages" -> NotificationManager.setChatMessagesEnabled(!NotificationManager.isChatMessagesEnabled());
            case "toggleSound" -> NotificationManager.setSoundEnabled(!NotificationManager.isSoundEnabled());
            default -> {
                boolean newValue = !Debug.isEnabled();
                if (newValue) {
                    Debug.setEnabled(true);
                    Debug.log("Debug mode enabled via settings");
                } else {
                    Debug.log("Debug mode disabled via settings");
                    Debug.setEnabled(false);
                }
            }
        }
    }
    private void renderSocialsButton(GuiGraphics graphics, int mouseX, int mouseY, int rx, int ry, int rw, int rh, int openAlpha) {
        int btnX1 = rx + 2, btnY1 = ry + rh - socialsHeight + 2;
        int btnX2 = rx + navWidth - 2, btnY2 = ry + rh - 2;
        boolean hov = mouseX >= btnX1 && mouseX <= btnX2 && mouseY >= btnY1 && mouseY <= btnY2;
        socialsButtonHover += ((hov ? 1f : 0f) - socialsButtonHover) * 0.15f;
        int bg = GuiUtils.blendColors(GuiUtils.applyAlpha(COLOR_NAV_BG, openAlpha), GuiUtils.applyAlpha(0xFF1a1aff, openAlpha), socialsButtonHover * 0.35f);
        GuiUtils.drawRoundedRect(graphics, btnX1, btnY1, btnX2, btnY2, 4, bg);
        graphics.fill(rx, ry + rh - socialsHeight, rx + navWidth, ry + rh - socialsHeight + 1, GuiUtils.applyAlpha(COLOR_BORDER_INNER, openAlpha));
        String label = "Socials";
        int lw = font.width(label);
        int lx = btnX1 + (btnX2 - btnX1 - lw) / 2;
        int ly = btnY1 + (btnY2 - btnY1 - font.lineHeight) / 2;
        int col = WindowManager.isOpen("socials") ? GuiUtils.applyAlpha(COLOR_NAV_HOVER, openAlpha) : GuiUtils.applyAlpha(COLOR_NAV_TEXT, openAlpha);
        graphics.drawString(font, label, lx, ly, col, false);
    }
    private void drawResizeHandle(GuiGraphics graphics, int x, int y, float hover, int alpha) {
        int bA = (int) ((80 + hover * 175) * (alpha / 255f));
        int color = (bA << 24) | (COLOR_RESIZE_HANDLE & 0x00FFFFFF);
        for (int i = 0; i < 3; i++) {
            int d = i * 4;
            graphics.fill(x + d, y + 10, x + d + 2, y + 12, color);
            graphics.fill(x + 10, y + d, x + 12, y + d + 2, color);
        }
        for (int i = 0; i < 3; i++) {
            graphics.fill(x + 10 - i * 4, y + 10, x + 12 - i * 4, y + 12, color);
        }
    }
    @Override
    public boolean keyPressed(KeyEvent input) {
        if (listeningForGuiKey) {
            listeningForGuiKey = false;
            if (input.key() != GLFW.GLFW_KEY_ESCAPE) {
                SuperClientClient.setOpenGuiKey(input.key());
            }
            return true;
        }
        if (WindowManager.keyPressed(input)) return true;
        if (searchFocused) {
            int key = input.key();
            if (key == GLFW.GLFW_KEY_BACKSPACE) {
                if (!searchQuery.isEmpty()) {
                    int cp = searchQuery.codePointBefore(searchQuery.length());
                    searchQuery = searchQuery.substring(0, searchQuery.length() - Character.charCount(cp));
                    onSearchChanged();
                }
                return true;
            }
            if (key == GLFW.GLFW_KEY_ESCAPE) {
                if (!searchQuery.isEmpty()) clearSearch();
                else searchFocused = false;
                return true;
            }
            if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
                searchFocused = false;
                return true;
            }
            return true;
        }
        return super.keyPressed(input);
    }
    @Override
    public boolean charTyped(CharacterEvent input) {
        if (WindowManager.charTyped(input)) return true;
        if (searchFocused && !listeningForGuiKey) {
            if (input.isAllowedChatCharacter()) {
                searchQuery += input.codepointAsString();
                onSearchChanged();
            }
            return true;
        }
        return super.charTyped(input);
    }
    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (WindowManager.mouseScrolled(mouseX, mouseY, scrollX, scrollY)) return true;
        int rx = (int) renderX, ry = (int) renderY, rw = (int) renderWidth, rh = (int) renderHeight;
        int cX1 = rx + navWidth + 4, cY1 = getListTop(ry);
        int cX2 = rx + rw - 4, cY2 = getListBottom(ry, rh);
        if (mouseX >= cX1 && mouseX <= cX2 && mouseY >= cY1 && mouseY <= cY2) {
            float maxScroll = Math.max(0, totalContentHeight - (cY2 - cY1));
            scrollOffsetTarget = (float) Math.max(0, Math.min(scrollOffsetTarget - scrollY * MODULE_ROW_H, maxScroll));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }
    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean handled) {
        if (listeningForGuiKey) {
            listeningForGuiKey = false;
            SuperClientClient.setOpenGuiKey(org.superclient.superClient.client.modules.settings.KeySetting.mouseCode(event.button()));
            return true;
        }
        int mouseX = (int) event.x();
        int mouseY = (int) event.y();
        int rx = (int) renderX, ry = (int) renderY, rw = (int) renderWidth, rh = (int) renderHeight;
        if (WindowManager.mouseClicked(event)) {
            searchFocused = false;
            listeningForGuiKey = false;
            return true;
        }
        WindowManager.cancelInputCapture();
        if (isHoveringSearchBox(mouseX, mouseY, rx, ry, rw)) {
            searchFocused = true;
            if (!searchQuery.isEmpty() && isHoveringSearchClear(mouseX, mouseY, rx, ry, rw)) {
                clearSearch();
            }
            return true;
        }
        searchFocused = false;
        int cX1 = rx + navWidth + 4, cY1 = getListTop(ry);
        int cX2 = rx + rw - 4, cY2 = getListBottom(ry, rh);
        int barX1 = cX2 - SCROLLBAR_W - 1;
        boolean hasScrollbar = totalContentHeight > (cY2 - cY1);
        if (hasScrollbar && mouseX >= barX1 - 2 && mouseX <= cX2 && mouseY >= cY1 && mouseY <= cY2) {
            scrollBarDragging = true;
            scrollBarDragStartY = mouseY;
            scrollBarDragStartOffset = scrollOffsetTarget;
            return true;
        }
        if (isHoveringCloseBtn(mouseX, mouseY, rx, ry, rw)) { this.onClose(); return true; }
        if (isHoveringResizeHandle(mouseX, mouseY, rx, ry, rw, rh)) {
            resizing = true;
            resizeStartMouseX = mouseX;
            resizeStartMouseY = mouseY;
            resizeStartWidth = guiWidth;
            resizeStartHeight = guiHeight;
            return true;
        }
        if (mouseX >= rx && mouseX <= rx + rw - 20 && mouseY >= ry && mouseY <= ry + topBarHeight) {
            dragging = true;
            dragOffsetX = mouseX - guiX;
            dragOffsetY = mouseY - guiY;
            return true;
        }
        int btnX1 = rx + 2, btnY1 = ry + rh - socialsHeight + 2;
        int btnX2 = rx + navWidth - 2, btnY2 = ry + rh - 2;
        if (mouseX >= btnX1 && mouseX <= btnX2 && mouseY >= btnY1 && mouseY <= btnY2) {
            WindowManager.toggle("socials");
            return true;
        }
        for (int i = 0; i < navEntries.size(); i++) {
            if (isHoveringNav(mouseX, mouseY, i, rx, ry, rh)) {
                selectedTab = i;
                Module.Category category = navEntries.get(i).category;
                if (!searchQuery.isEmpty()) {
                    clearSearch();
                }
                SectionLayout section = findSectionByCategory(category);
                if (section != null) {
                    scrollOffsetTarget = section.headerY;
                }
                return true;
            }
        }
        if (mouseX >= cX1 && mouseX <= cX2 && mouseY >= cY1 && mouseY <= cY2) {
            int relY = mouseY - (cY1 + 2) + (int) scrollOffset;
            for (SectionLayout section : sections) {
                if (section.category == null) {
                    for (SettingsRow row : settingsRows) {
                        if (relY >= row.y && relY < row.y + MODULE_ROW_H) {
                            if (row.keybind) {
                                listeningForGuiKey = true;
                            } else if (row.toggle) {
                                toggleSettingsRow(row.id);
                            } else if (row.id.equals("messageLocation")) {
                                NotificationManager.setMessageDestination(NotificationManager.getMessageDestination().next());
                            }
                            return true;
                        }
                    }
                } else {
                    for (ModuleRow row : section.modules) {
                        if (relY >= row.y && relY < row.y + MODULE_ROW_H) {
                            if (event.button() == 1) {
                                BaseWindow window = WindowManager.get("module_settings");
                                if (window instanceof ModuleSettingsWindow settingsWindow) {
                                    settingsWindow.openFor(row.module);
                                }
                            } else {
                                row.module.toggle();
                            }
                            return true;
                        }
                    }
                }
            }
        }
        return super.mouseClicked(event, handled);
    }
    @Override
    public boolean mouseDragged(MouseButtonEvent event, double deltaX, double deltaY) {
        int mouseX = (int) event.x();
        int mouseY = (int) event.y();
        if (WindowManager.mouseDragged(event)) return true;
        if (scrollBarDragging) {
            int rx = (int) renderX, ry = (int) renderY, rw = (int) renderWidth, rh = (int) renderHeight;
            int cH = getListBottom(ry, rh) - getListTop(ry);
            int totalContent = totalContentHeight;
            float maxScroll = Math.max(0, totalContent - cH);
            float ratio = totalContent > 0 ? (float) cH / totalContent : 1f;
            int barH = Math.max(16, (int) (cH * ratio));
            float movable = cH - barH;
            if (movable > 0) {
                float d2 = mouseY - scrollBarDragStartY;
                scrollOffsetTarget = (float) Math.max(0, Math.min(scrollBarDragStartOffset + d2 * (maxScroll / movable), maxScroll));
            }
            return true;
        }
        if (resizing) {
            int nW = Math.max(MIN_WIDTH, resizeStartWidth + (mouseX - resizeStartMouseX));
            int nH = Math.max(MIN_HEIGHT, resizeStartHeight + (mouseY - resizeStartMouseY));
            guiWidth = Math.min(nW, this.width - guiX);
            guiHeight = Math.min(nH, this.height - guiY);
            return true;
        }
        if (dragging) {
            guiX = Math.max(0, Math.min(mouseX - dragOffsetX, this.width - guiWidth));
            guiY = Math.max(0, Math.min(mouseY - dragOffsetY, this.height - guiHeight));
            return true;
        }
        return super.mouseDragged(event, deltaX, deltaY);
    }
    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        dragging = resizing = scrollBarDragging = false;
        WindowManager.mouseReleased(event);
        return super.mouseReleased(event);
    }
    private boolean isHoveringCloseBtn(int mx, int my, int rx, int ry, int rw) {
        return mx >= rx + rw - 22 && mx <= rx + rw - 3 && my >= ry + 3 && my <= ry + topBarHeight - 3;
    }
    private boolean isHoveringResizeHandle(int mx, int my, int rx, int ry, int rw, int rh) {
        return mx >= rx + rw - 14 && mx <= rx + rw && my >= ry + rh - 14 && my <= ry + rh;
    }
    private boolean isHoveringNav(int mx, int my, int index, int rx, int ry, int rh) {
        int itemY = ry + topBarHeight + 8 + index * 24;
        return mx >= rx && mx <= rx + navWidth && my >= itemY - 1 && my <= itemY + 17;
    }
    @Override
    public boolean isPauseScreen() { return false; }
    @Override
    public void onClose() {
        WindowManager.closeAll();
        ConfigManager.save();
        if (parent != null) {
            this.minecraft.setScreen(parent);
        } else {
            super.onClose();
        }
    }
}
