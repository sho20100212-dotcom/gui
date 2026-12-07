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

    private static final int WHEEL_TEX_SIZE = 256;
    private static final int WHEEL_RING_TEX_SIZE = 48;
    private static final int PICKER_BAR_TEX_W = 160;
    private static final int PICKER_BAR_TEX_H = 24;
    private static final int PICKER_PREV_TEX_W = 96;
    private static final int PICKER_PREV_TEX_H = 44;
    private static final int THUMB_TEX_W = 32;
    private static final int THUMB_TEX_H = 52;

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
    private static final Identifier TEX_COLOR_WHEEL = Identifier.of("carpetgui", "dynamic/color_wheel");
    private static final Identifier TEX_WHEEL_RING = Identifier.of("carpetgui", "dynamic/wheel_ring");
    private static final Identifier TEX_SLIDER_THUMB = Identifier.of("carpetgui", "dynamic/slider_thumb");
    private static final Identifier TEX_PICKER_BRIGHT = Identifier.of("carpetgui", "dynamic/picker_bright");
    private static final Identifier TEX_PICKER_ALPHA = Identifier.of("carpetgui", "dynamic/picker_alpha");
    private static final Identifier TEX_PICKER_PREV_OLD = Identifier.of("carpetgui", "dynamic/picker_prev_old");
    private static final Identifier TEX_PICKER_PREV_NEW = Identifier.of("carpetgui", "dynamic/picker_prev_new");
    private static final Identifier TEX_CUSTOM_BG = Identifier.of("carpetgui", "dynamic/custom_bg");
    private static final Identifier TEX_DISSOLVE = Identifier.of("carpetgui", "dynamic/dissolve_frame");
    private static boolean uiTexturesReady = false;

    // 動的カラーピッカー用テクスチャ
    private static NativeImage pickerBrightImg = null;
    private static NativeImageBackedTexture pickerBrightTex = null;
    private static NativeImage pickerAlphaImg = null;
    private static NativeImageBackedTexture pickerAlphaTex = null;
    private static NativeImage pickerPrevOldImg = null;
    private static NativeImageBackedTexture pickerPrevOldTex = null;
    private static NativeImage pickerPrevNewImg = null;
    private static NativeImageBackedTexture pickerPrevNewTex = null;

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

    // デフォルトカラーパレット
    private static final int BACKDROP_TOP = 0x5206080E;
    private static final int BACKDROP_BOTTOM = 0x8204060A;
    private static final int PHOTO_OVERLAY_TOP = 0x42080C14;
    private static final int PHOTO_OVERLAY_BOTTOM = 0x6A060A10;

    private static final int DEF_TXT_MAIN = 0xFFF5F8FC;
    private static final int DEF_TXT_SUB = 0xFFC6D0DE;
    private static final int DEF_ACCENT_SKY = 0xFF9FD0FF;
    private static final int DEF_ACCENT_GOLD = 0xFFFFD966;
    private static final int DEF_ACCENT_OK = 0xFF6EE7A0;
    private static final int DEF_SURFACE_CARD = 0x76242B37;
    private static final int DEF_BORDER_CARD = 0x9AE8EFF8;
    private static final int ACCENT_OFF = 0xFFFF7B7B;

    private enum ColorSlot {
        TXT_MAIN("メイン", "メイン文字", "colTxtMain", DEF_TXT_MAIN),
        TXT_SUB("サブ", "サブ文字", "colTxtSub", DEF_TXT_SUB),
        ACCENT("アクセント", "アクセント", "colAccent", DEF_ACCENT_SKY),
        FAVORITE("星", "お気に入り・永続", "colFavorite", DEF_ACCENT_GOLD),
        OK("保存/ON", "保存・オン表示", "colOk", DEF_ACCENT_OK),
        SURFACE("ガラス", "ガラス背景", "colSurface", DEF_SURFACE_CARD),
        BORDER("枠線", "ガラス枠線", "colBorder", DEF_BORDER_CARD);

        final String chipLabel;
        final String fullName;
        final String jsonKey;
        final int defaultColor;

        ColorSlot(String chipLabel, String fullName, String jsonKey, int defaultColor) {
            this.chipLabel = chipLabel;
            this.fullName = fullName;
            this.jsonKey = jsonKey;
            this.defaultColor = defaultColor;
        }
    }

    // カスタマイズ可能な現在テーマカラー
    private static final EnumMap<ColorSlot, Integer> THEME_COLORS = new EnumMap<>(ColorSlot.class);

    static {
        for (ColorSlot s : ColorSlot.values()) {
            THEME_COLORS.put(s, s.defaultColor);
        }
    }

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

    // カラーピッカーモーダル用ステート
    private boolean colorPickerOpen = false;
    private ColorSlot activeColorSlot = ColorSlot.TXT_MAIN;
    private final EnumMap<ColorSlot, Integer> pickerBackupColors = new EnumMap<>(ColorSlot.class);
    private float pickerHue = 0.0f;
    private float pickerSat = 0.0f;
    private float pickerVal = 1.0f;
    private float pickerAlpha = 1.0f;
    private boolean draggingWheel = false;
    private boolean draggingBright = false;
    private boolean draggingAlpha = false;
    private TextFieldWidget colorHexField;
    private boolean updatingHexField = false;
    private boolean pickerTexDirty = true;

    private int modalX, modalY, modalW, modalH;
    private int modalCloseX, modalCloseY, modalCloseSize;
    private final List<ChipRect> colorChipRects = new ArrayList<>();
    private int wheelX, wheelY, wheelSize;
    private int prevOldX, prevOldY, prevNewX, prevNewY, prevW, prevH;
    private int hexBoxX, hexBoxY, hexBoxW, hexBoxH;
    private int brightBarX, brightBarY, brightBarW, brightBarH;
    private int alphaBarX, alphaBarY, alphaBarW, alphaBarH;
    private int pickerResetX, pickerResetY, pickerResetW, pickerResetH;
    private int pickerCancelX, pickerCancelY, pickerCancelW, pickerCancelH;
    private int pickerDoneX, pickerDoneY, pickerDoneW, pickerDoneH;

    // 崩壊クローズ演出用ステート（ネイティブ等倍＋タイル最適化）
    private boolean closing = false;
    private boolean capturePending = false;
    private float closeProgress = 0.0f;
    private int dissolveW = 0;
    private int dissolveH = 0;
    private int dissolveTileCols = 0;
    private int dissolveTileRows = 0;
    private
