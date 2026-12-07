package com.example.carpetgui;

import carpet.CarpetServer;
import carpet.api.settings.CarpetRule;
import carpet.api.settings.RuleHelper;
import carpet.api.settings.SettingsManager;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.resource.language.I18n;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.sound.SoundCategory;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import org.lwjgl.BufferUtils;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.opengl.GL11;

import javax.imageio.ImageIO;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.DataLine;
import javax.sound.sampled.SourceDataLine;
import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.font.FontRenderContext;
import java.awt.font.GlyphVector;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.jar.JarEntry;
import java.util.jar.JarInputStream;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

public class CarpetGuiScreen extends Screen {
    private static final String TAB_FAVORITES = "FAVORITES";
    private static final String TAB_ALL = "すべて";
    private static final String TAB_MODIFIED = "変更済み";
    private static final String TAB_CCA = "Crystal";
    private static final int TOP_BAR_HEIGHT = 24;
    private static final int CONTENT_TOP = 28;
    private static final int SEARCH_INPUT_W = 54;
    private static final int SEARCH_GAP_FROM_ICON = 14;

    private static final int TOGGLE_DRAW_W = 28;
    private static final int TOGGLE_DRAW_H = 14;
    private static final int TEX_SCALE = 4;
    private static final int TOGGLE_TEX_W = TOGGLE_DRAW_W * TEX_SCALE;
    private static final int TOGGLE_TEX_H = TOGGLE_DRAW_H * TEX_SCALE;
    private static final int KNOB_TEX_SIZE = TOGGLE_DRAW_H * TEX_SCALE;

    private static final int STAR_LIST_SIZE = 10;
    private static final int STAR_TAB_SIZE = 11;
    private static final int STAR_TEX_SIZE = 64;

    private static final int RESET_DRAW_SIZE = 10;
    private static final int RESET_TEX_SIZE = 64;

    private static final int SEARCH_ICON_SIZE = 10;
    private static final int CLEAR_ICON_SIZE = 8;
    private static final int ARROW_ICON_SIZE = 6;
    private static final int ICON_TEX_SIZE = 64;

    private static final int ROUND_TEX_SIZE = 128;
    private static final int ROUND_TEX_CORNER = 48;

    private static final Identifier TEX_TRACK_OFF = Identifier.of("carpetgui", "dynamic/toggle_track_off");
    private static final Identifier TEX_TRACK_ON = Identifier.of("carpetgui", "dynamic/toggle_track_on");
    private static final Identifier TEX_KNOB = Identifier.of("carpetgui", "dynamic/toggle_knob");
    private static final Identifier TEX_GLASS_FILL = Identifier.of("carpetgui", "dynamic/glass_fill");
    private static final Identifier TEX_GLASS_BORDER = Identifier.of("carpetgui", "dynamic/glass_border");
    private static final Identifier TEX_STAR_OFF = Identifier.of("carpetgui", "dynamic/star_off");
    private static final Identifier TEX_STAR_ON = Identifier.of("carpetgui", "dynamic/star_on");
    private static final Identifier TEX_RESET = Identifier.of("carpetgui", "dynamic/reset_icon");
    private static final Identifier TEX_SEARCH = Identifier.of("carpetgui", "dynamic/search_icon");
    private static final Identifier TEX_CLEAR = Identifier.of("carpetgui", "dynamic/clear_icon");
    private static final Identifier TEX_ARROW_DOWN = Identifier.of("carpetgui", "dynamic/arrow_down");
    private static final Identifier TEX_ARROW_UP = Identifier.of("carpetgui", "dynamic/arrow_up");
    private static final Identifier TEX_CUSTOM_BG = Identifier.of("carpetgui", "dynamic/custom_bg");
    private static final Identifier TEX_DISSOLVE = Identifier.of("carpetgui", "dynamic/dissolve_frame");
    private static boolean uiTexturesReady = false;

    // カスタム背景画像・背景モードステート（config/carpetgui-bg/ フォルダ優先）
    private static final int CUSTOM_BG_MAX_DIM = 1920;
    private static boolean usePhotoBackground = true;
    private static boolean settingsLoaded = false;
    private static boolean customBgAvailable = false;
    private static int customBgW = 0;
    private static int customBgH = 0;
    private static String customBgSourceKey = null;
    private static long customBgLastModified = -1L;
    private long lastBgPollMs = 0L;

    // ルール変更・プリセット適用時のチャット通知ブロック用
    private static volatile long suppressGameMsgUntilMs = 0L;
    private static boolean chatFilterRegistered = false;

    // ガラス風カラーパレット
    private static final int BACKDROP_TOP = 0x5206080E;
    private static final int BACKDROP_BOTTOM = 0x8204060A;
    private static final int PHOTO_OVERLAY_TOP = 0x42080C14;
    private static final int PHOTO_OVERLAY_BOTTOM = 0x6A060A10;
    private static final int SURFACE_CARD = 0x76242B37;
    private static final int SURFACE_CARD_HOVER = 0x94354050;
    private static final int SURFACE_CARD_ACTIVE = 0xA62B4568;
    private static final int SURFACE_PANEL = 0x761D232D;
    private static final int SURFACE_CTRL = 0x84262E3C;

    private static final int BORDER_CARD = 0x9AE8EFF8;
    private static final int BORDER_HOVER = 0xDDFFFFFF;
    private static final int BORDER_ACTIVE = 0xFF7CC4FF;
    private static final int BORDER_MODIFIED = 0xFFFFDF80;

    private static final int TXT_MAIN = 0xFFF5F8FC;
    private static final int TXT_SUB = 0xFFC6D0DE;
    private static final int TXT_DIM = 0xFF8C98AA;
    private static final int ACCENT_SKY = 0xFF9FD0FF;
    private static final int ACCENT_GOLD = 0xFFFFD966;
    private static final int ACCENT_OK = 0xFF6EE7A0;
    private static final int ACCENT_OFF = 0xFFFF7B7B;
    private static final int SLIDER_FILL = 0xCC5E81AC;

    // クローズ崩壊演出パラメータ
    private static final float CLOSE_DURATION_SEC = 0.58f;
    private static final int MAX_SHARDS = 180;
    private static final int DISSOLVE_TILE_SIZE = 16;
    private static final int DISSOLVE_MAX_DIM = 2560;

    private static final Set<String> GLOBAL_FAVORITES = new LinkedHashSet<>();
    private static boolean favoritesLoaded = false;

    private static final Map<Integer, Map<String, String>> GLOBAL_PRESETS = new LinkedHashMap<>();
    private static boolean presetsLoaded = false;

    // 未登録ルール向けのMod内蔵説明文フォールバック
    private static final Map<String, String> MOD_DESC_JA = new HashMap<>();
    private static final Map<String, String> MOD_DESC_EN = new HashMap<>();
    private static final Map<String, String> MOD_DESC_ZH = new HashMap<>();
    private static final Map<String, List<String>> MOD_EXTRA_JA = new HashMap<>();
    private static final Map<String, List<String>> MOD_EXTRA_EN = new HashMap<>();
    private static final Map<String, List<String>> MOD_EXTRA_ZH = new HashMap<>();
    private static boolean modLangsLoaded = false;

    private final List<String> tabs = new ArrayList<>();
    private final List<TabRect> tabRects = new ArrayList<>();
    private String selectedTab = TAB_ALL;

    private final List<CarpetRule<?>> allRules = new ArrayList<>();
    private final Map<CarpetRule<?>, String> ruleSources = new IdentityHashMap<>();
    private final Set<CarpetRule<?>> ccaRules = Collections.newSetFromMap(new IdentityHashMap<>());
    private List<CarpetRule<?>> filteredRules = new ArrayList<>();
    private CarpetRule<?> selectedRule = null;

    private final Map<String, String> pendingChanges = new LinkedHashMap<>();
    private boolean permanentMode = true;

    private final Map<String, Float> knobAnim = new HashMap<>();
    private long lastTimeNs = 0L;
    private float dt = 0.016f;

    private int scrollOffset = 0;
    private static final int ROW_HEIGHT = 28;
    private boolean draggingScrollbar = false;
    private double scrollbarDragOffsetY = 0.0;

    private int detailScrollOffset = 0;
    private int detailMaxScroll = 0;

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
    private int editFieldH = 14;

    private int modeBtnX, modeBtnY, modeBtnW, modeBtnH;
    private int cancelBtnX, cancelBtnY, cancelBtnW, cancelBtnH;
    private int saveBtnX, saveBtnY, saveBtnW, saveBtnH;

    private boolean presetMenuOpen = false;
    private int selectedPresetSlot = 1;
    private int presetAreaX, presetAreaW;
    private int presetToggleY, presetToggleH;
    private int presetSlotsY, presetSlotsH;
    private int presetActionsY, presetActionsH;
    private String presetStatusMsg = "";
    private long presetStatusExpireMs = 0L;

    // 崩壊クローズ演出用ステート（ネイティブ等倍＋タイル最適化）
    private boolean closing = false;
    private boolean capturePending = false;
    private float closeProgress = 0.0f;
    private int dissolveW = 0;
    private int dissolveH = 0;
    private int dissolveTileCols = 0;
    private int dissolveTileRows = 0;
    private int[] capturedRgb = null;
    private byte[] dissolveMask = null;
    private short[] dissolveField = null;
    private short[] tileMinField = null;
    private short[] tileMaxField = null;
    private NativeImage dissolveImage = null;
    private NativeImageBackedTexture dissolveTexture = null;
    private final List<UiMaskRect> capturedUiRects = new ArrayList<>();
    private final List<DissolveShard> dissolveShards = new ArrayList<>();
    private final Random shardRng = new Random();
    private int dissolveRngState = 1337;

    private enum UiSfx {
        TAP,
        TOGGLE,
        STAR,
        BACK,
        CLOSE
    }

    // 実モニター解像度1:1 ＋ 2倍スーパーサンプリングによる細身・コンパクト描画エンジン
    private static final class SmoothFont {
        private static final int ATLAS_SIZE = 2048;
        private static final float BASE_GUI_FONT_SIZE = 6.4f;
        private static final int SS = 2;
        private static final int PAD_1X = 1;

        private static final class AtlasPage {
            final Identifier id;
            final NativeImage image;
            final NativeImageBackedTexture texture;
            int cursorX = 2;
            int cursorY = 2;
            int rowHeight = 0;
            boolean dirty = false;

            AtlasPage(int index, MinecraftClient mc) {
                this.id = Identifier.of("carpetgui", "dynamic/smooth_font_atlas_" + index);
                this.image = new NativeImage(ATLAS_SIZE, ATLAS_SIZE, true);
                for (int y = 0; y < ATLAS_SIZE; y++) {
                    for (int x = 0; x < ATLAS_SIZE; x++) {
                        this.image.setColorArgb(x, y, 0x00FFFFFF);
                    }
                }
                this.texture = new NativeImageBackedTexture(this.image);
                this.texture.setFilter(true, false);
                mc.getTextureManager().registerTexture(this.id, this.texture);
                this.dirty = true;
            }
        }

        private static final class Glyph {
            final int pageIndex;
            final int u, v, w, h;
            final int xOffset, yOffset;
            final float advanceReal;

            Glyph(int pageIndex, int u, int v, int w, int h, int xOffset, int yOffset, float advanceReal) {
                this.pageIndex = pageIndex;
                this.u = u;
                this.v = v;
                this.w = w;
                this.h = h;
                this.xOffset = xOffset;
                this.yOffset = yOffset;
                this.advanceReal = advanceReal;
            }
        }

        private static boolean available = false;
        private static double builtGuiScale = -1.0;
        private static int scratchSize = 128;
        private static int originX = 32;
        private static int originY = 92;

        private static Font customFontBase = null;
        private static boolean customFontChecked = false;
        private static final List<Font> LATIN_CHAIN = new ArrayList<>();
        private static final List<Font> CJK_CHAIN = new ArrayList<>();
        private static final List<Font> TITLE_LATIN_CHAIN = new ArrayList<>();
        private static final List<Font> TITLE_CJK_CHAIN = new ArrayList<>();

        private static final List<AtlasPage> PAGES = new ArrayList<>();
        private static final Map<Integer, Glyph> GLYPHS = new HashMap<>();
        private static BufferedImage scratch;
        private static Graphics2D g2;
        private static float baselineOffsetGui = 5.8f;

        private static void loadCustomFontIfPresent() {
            if (customFontChecked) return;
            customFontChecked = true;
            Path cfgDir = FabricLoader.getInstance().getConfigDir();
            Path[] candidates = {
                    cfgDir.resolve("carpetgui-font.ttf"),
                    cfgDir.resolve("carpetgui-font.otf")
            };
            for (Path p : candidates) {
                if (Files.isRegularFile(p)) {
                    try (InputStream is = Files.newInputStream(p)) {
                        customFontBase = Font.createFont(Font.TRUETYPE_FONT, is);
                        return;
                    } catch (Throwable ignored) {
                    }
                }
            }
        }

        static synchronized boolean ensureReady() {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc == null || mc.getTextureManager() == null || mc.getWindow() == null) return false;

            double curScale = Math.max(1.0, Math.min(6.0, mc.getWindow().getScaleFactor()));
            if (available && Math.abs(curScale - builtGuiScale) < 0.01) {
                return true;
            }

            try {
                builtGuiScale = curScale;
                float bakePx = (float) Math.max(13.0, BASE_GUI_FONT_SIZE * curScale * SS);

                loadCustomFontIfPresent();
                buildFontChains(bakePx);

                scratchSize = Math.max(128, ((int) Math.ceil(bakePx * 2.5f) + 1) & ~1);
                originX = (scratchSize / 4) & ~1;
                originY = ((int) (scratchSize * 0.72f)) & ~1;

                scratch = new BufferedImage(scratchSize, scratchSize, BufferedImage.TYPE_INT_ARGB);
                g2 = scratch.createGraphics();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
                g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
                g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);

                Font refLat = LATIN_CHAIN.get(0);
                Font refCjk = CJK_CHAIN.get(0);
                FontRenderContext frc = g2.getFontRenderContext();
                Rectangle bLat = refLat.createGlyphVector(frc, "A").getPixelBounds(frc, 0.0f, 0.0f);
                Rectangle bJa = refCjk.canDisplay('あ')
                        ? refCjk.createGlyphVector(frc, "あ").getPixelBounds(frc, 0.0f, 0.0f)
                        : bLat;
                float centerRelBake = ((bLat.y + bLat.height * 0.5f) + (bJa.y + bJa.height * 0.5f)) * 0.5f;
                baselineOffsetGui = 4.0f - (float) (centerRelBake / (SS * curScale));

                PAGES.clear();
                GLYPHS.clear();
                PAGES.add(new AtlasPage(0, mc));

                available = true;

