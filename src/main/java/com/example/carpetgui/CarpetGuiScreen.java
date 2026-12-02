package com.example.carpetgui;

import carpet.CarpetServer;
import carpet.api.settings.CarpetRule;
import carpet.api.settings.RuleHelper;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.resource.language.I18n;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.*;
import java.util.stream.Collectors;

public class CarpetGuiScreen extends Screen {
    private static final String TAB_FAVORITES = "★ お気に入り";
    private static final String TAB_ALL = "すべて";

    private final List<String> tabs = new ArrayList<>();
    private String selectedTab = "Carpet";

    private final List<CarpetRule<?>> allRules = new ArrayList<>();
    private List<CarpetRule<?>> filteredRules = new ArrayList<>();
    private CarpetRule<?> selectedRule = null;

    private final Map<String, String> pendingChanges = new LinkedHashMap<>();

    private int scrollOffset = 0;
    private static final int ROW_HEIGHT = 20;

    private TextFieldWidget searchField;
    private TextFieldWidget valueEditField;
    private boolean updatingValueField = false;

    public CarpetGuiScreen() {
        super(Text.literal("Carpet Mod GUI"));
    }

    @Override
    protected void init() {
        super.init();
        loadRulesFromCarpet();

        int rightPanelX = (int) (this.width * 0.65) + 8;
        int rightPanelWidth = this.width - rightPanelX - 10;

        this.valueEditField = new TextFieldWidget(
                this.textRenderer,
                rightPanelX,
                this.height - 112,
                rightPanelWidth,
                18,
                Text.literal("値を編集")
        );
        this.valueEditField.setChangedListener(newText -> {
            if (!updatingValueField && selectedRule != null) {
                String currentSaved = RuleHelper.toRuleString(selectedRule.value());
                if (newText.equals(currentSaved)) {
                    pendingChanges.remove(selectedRule.name());
                } else {
                    pendingChanges.put(selectedRule.name(), newText);
                }
            }
        });
        this.addDrawableChild(this.valueEditField);

        this.searchField = new TextFieldWidget(
                this.textRenderer,
                rightPanelX,
                this.height - 84,
                rightPanelWidth,
                18,
                Text.literal("検索")
        );
        this.searchField.setPlaceholder(Text.literal("ルール名・説明文で検索...").formatted(Formatting.GRAY));
        this.searchField.setChangedListener(text -> {
            this.scrollOffset = 0;
            updateFilteredRules();
        });
        this.addDrawableChild(this.searchField);

        int halfWidth = (rightPanelWidth - 4) / 2;

        this.addDrawableChild(ButtonWidget.builder(Text.literal("キャンセル"), button -> {
            this.close();
        }).dimensions(rightPanelX, this.height - 58, halfWidth, 20).build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal("元に戻す"), button -> {
            this.pendingChanges.clear();
            syncValueEditField();
        }).dimensions(rightPanelX + halfWidth + 4, this.height - 58, halfWidth, 20).build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal("変更を保存"), button -> {
            applyChanges();
            this.close();
        }).dimensions(rightPanelX, this.height - 34, rightPanelWidth, 20).build());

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
        String query = searchField != null ? searchField.getText().toLowerCase(Locale.ROOT) : "";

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
        syncValueEditField();
    }

    private void syncValueEditField() {
        if (this.valueEditField == null) return;
        updatingValueField = true;
        if (selectedRule == null) {
            this.valueEditField.setText("");
            this.valueEditField.setEditable(false);
        } else {
            String val = pendingChanges.getOrDefault(selectedRule.name(), RuleHelper.toRuleString(selectedRule.value()));
            this.valueEditField.setText(val);
            this.valueEditField.setEditable(true);
        }
        updatingValueField = false;
    }

    private void applyChanges() {
        if (this.client == null || this.client.player == null) return;
        for (Map.Entry<String, String> entry : pendingChanges.entrySet()) {
            String command = "carpet " + entry.getKey() + " " + entry.getValue();
            this.client.player.networkHandler.sendChatCommand(command);
        }
        pendingChanges.clear();
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        context.fill(0, 0, this.width, this.height, 0x99000000);

        renderTabs(context);
        renderRuleList(context, mouseX, mouseY);
        renderRightPanel(context);

        super.render(context, mouseX, mouseY, delta);
    }

    private void renderTabs(DrawContext context) {
        int tabHeight = 20;
        int tabWidth = Math.max(68, this.width / Math.max(1, tabs.size()));

        for (int i = 0; i < tabs.size(); i++) {
            String tabName = tabs.get(i);
            int x = i * tabWidth;
            boolean isSelected = tabName.equals(selectedTab);

            int bgColor = isSelected ? 0xCC3A404D : 0xCC141414;
            context.fill(x, 0, x + tabWidth - 1, tabHeight, bgColor);
            context.drawBorder(x, 0, tabWidth - 1, tabHeight, isSelected ? 0xFF8899AA : 0xFF444444);

            if (isSelected) {
                context.fill(x + 1, tabHeight - 2, x + tabWidth - 2, tabHeight, 0xFF4A90E2);
            }

            int textColor = TAB_FAVORITES.equals(tabName)
                    ? (isSelected ? 0xFFFFD700 : 0xFFDAA520)
                    : (isSelected ? 0xFFFFFFFF : 0xFFBBBBBB);

            context.drawCenteredTextWithShadow(this.textRenderer, tabName, x + tabWidth / 2, 6, textColor);
        }
    }

    private void renderRuleList(DrawContext context, int mouseX, int mouseY) {
        int listTop = 24;
        int listBottom = this.height - 6;
        int listWidth = (int) (this.width * 0.65);

        context.enableScissor(0, listTop, listWidth, listBottom);

        if (filteredRules.isEmpty()) {
            String emptyMsg = TAB_FAVORITES.equals(selectedTab)
                    ? "お気に入り登録されたルールはありません（左端の ★ で追加）"
                    : "該当するルールが見つかりません";
            context.drawCenteredTextWithShadow(this.textRenderer, emptyMsg, listWidth / 2, listTop + 30, 0xFFAAAAAA);
        }

        for (int i = 0; i < filteredRules.size(); i++) {
            int y = listTop + (i * ROW_HEIGHT) - scrollOffset;
            if (y + ROW_HEIGHT < listTop || y > listBottom) continue;

            CarpetRule<?> rule = filteredRules.get(i);
            boolean isSelected = rule == selectedRule;
            boolean isModified = pendingChanges.containsKey(rule.name());
            boolean isHovered = mouseX >= 4 && mouseX <= listWidth - 4 && mouseY >= y && mouseY < y + ROW_HEIGHT;

            int rowBg = isSelected ? 0xCC5854A8 : (isHovered ? 0xBB2A2A2A : 0xAA181818);
            int borderColor = isSelected ? 0xFF9B96FF : (isModified ? 0xFFE6A23C : 0xFF383838);

            int rowRight = listWidth - 22;
            context.fill(4, y, rowRight, y + ROW_HEIGHT - 2, rowBg);
            context.drawBorder(4, y, rowRight - 4, ROW_HEIGHT - 2, borderColor);

            boolean fav = CarpetGuiConfig.isFavorite(rule.name());
            context.drawTextWithShadow(
                    this.textRenderer,
                    fav ? "★" : "☆",
                    9,
                    y + 5,
                    fav ? 0xFFFFD700 : 0xFF666666
            );

            context.drawTextWithShadow(
                    this.textRenderer,
                    CarpetGuiTranslations.getRuleName(rule.name()),
                    22,
                    y + 5,
                    0xFFFFFFFF
            );

            String currentVal = pendingChanges.getOrDefault(rule.name(), RuleHelper.toRuleString(rule.value()));
            Text formattedValue = formatRuleValue(currentVal);
            int valWidth = this.textRenderer.getWidth(formattedValue);
            context.drawTextWithShadow(this.textRenderer, formattedValue, rowRight - valWidth - 6, y + 5, 0xFFFFFFFF);

            int resetX = rowRight + 2;
            boolean isDefault = currentVal.equals(RuleHelper.toRuleString(rule.defaultValue()));
            context.fill(resetX, y, resetX + 16, y + ROW_HEIGHT - 2, 0xAA181818);
            context.drawBorder(resetX, y, 16, ROW_HEIGHT - 2, 0xFF383838);
            context.drawCenteredTextWithShadow(
                    this.textRenderer,
                    "↻",
                    resetX + 8,
                    y + 5,
                    isDefault ? 0xFF666666 : 0xFFFFFFFF
            );
        }

        context.disableScissor();
    }

    private Text formatRuleValue(String rawValue) {
        if ("true".equalsIgnoreCase(rawValue)) {
            return Text.literal("オン").formatted(Formatting.GREEN);
        } else if ("false".equalsIgnoreCase(rawValue)) {
            return Text.literal("オフ").formatted(Formatting.RED);
        }
        return Text.literal(rawValue).formatted(Formatting.WHITE);
    }

    private void renderRightPanel(DrawContext context) {
        int panelX = (int) (this.width * 0.65) + 4;
        int panelY = 24;
        int panelWidth = this.width - panelX - 8;
        int panelHeight = this.height - 152;

        context.fill(panelX, panelY, panelX + panelWidth, panelY + panelHeight, 0xBB101010);
        context.drawBorder(panelX, panelY, panelWidth, panelHeight, 0xFF555555);

        if (selectedRule != null) {
            context.drawTextWithShadow(
                    this.textRenderer,
                    Text.literal(CarpetGuiTranslations.getRuleName(selectedRule.name())).formatted(Formatting.BOLD),
                    panelX + 8,
                    panelY + 8,
                    0xFFFFFFFF
            );

            String modTag = "[" + detectModSource(selectedRule) + "]  デフォルト: " + RuleHelper.toRuleString(selectedRule.defaultValue());
            context.drawTextWithShadow(this.textRenderer, modTag, panelX + 8, panelY + 21, 0xFF88AACC);

            String desc = getLocalizedDescription(selectedRule);
            List<OrderedText> lines = this.textRenderer.wrapLines(Text.literal(desc), panelWidth - 16);
            int textY = panelY + 36;
            for (OrderedText line : lines) {
                if (textY + 11 > panelY + panelHeight - 6) break;
                context.drawTextWithShadow(this.textRenderer, line, panelX + 8, textY, 0xFFDDDDDD);
                textY += 11;
            }
        }

        context.drawTextWithShadow(this.textRenderer, "値の直接編集:", panelX + 4, this.height - 124, 0xFFBBBBBB);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (mouseY >= 0 && mouseY <= 20) {
            int tabWidth = Math.max(68, this.width / Math.max(1, tabs.size()));
            int clickedIndex = (int) (mouseX / tabWidth);
            if (clickedIndex >= 0 && clickedIndex < tabs.size()) {
                this.selectedTab = tabs.get(clickedIndex);
                this.scrollOffset = 0;
                updateFilteredRules();
                return true;
            }
        }

        int listTop = 24;
        int listBottom = this.height - 6;
        int listWidth = (int) (this.width * 0.65);

        if (mouseX >= 4 && mouseX <= listWidth && mouseY >= listTop && mouseY <= listBottom) {
            int clickedRow = (int) ((mouseY - listTop + scrollOffset) / ROW_HEIGHT);
            if (clickedRow >= 0 && clickedRow < filteredRules.size()) {
                CarpetRule<?> rule = filteredRules.get(clickedRow);
                int rowRight = listWidth - 22;

                if (mouseX >= 4 && mouseX <= 20) {
                    CarpetGuiConfig.toggleFavorite(rule.name());
                    if (TAB_FAVORITES.equals(selectedTab)) {
                        updateFilteredRules();
                    }
                    return true;
                }

                if (mouseX >= rowRight + 2 && mouseX <= rowRight + 18) {
                    String defVal = RuleHelper.toRuleString(rule.defaultValue());
                    if (defVal.equals(RuleHelper.toRuleString(rule.value()))) {
                        pendingChanges.remove(rule.name());
                    } else {
                        pendingChanges.put(rule.name(), defVal);
                    }
                    if (this.selectedRule == rule) syncValueEditField();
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
            syncValueEditField();
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        int listWidth = (int) (this.width * 0.65);
        if (mouseX <= listWidth) {
            int maxScroll = Math.max(0, (filteredRules.size() * ROW_HEIGHT) - (this.height - 34));
            this.scrollOffset = (int) Math.max(0, Math.min(maxScroll, this.scrollOffset - verticalAmount * 20));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
