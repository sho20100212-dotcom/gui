package com.example.carpetgui;

import carpet.CarpetServer;
import carpet.api.settings.CarpetRule;
import carpet.api.settings.RuleHelper;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.resource.language.I18n;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import org.lwjgl.glfw.GLFW;

import java.util.*;
import java.util.stream.Collectors;

public class CarpetGuiScreen extends Screen {
    private static final String TAB_FAVORITES = "★ お気に入り";
    private static final String TAB_ALL = "すべて";
    private static final int TOP_BAR_HEIGHT = 22;
    private static final int CARD_HEIGHT = 32;
    private static final int CARD_GAP = 4;

    private final List<String> tabs = new ArrayList<>();
    private String selectedTab = "Carpet";

    private final List<CarpetRule<?>> allRules = new ArrayList<>();
    private List<CarpetRule<?>> filteredRules = new ArrayList<>();
    private CarpetRule<?> selectedRule = null;

    private final Map<String, String> pendingChanges = new LinkedHashMap<>();
    private boolean permanentMode = false;

    private int scrollOffset = 0;

    private TextFieldWidget searchField;
    private TextFieldWidget valueEditField;
    private boolean updatingValueField = false;

    private boolean currentRuleIsBoolean = false;
    private List<String> currentRuleOptions = new ArrayList<>();
    private final List<OptionRect> optionRects = new ArrayList<>();

    private boolean sliderActive = false;
    private boolean draggingSlider = false;
    private boolean sliderIsFloat = false;
    private double sliderMin = 0.0;
    private double sliderMax = 100.0;
    private int sliderX = 0;
    private int sliderY = 0;
    private int sliderWidth = 100;
    private static final int SLIDER_HEIGHT = 6;

    private int rightPanelX = 0;
    private int rightPanelWidth = 100;
    private int editFieldX = 0;
    private int editFieldY = 0;
    private int editFieldW = 100;
    private int editFieldH = 18;

    private int modeBtnX, modeBtnY, modeBtnW, modeBtnH;
    private int cancelBtnX, cancelBtnY, cancelBtnW, cancelBtnH;
    private int resetBtnX, resetBtnY, resetBtnW, resetBtnH;
    private int saveBtnX, saveBtnY, saveBtnW, saveBtnH;

    private static class OptionRect {
        final String option;
        final int x;
        final int y;
        final int w;
        final int h;

        OptionRect(String option, int x, int y, int w, int h) {
            this.option = option;
            this.x = x;
            this.y = y;
            this.w = w;
            this.h = h;
        }
    }

    public CarpetGuiScreen() {
        super(Text.literal("Carpet Mod GUI"));
    }

    @Override
    protected void init() {
        super.init();
        loadRulesFromCarpet();

        this.rightPanelX = (int) (this.width * 0.60) + 8;
        this.rightPanelWidth = Math.max(90, this.width - this.rightPanelX - 10);

        int searchWidth = 68;
        int searchX = this.width - searchWidth - 2;
        this.searchField = new TextFieldWidget(
                this.textRenderer,
                searchX + 5,
                7,
                searchWidth - 8,
                14,
                Text.literal("🔍")
        );
        this.searchField.setDrawsBackground(false);
        this.searchField.setPlaceholder(Text.literal("🔍").formatted(Formatting.GRAY));
        this.searchField.setChangedListener(text -> {
            this.scrollOffset = 0;
            updateFilteredRules();
        });
        this.addDrawableChild(this.searchField);

        int halfWidth = (this.rightPanelWidth - 4) / 2;
        this.modeBtnX = this.rightPanelX;
        this.modeBtnY = this.height - 76;
        this.modeBtnW = this.rightPanelWidth;
        this.modeBtnH = 18;

        this.cancelBtnX = this.rightPanelX;
        this.cancelBtnY = this.height - 54;
        this.cancelBtnW = halfWidth;
        this.cancelBtnH = 20;

        this.resetBtnX = this.rightPanelX + halfWidth + 4;
        this.resetBtnY = this.height - 54;
        this.resetBtnW = halfWidth;
        this.resetBtnH = 20;

        this.saveBtnX = this.rightPanelX;
        this.saveBtnY = this.height - 30;
        this.saveBtnW = this.rightPanelWidth;
        this.saveBtnH = 20;

        this.editFieldX = this.rightPanelX;
        this.editFieldY = this.height - 99;
        this.editFieldW = this.rightPanelWidth;
        this.editFieldH = 18;

        this.valueEditField = new TextFieldWidget(
                this.textRenderer,
                this.editFieldX + 6,
                this.editFieldY + 5,
                this.editFieldW - 12,
                12,
                Text.literal("値を編集")
        );
        this.valueEditField.setDrawsBackground(false);
        this.valueEditField.setChangedListener(newText -> {
            if (!updatingValueField && selectedRule != null && !currentRuleIsBoolean) {
                String currentSaved = RuleHelper.toRuleString(selectedRule.value());
                if (newText.equals(currentSaved)) {
                    pendingChanges.remove(selectedRule.name());
                } else {
                    pendingChanges.put(selectedRule.name(), newText);
                }
            }
        });
        this.addDrawableChild(this.valueEditField);

        this.sliderX = this.rightPanelX;
        this.sliderWidth = this.rightPanelWidth;
        this.sliderY = this.editFieldY - 14;

        updateFilteredRules();
    }