                StringBuilder prewarm = new StringBuilder();
                for (char c = 32; c <= 126; c++) prewarm.append(c);
                prewarm.append("…・（）「」【】※→〜／＝");
                ensureChars(prewarm.toString(), false);
                uploadAllDirty();
                return true;
            } catch (Throwable ignored) {
                available = false;
                return false;
            }
        }

        private static void buildFontChains(float bakePx) {
            LATIN_CHAIN.clear();
            CJK_CHAIN.clear();
            TITLE_LATIN_CHAIN.clear();
            TITLE_CJK_CHAIN.clear();

            if (customFontBase != null) {
                Font customReg = customFontBase.deriveFont(Font.PLAIN, bakePx);
                LATIN_CHAIN.add(customReg);
                CJK_CHAIN.add(customReg);
                TITLE_LATIN_CHAIN.add(customReg);
                TITLE_CJK_CHAIN.add(customReg);
            }

            Set<String> installed = new HashSet<>();
            try {
                installed.addAll(Arrays.asList(
                        GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()
                ));
            } catch (Throwable ignored) {
            }

            String[] latinCandidates = {
                    "Inter",
                    "MiSans",
                    "HarmonyOS Sans",
                    "SF Pro Text",
                    "SF Pro Display",
                    "Noto Sans",
                    "Roboto",
                    "Aptos",
                    "BIZ UDPGothic",
                    "Yu Gothic UI Semilight",
                    "Yu Gothic",
                    "Hiragino Sans",
                    "Yu Gothic UI",
                    "Segoe UI Semilight",
                    "Segoe UI",
                    "Arial"
            };
            String[] cjkCandidates = {
                    "BIZ UDPGothic",
                    "Noto Sans JP",
                    "Noto Sans CJK JP",
                    "Hiragino Sans",
                    "Yu Gothic UI Semilight",
                    "Yu Gothic",
                    "Yu Gothic UI",
                    "Meiryo UI",
                    "Meiryo",
                    "MS UI Gothic"
            };

            for (String name : latinCandidates) {
                if (installed.contains(name)) {
                    Font f = new Font(name, Font.PLAIN, 1).deriveFont(Font.PLAIN, bakePx);
                    LATIN_CHAIN.add(f);
                    TITLE_LATIN_CHAIN.add(f);
                }
            }
            for (String name : cjkCandidates) {
                if (installed.contains(name)) {
                    Font f = new Font(name, Font.PLAIN, 1).deriveFont(Font.PLAIN, bakePx);
                    CJK_CHAIN.add(f);
                    TITLE_CJK_CHAIN.add(f);
                }
            }

            Font defSans = new Font(Font.SANS_SERIF, Font.PLAIN, 1).deriveFont(Font.PLAIN, bakePx);
            Font defDlg = new Font(Font.DIALOG, Font.PLAIN, 1).deriveFont(Font.PLAIN, bakePx);
            LATIN_CHAIN.add(defSans);
            LATIN_CHAIN.add(defDlg);
            CJK_CHAIN.add(defSans);
            CJK_CHAIN.add(defDlg);
            TITLE_LATIN_CHAIN.add(defSans);
            TITLE_LATIN_CHAIN.add(defDlg);
            TITLE_CJK_CHAIN.add(defSans);
            TITLE_CJK_CHAIN.add(defDlg);
        }

        private static Font selectFontForChar(char c, boolean title) {
            boolean isAscii = (c >= 0x20 && c <= 0x7E);
            List<Font> primary = isAscii
                    ? (title ? TITLE_LATIN_CHAIN : LATIN_CHAIN)
                    : (title ? TITLE_CJK_CHAIN : CJK_CHAIN);
            for (Font f : primary) {
                if (f.canDisplay(c)) return f;
            }
            List<Font> secondary = isAscii
                    ? (title ? TITLE_CJK_CHAIN : CJK_CHAIN)
                    : (title ? TITLE_LATIN_CHAIN : LATIN_CHAIN);
            for (Font f : secondary) {
                if (f.canDisplay(c)) return f;
            }
            return primary.get(0);
        }

        private static Glyph getOrBake(char c, boolean title) {
            int key = (((int) c) << 1) | (title ? 1 : 0);
            Glyph existing = GLYPHS.get(key);
            if (existing != null) return existing;

            Font useFont = selectFontForChar(c, title);
            g2.setFont(useFont);
            FontRenderContext frc = g2.getFontRenderContext();
            String s = String.valueOf(c);
            GlyphVector gv = useFont.createGlyphVector(frc, s);

            float advBake = 0.0f;
            if (gv.getNumGlyphs() > 0) {
                advBake = gv.getGlyphMetrics(0).getAdvanceX();
            }
            if (advBake <= 0.01f) {
                FontMetrics fm = g2.getFontMetrics();
                advBake = Math.max(1.0f, fm.charWidth(c));
            }
            float advReal = advBake / SS;

            Rectangle bounds = gv.getPixelBounds(frc, (float) originX, (float) originY);
            if (bounds.width <= 0 || bounds.height <= 0) {
                Glyph empty = new Glyph(0, 0, 0, 0, 0, 0, 0, advReal);
                GLYPHS.put(key, empty);
                return empty;
            }

            int sx0 = Math.max(0, ((bounds.x - SS * PAD_1X) & ~1));
            int sy0 = Math.max(0, ((bounds.y - SS * PAD_1X) & ~1));
            int sx1 = Math.min(scratchSize, ((bounds.x + bounds.width + SS * PAD_1X + 1) & ~1));
            int sy1 = Math.min(scratchSize, ((bounds.y + bounds.height + SS * PAD_1X + 1) & ~1));
            int cellW = Math.max(1, (sx1 - sx0) / SS);
            int cellH = Math.max(1, (sy1 - sy0) / SS);

            g2.setComposite(AlphaComposite.Clear);
            g2.fillRect(0, 0, scratchSize, scratchSize);
            g2.setComposite(AlphaComposite.SrcOver);
            g2.setColor(Color.WHITE);
            g2.drawGlyphVector(gv, (float) originX, (float) originY);

            AtlasPage page = PAGES.get(PAGES.size() - 1);
            if (page.cursorX + cellW + 2 >= ATLAS_SIZE) {
                page.cursorX = 2;
                page.cursorY += page.rowHeight + 2;
                page.rowHeight = 0;
            }
            if (page.cursorY + cellH + 2 >= ATLAS_SIZE) {
                MinecraftClient mc = MinecraftClient.getInstance();
                if (mc != null && mc.getTextureManager() != null) {
                    page = new AtlasPage(PAGES.size(), mc);
                    PAGES.add(page);
                } else {
                    Glyph empty = new Glyph(0, 0, 0, 0, 0, 0, 0, advReal);
                    GLYPHS.put(key, empty);
                    return empty;
                }
            }

            int pageIdx = PAGES.size() - 1;
            int u = page.cursorX;
            int v = page.cursorY;
            double gamma = title ? 1.10 : 1.26;

            for (int py = 0; py < cellH; py++) {
                int by = sy0 + py * SS;
                for (int px = 0; px < cellW; px++) {
                    int bx = sx0 + px * SS;
                    int aSum = ((scratch.getRGB(bx, by) >>> 24) & 0xFF)
                            + ((scratch.getRGB(bx + 1, by) >>> 24) & 0xFF)
                            + ((scratch.getRGB(bx, by + 1) >>> 24) & 0xFF)
                            + ((scratch.getRGB(bx + 1, by + 1) >>> 24) & 0xFF);
                    int a = (aSum + 2) >> 2;
                    int outA = (a >= 8) ? (int) Math.round(255.0 * Math.pow(a / 255.0, gamma)) : 0;
                    page.image.setColorArgb(u + px, v + py, (outA << 24) | 0x00FFFFFF);
                }
            }

            page.cursorX += cellW + 2;
            if (cellH > page.rowHeight) page.rowHeight = cellH;
            page.dirty = true;

            int xOffReal = (sx0 - originX) / SS;
            int yOffReal = (sy0 - originY) / SS;
            Glyph created = new Glyph(pageIdx, u, v, cellW, cellH, xOffReal, yOffReal, advReal);
            GLYPHS.put(key, created);
            return created;
        }

        static void ensureChars(String text, boolean title) {
            if (!ensureReady() || text == null || text.isEmpty()) return;
            for (int i = 0; i < text.length(); i++) {
                char c = text.charAt(i);
                if (c == '\r' || c == '\n') continue;
                getOrBake(c, title);
            }
        }

        static void uploadAllDirty() {
            if (!available) return;
            for (AtlasPage page : PAGES) {
                if (page.dirty) {
                    page.texture.upload();
                    page.dirty = false;
                }
            }
        }

        static float getWidth(String text, boolean title) {
            if (text == null || text.isEmpty() || !ensureReady()) return 0.0f;
            float wReal = 0.0f;
            for (int i = 0; i < text.length(); i++) {
                char c = text.charAt(i);
                if (c == '\r' || c == '\n') continue;
                wReal += getOrBake(c, title).advanceReal;
            }
            return (float) (wReal / builtGuiScale);
        }

        static void draw(DrawContext context, String text, float x, float y, int color, boolean title, boolean snapPixel) {
            if (text == null || text.isEmpty() || !ensureReady()) return;
            ensureChars(text, title);
            uploadAllDirty();

            int alpha = (color >>> 24) & 0xFF;
            if (alpha == 0) return;

            float scale = (float) builtGuiScale;
            float invScale = 1.0f / scale;
            float drawX = snapPixel ? (Math.round(x * scale) * invScale) : x;
            float drawY = snapPixel ? (Math.round((y + baselineOffsetGui) * scale) * invScale) : (y + baselineOffsetGui);

            context.getMatrices().push();
            context.getMatrices().translate(drawX, drawY, 0.0f);
            context.getMatrices().scale(invScale, invScale, 1.0f);

            float penX = 0.0f;
            for (int i = 0; i < text.length(); i++) {
                char c = text.charAt(i);
                if (c == '\r' || c == '\n') continue;
                Glyph g = getOrBake(c, title);
                if (g.w > 0 && g.h > 0) {
                    AtlasPage page = PAGES.get(g.pageIndex);
                    context.drawTexture(RenderLayer::getGuiTextured, page.id,
                            Math.round(penX) + g.xOffset, g.yOffset,
                            g.u, g.v, g.w, g.h, g.w, g.h, ATLAS_SIZE, ATLAS_SIZE, color);
                }
                penX += g.advanceReal;
            }

            context.getMatrices().pop();
        }
    }

    // タクティル・メカニカル／ウッド系カスタムサウンド合成エンジン
    private static final class GlassSoundEngine {
        private static final float SAMPLE_RATE = 44100.0f;
        private static final int CHUNK_SAMPLES = 512;
        private static final EnumMap<UiSfx, float[]> BANK = new EnumMap<>(UiSfx.class);
        private static final ConcurrentLinkedQueue<ActiveVoice> INCOMING = new ConcurrentLinkedQueue<>();
        private static final Object WAKE_LOCK = new Object();
        private static volatile boolean initialized = false;
        private static volatile boolean audioFailed = false;

        private static final class ActiveVoice {
            final float[] data;
            final float gain;
            int pos = 0;

            ActiveVoice(float[] data, float gain) {
                this.data = data;
                this.gain = gain;
            }
        }

        private static synchronized void initIfNeeded() {
            if (initialized) return;
            initialized = true;
            try {
                BANK.put(UiSfx.TAP, synthTap());
                BANK.put(UiSfx.TOGGLE, synthToggleOn());
                BANK.put(UiSfx.STAR, synthStar());
                BANK.put(UiSfx.BACK, synthBack());
                BANK.put(UiSfx.CLOSE, synthClose());

                Thread worker = new Thread(GlassSoundEngine::mixerLoop, "CarpetGui-TactileAudio");
                worker.setDaemon(true);
                worker.start();
            } catch (Throwable ignored) {
                audioFailed = true;
            }
        }

        static void play(UiSfx sfx, float masterVolume) {
            if (audioFailed || masterVolume <= 0.005f) return;
            initIfNeeded();
            float[] data = BANK.get(sfx);
            if (data == null) return;
            INCOMING.add(new ActiveVoice(data, Math.min(1.0f, masterVolume)));
            synchronized (WAKE_LOCK) {
                WAKE_LOCK.notify();
            }
        }

        private static void mixerLoop() {
            AudioFormat fmt = new AudioFormat(SAMPLE_RATE, 16, 1, true, false);
            DataLine.Info info = new DataLine.Info(SourceDataLine.class, fmt);
            List<ActiveVoice> active = new ArrayList<>();
            float[] mixBuf = new float[CHUNK_SAMPLES];
            byte[] pcmBuf = new byte[CHUNK_SAMPLES * 2];
            SourceDataLine line = null;
            int idleChunks = 0;

            while (true) {
                ActiveVoice v;
                while ((v = INCOMING.poll()) != null) {
                    if (active.size() < 12) active.add(v);
                }

                if (active.isEmpty()) {
                    idleChunks++;
                    if (line != null && idleChunks > 120) {
                        try {
                            line.drain();
                            line.stop();
                            line.close();
                        } catch (Throwable ignored) {
                        }
                        line = null;
                    }
                    if (line == null) {
                        synchronized (WAKE_LOCK) {
                            if (INCOMING.isEmpty()) {
                                try {
                                    WAKE_LOCK.wait();
                                } catch (InterruptedException ignored) {
                                }
                            }
                        }
                        idleChunks = 0;
                        continue;
                    }
                } else {
                    idleChunks = 0;
                }

                if (line == null) {
                    try {
                        line = (SourceDataLine) AudioSystem.getLine(info);
                        line.open(fmt, CHUNK_SAMPLES * 4);
                        line.start();
                    } catch (Throwable ignored) {
                        audioFailed = true;
                        active.clear();
                        return;
                    }
                }

                Arrays.fill(mixBuf, 0.0f);
                Iterator<ActiveVoice> it = active.iterator();
                while (it.hasNext()) {
                    ActiveVoice voice = it.next();
                    int rem = voice.data.length - voice.pos;
                    int count = Math.min(CHUNK_SAMPLES, rem);
                    for (int i = 0; i < count; i++) {
                        mixBuf[i] += voice.data[voice.pos + i] * voice.gain;
                    }
                    voice.pos += count;
                    if (voice.pos >= voice.data.length) {
                        it.remove();
                    }
                }

                for (int i = 0; i < CHUNK_SAMPLES; i++) {
                    double s = Math.tanh(mixBuf[i]);
                    int val = (int) Math.round(s * 32767.0);
                    if (val > 32767) val = 32767;
                    else if (val < -32768) val = -32768;
                    pcmBuf[i * 2] = (byte) (val & 0xFF);
                    pcmBuf[i * 2 + 1] = (byte) ((val >>> 8) & 0xFF);
                }

                try {
                    line.write(pcmBuf, 0, pcmBuf.length);
                } catch (Throwable ignored) {
                    try {
                        line.close();
                    } catch (Throwable ignored2) {
                    }
                    line = null;
                }
            }
        }

        private static float[] synthTap() {
            int n = (int) (SAMPLE_RATE * 0.026f);
            float[] buf = new float[n];
            Random rng = new Random(101);
            double phase = 0.0;
            double lp = 0.0;
            double hp = 0.0;
            for (int i = 0; i < n; i++) {
                double t = i / (double) SAMPLE_RATE;
                double white = rng.nextDouble() * 2.0 - 1.0;
                lp += (white - lp) * 0.48;
                hp += (lp - hp) * 0.14;
                double click = (lp - hp) * Math.exp(-t * 820.0) * 0.55;

                double freq = 135.0 + 255.0 * Math.exp(-t * 230.0);
                phase += 2.0 * Math.PI * freq / SAMPLE_RATE;
                double env = Math.min(1.0, t / 0.0012) * Math.exp(-t * 175.0);
                double body = Math.sin(phase) * env * 0.50;

                buf[i] = (float) ((click + body) * 0.68);
            }
            return buf;
        }

        private static float[] synthToggleOn() {
            int n = (int) (SAMPLE_RATE * 0.072f);
            float[] buf = new float[n];
            Random rng = new Random(202);
            double p1 = 0.0;
            double p2 = 0.0;
            double lp = 0.0;
            double hp = 0.0;
            for (int i = 0; i < n; i++) {
                double t = i / (double) SAMPLE_RATE;
                double white = rng.nextDouble() * 2.0 - 1.0;
                lp += (white - lp) * 0.50;
                hp += (lp - hp) * 0.16;
                double snapNoise = lp - hp;

                double f1 = 140.0 + 180.0 * Math.exp(-t * 260.0);
                p1 += 2.0 * Math.PI * f1 / SAMPLE_RATE;
                double env1 = Math.min(1.0, t / 0.001) * Math.exp(-t * 240.0);
                double s = snapNoise * Math.exp(-t * 1050.0) * 0.34 + Math.sin(p1) * env1 * 0.28;

                double t2 = t - 0.017;
                if (t2 > 0.0) {
                    double f2 = 300.0 + 260.0 * Math.exp(-t2 * 165.0);
                    p2 += 2.0 * Math.PI * f2 / SAMPLE_RATE;
                    double env2 = Math.min(1.0, t2 / 0.0012) * Math.exp(-t2 * 105.0);
                    double click2 = snapNoise * Math.exp(-t2 * 820.0) * 0.34;
                    double tone2 = (Math.sin(p2) * 0.85 + Math.sin(p2 * 2.0) * 0.15) * env2 * 0.50;
                    s += click2 + tone2;
                }
                buf[i] = (float) (s * 0.66);
            }
            return buf;
        }

        private static float[] synthStar() {
            int n = (int) (SAMPLE_RATE * 0.145f);
            float[] buf = new float[n];
            double p1 = 0.0;
            double p2 = 0.0;
            for (int i = 0; i < n; i++) {
                double t = i / (double) SAMPLE_RATE;
                double f1 = 587.33 + 16.0 * Math.exp(-t * 180.0);
                p1 += 2.0 * Math.PI * f1 / SAMPLE_RATE;
                double env1 = Math.min(1.0, t / 0.002) * Math.exp(-t * 36.0);
                double s = (Math.sin(p1) * 0.80
                        + Math.sin(p1 * 2.0) * 0.14 * Math.exp(-t * 95.0)
                        + Math.sin(p1 * 3.98) * 0.06 * Math.exp(-t * 150.0)) * env1;

                double t2 = t - 0.032;
                if (t2 > 0.0) {
                    double f2 = 880.00 + 20.0 * Math.exp(-t2 * 180.0);
                    p2 += 2.0 * Math.PI * f2 / SAMPLE_RATE;
                    double env2 = Math.min(1.0, t2 / 0.002) * Math.exp(-t2 * 32.0);
                    s += (Math.sin(p2) * 0.82
                            + Math.sin(p2 * 2.0) * 0.12 * Math.exp(-t2 * 95.0)
                            + Math.sin(p2 * 3.98) * 0.06 * Math.exp(-t2 * 150.0)) * env2;
                }
                buf[i] = (float) (s * 0.36);
            }
            return buf;
        }

        private static float[] synthBack() {
            int n = (int) (SAMPLE_RATE * 0.044f);
            float[] buf = new float[n];
            Random rng = new Random(303);
            double phase = 0.0;
            double lp = 0.0;
            for (int i = 0; i < n; i++) {
                double t = i / (double) SAMPLE_RATE;
                double white = rng.nextDouble() * 2.0 - 1.0;
                lp += (white - lp) * 0.18;
                double thump = lp * Math.exp(-t * 220.0) * 0.28;

                double freq = 85.0 + 135.0 * Math.exp(-t * 145.0);
                phase += 2.0 * Math.PI * freq / SAMPLE_RATE;
                double env = Math.min(1.0, t / 0.002) * Math.exp(-t * 95.0);
                double body = Math.sin(phase) * env * 0.44;
                buf[i] = (float) ((thump + body) * 0.68);
            }
            return buf;
        }

        private static float[] synthClose() {
            int n = (int) (SAMPLE_RATE * 0.32f);
            float[] buf = new float[n];
            Random rng = new Random(404);
            double lpAir = 0.0;
            double hpAir = 0.0;
            double lpGrain = 0.0;
            double grainEnv = 0.0;
            int nextGrainAt = 600;
            for (int i = 0; i < n; i++) {
                double t = i / (double) SAMPLE_RATE;
                double white = rng.nextDouble() * 2.0 - 1.0;

                double alpha = 0.035 + 0.22 * Math.exp(-t * 6.5);
                lpAir += (white - lpAir) * alpha;
                hpAir += (lpAir - hpAir) * 0.015;
                double air = (lpAir - hpAir) * Math.min(1.0, t / 0.035) * Math.exp(-t * 8.2) * 0.32;

                if (i >= nextGrainAt && t > 0.015 && t < 0.26) {
                    grainEnv = 0.22 + rng.nextDouble() * 0.22;
                    nextGrainAt = i + 220 + rng.nextInt(520);
                }
                grainEnv *= 0.965;
                lpGrain += (white - lpGrain) * 0.35;
                double crumble = (white - lpGrain) * grainEnv * Math.exp(-t * 5.5) * 0.24;

                buf[i] = (float) (air + crumble);
            }
            return buf;
        }
    }

    private void playSfx(UiSfx sfx) {
        float vol = 0.8f;
        if (this.client != null && this.client.options != null) {
            vol = this.client.options.getSoundVolume(SoundCategory.MASTER);
        }
        GlassSoundEngine.play(sfx, vol);
    }

    // --- 背景モード設定の保存・読み込み ＆ 写真フォルダ操作 ---

    private static Path getSettingsFile() {
        return FabricLoader.getInstance().getConfigDir().resolve("carpetgui-settings.json");
    }

    private static Path getBackgroundFolder() {
        return FabricLoader.getInstance().getConfigDir().resolve("carpetgui-bg");
    }

    private static synchronized void ensureSettingsLoaded() {
        if (settingsLoaded) return;
        settingsLoaded = true;
        Path file = getSettingsFile();
        if (!Files.exists(file)) return;
        try {
            String content = Files.readString(file, StandardCharsets.UTF_8);
            JsonElement elem = JsonParser.parseString(content);
            if (elem != null && elem.isJsonObject()) {
                JsonObject obj = elem.getAsJsonObject();
                if (obj.has("usePhotoBackground")) {
                    usePhotoBackground = obj.get("usePhotoBackground").getAsBoolean();
                }
            }
        } catch (Throwable ignored) {
        }
    }

    private static synchronized void saveSettingsToDisk() {
        Path file = getSettingsFile();
        try {
            if (file.getParent() != null) Files.createDirectories(file.getParent());
            String json = "{\n  \"usePhotoBackground\": " + usePhotoBackground + "\n}\n";
            Files.writeString(file, json, StandardCharsets.UTF_8);
        } catch (IOException ignored) {
        }
    }

    private static void openBackgroundFolder() {
        try {
            Path dir = getBackgroundFolder();
            Files.createDirectories(dir);
            try {
                Object os = Util.getOperatingSystem();
                try {
                    Method m = os.getClass().getMethod("open", Path.class);
                    m.invoke(os, dir);
                    return;
                } catch (NoSuchMethodException ignored) {
                }
                try {
                    Method m = os.getClass().getMethod("open", File.class);
                    m.invoke(os, dir.toFile());
                    return;
                } catch (NoSuchMethodException ignored) {
                }
            } catch (Throwable ignored) {
            }

            String osName = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
            if (osName.contains("win")) {
                new ProcessBuilder("explorer.exe", dir.toAbsolutePath().toString()).start();
            } else if (osName.contains("mac")) {
                new ProcessBuilder("open", dir.toAbsolutePath().toString()).start();
            } else {
                new ProcessBuilder("xdg-open", dir.toAbsolutePath().toString()).start();
            }
        } catch (Throwable ignored) {
        }
    }

    // --- カスタム背景画像読み込み・描画（専用フォルダ優先・リネーム不要・自動更新） ---

    private static boolean isSupportedImageFile(Path p) {
        if (!Files.isRegularFile(p)) return false;
        String fn = p.getFileName().toString().toLowerCase(Locale.ROOT);
        return fn.endsWith(".png") || fn.endsWith(".jpg") || fn.endsWith(".jpeg");
    }

    private static long safeLastModified(Path p) {
        try {
            return Files.getLastModifiedTime(p).toMillis();
        } catch (Throwable ignored) {
            return 0L;
        }
    }

    private static Path findConfigBackgroundFile() {
        // 1. 専用フォルダ config/carpetgui-bg/ 内の画像（更新日時が一番新しいものを採用）
        Path bgDir = getBackgroundFolder();
        if (Files.isDirectory(bgDir)) {
            try (var stream = Files.list(bgDir)) {
                Path latest = stream
                        .filter(CarpetGuiScreen::isSupportedImageFile)
                        .max(Comparator.comparingLong(CarpetGuiScreen::safeLastModified))
                        .orElse(null);
                if (latest != null) return latest;
            } catch (Throwable ignored) {
            }
        }

        // 2. 従来の config/carpetgui-bg.* へのフォールバック
        Path cfgDir = FabricLoader.getInstance().getConfigDir();
        if (!Files.isDirectory(cfgDir)) return null;

        String[] exactNames = {
                "carpetgui-bg.png",
                "carpetgui-bg.jpg",
                "carpetgui-bg.jpeg",
                "carpetgui-bg.png.jpg",
                "carpetgui-bg.png.jpeg",
                "carpetgui-bg.jpg.png"
        };
        for (String name : exactNames) {
            Path p = cfgDir.resolve(name);
            if (Files.isRegularFile(p)) return p;
        }

        try (var stream = Files.list(cfgDir)) {
            return stream
                    .filter(CarpetGuiScreen::isSupportedImageFile)
                    .filter(p -> p.getFileName().toString().toLowerCase(Locale.ROOT).startsWith("carpetgui-bg"))
                    .max(Comparator.comparingLong(CarpetGuiScreen::safeLastModified))
                    .orElse(null);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static synchronized void reloadCustomBackgroundIfNeeded() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc == null || mc.getTextureManager() == null) return;

        Path configFile = findConfigBackgroundFile();
        if (configFile != null) {
            try {
                String key = "file:" + configFile.toAbsolutePath();
                long lastMod = Files.getLastModifiedTime(configFile).toMillis();
                if (customBgAvailable && key.equals(customBgSourceKey) && lastMod == customBgLastModified) {
                    return;
                }
                BufferedImage src = ImageIO.read(configFile.toFile());
                if (registerCustomBackgroundImage(mc, src, key, lastMod)) {
                    return;
                }
            } catch (Throwable ignored) {
            }
        }

        String[] bundledPaths = {
                "/assets/carpetgui/textures/gui/bg.jpg",
                "/assets/carpetgui/textures/gui/bg.png",
                "/assets/carpetgui/textures/gui/bg.jpeg"
        };
        for (String resPath : bundledPaths) {
            String key = "res:" + resPath;
            if (customBgAvailable && key.equals(customBgSourceKey)) {
                return;
            }
            try (InputStream is = CarpetGuiScreen.class.getResourceAsStream(resPath)) {
                if (is == null) continue;
                BufferedImage src = ImageIO.read(is);
                if (registerCustomBackgroundImage(mc, src, key, 0L)) {
                    return;
                }
            } catch (Throwable ignored) {
            }
        }

        customBgAvailable = false;
        customBgSourceKey = null;
        customBgLastModified = -1L;
    }

    private static boolean registerCustomBackgroundImage(MinecraftClient mc, BufferedImage src, String key, long lastMod) {
        if (src == null || src.getWidth() <= 0 || src.getHeight() <= 0) return false;

        int sw = src.getWidth();
        int sh = src.getHeight();
        int dw = sw;
        int dh = sh;
        if (sw > CUSTOM_BG_MAX_DIM || sh > CUSTOM_BG_MAX_DIM) {
            double scale = Math.min((double) CUSTOM_BG_MAX_DIM / sw, (double) CUSTOM_BG_MAX_DIM / sh);
            dw = Math.max(1, (int) Math.round(sw * scale));
            dh = Math.max(1, (int) Math.round(sh * scale));
        }

        BufferedImage argb = new BufferedImage(dw, dh, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = argb.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.drawImage(src, 0, 0, dw, dh, null);
        g.dispose();

        NativeImage img = new NativeImage(dw, dh, true);
        for (int y = 0; y < dh; y++) {
            for (int x = 0; x < dw; x++) {
                img.setColorArgb(x, y, argb.getRGB(x, y));
            }
        }

        NativeImageBackedTexture tex = new NativeImageBackedTexture(img);
        tex.setFilter(true, false);
        mc.getTextureManager().registerTexture(TEX_CUSTOM_BG, tex);

        customBgW = dw;
        customBgH = dh;
        customBgSourceKey = key;
        customBgLastModified = lastMod;
        customBgAvailable = true;
        return true;
    }

    private boolean isPhotoBackgroundActive() {
        return usePhotoBackground && customBgAvailable;
    }

    private void renderCustomBackground(DrawContext context, float alpha) {
        if (!customBgAvailable || customBgW <= 0 || customBgH <= 0 || alpha <= 0.005f) return;

        double screenAspect = (double) this.width / Math.max(1, this.height);
        double imgAspect = (double) customBgW / Math.max(1, customBgH);
        int regW;
        int regH;
        float u;
        float v;

        if (imgAspect > screenAspect) {
            regH = customBgH;
            regW = Math.max(1, Math.min(customBgW, (int) Math.round(customBgH * screenAspect)));
            u = (customBgW - regW) * 0.5f;
            v = 0.0f;
        } else {
            regW = customBgW;
            regH = Math.max(1, Math.min(customBgH, (int) Math.round(customBgW / screenAspect)));
            u = 0.0f;
            v = (customBgH - regH) * 0.42f;
        }

        int a = Math.max(0, Math.min(255, Math.round(255.0f * alpha)));
        int tint = (a << 24) | 0x00FFFFFF;
        context.drawTexture(RenderLayer::getGuiTextured, TEX_CUSTOM_BG,
                0, 0, u, v, this.width, this.height, regW, regH, customBgW, customBgH, tint);
    }

    // --- テキスト描画ヘルパー（1:1実解像度サンセリフ＋自動フォールバック） ---

    private static String stripFormattingCodes(String text) {
        if (text == null || text.indexOf('§') < 0) return text;
        return text.replaceAll("§.", "");
    }

    private int textWidth(String text, boolean title) {
        if (text == null || text.isEmpty()) return 0;
        if (SmoothFont.ensureReady()) {
            return (int) Math.ceil(SmoothFont.getWidth(text, title));
        }
        return this.textRenderer.getWidth(text);
    }

    private int textWidth(String text) {
        return textWidth(text, false);
    }

    private void drawSmoothText(DrawContext context, String text, float x, float y, int color, boolean title) {
        if (text == null || text.isEmpty()) return;
        if (SmoothFont.ensureReady()) {
            SmoothFont.draw(context, text, x, y, color, title, true);
        } else {
            context.drawText(this.textRenderer, text, Math.round(x), Math.round(y), color, false);
        }
    }

    private void drawSmoothText(DrawContext context, String text, float x, float y, int color) {
        drawSmoothText(context, text, x, y, color, false);
    }

    private void drawSmoothCenteredText(DrawContext context, String text, float centerX, float y, int color, boolean title, boolean snapPixel) {
        if (text == null || text.isEmpty()) return;
        if (SmoothFont.ensureReady()) {
            float w = SmoothFont.getWidth(text, title);
            SmoothFont.draw(context, text, centerX - w * 0.5f, y, color, title, snapPixel);
        } else {
            int w = this.textRenderer.getWidth(text);
            context.drawText(this.textRenderer, text, Math.round(centerX - w * 0.5f), Math.round(y), color, false);
        }
    }

    private void drawSmoothCenteredText(DrawContext context, String text, float centerX, float y, int color) {
        drawSmoothCenteredText(context, text, centerX, y, color, false, true);
    }

    private String trimSmoothText(String text, int maxWidth, boolean ellipsis) {
        if (text == null || text.isEmpty() || maxWidth <= 0) return "";
        if (!SmoothFont.ensureReady()) {
            String clipped = this.textRenderer.trimToWidth(text, maxWidth);
            if (ellipsis && !clipped.equals(text) && clipped.length() > 2) {
                return clipped.substring(0, clipped.length() - 1) + "…";
            }
            return clipped;
        }
        if (SmoothFont.getWidth(text, false) <= maxWidth) return text;
        float ellW = ellipsis ? SmoothFont.getWidth("…", false) : 0.0f;
        float limit = Math.max(0.0f, maxWidth - ellW);
        float w = 0.0f;
        int end = 0;
        for (int i = 0; i < text.length(); i++) {
            float cw = SmoothFont.getWidth(String.valueOf(text.charAt(i)), false);
            if (w + cw > limit) break;
            w += cw;
            end = i + 1;
        }
        return ellipsis ? (text.substring(0, end) + "…") : text.substring(0, end);
    }

    private List<String> wrapSmoothLines(String text, int maxWidth, boolean title) {
        List<String> out = new ArrayList<>();
        if (text == null || text.isEmpty()) return out;
        if (!SmoothFont.ensureReady()) {
            for (String para : text.split("\r?\n")) {
                if (para.isEmpty()) {
                    out.add("");
                } else {
                    String rem = para;
                    while (!rem.isEmpty()) {
                        String part = this.textRenderer.trimToWidth(rem, Math.max(16, maxWidth));
                        if (part.isEmpty()) part = rem.substring(0, 1);
                        out.add(part);
                        rem = rem.substring(part.length());
                    }
                }
            }
            return out;
        }

        float limit = Math.max(16.0f, (float) maxWidth);
        for (String para : text.split("\r?\n")) {
            if (para.isEmpty()) {
                out.add("");
                continue;
            }
            int start = 0;
            int len = para.length();
            while (start < len) {
                float w = 0.0f;
                int i = start;
                int lastSpace = -1;
                while (i < len) {
                    char c = para.charAt(i);
                    float cw = SmoothFont.getWidth(String.valueOf(c), title);
                    if (w + cw > limit && i > start) break;
                    w += cw;
                    if (c == ' ') lastSpace = i;
                    i++;
                }
                if (i < len && lastSpace > start && para.charAt(i) < 128 && para.charAt(i - 1) < 128) {
                    out.add(para.substring(start, lastSpace));
                    start = lastSpace + 1;
                } else {
                    out.add(para.substring(start, i));
                    start = i;
                }
            }
        }
        return out;
    }

    private TextFieldWidget createSmoothField(int x, int y, int w, int h, String label) {
        return new TextFieldWidget(this.textRenderer, x, y, w, h, Text.literal(label)) {
            @Override
            public void renderWidget(DrawContext ctx, int mx, int my, float d) {
                if (!this.visible) return;
                if (!SmoothFont.ensureReady()) {
                    super.renderWidget(ctx, mx, my, d);
                    return;
                }
                String txt = this.getText();
                SmoothFont.ensureChars(txt, false);
                SmoothFont.uploadAllDirty();

                int fx = this.getX();
                int fy = this.getY();
                int fw = this.getWidth();
                int fh = this.getHeight();

                int cur = Math.max(0, Math.min(txt.length(), this.getCursor()));
                float curX = SmoothFont.getWidth(txt.substring(0, cur), false);
                float scrollX = Math.max(0.0f, curX - (fw - 4));
                float textY = fy + Math.max(0.0f, (fh - 8.0f) * 0.5f);

                ctx.enableScissor(fx - 1, fy - 2, fx + fw + 1, fy + fh + 2);
                if (!txt.isEmpty()) {
                    SmoothFont.draw(ctx, txt, fx - scrollX, textY, TXT_MAIN, false, true);
                }
                if (this.isFocused() && ((System.currentTimeMillis() / 500L) % 2L == 0L)) {
                    int cx = Math.round(fx + curX - scrollX);
                    ctx.fill(cx, fy + 1, cx + 1, fy + Math.min(fh, 8), ACCENT_SKY);
                }
                ctx.disableScissor();
            }
        };
    }

    private static class OptionRect {
        final String option;
        final int x, y, w, h;

        OptionRect(String option, int x, int y, int w, int h) {
            this.option = option;
            this.x = x;
            this.y = y;
            this.w = w;
            this.h = h;
        }
    }

    private static class TabRect {
        final String name;
        final int x, w;

        TabRect(String name, int x, int w) {
            this.name = name;
            this.x = x;
            this.w = w;
        }
    }

    private static class UiMaskRect {
        final int x, y, w, h, radius;

        UiMaskRect(int x, int y, int w, int h, int radius) {
            this.x = x;
            this.y = y;
            this.w = w;
            this.h = h;
            this.radius = radius;
        }
    }

    private static class DissolveShard {
        float x, y;
        float vx, vy;
        float life, maxLife;
        int size;
        int rgb;

        DissolveShard(float x, float y, float vx, float vy, float maxLife, int size, int rgb) {
            this.x = x;
            this.y = y;
            this.vx = vx;
            this.vy = vy;
            this.life = 0.0f;
            this.maxLife = maxLife;
            this.size = size;
            this.rgb = rgb;
        }
    }

    public CarpetGuiScreen() {
        super(Text.literal("Carpet Mod GUI"));
        ensureChatFilterRegistered();
        ensureSettingsLoaded();
        ensureFavoritesLoaded();
        ensurePresetsLoaded();
        ensureModLangsLoaded();
    }

    private static synchronized void ensureChatFilterRegistered() {
        if (chatFilterRegistered) return;
        chatFilterRegistered = true;
        ClientReceiveMessageEvents.ALLOW_GAME.register((message, overlay) -> {
            if (!overlay && System.currentTimeMillis() < suppressGameMsgUntilMs) {
                return false;
            }
            return true;
        });
    }

    private static void beginChatSuppression(long durationMs) {
        ensureChatFilterRegistered();
        suppressGameMsgUntilMs = Math.max(suppressGameMsgUntilMs, System.currentTimeMillis() + durationMs);
    }

    private static synchronized void ensureModLangsLoaded() {
        if (modLangsLoaded) return;
        modLangsLoaded = true;
        try {
            for (ModContainer mod : FabricLoader.getInstance().getAllMods()) {
                String modId = mod.getMetadata().getId().toLowerCase(Locale.ROOT);
                if (modId.equals("minecraft") || modId.equals("java") || modId.equals("fabricloader")
                        || modId.equals("mixinextras") || (modId.startsWith("fabric-") && !modId.contains("carpet"))) {
                    continue;
                }
                for (Path root : mod.getRootPaths()) {
                    Path assetsDir = root.resolve("assets");
                    if (!Files.isDirectory(assetsDir)) continue;
                    try (var walk = Files.walk(assetsDir, 6)) {
                        walk.filter(Files::isRegularFile).forEach(p -> {
                            String rel = assetsDir.relativize(p).toString().replace('\\', '/').toLowerCase(Locale.ROOT);
                            if (!rel.contains("/lang/")) return;
                            boolean isJa = rel.endsWith("/ja_jp.json") || rel.endsWith("/ja_jp.yml");
                            boolean isEn = rel.endsWith("/en_us.json") || rel.endsWith("/en_us.yml");
                            boolean isZh = rel.endsWith("/zh_cn.json") || rel.endsWith("/zh_cn.yml");
                            if (!isJa && !isEn && !isZh) return;

                            try {
                                String content = Files.readString(p, StandardCharsets.UTF_8);
                                if (!content.toLowerCase(Locale.ROOT).contains("rule")) return;
                                Map<String, String> flat = new LinkedHashMap<>();
                                if (rel.endsWith(".json")) {
                                    JsonElement elem = JsonParser.parseString(content);
                                    collectJsonStrings("", elem, flat);
                                } else {
                                    collectYmlStrings(content, flat);
                                }
                                if (isJa) indexLangEntries(flat, MOD_DESC_JA, MOD_EXTRA_JA);
                                else if (isEn) indexLangEntries(flat, MOD_DESC_EN, MOD_EXTRA_EN);
                                else indexLangEntries(flat, MOD_DESC_ZH, MOD_EXTRA_ZH);
                            } catch (Throwable ignored) {
                            }
                        });
                    } catch (Throwable ignored) {
                    }
                }
            }
        } catch (Throwable ignored) {
        }
    }

    private static void collectJsonStrings(String prefix, JsonElement elem, Map<String, String> out) {
        if (elem == null || elem.isJsonNull()) return;
        if (elem.isJsonObject()) {
            JsonObject obj = elem.getAsJsonObject();
            for (Map.Entry<String, JsonElement> e : obj.entrySet()) {
                String key = prefix.isEmpty() ? e.getKey() : (prefix + "." + e.getKey());
                collectJsonStrings(key, e.getValue(), out);
            }
        } else if (elem.isJsonArray()) {
            int idx = 0;
            for (JsonElement item : elem.getAsJsonArray()) {
                collectJsonStrings(prefix + "." + idx, item, out);
                idx++;
            }
        } else if (elem.isJsonPrimitive() && elem.getAsJsonPrimitive().isString()) {
            out.put(prefix, elem.getAsString());
        }
    }

    private static void collectYmlStrings(String content, Map<String, String> out) {
        Deque<Integer> indentStack = new ArrayDeque<>();
        Deque<String> keyStack = new ArrayDeque<>();
        int listIdx = 0;
        for (String rawLine : content.split("\r?\n")) {
            String trimmed = rawLine.trim();
            if (trimmed.isEmpty() || trimmed.startsWith("#")) continue;
            int indent = 0;
            while (indent < rawLine.length() && rawLine.charAt(indent) == ' ') indent++;

            if (trimmed.startsWith("- ") && !keyStack.isEmpty()) {
                while (!indentStack.isEmpty() && indentStack.peek() > indent) {
                    indentStack.pop();
                    keyStack.pop();
                }
                String itemVal = stripQuotes(trimmed.substring(2).trim());
                if (!itemVal.isEmpty()) {
                    String prefix = joinStack(keyStack);
                    out.put(prefix + "." + (listIdx++), itemVal.replace("\\n", "\n"));
                }
                continue;
            }

            int colon = trimmed.indexOf(':');
            if (colon <= 0) continue;
            String key = stripQuotes(trimmed.substring(0, colon).trim());
            String val = trimmed.substring(colon + 1).trim();

            while (!indentStack.isEmpty() && indentStack.peek() >= indent) {
                indentStack.pop();
                keyStack.pop();
            }
            listIdx = 0;
            if (val.isEmpty()) {
                indentStack.push(indent);
                keyStack.push(key);
            } else {
                String prefix = joinStack(keyStack);
                String fullKey = prefix.isEmpty() ? key : (prefix + "." + key);
                out.put(fullKey, stripQuotes(val).replace("\\n", "\n"));
            }
        }
    }

    private static String stripQuotes(String s) {
        if (s.length() >= 2 && ((s.startsWith("\"") && s.endsWith("\"")) || (s.startsWith("'") && s.endsWith("'")))) {
            return s.substring(1, s.length() - 1);
        }
        return s;
    }

    private static String joinStack(Deque<String> stack) {
        StringBuilder sb = new StringBuilder();
        Iterator<String> it = stack.descendingIterator();
        while (it.hasNext()) {
            if (sb.length() > 0) sb.append('.');
            sb.append(it.next());
        }
        return sb.toString();
    }

    private static void indexLangEntries(Map<String, String> flat,
                                         Map<String, String> targetDesc,
                                         Map<String, List<String>> targetExtra) {
        for (Map.Entry<String, String> e : flat.entrySet()) {
            String val = e.getValue();
            if (val == null || val.isBlank()) continue;
            String rawKey = e.getKey();
            String lower = rawKey.toLowerCase(Locale.ROOT);
            String rest;
            if (lower.startsWith("rule.")) {
                rest = rawKey.substring(5);
            } else {
                int idx = lower.lastIndexOf(".rule.");
                if (idx < 0) continue;
                rest = rawKey.substring(idx + 6);
            }
            int dot = rest.indexOf('.');
            if (dot <= 0) continue;
            String rName = rest.substring(0, dot).toLowerCase(Locale.ROOT);
            String field = rest.substring(dot + 1).toLowerCase(Locale.ROOT);

            if (field.equals("desc") || field.equals("description")) {
                targetDesc.putIfAbsent(rName, val.trim());
            } else if (field.equals("extra") || field.startsWith("extra.")) {
                List<String> list = targetExtra.computeIfAbsent(rName, k -> new ArrayList<>());
                String clean = val.trim();
                if (!list.contains(clean)) list.add(clean);
            }
        }
    }

    private String getRuntimeCarpetDesc(CarpetRule<?> rule) {
        try {
            Method m = RuleHelper.class.getMethod("translatedDescription", CarpetRule.class);
            Object res = m.invoke(null, rule);
            if (res instanceof String s && !s.isBlank() && !s.equals(rule.name()) && !s.startsWith("carpet.rule.")) {
                return s.trim();
            }
        } catch (Throwable ignored) {
        }
        try {
            Class<?> trClass = Class.forName("carpet.utils.Translations");
            Method trOrNull = trClass.getMethod("trOrNull", String.class);
            Object res = trOrNull.invoke(null, "carpet.rule." + rule.name() + ".desc");
            if (res instanceof String s && !s.isBlank()) {
                return s.trim();
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    private List<String> getRuntimeCarpetExtras(CarpetRule<?> rule) {
        List<String> extras = new ArrayList<>();
        try {
            Method m = rule.getClass().getMethod("extraInfo");
            Object res = m.invoke(rule);
            if (res instanceof Collection<?> col) {
                for (Object item : col) {
                    String s = (item instanceof Text t) ? t.getString() : String.valueOf(item);
                    if (s != null && !s.isBlank()) extras.add(s.trim());
                }
            }
        } catch (Throwable ignored) {
        }
        if (extras.isEmpty()) {
            try {
                Class<?> trClass = Class.forName("carpet.utils.Translations");
                Method trOrNull = trClass.getMethod("trOrNull", String.class);
                for (int i = 0; i < 10; i++) {
                    Object res = trOrNull.invoke(null, "carpet.rule." + rule.name() + ".extra." + i);
                    if (res instanceof String s && !s.isBlank()) extras.add(s.trim());
                    else break;
                }
            } catch (Throwable ignored) {
            }
        }
        return extras;
    }

    private static void ensureUiTextures() {
        if (uiTexturesReady) return;
        uiTexturesReady = true;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc == null || mc.getTextureManager() == null) return;

        registerSmoothTexture(mc, TEX_TRACK_OFF, buildPillImage(TOGGLE_TEX_W, TOGGLE_TEX_H, 0x98D2D8E0));
        registerSmoothTexture(mc, TEX_TRACK_ON, buildPillImage(TOGGLE_TEX_W, TOGGLE_TEX_H, 0xE034C759));
        registerSmoothTexture(mc, TEX_KNOB, buildKnobImage(KNOB_TEX_SIZE));
        registerSmoothTexture(mc, TEX_GLASS_FILL, buildGlassFillImage(ROUND_TEX_SIZE, ROUND_TEX_CORNER));
        registerSmoothTexture(mc, TEX_GLASS_BORDER, buildGlassBorderImage(ROUND_TEX_SIZE, ROUND_TEX_CORNER));
        registerSmoothTexture(mc, TEX_STAR_OFF, buildStarImage(STAR_TEX_SIZE, false));
        registerSmoothTexture(mc, TEX_STAR_ON, buildStarImage(STAR_TEX_SIZE, true));
        registerSmoothTexture(mc, TEX_RESET, buildResetIconImage(RESET_TEX_SIZE));
        registerSmoothTexture(mc, TEX_SEARCH, buildSearchIconImage(ICON_TEX_SIZE));
        registerSmoothTexture(mc, TEX_CLEAR, buildClearIconImage(ICON_TEX_SIZE));
        registerSmoothTexture(mc, TEX_ARROW_DOWN, buildChevronIconImage(ICON_TEX_SIZE, false));
        registerSmoothTexture(mc, TEX_ARROW_UP, buildChevronIconImage(ICON_TEX_SIZE, true));
    }

    private static void registerSmoothTexture(MinecraftClient mc, Identifier id, NativeImage img) {
        NativeImageBackedTexture tex = new NativeImageBackedTexture(img);
        tex.setFilter(true, false);
        mc.getTextureManager().registerTexture(id, tex);
    }

    private static NativeImage buildGlassFillImage(int size, int cornerR) {
        NativeImage img = new NativeImage(size, size, true);
        double half = (size - 1.0) / 2.0;
        double r = cornerR - 2.5;
        double bx = half - r - 1.5;
        double by = half - r - 1.5;
        double aa = 2.4;

        for (int y = 0; y < size; y++) {
            double ny = y / (double) (size - 1);
            double topGloss = Math.exp(-ny * 5.0) * 0.28;
            double grad = 0.92 - ny * 0.30 + topGloss;
            int lum = (int) Math.round(clamp01(grad) * 255.0);
            for (int x = 0; x < size; x++) {
                double dx = Math.max(0.0, Math.abs(x - half) - bx);
                double dy = Math.max(0.0, Math.abs(y - half) - by);
                double dist = Math.sqrt(dx * dx + dy * dy) - r;
                double cov = clamp01(0.5 - dist / aa);
                int a = (int) Math.round(255.0 * cov);
                img.setColorArgb(x, y, (a << 24) | (lum << 16) | (lum << 8) | lum);
            }
        }
        return img;
    }

    private static NativeImage buildGlassBorderImage(int size, int cornerR) {
        NativeImage img = new NativeImage(size, size, true);
        double half = (size - 1.0) / 2.0;
        double r = cornerR - 2.5;
        double bx = half - r - 1.5;
        double by = half - r - 1.5;
        double strokeW = 5.4;
        double aa = 2.4;

        for (int y = 0; y < size; y++) {
            double ny = y / (double) (size - 1);
            double rimStrength = 1.0 - ny * 0.45 + Math.exp(-ny * 7.0) * 0.15;
            for (int x = 0; x < size; x++) {
                double dx = Math.max(0.0, Math.abs(x - half) - bx);
                double dy = Math.max(0.0, Math.abs(y - half) - by);
                double dist = Math.sqrt(dx * dx + dy * dy) - r;
                double outerCov = clamp01(0.5 - dist / aa);
                double innerCov = clamp01(0.5 - (dist + strokeW) / aa);
                double cov = clamp01(outerCov - innerCov);
                int a = (int) Math.round(255.0 * cov * clamp01(rimStrength));
                img.setColorArgb(x, y, (a << 24) | 0x00FFFFFF);
            }
        }
        return img;
    }

    private static NativeImage buildPillImage(int w, int h, int argb) {
        NativeImage img = new NativeImage(w, h, true);
        int baseA = (argb >>> 24) & 0xFF;
        int rgb = argb & 0x00FFFFFF;
        double radius = (h - 2.0) / 2.0;
        double cy = (h - 1.0) / 2.0;
        double leftCx = radius + 1.0;
        double rightCx = w - 1.0 - radius - 1.0;

        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                double dx = 0.0;
                if (x < leftCx) dx = leftCx - x;
                else if (x > rightCx) dx = x - rightCx;
                double dy = y - cy;
                double dist = Math.sqrt(dx * dx + dy * dy) - radius;
                double cov = clamp01(0.5 - dist / 1.5);
                int a = (int) Math.round(baseA * cov);
                img.setColorArgb(x, y, (a << 24) | rgb);
            }
        }
        return img;
    }

    private static NativeImage buildKnobImage(int size) {
        NativeImage img = new NativeImage(size, size, true);
        double cx = (size - 1.0) / 2.0;
        double cy = (size - 1.0) / 2.0;
        double knobR = size * 0.38;
        double shadowCy = cy + size * 0.03;

        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                double dx = x - cx;
                double dy = y - cy;
                double dist = Math.sqrt(dx * dx + dy * dy) - knobR;
                double knobCov = clamp01(0.5 - dist / 1.5);

                double sdy = y - shadowCy;
                double sDist = Math.sqrt(dx * dx + sdy * sdy) - (knobR + 1.5);
                double shadowAlpha = clamp01(0.5 - sDist / 4.5) * 0.28;

                double outA = knobCov + shadowAlpha * (1.0 - knobCov);
                if (outA <= 0.001) {
                    img.setColorArgb(x, y, 0);
                    continue;
                }
                double shade = (knobCov * 0.98) / outA;
                int c = Math.max(0, Math.min(255, (int) Math.round(shade * 255.0)));
                int a = Math.max(0, Math.min(255, (int) Math.round(outA * 255.0)));
                img.setColorArgb(x, y, (a << 24) | (c << 16) | (c << 8) | c);
            }
        }
        return img;
    }

    private static NativeImage buildStarImage(int size, boolean filled) {
        NativeImage img = new NativeImage(size, size, true);
        double outerR = size * 0.44;
        double innerR = outerR * 0.39;
        double cx = (size - 1.0) / 2.0;
        double cy = (size - 1.0) / 2.0 + outerR * 0.095;

        double[] vx = new double[10];
        double[] vy = new double[10];
        for (int i = 0; i < 10; i++) {
            double angle = -Math.PI / 2.0 + i * (Math.PI / 5.0);
            double r = (i % 2 == 0) ? outerR : innerR;
            vx[i] = cx + r * Math.cos(angle);
            vy[i] = cy + r * Math.sin(angle);
        }

        double roundR = size * 0.022;
        double strokeW = size * 0.088;
        double aa = 1.6;

        for (int y = 0; y < size; y++) {
            double ny = y / (double) (size - 1);
            double gloss = filled ? (1.0 - ny * 0.14) : 1.0;
            int lum = (int) Math.round(clamp01(gloss) * 255.0);
            for (int x = 0; x < size; x++) {
                double minDist = Double.MAX_VALUE;
                boolean inside = false;
                for (int i = 0, j = 9; i < 10; j = i++) {
                    double d = distToSegment(x, y, vx[j], vy[j], vx[i], vy[i]);
                    if (d < minDist) minDist = d;
                    if (((vy[i] > y) != (vy[j] > y))
                            && (x < (vx[j] - vx[i]) * (y - vy[i]) / (vy[j] - vy[i]) + vx[i])) {
                        inside = !inside;
                    }
                }
                double sd = (inside ? -minDist : minDist) - roundR;
                double cov;
                if (filled) {
                    cov = clamp01(0.5 - sd / aa);
                } else {
                    double outerCov = clamp01(0.5 - sd / aa);
                    double innerCov = clamp01(0.5 - (sd + strokeW) / aa);
                    cov = clamp01(outerCov - innerCov);
                }
                int a = (int) Math.round(255.0 * cov);
                img.setColorArgb(x, y, (a << 24) | (lum << 16) | (lum << 8) | lum);
            }
        }
        return img;
    }

    private static NativeImage buildResetIconImage(int size) {
        NativeImage img = new NativeImage(size, size, true);
        double cx = (size - 1.0) / 2.0;
        double cy = (size - 1.0) / 2.0;
        double r = size * 0.305;
        double strokeW = size * 0.095;
        double startA = 0.16 * Math.PI;
        double endA = 1.74 * Math.PI;

        double sx = cx + r * Math.cos(startA);
        double sy = cy + r * Math.sin(startA);
        double ex = cx + r * Math.cos(endA);
        double ey = cy + r * Math.sin(endA);

        double tx = -Math.sin(endA);
        double ty = Math.cos(endA);
        double nx = Math.cos(endA);
        double ny = Math.sin(endA);

        double headLen = size * 0.215;
        double headHalfW = size * 0.145;
        double v0x = ex + tx * (headLen * 0.62);
        double v0y = ey + ty * (headLen * 0.62);
        double v1x = ex - tx * (headLen * 0.42) + nx * headHalfW;
        double v1y = ey - ty * (headLen * 0.42) + ny * headHalfW;
        double v2x = ex - tx * (headLen * 0.42) - nx * headHalfW;
        double v2y = ey - ty * (headLen * 0.42) - ny * headHalfW;

        double triRound = size * 0.016;
        double aa = 1.8;

        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                double dx = x - cx;
                double dy = y - cy;
                double distCenter = Math.hypot(dx, dy);
                double ang = Math.atan2(dy, dx);
                if (ang < 0.0) ang += 2.0 * Math.PI;

                double arcCenterDist;
                if (ang >= startA && ang <= endA) {
                    arcCenterDist = Math.abs(distCenter - r);
                } else {
                    arcCenterDist = Math.min(Math.hypot(x - sx, y - sy), Math.hypot(x - ex, y - ey));
                }
                double arcSd = arcCenterDist - strokeW * 0.5;

                double c0 = (v1x - v0x) * (y - v0y) - (v1y - v0y) * (x - v0x);
                double c1 = (v2x - v1x) * (y - v1y) - (v2y - v1y) * (x - v1x);
                double c2 = (v0x - v2x) * (y - v2y) - (v0y - v2y) * (x - v2x);
                boolean insideTri = (c0 >= 0.0 && c1 >= 0.0 && c2 >= 0.0) || (c0 <= 0.0 && c1 <= 0.0 && c2 <= 0.0);

                double dTri = Math.min(
                        distToSegment(x, y, v0x, v0y, v1x, v1y),
                        Math.min(
                                distToSegment(x, y, v1x, v1y, v2x, v2y),
                                distToSegment(x, y, v2x, v2y, v0x, v0y)
                        )
                );
                double triSd = (insideTri ? -dTri : dTri) - triRound;

                double sd = Math.min(arcSd, triSd);
                double cov = clamp01(0.5 - sd / aa);
                int a = (int) Math.round(255.0 * cov);
                img.setColorArgb(x, y, (a << 24) | 0x00FFFFFF);
            }
        }
        return img;
    }

    private static NativeImage buildSearchIconImage(int size) {
        NativeImage img = new NativeImage(size, size, true);
        double cx = size * 0.415;
        double cy = size * 0.415;
        double r = size * 0.255;
        double ringStroke = size * 0.088;
        double handleStroke = size * 0.102;
        double invSqrt2 = 0.70710678;

        double hx0 = cx + r * invSqrt2;
        double hy0 = cy + r * invSqrt2;
        double hx1 = size * 0.84;
        double hy1 = size * 0.84;
        double aa = 1.8;

        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                double ringSd = Math.abs(Math.hypot(x - cx, y - cy) - r) - ringStroke * 0.5;
                double handleSd = distToSegment(x, y, hx0, hy0, hx1, hy1) - handleStroke * 0.5;
                double sd = Math.min(ringSd, handleSd);
                double cov = clamp01(0.5 - sd / aa);
                int a = (int) Math.round(255.0 * cov);
                img.setColorArgb(x, y, (a << 24) | 0x00FFFFFF);
            }
        }
        return img;
    }

    private static NativeImage buildClearIconImage(int size) {
        NativeImage img = new NativeImage(size, size, true);
        double p0 = size * 0.24;
        double p1 = size * 0.76;
        double stroke = size * 0.105;
        double aa = 1.8;

        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                double d1 = distToSegment(x, y, p0, p0, p1, p1);
                double d2 = distToSegment(x, y, p1, p0, p0, p1);
                double sd = Math.min(d1, d2) - stroke * 0.5;
                double cov = clamp01(0.5 - sd / aa);
                int a = (int) Math.round(255.0 * cov);
                img.setColorArgb(x, y, (a << 24) | 0x00FFFFFF);
            }
        }
        return img;
    }

    private static NativeImage buildChevronIconImage(int size, boolean up) {
        NativeImage img = new NativeImage(size, size, true);
        double lx = size * 0.20;
        double rx = size * 0.80;
        double mx = size * 0.50;
        double yEdge = up ? (size * 0.64) : (size * 0.36);
        double yTip = up ? (size * 0.34) : (size * 0.66);
        double stroke = size * 0.12;
        double aa = 2.0;

        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                double d1 = distToSegment(x, y, lx, yEdge, mx, yTip);
                double d2 = distToSegment(x, y, mx, yTip, rx, yEdge);
                double sd = Math.min(d1, d2) - stroke * 0.5;
                double cov = clamp01(0.5 - sd / aa);
                int a = (int) Math.round(255.0 * cov);
                img.setColorArgb(x, y, (a << 24) | 0x00FFFFFF);
            }
        }
        return img;
    }

    private static double distToSegment(double px, double py, double ax, double ay, double bx, double by) {
        double abx = bx - ax;
        double aby = by - ay;
        double lenSq = abx * abx + aby * aby;
        double t = lenSq > 1e-9 ? clamp01(((px - ax) * abx + (py - ay) * aby) / lenSq) : 0.0;
        double dx = px - (ax + t * abx);
        double dy = py - (ay + t * aby);
        return Math.sqrt(dx * dx + dy * dy);
    }

    private static double clamp01(double v) {
        return v < 0.0 ? 0.0 : (v > 1.0 ? 1.0 : v);
    }

    private float stepKnob(String key, float target) {
        float cur = knobAnim.getOrDefault(key, target);
        float k = 1.0f - (float) Math.exp(-18.0f * dt);
        float next = cur + (target - cur) * k;
        if (Math.abs(target - next) < 0.01f) next = target;
        knobAnim.put(key, next);
        return next;
    }

    // --- 崩壊ディゾルブ演出ロジック（ネイティブ等倍・文字ボヤケなし） ---

    @Override
    public void close() {
        if (this.closing) {
            super.close();
            return;
        }
        if (this.client == null || this.width <= 0 || this.height <= 0) {
            super.close();
            return;
        }
        playSfx(UiSfx.CLOSE);
        clearTextFieldFocus();
        this.draggingScrollbar = false;
        this.draggingSlider = false;
        this.closing = true;
        this.capturePending = true;
        this.closeProgress = 0.0f;
        this.dissolveShards.clear();
    }

    @Override
    public void resize(MinecraftClient client, int width, int height) {
        if (this.closing) {
            super.close();
            return;
        }
        super.resize(client, width, height);
    }

    @Override
    public void removed() {
        this.dissolveImage = null;
        this.dissolveTexture = null;
        this.capturedRgb = null;
        this.dissolveMask = null;
        this.dissolveField = null;
        this.tileMinField = null;
        this.tileMaxField = null;
        this.dissolveShards.clear();
        super.removed();
    }

    private void recordMaskRect(int x, int y, int w, int h, int radius) {
        if (this.capturePending && w > 0 && h > 0) {
            this.capturedUiRects.add(new UiMaskRect(x, y, w, h, radius));
        }
    }

    private static float hash2D(int ix, int iy, int seed) {
        int n = ix * 374761393 + iy * 668265263 + seed * 1442695041;
        n = (n ^ (n >>> 13)) * 1274126177;
        n ^= (n >>> 16);
        return (n & 0x00FFFFFF) / 16777216.0f;
    }

    private static float valueNoise(float x, float y, int seed) {
        int ix = (int) Math.floor(x);
        int iy = (int) Math.floor(y);
        float fx = x - ix;
        float fy = y - iy;
        float ux = fx * fx * (3.0f - 2.0f * fx);
        float uy = fy * fy * (3.0f - 2.0f * fy);

        float v00 = hash2D(ix, iy, seed);
        float v10 = hash2D(ix + 1, iy, seed);
        float v01 = hash2D(ix, iy + 1, seed);
        float v11 = hash2D(ix + 1, iy + 1, seed);

        float a = v00 + (v10 - v00) * ux;
        float b = v01 + (v11 - v01) * ux;
        return a + (b - a) * uy;
    }

    private void fillRoundedMask(byte[] mask, int tw, int th, UiMaskRect rect) {
        double sx = (double) tw / Math.max(1, this.width);
        double sy = (double) th / Math.max(1, this.height);

        double rx0 = rect.x * sx;
        double ry0 = rect.y * sy;
        double rx1 = (rect.x + rect.w) * sx;
        double ry1 = (rect.y + rect.h) * sy;

        int px0 = Math.max(0, (int) Math.floor(rx0));
        int py0 = Math.max(0, (int) Math.floor(ry0));
        int px1 = Math.min(tw - 1, (int) Math.ceil(rx1));
        int py1 = Math.min(th - 1, (int) Math.ceil(ry1));
        if (px0 > px1 || py0 > py1) return;

        double halfW = (rx1 - rx0) * 0.5;
        double halfH = (ry1 - ry0) * 0.5;
        double cx = (rx0 + rx1) * 0.5;
        double cy = (ry0 + ry1) * 0.5;
        double r = Math.min(rect.radius * Math.min(sx, sy), Math.min(halfW, halfH));
        double bx = Math.max(0.0, halfW - r);
        double by = Math.max(0.0, halfH - r);
        boolean fastInterior = r >= 1.0;

        for (int y = py0; y <= py1; y++) {
            double dy = Math.max(0.0, Math.abs((y + 0.5) - cy) - by);
            int row = y * tw;
            for (int x = px0; x <= px1; x++) {
                double dx = Math.max(0.0, Math.abs((x + 0.5) - cx) - bx);
                if (fastInterior && dx == 0.0 && dy == 0.0) {
                    mask[row + x] = (byte) 255;
                } else {
                    double dist = Math.sqrt(dx * dx + dy * dy) - r;
                    if (dist < 0.5) {
                        int a = (int) Math.round(255.0 * clamp01(0.5 - dist));
                        if (a > (mask[row + x] & 0xFF)) {
                            mask[row + x] = (byte) a;
                        }
                    }
                }
            }
        }
    }

    private void captureDissolveFrame() {
        try {
            if (this.client == null) {
                super.close();
                return;
            }
            int fbW = this.client.getWindow().getFramebufferWidth();
            int fbH = this.client.getWindow().getFramebufferHeight();
            if (fbW <= 0 || fbH <= 0) {
                super.close();
                return;
            }

            ByteBuffer buf = BufferUtils.createByteBuffer(fbW * fbH * 4);
            GL11.glPixelStorei(GL11.GL_PACK_ALIGNMENT, 1);
            GL11.glReadPixels(0, 0, fbW, fbH, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, buf);

            if (fbW <= DISSOLVE_MAX_DIM && fbH <= DISSOLVE_MAX_DIM) {
                this.dissolveW = fbW;
                this.dissolveH = fbH;
            } else {
                double scale = Math.min((double) DISSOLVE_MAX_DIM / fbW, (double) DISSOLVE_MAX_DIM / fbH);
                this.dissolveW = Math.max(64, (int) Math.round(fbW * scale));
                this.dissolveH = Math.max(36, (int) Math.round(fbH * scale));
            }
            boolean exactSize = (this.dissolveW == fbW && this.dissolveH == fbH);

            int w = this.dissolveW;
            int h = this.dissolveH;
            int total = w * h;

            this.capturedRgb = new int[total];
            this.dissolveMask = new byte[total];
            this.dissolveField = new short[total];

            for (UiMaskRect rect : this.capturedUiRects) {
                fillRoundedMask(this.dissolveMask, w, h, rect);
            }

            int seed1 = this.shardRng.nextInt(100000);
            int seed2 = seed1 + 7919;
            int seed3 = seed2 + 15485;
            int noiseW = Math.max(64, Math.min(480, w / 3));
            int noiseH = Math.max(36, Math.min(270, h / 3));
            float[] noiseGrid = new float[noiseW * noiseH];
            float aspect = (float) h / Math.max(1.0f, (float) w);
            float minN = Float.MAX_VALUE;
            float maxN = -Float.MAX_VALUE;

            for (int ny = 0; ny < noiseH; ny++) {
                float v = (ny + 0.5f) / noiseH;
                int nRow = ny * noiseW;
                for (int nx = 0; nx < noiseW; nx++) {
                    float u = (nx + 0.5f) / noiseW;
                    float n1 = valueNoise(u * 12.0f, v * 12.0f * aspect, seed1);
                    float n2 = valueNoise(u * 26.0f, v * 26.0f * aspect, seed2);
                    float n3 = valueNoise(u * 56.0f, v * 56.0f * aspect, seed3);
                    float fbm = n1 * 0.54f + n2 * 0.30f + n3 * 0.16f;
                    float dir = u * 0.22f + v * 0.44f;
                    float f = fbm * 0.68f + dir * 0.52f;
                    noiseGrid[nRow + nx] = f;
                    if (f < minN) minN = f;
                    if (f > maxN) maxN = f;
                }
            }
            float nRange = Math.max(0.001f, maxN - minN);
            for (int i = 0; i < noiseGrid.length; i++) {
                noiseGrid[i] = (noiseGrid[i] - minN) / nRange;
            }

            this.dissolveTileCols = (w + DISSOLVE_TILE_SIZE - 1) / DISSOLVE_TILE_SIZE;
            this.dissolveTileRows = (h + DISSOLVE_TILE_SIZE - 1) / DISSOLVE_TILE_SIZE;
            int tileCount = this.dissolveTileCols * this.dissolveTileRows;
            this.tileMinField = new short[tileCount];
            this.tileMaxField = new short[tileCount];
            Arrays.fill(this.tileMinField, (short) 10001);
            Arrays.fill(this.tileMaxField, (short) -1);

            NativeImage img = new NativeImage(w, h, true);
            float scaleNoiseX = (float) (noiseW - 1) / Math.max(1, w - 1);
            float scaleNoiseY = (float) (noiseH - 1) / Math.max(1, h - 1);

            for (int y = 0; y < h; y++) {
                int srcY = exactSize
                        ? (fbH - 1 - y)
                        : Math.max(0, Math.min(fbH - 1, fbH - 1 - (int) (((y + 0.5f) / h) * fbH)));
                int srcRowOff = srcY * fbW;
                int row = y * w;
                int ty = y / DISSOLVE_TILE_SIZE;
                int tileRowOff = ty * this.dissolveTileCols;

                float gfy = y * scaleNoiseY;
                int gy0 = Math.min(noiseH - 2, Math.max(0, (int) gfy));
                int gy1 = gy0 + 1;
                float fy = gfy - gy0;
                int gRow0 = gy0 * noiseW;
                int gRow1 = gy1 * noiseW;

                for (int x = 0; x < w; x++) {
                    int idx = row + x;
                    int maskA = this.dissolveMask[idx] & 0xFF;
                    if (maskA == 0) {
                        img.setColorArgb(x, y, 0);
                        continue;
                    }

                    int srcX = exactSize
                            ? x
                            : Math.max(0, Math.min(fbW - 1, (int) (((x + 0.5f) / w) * fbW)));
                    int off = (srcRowOff + srcX) * 4;
                    int r = buf.get(off) & 0xFF;
                    int g = buf.get(off + 1) & 0xFF;
                    int b = buf.get(off + 2) & 0xFF;
                    int rgb = (r << 16) | (g << 8) | b;
                    this.capturedRgb[idx] = rgb;
                    img.setColorArgb(x, y, (maskA << 24) | rgb);

                    float gfx = x * scaleNoiseX;
                    int gx0 = Math.min(noiseW - 2, Math.max(0, (int) gfx));
                    float fx = gfx - gx0;
                    float a0 = noiseGrid[gRow0 + gx0] + (noiseGrid[gRow0 + gx0 + 1] - noiseGrid[gRow0 + gx0]) * fx;
                    float a1 = noiseGrid[gRow1 + gx0] + (noiseGrid[gRow1 + gx0 + 1] - noiseGrid[gRow1 + gx0]) * fx;
                    short fieldVal = (short) Math.max(0, Math.min(10000, Math.round((a0 + (a1 - a0) * fy) * 10000.0f)));
                    this.dissolveField[idx] = fieldVal;

                    int tIdx = tileRowOff + (x / DISSOLVE_TILE_SIZE);
                    if (fieldVal < this.tileMinField[tIdx]) this.tileMinField[tIdx] = fieldVal;
                    if (fieldVal > this.tileMaxField[tIdx]) this.tileMaxField[tIdx] = fieldVal;
                }
            }

            NativeImageBackedTexture tex = new NativeImageBackedTexture(img);
            tex.setFilter(!exactSize, false);
            this.client.getTextureManager().registerTexture(TEX_DISSOLVE, tex);
            this.dissolveImage = img;
            this.dissolveTexture = tex;
            this.dissolveRngState = seed1 ^ 0x5A5A5A5A;

            if (this.searchField != null) this.searchField.visible = false;
            if (this.valueEditField != null) this.valueEditField.visible = false;
        } catch (Throwable ignored) {
            super.close();
        }
    }

    private int nextFastRand() {
        int x = this.dissolveRngState;
        x ^= (x << 13);
        x ^= (x >>> 17);
        x ^= (x << 5);
        this.dissolveRngState = x;
        return x & 0x7FFFFFFF;
    }

    private void renderClosingDissolve(DrawContext context) {
        if (this.dissolveImage == null || this.dissolveTexture == null
                || this.dissolveMask == null || this.dissolveField == null
                || this.capturedRgb == null || this.tileMinField == null || this.tileMaxField == null) {
            super.close();
            return;
        }

        this.closeProgress += this.dt / CLOSE_DURATION_SEC;
        if (this.closeProgress >= 1.0f) {
            super.close();
            return;
        }

        float p = this.closeProgress;
        float bgFade = Math.max(0.0f, 1.0f - p * 1.25f);
        if (bgFade > 0.01f) {
            if (isPhotoBackgroundActive()) {
                renderCustomBackground(context, bgFade);
                int topA = (int) (((PHOTO_OVERLAY_TOP >>> 24) & 0xFF) * bgFade);
                int botA = (int) (((PHOTO_OVERLAY_BOTTOM >>> 24) & 0xFF) * bgFade);
                context.fillGradient(0, 0, this.width, this.height,
                        (topA << 24) | (PHOTO_OVERLAY_TOP & 0x00FFFFFF),
                        (botA << 24) | (PHOTO_OVERLAY_BOTTOM & 0x00FFFFFF));
            } else {
                int topA = (int) (((BACKDROP_TOP >>> 24) & 0xFF) * bgFade);
                int botA = (int) (((BACKDROP_BOTTOM >>> 24) & 0xFF) * bgFade);
                context.fillGradient(0, 0, this.width, this.height,
                        (topA << 24) | (BACKDROP_TOP & 0x00FFFFFF),
                        (botA << 24) | (BACKDROP_BOTTOM & 0x00FFFFFF));
            }
        }

        float eased = (float) Math.pow(p, 1.08);
        int threshold = Math.round((eased * 1.14f - 0.04f) * 10000.0f);
        int whiteBand = 190;
        int glowBand = 560;
        int threshPlusGlow = threshold + glowBand;
        int sinkY = Math.round(p * p * 7.0f);

        boolean dirty = false;
        int w = this.dissolveW;
        int h = this.dissolveH;
        float toGuiX = (float) this.width / Math.max(1, w);
        float toGuiY = (float) this.height / Math.max(1, h);
        int shardDivisor = Math.max(340, (w * h) / 680);

        for (int ty = 0; ty < this.dissolveTileRows; ty++) {
            int tileRowOff = ty * this.dissolveTileCols;
            int y0 = ty * DISSOLVE_TILE_SIZE;
            int y1 = Math.min(h, y0 + DISSOLVE_TILE_SIZE);

            for (int tx = 0; tx < this.dissolveTileCols; tx++) {
                int tIdx = tileRowOff + tx;
                if (this.tileMaxField[tIdx] < 0 || this.tileMinField[tIdx] > threshPlusGlow) {
                    continue;
                }

                int x0 = tx * DISSOLVE_TILE_SIZE;
                int x1 = Math.min(w, x0 + DISSOLVE_TILE_SIZE);
                boolean anyRemaining = false;

                for (int y = y0; y < y1; y++) {
                    int row = y * w;
                    for (int x = x0; x < x1; x++) {
                        int idx = row + x;
                        int maskA = this.dissolveMask[idx] & 0xFF;
                        if (maskA == 0) continue;

                        int d = this.dissolveField[idx] - threshold;
                        if (d >= glowBand) {
                            anyRemaining = true;
                            continue;
                        }

                        dirty = true;
                        if (d <= 0) {
                            this.dissolveImage.setColorArgb(x, y, 0);
                            this.dissolveMask[idx] = 0;

                            if (this.dissolveShards.size() < MAX_SHARDS && (nextFastRand() % shardDivisor) == 0) {
                                float gx = x * toGuiX;
                                float gy = y * toGuiY + sinkY;
                                float vx = ((nextFastRand() % 100) / 100.0f - 0.5f) * 28.0f;
                                float vy = 16.0f + (nextFastRand() % 40);
                                float maxLife = 0.22f + (nextFastRand() % 20) * 0.01f;
                                int sz = (nextFastRand() % 3 == 0) ? 2 : 1;
                                int shardRgb = (nextFastRand() % 2 == 0) ? 0xE6F6FF : this.capturedRgb[idx];
                                this.dissolveShards.add(new DissolveShard(gx, gy, vx, vy, maxLife, sz, shardRgb));
                            }
                        } else if (d < whiteBand) {
                            anyRemaining = true;
                            float edgeFade = Math.min(1.0f, d / 75.0f);
                            int a = Math.round(maskA * edgeFade);
                            this.dissolveImage.setColorArgb(x, y, (a << 24) | 0x00FFFFFF);
                        } else {
                            anyRemaining = true;
                            float t = 1.0f - (float) (d - whiteBand) / (float) (glowBand - whiteBand);
                            float glowT = t * t;
                            int rgb = this.capturedRgb[idx];
                            int r = (rgb >>> 16) & 0xFF;
                            int g = (rgb >>> 8) & 0xFF;
                            int b = rgb & 0xFF;

                            int nr = Math.min(255, (int) (r + (205 - r) * glowT + 50 * glowT * glowT));
                            int ng = Math.min(255, (int) (g + (235 - g) * glowT + 20 * glowT * glowT));
                            int nb = Math.min(255, (int) (b + (255 - b) * glowT));
                            this.dissolveImage.setColorArgb(x, y, (maskA << 24) | (nr << 16) | (ng << 8) | nb);
                        }
                    }
                }

                if (!anyRemaining) {
                    this.tileMaxField[tIdx] = -1;
                }
            }
        }

        if (dirty) {
            this.dissolveTexture.upload();
        }

        context.drawTexture(RenderLayer::getGuiTextured, TEX_DISSOLVE,
                0, sinkY, 0.0f, 0.0f,
                this.width, this.height,
                this.dissolveW, this.dissolveH,
                this.dissolveW, this.dissolveH, 0xFFFFFFFF);

        Iterator<DissolveShard> it = this.dissolveShards.iterator();
        while (it.hasNext()) {
            DissolveShard s = it.next();
            s.life += this.dt;
            if (s.life >= s.maxLife) {
                it.remove();
                continue;
            }
            s.vy += 260.0f * this.dt;
            s.x += s.vx * this.dt;
            s.y += s.vy * this.dt;

            float alpha = Math.max(0.0f, 1.0f - (s.life / s.maxLife));
            int a = (int) (230 * alpha);
            int sx = Math.round(s.x);
            int sy = Math.round(s.y);
            context.fill(sx, sy, sx + s.size, sy + s.size, (a << 24) | (s.rgb & 0x00FFFFFF));
        }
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
                if (!ruleName.isBlank()) GLOBAL_FAVORITES.add(ruleName);
            }
        } catch (IOException ignored) {
        }
    }

    private static synchronized void saveFavoritesToDisk() {
        Path file = getGlobalFavoritesFile();
        try {
            if (file.getParent() != null) Files.createDirectories(file.getParent());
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
        if (GLOBAL_FAVORITES.contains(ruleName)) GLOBAL_FAVORITES.remove(ruleName);
        else GLOBAL_FAVORITES.add(ruleName);
        saveFavoritesToDisk();
    }

    private static Path getGlobalPresetsFile() {
        return FabricLoader.getInstance().getConfigDir().resolve("carpetgui-presets.json");
    }

    private static synchronized void ensurePresetsLoaded() {
        if (presetsLoaded) return;
        presetsLoaded = true;
        for (int s = 1; s <= 3; s++) GLOBAL_PRESETS.put(s, new LinkedHashMap<>());
        Path file = getGlobalPresetsFile();
        if (!Files.exists(file)) return;
        try {
            String content = Files.readString(file, StandardCharsets.UTF_8);
            int currentSlot = -1;
            for (String rawLine : content.split("\n")) {
                String line = rawLine.trim();
                if (line.startsWith("\"1\"")) currentSlot = 1;
                else if (line.startsWith("\"2\"")) currentSlot = 2;
                else if (line.startsWith("\"3\"")) currentSlot = 3;
                else if (line.startsWith("}")) currentSlot = -1;
                else if (currentSlot >= 1 && currentSlot <= 3) {
                    Matcher m = Pattern.compile("\"([^\"]+)\"\\s*:\\s*\"([^\"]*)\"").matcher(line);
                    if (m.find()) GLOBAL_PRESETS.get(currentSlot).put(m.group(1), m.group(2));
                }
            }
        } catch (IOException ignored) {
        }
    }

    private static synchronized void savePresetsToDisk() {
        Path file = getGlobalPresetsFile();
        try {
            if (file.getParent() != null) Files.createDirectories(file.getParent());
            StringBuilder sb = new StringBuilder("{\n");
            for (int s = 1; s <= 3; s++) {
                sb.append("  \"").append(s).append("\": {\n");
                Map<String, String> map = GLOBAL_PRESETS.getOrDefault(s, Collections.emptyMap());
                var entries = new ArrayList<>(map.entrySet());
                for (int i = 0; i < entries.size(); i++) {
                    String k = entries.get(i).getKey().replace("\\", "\\\\").replace("\"", "\\\"");
                    String v = entries.get(i).getValue().replace("\\", "\\\\").replace("\"", "\\\"");
                    sb.append("    \"").append(k).append("\": \"").append(v).append("\"");
                    if (i < entries.size() - 1) sb.append(",");
                    sb.append("\n");
                }
                sb.append("  }");
                if (s < 3) sb.append(",");
                sb.append("\n");
            }
            sb.append("}\n");
            Files.writeString(file, sb.toString(), StandardCharsets.UTF_8);
        } catch (IOException ignored) {
        }
    }

    private void saveCurrentToPreset(int slot) {
        ensurePresetsLoaded();
        Map<String, String> snapshot = new LinkedHashMap<>();
        for (CarpetRule<?> rule : allRules) {
            String effective = pendingChanges.getOrDefault(rule.name(), RuleHelper.toRuleString(rule.value()));
            String defVal = RuleHelper.toRuleString(rule.defaultValue());
            if (!effective.equals(defVal)) snapshot.put(rule.name(), effective);
        }
        GLOBAL_PRESETS.put(slot, snapshot);
        savePresetsToDisk();
        playSfx(UiSfx.BACK);
        showPresetStatus("P" + slot + " 保存 (" + snapshot.size() + "件)");
    }

    private void applyPresetSlot(int slot) {
        ensurePresetsLoaded();
        Map<String, String> saved = GLOBAL_PRESETS.getOrDefault(slot, Collections.emptyMap());
        if (saved.isEmpty()) {
            playSfx(UiSfx.BACK);
            showPresetStatus("P" + slot + " は空です");
            return;
        }
        Map<String, CarpetRule<?>> byName = new HashMap<>();
        for (CarpetRule<?> r : allRules) byName.put(r.name(), r);
        int applied = 0;
        for (var entry : saved.entrySet()) {
            CarpetRule<?> rule = byName.get(entry.getKey());
            if (rule != null) {
                String currentSaved = RuleHelper.toRuleString(rule.value());
                if (!entry.getValue().equals(currentSaved)) {
                    pendingChanges.put(rule.name(), entry.getValue());
                }
                applied++;
            }
        }
        if (!pendingChanges.isEmpty()) {
            applyChanges();
        }
        if (selectedRule != null) {
            configureControlsForRule(selectedRule);
            syncValueEditField();
        }
        if (TAB_MODIFIED.equals(selectedTab)) updateFilteredRules();
        playSfx(UiSfx.BACK);
        showPresetStatus("P" + slot + " 適用 (" + applied + "件)");
    }

    private void showPresetStatus(String msg) {
        this.presetStatusMsg = msg;
        this.presetStatusExpireMs = System.currentTimeMillis() + 3000L;
    }

    private void clearTextFieldFocus() {
        if (this.searchField != null) this.searchField.setFocused(false);
        if (this.valueEditField != null) this.valueEditField.setFocused(false);
        this.setFocused(null);
    }

    private int getSearchClearX() {
        return getSearchIconX() - 10;
    }

    private int getSearchInputX() {
        return Math.max(120, getSearchIconX() - SEARCH_INPUT_W - SEARCH_GAP_FROM_ICON);
    }

    @Override
    protected void init() {
        super.init();
        ensureChatFilterRegistered();
        ensureSettingsLoaded();
        ensureUiTextures();
        reloadCustomBackgroundIfNeeded();
        lastBgPollMs = System.currentTimeMillis();
        SmoothFont.ensureReady();
        GlassSoundEngine.initIfNeeded();
        lastTimeNs = System.nanoTime();
        ensureFavoritesLoaded();
        ensurePresetsLoaded();
        ensureModLangsLoaded();
        loadRulesFromCarpet();

        this.rightPanelX = (int) (this.width * 0.62) + 8;
        this.rightPanelWidth = Math.max(80, this.width - this.rightPanelX - 10);

        int searchInputX = getSearchInputX();
        this.searchField = createSmoothField(searchInputX, 8, SEARCH_INPUT_W, 12, "");
        this.searchField.setDrawsBackground(false);
        this.searchField.setMaxLength(16);
        this.searchField.setChangedListener(text -> {
            this.scrollOffset = 0;
            updateFilteredRules();
        });
        this.addDrawableChild(this.searchField);

        int btnW = Math.min(76, this.rightPanelWidth);
        int btnH = 14;
        int btnGap = 3;
        int btnX = this.rightPanelX + this.rightPanelWidth - btnW;

        this.saveBtnX = btnX;
        this.saveBtnY = this.height - 6 - btnH;
        this.saveBtnW = btnW;
        this.saveBtnH = btnH;

        this.cancelBtnX = btnX;
        this.cancelBtnY = this.saveBtnY - btnGap - btnH;
        this.cancelBtnW = btnW;
        this.cancelBtnH = btnH;

        this.modeBtnX = btnX;
        this.modeBtnY = this.cancelBtnY - btnGap - btnH;
        this.modeBtnW = btnW;
        this.modeBtnH = btnH;

        this.presetAreaX = this.rightPanelX;
        this.presetAreaW = Math.max(48, Math.min(82, btnX - this.rightPanelX - 6));
        this.presetToggleY = this.modeBtnY;
        this.presetToggleH = btnH;
        this.presetSlotsY = this.cancelBtnY;
        this.presetSlotsH = btnH;
        this.presetActionsY = this.saveBtnY;
        this.presetActionsH = btnH;

        this.editFieldX = this.rightPanelX;
        this.editFieldY = this.modeBtnY - 4 - this.editFieldH;
        this.editFieldW = this.rightPanelWidth;
        this.editFieldH = 14;

        this.valueEditField = createSmoothField(
                this.editFieldX + 6,
                this.editFieldY + 3,
                this.editFieldW - 12,
                10,
                "値を編集"
        );
        this.valueEditField.setDrawsBackground(false);
        this.valueEditField.setChangedListener(newText -> {
            if (!updatingValueField && selectedRule != null && !currentRuleIsBoolean) {
                String currentSaved = RuleHelper.toRuleString(selectedRule.value());
                if (newText.equals(currentSaved)) pendingChanges.remove(selectedRule.name());
                else pendingChanges.put(selectedRule.name(), newText);
            }
        });
        this.addDrawableChild(this.valueEditField);

        this.sliderX = this.rightPanelX;
        this.sliderWidth = this.rightPanelWidth;
        this.sliderY = this.editFieldY - 11;

        updateFilteredRules();

        SmoothFont.ensureChars("すべて変更済みプリセット永続的一時キャンセル変更を保存選択肢デフォルトオンオフ適用件空背景写真ワールドフォルダを開きました", false);
        SmoothFont.uploadAllDirty();
    }

    private void loadRulesFromCarpet() {
        allRules.clear();
        ruleSources.clear();
        ccaRules.clear();
        tabs.clear();
        tabs.add(TAB_FAVORITES);
        tabs.add(TAB_ALL);
        tabs.add(TAB_MODIFIED);
        tabs.add("Carpet");
        tabs.add(TAB_CCA);

        Set<String> seenRuleNames = new HashSet<>();
        if (CarpetServer.settingsManager != null) {
            for (CarpetRule<?> rule : CarpetServer.settingsManager.getCarpetRules()) {
                if (seenRuleNames.add(rule.name())) {
                    allRules.add(rule);
                    String source = classifyByCategoryOrName(rule, false);
                    if (TAB_CCA.equals(source)) ccaRules.add(rule);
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
            if (!tabs.contains(source)) tabs.add(source);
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
                    for (Path rootPath : mod.getRootPaths()) collectClassNamesFromPath(rootPath, candidateClasses);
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
                    if (val instanceof SettingsManager sm && !found.contains(sm)) found.add(sm);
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
                    if (val instanceof SettingsManager sm && !found.contains(sm)) found.add(sm);
                } catch (Throwable ignored) {
                }
            }
        }
    }

    private String classifyByCategoryOrName(CarpetRule<?> rule, boolean fromCcaManager) {
        if (fromCcaManager) return TAB_CCA;
        Collection<String> categories = rule.categories();
        if (categories != null) {
            for (String cat : categories) {
                if (cat == null) continue;
                String lower = cat.toLowerCase(Locale.ROOT);
                if (lower.contains("cca") || lower.contains("crystal")) return TAB_CCA;
                if (lower.contains("extras")) return "Extra";
                if (lower.contains("tis")) return "TIS";
                if (lower.contains("igny")) return "IGNY";
                if (lower.contains("gca") || lower.equals("gugle")) return "Gugle";
            }
        }
        String ruleLower = rule.name().toLowerCase(Locale.ROOT);
        if (ruleLower.startsWith("cca") || ruleLower.contains("crystal")) return TAB_CCA;
        return "Carpet";
    }

    private String detectModSource(CarpetRule<?> rule) {
        return ruleSources.getOrDefault(rule, "Carpet");
    }

    private String getLocalizedDescription(CarpetRule<?> rule) {
        String name = rule.name();
        String keyLower = name.toLowerCase(Locale.ROOT);
        String translated = CarpetGuiTranslations.getDescription(name);
        if (translated != null && !translated.isBlank()) {
            return stripFormattingCodes(translated);
        }

        StringBuilder official = new StringBuilder();
        if (MOD_DESC_JA.containsKey(keyLower)) {
            official.append(MOD_DESC_JA.get(keyLower));
            if (MOD_EXTRA_JA.containsKey(keyLower)) {
                for (String ex : MOD_EXTRA_JA.get(keyLower)) official.append("\n").append(ex);
            }
            return stripFormattingCodes(official.toString());
        }

        String rtDesc = getRuntimeCarpetDesc(rule);
        if (rtDesc != null && !rtDesc.isBlank()) {
            official.append(rtDesc);
            for (String ex : getRuntimeCarpetExtras(rule)) official.append("\n").append(ex);
            return stripFormattingCodes(official.toString());
        }

        String[] candidateKeys = new String[]{
                "carpet.rule." + name + ".desc",
                "carpettisaddition.rule." + name + ".desc",
                "cca.rule." + name + ".desc",
                "gca.rule." + name + ".desc",
                "igny.rule." + name + ".desc"
        };
        for (String key : candidateKeys) {
            if (I18n.hasTranslation(key)) return stripFormattingCodes(I18n.translate(key));
        }

        if (MOD_DESC_EN.containsKey(keyLower)) {
            official.append(MOD_DESC_EN.get(keyLower));
            if (MOD_EXTRA_EN.containsKey(keyLower)) {
                for (String ex : MOD_EXTRA_EN.get(keyLower)) official.append("\n").append(ex);
            }
            return stripFormattingCodes(official.toString());
        }
        if (MOD_DESC_ZH.containsKey(keyLower)) {
            official.append(MOD_DESC_ZH.get(keyLower));
            if (MOD_EXTRA_ZH.containsKey(keyLower)) {
                for (String ex : MOD_EXTRA_ZH.get(keyLower)) official.append("\n").append(ex);
            }
            return stripFormattingCodes(official.toString());
        }

        return stripFormattingCodes(CarpetGuiTranslations.getRuleName(name));
    }

    private String extractJapaneseNameOnly(String rawRuleName) {
        String full = CarpetGuiTranslations.getRuleName(rawRuleName);
        int idx = full.lastIndexOf(" (");
        if (idx > 0 && full.endsWith(")")) return full.substring(0, idx);
        return full;
    }

    private void updateFilteredRules() {
        String query = searchField != null ? searchField.getText().toLowerCase(Locale.ROOT).trim() : "";

        this.filteredRules = allRules.stream()
                .filter(rule -> {
                    if (TAB_FAVORITES.equals(selectedTab)) return isRuleFavorite(rule.name());
                    if (TAB_MODIFIED.equals(selectedTab)) {
                        String effective = pendingChanges.getOrDefault(rule.name(), RuleHelper.toRuleString(rule.value()));
                        String defVal = RuleHelper.toRuleString(rule.defaultValue());
                        return !effective.equals(defVal);
                    }
                    if (TAB_ALL.equals(selectedTab)) return true;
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

        int maxScroll = getMaxScrollOffset();
        if (this.scrollOffset > maxScroll) this.scrollOffset = maxScroll;

        if (!filteredRules.isEmpty()) {
            if (selectedRule == null || !filteredRules.contains(selectedRule)) {
                selectRule(filteredRules.get(0));
            }
        } else {
            selectRule(null);
        }
    }

    private int getMaxScrollOffset() {
        int listBottom = this.height - 6;
        int viewH = Math.max(1, listBottom - CONTENT_TOP);
        return Math.max(0, (filteredRules.size() * ROW_HEIGHT) - viewH);
    }

    private void selectRule(CarpetRule<?> rule) {
        this.selectedRule = rule;
        this.detailScrollOffset = 0;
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

        if (opts.size() <= 2 && opts.containsAll(Arrays.asList("true", "false"))) return Collections.emptyList();
        if (opts.size() <= 1) return Collections.emptyList();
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
        if (this.client == null || this.client.player == null || pendingChanges.isEmpty()) return;

        beginChatSuppression(Math.min(4000L, 1200L + pendingChanges.size() * 40L));

        Map<String, CarpetRule<?>> byName = new HashMap<>();
        for (CarpetRule<?> r : allRules) byName.put(r.name(), r);

        for (var entry : pendingChanges.entrySet()) {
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
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        long now = System.nanoTime();
        dt = lastTimeNs == 0 ? 0.016f : Math.min(0.1f, (now - lastTimeNs) / 1e9f);
        lastTimeNs = now;

        if (this.closing && !this.capturePending) {
            renderClosingDissolve(context);
            return;
        }

        // 写真モード中はフォルダへ追加した画像を自動検出して即座に反映
        if (usePhotoBackground && !this.closing) {
            long nowMs = System.currentTimeMillis();
            if (nowMs - lastBgPollMs >= 600L) {
                lastBgPollMs = nowMs;
                reloadCustomBackgroundIfNeeded();
            }
        }

        if (this.capturePending) {
            this.capturedUiRects.clear();
        }

        if (isPhotoBackgroundActive()) {
            renderCustomBackground(context, 1.0f);
            context.fillGradient(0, 0, this.width, this.height, PHOTO_OVERLAY_TOP, PHOTO_OVERLAY_BOTTOM);
        } else {
            this.applyBlur();
            context.fillGradient(0, 0, this.width, this.height, BACKDROP_TOP, BACKDROP_BOTTOM);
        }

        int effMouseX = this.capturePending ? -1000 : mouseX;
        int effMouseY = this.capturePending ? -1000 : mouseY;

        renderTabsAndIcons(context, effMouseX, effMouseY);
        renderRuleList(context, effMouseX, effMouseY);
        renderRightPanel(context, effMouseX, effMouseY);

        super.render(context, effMouseX, effMouseY, delta);

        if (this.capturePending) {
            context.draw();
            captureDissolveFrame();
            this.capturePending = false;
        }
    }

    private int getSearchIconX() {
        return this.width - 18;
    }

    private void drawNineSlice(DrawContext context, Identifier tex, int x, int y, int w, int h, int radius, int color) {
        if (w <= 0 || h <= 0) return;
        int c = Math.min(radius, Math.min(w / 2, h / 2));
        int tc = ROUND_TEX_CORNER;
        int ts = ROUND_TEX_SIZE;
        int tm = ts - tc * 2;
        int mw = w - c * 2;
        int mh = h - c * 2;

        context.drawTexture(RenderLayer::getGuiTextured, tex, x, y, 0, 0, c, c, tc, tc, ts, ts, color);
        context.drawTexture(RenderLayer::getGuiTextured, tex, x + w - c, y, ts - tc, 0, c, c, tc, tc, ts, ts, color);
        context.drawTexture(RenderLayer::getGuiTextured, tex, x, y + h - c, 0, ts - tc, c, c, tc, tc, ts, ts, color);
        context.drawTexture(RenderLayer::getGuiTextured, tex, x + w - c, y + h - c, ts - tc, ts - tc, c, c, tc, tc, ts, ts, color);

        if (mw > 0) {
            context.drawTexture(RenderLayer::getGuiTextured, tex, x + c, y, tc, 0, mw, c, tm, tc, ts, ts, color);
            context.drawTexture(RenderLayer::getGuiTextured, tex, x + c, y + h - c, tc, ts - tc, mw, c, tm, tc, ts, ts, color);
        }
        if (mh > 0) {
            context.drawTexture(RenderLayer::getGuiTextured, tex, x, y + c, 0, tc, c, mh, tc, tm, ts, ts, color);
            context.drawTexture(RenderLayer::getGuiTextured, tex, x + w - c, y + c, ts - tc, tc, c, mh, tc, tm, ts, ts, color);
        }
        if (mw > 0 && mh > 0) {
            context.drawTexture(RenderLayer::getGuiTextured, tex, x + c, y + c, tc, tc, mw, mh, tm, tm, ts, ts, color);
        }
    }

    private void drawGlassBox(DrawContext context, int x, int y, int w, int h, int radius, int fill, int border) {
        ensureUiTextures();
        drawNineSlice(context, TEX_GLASS_FILL, x, y, w, h, radius, fill);
        drawNineSlice(context, TEX_GLASS_BORDER, x, y, w, h, radius, border);
    }

    private void drawStarIcon(DrawContext context, int x, int y, int size, boolean filled, int color) {
        ensureUiTextures();
        Identifier tex = filled ? TEX_STAR_ON : TEX_STAR_OFF;
        context.drawTexture(RenderLayer::getGuiTextured, tex, x, y, 0.0f, 0.0f,
                size, size, STAR_TEX_SIZE, STAR_TEX_SIZE, STAR_TEX_SIZE, STAR_TEX_SIZE, color);
    }

    private void drawResetIcon(DrawContext context, int x, int y, int size, int color) {
        ensureUiTextures();
        context.drawTexture(RenderLayer::getGuiTextured, TEX_RESET, x, y, 0.0f, 0.0f,
                size, size, RESET_TEX_SIZE, RESET_TEX_SIZE, RESET_TEX_SIZE, RESET_TEX_SIZE, color);
    }

    private void drawSearchIcon(DrawContext context, int x, int y, int size, int color) {
        ensureUiTextures();
        context.drawTexture(RenderLayer::getGuiTextured, TEX_SEARCH, x, y, 0.0f, 0.0f,
                size, size, ICON_TEX_SIZE, ICON_TEX_SIZE, ICON_TEX_SIZE, ICON_TEX_SIZE, color);
    }

    private void drawClearIcon(DrawContext context, int x, int y, int size, int color) {
        ensureUiTextures();
        context.drawTexture(RenderLayer::getGuiTextured, TEX_CLEAR, x, y, 0.0f, 0.0f,
                size, size, ICON_TEX_SIZE, ICON_TEX_SIZE, ICON_TEX_SIZE, ICON_TEX_SIZE, color);
    }

    private void drawChevronIcon(DrawContext context, int x, int y, int size, boolean up, int color) {
        ensureUiTextures();
        context.drawTexture(RenderLayer::getGuiTextured, up ? TEX_ARROW_UP : TEX_ARROW_DOWN, x, y, 0.0f, 0.0f,
                size, size, ICON_TEX_SIZE, ICON_TEX_SIZE, ICON_TEX_SIZE, ICON_TEX_SIZE, color);
    }

    private void renderTabsAndIcons(DrawContext context, int mouseX, int mouseY) {
        tabRects.clear();

        int barY = 3;
        int barH = 19;
        int startX = 4;
        int maxRight = getSearchInputX() - 6;
        int availW = Math.max(80, maxRight - startX);

        float utilScale = 0.90f;
        float modScale = 0.98f;

        int count = tabs.size();
        if (count > 0) {
            for (String t : tabs) {
                if (!TAB_FAVORITES.equals(t)) SmoothFont.ensureChars(t, false);
            }
            SmoothFont.uploadAllDirty();

            int[] idealWidths = new int[count];
            int totalIdeal = 0;
            for (int i = 0; i < count; i++) {
                String name = tabs.get(i);
                if (TAB_FAVORITES.equals(name)) {
                    idealWidths[i] = 22;
                } else if (TAB_ALL.equals(name) || TAB_MODIFIED.equals(name)) {
                    int scaledW = (int) Math.ceil(textWidth(name) * utilScale);
                    idealWidths[i] = Math.max(24, scaledW + 10);
                } else {
                    int scaledW = (int) Math.ceil(textWidth(name) * modScale);
                    idealWidths[i] = Math.max(28, scaledW + 14);
                }
                totalIdeal += idealWidths[i];
            }

            int barW = Math.min(availW, totalIdeal + 4);
            drawGlassBox(context, startX, barY, barW, barH, 8, 0x5A161C26, 0x5CDCE8F8);
            recordMaskRect(startX, barY, barW, barH, 8);

            int innerX = startX + 2;
            int innerW = Math.max(20, barW - 4);
            boolean fitsFull = (totalIdeal <= innerW);

            int curX = innerX;
            int selectedIdx = -1;
            int hoveredIdx = -1;

            for (int i = 0; i < count; i++) {
                String name = tabs.get(i);
                int w;
                if (i == count - 1) {
                    w = innerX + innerW - curX;
                } else if (fitsFull) {
                    w = idealWidths[i];
                } else {
                    w = Math.max(16, (int) Math.round((double) innerW * idealWidths[i] / Math.max(1, totalIdeal)));
                }
                tabRects.add(new TabRect(name, curX, w));
                if (name.equals(selectedTab)) selectedIdx = i;
                if (mouseX >= curX && mouseX < curX + w && mouseY >= barY && mouseY <= barY + barH) {
                    hoveredIdx = i;
                }
                curX += w;
            }

            float centerY = barY + barH / 2.0f;
            for (int i = 0; i < tabRects.size(); i++) {
                TabRect tr = tabRects.get(i);
                boolean isSelected = (i == selectedIdx);
                boolean isHovered = (i == hoveredIdx);
                boolean isFav = TAB_FAVORITES.equals(tr.name);
                boolean isUtil = TAB_ALL.equals(tr.name) || TAB_MODIFIED.equals(tr.name);
                float baseScale = isUtil ? utilScale : modScale;

                if (i > 0 && !isSelected && !isHovered && (i - 1) != selectedIdx && (i - 1) != hoveredIdx) {
                    int sepColor = TAB_MODIFIED.equals(tabRects.get(i - 1).name) ? 0x48FFFFFF : 0x28FFFFFF;
                    context.fill(tr.x, barY + 4, tr.x + 1, barY + barH - 4, sepColor);
                }

                if (isSelected) {
                    drawGlassBox(context, tr.x, barY + 1, tr.w, barH - 2, 7, SURFACE_CARD_ACTIVE, BORDER_ACTIVE);
                    int accentColor = isFav ? ACCENT_GOLD : ACCENT_SKY;
                    int barLineW = isFav ? 9 : Math.max(10, Math.min(tr.w - 8, (int) (textWidth(tr.name) * baseScale)));
                    int barLineX = tr.x + (tr.w - barLineW) / 2;
                    context.fill(barLineX, barY + barH - 2, barLineX + barLineW, barY + barH - 1, accentColor);
                } else if (isHovered) {
                    drawNineSlice(context, TEX_GLASS_FILL, tr.x, barY + 1, tr.w, barH - 2, 7, 0x36FFFFFF);
                }

                if (isFav) {
                    int starSize = Math.min(STAR_TAB_SIZE, Math.max(9, tr.w - 6));
                    int starX = tr.x + (tr.w - starSize) / 2;
                    int starY = barY + (barH - starSize) / 2;
                    int starColor = isSelected ? ACCENT_GOLD : (isHovered ? TXT_MAIN : TXT_SUB);
                    drawStarIcon(context, starX, starY, starSize, isSelected, starColor);
                } else {
                    int textColor = isSelected ? TXT_MAIN : (isHovered ? 0xFFE6EDF7 : TXT_SUB);
                    int rawW = textWidth(tr.name);
                    float scale = baseScale;
                    int maxW = Math.max(12, tr.w - 6);
                    if (rawW * scale > maxW) {
                        scale = (float) maxW / (float) Math.max(1, rawW);
                    }
                    context.getMatrices().push();
                    context.getMatrices().translate(tr.x + tr.w / 2.0f, centerY, 0.0f);
                    context.getMatrices().scale(scale, scale, 1.0f);
                    drawSmoothCenteredText(context, tr.name, 0.0f, -4.0f, textColor, false, false);
                    context.getMatrices().pop();
                }
            }
        }

        boolean searchFocused = searchField != null && searchField.isFocused();
        String qText = searchField != null ? searchField.getText() : "";
        if (!qText.isEmpty()) {
            int clearX = getSearchClearX();
            boolean clearHover = mouseX >= clearX - 2 && mouseX < getSearchIconX() - 1 && mouseY >= 0 && mouseY <= TOP_BAR_HEIGHT;
            drawClearIcon(context, clearX - 1, barY + (barH - CLEAR_ICON_SIZE) / 2, CLEAR_ICON_SIZE, clearHover ? TXT_MAIN : TXT_SUB);
        }
        boolean lensHover = mouseX >= getSearchIconX() - 2 && mouseX <= this.width - 2 && mouseY >= 0 && mouseY <= TOP_BAR_HEIGHT;
        int lensColor = (searchFocused || !qText.isEmpty()) ? ACCENT_SKY : (lensHover ? TXT_MAIN : TXT_SUB);
        drawSearchIcon(context, getSearchIconX() + 2, barY + (barH - SEARCH_ICON_SIZE) / 2, SEARCH_ICON_SIZE, lensColor);

        int sMaskX = qText.isEmpty() ? (getSearchIconX() - 2) : (getSearchInputX() - 2);
        recordMaskRect(sMaskX, 4, this.width - 4 - sMaskX, 16, 5);
    }

    private void drawToggleSwitch(DrawContext context, String ruleKey, int rightX, int centerY, boolean isOn) {
        ensureUiTextures();
        float t = stepKnob(ruleKey, isOn ? 1.0f : 0.0f);
        int x = rightX - TOGGLE_DRAW_W;
        int y = centerY - TOGGLE_DRAW_H / 2;

        context.drawTexture(RenderLayer::getGuiTextured, isOn ? TEX_TRACK_ON : TEX_TRACK_OFF,
                x, y, 0.0f, 0.0f, TOGGLE_DRAW_W, TOGGLE_DRAW_H, TOGGLE_TEX_W, TOGGLE_TEX_H, TOGGLE_TEX_W, TOGGLE_TEX_H);

        int travel = TOGGLE_DRAW_W - TOGGLE_DRAW_H;
        int knobX = Math.round(x + travel * t);
        context.drawTexture(RenderLayer::getGuiTextured, TEX_KNOB,
                knobX, y, 0.0f, 0.0f, TOGGLE_DRAW_H, TOGGLE_DRAW_H, KNOB_TEX_SIZE, KNOB_TEX_SIZE, KNOB_TEX_SIZE, KNOB_TEX_SIZE);
    }

    private void renderRuleList(DrawContext context, int mouseX, int mouseY) {
        int listBottom = this.height - 6;
        int listWidth = (int) (this.width * 0.62);
        int cardRight = listWidth - 10;

        if (SmoothFont.ensureReady()) {
            for (int i = 0; i < filteredRules.size(); i++) {
                int y = CONTENT_TOP + (i * ROW_HEIGHT) - scrollOffset;
                if (y + ROW_HEIGHT < CONTENT_TOP || y > listBottom) continue;
                CarpetRule<?> rule = filteredRules.get(i);
                SmoothFont.ensureChars(extractJapaneseNameOnly(rule.name()), false);
                SmoothFont.ensureChars(rule.name(), false);
                String val = pendingChanges.getOrDefault(rule.name(), RuleHelper.toRuleString(rule.value()));
                SmoothFont.ensureChars(formatRuleValueStr(val), false);
            }
            SmoothFont.uploadAllDirty();
        }

        context.enableScissor(0, CONTENT_TOP, listWidth, listBottom);

        if (filteredRules.isEmpty()) {
            String emptyMsg = TAB_FAVORITES.equals(selectedTab)
                    ? "お気に入り登録されたルールはありません（左端の星で追加）"
                    : (TAB_MODIFIED.equals(selectedTab) ? "変更されたルールはありません" : "該当するルールが見つかりません");
            drawSmoothCenteredText(context, emptyMsg, cardRight / 2.0f, CONTENT_TOP + 30, TXT_DIM);
            int msgW = textWidth(emptyMsg) + 8;
            recordMaskRect(cardRight / 2 - msgW / 2, CONTENT_TOP + 28, msgW, 14, 4);
        }

        for (int i = 0; i < filteredRules.size(); i++) {
            int y = CONTENT_TOP + (i * ROW_HEIGHT) - scrollOffset;
            if (y + ROW_HEIGHT < CONTENT_TOP || y > listBottom) continue;

            CarpetRule<?> rule = filteredRules.get(i);
            boolean isSelected = rule == selectedRule;
            boolean isModified = pendingChanges.containsKey(rule.name());
            int boxH = ROW_HEIGHT - 2;
            boolean isHovered = mouseX >= 4 && mouseX <= cardRight && mouseY >= y && mouseY < y + boxH;

            int bg = isSelected ? SURFACE_CARD_ACTIVE : (isHovered ? SURFACE_CARD_HOVER : SURFACE_CARD);
            int border = isSelected ? BORDER_ACTIVE : (isModified ? BORDER_MODIFIED : (isHovered ? BORDER_HOVER : BORDER_CARD));
            drawGlassBox(context, 4, y, cardRight - 4, boxH, 8, bg, border);

            int clipTop = Math.max(CONTENT_TOP, y);
            int clipBot = Math.min(listBottom, y + boxH);
            if (clipBot > clipTop) {
                recordMaskRect(4, clipTop, cardRight - 4, clipBot - clipTop, 8);
            }

            boolean fav = isRuleFavorite(rule.name());
            boolean starHover = isHovered && mouseX <= 20;
            int starColor = fav ? ACCENT_GOLD : (starHover ? TXT_SUB : TXT_DIM);
            drawStarIcon(context, 8, y + (boxH - STAR_LIST_SIZE) / 2, STAR_LIST_SIZE, fav, starColor);

            int resetSepX = cardRight - 19;
            String currentVal = pendingChanges.getOrDefault(rule.name(), RuleHelper.toRuleString(rule.value()));
            boolean isOn = "true".equalsIgnoreCase(currentVal.trim());
            boolean isOff = "false".equalsIgnoreCase(currentVal.trim());

            int rightElemWidth;
            int valueDrawX = 0;
            String formattedValue = null;
            int valueColor = TXT_MAIN;

            if (isOn || isOff) {
                rightElemWidth = TOGGLE_DRAW_W;
            } else {
                formattedValue = formatRuleValueStr(currentVal);
                valueColor = formatRuleValueColor(currentVal);
                rightElemWidth = textWidth(formattedValue);
                valueDrawX = resetSepX - rightElemWidth - 6;
            }

            int nameStartX = 22;
            int nameMaxRight = Math.max(nameStartX + 10, resetSepX - rightElemWidth - 12);
            int availW = nameMaxRight - nameStartX;

            String jpName = extractJapaneseNameOnly(rule.name());
            String enName = rule.name();

            drawSmoothText(context, trimSmoothText(jpName, availW, true), nameStartX, y + 5.0f, TXT_MAIN);
            drawSmoothText(context, trimSmoothText(enName, availW, true), nameStartX, y + 14.0f, TXT_SUB);

            if (isOn || isOff) {
                drawToggleSwitch(context, rule.name(), resetSepX - 6, y + boxH / 2, isOn);
            } else if (formattedValue != null) {
                drawSmoothText(context, formattedValue, valueDrawX, y + (boxH - 8) / 2.0f, valueColor);
            }

            context.fill(resetSepX, y + 5, resetSepX + 1, y + boxH - 5, 0x38FFFFFF);
            boolean isDefault = currentVal.equals(RuleHelper.toRuleString(rule.defaultValue()));
            boolean resetHover = isHovered && mouseX >= resetSepX;
            int resetColor = resetHover ? TXT_MAIN : (isDefault ? TXT_DIM : TXT_SUB);
            drawResetIcon(context, resetSepX + 5, y + (boxH - RESET_DRAW_SIZE) / 2, RESET_DRAW_SIZE, resetColor);
        }

        context.disableScissor();

        int contentH = filteredRules.size() * ROW_HEIGHT;
        int viewH = listBottom - CONTENT_TOP;
        if (contentH > viewH && viewH > 20) {
            int barX = listWidth - 6;
            int barW = 4;
            int trackTop = CONTENT_TOP + 2;
            int trackH = viewH - 4;
            int maxScroll = Math.max(1, contentH - viewH);
            int thumbH = Math.max(18, (int) Math.round((double) trackH * viewH / contentH));
            int thumbY = trackTop + (int) Math.round((double) scrollOffset / maxScroll * (trackH - thumbH));

            boolean barHover = draggingScrollbar || (mouseX >= barX - 3 && mouseX <= listWidth && mouseY >= trackTop && mouseY <= trackTop + trackH);
            drawNineSlice(context, TEX_GLASS_FILL, barX, trackTop, barW, trackH, 2, 0x30FFFFFF);
            int thumbColor = draggingScrollbar ? 0xEEFFFFFF : (barHover ? 0xCCF0F6FF : 0x99DCE4F0);
            drawNineSlice(context, TEX_GLASS_FILL, barX, thumbY, barW, thumbH, 2, thumbColor);
            recordMaskRect(barX, trackTop, barW, trackH, 2);
        }
    }

    private String formatRuleValueStr(String rawValue) {
        if ("true".equalsIgnoreCase(rawValue)) return "オン";
        if ("false".equalsIgnoreCase(rawValue)) return "オフ";
        return rawValue.length() > 12 ? rawValue.substring(0, 11) + "…" : rawValue;
    }

    private int formatRuleValueColor(String rawValue) {
        if ("true".equalsIgnoreCase(rawValue)) return ACCENT_OK;
        if ("false".equalsIgnoreCase(rawValue)) return ACCENT_OFF;
        return TXT_MAIN;
    }

    private void renderRightPanel(DrawContext context, int mouseX, int mouseY) {
        optionRects.clear();

        int panelX = (int) (this.width * 0.62) + 4;
        int panelY = CONTENT_TOP;
        int panelWidth = this.width - panelX - 8;

        int topOfBottomControls;
        if (!currentRuleOptions.isEmpty() && selectedRule != null) {
            topOfBottomControls = this.modeBtnY - 46;
        } else if (!currentRuleIsBoolean && selectedRule != null) {
            topOfBottomControls = (sliderActive ? (sliderY - 5) : this.editFieldY) - 4;
        } else {
            topOfBottomControls = this.modeBtnY - 4;
        }
        int panelHeight = Math.max(48, topOfBottomControls - panelY - 4);

        drawGlassBox(context, panelX, panelY, panelWidth, panelHeight, 8, SURFACE_PANEL, BORDER_CARD);
        recordMaskRect(panelX, panelY, panelWidth, panelHeight, 8);

        int contentTop = panelY + 6;
        int contentBottom = panelY + panelHeight - 6;
        int contentViewH = Math.max(10, contentBottom - contentTop);

        if (selectedRule != null) {
            String titleStr = stripFormattingCodes(CarpetGuiTranslations.getRuleName(selectedRule.name()));
            String modTag = "[" + detectModSource(selectedRule) + "]  デフォルト: " + RuleHelper.toRuleString(selectedRule.defaultValue());
            String desc = getLocalizedDescription(selectedRule);

            if (SmoothFont.ensureReady()) {
                SmoothFont.ensureChars(titleStr, true);
                SmoothFont.ensureChars(modTag, false);
                SmoothFont.ensureChars(desc, false);
                SmoothFont.uploadAllDirty();
            }

            List<String> titleLines = wrapSmoothLines(titleStr, Math.max(40, panelWidth - 20), true);
            List<String> descLines = wrapSmoothLines(desc, panelWidth - 20, false);

            int lineStep = 9;
            int totalContentH = 2 + (titleLines.size() * lineStep) + 3 + 12 + (descLines.size() * lineStep);
            this.detailMaxScroll = Math.max(0, totalContentH - contentViewH);
            this.detailScrollOffset = Math.max(0, Math.min(this.detailMaxScroll, this.detailScrollOffset));

            context.enableScissor(panelX + 2, contentTop, panelX + panelWidth - 2, contentBottom);

            int curY = panelY + 8 - this.detailScrollOffset;
            for (String tLine : titleLines) {
                if (curY + lineStep >= contentTop && curY <= contentBottom) {
                    drawSmoothText(context, tLine, panelX + 8, curY, TXT_MAIN, true);
                }
                curY += lineStep;
            }

            curY += 3;
            if (curY + lineStep >= contentTop && curY <= contentBottom) {
                drawSmoothText(context, trimSmoothText(modTag, panelWidth - 20, false), panelX + 8, curY, ACCENT_SKY);
            }
            curY += 12;

            for (String line : descLines) {
                if (curY + lineStep >= contentTop && curY <= contentBottom && !line.isEmpty()) {
                    drawSmoothText(context, line, panelX + 8, curY, TXT_SUB);
                }
                curY += lineStep;
            }

            context.disableScissor();

            if (this.detailMaxScroll > 0 && contentViewH > 24) {
                int barX = panelX + panelWidth - 5;
                int barW = 3;
                int trackTop = contentTop + 2;
                int trackH = Math.max(12, contentBottom - trackTop);
                int thumbH = Math.max(12, (int) Math.round((double) trackH * contentViewH / totalContentH));
                int thumbY = trackTop + (int) Math.round((double) this.detailScrollOffset / this.detailMaxScroll * (trackH - thumbH));
                drawNineSlice(context, TEX_GLASS_FILL, barX, trackTop, barW, trackH, 1, 0x28FFFFFF);
                drawNineSlice(context, TEX_GLASS_FILL, barX, thumbY, barW, thumbH, 1, 0x99DCE4F0);
            }
        } else {
            this.detailMaxScroll = 0;
            this.detailScrollOffset = 0;
        }

        if (!currentRuleOptions.isEmpty() && selectedRule != null) {
            renderOptionButtons(context, panelX);
        } else {
            if (sliderActive && selectedRule != null) renderSleekSlider(context, mouseX, mouseY);
            if (!currentRuleIsBoolean && selectedRule != null) {
                boolean focused = valueEditField != null && valueEditField.isFocused();
                drawGlassBox(context, editFieldX, editFieldY, editFieldW, editFieldH, 6, SURFACE_CTRL, focused ? BORDER_ACTIVE : BORDER_CARD);
                recordMaskRect(editFieldX, editFieldY, editFieldW, editFieldH, 6);
            }
        }

        renderPresetControls(context, mouseX, mouseY);

        String modeLabel = permanentMode ? "永続的" : "一時";
        drawBtn(context, modeBtnX, modeBtnY, modeBtnW, modeBtnH, modeLabel, permanentMode ? ACCENT_GOLD : ACCENT_SKY, mouseX, mouseY, false);
        drawBtn(context, cancelBtnX, cancelBtnY, cancelBtnW, cancelBtnH, "キャンセル", TXT_MAIN, mouseX, mouseY, false);
        drawBtn(context, saveBtnX, saveBtnY, saveBtnW, saveBtnH, "変更を保存", ACCENT_OK, mouseX, mouseY, true);
    }

    private void renderPresetControls(DrawContext context, int mouseX, int mouseY) {
        boolean toggleHover = isInside(mouseX, mouseY, presetAreaX, presetToggleY, presetAreaW, presetToggleH);
        drawGlassBox(context, presetAreaX, presetToggleY, presetAreaW, presetToggleH, 7,
                toggleHover ? SURFACE_CARD_HOVER : SURFACE_CTRL,
                toggleHover ? BORDER_HOVER : BORDER_CARD);
        recordMaskRect(presetAreaX, presetToggleY, presetAreaW, presetToggleH, 7);

        String pLabel = "プリセット";
        int labelW = textWidth(pLabel);
        int iconGap = 3;
        int totalW = labelW + iconGap + ARROW_ICON_SIZE;
        float startX = presetAreaX + (presetAreaW - totalW) * 0.5f;
        drawSmoothText(context, pLabel, startX, presetToggleY + (presetToggleH - 8) / 2.0f, TXT_MAIN);
        drawChevronIcon(context,
                Math.round(startX + labelW + iconGap),
                presetToggleY + (presetToggleH - ARROW_ICON_SIZE) / 2,
                ARROW_ICON_SIZE,
                presetMenuOpen,
                toggleHover ? TXT_MAIN : TXT_SUB);

        if (presetMenuOpen) {
            int gap = 2;
            int slotW = (presetAreaW - gap * 2) / 3;
            for (int s = 1; s <= 3; s++) {
                int sx = presetAreaX + (s - 1) * (slotW + gap);
                int sw = (s == 3) ? (presetAreaX + presetAreaW - sx) : slotW;
                boolean isSel = (selectedPresetSlot == s);
                boolean hasData = !GLOBAL_PRESETS.getOrDefault(s, Collections.emptyMap()).isEmpty();
                boolean hov = isInside(mouseX, mouseY, sx, presetSlotsY, sw, presetSlotsH);

                int bg = isSel ? SURFACE_CARD_ACTIVE : (hov ? SURFACE_CARD_HOVER : SURFACE_CTRL);
                int border = isSel ? BORDER_ACTIVE : (hov ? BORDER_HOVER : BORDER_CARD);
                int txtCol = isSel ? TXT_MAIN : (hasData ? ACCENT_SKY : TXT_DIM);
                drawGlassBox(context, sx, presetSlotsY, sw, presetSlotsH, 6, bg, border);
                recordMaskRect(sx, presetSlotsY, sw, presetSlotsH, 6);
                drawSmoothCenteredText(context, String.valueOf(s), sx + sw / 2.0f, presetSlotsY + 3, txtCol);
            }

            int actW = (presetAreaW - gap) / 2;
            int applyX = presetAreaX + actW + gap;
            int applyW = presetAreaX + presetAreaW - applyX;
            drawBtn(context, presetAreaX, presetActionsY, actW, presetActionsH, "保存", ACCENT_GOLD, mouseX, mouseY, false);
            drawBtn(context, applyX, presetActionsY, applyW, presetActionsH, "適用", ACCENT_SKY, mouseX, mouseY, false);
        } else {
            // プリセット下の隙間に背景切替ボタン（ワールド / 写真）を配置
            String bgLabel = usePhotoBackground ? "背景: 写真" : "背景: ワールド";
            int bgTextCol = usePhotoBackground ? ACCENT_SKY : TXT_MAIN;
            drawBtn(context, presetAreaX, presetSlotsY, presetAreaW, presetSlotsH,
                    trimSmoothText(bgLabel, Math.max(20, presetAreaW - 6), false),
                    bgTextCol, mouseX, mouseY, false);

            if (System.currentTimeMillis() < presetStatusExpireMs && !presetStatusMsg.isEmpty()) {
                int maxW = Math.max(20, this.saveBtnX - this.presetAreaX - 4);
                String trimmed = trimSmoothText(presetStatusMsg, maxW, false);
                drawSmoothText(context, trimmed, presetAreaX + 2, presetActionsY + 3, ACCENT_OK);
                recordMaskRect(presetAreaX, presetActionsY + 1, textWidth(trimmed) + 6, 12, 3);
            }
        }
    }

    private void drawBtn(DrawContext context, int x, int y, int w, int h, String label, int textColor, int mouseX, int mouseY, boolean accent) {
        boolean hovered = mouseX >= x && mouseX <= x + w && mouseY >= y && mouseY <= y + h;
        int bg = accent ? (hovered ? 0xB82EA043 : 0x90238636) : (hovered ? SURFACE_CARD_HOVER : SURFACE_CTRL);
        int border = accent ? ACCENT_OK : (hovered ? BORDER_HOVER : BORDER_CARD);
        drawGlassBox(context, x, y, w, h, 7, bg, border);
        recordMaskRect(x, y, w, h, 7);
        drawSmoothCenteredText(context, label, x + w / 2.0f, y + (h - 8) / 2.0f, textColor);
    }

    private boolean isInside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }

    private void renderOptionButtons(DrawContext context, int panelX) {
        String activeVal = pendingChanges.getOrDefault(selectedRule.name(), RuleHelper.toRuleString(selectedRule.value()));
        int labelY = this.modeBtnY - 42;
        drawSmoothText(context, "選択肢:", panelX + 4, labelY, TXT_SUB);
        recordMaskRect(panelX + 2, labelY - 1, 44, 11, 2);

        int btnY = labelY + 10;
        int btnH = 14;
        int gap = 3;
        int curX = this.rightPanelX;
        int maxRight = this.rightPanelX + this.rightPanelWidth;

        for (String opt : currentRuleOptions) {
            int tw = textWidth(opt);
            int bw = Math.min(this.rightPanelWidth, Math.max(34, tw + 10));
            if (curX + bw > maxRight && curX > this.rightPanelX) {
                curX = this.rightPanelX;
                btnY += btnH + 3;
            }
            boolean isCurrent = opt.equalsIgnoreCase(activeVal);
            drawGlassBox(context, curX, btnY, bw, btnH, 6, isCurrent ? 0x983B7A57 : SURFACE_CTRL, isCurrent ? ACCENT_OK : BORDER_CARD);
            recordMaskRect(curX, btnY, bw, btnH, 6);
            drawSmoothCenteredText(context, trimSmoothText(opt, Math.max(8, bw - 4), false), curX + bw / 2.0f, btnY + 3, TXT_MAIN);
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

        context.fill(sliderX, sliderY, sliderX + sliderWidth, sliderY + SLIDER_HEIGHT, 0x78242933);
        context.drawBorder(sliderX, sliderY, sliderWidth, SLIDER_HEIGHT, hovered ? ACCENT_SKY : BORDER_CARD);

        int fillW = (int) Math.round(ratio * sliderWidth);
        if (fillW > 0) {
            context.fill(sliderX + 1, sliderY + 1, sliderX + Math.min(sliderWidth - 1, fillW), sliderY + SLIDER_HEIGHT - 1, SLIDER_FILL);
        }
        int markerX = sliderX + (int) Math.round(ratio * Math.max(0, sliderWidth - 3));
        context.fill(markerX, sliderY - 2, markerX + 3, sliderY + SLIDER_HEIGHT + 2, TXT_MAIN);
        recordMaskRect(sliderX - 1, sliderY - 2, sliderWidth + 2, SLIDER_HEIGHT + 4, 2);
    }

    private void updateValueFromMouseSlider(double mouseX) {
        if (!sliderActive || selectedRule == null) return;
        double ratio = Math.max(0.0, Math.min(1.0, (mouseX - sliderX) / Math.max(1.0, (double) sliderWidth)));
        double rawNew = sliderMin + ratio * (sliderMax - sliderMin);
        String formatted = sliderIsFloat
                ? Double.toString(Math.round(rawNew * 100.0) / 100.0)
                : Long.toString(Math.round(rawNew));
        setPendingRuleValue(selectedRule, formatted);
    }

    private void stepNumericValue(int direction) {
        if (selectedRule == null || currentRuleIsBoolean || !currentRuleOptions.isEmpty()) return;
        String currentStr = pendingChanges.getOrDefault(selectedRule.name(), RuleHelper.toRuleString(selectedRule.value()));
        try {
            double currentNum = Double.parseDouble(currentStr.trim());
            if (!Double.isFinite(currentNum)) return;
            boolean isFloat = currentStr.contains(".") || selectedRule.value() instanceof Float || selectedRule.value() instanceof Double;
            String nextStr = isFloat
                    ? Double.toString(Math.round((currentNum + direction * 0.1) * 100.0) / 100.0)
                    : Long.toString(Math.round(currentNum) + direction);
            setPendingRuleValue(selectedRule, nextStr);
            playSfx(UiSfx.TAP);
        } catch (NumberFormatException ignored) {
        }
    }

    private void setPendingRuleValue(CarpetRule<?> rule, String newVal) {
        String savedVal = RuleHelper.toRuleString(rule.value());
        if (newVal.equals(savedVal)) pendingChanges.remove(rule.name());
        else pendingChanges.put(rule.name(), newVal);
        syncValueEditField();
    }

    private void updateScrollFromMouseY(double mouseY) {
        int listBottom = this.height - 6;
        int viewH = listBottom - CONTENT_TOP;
        int contentH = filteredRules.size() * ROW_HEIGHT;
        if (contentH <= viewH) return;

        int trackTop = CONTENT_TOP + 2;
        int trackH = viewH - 4;
        int thumbH = Math.max(18, (int) Math.round((double) trackH * viewH / contentH));
        int scrollableTrack = Math.max(1, trackH - thumbH);
        double ratio = Math.max(0.0, Math.min(1.0, (mouseY - scrollbarDragOffsetY - trackTop) / scrollableTrack));
        this.scrollOffset = (int) Math.round(ratio * (contentH - viewH));
    }

    private boolean isOpenKey(int keyCode, int scanCode) {
        if (this.client == null || this.client.options == null) return false;
        for (KeyBinding kb : this.client.options.allKeys) {
            if (kb == null) continue;
            String tk = kb.getTranslationKey().toLowerCase(Locale.ROOT);
            String cat = kb.getCategory().toLowerCase(Locale.ROOT);
            if ((tk.contains("carpet") || cat.contains("carpet")) && kb.matchesKey(keyCode, scanCode)) return true;
        }
        return false;
    }

    @Override
    public boolean charTyped(char chr, int modifiers) {
        if (this.closing) return true;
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
        if (this.closing) {
            if (!this.capturePending && (keyCode == GLFW.GLFW_KEY_ESCAPE || isOpenKey(keyCode, scanCode))) {
                super.close();
            }
            return true;
        }

        if (keyCode == GLFW.GLFW_KEY_ESCAPE) return super.keyPressed(keyCode, scanCode, modifiers);

        boolean typingInField = (searchField != null && searchField.isFocused())
                || (valueEditField != null && valueEditField.isFocused());

        if (typingInField && (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER)) {
            clearTextFieldFocus();
            playSfx(UiSfx.TAP);
            return true;
        }
        if (!typingInField && isOpenKey(keyCode, scanCode)) {
            this.close();
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_LEFT || keyCode == GLFW.GLFW_KEY_RIGHT) {
            if (selectedRule != null && !currentRuleIsBoolean && currentRuleOptions.isEmpty()
                    && (searchField == null || !searchField.isFocused())) {
                stepNumericValue(keyCode == GLFW.GLFW_KEY_RIGHT ? 1 : -1);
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
        if (this.closing) return true;

        if (button == 1) {
            // 写真モード中に背景ボタンを右クリックで写真フォルダを再オープン
            if (!presetMenuOpen && usePhotoBackground
                    && isInside(mouseX, mouseY, presetAreaX, presetSlotsY, presetAreaW, presetSlotsH)) {
                openBackgroundFolder();
                reloadCustomBackgroundIfNeeded();
                playSfx(UiSfx.TAP);
                showPresetStatus("写真フォルダを開きました");
                return true;
            }

            boolean cleared = false;
            boolean clickedValueBox = valueEditField != null && valueEditField.visible
                    && isInside(mouseX, mouseY, editFieldX, editFieldY, editFieldW, editFieldH);
            if (valueEditField != null && (valueEditField.isFocused() || clickedValueBox)) {
                valueEditField.setText("");
                cleared = true;
            }
            if (searchField != null && !searchField.getText().isEmpty()) {
                searchField.setText("");
                this.scrollOffset = 0;
                updateFilteredRules();
                cleared = true;
            }
            clearTextFieldFocus();
            if (cleared) playSfx(UiSfx.BACK);
            return true;
        }

        boolean clickedSearchBox = searchField != null
                && mouseX >= searchField.getX() - 2 && mouseX <= searchField.getX() + searchField.getWidth() + 2
                && mouseY >= 0 && mouseY <= TOP_BAR_HEIGHT;
        boolean clickedSearchIcon = mouseY >= 0 && mouseY <= TOP_BAR_HEIGHT && mouseX >= getSearchIconX() - 2;
        boolean clickedValueBox = valueEditField != null && valueEditField.visible
                && isInside(mouseX, mouseY, editFieldX, editFieldY, editFieldW, editFieldH);

        if (!clickedSearchBox && !clickedSearchIcon && !clickedValueBox) {
            clearTextFieldFocus();
        }

        if (button == 0) {
            if (searchField != null && !searchField.getText().isEmpty()
                    && mouseY >= 0 && mouseY <= TOP_BAR_HEIGHT
                    && mouseX >= getSearchClearX() - 2 && mouseX < getSearchIconX() - 1) {
                searchField.setText("");
                clearTextFieldFocus();
                this.scrollOffset = 0;
                updateFilteredRules();
                playSfx(UiSfx.BACK);
                return true;
            }
            if (isInside(mouseX, mouseY, presetAreaX, presetToggleY, presetAreaW, presetToggleH)) {
                this.presetMenuOpen = !this.presetMenuOpen;
                playSfx(this.presetMenuOpen ? UiSfx.TAP : UiSfx.BACK);
                return true;
            }
            if (presetMenuOpen) {
                int gap = 2;
                int slotW = (presetAreaW - gap * 2) / 3;
                for (int s = 1; s <= 3; s++) {
                    int sx = presetAreaX + (s - 1) * (slotW + gap);
                    int sw = (s == 3) ? (presetAreaX + presetAreaW - sx) : slotW;
                    if (isInside(mouseX, mouseY, sx, presetSlotsY, sw, presetSlotsH)) {
                        this.selectedPresetSlot = s;
                        playSfx(UiSfx.TAP);
                        return true;
                    }
                }
                int actW = (presetAreaW - gap) / 2;
                int applyX = presetAreaX + actW + gap;
                int applyW = presetAreaX + presetAreaW - applyX;
                if (isInside(mouseX, mouseY, presetAreaX, presetActionsY, actW, presetActionsH)) {
                    saveCurrentToPreset(selectedPresetSlot);
                    this.presetMenuOpen = false;
                    return true;
                }
                if (isInside(mouseX, mouseY, applyX, presetActionsY, applyW, presetActionsH)) {
                    applyPresetSlot(selectedPresetSlot);
                    this.presetMenuOpen = false;
                    return true;
                }
            } else if (isInside(mouseX, mouseY, presetAreaX, presetSlotsY, presetAreaW, presetSlotsH)) {
                usePhotoBackground = !usePhotoBackground;
                saveSettingsToDisk();
                playSfx(UiSfx.TOGGLE);
                if (usePhotoBackground) {
                    openBackgroundFolder();
                    reloadCustomBackgroundIfNeeded();
                    lastBgPollMs = System.currentTimeMillis();
                    showPresetStatus("写真フォルダを開きました");
                }
                return true;
            }
            if (isInside(mouseX, mouseY, modeBtnX, modeBtnY, modeBtnW, modeBtnH)) {
                this.permanentMode = !this.permanentMode;
                playSfx(UiSfx.TOGGLE);
                return true;
            }
            if (isInside(mouseX, mouseY, cancelBtnX, cancelBtnY, cancelBtnW, cancelBtnH)) {
                playSfx(UiSfx.BACK);
                this.close();
                return true;
            }
            if (isInside(mouseX, mouseY, saveBtnX, saveBtnY, saveBtnW, saveBtnH)) {
                playSfx(UiSfx.BACK);
                applyChanges();
                this.close();
                return true;
            }
        }

        if (clickedSearchIcon && searchField != null) {
            if (valueEditField != null) valueEditField.setFocused(false);
            this.setFocused(searchField);
            searchField.setFocused(true);
            playSfx(UiSfx.TAP);
            return true;
        }
        if (!currentRuleOptions.isEmpty() && selectedRule != null && button == 0) {
            for (OptionRect rect : optionRects) {
                if (isInside(mouseX, mouseY, rect.x, rect.y, rect.w, rect.h)) {
                    setPendingRuleValue(selectedRule, rect.option);
                    playSfx(UiSfx.TAP);
                    return true;
                }
            }
        }
        if (sliderActive && button == 0
                && mouseX >= sliderX && mouseX <= sliderX + sliderWidth
                && mouseY >= sliderY - 4 && mouseY <= sliderY + SLIDER_HEIGHT + 4) {
            this.draggingSlider = true;
            updateValueFromMouseSlider(mouseX);
            playSfx(UiSfx.TAP);
            return true;
        }

        if (mouseY >= 0 && mouseY <= TOP_BAR_HEIGHT) {
            for (TabRect tr : tabRects) {
                if (mouseX >= tr.x && mouseX < tr.x + tr.w) {
                    if (!tr.name.equals(this.selectedTab)) {
                        this.selectedTab = tr.name;
                        this.scrollOffset = 0;
                        updateFilteredRules();
                        playSfx(UiSfx.TAP);
                    }
                    return true;
                }
            }
        }

        int listBottom = this.height - 6;
        int listWidth = (int) (this.width * 0.62);
        int cardRight = listWidth - 10;

        int contentH = filteredRules.size() * ROW_HEIGHT;
        int viewH = listBottom - CONTENT_TOP;
        if (button == 0 && contentH > viewH && mouseX >= listWidth - 9 && mouseX <= listWidth
                && mouseY >= CONTENT_TOP && mouseY <= listBottom) {
            int trackTop = CONTENT_TOP + 2;
            int trackH = viewH - 4;
            int maxScroll = Math.max(1, contentH - viewH);
            int thumbH = Math.max(18, (int) Math.round((double) trackH * viewH / contentH));
            int thumbY = trackTop + (int) Math.round((double) scrollOffset / maxScroll * (trackH - thumbH));

            this.draggingScrollbar = true;
            if (mouseY >= thumbY && mouseY <= thumbY + thumbH) {
                this.scrollbarDragOffsetY = mouseY - thumbY;
            } else {
                this.scrollbarDragOffsetY = thumbH / 2.0;
                updateScrollFromMouseY(mouseY);
            }
            return true;
        }

        if (mouseX >= 4 && mouseX <= cardRight && mouseY >= CONTENT_TOP && mouseY <= listBottom) {
            int clickedRow = (int) ((mouseY - CONTENT_TOP + scrollOffset) / ROW_HEIGHT);
            if (clickedRow >= 0 && clickedRow < filteredRules.size()) {
                CarpetRule<?> rule = filteredRules.get(clickedRow);
                int resetSepX = cardRight - 19;
                int boxH = ROW_HEIGHT - 2;
                int rowY = CONTENT_TOP + (clickedRow * ROW_HEIGHT) - scrollOffset;

                if (mouseX >= 4 && mouseX <= 20) {
                    toggleRuleFavorite(rule.name());
                    playSfx(isRuleFavorite(rule.name()) ? UiSfx.STAR : UiSfx.BACK);
                    if (TAB_FAVORITES.equals(selectedTab)) updateFilteredRules();
                    return true;
                }
                if (mouseX >= resetSepX && mouseX <= cardRight) {
                    String defVal = RuleHelper.toRuleString(rule.defaultValue());
                    if (defVal.equals(RuleHelper.toRuleString(rule.value()))) pendingChanges.remove(rule.name());
                    else pendingChanges.put(rule.name(), defVal);
                    playSfx(UiSfx.BACK);
                    if (this.selectedRule == rule) {
                        configureControlsForRule(rule);
                        syncValueEditField();
                    }
                    if (TAB_MODIFIED.equals(selectedTab)) updateFilteredRules();
                    return true;
                }

                boolean toggled = false;
                selectRule(rule);

                String currentVal = pendingChanges.getOrDefault(rule.name(), RuleHelper.toRuleString(rule.value()));
                if (isBooleanValue(currentVal)) {
                    int toggleRight = resetSepX - 6;
                    int toggleLeft = toggleRight - TOGGLE_DRAW_W;
                    int toggleTop = rowY + (boxH - TOGGLE_DRAW_H) / 2;
                    int toggleBottom = toggleTop + TOGGLE_DRAW_H;
                    if (mouseX >= toggleLeft - 2 && mouseX <= toggleRight + 2
                            && mouseY >= toggleTop - 2 && mouseY <= toggleBottom + 2) {
                        toggleRuleValue(rule);
                        toggled = true;
                    }
                }
                if (!toggled) {
                    playSfx(UiSfx.TAP);
                }
                return true;
            }
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        if (this.closing) return true;
        if (this.draggingScrollbar && button == 0) {
            updateScrollFromMouseY(mouseY);
            return true;
        }
        if (this.draggingSlider && button == 0) {
            updateValueFromMouseSlider(mouseX);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (this.closing) return true;
        if (this.draggingScrollbar) {
            this.draggingScrollbar = false;
            return true;
        }
        if (this.draggingSlider) {
            this.draggingSlider = false;
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    private void toggleRuleValue(CarpetRule<?> rule) {
        String current = pendingChanges.getOrDefault(rule.name(), RuleHelper.toRuleString(rule.value()));
        String next = null;
        if ("true".equalsIgnoreCase(current.trim())) next = "false";
        else if ("false".equalsIgnoreCase(current.trim())) next = "true";
        if (next != null) {
            if (next.equals(RuleHelper.toRuleString(rule.value()))) pendingChanges.remove(rule.name());
            else pendingChanges.put(rule.name(), next);
            playSfx(UiSfx.TOGGLE);
            configureControlsForRule(rule);
            syncValueEditField();
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (this.closing) return true;
        int listWidth = (int) (this.width * 0.62);
        if (mouseX <= listWidth) {
            int maxScroll = getMaxScrollOffset();
            this.scrollOffset = (int) Math.max(0, Math.min(maxScroll, this.scrollOffset - verticalAmount * 24));
            return true;
        } else if (this.detailMaxScroll > 0) {
            this.detailScrollOffset = (int) Math.max(0, Math.min(this.detailMaxScroll, this.detailScrollOffset - verticalAmount * 16));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
