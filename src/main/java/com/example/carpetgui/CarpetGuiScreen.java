package com.example.carpetgui;

import carpet.CarpetServer;
import carpet.api.settings.CarpetRule;
import carpet.api.settings.RuleHelper;
import carpet.api.settings.SettingsManager;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.resource.language.I18n;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.jar.JarEntry;
import java.util.jar.JarInputStream;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

public class CarpetGuiScreen extends Screen {
    private static final String TAB_FAVORITES = "FAVORITES";
    private static final String TAB_ALL = "すべて";
    private static final String TAB_CCA = "Crystal Addition";
    private static final int TOP_BAR_HEIGHT = 22;
    private static final int SEARCH_INPUT_W = 56;
    private static final int SEARCH_GAP_FROM_ICON = 6;

    // 根本UI（Glass / Widgets 調）カラー定義
    private static final int BACKDROP_TINT = 0x8C060910;
    private static final int CARD_BG = 0xA8141923;
    private static final int CARD_BG_HOVER = 0xC21E2636;
    private static final int CARD_BG_SELECTED = 0xCC24344D;
    private static final int PANEL_BG = 0xB0121720;
    private static final int BORDER_DEFAULT = 0x48FFFFFF;
    private static final int BORDER_HOVER = 0x80FFFFFF;
    private static final int BORDER_SELECTED = 0xD05AA9FF;
    private static final int BORDER_MODIFIED = 0xE0FFE08A;
    private static final int HIGHLIGHT_TOP = 0x26FFFFFF;

    private static final int TEXT_PRIMARY = 0xFFF4F6FA;
    private static final int TEXT_SECONDARY = 0xFFB4C0D0;
    private static final int TEXT_MUTED = 0xFF7A8596;
    private static final int ACCENT_BLUE = 0xFF9FD0FF;
    private static final int ACCENT_GOLD = 0xFFFFE08A;
    private static final int ACCENT_GREEN = 0xFF6EE7A0;

    private static final Set<String> GLOBAL_FAVORITES = new LinkedHashSet<>();
    private static boolean favoritesLoaded = false;

    private final List<String> tabs = new ArrayList<>();
    private String selectedTab = TAB_ALL;

    private final List<CarpetRule<?>> allRules = new ArrayList<>();
    private final Map<CarpetRule<?>, String> ruleSources = new IdentityHashMap<>();
    private final Set<CarpetRule<?>> ccaRules = Collections.newSetFromMap(new IdentityHashMap<>());
    private List<CarpetRule<?>> filteredRules = new ArrayList<>();
    private CarpetRule<?> selectedRule = null;

    private final Map<String, String> pendingChanges = new LinkedHashMap<>();
    private boolean permanentMode = true;

    private final Map<String, Float> toggleKnobs = new HashMap<>();
    private long lastFrameNs = 0L;
    private float dt = 0.016f;