    private void loadRulesFromCarpet() {
        allRules.clear();
        tabs.clear();
        tabs.add(TAB_FAVORITES);
        tabs.add(TAB_ALL);
        tabs.add("Carpet");

        if (CarpetServer.settingsManager != null) {
            allRules.addAll(CarpetServer.settingsManager.getCarpetRules());
            for (CarpetRule<?> rule : allRules) {
                String source = detectModSource(rule);
                if (!tabs.contains(source)) {
                    tabs.add(source);
                }
            }
        }
    }

    private String detectModSource(CarpetRule<?> rule) {
        Collection<String> categories = rule.categories();
        for (String cat : categories) {
            String lower = cat.toLowerCase(Locale.ROOT);
            if (lower.equals("extras")) return "Carpet Extra";
            if (lower.equals("tis")) return "TIS Addition";
            if (lower.equals("igny")) return "IGNY Addition";
            if (lower.equals("cca") || lower.equals("crystal")) return "Crystal Addition";
            if (lower.equals("gca") || lower.equals("gugle")) return "Gugle Addition";
        }
        return "Carpet";
    }

    private String getLocalizedDescription(CarpetRule<?> rule) {
        String name = rule.name();
        String translated = CarpetGuiTranslations.getDescription(name);
        if (translated != null && !translated.isEmpty()) {
            return translated;
        }
        String[] candidateKeys = new String[]{
                "carpet.rule." + name + ".desc",
                "carpettisaddition.rule." + name + ".desc",
                "cca.rule." + name + ".desc",
                "gca.rule." + name + ".desc",
                "igny.rule." + name + ".desc"
        };
        for (String key : candidateKeys) {
            if (I18n.hasTranslation(key)) {
                return I18n.translate(key);
            }
        }
        return CarpetGuiTranslations.getRuleName(name);
    }

    private void updateFilteredRules() {
        String query = searchField != null ? searchField.getText().toLowerCase(Locale.ROOT).trim() : "";

        this.filteredRules = allRules.stream()
                .filter(rule -> {
                    if (TAB_FAVORITES.equals(selectedTab)) {
                        return CarpetGuiConfig.isFavorite(rule.name());
                    }
                    if (TAB_ALL.equals(selectedTab)) {
                        return true;
                    }
                    return detectModSource(rule).equals(selectedTab);
                })
                .filter(rule -> {
                    if (query.isEmpty()) return true;
                    String jpName = CarpetGuiTranslations.getRuleName(rule.name()).toLowerCase(Locale.ROOT);
                    String desc = getLocalizedDescription(rule).toLowerCase(Locale.ROOT);
                    return rule.name().toLowerCase(Locale.ROOT).contains(query)
                            || jpName.contains(query)
                            || desc.contains(query);
                })
                .sorted(Comparator.comparing(CarpetRule::name))
                .collect(Collectors.toList());

        if (!filteredRules.isEmpty()) {
            if (selectedRule == null || !filteredRules.contains(selectedRule)) {
                selectRule(filteredRules.get(0));
            }
        } else {
            selectRule(null);
        }
    }

    private void selectRule(CarpetRule<?> rule) {
        this.selectedRule = rule;
        configureControlsForRule(rule);
        syncValueEditField();
    }

    private boolean isBooleanValue(String rawVal) {
        return "true".equalsIgnoreCase(rawVal.trim()) || "false".equalsIgnoreCase(rawVal.trim());
    }

    private List<String> extractOptionsForRule(CarpetRule<?> rule, String rawVal) {
        Set<String> opts = new LinkedHashSet<>();
        String lowerName = rule.name().toLowerCase(Locale.ROOT);

        if (lowerName.equals("lightupdates")) {
            opts.addAll(Arrays.asList("ignored", "off", "on", "suppressed"));
        } else if (lowerName.contains("permission") || lowerName.equals("carpetcommandpermissionlevel")) {
            opts.addAll(Arrays.asList("ops", "true", "false", "0", "1", "2", "3", "4"));
        } else if (lowerName.contains("mode")) {
            opts.addAll(Arrays.asList("true", "false", "on", "off"));
        }

        String defStr = RuleHelper.toRuleString(rule.defaultValue());
        if (defStr != null && !defStr.isBlank()) opts.add(defStr.trim());
        if (rawVal != null && !rawVal.isBlank()) opts.add(rawVal.trim());

        if (opts.size() <= 2 && opts.containsAll(Arrays.asList("true", "false"))) {
            return Collections.emptyList();
        }
        if (opts.size() <= 1) {
            return Collections.emptyList();
        }
        return new ArrayList<>(opts);
    }

    private void configureControlsForRule(CarpetRule<?> rule) {
        this.currentRuleIsBoolean = false;
        this.currentRuleOptions = Collections.emptyList();
        this.sliderActive = false;
        this.draggingSlider = false;
        if (rule == null) return;

        String rawVal = pendingChanges.getOrDefault(rule.name(), RuleHelper.toRuleString(rule.value()));
        if (isBooleanValue(rawVal)) {
            this.currentRuleIsBoolean = true;
            return;
        }

        List<String> opts = extractOptionsForRule(rule, rawVal);
        if (!opts.isEmpty()) {
            this.currentRuleOptions = opts;
            return;
        }

        try {
            double parsed = Double.parseDouble(rawVal.trim());
            if (!Double.isFinite(parsed)) return;

            this.sliderActive = true;
            this.sliderIsFloat = rawVal.contains(".") || rule.value() instanceof Float || rule.value() instanceof Double;

            if (parsed < 0) {
                this.sliderMin = Math.min(-10.0, Math.floor(parsed * 1.5));
                this.sliderMax = Math.max(32.0, Math.ceil(Math.abs(parsed) * 2.0));
            } else if (parsed <= 1.0 && this.sliderIsFloat) {
                this.sliderMin = 0.0;
                this.sliderMax = 5.0;
            } else if (parsed <= 16.0) {
                this.sliderMin = 0.0;
                this.sliderMax = 64.0;
            } else if (parsed <= 128.0) {
                this.sliderMin = 0.0;
                this.sliderMax = Math.max(128.0, Math.ceil(parsed * 1.5));
            } else {
                this.sliderMin = 0.0;
                this.sliderMax = Math.ceil(parsed * 2.0);
            }
        } catch (NumberFormatException ignored) {
            this.sliderActive = false;
        }
    }

    private void syncValueEditField() {
        if (this.valueEditField == null) return;
        updatingValueField = true;
        boolean showEditor = (selectedRule != null) && !currentRuleIsBoolean && currentRuleOptions.isEmpty();
        this.valueEditField.visible = showEditor;
        this.valueEditField.setEditable(showEditor);
        if (!showEditor) {
            this.valueEditField.setText("");
            this.valueEditField.setFocused(false);
        } else {
            String val = pendingChanges.getOrDefault(selectedRule.name(), RuleHelper.toRuleString(selectedRule.value()));
            this.valueEditField.setText(val);
        }
        updatingValueField = false;
    }

    private void applyChanges() {
        if (this.client == null || this.client.player == null) return;
        for (Map.Entry<String, String> entry : pendingChanges.entrySet()) {
            String command = permanentMode
                    ? ("carpet setDefault " + entry.getKey() + " " + entry.getValue())
                    : ("carpet " + entry.getKey() + " " + entry.getValue());
            this.client.player.networkHandler.sendChatCommand(command);
        }
        pendingChanges.clear();
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        // ガラス風の半透明オーバーレイ
        context.fill(0, 0, this.width, this.height, 0x880D1117);

        renderTabsAndSearchBox(context);
        renderRuleCards(context, mouseX, mouseY);
        renderRightCardPanel(context, mouseX, mouseY);

        super.render(context, mouseX, mouseY, delta);
    }

    private int getTabAreaWidth() {
        return Math.max(120, this.width - 72);
    }

    private void renderTabsAndSearchBox(DrawContext context) {
        int count = Math.max(1, tabs.size());
        int areaWidth = getTabAreaWidth();
        int tabWidth = areaWidth / count;

        for (int i = 0; i < tabs.size(); i++) {
            String tabName = tabs.get(i);
            int x = i * tabWidth;
            int w = (i == tabs.size() - 1) ? (areaWidth - x) : (tabWidth - 2);
            boolean isSelected = tabName.equals(selectedTab);

            int bgColor = isSelected ? 0xCC2B3342 : 0x88161B22;
            int borderColor = isSelected ? 0xFF7FDBFF : 0xFF30363D;
            context.fill(x + 1, 1, x + w, TOP_BAR_HEIGHT - 1, bgColor);
            context.drawBorder(x + 1, 1, w - 1, TOP_BAR_HEIGHT - 2, borderColor);

            int textColor = TAB_FAVORITES.equals(tabName)
                    ? (isSelected ? 0xFFFFD166 : 0xFFDAA520)
                    : (isSelected ? 0xFFFFFFFF : 0xFF9EA7B3);

            int rawTextWidth = this.textRenderer.getWidth(tabName);
            int maxTextWidth = Math.max(16, w - 6);
            context.getMatrices().push();
            if (rawTextWidth > maxTextWidth) {
                float scale = (float) maxTextWidth / (float) rawTextWidth;
                context.getMatrices().translate(x + 1 + w / 2.0f, 11.0f, 0.0f);
                context.getMatrices().scale(scale, scale, 1.0f);
                context.drawCenteredTextWithShadow(this.textRenderer, tabName, 0, -4, textColor);
            } else {
                context.drawCenteredTextWithShadow(this.textRenderer, tabName, x + 1 + w / 2, 7, textColor);
            }
            context.getMatrices().pop();
        }

        int sx = areaWidth + 2;
        int sw = this.width - sx - 2;
        boolean searchFocused = searchField != null && searchField.isFocused();
        context.fill(sx, 1, sx + sw, TOP_BAR_HEIGHT - 1, 0x88161B22);
        context.drawBorder(sx, 1, sw, TOP_BAR_HEIGHT - 2, searchFocused ? 0xFF7FDBFF : 0xFF30363D);
    }