    private int scrollOffset = 0;
    private static final int ROW_HEIGHT = 28;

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
        ensureFavoritesLoaded();
    }

    private float approach(String key, float target, float rate) {
        float cur = toggleKnobs.getOrDefault(key, target);
        float k = 1.0f - (float) Math.exp(-rate * dt);
        float next = cur + (target - cur) * k;
        if (Math.abs(target - next) < 0.01f) next = target;
        toggleKnobs.put(key, next);
        return next;
    }

    private static Path getGlobalFavoritesFile() {
        return FabricLoader.getInstance().getConfigDir().resolve("carpetgui-favorites.json");
    }

    private static synchronized void ensureFavoritesLoaded() {
        if (favoritesLoaded) return;
        favoritesLoaded = true;
        Path file = getGlobalFavoritesFile();
        if (!Files.exists(file)) return;
        try {
            String content = Files.readString(file, StandardCharsets.UTF_8);
            Matcher m = Pattern.compile("\"([^\"]+)\"").matcher(content);
            while (m.find()) {
                String ruleName = m.group(1);
                if (!ruleName.isBlank()) {
                    GLOBAL_FAVORITES.add(ruleName);
                }
            }
        } catch (IOException ignored) {
        }
    }

    private static synchronized void saveFavoritesToDisk() {
        Path file = getGlobalFavoritesFile();
        try {
            if (file.getParent() != null) {
                Files.createDirectories(file.getParent());
            }
            List<String> sorted = new ArrayList<>(GLOBAL_FAVORITES);
            Collections.sort(sorted);
            StringBuilder sb = new StringBuilder("[\n");
            for (int i = 0; i < sorted.size(); i++) {
                String escaped = sorted.get(i).replace("\\", "\\\\").replace("\"", "\\\"");
                sb.append("  \"").append(escaped).append("\"");
                if (i < sorted.size() - 1) sb.append(",");
                sb.append("\n");
            }
            sb.append("]\n");
            Files.writeString(file, sb.toString(), StandardCharsets.UTF_8);
        } catch (IOException ignored) {
        }
    }

    private boolean isRuleFavorite(String ruleName) {
        ensureFavoritesLoaded();
        return GLOBAL_FAVORITES.contains(ruleName);
    }

    private void toggleRuleFavorite(String ruleName) {
        ensureFavoritesLoaded();
        if (GLOBAL_FAVORITES.contains(ruleName)) {
            GLOBAL_FAVORITES.remove(ruleName);
        } else {
            GLOBAL_FAVORITES.add(ruleName);
        }
        saveFavoritesToDisk();
    }

    private int getSearchInputX() {
        return Math.max(getFavIconWidth() + 40, getSearchIconX() - SEARCH_INPUT_W - SEARCH_GAP_FROM_ICON);
    }

    @Override
    protected void init() {
        super.init();
        lastFrameNs = System.nanoTime();
        ensureFavoritesLoaded();
        loadRulesFromCarpet();

        this.rightPanelX = (int) (this.width * 0.62) + 8;
        this.rightPanelWidth = Math.max(80, this.width - this.rightPanelX - 10);

        int searchInputX = getSearchInputX();
        this.searchField = new TextFieldWidget(
                this.textRenderer,
                searchInputX,
                7,
                SEARCH_INPUT_W,
                12,
                Text.literal("")
        );
        this.searchField.setDrawsBackground(false);
        this.searchField.setMaxLength(16);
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
        ruleSources.clear();
        ccaRules.clear();
        tabs.clear();
        tabs.add(TAB_FAVORITES);
        tabs.add(TAB_ALL);
        tabs.add("Carpet");
        tabs.add(TAB_CCA);

        Set<String> seenRuleNames = new HashSet<>();

        if (CarpetServer.settingsManager != null) {
            for (CarpetRule<?> rule : CarpetServer.settingsManager.getCarpetRules()) {
                if (seenRuleNames.add(rule.name())) {
                    allRules.add(rule);
                    String source = classifyByCategoryOrName(rule, false);
                    if (TAB_CCA.equals(source)) {
                        ccaRules.add(rule);
                    }
                    ruleSources.put(rule, source);
                }
            }
        }

        for (SettingsManager ccaMgr : findCrystalSettingsManagers()) {
            for (CarpetRule<?> rule : ccaMgr.getCarpetRules()) {
                if (seenRuleNames.add(rule.name())) {
                    allRules.add(rule);
                    ccaRules.add(rule);
                    ruleSources.put(rule, TAB_CCA);
                }
            }
        }

        for (CarpetRule<?> rule : allRules) {
            String source = ruleSources.getOrDefault(rule, "Carpet");
            if (!tabs.contains(source)) {
                tabs.add(source);
            }
        }
    }

    private List<SettingsManager> findCrystalSettingsManagers() {
        List<SettingsManager> found = new ArrayList<>();
        Set<String> candidateClasses = new LinkedHashSet<>();

        try {
            for (ModContainer mod : FabricLoader.getInstance().getAllMods()) {
                String id = mod.getMetadata().getId().toLowerCase(Locale.ROOT);
                String name = mod.getMetadata().getName().toLowerCase(Locale.ROOT);
                if (id.contains("cca") || id.contains("crystal") || name.contains("crystal")) {
                    for (Path rootPath : mod.getRootPaths()) {
                        collectClassNamesFromPath(rootPath, candidateClasses);
                    }
                    Path modsDir = FabricLoader.getInstance().getGameDir().resolve("mods");
                    if (Files.isDirectory(modsDir)) {
                        try (var stream = Files.list(modsDir)) {
                            stream.filter(p -> p.toString().endsWith(".jar"))
                                    .filter(p -> {
                                        String fn = p.getFileName().toString().toLowerCase(Locale.ROOT);
                                        return fn.contains("cca") || fn.contains("crystal");
                                    })
                                    .forEach(jarPath -> collectClassNamesFromJar(jarPath, candidateClasses));
                        } catch (Throwable ignored) {
                        }
                    }
                }
            }
        } catch (Throwable ignored) {
        }

        for (String className : candidateClasses) {
            try {
                Class<?> clazz = Class.forName(className, false, CarpetGuiScreen.class.getClassLoader());
                inspectClassForSettingsManager(clazz, found);
            } catch (Throwable ignored) {
            }
        }
        return found;
    }

    private void collectClassNamesFromPath(Path rootPath, Set<String> out) {
        try (var walk = Files.walk(rootPath)) {
            walk.filter(Files::isRegularFile)
                    .filter(p -> p.toString().endsWith(".class"))
                    .forEach(p -> {
                        String rel = rootPath.relativize(p).toString().replace('\\', '/');
                        if (rel.endsWith(".class") && !rel.contains("$")) {
                            out.add(rel.substring(0, rel.length() - 6).replace('/', '.'));
                        }
                    });
        } catch (Throwable ignored) {
        }
    }

    private void collectClassNamesFromJar(Path jarPath, Set<String> out) {
        try (JarInputStream jis = new JarInputStream(Files.newInputStream(jarPath))) {
            JarEntry entry;
            while ((entry = jis.getNextJarEntry()) != null) {
                String name = entry.getName();
                if (!entry.isDirectory() && name.endsWith(".class") && !name.contains("$")) {
                    out.add(name.substring(0, name.length() - 6).replace('/', '.'));
                }
            }
        } catch (Throwable ignored) {
        }
    }

    private void inspectClassForSettingsManager(Class<?> clazz, List<SettingsManager> found) {
        for (Field field : clazz.getDeclaredFields()) {
            if (!Modifier.isStatic(field.getModifiers())) continue;
            if (SettingsManager.class.isAssignableFrom(field.getType())) {
                try {
                    field.setAccessible(true);
                    Object val = field.get(null);
                    if (val instanceof SettingsManager sm && !found.contains(sm)) {
                        found.add(sm);
                    }
                } catch (Throwable ignored) {
                }
            }
        }
        for (Method method : clazz.getDeclaredMethods()) {
            if (!Modifier.isStatic(method.getModifiers())) continue;
            if (method.getParameterCount() == 0 && SettingsManager.class.isAssignableFrom(method.getReturnType())) {
                try {
                    method.setAccessible(true);
                    Object val = method.invoke(null);
                    if (val instanceof SettingsManager sm && !found.contains(sm)) {
                        found.add(sm);
                    }
                } catch (Throwable ignored) {
                }
            }
        }
    }

    private String classifyByCategoryOrName(CarpetRule<?> rule, boolean fromCcaManager) {
        if (fromCcaManager) {
            return TAB_CCA;
        }
        Collection<String> categories = rule.categories();
        if (categories != null) {
            for (String cat : categories) {
                if (cat == null) continue;
                String lower = cat.toLowerCase(Locale.ROOT);
                if (lower.contains("cca") || lower.contains("crystal")) {
                    return TAB_CCA;
                }
                if (lower.contains("extras")) return "Carpet Extra";
                if (lower.contains("tis")) return "TIS Addition";
                if (lower.contains("igny")) return "IGNY Addition";
                if (lower.contains("gca") || lower.equals("gugle")) return "Gugle Addition";
            }
        }
        String ruleLower = rule.name().toLowerCase(Locale.ROOT);
        if (ruleLower.startsWith("cca") || ruleLower.contains("crystal")) {
            return TAB_CCA;
        }
        return "Carpet";
    }

    private String detectModSource(CarpetRule<?> rule) {
        return ruleSources.getOrDefault(rule, "Carpet");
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

    private String extractJapaneseNameOnly(String rawRuleName) {
        String full = CarpetGuiTranslations.getRuleName(rawRuleName);
        int idx = full.lastIndexOf(" (");
        if (idx > 0 && full.endsWith(")")) {
            return full.substring(0, idx);
        }
        return full;
    }

    private void updateFilteredRules() {
        String query = searchField != null ? searchField.getText().toLowerCase(Locale.ROOT).trim() : "";

        this.filteredRules = allRules.stream()
                .filter(rule -> {
                    if (TAB_FAVORITES.equals(selectedTab)) {
                        return isRuleFavorite(rule.name());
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
        Map<String, CarpetRule<?>> byName = new HashMap<>();
        for (CarpetRule<?> r : allRules) {
            byName.put(r.name(), r);
        }

        for (Map.Entry<String, String> entry : pendingChanges.entrySet()) {
            String ruleName = entry.getKey();
            CarpetRule<?> targetRule = byName.get(ruleName);
            boolean isCca = targetRule != null && ccaRules.contains(targetRule);
            String prefix = isCca ? "cca " : "carpet ";
            String command = permanentMode
                    ? (prefix + "setDefault " + ruleName + " " + entry.getValue())
                    : (prefix + ruleName + " " + entry.getValue());
            this.client.player.networkHandler.sendChatCommand(command);
        }
        pendingChanges.clear();
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        long now = System.nanoTime();
        dt = lastFrameNs == 0 ? 0.016f : Math.min(0.1f, (now - lastFrameNs) / 1e9f);
        lastFrameNs = now;

        context.fill(0, 0, this.width, this.height, BACKDROP_TINT);

        renderTabsAndIcons(context);
        renderRuleList(context, mouseX, mouseY);
        renderRightPanel(context, mouseX, mouseY);

        super.render(context, mouseX, mouseY, delta);
    }

    private int getFavIconWidth() {
        return 20;
    }

    private int getSearchIconX() {
        return this.width - 18;
    }

    private int getTabAreaStartX() {
        return getFavIconWidth();
    }

    private int getTabAreaWidth() {
        return Math.max(100, getSearchIconX() - SEARCH_INPUT_W - SEARCH_GAP_FROM_ICON - 4 - getTabAreaStartX());
    }

    /** Glass / Widgets 調の半透明パネル描画 */
    private void drawSurface(DrawContext context, int x, int y, int w, int h, int fill, int border, boolean activeAccent) {
        context.fill(x, y, x + w, y + h, fill);
        if (w > 2 && h > 2) {
            context.fill(x + 1, y + 1, x + w - 1, y + 2, HIGHLIGHT_TOP);
        }
        context.fill(x, y, x + w, y + 1, border);
        context.fill(x, y + h - 1, x + w, y + h, border);
        context.fill(x, y, x + 1, y + h, border);
        context.fill(x + w - 1, y, x + w, y + h, border);
        if (activeAccent && w > 4) {
            context.fill(x + 2, y + h - 2, x + w - 2, y + h, ACCENT_BLUE);
        }
    }

    private void renderTabsAndIcons(DrawContext context) {
        boolean favSelected = TAB_FAVORITES.equals(selectedTab);
        String favIcon = favSelected ? "★" : "☆";
        int favColor = favSelected ? ACCENT_GOLD : TEXT_PRIMARY;
        context.drawCenteredTextWithShadow(this.textRenderer, favIcon, 10, 7, favColor);

        List<String> normalTabs = new ArrayList<>();
        for (String t : tabs) {
            if (!TAB_FAVORITES.equals(t)) {
                normalTabs.add(t);
            }
        }

        int count = Math.max(1, normalTabs.size());
        int startX = getTabAreaStartX();
        int areaWidth = getTabAreaWidth();
        int tabWidth = areaWidth / count;

        for (int i = 0; i < normalTabs.size(); i++) {
            String tabName = normalTabs.get(i);
            int x = startX + i * tabWidth;
            int w = (i == normalTabs.size() - 1) ? (startX + areaWidth - x) : (tabWidth - 1);
            boolean isSelected = tabName.equals(selectedTab);

            int bg = isSelected ? CARD_BG_SELECTED : PANEL_BG;
            int border = isSelected ? BORDER_SELECTED : BORDER_DEFAULT;
            drawSurface(context, x, 0, w, TOP_BAR_HEIGHT, bg, border, isSelected);

            int textColor = isSelected ? TEXT_PRIMARY : TEXT_SECONDARY;
            int rawTextWidth = this.textRenderer.getWidth(tabName);
            int maxTextWidth = Math.max(16, w - 4);
            context.getMatrices().push();
            if (rawTextWidth > maxTextWidth) {
                float scale = (float) maxTextWidth / (float) rawTextWidth;
                context.getMatrices().translate(x + w / 2.0f, TOP_BAR_HEIGHT / 2.0f + 1.0f, 0.0f);
                context.getMatrices().scale(scale, scale, 1.0f);
                context.drawCenteredTextWithShadow(this.textRenderer, tabName, 0, -4, textColor);
            } else {
                context.drawCenteredTextWithShadow(this.textRenderer, tabName, x + w / 2, 7, textColor);
            }
            context.getMatrices().pop();
        }

        boolean searchFocused = searchField != null && searchField.isFocused();
        String qText = searchField != null ? searchField.getText() : "";
        int lensColor = (searchFocused || !qText.isEmpty()) ? ACCENT_BLUE : TEXT_PRIMARY;
        context.drawCenteredTextWithShadow(this.textRenderer, "🔍", getSearchIconX() + 8, 7, lensColor);
    }

    private void drawCircle(DrawContext context, int cx, int cy, int radius, int color) {
        int r2 = radius * radius;
        for (int dy = -radius; dy <= radius; dy++) {
            double span = Math.sqrt(Math.max(0.0, r2 - dy * dy));
            int left = (int) Math.floor(cx - xSpan(span));
            int right = (int) Math.ceil(cx + xSpan(span) + 1);
            context.fill(left, cy + dy, right, cy + dy + 1, color);
        }
    }

    private double xSpan(double s) {
        return s;
    }

    private void drawCapsuleToggle(DrawContext context, String ruleKey, int rightX, int centerY, boolean isOn, boolean hovered) {
        float knobT = approach(ruleKey, isOn ? 1.0f : 0.0f, 18.0f);

        int trackW = 30;
        int trackH = 13;
        int x = rightX - trackW;
        int y = centerY - trackH / 2;
        int r = trackH / 2;
        int cy = y + r;
        int leftCx = x + r;
        int rightCx = x + trackW - r;

        int ringColor = isOn ? ACCENT_GREEN : (hovered ? TEXT_PRIMARY : BORDER_HOVER);
        int fillColor = isOn ? 0xB82EA043 : 0x88394252;

        drawCircle(context, leftCx, cy, r, ringColor);
        drawCircle(context, rightCx, cy, r, ringColor);
        context.fill(leftCx, y, rightCx + 1, y + trackH, ringColor);

        int innerR = Math.max(1, r - 1);
        drawCircle(context, leftCx, cy, innerR, fillColor);
        drawCircle(context, rightCx, cy, innerR, fillColor);
        context.fill(leftCx, y + 1, rightCx + 1, y + trackH - 1, fillColor);

        int knobR = 4;
        int minKnobCx = leftCx + 1;
        int maxKnobCx = rightCx - 1;
        int knobCx = Math.round(minKnobCx + (maxKnobCx - minKnobCx) * knobT);

        drawCircle(context, knobCx, cy + 1, knobR, 0x66000000);
        drawCircle(context, knobCx, cy, knobR, TEXT_PRIMARY);
    }

    private void renderRuleList(DrawContext context, int mouseX, int mouseY) {
        int listTop = 26;
        int listBottom = this.height - 6;
        int listWidth = (int) (this.width * 0.62);

        context.enableScissor(0, listTop, listWidth, listBottom);

        if (filteredRules.isEmpty()) {
            String emptyMsg = TAB_FAVORITES.equals(selectedTab)
                    ? "お気に入り登録されたルールはありません（左端の ☆ で追加）"
                    : "該当するルールが見つかりません";
            context.drawCenteredTextWithShadow(this.textRenderer, emptyMsg, listWidth / 2, listTop + 30, TEXT_MUTED);
        }

        for (int i = 0; i < filteredRules.size(); i++) {
            int y = listTop + (i * ROW_HEIGHT) - scrollOffset;
            if (y + ROW_HEIGHT < listTop || y > listBottom) continue;

            CarpetRule<?> rule = filteredRules.get(i);
            boolean isSelected = rule == selectedRule;
            boolean isModified = pendingChanges.containsKey(rule.name());
            boolean isHovered = mouseX >= 4 && mouseX <= listWidth - 4 && mouseY >= y && mouseY < y + ROW_HEIGHT;

            int rowBg = isSelected ? CARD_BG_SELECTED : (isHovered ? CARD_BG_HOVER : CARD_BG);
            int borderColor = isSelected ? BORDER_SELECTED : (isModified ? BORDER_MODIFIED : (isHovered ? BORDER_HOVER : BORDER_DEFAULT));

            int rowRight = listWidth - 22;
            int boxH = ROW_HEIGHT - 2;
            drawSurface(context, 4, y, rowRight - 4, boxH, rowBg, borderColor, false);

            boolean fav = isRuleFavorite(rule.name());
            context.drawTextWithShadow(
                    this.textRenderer,
                    fav ? "★" : "☆",
                    9,
                    y + (boxH - 8) / 2,
                    fav ? ACCENT_GOLD : TEXT_MUTED
            );

            String currentVal = pendingChanges.getOrDefault(rule.name(), RuleHelper.toRuleString(rule.value()));
            boolean isOn = "true".equalsIgnoreCase(currentVal.trim());
            boolean isOff = "false".equalsIgnoreCase(currentVal.trim());

            int rightElemWidth;
            int valueDrawX = 0;
            Text formattedValue = null;

            if (isOn || isOff) {
                rightElemWidth = 30;
            } else {
                formattedValue = formatRuleValue(currentVal);
                rightElemWidth = this.textRenderer.getWidth(formattedValue);
                valueDrawX = rowRight - rightElemWidth - 6;
            }

            int nameStartX = 22;
            int nameMaxRight = Math.max(nameStartX + 10, rowRight - rightElemWidth - 12);
            int availW = nameMaxRight - nameStartX;

            String jpName = extractJapaneseNameOnly(rule.name());
            String enName = rule.name();

            String clippedJp = this.textRenderer.trimToWidth(jpName, availW);
            if (!clippedJp.equals(jpName) && clippedJp.length() > 2) {
                clippedJp = clippedJp.substring(0, clippedJp.length() - 1) + "…";
            }
            context.drawTextWithShadow(this.textRenderer, clippedJp, nameStartX, y + 4, TEXT_PRIMARY);

            String clippedEn = this.textRenderer.trimToWidth(enName, availW);
            if (!clippedEn.equals(enName) && clippedEn.length() > 2) {
                clippedEn = clippedEn.substring(0, clippedEn.length() - 1) + "…";
            }
            context.drawTextWithShadow(this.textRenderer, clippedEn, nameStartX, y + 15, TEXT_SECONDARY);

            if (isOn || isOff) {
                drawCapsuleToggle(context, rule.name(), rowRight - 6, y + boxH / 2, isOn, isHovered);
            } else if (formattedValue != null) {
                context.drawTextWithShadow(this.textRenderer, formattedValue, valueDrawX, y + (boxH - 8) / 2, TEXT_PRIMARY);
            }

            int resetX = rowRight + 2;
            boolean isDefault = currentVal.equals(RuleHelper.toRuleString(rule.defaultValue()));
            drawSurface(context, resetX, y, 16, boxH, PANEL_BG, BORDER_DEFAULT, false);
            context.drawCenteredTextWithShadow(
                    this.textRenderer,
                    "↻",
                    resetX + 8,
                    y + (boxH - 8) / 2,
                    isDefault ? TEXT_MUTED : TEXT_PRIMARY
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
        String trimmed = rawValue.length() > 12 ? rawValue.substring(0, 11) + "…" : rawValue;
        return Text.literal(trimmed).formatted(Formatting.WHITE);
    }

    private void renderRightPanel(DrawContext context, int mouseX, int mouseY) {
        optionRects.clear();

        int panelX = (int) (this.width * 0.62) + 4;
        int panelY = 26;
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

        drawSurface(context, panelX, panelY, panelWidth, panelHeight, PANEL_BG, BORDER_DEFAULT, false);

        if (selectedRule != null) {
            int curY = panelY + 8;
            String titleStr = CarpetGuiTranslations.getRuleName(selectedRule.name());
            List<OrderedText> titleLines = this.textRenderer.wrapLines(
                    Text.literal(titleStr).formatted(Formatting.BOLD),
                    panelWidth - 16
            );
            for (OrderedText tLine : titleLines) {
                if (curY + 11 > panelY + panelHeight - 6) break;
                context.drawTextWithShadow(this.textRenderer, tLine, panelX + 8, curY, TEXT_PRIMARY);
                curY += 11;
            }

            curY += 2;
            if (curY + 11 <= panelY + panelHeight - 6) {
                String modTag = "[" + detectModSource(selectedRule) + "]  デフォルト: " + RuleHelper.toRuleString(selectedRule.defaultValue());
                String clippedTag = this.textRenderer.trimToWidth(modTag, panelWidth - 16);
                context.drawTextWithShadow(this.textRenderer, clippedTag, panelX + 8, curY, ACCENT_BLUE);
                curY += 14;
            }

            String desc = getLocalizedDescription(selectedRule);
            List<OrderedText> lines = this.textRenderer.wrapLines(Text.literal(desc), panelWidth - 16);
            for (OrderedText line : lines) {
                if (curY + 11 > panelY + panelHeight - 6) break;
                context.drawTextWithShadow(this.textRenderer, line, panelX + 8, curY, TEXT_SECONDARY);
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
                drawSurface(context, editFieldX, editFieldY, editFieldW, editFieldH, 0x9910151E, focused ? BORDER_SELECTED : BORDER_DEFAULT, false);
            }
        }

        String modeLabel = permanentMode ? "永続的" : "一時";
        int modeTextColor = permanentMode ? ACCENT_GOLD : ACCENT_BLUE;
        drawActionButton(context, modeBtnX, modeBtnY, modeBtnW, modeBtnH, modeLabel, modeTextColor, mouseX, mouseY, false);
        drawActionButton(context, cancelBtnX, cancelBtnY, cancelBtnW, cancelBtnH, "キャンセル", TEXT_PRIMARY, mouseX, mouseY, false);
        drawActionButton(context, resetBtnX, resetBtnY, resetBtnW, resetBtnH, "元に戻す", TEXT_PRIMARY, mouseX, mouseY, false);
        drawActionButton(context, saveBtnX, saveBtnY, saveBtnW, saveBtnH, "変更を保存", ACCENT_GREEN, mouseX, mouseY, true);
    }

    private void drawActionButton(DrawContext context, int x, int y, int w, int h, String label, int textColor, int mouseX, int mouseY, boolean primaryAccent) {
        boolean hovered = mouseX >= x && mouseX <= x + w && mouseY >= y && mouseY <= y + h;
        int bg = primaryAccent ? (hovered ? 0xCC2EA043 : 0xAA238636) : (hovered ? CARD_BG_HOVER : PANEL_BG);
        int border = primaryAccent ? ACCENT_GREEN : (hovered ? BORDER_HOVER : BORDER_DEFAULT);
        drawSurface(context, x, y, w, h, bg, border, false);
        int textY = y + (h - 8) / 2;
        context.drawCenteredTextWithShadow(this.textRenderer, label, x + w / 2, textY, textColor);
    }

    private boolean isInside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }

    private void renderOptionButtons(DrawContext context, int panelX) {
        String activeVal = pendingChanges.getOrDefault(selectedRule.name(), RuleHelper.toRuleString(selectedRule.value()));
        int labelY = this.height - 122;
        context.drawTextWithShadow(this.textRenderer, "選択肢:", panelX + 4, labelY, TEXT_SECONDARY);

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
            int bg = isCurrent ? 0xBB3B7A57 : PANEL_BG;
            int border = isCurrent ? ACCENT_GREEN : BORDER_DEFAULT;
            drawSurface(context, curX, btnY, bw, btnH, bg, border, false);

            String label = this.textRenderer.trimToWidth(opt, Math.max(8, bw - 4));
            context.drawCenteredTextWithShadow(this.textRenderer, label, curX + bw / 2, btnY + 4, TEXT_PRIMARY);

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

        context.fill(sliderX, sliderY, sliderX + sliderWidth, sliderY + SLIDER_HEIGHT, 0x88242933);
        context.drawBorder(sliderX, sliderY, sliderWidth, SLIDER_HEIGHT, hovered ? ACCENT_BLUE : BORDER_DEFAULT);

        int fillW = (int) Math.round(ratio * sliderWidth);
        if (fillW > 0) {
            context.fill(sliderX + 1, sliderY + 1, sliderX + Math.min(sliderWidth - 1, fillW), sliderY + SLIDER_HEIGHT - 1, 0xCC5E81AC);
        }

        int markerX = sliderX + (int) Math.round(ratio * Math.max(0, sliderWidth - 3));
        context.fill(markerX, sliderY - 2, markerX + 3, sliderY + SLIDER_HEIGHT + 2, TEXT_PRIMARY);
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

        if (mouseY >= 0 && mouseY <= TOP_BAR_HEIGHT && mouseX >= 0 && mouseX < getFavIconWidth()) {
            this.selectedTab = TAB_FAVORITES;
            this.scrollOffset = 0;
            updateFilteredRules();
            return true;
        }

        if (mouseY >= 0 && mouseY <= TOP_BAR_HEIGHT && mouseX >= getSearchIconX() - 2) {
            if (searchField != null) {
                this.setFocused(searchField);
                searchField.setFocused(true);
                return true;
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

        int startX = getTabAreaStartX();
        int areaWidth = getTabAreaWidth();
        if (mouseY >= 0 && mouseY <= TOP_BAR_HEIGHT && mouseX >= startX && mouseX <= startX + areaWidth) {
            List<String> normalTabs = new ArrayList<>();
            for (String t : tabs) {
                if (!TAB_FAVORITES.equals(t)) {
                    normalTabs.add(t);
                }
            }
            int tabWidth = areaWidth / Math.max(1, normalTabs.size());
            int clickedIndex = (int) ((mouseX - startX) / Math.max(1, tabWidth));
            if (clickedIndex >= 0 && clickedIndex < normalTabs.size()) {
                this.selectedTab = normalTabs.get(clickedIndex);
                this.scrollOffset = 0;
                updateFilteredRules();
                return true;
            }
        }

        int listTop = 26;
        int listBottom = this.height - 6;
        int listWidth = (int) (this.width * 0.62);

        if (mouseX >= 4 && mouseX <= listWidth && mouseY >= listTop && mouseY <= listBottom) {
            int clickedRow = (int) ((mouseY - listTop + scrollOffset) / ROW_HEIGHT);
            if (clickedRow >= 0 && clickedRow < filteredRules.size()) {
                CarpetRule<?> rule = filteredRules.get(clickedRow);
                int rowRight = listWidth - 22;

                if (mouseX >= 4 && mouseX <= 20) {
                    toggleRuleFavorite(rule.name());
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
                    if (this.selectedRule == rule) {
                        configureControlsForRule(rule);
                        syncValueEditField();
                    }
                    return true;
                }

                selectRule(rule);
                toggleRuleValue(rule);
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
        if ("true".equalsIgnoreCase(current.trim())) {
            next = "false";
        } else if ("false".equalsIgnoreCase(current.trim())) {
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
        int listWidth = (int) (this.width * 0.62);
        if (mouseX <= listWidth) {
            int maxScroll = Math.max(0, (filteredRules.size() * ROW_HEIGHT) - (this.height - 34));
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