    private void renderRuleCards(DrawContext context, int mouseX, int mouseY) {
        int listTop = TOP_BAR_HEIGHT + 4;
        int listBottom = this.height - 6;
        int listWidth = (int) (this.width * 0.60);

        context.enableScissor(0, listTop, listWidth, listBottom);

        if (filteredRules.isEmpty()) {
            String emptyMsg = TAB_FAVORITES.equals(selectedTab)
                    ? "お気に入り登録されたルールはありません（左端の ★ で追加）"
                    : "該当するルールが見つかりません";
            context.drawCenteredTextWithShadow(this.textRenderer, emptyMsg, listWidth / 2, listTop + 30, 0xFF8B949E);
        }

        int stride = CARD_HEIGHT + CARD_GAP;
        for (int i = 0; i < filteredRules.size(); i++) {
            int y = listTop + (i * stride) - scrollOffset;
            if (y + CARD_HEIGHT < listTop || y > listBottom) continue;

            CarpetRule<?> rule = filteredRules.get(i);
            boolean isSelected = rule == selectedRule;
            boolean isModified = pendingChanges.containsKey(rule.name());
            boolean isHovered = mouseX >= 4 && mouseX <= listWidth - 4 && mouseY >= y && mouseY < y + CARD_HEIGHT;

            int cardRight = listWidth - 24;
            int cardBg = isSelected ? 0xBB2D3A4E : (isHovered ? 0xAA21262D : 0x88161B22);
            int cardBorder = isSelected ? 0xFF7FDBFF : (isModified ? 0xFFE6A23C : 0xFF30363D);

            // カード本体
            context.fill(4, y, cardRight, y + CARD_HEIGHT, cardBg);
            context.drawBorder(4, y, cardRight - 4, CARD_HEIGHT, cardBorder);

            // 左のアクセントライン（選択中・変更中）
            if (isSelected || isModified) {
                int accent = isModified ? 0xFFE6A23C : 0xFF7FDBFF;
                context.fill(4, y + 1, 7, y + CARD_HEIGHT - 1, accent);
            }

            // お気に入り星
            boolean fav = CarpetGuiConfig.isFavorite(rule.name());
            context.drawTextWithShadow(
                    this.textRenderer,
                    fav ? "★" : "☆",
                    11,
                    y + 12,
                    fav ? 0xFFFFD166 : 0xFF6E7681
            );

            // 右側のコントロール（トグルスイッチ or 値バッジ）
            String currentVal = pendingChanges.getOrDefault(rule.name(), RuleHelper.toRuleString(rule.value()));
            boolean isOn = "true".equalsIgnoreCase(currentVal);
            boolean isOff = "false".equalsIgnoreCase(currentVal);

            int controlRight = cardRight - 8;
            int textMaxRight;

            if (isOn || isOff) {
                // 画像のようなピル型トグルスイッチ
                int pillW = 26;
                int pillH = 12;
                int pillX = controlRight - pillW;
                int pillY = y + (CARD_HEIGHT - pillH) / 2;
                int pillBg = isOn ? 0xCC2EA043 : 0x9930363D;
                int pillBorder = isOn ? 0xFF56D364 : 0xFF555E68;
                context.fill(pillX, pillY, pillX + pillW, pillY + pillH, pillBg);
                context.drawBorder(pillX, pillY, pillW, pillH, pillBorder);

                int knobSize = 8;
                int knobX = isOn ? (pillX + pillW - knobSize - 2) : (pillX + 2);
                context.fill(knobX, pillY + 2, knobX + knobSize, pillY + pillH - 2, 0xFFFFFFFF);

                textMaxRight = pillX - 8;
            } else {
                String trimmed = currentVal.length() > 12 ? currentVal.substring(0, 11) + "…" : currentVal;
                int bw = Math.max(28, this.textRenderer.getWidth(trimmed) + 10);
                int bh = 14;
                int bx = controlRight - bw;
                int by = y + (CARD_HEIGHT - bh) / 2;
                context.fill(bx, by, bx + bw, by + bh, 0x9921262D);
                context.drawBorder(bx, by, bw, bh, 0xFF484F58);
                context.drawCenteredTextWithShadow(this.textRenderer, trimmed, bx + bw / 2, by + 3, 0xFFE6EDF3);
                textMaxRight = bx - 8;
            }

            // 上段：日本語名＋控えめな元のルール名
            int textStartX = 24;
            int availW = Math.max(16, textMaxRight - textStartX);
            String fullTitle = CarpetGuiTranslations.getRuleName(rule.name());
            String jpPart = fullTitle;
            String enPart = "";
            int pIdx = fullTitle.lastIndexOf(" (");
            if (pIdx > 0 && fullTitle.endsWith(")")) {
                jpPart = fullTitle.substring(0, pIdx);
                enPart = fullTitle.substring(pIdx);
            }

            String clippedJp = this.textRenderer.trimToWidth(jpPart, availW);
            int jpW = this.textRenderer.getWidth(clippedJp);
            context.drawTextWithShadow(this.textRenderer, clippedJp, textStartX, y + 6, 0xFFE6EDF3);

            int remW = availW - jpW - 2;
            if (remW > 20 && !enPart.isEmpty() && clippedJp.equals(jpPart)) {
                String clippedEn = this.textRenderer.trimToWidth(enPart, remW);
                if (!clippedEn.equals(enPart) && clippedEn.length() > 2) {
                    clippedEn = clippedEn.substring(0, clippedEn.length() - 1) + "…";
                }
                context.drawTextWithShadow(this.textRenderer, clippedEn, textStartX + jpW + 2, y + 6, 0xFF8B949E);
            }

            // 下段：短い説明文
            String desc = getLocalizedDescription(rule).replace('\n', ' ');
            String clippedDesc = this.textRenderer.trimToWidth(desc, availW);
            context.drawTextWithShadow(this.textRenderer, clippedDesc, textStartX, y + 18, 0xFF9EA7B3);

            // 右端リセットボタン（↻）
            int resetX = cardRight + 3;
            boolean isDefault = currentVal.equals(RuleHelper.toRuleString(rule.defaultValue()));
            context.fill(resetX, y, resetX + 17, y + CARD_HEIGHT, 0x88161B22);
            context.drawBorder(resetX, y, 17, CARD_HEIGHT, 0xFF30363D);
            context.drawCenteredTextWithShadow(
                    this.textRenderer,
                    "↻",
                    resetX + 8,
                    y + 12,
                    isDefault ? 0xFF484F58 : 0xFFE6EDF3
            );
        }

        context.disableScissor();
    }

    private void renderRightCardPanel(DrawContext context, int mouseX, int mouseY) {
        optionRects.clear();

        int panelX = (int) (this.width * 0.60) + 4;
        int panelY = TOP_BAR_HEIGHT + 4;
        int panelWidth = this.width - panelX - 8;

        int topOfBottomControls;
        if (!currentRuleOptions.isEmpty() && selectedRule != null) {
            topOfBottomControls = this.height - 126;
        } else if (!currentRuleIsBoolean && selectedRule != null) {
            topOfBottomControls = (sliderActive ? (sliderY - 6) : this.editFieldY) - 4;
        } else {
            topOfBottomControls = this.height - 82;
        }
        int panelHeight = Math.max(48, topOfBottomControls - panelY - 4);

        context.fill(panelX, panelY, panelX + panelWidth, panelY + panelHeight, 0x99161B22);
        context.drawBorder(panelX, panelY, panelWidth, panelHeight, 0xFF30363D);

        if (selectedRule != null) {
            int curY = panelY + 8;
            String titleStr = CarpetGuiTranslations.getRuleName(selectedRule.name());
            List<OrderedText> titleLines = this.textRenderer.wrapLines(
                    Text.literal(titleStr).formatted(Formatting.BOLD),
                    panelWidth - 16
            );
            for (OrderedText tLine : titleLines) {
                if (curY + 11 > panelY + panelHeight - 6) break;
                context.drawTextWithShadow(this.textRenderer, tLine, panelX + 8, curY, 0xFFE6EDF3);
                curY += 11;
            }

            curY += 2;
            if (curY + 11 <= panelY + panelHeight - 6) {
                String modTag = "[" + detectModSource(selectedRule) + "]  デフォルト: " + RuleHelper.toRuleString(selectedRule.defaultValue());
                String clippedTag = this.textRenderer.trimToWidth(modTag, panelWidth - 16);
                context.drawTextWithShadow(this.textRenderer, clippedTag, panelX + 8, curY, 0xFF7FDBFF);
                curY += 14;
            }

            String desc = getLocalizedDescription(selectedRule);
            List<OrderedText> lines = this.textRenderer.wrapLines(Text.literal(desc), panelWidth - 16);
            for (OrderedText line : lines) {
                if (curY + 11 > panelY + panelHeight - 6) break;
                context.drawTextWithShadow(this.textRenderer, line, panelX + 8, curY, 0xFFC9D1D9);
                curY += 11;
            }
        }

        if (!currentRuleOptions.isEmpty() && selectedRule != null) {
            renderOptionButtons(context, panelX);
        } else {
            if (sliderActive && selectedRule != null) {
                renderSleekSlider(context, mouseX, mouseY);
            }
            if (!currentRuleIsBoolean && selectedRule != null) {
                boolean focused = valueEditField != null && valueEditField.isFocused();
                context.fill(editFieldX, editFieldY, editFieldX + editFieldW, editFieldY + editFieldH, 0x99161B22);
                context.drawBorder(editFieldX, editFieldY, editFieldW, editFieldH, focused ? 0xFF7FDBFF : 0xFF30363D);
            }
        }

        String modeLabel = permanentMode ? "永続的" : "一時";
        int modeTextColor = permanentMode ? 0xFFFFD166 : 0xFF7FDBFF;
        drawTranslucentButton(context, modeBtnX, modeBtnY, modeBtnW, modeBtnH, modeLabel, modeTextColor, mouseX, mouseY);
        drawTranslucentButton(context, cancelBtnX, cancelBtnY, cancelBtnW, cancelBtnH, "キャンセル", 0xFFE6EDF3, mouseX, mouseY);
        drawTranslucentButton(context, resetBtnX, resetBtnY, resetBtnW, resetBtnH, "元に戻す", 0xFFE6EDF3, mouseX, mouseY);
        drawTranslucentButton(context, saveBtnX, saveBtnY, saveBtnW, saveBtnH, "変更を保存", 0xFF56D364, mouseX, mouseY);
    }

    private void drawTranslucentButton(DrawContext context, int x, int y, int w, int h, String label, int textColor, int mouseX, int mouseY) {
        boolean hovered = mouseX >= x && mouseX <= x + w && mouseY >= y && mouseY <= y + h;
        int bg = hovered ? 0xBB2B3342 : 0x99161B22;
        int border = hovered ? 0xFF7FDBFF : 0xFF30363D;
        context.fill(x, y, x + w, y + h, bg);
        context.drawBorder(x, y, w, h, border);
        int textY = y + (h - 8) / 2;
        context.drawCenteredTextWithShadow(this.textRenderer, label, x + w / 2, textY, textColor);
    }

    private boolean isInside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }

    private void renderOptionButtons(DrawContext context, int panelX) {
        String activeVal = pendingChanges.getOrDefault(selectedRule.name(), RuleHelper.toRuleString(selectedRule.value()));
        int labelY = this.height - 122;
        context.drawTextWithShadow(this.textRenderer, "選択肢:", panelX + 4, labelY, 0xFF9EA7B3);

        int btnY = labelY + 11;
        int btnH = 16;
        int gap = 4;
        int curX = this.rightPanelX;
        int maxRight = this.rightPanelX + this.rightPanelWidth;

        for (String opt : currentRuleOptions) {
            int tw = this.textRenderer.getWidth(opt);
            int bw = Math.min(this.rightPanelWidth, Math.max(36, tw + 10));
            if (curX + bw > maxRight && curX > this.rightPanelX) {
                curX = this.rightPanelX;
                btnY += btnH + 3;
            }
            boolean isCurrent = opt.equalsIgnoreCase(activeVal);
            int bg = isCurrent ? 0xBB2EA043 : 0x9921262D;
            int border = isCurrent ? 0xFF56D364 : 0xFF30363D;
            context.fill(curX, btnY, curX + bw, btnY + btnH, bg);
            context.drawBorder(curX, btnY, bw, btnH, border);

            String label = this.textRenderer.trimToWidth(opt, Math.max(8, bw - 4));
            context.drawCenteredTextWithShadow(this.textRenderer, label, curX + bw / 2, btnY + 4, 0xFFFFFFFF);

            optionRects.add(new OptionRect(opt, curX, btnY, bw, btnH));
            curX += bw + gap;
        }
    }

    private void renderSleekSlider(DrawContext context, int mouseX, int mouseY) {
        String currentStr = pendingChanges.getOrDefault(selectedRule.name(), RuleHelper.toRuleString(selectedRule.value()));
        double val = sliderMin;
        try {
            val = Double.parseDouble(currentStr.trim());
        } catch (NumberFormatException ignored) {
        }

        double ratio = (sliderMax > sliderMin) ? ((val - sliderMin) / (sliderMax - sliderMin)) : 0.0;
        ratio = Math.max(0.0, Math.min(1.0, ratio));

        boolean hovered = mouseX >= sliderX && mouseX <= sliderX + sliderWidth
                && mouseY >= sliderY - 4 && mouseY <= sliderY + SLIDER_HEIGHT + 4;

        context.fill(sliderX, sliderY, sliderX + sliderWidth, sliderY + SLIDER_HEIGHT, 0x8821262D);
        context.drawBorder(sliderX, sliderY, sliderWidth, SLIDER_HEIGHT, hovered ? 0xFF7FDBFF : 0xFF30363D);

        int fillW = (int) Math.round(ratio * sliderWidth);
        if (fillW > 0) {
            context.fill(sliderX + 1, sliderY + 1, sliderX + Math.min(sliderWidth - 1, fillW), sliderY + SLIDER_HEIGHT - 1, 0xCC58A6FF);
        }

        int markerX = sliderX + (int) Math.round(ratio * Math.max(0, sliderWidth - 3));
        context.fill(markerX, sliderY - 2, markerX + 3, sliderY + SLIDER_HEIGHT + 2, 0xFFE6EDF3);
    }

    private void updateValueFromMouseSlider(double mouseX) {
        if (!sliderActive || selectedRule == null) return;
        double ratio = (mouseX - sliderX) / Math.max(1.0, (double) sliderWidth);
        ratio = Math.max(0.0, Math.min(1.0, ratio));

        double rawNew = sliderMin + ratio * (sliderMax - sliderMin);
        String formatted;
        if (sliderIsFloat) {
            double rounded = Math.round(rawNew * 100.0) / 100.0;
            formatted = Double.toString(rounded);
        } else {
            formatted = Long.toString(Math.round(rawNew));
        }

        setPendingRuleValue(selectedRule, formatted);
    }

    private void stepNumericValue(int direction) {
        if (selectedRule == null || currentRuleIsBoolean || !currentRuleOptions.isEmpty()) return;
        String currentStr = pendingChanges.getOrDefault(selectedRule.name(), RuleHelper.toRuleString(selectedRule.value()));
        try {
            double currentNum = Double.parseDouble(currentStr.trim());
            if (!Double.isFinite(currentNum)) return;

            boolean isFloat = currentStr.contains(".") || selectedRule.value() instanceof Float || selectedRule.value() instanceof Double;
            String nextStr;
            if (isFloat) {
                double nextNum = Math.round((currentNum + direction * 0.1) * 100.0) / 100.0;
                nextStr = Double.toString(nextNum);
            } else {
                long nextNum = Math.round(currentNum) + direction;
                nextStr = Long.toString(nextNum);
            }
            setPendingRuleValue(selectedRule, nextStr);
        } catch (NumberFormatException ignored) {
        }
    }

    private void setPendingRuleValue(CarpetRule<?> rule, String newVal) {
        String savedVal = RuleHelper.toRuleString(rule.value());
        if (newVal.equals(savedVal)) {
            pendingChanges.remove(rule.name());
        } else {
            pendingChanges.put(rule.name(), newVal);
        }
        syncValueEditField();
    }

    @Override
    public boolean charTyped(char chr, int modifiers) {
        if (searchField != null && !searchField.isFocused()
                && (valueEditField == null || !valueEditField.isFocused())
                && !Character.isISOControl(chr)) {
            this.setFocused(searchField);
            searchField.setFocused(true);
            return searchField.charTyped(chr, modifiers);
        }
        return super.charTyped(chr, modifiers);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            return super.keyPressed(keyCode, scanCode, modifiers);
        }

        if (keyCode == GLFW.GLFW_KEY_LEFT || keyCode == GLFW.GLFW_KEY_RIGHT) {
            if (selectedRule != null && !currentRuleIsBoolean && currentRuleOptions.isEmpty()
                    && (searchField == null || !searchField.isFocused())) {
                int dir = (keyCode == GLFW.GLFW_KEY_RIGHT) ? 1 : -1;
                stepNumericValue(dir);
                return true;
            }
        }

        if (searchField != null && !searchField.isFocused()
                && (valueEditField == null || !valueEditField.isFocused())
                && keyCode != GLFW.GLFW_KEY_UP && keyCode != GLFW.GLFW_KEY_DOWN
                && keyCode != GLFW.GLFW_KEY_LEFT && keyCode != GLFW.GLFW_KEY_RIGHT
                && keyCode != GLFW.GLFW_KEY_TAB && keyCode != GLFW.GLFW_KEY_ENTER) {
            this.setFocused(searchField);
            searchField.setFocused(true);
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            if (isInside(mouseX, mouseY, modeBtnX, modeBtnY, modeBtnW, modeBtnH)) {
                this.permanentMode = !this.permanentMode;
                return true;
            }
            if (isInside(mouseX, mouseY, cancelBtnX, cancelBtnY, cancelBtnW, cancelBtnH)) {
                this.close();
                return true;
            }
            if (isInside(mouseX, mouseY, resetBtnX, resetBtnY, resetBtnW, resetBtnH)) {
                this.pendingChanges.clear();
                if (selectedRule != null) {
                    configureControlsForRule(selectedRule);
                }
                syncValueEditField();
                return true;
            }
            if (isInside(mouseX, mouseY, saveBtnX, saveBtnY, saveBtnW, saveBtnH)) {
                applyChanges();
                this.close();
                return true;
            }
        }

        int areaWidth = getTabAreaWidth();
        if (mouseY >= 0 && mouseY <= TOP_BAR_HEIGHT && mouseX > areaWidth) {
            if (searchField != null) {
                this.setFocused(searchField);
                searchField.setFocused(true);
                return searchField.mouseClicked(mouseX, mouseY, button);
            }
        }

        if (!currentRuleOptions.isEmpty() && selectedRule != null && button == 0) {
            for (OptionRect rect : optionRects) {
                if (mouseX >= rect.x && mouseX <= rect.x + rect.w
                        && mouseY >= rect.y && mouseY <= rect.y + rect.h) {
                    setPendingRuleValue(selectedRule, rect.option);
                    return true;
                }
            }
        }

        if (sliderActive && button == 0
                && mouseX >= sliderX && mouseX <= sliderX + sliderWidth
                && mouseY >= sliderY - 4 && mouseY <= sliderY + SLIDER_HEIGHT + 4) {
            this.draggingSlider = true;
            updateValueFromMouseSlider(mouseX);
            return true;
        }

        if (mouseY >= 0 && mouseY <= TOP_BAR_HEIGHT && mouseX <= areaWidth) {
            int tabWidth = areaWidth / Math.max(1, tabs.size());
            int clickedIndex = (int) (mouseX / Math.max(1, tabWidth));
            if (clickedIndex >= 0 && clickedIndex < tabs.size()) {
                this.selectedTab = tabs.get(clickedIndex);
                this.scrollOffset = 0;
                updateFilteredRules();
                return true;
            }
        }

        int listTop = TOP_BAR_HEIGHT + 4;
        int listBottom = this.height - 6;
        int listWidth = (int) (this.width * 0.60);

        if (mouseX >= 4 && mouseX <= listWidth && mouseY >= listTop && mouseY <= listBottom) {
            int stride = CARD_HEIGHT + CARD_GAP;
            int clickedRow = (int) ((mouseY - listTop + scrollOffset) / stride);
            if (clickedRow >= 0 && clickedRow < filteredRules.size()) {
                CarpetRule<?> rule = filteredRules.get(clickedRow);
                int cardRight = listWidth - 24;

                if (mouseX >= 4 && mouseX <= 22) {
                    CarpetGuiConfig.toggleFavorite(rule.name());
                    if (TAB_FAVORITES.equals(selectedTab)) {
                        updateFilteredRules();
                    }
                    return true;
                }

                if (mouseX >= cardRight + 3 && mouseX <= cardRight + 20) {
                    String defVal = RuleHelper.toRuleString(rule.defaultValue());
                    if (defVal.equals(RuleHelper.toRuleString(rule.value()))) {
                        pendingChanges.remove(rule.name());
                    } else {
                        pendingChanges.put(rule.name(), defVal);
                    }
                    if (this.selectedRule == rule) {
                        configureControlsForRule(rule);
                        syncValueEditField();
                    }
                    return true;
                }

                if (this.selectedRule == rule) {
                    toggleRuleValue(rule);
                } else {
                    selectRule(rule);
                }
                return true;
            }
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        if (this.draggingSlider && button == 0) {
            updateValueFromMouseSlider(mouseX);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (this.draggingSlider) {
            this.draggingSlider = false;
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    private void toggleRuleValue(CarpetRule<?> rule) {
        String current = pendingChanges.getOrDefault(rule.name(), RuleHelper.toRuleString(rule.value()));
        String next = null;
        if ("true".equalsIgnoreCase(current)) {
            next = "false";
        } else if ("false".equalsIgnoreCase(current)) {
            next = "true";
        }
        if (next != null) {
            if (next.equals(RuleHelper.toRuleString(rule.value()))) {
                pendingChanges.remove(rule.name());
            } else {
                pendingChanges.put(rule.name(), next);
            }
            configureControlsForRule(rule);
            syncValueEditField();
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        int listWidth = (int) (this.width * 0.60);
        if (mouseX <= listWidth) {
            int stride = CARD_HEIGHT + CARD_GAP;
            int maxScroll = Math.max(0, (filteredRules.size() * stride) - (this.height - (TOP_BAR_HEIGHT + 12)));
            this.scrollOffset = (int) Math.max(0, Math.min(maxScroll, this.scrollOffset - verticalAmount * 24));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
