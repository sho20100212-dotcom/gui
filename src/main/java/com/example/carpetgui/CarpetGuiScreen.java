package com.example.carpetgui;

import carpet.CarpetServer;
import carpet.api.settings.CarpetRule;
import carpet.api.settings.RuleHelper;
import carpet.api.settings.SettingsManager;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.systems.RenderSystem;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.gl.ShaderProgramKeys;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.BuiltBuffer;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.resource.language.I18n;
import net.minecraft.client.sound.OggAudioStream;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.sound.SoundCategory;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import org.joml.Matrix4f;
import org.lwjgl.BufferUtils;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.opengl.GL11;

import javax.imageio.ImageIO;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.DataLine;
import javax.sound.sampled.SourceDataLine;
import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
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
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.Supplier;
import java.util.jar.JarEntry;
import java.util.jar.JarInputStream;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

public class CarpetGuiScreen extends Screen {
    private static final String TAB_FAVORITES = "FAVORITES";
    private static final String TAB_ALL_ID = "ALL";
    private static final String TAB_MODIFIED_ID = "MODIFIED";
    private static final String TAB_PLAYER_ID = "PLAYER";
    private static final String TAB_CCA = "Crystal";
    private static final String TAB_MINITWEAKS = "MiniTweaks";
    private static final int TOP_BAR_HEIGHT = 24;
    private static final int CONTENT_TOP = 28;
    private static final int ROW_HEIGHT = 28;
    private static final int SEARCH_INPUT_W = 54;
    private static final int SEARCH_GAP_FROM_ICON = 14;

    private static final int TOGGLE_DRAW_W = 28, TOGGLE_DRAW_H = 14, TEX_SCALE = 4;
    private static final int TOGGLE_TEX_W = TOGGLE_DRAW_W * TEX_SCALE, TOGGLE_TEX_H = TOGGLE_DRAW_H * TEX_SCALE;
    private static final int KNOB_TEX_SIZE = TOGGLE_DRAW_H * TEX_SCALE;
    private static final int SLIDER_KNOB_TEX_SIZE = 128;
    private static final int STAR_LIST_SIZE = 10, STAR_TAB_SIZE = 11, RESET_DRAW_SIZE = 10;
    private static final int SEARCH_ICON_SIZE = 10, CLEAR_ICON_SIZE = 8, ARROW_ICON_SIZE = 6;
    private static final int ICON_TEX_SIZE = 48, STAR_TEX_SIZE = 128, ROUND_TEX_SIZE = 256, ROUND_TEX_CORNER = 96;
    private static final int WHEEL_TEX_SIZE = 256, WHEEL_RING_TEX_SIZE = 48;
    private static final int PICKER_BAR_TEX_W = 160, PICKER_BAR_TEX_H = 24;
    private static final int THUMB_TEX_W = 32, THUMB_TEX_H = 52;
    private static final int PICKER_ITEM_H = 13;
    private static final int BG_ITEM_H = 14;

    private static final Identifier TEX_TRACK_PILL = Identifier.of("carpetgui", "dynamic/toggle_track_pill");
    private static final Identifier TEX_KNOB = Identifier.of("carpetgui", "dynamic/toggle_knob");
    private static final Identifier TEX_SLIDER_KNOB = Identifier.of("carpetgui", "dynamic/slider_knob");
    private static final Identifier TEX_GLASS_FILL = Identifier.of("carpetgui", "dynamic/glass_fill");
    private static final Identifier TEX_GLASS_BORDER = Identifier.of("carpetgui", "dynamic/glass_border");
    private static final Identifier TEX_GLASS_LIQUID = Identifier.of("carpetgui", "dynamic/glass_liquid");
    private static final Identifier TEX_GLASS_SHADOW = Identifier.of("carpetgui", "dynamic/glass_shadow");
    private static final Identifier TEX_RIPPLE = Identifier.of("carpetgui", "dynamic/ui_ripple");
    private static final int FX_TEX_SIZE = 128;
    private static final Identifier TEX_STAR_OFF = Identifier.of("carpetgui", "dynamic/star_off");
    private static final Identifier TEX_STAR_ON = Identifier.of("carpetgui", "dynamic/star_on");
    private static final Identifier TEX_RESET = Identifier.of("carpetgui", "dynamic/reset_icon");
    private static final Identifier TEX_SEARCH = Identifier.of("carpetgui", "dynamic/search_icon");
    private static final Identifier TEX_CLEAR = Identifier.of("carpetgui", "dynamic/clear_icon");
    private static final Identifier TEX_ARROW_DOWN = Identifier.of("carpetgui", "dynamic/arrow_down");
    private static final Identifier TEX_ARROW_UP = Identifier.of("carpetgui", "dynamic/arrow_up");
    private static final Identifier TEX_TRI_LEFT = Identifier.of("carpetgui", "dynamic/tri_left");
    private static final Identifier TEX_TRI_RIGHT = Identifier.of("carpetgui", "dynamic/tri_right");
    private static final Identifier TEX_COLOR_WHEEL = Identifier.of("carpetgui", "dynamic/color_wheel");
    private static final Identifier TEX_WHEEL_RING = Identifier.of("carpetgui", "dynamic/wheel_ring");
    private static final Identifier TEX_SLIDER_THUMB = Identifier.of("carpetgui", "dynamic/slider_thumb");
    private static final Identifier TEX_PICKER_BRIGHT = Identifier.of("carpetgui", "dynamic/picker_bright");
    private static final Identifier TEX_PICKER_ALPHA = Identifier.of("carpetgui", "dynamic/picker_alpha");
    private static final Identifier TEX_CUSTOM_BG = Identifier.of("carpetgui", "dynamic/custom_bg");
    private static final Identifier TEX_CUSTOM_BG_PREV = Identifier.of("carpetgui", "dynamic/custom_bg_prev");
    private static final Identifier TEX_DISSOLVE = Identifier.of("carpetgui", "dynamic/dissolve_frame");

    private static volatile boolean uiTexturesReady = false;
    private static boolean pickerTexturesReady = false;
    private static final ConcurrentHashMap<Identifier, NativeImage> PREBUILT_UI_IMAGES = new ConcurrentHashMap<>();
    private static NativeImage pickerBrightImg, pickerAlphaImg;
    private static NativeImageBackedTexture pickerBrightTex, pickerAlphaTex;

    private record BgEntry(String key, String displayName, Path file, String resourcePath) {}

    // 言語設定（「ja」または「en」）
    private static String appLang = "ja";
    private static String lastBotName = "Bot";
    private static int lastBotInterval = 20;
    private static int lastBotPerTick = 1;
    private static int playerAfterExecMode = 0; // 0: GUIに戻す, 1: 画面を閉じる, 2: 閉じない
    private static boolean playerSpawnAtLastPos = false;
    private record BotPos(double x, double y, double z, float yaw, float pitch, String dim) {}
    private static final Map<String, BotPos> BOT_LAST_POS = new LinkedHashMap<>();
    private static final int MAX_BOT_HISTORY = 100;
    private static final List<String> RECENT_BOT_NAMES = new ArrayList<>();
    private static final Map<Integer, List<String>> BOT_GROUPS = new LinkedHashMap<>();
    private static boolean ruleDetailForceJa = false;
    private static final String[] SUPPORTED_LANGS = {"ja", "en"};

    // サウンド設定
    private enum SoundPreset {
        GLASS("glass", "ガラス", "Glass"),
        SOFT("soft", "ソフト", "Soft"),
        CLICK("click", "メカニカル", "Click"),
        RETRO("retro", "レトロ", "Retro"),
        CRYSTAL("crystal", "クリスタル", "Crystal"),
        WOOD("wood", "ウッド", "Wood"),
        POP("pop", "ポップ", "Pop"),
        SYNTH("synth", "シンセ", "Synth"),
        CHIME("chime", "チャイム", "Chime"),
        BUBBLE("bubble", "バブル", "Bubble"),
        PIANO("piano", "ピアノ", "Piano"),
        BELL("bell", "ベル", "Bell"),
        CYBER("cyber", "サイバー", "Cyber"),
        BAMBOO("bamboo", "竹", "Bamboo"),
        CUSTOM("custom", "カスタム", "Custom");

        final String id, jaLabel, enLabel;
        SoundPreset(String id, String jaLabel, String enLabel) {
            this.id = id;
            this.jaLabel = jaLabel;
            this.enLabel = enLabel;
        }
        String label() { return trUi(jaLabel, enLabel); }
        static SoundPreset fromId(String s) {
            if (s != null) {
                for (SoundPreset p : values()) if (p.id.equalsIgnoreCase(s.trim())) return p;
            }
            return GLASS;
        }
    }

    private static boolean sfxEnabled = true;
    private static float sfxVolume = 0.85f;
    private static float sfxPitch = 1.0f;
    private static float sfxLength = 1.0f;
    private static SoundPreset sfxPreset = SoundPreset.GLASS;

    private static boolean bgmEnabled = true;
    private static float bgmVolume = 0.45f;
    private static int bgmPlayMode = 0; // 0: 全曲ループ, 1: 1曲リピート, 2: ランダム
    private static boolean bgmCrossfade = true;
    private static boolean bgmKeepPlayingOutsideGui = false;
    private static int uiCloseAnimMode = 0; // 0: ディゾルブ, 1: フェード, 2: オフ
    private static float uiCloseAnimSpeed = 1.0f;
    private static boolean toastEnabled = true;
    // ガラスUIテーマ調整
    private static float uiGlassOpacity = 1.0f;      // 0.25f .. 1.60f
    private static float uiBorderOpacity = 1.0f;     // 0.00f .. 1.60f
    private static float uiCornerRadiusScale = 1.0f; // 0.00f .. 1.80f
    private static float uiFontScale = 1.0f;         // 0.80f .. 1.25f
    private static float uiGlassFeel = 0.50f;        // 0.00f .. 1.00f
    private static float uiRippleStrength = 0.60f;   // 0.00f .. 1.00f
    private static float uiSpotlightStrength = 0.55f;// 0.00f .. 1.00f
    private static float uiModalGlassOpacity = 1.00f;// 0.25f .. 1.60f (settings modal only)
    private static String selectedBgmKey = "";
    private static final List<String> AVAILABLE_BGMS = new ArrayList<>();

    // 「設定」モーダル内のタブ定義
    private enum SettingsTab {
        COLOR("カラー", "Color"),
        THEME("テーマ", "Theme"),
        LANG("言語", "Lang"),
        SOUND("サウンド", "Sound"),
        BG("背景", "BG"),
        BGM("BGM", "BGM"),
        OTHER("その他", "Other");

        final String jaLabel, enLabel;
        SettingsTab(String jaLabel, String enLabel) {
            this.jaLabel = jaLabel;
            this.enLabel = enLabel;
        }
        String label() { return trUi(jaLabel, enLabel); }
    }

    private record SettingsTabRect(SettingsTab tab, int x, int y, int w, int h) {}
    private record SoundPresetRect(SoundPreset preset, int x, int y, int w, int h) {}

    private static final int CUSTOM_BG_MAX_DIM = 1920;
    private static boolean usePhotoBackground = true, settingsLoaded = false, customBgAvailable = false;
    private static String selectedBgKey = "";
    private static float bgBlur = 0.0f, bgDim = 1.0f, bgBrightness = 1.0f;
    private static boolean bgRandom = false;
    private static int bgSlideshowSec = 0;
    private static long bgSlideshowLastSwitchMs = 0L;
    private static float bgCrossfadeAlpha = 1.0f;
    private static volatile boolean prefetchingAsync = false;
    private static volatile int[] prefetchedBgPixels = null;
    private static volatile int prefetchedBgW = 0, prefetchedBgH = 0;
    private static volatile String prefetchedBgKey = null;
    private static volatile Path prefetchedBgPath = null;
    private static volatile String prefetchedBgRes = null;
    private static volatile long prefetchedBgLastMod = -1L;
    private static int customBgW = 0, customBgH = 0, customBgRawW = 0, customBgRawH = 0;
    private static int[] customBgRawPixels = null;
    private static NativeImage customBgImg = null;
    private static NativeImageBackedTexture customBgTex = null;
    private static int customBgPrevW = 0, customBgPrevH = 0;
    private static NativeImage customBgPrevImg = null;
    private static NativeImageBackedTexture customBgPrevTex = null;
    private static float appliedBgBlur = -1.0f;
    private static long lastBgBlurUpdateMs = 0L;
    private static volatile boolean bgLoadingAsync = false;
    private static volatile String bgLoadingKey = null;
    private static volatile int[] pendingBgPixels = null;
    private static volatile int pendingBgW = 0, pendingBgH = 0;
    private static volatile String pendingBgKey = null;
    private static volatile Path pendingBgPath = null;
    private static volatile String pendingBgRes = null;
    private static volatile long pendingBgLastMod = -1L;
    private static String customBgSourceKey = null;
    private static Path customBgSourcePath = null;
    private static String customBgResourcePath = null;
    private static long customBgLastModified = -1L;
    private static final List<BgEntry> AVAILABLE_BACKGROUNDS = new ArrayList<>();
    private long lastBgPollMs = 0L;

    private static volatile long suppressGameMsgUntilMs = 0L;
    private static boolean chatFilterRegistered = false;
    private static final float CLOSE_DURATION_SEC = 0.58f;
    private static final int MAX_SHARDS = 180, DISSOLVE_TILE_SIZE = 16, DISSOLVE_MAX_DIM = 2560;

    // 固定色（詳細パネル・検索欄・星・トグル・変更済み枠線等の標準表示色）
    private static final int FIX_TXT_MAIN = 0xFFF5F8FC;
    private static final int FIX_TXT_SUB = 0xFFC6D0DE;
    private static final int FIX_TXT_DIM = 0xFF8C98AA;
    private static final int FIX_SKY = 0xFF9FD0FF;
    private static final int FIX_STAR_ON = 0xFFFFD966;
    private static final int FIX_STAR_OFF = 0xFF8C98AA;
    private static final int FIX_TOGGLE_ON = 0xE034C759;
    private static final int FIX_TOGGLE_OFF = 0x98D2D8E0;
    private static final int FIX_TOGGLE_KNOB = 0xFFFFFFFF;
    private static final int FIX_MODIFIED_BORDER = 0xFFFFDF80;

    // 15項目に厳選したカラー設定
    private enum ColorSlot {
        RULE_JP("ルール名 (日本語)", "Rule Name (JP)", "colRuleJp", "colTxtMain", 0xFFF5F8FC),
        RULE_EN("ルール名 (英語ID)", "Rule Name (ID)", "colRuleEn", "colTxtSub", 0xFFC6D0DE),
        TAB_TEXT("タブ文字 (通常)", "Tab Text", "colTabText", "colTxtSub", 0xFFC6D0DE),
        TAB_TEXT_ACTIVE("タブ文字 (選択中)", "Tab Text (Active)", "colTabTextActive", "colTxtMain", 0xFFF5F8FC),
        TAB_BAR_BG("タブバー背景", "Tab Bar BG", "colTabBarBg", null, 0x5A161C26),
        TAB_ACTIVE_BG("選択タブ背景", "Active Tab BG", "colTabActiveBg", "colCardActiveBg", 0xA62B4568),
        TAB_ACTIVE_BORDER("選択タブ枠線・下線", "Active Tab Border", "colTabActiveBorder", null, 0xFF7CC4FF),
        RESET_ICON("リセットアイコン", "Reset Icon", "colResetIcon", null, 0xFFC6D0DE),
        CARD_BG("カード背景", "Card BG", "colCardBg", "colSurface", 0x76242B37),
        CARD_ACTIVE_BG("選択カード背景", "Selected Card BG", "colCardActiveBg", null, 0xA62B4568),
        CARD_ACTIVE_BORDER("選択カード枠線", "Selected Card Border", "colCardActiveBorder", null, 0xFF7CC4FF),
        BORDER("通常枠線", "Border", "colBorder", null, 0x9AE8EFF8),
        BOTTOM_BTN_TEXT("右下ボタン (文字)", "Bottom Btn Text", "colBottomBtnText", "colBtnText", 0xFFF5F8FC),
        BOTTOM_BTN_BG("右下ボタン (背景)", "Bottom Btn BG", "colBottomBtnBg", "colBtnBg", 0x84262E3C),
        SEARCH_TEXT("検索文字", "Search Text", "colSearchText", null, 0xFFF5F8FC),
        EMPTY_TEXT("該当なし文字", "Empty Msg Text", "colEmptyText", null, 0xFFFFFFFF),
        DETAIL_BG("詳細パネル背景", "Detail Panel BG", "colDetailBg", null, 0x761D232D),
        DETAIL_TITLE("詳細タイトル", "Detail Title", "colDetailTitle", null, 0xFFF5F8FC),
        DETAIL_TAG("詳細デフォルト/元", "Detail Tag/Default", "colDetailTag", null, 0xFF9FD0FF),
        DETAIL_DESC("詳細説明文", "Detail Description", "colDetailDesc", null, 0xFFC6D0DE),
        MINI_BGM_BG("ミニBGM 背景", "Mini BGM BG", "colMiniBgmBg", null, 0x6E141B26),
        MINI_BGM_BORDER("ミニBGM 枠線", "Mini BGM Border", "colMiniBgmBorder", null, 0x68DCE8F8),
        MINI_BGM_TEXT("ミニBGM 曲名", "Mini BGM Title", "colMiniBgmText", null, 0xFFDCE6F4),
        MINI_BGM_BAR("ミニBGM 進捗バー", "Mini BGM Progress", "colMiniBgmBar", null, 0xCC6EE7A0),
        MINI_BGM_ICON("ミニBGM 操作アイコン", "Mini BGM Icons", "colMiniBgmIcon", null, 0xFF9FD0FF),
        BG_OVERLAY("背景暗幕", "Backdrop Tint", "colBgOverlay", null, 0x6A060A10),
        CURSOR_TRAIL("追尾線", "Cursor Trail", "colCursorTrail", null, 0xFF7CC4FF),
        SLIDER_FILL("スライドバー", "Slider Bar", "colSliderFill", null, 0xCC7CC4FF);

        final String jaLabel, enLabel, jsonKey, legacyKey;
        final int defaultColor;

        ColorSlot(String jaLabel, String enLabel, String jsonKey, String legacyKey, int defaultColor) {
            this.jaLabel = jaLabel;
            this.enLabel = enLabel;
            this.jsonKey = jsonKey;
            this.legacyKey = legacyKey;
            this.defaultColor = defaultColor;
        }

        String label() { return trUi(jaLabel, enLabel); }
    }

    private static final EnumMap<ColorSlot, Integer> THEME_COLORS = new EnumMap<>(ColorSlot.class);
    static {
        for (ColorSlot s : ColorSlot.values()) THEME_COLORS.put(s, s.defaultColor);
    }

    private static final Set<String> GLOBAL_FAVORITES = new LinkedHashSet<>();
    private static boolean favoritesLoaded = false;
    private static final Map<Integer, Map<String, String>> GLOBAL_PRESETS = new LinkedHashMap<>();
    private static boolean presetsLoaded = false;

    private static final Map<String, String> MOD_DESC_JA = new ConcurrentHashMap<>(), MOD_DESC_EN = new ConcurrentHashMap<>(), MOD_DESC_ZH = new ConcurrentHashMap<>();
    private static final Map<String, List<String>> MOD_EXTRA_JA = new ConcurrentHashMap<>(), MOD_EXTRA_EN = new ConcurrentHashMap<>(), MOD_EXTRA_ZH = new ConcurrentHashMap<>();
    private static final Map<String, String> MINITWEAKS_JA_NAMES = new HashMap<>();
    static {
        Object[][] miniJa = {
            {"allChargedCreeperHeadsDrop", "帯電クリーパーによる全モブ頭ドロップ", "帯電クリーパーの爆発で倒したすべてのモブが頭をドロップするようになります（通常は1体のみ）。", null},
            {"commandSeed", "/seed コマンド実行権限", "/seed コマンドを使用するために必要な権限レベルを設定します。", new String[]{"サーバー側でのみ有効", "ops/2: OPのみ、true/0: 全員使用可能"}},
            {"deathItemsDespawnMinutes", "死亡時ドロップアイテム消滅時間（分）", "プレイヤー死亡時にドロップしたアイテムが消滅するまでの時間（分）を設定します。", new String[]{"-1 で無制限、0 で即時消滅、最大値 32"}},
            {"disableBlazeFire", "ブレイズの火球による着火無効化", "ブレイズの火球によって発生する炎を無効化します。", null},
            {"disableGhastFire", "ガストの火球による着火無効化", "ガストの火球によって発生する炎を無効化します。", null},
            {"dispensersBucketMobs", "ディスペンサーでモブをバケツ回収", "ディスペンサーでバケツ回収可能なモブをすくえるようにします。", null},
            {"dispensersCureVillagers", "ディスペンサーで村人ゾンビ治療", "ディスペンサーから弱体化状態の村人ゾンビへ金のリンゴを与えて治療できるようにします。", new String[]{"注意: 噂はプレイヤー固有のため、ディスペンサー治療では取引価格が下がりません"}},
            {"dispensersDuplicateAllays", "ディスペンサーでアレイ増殖", "ディスペンサーから踊っているアレイへアメジストの欠片を与えて増殖できるようにします。", null},
            {"dispensersDyeMobs", "ディスペンサーでモブ染色", "ディスペンサーで羊を染色できるようにします（dyeableShulkers 有効時はシュルカーも対象）。", null},
            {"dispensersNameMobs", "ディスペンサーでモブに名札付与", "ディスペンサーでモブに名札を使用できるようにします。", null},
            {"dispensersRepairGolems", "ディスペンサーでアイアンゴーレム修復", "ディスペンサーから鉄インゴットでアイアンゴーレムを修復できるようにします。", null},
            {"dragonBlockDamage", "エンダードラゴンのブロック破壊設定", "mobGriefing ゲームルールに関わらず、エンダードラゴンのブロック破壊挙動を設定します。", new String[]{"default: 標準の破壊挙動", "none: ブロックを破壊しない", "break: 破壊したブロックをドロップする", "destroy: 破壊したブロックを消滅させる"}},
            {"dyeableShearedSheep", "毛刈り後の羊を染色可能化", "毛を刈った後の羊も染色できるようにします。", null},
            {"dyeableShulkers", "シュルカー染色可能化", "シュルカーを染料で染色できるようにします。", new String[]{"水入り瓶を使うと元の色に戻せます"}},
            {"echoShardsEnableShriekers", "残響の欠片でスカルクシュリーカー有効化", "スカルクシュリーカーに残響の欠片を使うとウォーデンを召喚可能にできます。", null},
            {"fasterOxidation", "水接触時の銅の酸化高速化", "水に触れているブロックの酸化速度が大幅に速くなります。", null},
            {"infinityMendingStacking", "弓の無限と修繕の併用", "1.9〜1.11 のように弓へ「無限」と「修繕」を同時に付与できるようにします。", null},
            {"lightningGlowifiesSquids", "落雷でイカを発光イカ化", "落雷を受けたイカがヒカリイカに変化します。", null},
            {"maxPlayerXpDrop", "プレイヤー死亡時の最大ドロップ経験値", "プレイヤーが死亡した際にドロップする経験値の最大量を設定します。", null},
            {"mobItemPickup", "モブのアイテム拾得率固定", "モブのスポーン時のランダムなアイテム拾得確率を上書きします。", new String[]{"ゾンビ系およびスケルトン系モブのみ対象", "default: 標準の確率を使用", "always: 必ずアイテムを拾う", "never: アイテムを拾わない"}},
            {"mobsDropNametag", "名前付きモブの名札ドロップ", "名前が付いたモブが死亡時に名札をドロップするようになります。", new String[]{"注意: 名札以外で名前が付いたモブもドロップします", "環境によっては名札の増殖に利用される場合があります"}},
            {"moveableWaterloggedBlocks", "含水ブロックのピストン移動時維持", "ピストンで動かしてもブロックの含水状態が維持されます。", null},
            {"noCreeperBlockBreaking", "クリーパー爆発のブロック破壊無効化", "クリーパーの爆発によるブロック破壊を無効化します。", null},
            {"noFeatherFallingTrample", "落下軽減ブーツで耕地踏み荒らし防止", "落下軽減エンチャント付きのブーツを履いていると耕地を踏み荒らさなくなります。", null},
            {"noGhastBlockBreaking", "ガスト火球のブロック破壊無効化", "ガストの火球爆発によるブロック破壊を無効化します。", null},
            {"noRepairCost", "金床の累積修繕コスト無効化", "金床を繰り返し使用した際の累積修理コスト増加を無効化します。", null},
            {"noSnowGolemMelting", "暑いバイオームでのスノーゴーレム融解防止", "暑いバイオームでもスノーゴーレムが溶けないようにします。", null},
            {"noVillagerWitchConversion", "落雷による村人のウィッチ化防止", "村人が落雷を受けてもウィッチに変化しないようにします。", null},
            {"phantomSpawningTime", "ファントム出現開始時間（tick）", "ファントムが出現判定を開始するまでの経過時間（tick）を設定します。", null},
            {"protectionStacking", "防具の複数保護エンチャント併用", "1.14〜1.14.2 のように同じ防具へ複数の保護系エンチャントを併用できるようにします。", null},
            {"quickHarvesting", "クワ右クリックで即時収穫＆植え直し", "クワで作物を右クリックすると収穫と植え直しを同時に行います。", null},
            {"removableCurses", "砥石・クラフトで呪いエンチャント除去", "砥石や修繕クラフトで呪いのエンチャントも除去できるようにします。", null},
            {"renewableDragonEgg", "ドラゴンの卵の再生成", "エンダードラゴン討伐時に毎回ポータル上へドラゴンの卵が生成されるようになります。", null},
            {"renewableRawOres", "金床落下で金属ブロックを原石ブロック化", "鉄・金・銅ブロックの上に金床が落下すると原石ブロックに変化します。", null},
            {"shaveSnowLayers", "シャベル右クリックで積雪を1層ずつ削る", "シャベルで積雪を右クリックすると1層ずつ削れるようになります。", null},
            {"slimeLooting", "ドロップ増加によるスライム分裂数増加", "ドロップ増加付きで大型スライムを倒すと分裂する小型スライムが増えます。", new String[]{"ドロップ増加レベルに応じて追加スポーン数が増加（Lv3で最大+3体）"}},
            {"vexesNerf", "エヴォーカー死亡後にヴェックス消滅", "召喚元のエヴォーカーが倒されるとヴェックスが徐々にダメージを受けて消滅します。", null},
            {"villagersAlwaysConvert", "難易度問わず村人のゾンビ化100%", "ピースフル以外のイージー・ノーマル難易度でも村人がゾンビに倒されると確実に村人ゾンビになります。", null},
            {"villagersExplodeBeds", "村人がネザー/エンドでベッド爆破", "ネザーやエンドで村人がベッドを使おうとするとプレイヤー同様に爆発します。", new String[]{"製作者メモ: 「なぜ？」特に理由はなく面白いと思ったから"}}
        };
        for (Object[] entry : miniJa) {
            String key = ((String) entry[0]).toLowerCase(Locale.ROOT);
            MINITWEAKS_JA_NAMES.put(key, (String) entry[1]);
            MOD_DESC_JA.putIfAbsent(key, (String) entry[2]);
            String[] extras = (String[]) entry[3];
            if (extras != null && extras.length > 0) {
                MOD_EXTRA_JA.putIfAbsent(key, Arrays.asList(extras));
            }
        }
    }
    private static volatile boolean modLangsStarted = false;

    private final List<String> tabs = new ArrayList<>();
    private final List<TabRect> tabRects = new ArrayList<>();
    private String selectedTab = TAB_ALL_ID;

    private final List<CarpetRule<?>> allRules = new ArrayList<>();
    private final Map<CarpetRule<?>, String> ruleSources = new IdentityHashMap<>();
    private final Set<CarpetRule<?>> ccaRules = Collections.newSetFromMap(new IdentityHashMap<>());
    private final Set<CarpetRule<?>> miniTweaksRules = Collections.newSetFromMap(new IdentityHashMap<>());
    private List<CarpetRule<?>> filteredRules = new ArrayList<>();
    private CarpetRule<?> selectedRule = null;

    private final Map<String, String> pendingChanges = new LinkedHashMap<>();
    private final Map<String, String> committedChanges = new LinkedHashMap<>();

    private String getEffectiveRuleValue(CarpetRule<?> rule) {
        String v = pendingChanges.get(rule.name());
        if (v != null) return v;
        if (this.closing) {
            v = committedChanges.get(rule.name());
            if (v != null) return v;
        }
        return RuleHelper.toRuleString(rule.value());
    }
    private boolean permanentMode = true;
    private final Map<String, Float> knobAnim = new HashMap<>();
    private final Map<String, String> cachedJpNames = new HashMap<>();
    private final Map<Long, String> cachedRuleTrim = new HashMap<>();
    private String cachedTrimLang = "";
    private CarpetRule<?> cachedDetailRule = null;
    private int cachedDetailW = -1;
    private String cachedDetailLang = "";
    private List<String> cachedTitleLines = Collections.emptyList(), cachedDescLines = Collections.emptyList();
    private String cachedDetailTag = "";
    private long lastTimeNs = 0L;
    private float dt = 0.016f;

    private int scrollOffset = 0, detailScrollOffset = 0, detailMaxScroll = 0;
    private boolean draggingScrollbar = false, draggingTabs = false;
    private double scrollbarDragOffsetY = 0.0;

    private TextFieldWidget searchField, valueEditField, colorHexField, bgSlideField, playerNameField;
    private boolean updatingValueField = false, updatingHexField = false;

    private boolean currentRuleIsBoolean = false;
    private List<String> currentRuleOptions = new ArrayList<>();
    private final List<OptionRect> optionRects = new ArrayList<>();

    private boolean sliderActive = false, draggingSlider = false, sliderIsFloat = false;
    private double sliderMin = 0.0, sliderMax = 100.0;
    private int sliderX = 0, sliderY = 0, sliderWidth = 100;
    private static final int SLIDER_HEIGHT = 6;

    private int rightPanelX = 0, rightPanelWidth = 100;
    private int editFieldX = 0, editFieldY = 0, editFieldW = 100, editFieldH = 14;
    private int modeBtnX, modeBtnY, modeBtnW, modeBtnH;
    private int cancelBtnX, cancelBtnY, cancelBtnW, cancelBtnH;
    private int saveBtnX, saveBtnY, saveBtnW, saveBtnH;

    private boolean presetMenuOpen = false;
    private int selectedPresetSlot = 1;
    private int presetAreaX, presetAreaW, presetToggleY, presetToggleH, presetSlotsY, presetSlotsH, presetActionsY, presetActionsH;
    private String presetStatusKey = "";
    private int presetStatusSlot = 1, presetStatusCount = 0;
    private long presetStatusExpireMs = 0L;

    // 「設定」モーダル（カラー / 言語 / サウンド）
    private boolean settingsModalOpen = false;
    private SettingsTab activeSettingsTab = SettingsTab.COLOR;
    private final List<SettingsTabRect> settingsTabRects = new ArrayList<>();
    private final EnumMap<ColorSlot, Integer> pickerBackupColors = new EnumMap<>(ColorSlot.class);
    private ColorSlot activeColorSlot = ColorSlot.RULE_JP;
    private float pickerHue = 0f, pickerSat = 0f, pickerVal = 1f, pickerAlpha = 1f;
    private boolean draggingWheel = false, draggingBright = false, draggingAlpha = false, draggingPickerListBar = false;
    private boolean draggingModal = false;
    private int modalOffsetX = 0, modalOffsetY = 0;
    private double modalDragGrabX = 0.0, modalDragGrabY = 0.0;
    private double pickerListBarDragOffY = 0.0;
    private int pickerListScroll = 0;
    private boolean pickerTexDirty = true;
    private Integer copiedColorArgb = null;
    private long copyFeedbackUntilMs = 0L;
    private long blinkStartMs = 0L;
    private final List<SwatchRect> usedSwatchRects = new ArrayList<>();

    // 言語タブ用ボタン矩形
    private int langRowX, langRowY, langRowW, langRowH, langPrevX, langNextX, langArrowY, langArrowSz, langValCenterX;
    private int langDetailRowY, langDetailArrowY, langDetailPrevX, langDetailNextX, langDetailValCenterX;
    private int otherPlayerRowY, otherPlayerArrowY, otherPlayerPrevX, otherPlayerNextX, otherPlayerValCenterX;
    private int otherAnimRowY, otherAnimArrowY, otherAnimPrevX, otherAnimNextX, otherAnimValCenterX;
    private int otherSpeedBarX, otherSpeedBarY, otherSpeedBarW, otherSpeedBarH, otherSpeedRstX, otherSpeedRstY;
    private int otherSubModeRowY, otherSubModeArrowY, otherSubModePrevX, otherSubModeNextX, otherSubModeValCenterX;
    private int otherSubWidthBarX, otherSubWidthBarY, otherSubWidthBarW, otherSubWidthBarH, otherSubWidthRstX, otherSubWidthRstY;
    private int otherSubThroughBtnX, otherSubThroughBtnY, otherSubThroughBtnW, otherSubThroughBtnH;
    private int otherPortalKeepBtnX, otherPortalKeepBtnY, otherPortalKeepBtnW, otherPortalKeepBtnH;
    private int otherToastBtnX, otherToastBtnY, otherToastBtnW, otherToastBtnH;
    private int otherResetBtnX, otherResetBtnY, otherResetBtnW, otherResetBtnH;
    private int otherDoneBtnX, otherDoneBtnY, otherDoneBtnW, otherDoneBtnH;
    private boolean draggingUiSpeed = false, draggingSubchunkWidth = false;
    private boolean draggingThemeGlass = false, draggingThemeBorder = false, draggingThemeRadius = false, draggingThemeFont = false, draggingThemeFeel = false, draggingThemeRipple = false, draggingThemeSpot = false, draggingThemeModalOp = false;
    private int themeGlassBarX, themeGlassBarY, themeGlassBarW, themeGlassBarH, themeGlassRstX, themeGlassRstY;
    private int themeBorderBarX, themeBorderBarY, themeBorderBarW, themeBorderBarH, themeBorderRstX, themeBorderRstY;
    private int themeRadiusBarX, themeRadiusBarY, themeRadiusBarW, themeRadiusBarH, themeRadiusRstX, themeRadiusRstY;
    private int themeFontBarX, themeFontBarY, themeFontBarW, themeFontBarH, themeFontRstX, themeFontRstY;
    private int themeFeelBarX, themeFeelBarY, themeFeelBarW, themeFeelBarH, themeFeelRstX, themeFeelRstY;
    private int themeRippleBarX, themeRippleBarY, themeRippleBarW, themeRippleBarH, themeRippleRstX, themeRippleRstY;
    private int themeSpotBarX, themeSpotBarY, themeSpotBarW, themeSpotBarH, themeSpotRstX, themeSpotRstY;
    private int themeModalOpBarX, themeModalOpBarY, themeModalOpBarW, themeModalOpBarH, themeModalOpRstX, themeModalOpRstY;
    private record RippleEntry(float x, float y, long createdMs, long durationMs) {}
    private final List<RippleEntry> activeRipples = new ArrayList<>();
    private record TrailPoint(float x, float y, long createdMs) {}
    private final List<TrailPoint> cursorTrail = new ArrayList<>();
    private float trailSmoothX = Float.NaN, trailSmoothY = Float.NaN;
    private long trailLastNano = 0L;
    private int themeResetBtnX, themeResetBtnY, themeResetBtnW, themeResetBtnH;
    private int themeCloseBtnX, themeCloseBtnY, themeCloseBtnW, themeCloseBtnH;
    private record ToastEntry(String text, int accentCol, long createdMs, long durationMs) {}
    private final List<ToastEntry> activeToasts = new ArrayList<>();
    private int langCloseBtnX, langCloseBtnY, langCloseBtnW, langCloseBtnH;

    // サウンドタブ用矩形＆ドラッグ状態
    private int sndToggleBtnX, sndToggleBtnY, sndToggleBtnW, sndToggleBtnH;
    private int sndVolBarX, sndVolBarY, sndVolBarW, sndVolBarH;
    private int sndPitchBarX, sndPitchBarY, sndPitchBarW, sndPitchBarH;
    private int sndLenBarX, sndLenBarY, sndLenBarW, sndLenBarH;
    private int sndFolderBtnX, sndFolderBtnY, sndFolderBtnW, sndFolderBtnH;
    private int sndResetBtnX, sndResetBtnY, sndResetBtnW, sndResetBtnH;
    private int sndDoneBtnX, sndDoneBtnY, sndDoneBtnW, sndDoneBtnH;
    private final List<SoundPresetRect> sndPresetRects = new ArrayList<>();
    private boolean draggingSndVol = false, draggingSndPitch = false, draggingSndLen = false;
    private int bgmToggleBtnX, bgmToggleBtnY, bgmToggleBtnW, bgmToggleBtnH;
    private int bgmVolBarX, bgmVolBarY, bgmVolBarW, bgmVolBarH;
    private int bgmPauseBtnX, bgmPauseBtnY, bgmPauseBtnW, bgmPauseBtnH;
    private int bgmSeekBarX, bgmSeekBarY, bgmSeekBarW, bgmSeekBarH;
    private int bgmRowX, bgmRowW, bgmRowH, bgmArrowSz;
    private int bgmTrackRowY, bgmTrackPrevX, bgmTrackNextX, bgmTrackArrowY, bgmTrackValCenterX;
    private int bgmModeRowY, bgmModePrevX, bgmModeNextX, bgmModeArrowY, bgmModeValCenterX;
    private int bgmFadeRowY, bgmFadePrevX, bgmFadeNextX, bgmFadeArrowY, bgmFadeValCenterX;
    private int bgmPersistRowY, bgmPersistPrevX, bgmPersistNextX, bgmPersistArrowY, bgmPersistValCenterX;
    private int bgmFolderBtnX, bgmFolderBtnY, bgmFolderBtnW, bgmFolderBtnH;
    private int bgmNextBtnX, bgmNextBtnY, bgmNextBtnW, bgmNextBtnH;
    private int bgmDoneBtnX, bgmDoneBtnY, bgmDoneBtnW, bgmDoneBtnH;
    private boolean draggingBgmVol = false;
    private boolean draggingBgmSeek = false;
    private boolean draggingMiniBgmSeek = false;
    private boolean bgmTrackPickerOpen = false;
    private int bgmTrackPickerScroll = 0;
    private boolean zenMode = false;
    private float zenFade = 0f;
    private long zenEnteredAtMs = 0L;
    private boolean draggingZenBgmSeek = false;
    private int zenExitBtnX, zenExitBtnY, zenExitBtnW, zenExitBtnH;
    private int zenBgBtnX, zenBgBtnY, zenBgBtnW, zenBgBtnH;
    private static final Identifier TEX_ZEN_CLOCK = Identifier.of("carpetgui", "ui/zen_clock_digits");
    private static NativeImageBackedTexture zenClockTex = null;
    private static final int ZEN_CELL_W = 56, ZEN_CELL_H = 88, ZEN_GLYPH_COUNT = 11;
    private static final float[] ZEN_GLYPH_ADV = new float[ZEN_GLYPH_COUNT];
    private int zenBgmPrevX, zenBgmPlayX, zenBgmNextX, zenBgmBarX, zenBgmBarY, zenBgmBarW, zenBgmPillY, zenBgmPillH;
    private static final DateTimeFormatter ZEN_TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter ZEN_SEC_FMT = DateTimeFormatter.ofPattern("ss");
    private static final DateTimeFormatter ZEN_DATE_JA_FMT = DateTimeFormatter.ofPattern("yyyy/MM/dd (E)", Locale.JAPANESE);
    private static final DateTimeFormatter ZEN_DATE_EN_FMT = DateTimeFormatter.ofPattern("EEE, dd MMM yyyy", Locale.ENGLISH);

    // 背景タブ用矩形＆ドラッグ状態
    private int bgBlurBarX, bgBlurBarY, bgBlurBarW, bgBlurBarH, bgBlurRstX, bgBlurRstY;
    private int bgDimBarX, bgDimBarY, bgDimBarW, bgDimBarH, bgDimRstX, bgDimRstY;
    private int bgBrightBarX, bgBrightBarY, bgBrightBarW, bgBrightBarH, bgBrightRstX, bgBrightRstY;
    private int bgSlideBarX, bgSlideBarY, bgSlideBarW, bgSlideBarH, bgSlideBoxX, bgSlideBoxY, bgSlideBoxW, bgSlideBoxH, bgSlideRstX, bgSlideRstY;
    private static final int BG_RST_BTN_SIZE = 11;
    private int bgTabRandBtnX, bgTabRandBtnY, bgTabRandBtnW, bgTabRandBtnH;
    private int bgTabDoneBtnX, bgTabDoneBtnY, bgTabDoneBtnW, bgTabDoneBtnH;
    private boolean draggingBgBlur = false, draggingBgDim = false, draggingBgBright = false, draggingBgSlide = false;

    private int modalX, modalY, modalW, modalH, modalCloseX, modalCloseY, modalCloseSize;
    private int pickerListX, pickerListY, pickerListW, pickerListH;
    private int wheelX, wheelY, wheelSize, usedLabelY, usedSwatchesY;
    private int previewBoxX, previewBoxY, previewBoxW, previewBoxH;
    private int hexBoxX, hexBoxY, hexBoxW, hexBoxH;
    private int brightBarX, brightBarY, brightBarW, brightBarH;
    private int alphaBarX, alphaBarY, alphaBarW, alphaBarH;
    private int copyBtnX, copyBtnY, copyBtnW, copyBtnH;
    private int pasteBtnX, pasteBtnY, pasteBtnW, pasteBtnH;
    private int pickerResetAllX, pickerResetAllY, pickerResetAllW, pickerResetAllH;
    private int pickerCancelX, pickerCancelY, pickerCancelW, pickerCancelH;
    private int pickerDoneX, pickerDoneY, pickerDoneW, pickerDoneH;

    // Player (Bot) モーダル
    private boolean playerModalOpen = false, draggingPlayerModal = false, playerHistoryOpen = false;
    private int playerHistBtnX, playerHistBtnY, playerHistBtnW, playerHistBtnH;
    private int playerHistListX, playerHistListY, playerHistListW, playerHistListH, playerHistScroll = 0;
    private final Set<String> selectedHistoryBots = new LinkedHashSet<>();
    private int playerHistSelAllX, playerHistSelAllY, playerHistSelAllW, playerHistSelAllH;
    private int playerHistPosX, playerHistPosW, playerHistSpawnX, playerHistSpawnW;
    private int selectedBotGroupSlot = 1, playerHistGrpY, playerHistGrpH, playerHistSaveX, playerHistSaveW, playerHistKillX, playerHistKillW;
    private final int[] playerHistGrpX = new int[3], playerHistGrpW = new int[3];
    private int playerModalX, playerModalY, playerModalW, playerModalH, playerModalOffX = 0, playerModalOffY = 0;
    private int playerCloseX, playerCloseY, playerCloseSz;
    private int playerInputX, playerInputY, playerInputW, playerInputH;
    private int playerSpawnX, playerSpawnY, playerSpawnW, playerSpawnH;
    private int playerKillX, playerKillY, playerKillW, playerKillH;
    private int playerKillAllX, playerKillAllY, playerKillAllW, playerKillAllH;
    private int playerStopX, playerStopY, playerStopW, playerStopH;
    private int playerTpHereX, playerTpHereY, playerTpHereW, playerTpHereH, playerTpToX, playerTpToY, playerTpToW, playerTpToH;
    private int playerSpawnPosRowY, playerSpawnPosPrevX, playerSpawnPosNextX, playerSpawnPosArrowY, playerSpawnPosValCenterX;
    private int playerAtkRowY, playerAtkPrevX, playerAtkNextX, playerAtkArrowY, playerAtkValCenterX;
    private int playerUseRowY, playerUsePrevX, playerUseNextX, playerUseArrowY, playerUseValCenterX;
    private int playerTickBarX, playerTickBarY, playerTickBarW, playerTickBarH, playerTickRstX, playerTickRstY;
    private int playerRowX, playerRowW, playerRowH, playerArrowSz;
    private int playerChipY, playerChipH;
    private int playerExecX, playerExecY, playerExecW, playerExecH;
    private boolean draggingPlayerTick = false;
    private String playerAttackMode = "continuous";
    private String playerUseMode = "continuous";
    private String selectedPlayerAction = "spawn";
    private double playerDragGrabX, playerDragGrabY;

    // 背景写真選択モーダル
    private boolean bgPickerOpen = false;
    private int bgListScroll = 0;
    private boolean draggingBgListBar = false, draggingBgModal = false;
    private double bgListBarDragOffY = 0.0;
    private int bgModalOffsetX = 0, bgModalOffsetY = 0;
    private double bgModalGrabX = 0.0, bgModalGrabY = 0.0;
    private int bgModalX, bgModalY, bgModalW, bgModalH;
    private int bgCloseX, bgCloseY, bgCloseSize;
    private int bgListX, bgListY, bgListW, bgListH;
    private int bgFolderBtnX, bgFolderBtnY, bgFolderBtnW, bgFolderBtnH;
    private int bgDoneBtnX, bgDoneBtnY, bgDoneBtnW, bgDoneBtnH;

    // クローズ崩壊演出
    private boolean closing = false, capturePending = false;
    private float closeProgress = 0f;
    private int dissolveW = 0, dissolveH = 0, dissolveTileCols = 0, dissolveTileRows = 0;
    private int[] capturedRgb = null;
    private byte[] dissolveMask = null;
    private short[] dissolveField = null, tileMinField = null, tileMaxField = null;
    private NativeImage dissolveImage = null;
    private NativeImageBackedTexture dissolveTexture = null;
    private final List<UiMaskRect> capturedUiRects = new ArrayList<>();
    private final List<DissolveShard> dissolveShards = new ArrayList<>();
    private final Random shardRng = new Random();
    private int dissolveRngState = 1337;

    private enum UiSfx { TAP, TOGGLE, STAR, BACK, CLOSE }

    private static boolean isEn() { return "en".equals(appLang); }
    private static String trUi(String ja, String en) { return isEn() ? en : ja; }
    private static String getLangDisplayName(String code) { return "en".equals(normalizeLang(code)) ? "English" : "日本語"; }

    private static String getTabDisplayLabel(String tabId) {
        if (TAB_ALL_ID.equals(tabId)) return trUi("すべて", "All");
        if (TAB_MODIFIED_ID.equals(tabId)) return trUi("変更済み", "Modified");
        if (TAB_PLAYER_ID.equals(tabId)) return "Player";
        if ("内蔵背景".equals(tabId)) return trUi("内蔵背景", "Built-in");
        return tabId;
    }

    private static String formatPresetStatusText(String key, int slot, int count) {
        if ("saved".equals(key)) return isEn() ? ("P" + slot + " Saved (" + count + ")") : ("P" + slot + " 保存 (" + count + "件)");
        if ("empty".equals(key)) return isEn() ? ("P" + slot + " Empty") : ("P" + slot + " は空です");
        if ("applied".equals(key)) return isEn() ? ("P" + slot + " Applied (" + count + ")") : ("P" + slot + " 適用 (" + count + "件)");
        return "";
    }

    private static int rawCol(ColorSlot s) { return THEME_COLORS.getOrDefault(s, s.defaultColor); }

    private boolean isSlotBlinking(ColorSlot s) {
        return this.settingsModalOpen && this.activeSettingsTab == SettingsTab.COLOR
                && !this.capturePending && s == this.activeColorSlot
                && !this.draggingWheel && !this.draggingBright && !this.draggingAlpha;
    }

    // 実UI描画用カラー（元の色と強く対比する発光色へゆったり点滅）
    private int uiCol(ColorSlot s) {
        int base = rawCol(s);
        if (!isSlotBlinking(s)) return base;
        double phase = (System.currentTimeMillis() - this.blinkStartMs) * 0.0038;
        float rawPulse = (float) (0.5 - 0.5 * Math.cos(phase));
        float pulse = (float) Math.pow(rawPulse, 0.72);
        int a = (base >>> 24) & 0xFF, r = (base >>> 16) & 0xFF, g = (base >>> 8) & 0xFF, b = base & 0xFF;
        double lum = 0.299 * r + 0.587 * g + 0.114 * b;
        boolean useMagenta = (lum > 150.0 && b > 140 && g > 140) || (g > 140 && g > r + 35);
        int targetRgb = useMagenta ? 0xFF2878 : 0x18F2FF;
        int targetA = (s == ColorSlot.BG_OVERLAY) ? Math.max(a, 175) : Math.max(a, 250);
        return lerpArgb(base, (targetA << 24) | targetRgb, pulse * 0.94f);
    }

    private int uiColDim(ColorSlot s) { return isSlotBlinking(s) ? uiCol(s) : scaleRgb(rawCol(s), 0.72f); }
    private int uiHoverBg(ColorSlot s) { return adjustArgb(uiCol(s), 24, 17, 17, 25); }
    private int uiBorderHover() { return adjustArgb(uiCol(ColorSlot.BORDER), 60, 28, 28, 28); }

    private static int lerpArgb(int c1, int c2, float t) {
        int a = clampByte(Math.round(((c1 >>> 24) & 0xFF) + (((c2 >>> 24) & 0xFF) - ((c1 >>> 24) & 0xFF)) * t));
        int r = clampByte(Math.round(((c1 >>> 16) & 0xFF) + (((c2 >>> 16) & 0xFF) - ((c1 >>> 16) & 0xFF)) * t));
        int g = clampByte(Math.round(((c1 >>> 8) & 0xFF) + (((c2 >>> 8) & 0xFF) - ((c1 >>> 8) & 0xFF)) * t));
        int b = clampByte(Math.round((c1 & 0xFF) + ((c2 & 0xFF) - (c1 & 0xFF)) * t));
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    private static int clampByte(int v) { return v < 0 ? 0 : (v > 255 ? 255 : v); }

    private static int adjustArgb(int argb, int da, int dr, int dg, int db) {
        return (clampByte(((argb >>> 24) & 0xFF) + da) << 24)
                | (clampByte(((argb >>> 16) & 0xFF) + dr) << 16)
                | (clampByte(((argb >>> 8) & 0xFF) + dg) << 8)
                | clampByte((argb & 0xFF) + db);
    }

    private static int scaleRgb(int argb, float f) {
        return (argb & 0xFF000000)
                | (clampByte(Math.round(((argb >>> 16) & 0xFF) * f)) << 16)
                | (clampByte(Math.round(((argb >>> 8) & 0xFF) * f)) << 8)
                | clampByte(Math.round((argb & 0xFF) * f));
    }

    private static int scaleAlpha(int argb, float f) {
        return (clampByte(Math.round(((argb >>> 24) & 0xFF) * f)) << 24) | (argb & 0x00FFFFFF);
    }

    // 1:1解像度＋2xスーパーサンプリングによる細身フォント描画
    private static final class SmoothFont {
        private static final int ATLAS_SIZE = 1024, SS = 4, PAD_1X = 1;
        private static final Object AWT_LOCK = new Object();
        private static final float BASE_GUI_FONT_SIZE = 6.4f;

        private static final class AtlasPage {
            final Identifier id;
            final NativeImage image;
            final NativeImageBackedTexture texture;
            int cursorX = 2, cursorY = 2, rowHeight = 0;
            boolean dirty = false;

            AtlasPage(int gen, int idx, MinecraftClient mc) {
                this.id = Identifier.of("carpetgui", "dynamic/smooth_font_atlas_" + gen + "_" + idx);
                this.image = new NativeImage(ATLAS_SIZE, ATLAS_SIZE, true);
                this.texture = new NativeImageBackedTexture(this.image);
                this.texture.setFilter(true, false);
                mc.getTextureManager().registerTexture(this.id, this.texture);
                this.texture.setFilter(true, false);
                this.dirty = true;
            }
        }

        private record Glyph(int pageIndex, int u, int v, int w, int h, int xOffset, int yOffset, float advanceReal) {}

        private static boolean available = false, customFontChecked = false;
        private static int atlasGeneration = 0;
        private static float builtFontScale = 1.0f;
        private static volatile boolean fontSizeDragging = false;

        static void invalidateFontScale() {
            fontSizeDragging = false;
            if (Math.abs(uiFontScale - builtFontScale) >= 0.005f) {
                available = false;
            }
        }
        private static double builtGuiScale = -1.0;
        private static int scratchSize = 128, originX = 32, originY = 92;
        private static Font customFontBase = null;
        private static boolean fontBasesResolved = false;
        private static final List<Font> LATIN_BASES = new ArrayList<>(), CJK_BASES = new ArrayList<>();
        private static final List<Font> LATIN_CHAIN = new ArrayList<>(), CJK_CHAIN = new ArrayList<>();
        private static final List<AtlasPage> PAGES = new ArrayList<>();
        private static final Map<Integer, Glyph> GLYPHS = new HashMap<>();
        private static BufferedImage scratch;
        private static Graphics2D g2;
        private static float baselineOffsetGui = 5.8f;

        private static void loadCustomFontIfPresent() {
            if (customFontChecked) return;
            customFontChecked = true;
            Path cfgDir = FabricLoader.getInstance().getConfigDir();
            for (String fn : new String[]{"carpetgui-font.ttf", "carpetgui-font.otf"}) {
                Path p = cfgDir.resolve(fn);
                if (Files.isRegularFile(p)) {
                    try (InputStream is = Files.newInputStream(p)) {
                        customFontBase = Font.createFont(Font.TRUETYPE_FONT, is);
                        return;
                    } catch (Throwable ignored) {}
                }
            }
        }

        static boolean ensureReady() {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc == null || mc.getTextureManager() == null || mc.getWindow() == null) return false;
            double curScale = Math.max(1.0, Math.min(6.0, mc.getWindow().getScaleFactor()));
            boolean scaleChanged = Math.abs(curScale - builtGuiScale) >= 0.01;
            boolean fontChanged = !fontSizeDragging && Math.abs(uiFontScale - builtFontScale) >= 0.005f;
            if (available && !scaleChanged && !fontChanged) return true;
            try {
                builtGuiScale = curScale;
                builtFontScale = uiFontScale;
                float bakePx = (float) Math.max(10.0, BASE_GUI_FONT_SIZE * curScale * SS * builtFontScale);
                synchronized (AWT_LOCK) {
                    loadCustomFontIfPresent();
                    buildFontChains(bakePx);
                }
                scratchSize = Math.max(256, (((int) Math.ceil(bakePx * 2.5f) + SS - 1) / SS) * SS);
                originX = ((scratchSize / 4) / SS) * SS;
                originY = (((int) (scratchSize * 0.72f)) / SS) * SS;
                scratch = new BufferedImage(scratchSize, scratchSize, BufferedImage.TYPE_INT_ARGB);
                g2 = scratch.createGraphics();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
                g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
                g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);

                FontRenderContext frc = g2.getFontRenderContext();
                Rectangle bLat = LATIN_CHAIN.get(0).createGlyphVector(frc, "A").getPixelBounds(frc, 0f, 0f);
                Rectangle bJa = CJK_CHAIN.get(0).canDisplay('あ')
                        ? CJK_CHAIN.get(0).createGlyphVector(frc, "あ").getPixelBounds(frc, 0f, 0f) : bLat;
                float centerRelBake = ((bLat.y + bLat.height * 0.5f) + (bJa.y + bJa.height * 0.5f)) * 0.5f;
                baselineOffsetGui = 4.0f - (float) (centerRelBake / (SS * curScale));

                for (AtlasPage oldP : PAGES) {
                    try { mc.getTextureManager().destroyTexture(oldP.id); } catch (Throwable ignored) {}
                    try { oldP.texture.close(); } catch (Throwable ignored) {}
                }
                atlasGeneration++;
                PAGES.clear(); GLYPHS.clear(); PAGES.add(new AtlasPage(atlasGeneration, 0, mc));
                available = true;
                ensureChars("0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz ", false);
                uploadAllDirty();
                return true;
            } catch (Throwable ignored) { available = false; return false; }
        }

        static void prewarmAwtSubsystem() {
            try {
                synchronized (AWT_LOCK) {
                    loadCustomFontIfPresent();
                    new Font(Font.SANS_SERIF, Font.PLAIN, 12).getFamily();
                    // システムフォント探索とFontRenderContext初期化を裏スレッドで済ませる
                    buildFontChains(16.0f);
                    BufferedImage tmp = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
                    Graphics2D tg = tmp.createGraphics();
                    try {
                        FontRenderContext frc = tg.getFontRenderContext();
                        if (!LATIN_CHAIN.isEmpty()) LATIN_CHAIN.get(0).createGlyphVector(frc, "A").getPixelBounds(frc, 0f, 0f);
                        if (!CJK_CHAIN.isEmpty() && CJK_CHAIN.get(0).canDisplay('あ')) {
                            CJK_CHAIN.get(0).createGlyphVector(frc, "あ").getPixelBounds(frc, 0f, 0f);
                        }
                    } finally {
                        tg.dispose();
                    }
                }
            } catch (Throwable ignored) {}
        }

        private static void resolveFontBasesIfNeeded() {
            if (fontBasesResolved) return;
            fontBasesResolved = true;
            LATIN_BASES.clear(); CJK_BASES.clear();
            int baseReserve = (customFontBase != null) ? 1 : 0;
            for (String n : new String[]{"Inter", "MiSans", "HarmonyOS Sans", "SF Pro Text", "SF Pro Display",
                    "Noto Sans", "Roboto", "Aptos", "BIZ UDPGothic", "Yu Gothic UI Semilight", "Yu Gothic",
                    "Hiragino Sans", "Yu Gothic UI", "Segoe UI Semilight", "Segoe UI", "Arial"}) {
                Font f = new Font(n, Font.PLAIN, 1);
                if (f.getFamily().equalsIgnoreCase(n)) {
                    LATIN_BASES.add(f);
                    if (baseReserve + LATIN_BASES.size() >= 2) break;
                }
            }
            for (String n : new String[]{"BIZ UDPGothic", "Noto Sans JP", "Noto Sans CJK JP", "Hiragino Sans",
                    "Yu Gothic UI Semilight", "Yu Gothic", "Yu Gothic UI", "Meiryo UI", "Meiryo", "MS UI Gothic"}) {
                Font f = new Font(n, Font.PLAIN, 1);
                if (f.getFamily().equalsIgnoreCase(n)) {
                    CJK_BASES.add(f);
                    if (baseReserve + CJK_BASES.size() >= 2) break;
                }
            }
            Font d1 = new Font(Font.SANS_SERIF, Font.PLAIN, 1);
            Font d2 = new Font(Font.DIALOG, Font.PLAIN, 1);
            LATIN_BASES.add(d1); LATIN_BASES.add(d2); CJK_BASES.add(d1); CJK_BASES.add(d2);
        }

        private static void buildFontChains(float bakePx) {
            resolveFontBasesIfNeeded();
            LATIN_CHAIN.clear(); CJK_CHAIN.clear();
            if (customFontBase != null) {
                Font f = customFontBase.deriveFont(Font.PLAIN, bakePx);
                LATIN_CHAIN.add(f); CJK_CHAIN.add(f);
            }
            for (Font base : LATIN_BASES) LATIN_CHAIN.add(base.deriveFont(Font.PLAIN, bakePx));
            for (Font base : CJK_BASES) CJK_CHAIN.add(base.deriveFont(Font.PLAIN, bakePx));
        }

        private static Font selectFont(char c) {
            boolean ascii = (c >= 0x20 && c <= 0x7E);
            List<Font> p = ascii ? LATIN_CHAIN : CJK_CHAIN, s = ascii ? CJK_CHAIN : LATIN_CHAIN;
            for (Font f : p) if (f.canDisplay(c)) return f;
            for (Font f : s) if (f.canDisplay(c)) return f;
            return p.get(0);
        }

        private static Glyph getOrBake(char c, boolean title) {
            int key = (((int) c) << 1) | (title ? 1 : 0);
            Glyph ex = GLYPHS.get(key);
            if (ex != null) return ex;
            Font f = selectFont(c);
            g2.setFont(f);
            FontRenderContext frc = g2.getFontRenderContext();
            GlyphVector gv = f.createGlyphVector(frc, String.valueOf(c));
            float advBake = gv.getNumGlyphs() > 0 ? gv.getGlyphMetrics(0).getAdvanceX() : 0f;
            if (advBake <= 0.01f) advBake = Math.max(1f, g2.getFontMetrics().charWidth(c));
            float advReal = advBake / SS;

            Rectangle b = gv.getPixelBounds(frc, (float) originX, (float) originY);
            if (b.width <= 0 || b.height <= 0) {
                Glyph empty = new Glyph(0, 0, 0, 0, 0, 0, 0, advReal);
                GLYPHS.put(key, empty);
                return empty;
            }
            int sx0 = Math.max(0, ((b.x - SS * PAD_1X) / SS) * SS);
            int sy0 = Math.max(0, ((b.y - SS * PAD_1X) / SS) * SS);
            int sx1 = Math.min(scratchSize, (((b.x + b.width + SS * PAD_1X + SS - 1) / SS) * SS));
            int sy1 = Math.min(scratchSize, (((b.y + b.height + SS * PAD_1X + SS - 1) / SS) * SS));
            int cw = Math.max(1, (sx1 - sx0) / SS), ch = Math.max(1, (sy1 - sy0) / SS);

            g2.setComposite(AlphaComposite.Clear); g2.fillRect(0, 0, scratchSize, scratchSize);
            g2.setComposite(AlphaComposite.SrcOver); g2.setColor(Color.WHITE);
            g2.drawGlyphVector(gv, (float) originX, (float) originY);

            AtlasPage page = PAGES.get(PAGES.size() - 1);
            if (page.cursorX + cw + 2 >= ATLAS_SIZE) { page.cursorX = 2; page.cursorY += page.rowHeight + 2; page.rowHeight = 0; }
            if (page.cursorY + ch + 2 >= ATLAS_SIZE) {
                MinecraftClient mc = MinecraftClient.getInstance();
                if (mc != null && mc.getTextureManager() != null) { page = new AtlasPage(atlasGeneration, PAGES.size(), mc); PAGES.add(page); }
                else { Glyph empty = new Glyph(0, 0, 0, 0, 0, 0, 0, advReal); GLYPHS.put(key, empty); return empty; }
            }
            int pi = PAGES.size() - 1, u = page.cursorX, v = page.cursorY;
            double gamma = title ? 1.00 : 1.05;
            int area = SS * SS;
            int halfArea = area >> 1;
            for (int py = 0; py < ch; py++) {
                int by = sy0 + py * SS;
                for (int px = 0; px < cw; px++) {
                    int bx = sx0 + px * SS;
                    int sum = 0;
                    for (int sy = 0; sy < SS; sy++) {
                        int ry = by + sy;
                        for (int sx = 0; sx < SS; sx++) {
                            sum += (scratch.getRGB(bx + sx, ry) >>> 24) & 0xFF;
                        }
                    }
                    int a = (sum + halfArea) / area;
                    page.image.setColorArgb(u + px, v + py, ((a >= 6 ? (int) Math.round(255.0 * Math.pow(a / 255.0, gamma)) : 0) << 24) | 0x00FFFFFF);
                }
            }
            page.cursorX += cw + 2; if (ch > page.rowHeight) page.rowHeight = ch; page.dirty = true;
            Glyph created = new Glyph(pi, u, v, cw, ch, (sx0 - originX) / SS, (sy0 - originY) / SS, advReal);
            GLYPHS.put(key, created);
            return created;
        }

        static void ensureChars(String s, boolean title) {
            if (!ensureReady() || s == null || s.isEmpty()) return;
            for (int i = 0; i < s.length(); i++) { char c = s.charAt(i); if (c != '\r' && c != '\n') getOrBake(c, title); }
        }

        static void uploadAllDirty() {
            if (!available) return;
            for (AtlasPage p : PAGES) if (p.dirty) { p.texture.upload(); p.texture.setFilter(true, false); p.dirty = false; }
        }

        static float getCharWidth(char c, boolean title) {
            if (c == '\r' || c == '\n' || !ensureReady()) return 0f;
            float ratio = (builtFontScale > 0.01f) ? (uiFontScale / builtFontScale) : 1.0f;
            return (float) (getOrBake(c, title).advanceReal / builtGuiScale) * ratio;
        }

        static float getWidth(String s, boolean title) {
            if (s == null || s.isEmpty() || !ensureReady()) return 0f;
            float w = 0f;
            for (int i = 0; i < s.length(); i++) { char c = s.charAt(i); if (c != '\r' && c != '\n') w += getOrBake(c, title).advanceReal; }
            float ratio = (builtFontScale > 0.01f) ? (uiFontScale / builtFontScale) : 1.0f;
            return (float) (w / builtGuiScale) * ratio;
        }

        static void draw(DrawContext ctx, String s, float x, float y, int col, boolean title, boolean snap) {
            if (s == null || s.isEmpty() || !ensureReady() || ((col >>> 24) & 0xFF) == 0) return;
            ensureChars(s, title); uploadAllDirty();
            float sc = (float) builtGuiScale, inv = 1f / sc;
            // ベイク済みサイズと一致している時は ratio == 1.0f（等倍・線形補間でくっきり）
            float fs = (builtFontScale > 0.01f) ? (uiFontScale / builtFontScale) : 1.0f;
            ctx.getMatrices().push();
            float ty = y + baselineOffsetGui - (fs - 1.0f) * 3.5f;
            boolean doSnap = snap && Math.abs(fs - 1.0f) < 0.005f;
            ctx.getMatrices().translate(doSnap ? Math.round(x * sc) * inv : x, doSnap ? Math.round(ty * sc) * inv : ty, 0f);
            ctx.getMatrices().scale(inv * fs, inv * fs, 1f);
            float penX = 0f;
            for (int i = 0; i < s.length(); i++) {
                char c = s.charAt(i); if (c == '\r' || c == '\n') continue;
                Glyph g = getOrBake(c, title);
                if (g.w > 0 && g.h > 0) {
                    ctx.drawTexture(RenderLayer::getGuiTextured, PAGES.get(g.pageIndex).id,
                            Math.round(penX) + g.xOffset, g.yOffset, g.u, g.v, g.w, g.h, g.w, g.h, ATLAS_SIZE, ATLAS_SIZE, col);
                }
                penX += g.advanceReal;
            }
            ctx.getMatrices().pop();
        }
    }

    // カスタムサウンドエンジン（プリセット9種・ピッチ＆長さ調整・カスタムWAV対応）
    private static Path getSoundFolder() { return FabricLoader.getInstance().getConfigDir().resolve("carpetgui-sfx"); }

    private static final class GlassSoundEngine {
        private static final float SR = 44100f;
        private static final int CHUNK = 512;
        private static final EnumMap<UiSfx, float[]> BANK = new EnumMap<>(UiSfx.class);
        private static final ConcurrentLinkedQueue<ActiveVoice> INCOMING = new ConcurrentLinkedQueue<>();
        private static final Object LOCK = new Object();
        private static volatile boolean threadStarted = false, failed = false;
        private static volatile String builtSignature = "";

        private static final class ActiveVoice {
            final float[] data; final float gain; int pos = 0;
            ActiveVoice(float[] d, float g) { data = d; gain = g; }
        }

        private static String currentSignature() {
            return String.format(Locale.ROOT, "%s|%.3f|%.3f", sfxPreset.id, sfxPitch, sfxLength);
        }

        static synchronized void rebuildBankIfNeeded(boolean force) {
            String sig = currentSignature();
            if (!force && sig.equals(builtSignature) && !BANK.isEmpty()) return;
            builtSignature = sig;
            BANK.clear();

            if (sfxPreset == SoundPreset.CUSTOM) {
                loadCustomBank();
                return;
            }
            for (UiSfx sfx : UiSfx.values()) {
                float[] raw = synthesizePreset(sfxPreset, sfx);
                BANK.put(sfx, applyPitchAndLength(raw, sfxPitch, sfxLength));
            }
        }

        private static void loadCustomBank() {
            Path dir = getSoundFolder();
            float[] shared = tryLoadWavMono44k(dir.resolve("custom.wav"));
            for (UiSfx sfx : UiSfx.values()) {
                String name = sfx.name().toLowerCase(Locale.ROOT) + ".wav";
                float[] specific = tryLoadWavMono44k(dir.resolve(name));
                float[] base = specific != null ? specific : shared;
                if (base == null || base.length == 0) base = synthesizePreset(SoundPreset.GLASS, sfx);
                BANK.put(sfx, applyPitchAndLength(base, sfxPitch, sfxLength));
            }
        }

        private static float[] tryLoadWavMono44k(Path path) {
            if (!Files.isRegularFile(path)) return null;
            try (AudioInputStream rawIn = AudioSystem.getAudioInputStream(path.toFile())) {
                AudioFormat targetFmt = new AudioFormat(SR, 16, 1, true, false);
                try (AudioInputStream in = AudioSystem.getAudioInputStream(targetFmt, rawIn)) {
                    byte[] bytes = in.readAllBytes();
                    int samples = Math.min(bytes.length / 2, (int) (SR * 3.0f));
                    float[] out = new float[samples];
                    for (int i = 0; i < samples; i++) {
                        int lo = bytes[i * 2] & 0xFF;
                        int hi = bytes[i * 2 + 1];
                        short s = (short) ((hi << 8) | lo);
                        out[i] = s / 32768f;
                    }
                    return out;
                }
            } catch (Throwable ignored) {
                return null;
            }
        }

        private static float[] applyPitchAndLength(float[] src, float pitch, float lenScale) {
            if (src == null || src.length == 0) return new float[0];
            float p = Math.max(0.5f, Math.min(1.8f, pitch));
            float l = Math.max(0.5f, Math.min(1.8f, lenScale));
            if (Math.abs(p - 1.0f) < 0.01f && Math.abs(l - 1.0f) < 0.01f) return src;

            // ピッチ変更（リサンプリング）
            int pitchedLen = Math.max(16, Math.round(src.length / p));
            float[] pitched = new float[pitchedLen];
            for (int i = 0; i < pitchedLen; i++) {
                double pos = i * p;
                int i0 = (int) pos;
                int i1 = Math.min(src.length - 1, i0 + 1);
                float frac = (float) (pos - i0);
                pitched[i] = src[i0] + (src[i1] - src[i0]) * frac;
            }

            // 長さ変更（短縮時は末尾フェードアウト、延長時は減衰余韻追加）
            int outLen = Math.max(16, Math.round(pitchedLen * l));
            float[] out = new float[outLen];
            if (outLen <= pitchedLen) {
                System.arraycopy(pitched, 0, out, 0, outLen);
                int fade = Math.min(outLen, Math.max(12, outLen / 4));
                for (int i = 0; i < fade; i++) {
                    out[outLen - 1 - i] *= (i / (float) fade);
                }
            } else {
                System.arraycopy(pitched, 0, out, 0, pitchedLen);
                int tailStart = Math.max(1, pitchedLen - 64);
                int tailSpan = pitchedLen - tailStart;
                int extra = outLen - pitchedLen;
                for (int i = 0; i < extra; i++) {
                    float env = (float) Math.exp(-3.6 * i / Math.max(1, extra)) * (1f - (float) i / Math.max(1, extra));
                    out[pitchedLen + i] = pitched[tailStart + (i % tailSpan)] * env * 0.45f;
                }
            }
            return out;
        }

        private static synchronized void startThreadIfNeeded() {
            if (threadStarted) return;
            threadStarted = true;
            Thread t = new Thread(GlassSoundEngine::mixerLoop, "CarpetGui-TactileAudio");
            t.setDaemon(true);
            t.start();
        }

        static void play(UiSfx sfx, float vol) {
            if (failed || !sfxEnabled || vol <= 0.005f) return;
            rebuildBankIfNeeded(false);
            startThreadIfNeeded();
            float[] d = BANK.get(sfx); if (d == null || d.length == 0) return;
            INCOMING.add(new ActiveVoice(d, Math.min(1f, vol)));
            synchronized (LOCK) { LOCK.notify(); }
        }

        private static void mixerLoop() {
            AudioFormat fmt = new AudioFormat(SR, 16, 1, true, false);
            DataLine.Info info = new DataLine.Info(SourceDataLine.class, fmt);
            List<ActiveVoice> active = new ArrayList<>();
            float[] mix = new float[CHUNK]; byte[] pcm = new byte[CHUNK * 2];
            SourceDataLine line = null; int idle = 0;
            while (true) {
                ActiveVoice v; while ((v = INCOMING.poll()) != null) if (active.size() < 12) active.add(v);
                if (active.isEmpty()) {
                    if (line != null && ++idle > 120) { try { line.drain(); line.stop(); line.close(); } catch (Throwable ignored) {} line = null; }
                    if (line == null) {
                        synchronized (LOCK) { if (INCOMING.isEmpty()) try { LOCK.wait(); } catch (InterruptedException ignored) {} }
                        idle = 0; continue;
                    }
                } else idle = 0;
                if (line == null) {
                    try { line = (SourceDataLine) AudioSystem.getLine(info); line.open(fmt, CHUNK * 4); line.start(); }
                    catch (Throwable ignored) { failed = true; return; }
                }
                Arrays.fill(mix, 0f);
                Iterator<ActiveVoice> it = active.iterator();
                while (it.hasNext()) {
                    ActiveVoice av = it.next();
                    int n = Math.min(CHUNK, av.data.length - av.pos);
                    for (int i = 0; i < n; i++) mix[i] += av.data[av.pos + i] * av.gain;
                    av.pos += n; if (av.pos >= av.data.length) it.remove();
                }
                for (int i = 0; i < CHUNK; i++) {
                    int val = Math.max(-32768, Math.min(32767, (int) Math.round(Math.tanh(mix[i]) * 32767.0)));
                    pcm[i * 2] = (byte) (val & 0xFF); pcm[i * 2 + 1] = (byte) ((val >>> 8) & 0xFF);
                }
                try { line.write(pcm, 0, pcm.length); } catch (Throwable ignored) { try { line.close(); } catch (Throwable ignored2) {} line = null; }
            }
        }

        private static float[] synthesizePreset(SoundPreset preset, UiSfx sfx) {
            return switch (preset) {
                case SOFT -> switch (sfx) {
                    case TAP -> synthSoftTap();
                    case TOGGLE -> synthSoftToggle();
                    case STAR -> synthSoftStar();
                    case BACK -> synthSoftBack();
                    case CLOSE -> synthSoftClose();
                };
                case CLICK -> switch (sfx) {
                    case TAP -> synthClickTap();
                    case TOGGLE -> synthClickToggle();
                    case STAR -> synthClickStar();
                    case BACK -> synthClickBack();
                    case CLOSE -> synthSoftClose();
                };
                case RETRO -> switch (sfx) {
                    case TAP -> synthRetroTap();
                    case TOGGLE -> synthRetroToggle();
                    case STAR -> synthRetroStar();
                    case BACK -> synthRetroBack();
                    case CLOSE -> synthRetroClose();
                };
                case CRYSTAL -> switch (sfx) {
                    case TAP -> synthCrystalTap();
                    case TOGGLE -> synthCrystalToggle();
                    case STAR -> synthCrystalStar();
                    case BACK -> synthCrystalBack();
                    case CLOSE -> synthCrystalClose();
                };
                case WOOD -> switch (sfx) {
                    case TAP -> synthWoodTap();
                    case TOGGLE -> synthWoodToggle();
                    case STAR -> synthWoodStar();
                    case BACK -> synthWoodBack();
                    case CLOSE -> synthWoodClose();
                };
                case POP -> switch (sfx) {
                    case TAP -> synthPopTap();
                    case TOGGLE -> synthPopToggle();
                    case STAR -> synthPopStar();
                    case BACK -> synthPopBack();
                    case CLOSE -> synthPopClose();
                };
                case SYNTH -> switch (sfx) {
                    case TAP -> synthSynthTap();
                    case TOGGLE -> synthSynthToggle();
                    case STAR -> synthSynthStar();
                    case BACK -> synthSynthBack();
                    case CLOSE -> synthSynthClose();
                };
                case CHIME -> switch (sfx) {
                    case TAP -> synthChimeTap();
                    case TOGGLE -> synthChimeToggle();
                    case STAR -> synthChimeStar();
                    case BACK -> synthChimeBack();
                    case CLOSE -> synthChimeClose();
                };
                case BUBBLE -> switch (sfx) {
                    case TAP -> synthBubbleTap();
                    case TOGGLE -> synthBubbleToggle();
                    case STAR -> synthBubbleStar();
                    case BACK -> synthBubbleBack();
                    case CLOSE -> synthBubbleClose();
                };
                case PIANO -> switch (sfx) {
                    case TAP -> synthPianoTap();
                    case TOGGLE -> synthPianoToggle();
                    case STAR -> synthPianoStar();
                    case BACK -> synthPianoBack();
                    case CLOSE -> synthPianoClose();
                };
                case BELL -> switch (sfx) {
                    case TAP -> synthBellTap();
                    case TOGGLE -> synthBellToggle();
                    case STAR -> synthBellStar();
                    case BACK -> synthBellBack();
                    case CLOSE -> synthBellClose();
                };
                case CYBER -> switch (sfx) {
                    case TAP -> synthCyberTap();
                    case TOGGLE -> synthCyberToggle();
                    case STAR -> synthCyberStar();
                    case BACK -> synthCyberBack();
                    case CLOSE -> synthCyberClose();
                };
                case BAMBOO -> switch (sfx) {
                    case TAP -> synthBambooTap();
                    case TOGGLE -> synthBambooToggle();
                    case STAR -> synthBambooStar();
                    case BACK -> synthBambooBack();
                    case CLOSE -> synthBambooClose();
                };
                default -> switch (sfx) {
                    case TAP -> synthTap();
                    case TOGGLE -> synthToggle();
                    case STAR -> synthStar();
                    case BACK -> synthBack();
                    case CLOSE -> synthClose();
                };
            };
        }

        // 1. ガラス（標準）
        private static float[] synthTap() {
            int n = (int) (SR * 0.026f); float[] b = new float[n]; Random r = new Random(101); double ph = 0, lp = 0, hp = 0;
            for (int i = 0; i < n; i++) {
                double t = i / (double) SR; lp += (r.nextDouble() * 2 - 1 - lp) * 0.48; hp += (lp - hp) * 0.14;
                ph += 2 * Math.PI * (135 + 255 * Math.exp(-t * 230)) / SR;
                b[i] = (float) (((lp - hp) * Math.exp(-t * 820) * 0.55 + Math.sin(ph) * Math.min(1, t / 0.0012) * Math.exp(-t * 175) * 0.50) * 0.68);
            }
            return b;
        }

        private static float[] synthToggle() {
            int n = (int) (SR * 0.072f); float[] b = new float[n]; Random r = new Random(202); double p1 = 0, p2 = 0, lp = 0, hp = 0;
            for (int i = 0; i < n; i++) {
                double t = i / (double) SR; lp += (r.nextDouble() * 2 - 1 - lp) * 0.50; hp += (lp - hp) * 0.16;
                double snap = lp - hp; p1 += 2 * Math.PI * (140 + 180 * Math.exp(-t * 260)) / SR;
                double s = snap * Math.exp(-t * 1050) * 0.34 + Math.sin(p1) * Math.min(1, t / 0.001) * Math.exp(-t * 240) * 0.28;
                double t2 = t - 0.017;
                if (t2 > 0) {
                    p2 += 2 * Math.PI * (300 + 260 * Math.exp(-t2 * 165)) / SR;
                    s += snap * Math.exp(-t2 * 820) * 0.34 + (Math.sin(p2) * 0.85 + Math.sin(p2 * 2) * 0.15) * Math.min(1, t2 / 0.0012) * Math.exp(-t2 * 105) * 0.50;
                }
                b[i] = (float) (s * 0.66);
            }
            return b;
        }

        private static float[] synthStar() {
            int n = (int) (SR * 0.145f); float[] b = new float[n]; double p1 = 0, p2 = 0;
            for (int i = 0; i < n; i++) {
                double t = i / (double) SR; p1 += 2 * Math.PI * (587.33 + 16 * Math.exp(-t * 180)) / SR;
                double s = (Math.sin(p1) * 0.80 + Math.sin(p1 * 2) * 0.14 * Math.exp(-t * 95) + Math.sin(p1 * 3.98) * 0.06 * Math.exp(-t * 150)) * Math.min(1, t / 0.002) * Math.exp(-t * 36);
                double t2 = t - 0.032;
                if (t2 > 0) {
                    p2 += 2 * Math.PI * (880 + 20 * Math.exp(-t2 * 180)) / SR;
                    s += (Math.sin(p2) * 0.82 + Math.sin(p2 * 2) * 0.12 * Math.exp(-t2 * 95) + Math.sin(p2 * 3.98) * 0.06 * Math.exp(-t2 * 150)) * Math.min(1, t2 / 0.002) * Math.exp(-t2 * 32);
                }
                b[i] = (float) (s * 0.36);
            }
            return b;
        }

        private static float[] synthBack() {
            int n = (int) (SR * 0.044f); float[] b = new float[n]; Random r = new Random(303); double ph = 0, lp = 0;
            for (int i = 0; i < n; i++) {
                double t = i / (double) SR; lp += (r.nextDouble() * 2 - 1 - lp) * 0.18; ph += 2 * Math.PI * (85 + 135 * Math.exp(-t * 145)) / SR;
                b[i] = (float) ((lp * Math.exp(-t * 220) * 0.28 + Math.sin(ph) * Math.min(1, t / 0.002) * Math.exp(-t * 95) * 0.44) * 0.68);
            }
            return b;
        }

        private static float[] synthClose() {
            int n = (int) (SR * 0.32f); float[] b = new float[n]; Random r = new Random(404);
            double lpA = 0, hpA = 0, lpG = 0, gE = 0; int nxt = 600;
            for (int i = 0; i < n; i++) {
                double t = i / (double) SR, w = r.nextDouble() * 2 - 1;
                lpA += (w - lpA) * (0.035 + 0.22 * Math.exp(-t * 6.5)); hpA += (lpA - hpA) * 0.015;
                if (i >= nxt && t > 0.015 && t < 0.26) { gE = 0.22 + r.nextDouble() * 0.22; nxt = i + 220 + r.nextInt(520); }
                gE *= 0.965; lpG += (w - lpG) * 0.35;
                b[i] = (float) ((lpA - hpA) * Math.min(1, t / 0.035) * Math.exp(-t * 8.2) * 0.32 + (w - lpG) * gE * Math.exp(-t * 5.5) * 0.24);
            }
            return b;
        }

        // 2. ソフト（水滴・木琴風）
        private static float[] synthSoftTap() {
            int n = (int) (SR * 0.042f); float[] b = new float[n]; double ph = 0;
            for (int i = 0; i < n; i++) {
                double t = i / (double) SR;
                ph += 2 * Math.PI * (420 + 280 * Math.exp(-t * 95)) / SR;
                b[i] = (float) (Math.sin(ph) * Math.min(1, t / 0.003) * Math.exp(-t * 90) * 0.48);
            }
            return b;
        }

        private static float[] synthSoftToggle() {
            int n = (int) (SR * 0.085f); float[] b = new float[n]; double p1 = 0, p2 = 0;
            for (int i = 0; i < n; i++) {
                double t = i / (double) SR;
                p1 += 2 * Math.PI * (392 + 120 * Math.exp(-t * 110)) / SR;
                double s = Math.sin(p1) * Math.min(1, t / 0.003) * Math.exp(-t * 80) * 0.42;
                double t2 = t - 0.022;
                if (t2 > 0) {
                    p2 += 2 * Math.PI * (523.25 + 140 * Math.exp(-t2 * 100)) / SR;
                    s += Math.sin(p2) * Math.min(1, t2 / 0.003) * Math.exp(-t2 * 65) * 0.45;
                }
                b[i] = (float) s;
            }
            return b;
        }

        private static float[] synthSoftStar() {
            int n = (int) (SR * 0.16f); float[] b = new float[n]; double p1 = 0, p2 = 0;
            for (int i = 0; i < n; i++) {
                double t = i / (double) SR;
                p1 += 2 * Math.PI * 523.25 / SR;
                double s = Math.sin(p1) * Math.min(1, t / 0.005) * Math.exp(-t * 28) * 0.34;
                double t2 = t - 0.036;
                if (t2 > 0) {
                    p2 += 2 * Math.PI * 783.99 / SR;
                    s += Math.sin(p2) * Math.min(1, t2 / 0.005) * Math.exp(-t2 * 24) * 0.36;
                }
                b[i] = (float) s;
            }
            return b;
        }

        private static float[] synthSoftBack() {
            int n = (int) (SR * 0.055f); float[] b = new float[n]; double ph = 0;
            for (int i = 0; i < n; i++) {
                double t = i / (double) SR;
                ph += 2 * Math.PI * (360 - 140 * (t / 0.055)) / SR;
                b[i] = (float) (Math.sin(ph) * Math.min(1, t / 0.004) * Math.exp(-t * 68) * 0.44);
            }
            return b;
        }

        private static float[] synthSoftClose() {
            int n = (int) (SR * 0.24f); float[] b = new float[n]; Random r = new Random(505); double lp = 0;
            for (int i = 0; i < n; i++) {
                double t = i / (double) SR;
                lp += (r.nextDouble() * 2 - 1 - lp) * 0.04;
                b[i] = (float) (lp * Math.min(1, t / 0.04) * Math.exp(-t * 12) * 0.45);
            }
            return b;
        }

        // 3. メカニカル（キースイッチ風）
        private static float[] synthClickTap() {
            int n = (int) (SR * 0.022f); float[] b = new float[n]; Random r = new Random(606); double ph = 0;
            for (int i = 0; i < n; i++) {
                double t = i / (double) SR;
                ph += 2 * Math.PI * (920 + 1400 * Math.exp(-t * 500)) / SR;
                double imp = (r.nextDouble() * 2 - 1) * Math.exp(-t * 1400) * 0.85;
                b[i] = (float) ((imp + Math.sin(ph) * Math.exp(-t * 340) * 0.45) * 0.68);
            }
            return b;
        }

        private static float[] synthClickToggle() {
            int n = (int) (SR * 0.055f); float[] b = new float[n]; Random r = new Random(707); double p1 = 0, p2 = 0;
            for (int i = 0; i < n; i++) {
                double t = i / (double) SR;
                p1 += 2 * Math.PI * 1100 / SR;
                double s = ((r.nextDouble() * 2 - 1) * Math.exp(-t * 1500) * 0.75 + Math.sin(p1) * Math.exp(-t * 360) * 0.35);
                double t2 = t - 0.016;
                if (t2 > 0) {
                    p2 += 2 * Math.PI * 1450 / SR;
                    s += ((r.nextDouble() * 2 - 1) * Math.exp(-t2 * 1300) * 0.80 + Math.sin(p2) * Math.exp(-t2 * 300) * 0.42);
                }
                b[i] = (float) (s * 0.62);
            }
            return b;
        }

        private static float[] synthClickStar() {
            int n = (int) (SR * 0.11f); float[] b = new float[n]; double p1 = 0, p2 = 0;
            for (int i = 0; i < n; i++) {
                double t = i / (double) SR;
                p1 += 2 * Math.PI * 1174.66 / SR;
                double s = Math.sin(p1) * Math.min(1, t / 0.001) * Math.exp(-t * 55) * 0.36;
                double t2 = t - 0.025;
                if (t2 > 0) {
                    p2 += 2 * Math.PI * 1567.98 / SR;
                    s += Math.sin(p2) * Math.min(1, t2 / 0.001) * Math.exp(-t2 * 45) * 0.38;
                }
                b[i] = (float) s;
            }
            return b;
        }

        private static float[] synthClickBack() {
            int n = (int) (SR * 0.030f); float[] b = new float[n]; Random r = new Random(808); double ph = 0;
            for (int i = 0; i < n; i++) {
                double t = i / (double) SR;
                ph += 2 * Math.PI * (520 + 600 * Math.exp(-t * 380)) / SR;
                b[i] = (float) (((r.nextDouble() * 2 - 1) * Math.exp(-t * 1100) * 0.7 + Math.sin(ph) * Math.exp(-t * 240) * 0.4) * 0.62);
            }
            return b;
        }

        // 4. レトロ（8bit風）
        private static float[] synthRetroTap() {
            int n = (int) (SR * 0.032f); float[] b = new float[n]; double ph = 0;
            for (int i = 0; i < n; i++) {
                double t = i / (double) SR;
                ph += 2 * Math.PI * (t < 0.014 ? 660 : 990) / SR;
                double sq = Math.sin(ph) >= 0 ? 1.0 : -1.0;
                b[i] = (float) (sq * Math.exp(-t * 60) * 0.22);
            }
            return b;
        }

        private static float[] synthRetroToggle() {
            int n = (int) (SR * 0.068f); float[] b = new float[n]; double ph = 0;
            for (int i = 0; i < n; i++) {
                double t = i / (double) SR;
                double freq = t < 0.022 ? 523.25 : (t < 0.044 ? 659.25 : 783.99);
                ph += 2 * Math.PI * freq / SR;
                double sq = Math.sin(ph) >= 0 ? 1.0 : -1.0;
                b[i] = (float) (sq * Math.exp(-t * 32) * 0.22);
            }
            return b;
        }

        private static float[] synthRetroStar() {
            int n = (int) (SR * 0.15f); float[] b = new float[n]; double ph = 0;
            for (int i = 0; i < n; i++) {
                double t = i / (double) SR;
                double freq = t < 0.035 ? 587.33 : (t < 0.07 ? 783.99 : (t < 0.105 ? 987.77 : 1174.66));
                ph += 2 * Math.PI * freq / SR;
                double sq = Math.sin(ph) >= 0 ? 1.0 : -1.0;
                b[i] = (float) (sq * Math.exp(-t * 18) * 0.20);
            }
            return b;
        }

        private static float[] synthRetroBack() {
            int n = (int) (SR * 0.055f); float[] b = new float[n]; double ph = 0;
            for (int i = 0; i < n; i++) {
                double t = i / (double) SR;
                ph += 2 * Math.PI * (t < 0.026 ? 520 : 340) / SR;
                double sq = Math.sin(ph) >= 0 ? 1.0 : -1.0;
                b[i] = (float) (sq * Math.exp(-t * 42) * 0.22);
            }
            return b;
        }

        private static float[] synthRetroClose() {
            int n = (int) (SR * 0.18f); float[] b = new float[n]; double ph = 0;
            for (int i = 0; i < n; i++) {
                double t = i / (double) SR;
                ph += 2 * Math.PI * (620 - 440 * (t / 0.18)) / SR;
                double sq = Math.sin(ph) >= 0 ? 1.0 : -1.0;
                b[i] = (float) (sq * Math.exp(-t * 14) * 0.20);
            }
            return b;
        }

        // 5. クリスタル（澄んだ高音・金属倍音）
        private static float[] synthCrystalTap() {
            int n = (int) (SR * 0.085f); float[] b = new float[n]; double p = 0;
            for (int i = 0; i < n; i++) {
                double t = i / (double) SR;
                p += 2 * Math.PI * 1760 / SR;
                double s = Math.sin(p) * 0.65 + Math.sin(p * 2.756) * 0.25 * Math.exp(-t * 45) + Math.sin(p * 5.404) * 0.10 * Math.exp(-t * 90);
                b[i] = (float) (s * Math.min(1, t / 0.0015) * Math.exp(-t * 52) * 0.34);
            }
            return b;
        }

        private static float[] synthCrystalToggle() {
            int n = (int) (SR * 0.13f); float[] b = new float[n]; double p1 = 0, p2 = 0;
            for (int i = 0; i < n; i++) {
                double t = i / (double) SR;
                p1 += 2 * Math.PI * 1318.51 / SR;
                double s = (Math.sin(p1) * 0.72 + Math.sin(p1 * 2.75) * 0.28 * Math.exp(-t * 40)) * Math.min(1, t / 0.0015) * Math.exp(-t * 42);
                double t2 = t - 0.022;
                if (t2 > 0) {
                    p2 += 2 * Math.PI * 1975.53 / SR;
                    s += (Math.sin(p2) * 0.75 + Math.sin(p2 * 2.75) * 0.25 * Math.exp(-t2 * 40)) * Math.min(1, t2 / 0.0015) * Math.exp(-t2 * 36);
                }
                b[i] = (float) (s * 0.32);
            }
            return b;
        }

        private static float[] synthCrystalStar() {
            int n = (int) (SR * 0.22f); float[] b = new float[n]; double p1 = 0, p2 = 0, p3 = 0;
            for (int i = 0; i < n; i++) {
                double t = i / (double) SR;
                p1 += 2 * Math.PI * 1567.98 / SR;
                double s = Math.sin(p1) * Math.min(1, t / 0.002) * Math.exp(-t * 24) * 0.5;
                double t2 = t - 0.032;
                if (t2 > 0) {
                    p2 += 2 * Math.PI * 2093.00 / SR;
                    s += Math.sin(p2) * Math.min(1, t2 / 0.002) * Math.exp(-t2 * 22) * 0.5;
                }
                double t3 = t - 0.064;
                if (t3 > 0) {
                    p3 += 2 * Math.PI * 2637.02 / SR;
                    s += (Math.sin(p3) * 0.8 + Math.sin(p3 * 2.5) * 0.2) * Math.min(1, t3 / 0.002) * Math.exp(-t3 * 18) * 0.55;
                }
                b[i] = (float) (s * 0.30);
            }
            return b;
        }

        private static float[] synthCrystalBack() {
            int n = (int) (SR * 0.095f); float[] b = new float[n]; double p = 0;
            for (int i = 0; i < n; i++) {
                double t = i / (double) SR;
                p += 2 * Math.PI * (1320 - 340 * (t / 0.095)) / SR;
                b[i] = (float) ((Math.sin(p) * 0.75 + Math.sin(p * 2.4) * 0.25 * Math.exp(-t * 60)) * Math.min(1, t / 0.002) * Math.exp(-t * 44) * 0.34);
            }
            return b;
        }

        private static float[] synthCrystalClose() {
            int n = (int) (SR * 0.28f); float[] b = new float[n]; double p1 = 0, p2 = 0;
            for (int i = 0; i < n; i++) {
                double t = i / (double) SR;
                p1 += 2 * Math.PI * (1567.98 * Math.exp(-t * 1.4)) / SR;
                p2 += 2 * Math.PI * (1046.50 * Math.exp(-t * 1.4)) / SR;
                b[i] = (float) ((Math.sin(p1) * 0.5 + Math.sin(p2) * 0.5) * Math.min(1, t / 0.006) * Math.exp(-t * 13) * 0.32);
            }
            return b;
        }

        // 6. ウッド（マリンバ・木琴風）
        private static float[] synthWoodTap() {
            int n = (int) (SR * 0.048f); float[] b = new float[n]; double p = 0;
            for (int i = 0; i < n; i++) {
                double t = i / (double) SR;
                p += 2 * Math.PI * (310 + 180 * Math.exp(-t * 280)) / SR;
                double s = Math.sin(p) * 0.78 + Math.sin(p * 3.98) * 0.22 * Math.exp(-t * 220);
                b[i] = (float) (s * Math.min(1, t / 0.001) * Math.exp(-t * 95) * 0.56);
            }
            return b;
        }

        private static float[] synthWoodToggle() {
            int n = (int) (SR * 0.092f); float[] b = new float[n]; double p1 = 0, p2 = 0;
            for (int i = 0; i < n; i++) {
                double t = i / (double) SR;
                p1 += 2 * Math.PI * 330 / SR;
                double s = (Math.sin(p1) * 0.8 + Math.sin(p1 * 3.95) * 0.2 * Math.exp(-t * 200)) * Math.min(1, t / 0.001) * Math.exp(-t * 90);
                double t2 = t - 0.024;
                if (t2 > 0) {
                    p2 += 2 * Math.PI * 440 / SR;
                    s += (Math.sin(p2) * 0.8 + Math.sin(p2 * 3.95) * 0.2 * Math.exp(-t2 * 200)) * Math.min(1, t2 / 0.001) * Math.exp(-t2 * 80);
                }
                b[i] = (float) (s * 0.52);
            }
            return b;
        }

        private static float[] synthWoodStar() {
            int n = (int) (SR * 0.14f); float[] b = new float[n]; double p1 = 0, p2 = 0;
            for (int i = 0; i < n; i++) {
                double t = i / (double) SR;
                p1 += 2 * Math.PI * 440 / SR;
                double s = (Math.sin(p1) * 0.8 + Math.sin(p1 * 3.98) * 0.2 * Math.exp(-t * 150)) * Math.min(1, t / 0.0015) * Math.exp(-t * 55);
                double t2 = t - 0.032;
                if (t2 > 0) {
                    p2 += 2 * Math.PI * 659.25 / SR;
                    s += (Math.sin(p2) * 0.8 + Math.sin(p2 * 3.98) * 0.2 * Math.exp(-t2 * 150)) * Math.min(1, t2 / 0.0015) * Math.exp(-t2 * 45);
                }
                b[i] = (float) (s * 0.48);
            }
            return b;
        }

        private static float[] synthWoodBack() {
            int n = (int) (SR * 0.055f); float[] b = new float[n]; double p = 0;
            for (int i = 0; i < n; i++) {
                double t = i / (double) SR;
                p += 2 * Math.PI * (260 - 70 * (t / 0.055)) / SR;
                b[i] = (float) ((Math.sin(p) * 0.82 + Math.sin(p * 3.9) * 0.18 * Math.exp(-t * 180)) * Math.min(1, t / 0.0012) * Math.exp(-t * 82) * 0.54);
            }
            return b;
        }

        private static float[] synthWoodClose() {
            int n = (int) (SR * 0.19f); float[] b = new float[n]; double p1 = 0, p2 = 0;
            for (int i = 0; i < n; i++) {
                double t = i / (double) SR;
                p1 += 2 * Math.PI * 330 / SR;
                double s = Math.sin(p1) * Math.min(1, t / 0.002) * Math.exp(-t * 36) * 0.5;
                double t2 = t - 0.045;
                if (t2 > 0) {
                    p2 += 2 * Math.PI * 220 / SR;
                    s += Math.sin(p2) * Math.min(1, t2 / 0.002) * Math.exp(-t2 * 26) * 0.55;
                }
                b[i] = (float) (s * 0.48);
            }
            return b;
        }

        // 7. ポップ（泡・コルク風の軽快な音）
        private static float[] synthPopTap() {
            int n = (int) (SR * 0.042f); float[] b = new float[n]; double p = 0;
            for (int i = 0; i < n; i++) {
                double t = i / (double) SR;
                p += 2 * Math.PI * (260 + 620 * Math.pow(t / 0.042, 0.55)) / SR;
                b[i] = (float) (Math.sin(p) * Math.min(1, t / 0.002) * Math.exp(-t * 95) * 0.52);
            }
            return b;
        }

        private static float[] synthPopToggle() {
            int n = (int) (SR * 0.090f); float[] b = new float[n]; double p1 = 0, p2 = 0;
            for (int i = 0; i < n; i++) {
                double t = i / (double) SR;
                p1 += 2 * Math.PI * (280 + 420 * Math.min(1, t / 0.025)) / SR;
                double s = Math.sin(p1) * Math.min(1, t / 0.002) * Math.exp(-t * 95) * 0.5;
                double t2 = t - 0.024;
                if (t2 > 0) {
                    p2 += 2 * Math.PI * (420 + 560 * Math.min(1, t2 / 0.030)) / SR;
                    s += Math.sin(p2) * Math.min(1, t2 / 0.002) * Math.exp(-t2 * 75) * 0.55;
                }
                b[i] = (float) (s * 0.46);
            }
            return b;
        }

        private static float[] synthPopStar() {
            int n = (int) (SR * 0.14f); float[] b = new float[n]; double p1 = 0, p2 = 0;
            for (int i = 0; i < n; i++) {
                double t = i / (double) SR;
                p1 += 2 * Math.PI * (400 + 500 * Math.min(1, t / 0.035)) / SR;
                double s = Math.sin(p1) * Math.min(1, t / 0.002) * Math.exp(-t * 55) * 0.45;
                double t2 = t - 0.035;
                if (t2 > 0) {
                    p2 += 2 * Math.PI * (600 + 750 * Math.min(1, t2 / 0.04)) / SR;
                    s += Math.sin(p2) * Math.min(1, t2 / 0.002) * Math.exp(-t2 * 42) * 0.5;
                }
                b[i] = (float) (s * 0.44);
            }
            return b;
        }

        private static float[] synthPopBack() {
            int n = (int) (SR * 0.052f); float[] b = new float[n]; double p = 0;
            for (int i = 0; i < n; i++) {
                double t = i / (double) SR;
                p += 2 * Math.PI * (620 - 380 * (t / 0.052)) / SR;
                b[i] = (float) (Math.sin(p) * Math.min(1, t / 0.002) * Math.exp(-t * 78) * 0.50);
            }
            return b;
        }

        private static float[] synthPopClose() {
            int n = (int) (SR * 0.16f); float[] b = new float[n]; double p = 0;
            for (int i = 0; i < n; i++) {
                double t = i / (double) SR;
                p += 2 * Math.PI * (720 * Math.exp(-t * 9.5)) / SR;
                b[i] = (float) (Math.sin(p) * Math.min(1, t / 0.004) * Math.exp(-t * 22) * 0.44);
            }
            return b;
        }

        // 8. シンセ（近未来FM電子音）
        private static float[] synthSynthTap() {
            int n = (int) (SR * 0.055f); float[] b = new float[n]; double pc = 0, pm = 0;
            for (int i = 0; i < n; i++) {
                double t = i / (double) SR;
                pm += 2 * Math.PI * 1320 / SR;
                pc += 2 * Math.PI * 660 / SR;
                double mod = Math.sin(pm) * (1.8 * Math.exp(-t * 75));
                b[i] = (float) (Math.sin(pc + mod) * Math.min(1, t / 0.002) * Math.exp(-t * 68) * 0.40);
            }
            return b;
        }

        private static float[] synthSynthToggle() {
            int n = (int) (SR * 0.11f); float[] b = new float[n]; double pc = 0, pm = 0;
            for (int i = 0; i < n; i++) {
                double t = i / (double) SR;
                double f = t < 0.03 ? 587.33 : 880.0;
                pm += 2 * Math.PI * (f * 2.0) / SR;
                pc += 2 * Math.PI * f / SR;
                double mod = Math.sin(pm) * (1.6 * Math.exp(-t * 35));
                b[i] = (float) (Math.sin(pc + mod) * Math.min(1, t / 0.002) * Math.exp(-t * 34) * 0.36);
            }
            return b;
        }

        private static float[] synthSynthStar() {
            int n = (int) (SR * 0.18f); float[] b = new float[n]; double pc = 0, pm = 0;
            for (int i = 0; i < n; i++) {
                double t = i / (double) SR;
                double f = t < 0.04 ? 659.25 : (t < 0.08 ? 987.77 : 1318.51);
                pm += 2 * Math.PI * (f * 1.5) / SR;
                pc += 2 * Math.PI * f / SR;
                double mod = Math.sin(pm) * (1.4 * Math.exp(-t * 18));
                b[i] = (float) (Math.sin(pc + mod) * Math.min(1, t / 0.002) * Math.exp(-t * 22) * 0.34);
            }
            return b;
        }

        private static float[] synthSynthBack() {
            int n = (int) (SR * 0.075f); float[] b = new float[n]; double pc = 0, pm = 0;
            for (int i = 0; i < n; i++) {
                double t = i / (double) SR;
                double f = 540 - 240 * (t / 0.075);
                pm += 2 * Math.PI * (f * 2.0) / SR;
                pc += 2 * Math.PI * f / SR;
                b[i] = (float) (Math.sin(pc + Math.sin(pm) * 1.2 * Math.exp(-t * 50)) * Math.min(1, t / 0.002) * Math.exp(-t * 50) * 0.38);
            }
            return b;
        }

        private static float[] synthSynthClose() {
            int n = (int) (SR * 0.24f); float[] b = new float[n]; double pc = 0, pm = 0;
            for (int i = 0; i < n; i++) {
                double t = i / (double) SR;
                double f = 680 * Math.exp(-t * 4.5);
                pm += 2 * Math.PI * (f * 2.0) / SR;
                pc += 2 * Math.PI * f / SR;
                b[i] = (float) (Math.sin(pc + Math.sin(pm) * 1.8 * Math.exp(-t * 12)) * Math.min(1, t / 0.005) * Math.exp(-t * 14) * 0.34);
            }
            return b;
        }

        // 9. チャイム（和音・ハープ風）
        private static float[] synthChimeTap() {
            int n = (int) (SR * 0.11f); float[] b = new float[n]; double p1 = 0, p2 = 0;
            for (int i = 0; i < n; i++) {
                double t = i / (double) SR;
                p1 += 2 * Math.PI * 880 / SR;
                p2 += 2 * Math.PI * 1318.51 / SR;
                b[i] = (float) ((Math.sin(p1) * 0.6 + Math.sin(p2) * 0.4) * Math.min(1, t / 0.003) * Math.exp(-t * 36) * 0.34);
            }
            return b;
        }

        private static float[] synthChimeToggle() {
            int n = (int) (SR * 0.18f); float[] b = new float[n]; double p1 = 0, p2 = 0, p3 = 0;
            for (int i = 0; i < n; i++) {
                double t = i / (double) SR;
                p1 += 2 * Math.PI * 523.25 / SR;
                double s = Math.sin(p1) * Math.min(1, t / 0.003) * Math.exp(-t * 24) * 0.45;
                double t2 = t - 0.025;
                if (t2 > 0) {
                    p2 += 2 * Math.PI * 659.25 / SR;
                    s += Math.sin(p2) * Math.min(1, t2 / 0.003) * Math.exp(-t2 * 22) * 0.45;
                }
                double t3 = t - 0.050;
                if (t3 > 0) {
                    p3 += 2 * Math.PI * 783.99 / SR;
                    s += Math.sin(p3) * Math.min(1, t3 / 0.003) * Math.exp(-t3 * 20) * 0.48;
                }
                b[i] = (float) (s * 0.30);
            }
            return b;
        }

        private static float[] synthChimeStar() {
            int n = (int) (SR * 0.26f); float[] b = new float[n]; double p1 = 0, p2 = 0, p3 = 0, p4 = 0;
            for (int i = 0; i < n; i++) {
                double t = i / (double) SR;
                p1 += 2 * Math.PI * 587.33 / SR;
                double s = Math.sin(p1) * Math.min(1, t / 0.003) * Math.exp(-t * 16) * 0.4;
                double t2 = t - 0.03; if (t2 > 0) { p2 += 2 * Math.PI * 880 / SR; s += Math.sin(p2) * Math.min(1, t2 / 0.003) * Math.exp(-t2 * 16) * 0.4; }
                double t3 = t - 0.06; if (t3 > 0) { p3 += 2 * Math.PI * 1174.66 / SR; s += Math.sin(p3) * Math.min(1, t3 / 0.003) * Math.exp(-t3 * 16) * 0.4; }
                double t4 = t - 0.09; if (t4 > 0) { p4 += 2 * Math.PI * 1760 / SR; s += Math.sin(p4) * Math.min(1, t4 / 0.003) * Math.exp(-t4 * 14) * 0.45; }
                b[i] = (float) (s * 0.25);
            }
            return b;
        }

        private static float[] synthChimeBack() {
            int n = (int) (SR * 0.14f); float[] b = new float[n]; double p1 = 0, p2 = 0;
            for (int i = 0; i < n; i++) {
                double t = i / (double) SR;
                p1 += 2 * Math.PI * 783.99 / SR;
                double s = Math.sin(p1) * Math.min(1, t / 0.003) * Math.exp(-t * 32) * 0.45;
                double t2 = t - 0.028;
                if (t2 > 0) {
                    p2 += 2 * Math.PI * 523.25 / SR;
                    s += Math.sin(p2) * Math.min(1, t2 / 0.003) * Math.exp(-t2 * 28) * 0.5;
                }
                b[i] = (float) (s * 0.32);
            }
            return b;
        }

        private static float[] synthChimeClose() {
            int n = (int) (SR * 0.30f); float[] b = new float[n]; double p1 = 0, p2 = 0, p3 = 0;
            for (int i = 0; i < n; i++) {
                double t = i / (double) SR;
                p1 += 2 * Math.PI * 783.99 / SR;
                double s = Math.sin(p1) * Math.min(1, t / 0.004) * Math.exp(-t * 14) * 0.42;
                double t2 = t - 0.04; if (t2 > 0) { p2 += 2 * Math.PI * 659.25 / SR; s += Math.sin(p2) * Math.min(1, t2 / 0.004) * Math.exp(-t2 * 13) * 0.42; }
                double t3 = t - 0.08; if (t3 > 0) { p3 += 2 * Math.PI * 523.25 / SR; s += Math.sin(p3) * Math.min(1, t3 / 0.004) * Math.exp(-t3 * 12) * 0.46; }
                b[i] = (float) (s * 0.28);
            }
            return b;
        }

        // 10. バブル
        private static float[] synthBubbleTap() {
            int n = (int) (SR * 0.055f); float[] b = new float[n]; double ph = 0;
            for (int i = 0; i < n; i++) {
                double t = i / (double) SR;
                ph += 2 * Math.PI * (340 + 620 * (1 - Math.exp(-t * 48))) / SR;
                b[i] = (float) (Math.sin(ph) * Math.min(1, t / 0.003) * Math.exp(-t * 46) * 0.34);
            }
            return b;
        }
        private static float[] synthBubbleToggle() {
            int n = (int) (SR * 0.11f); float[] b = new float[n]; double p1 = 0, p2 = 0;
            for (int i = 0; i < n; i++) {
                double t = i / (double) SR;
                p1 += 2 * Math.PI * (360 + 520 * (1 - Math.exp(-t * 50))) / SR;
                double s = Math.sin(p1) * Math.min(1, t / 0.003) * Math.exp(-t * 42) * 0.30;
                double t2 = t - 0.035;
                if (t2 > 0) { p2 += 2 * Math.PI * (520 + 700 * (1 - Math.exp(-t2 * 48))) / SR; s += Math.sin(p2) * Math.min(1, t2 / 0.003) * Math.exp(-t2 * 38) * 0.32; }
                b[i] = (float) s;
            }
            return b;
        }
        private static float[] synthBubbleStar() {
            int n = (int) (SR * 0.15f); float[] b = new float[n]; double p1 = 0, p2 = 0;
            for (int i = 0; i < n; i++) {
                double t = i / (double) SR;
                p1 += 2 * Math.PI * (520 + 660 * (1 - Math.exp(-t * 45))) / SR;
                double s = Math.sin(p1) * Math.min(1, t / 0.003) * Math.exp(-t * 32) * 0.28;
                double t2 = t - 0.045;
                if (t2 > 0) { p2 += 2 * Math.PI * (740 + 880 * (1 - Math.exp(-t2 * 42))) / SR; s += Math.sin(p2) * Math.min(1, t2 / 0.003) * Math.exp(-t2 * 28) * 0.30; }
                b[i] = (float) s;
            }
            return b;
        }
        private static float[] synthBubbleBack() {
            int n = (int) (SR * 0.08f); float[] b = new float[n]; double ph = 0;
            for (int i = 0; i < n; i++) {
                double t = i / (double) SR;
                ph += 2 * Math.PI * (640 - 340 * (1 - Math.exp(-t * 40))) / SR;
                b[i] = (float) (Math.sin(ph) * Math.min(1, t / 0.003) * Math.exp(-t * 38) * 0.30);
            }
            return b;
        }
        private static float[] synthBubbleClose() {
            int n = (int) (SR * 0.14f); float[] b = new float[n]; double ph = 0;
            for (int i = 0; i < n; i++) {
                double t = i / (double) SR;
                ph += 2 * Math.PI * (580 - 380 * (1 - Math.exp(-t * 28))) / SR;
                b[i] = (float) (Math.sin(ph) * Math.min(1, t / 0.004) * Math.exp(-t * 22) * 0.28);
            }
            return b;
        }

        // 11. ピアノ
        private static float[] synthPianoNote(double freq, double durSec, double gain) {
            int n = (int) (SR * durSec); float[] b = new float[n]; double p1 = 0, p2 = 0, p3 = 0;
            for (int i = 0; i < n; i++) {
                double t = i / (double) SR;
                p1 += 2 * Math.PI * freq / SR; p2 += 2 * Math.PI * (freq * 2) / SR; p3 += 2 * Math.PI * (freq * 3) / SR;
                double s = Math.sin(p1) * 0.65 + Math.sin(p2) * 0.25 * Math.exp(-t * 14) + Math.sin(p3) * 0.10 * Math.exp(-t * 24);
                b[i] = (float) (s * Math.min(1, t / 0.0025) * Math.exp(-t * 10) * gain);
            }
            return b;
        }
        private static float[] synthPianoTap() { return synthPianoNote(880.0, 0.09, 0.34); }
        private static float[] synthPianoToggle() {
            float[] a = synthPianoNote(587.33, 0.12, 0.28), c = synthPianoNote(880.0, 0.14, 0.30);
            int off = (int) (SR * 0.032f), n = Math.max(a.length, off + c.length); float[] b = new float[n];
            for (int i = 0; i < a.length; i++) b[i] += a[i];
            for (int i = 0; i < c.length; i++) b[off + i] += c[i];
            return b;
        }
        private static float[] synthPianoStar() {
            float[] a = synthPianoNote(659.25, 0.16, 0.24), c = synthPianoNote(987.77, 0.18, 0.24), e = synthPianoNote(1318.51, 0.22, 0.26);
            int o1 = (int) (SR * 0.03f), o2 = (int) (SR * 0.06f), n = o2 + e.length; float[] b = new float[n];
            for (int i = 0; i < a.length; i++) b[i] += a[i];
            for (int i = 0; i < c.length; i++) b[o1 + i] += c[i];
            for (int i = 0; i < e.length; i++) b[o2 + i] += e[i];
            return b;
        }
        private static float[] synthPianoBack() { return synthPianoNote(493.88, 0.11, 0.30); }
        private static float[] synthPianoClose() {
            float[] a = synthPianoNote(659.25, 0.16, 0.24), c = synthPianoNote(440.0, 0.22, 0.26);
            int off = (int) (SR * 0.05f), n = Math.max(a.length, off + c.length); float[] b = new float[n];
            for (int i = 0; i < a.length; i++) b[i] += a[i];
            for (int i = 0; i < c.length; i++) b[off + i] += c[i];
            return b;
        }

        // 12. ベル
        private static float[] synthBellNote(double freq, double durSec, double gain) {
            int n = (int) (SR * durSec); float[] b = new float[n]; double p1 = 0, p2 = 0, p3 = 0;
            for (int i = 0; i < n; i++) {
                double t = i / (double) SR;
                p1 += 2 * Math.PI * freq / SR; p2 += 2 * Math.PI * (freq * 2.0) / SR; p3 += 2 * Math.PI * (freq * 3.41) / SR;
                double s = Math.sin(p1) * 0.55 + Math.sin(p2) * 0.30 * Math.exp(-t * 10) + Math.sin(p3) * 0.15 * Math.exp(-t * 22);
                b[i] = (float) (s * Math.min(1, t / 0.0015) * Math.exp(-t * 8.5) * gain);
            }
            return b;
        }
        private static float[] synthBellTap() { return synthBellNote(1318.5, 0.12, 0.30); }
        private static float[] synthBellToggle() { return synthBellNote(1567.98, 0.16, 0.30); }
        private static float[] synthBellStar() {
            float[] a = synthBellNote(1174.66, 0.20, 0.22), c = synthBellNote(1760.0, 0.26, 0.25);
            int off = (int) (SR * 0.035f), n = Math.max(a.length, off + c.length); float[] b = new float[n];
            for (int i = 0; i < a.length; i++) b[i] += a[i];
            for (int i = 0; i < c.length; i++) b[off + i] += c[i];
            return b;
        }
        private static float[] synthBellBack() { return synthBellNote(987.77, 0.14, 0.28); }
        private static float[] synthBellClose() { return synthBellNote(783.99, 0.24, 0.26); }

        // 13. サイバー
        private static float[] synthCyberTap() {
            int n = (int) (SR * 0.045f); float[] b = new float[n]; double ph = 0, mod = 0;
            for (int i = 0; i < n; i++) {
                double t = i / (double) SR;
                mod += 2 * Math.PI * 180 / SR; ph += 2 * Math.PI * (920 + 600 * Math.exp(-t * 85) + 140 * Math.sin(mod)) / SR;
                b[i] = (float) (Math.sin(ph) * Math.min(1, t / 0.001) * Math.exp(-t * 62) * 0.28);
            }
            return b;
        }
        private static float[] synthCyberToggle() {
            int n = (int) (SR * 0.085f); float[] b = new float[n]; double ph = 0, mod = 0;
            for (int i = 0; i < n; i++) {
                double t = i / (double) SR;
                mod += 2 * Math.PI * 240 / SR; ph += 2 * Math.PI * (640 + 820 * (1 - Math.exp(-t * 45)) + 90 * Math.sin(mod)) / SR;
                b[i] = (float) (Math.sin(ph) * Math.min(1, t / 0.0015) * Math.exp(-t * 36) * 0.26);
            }
            return b;
        }
        private static float[] synthCyberStar() {
            int n = (int) (SR * 0.15f); float[] b = new float[n]; double ph = 0;
            for (int i = 0; i < n; i++) {
                double t = i / (double) SR; double f = t < 0.05 ? 880 : (t < 0.10 ? 1175 : 1568);
                ph += 2 * Math.PI * f / SR;
                b[i] = (float) ((Math.sin(ph) * 0.7 + Math.sin(ph * 2) * 0.25) * Math.min(1, t / 0.002) * Math.exp(-t * 22) * 0.25);
            }
            return b;
        }
        private static float[] synthCyberBack() {
            int n = (int) (SR * 0.07f); float[] b = new float[n]; double ph = 0;
            for (int i = 0; i < n; i++) {
                double t = i / (double) SR;
                ph += 2 * Math.PI * (980 - 520 * (1 - Math.exp(-t * 50))) / SR;
                b[i] = (float) (Math.sin(ph) * Math.min(1, t / 0.0015) * Math.exp(-t * 42) * 0.26);
            }
            return b;
        }
        private static float[] synthCyberClose() {
            int n = (int) (SR * 0.16f); float[] b = new float[n]; double ph = 0;
            for (int i = 0; i < n; i++) {
                double t = i / (double) SR;
                ph += 2 * Math.PI * (820 * Math.exp(-t * 10) + 180) / SR;
                b[i] = (float) (Math.sin(ph) * Math.min(1, t / 0.002) * Math.exp(-t * 18) * 0.26);
            }
            return b;
        }

        // 14. 竹
        private static float[] synthBambooNote(double freq, double durSec, double gain) {
            int n = (int) (SR * durSec); float[] b = new float[n]; Random r = new Random(707); double ph = 0, lp = 0;
            for (int i = 0; i < n; i++) {
                double t = i / (double) SR;
                lp += (r.nextDouble() * 2 - 1 - lp) * 0.35;
                ph += 2 * Math.PI * (freq + freq * 0.35 * Math.exp(-t * 140)) / SR;
                double s = Math.sin(ph) * Math.exp(-t * 28) * 0.72 + lp * Math.exp(-t * 320) * 0.28;
                b[i] = (float) (s * Math.min(1, t / 0.001) * gain);
            }
            return b;
        }
        private static float[] synthBambooTap() { return synthBambooNote(560, 0.075, 0.38); }
        private static float[] synthBambooToggle() {
            float[] a = synthBambooNote(480, 0.08, 0.34), c = synthBambooNote(680, 0.09, 0.36);
            int off = (int) (SR * 0.026f), n = Math.max(a.length, off + c.length); float[] b = new float[n];
            for (int i = 0; i < a.length; i++) b[i] += a[i];
            for (int i = 0; i < c.length; i++) b[off + i] += c[i];
            return b;
        }
        private static float[] synthBambooStar() {
            float[] a = synthBambooNote(587, 0.09, 0.30), c = synthBambooNote(880, 0.11, 0.32);
            int off = (int) (SR * 0.032f), n = Math.max(a.length, off + c.length); float[] b = new float[n];
            for (int i = 0; i < a.length; i++) b[i] += a[i];
            for (int i = 0; i < c.length; i++) b[off + i] += c[i];
            return b;
        }
        private static float[] synthBambooBack() { return synthBambooNote(390, 0.085, 0.34); }
        private static float[] synthBambooClose() {
            float[] a = synthBambooNote(520, 0.09, 0.28), c = synthBambooNote(350, 0.13, 0.30);
            int off = (int) (SR * 0.045f), n = Math.max(a.length, off + c.length); float[] b = new float[n];
            for (int i = 0; i < a.length; i++) b[i] += a[i];
            for (int i = 0; i < c.length; i++) b[off + i] += c[i];
            return b;
        }
    }

    private static final class BgmEngine {
        private static final class TrackSession {
            volatile boolean fadeOut = false;
            volatile boolean stopImmediate = false;
            volatile int seekBytePos = -1;
            volatile int currentBytePos = 0;
            volatile int totalBytes = 0;
            volatile AudioFormat format = null;
        }

        private static volatile boolean running = false;
        private static volatile boolean fadingOut = false;
        private static volatile boolean switchRequested = false;
        private static volatile boolean paused = false;
        private static volatile Thread playThread = null;
        private static volatile TrackSession activeSession = null;

        private static boolean isWorldExited() {
            if (!bgmKeepPlayingOutsideGui) return false;
            try {
                MinecraftClient mc = MinecraftClient.getInstance();
                return mc == null || mc.world == null;
            } catch (Throwable ignored) {
                return false;
            }
        }

        static boolean isPaused() { return paused; }

        static void togglePaused() {
            if (!bgmEnabled) return;
            paused = !paused;
            if (!paused && (!running || playThread == null || !playThread.isAlive())) {
                startIfNeeded();
            }
        }

        static double getProgressRatio() {
            TrackSession s = activeSession;
            if (s == null || s.totalBytes <= 0) return 0.0;
            return Math.max(0.0, Math.min(1.0, s.currentBytePos / (double) s.totalBytes));
        }

        static long getPositionMs() {
            TrackSession s = activeSession;
            if (s == null || s.format == null || s.totalBytes <= 0) return 0L;
            float sr = s.format.getSampleRate();
            int fs = Math.max(1, s.format.getFrameSize());
            if (sr <= 0) return 0L;
            return Math.round((s.currentBytePos / (double) fs / sr) * 1000.0);
        }

        static long getDurationMs() {
            TrackSession s = activeSession;
            if (s == null || s.format == null || s.totalBytes <= 0) return 0L;
            float sr = s.format.getSampleRate();
            int fs = Math.max(1, s.format.getFrameSize());
            if (sr <= 0) return 0L;
            return Math.round((s.totalBytes / (double) fs / sr) * 1000.0);
        }

        static String formatTimeMs(long ms) {
            if (ms < 0) ms = 0;
            long sec = ms / 1000L;
            long m = sec / 60L;
            long s = sec % 60L;
            return String.format(Locale.ROOT, "%02d:%02d", m, s);
        }

        static void seekToRatio(double ratio) {
            TrackSession s = activeSession;
            if (s == null || s.totalBytes <= 0 || s.format == null) return;
            double r = Math.max(0.0, Math.min(0.999, ratio));
            int fs = Math.max(1, s.format.getFrameSize());
            int target = (int) Math.round(r * s.totalBytes);
            target -= (target % fs);
            target = Math.max(0, Math.min(s.totalBytes - fs, target));
            s.currentBytePos = target;
            s.seekBytePos = target;
        }

        static void refreshBgmEntries() {
            AVAILABLE_BGMS.clear();
            Path dir = getBgmFolder();
            try {
                Files.createDirectories(dir);
                try (var stream = Files.list(dir)) {
                    List<String> files = stream.filter(Files::isRegularFile)
                            .map(p -> p.getFileName().toString())
                            .filter(n -> {
                                String lo = n.toLowerCase(Locale.ROOT);
                                return lo.endsWith(".wav") || lo.endsWith(".ogg");
                            })
                            .sorted(String.CASE_INSENSITIVE_ORDER)
                            .toList();
                    AVAILABLE_BGMS.addAll(files);
                }
            } catch (Throwable ignored) {}
            if (AVAILABLE_BGMS.isEmpty()) {
                selectedBgmKey = "";
            } else if (selectedBgmKey == null || selectedBgmKey.isEmpty() || !AVAILABLE_BGMS.contains(selectedBgmKey)) {
                selectedBgmKey = AVAILABLE_BGMS.get(0);
            }
        }

        static String getBgmDisplayName(String key) {
            if (key == null || key.isEmpty()) return trUi("曲なし", "No Tracks");
            int dot = key.lastIndexOf('.');
            return dot > 0 ? key.substring(0, dot) : key;
        }

        static synchronized void startIfNeeded() {
            if (!bgmEnabled) return;
            refreshBgmEntries();
            if (AVAILABLE_BGMS.isEmpty() || selectedBgmKey == null || selectedBgmKey.isEmpty()) return;
            fadingOut = false;
            if (running && playThread != null && playThread.isAlive()) {
                if (activeSession != null) activeSession.fadeOut = false;
                return;
            }
            paused = false;
            if (bgmPlayMode == 2 && AVAILABLE_BGMS.size() > 1) {
                selectedBgmKey = AVAILABLE_BGMS.get(new Random().nextInt(AVAILABLE_BGMS.size()));
            }
            running = true;
            Thread t = new Thread(BgmEngine::runLoop, "CarpetGui-BGM");
            t.setDaemon(true);
            playThread = t;
            t.start();
        }

        static void triggerSwitch() {
            paused = false;
            switchRequested = true;
            TrackSession s = activeSession;
            if (s != null) {
                if (bgmCrossfade) s.fadeOut = true;
                else s.stopImmediate = true;
            }
            if (bgmEnabled && (!running || playThread == null || !playThread.isAlive())) startIfNeeded();
        }

        static void requestNextTrack() {
            refreshBgmEntries();
            if (AVAILABLE_BGMS.isEmpty()) {
                selectedBgmKey = "";
                stopImmediate();
                return;
            }
            if (bgmPlayMode == 2 && AVAILABLE_BGMS.size() > 1) {
                List<String> pool = new ArrayList<>();
                for (String k : AVAILABLE_BGMS) if (!k.equals(selectedBgmKey)) pool.add(k);
                if (!pool.isEmpty()) selectedBgmKey = pool.get(new Random().nextInt(pool.size()));
            } else {
                int idx = AVAILABLE_BGMS.indexOf(selectedBgmKey);
                selectedBgmKey = AVAILABLE_BGMS.get((idx + 1) % AVAILABLE_BGMS.size());
            }
            triggerSwitch();
        }

        static void requestPrevTrack() {
            refreshBgmEntries();
            if (AVAILABLE_BGMS.isEmpty()) {
                selectedBgmKey = "";
                stopImmediate();
                return;
            }
            if (bgmPlayMode == 2 && AVAILABLE_BGMS.size() > 1) {
                List<String> pool = new ArrayList<>();
                for (String k : AVAILABLE_BGMS) if (!k.equals(selectedBgmKey)) pool.add(k);
                if (!pool.isEmpty()) selectedBgmKey = pool.get(new Random().nextInt(pool.size()));
            } else {
                int idx = Math.max(0, AVAILABLE_BGMS.indexOf(selectedBgmKey));
                selectedBgmKey = AVAILABLE_BGMS.get((idx + AVAILABLE_BGMS.size() - 1) % AVAILABLE_BGMS.size());
            }
            triggerSwitch();
        }

        static void beginFadeOut() {
            fadingOut = true;
            paused = false;
            TrackSession s = activeSession;
            if (s != null) s.fadeOut = true;
        }

        static void stopImmediate() {
            running = false;
            fadingOut = false;
            paused = false;
            switchRequested = true;
            TrackSession s = activeSession;
            if (s != null) s.stopImmediate = true;
        }

        private static void advanceTrackAfterNaturalEnd() {
            if (AVAILABLE_BGMS.size() <= 1) return;
            if (bgmPlayMode == 1) return;
            if (bgmPlayMode == 2) {
                List<String> pool = new ArrayList<>();
                for (String k : AVAILABLE_BGMS) if (!k.equals(selectedBgmKey)) pool.add(k);
                if (!pool.isEmpty()) selectedBgmKey = pool.get(new Random().nextInt(pool.size()));
            } else {
                int idx = AVAILABLE_BGMS.indexOf(selectedBgmKey);
                selectedBgmKey = AVAILABLE_BGMS.get((idx + 1) % AVAILABLE_BGMS.size());
            }
        }

        private static void runLoop() {
            boolean firstStart = true;
            while (running && bgmEnabled && !isWorldExited()) {
                switchRequested = false;
                String key = selectedBgmKey;
                if (key == null || key.isEmpty()) {
                    refreshBgmEntries();
                    key = selectedBgmKey;
                    if (key == null || key.isEmpty()) break;
                }
                Path f = getBgmFolder().resolve(key);
                if (!Files.isRegularFile(f)) {
                    refreshBgmEntries();
                    if (AVAILABLE_BGMS.isEmpty()) break;
                    continue;
                }
                TrackSession session = new TrackSession();
                activeSession = session;
                float startFade = (firstStart || bgmCrossfade) ? 0.0f : 1.0f;
                firstStart = false;

                playFileSession(f, session, startFade);

                if (fadingOut || isWorldExited()) break;
                if (running && bgmEnabled && !switchRequested && !session.fadeOut && !session.stopImmediate) {
                    advanceTrackAfterNaturalEnd();
                }
            }
            running = false;
            activeSession = null;
        }

        private static void playFileSession(Path file, TrackSession session, float startFade) {
            String lo = file.getFileName().toString().toLowerCase(Locale.ROOT);
            Runnable job = () -> {
                if (lo.endsWith(".ogg")) decodeAndStreamOgg(file, session, startFade);
                else decodeAndStreamWav(file, session, startFade);
            };
            if (!bgmCrossfade) {
                job.run();
                return;
            }
            Thread t = new Thread(job, "CarpetGui-BGM-Track");
            t.setDaemon(true);
            t.start();
            waitUntilHandoverOrEnd(t, session);
        }

        private static void waitUntilHandoverOrEnd(Thread t, TrackSession session) {
            while (t.isAlive()) {
                if (!running || !bgmEnabled || session.stopImmediate || isWorldExited()) {
                    session.stopImmediate = true;
                    break;
                }
                if (switchRequested && session.fadeOut) break;
                if (fadingOut && session.fadeOut) break;
                try { Thread.sleep(20L); } catch (InterruptedException ignored) { break; }
            }
        }

        private static float effectiveGain(float fade) {
            float master = 1.0f;
            try {
                MinecraftClient mc = MinecraftClient.getInstance();
                if (mc != null && mc.options != null) master = mc.options.getSoundVolume(SoundCategory.MASTER);
            } catch (Throwable ignored) {}
            return Math.max(0f, Math.min(1f, bgmVolume * Math.max(0.15f, master) * fade));
        }

        private static void streamRawPcm(byte[] pcm, AudioFormat fmt, TrackSession session, float fade) {
            session.format = fmt;
            session.totalBytes = pcm.length;
            session.currentBytePos = 0;
            try {
                DataLine.Info info = new DataLine.Info(SourceDataLine.class, fmt);
                if (!AudioSystem.isLineSupported(info)) return;
                try (SourceDataLine line = (SourceDataLine) AudioSystem.getLine(info)) {
                    line.open(fmt, 8192);
                    line.start();
                    byte[] buf = new byte[2048];
                    int pos = 0;
                    boolean linePaused = false;
                    while (running && bgmEnabled && !session.stopImmediate && !isWorldExited() && pos < pcm.length) {
                        int seek = session.seekBytePos;
                        if (seek >= 0) {
                            session.seekBytePos = -1;
                            pos = Math.max(0, Math.min(pcm.length, seek));
                            line.flush();
                        }
                        if (paused && !session.fadeOut) {
                            if (!linePaused) { line.stop(); linePaused = true; }
                            try { Thread.sleep(25L); } catch (InterruptedException ignored) { break; }
                            continue;
                        }
                        if (linePaused) { line.start(); linePaused = false; }

                        int n = Math.min(buf.length, pcm.length - pos);
                        n -= (n % Math.max(1, fmt.getFrameSize()));
                        if (n <= 0) break;
                        fade = session.fadeOut ? Math.max(0f, fade - 0.012f) : Math.min(1f, fade + 0.015f);
                        float g = effectiveGain(fade);
                        for (int i = 0; i < n; i += 2) {
                            short s = (short) ((pcm[pos + i] & 0xFF) | (pcm[pos + i + 1] << 8));
                            short scaled = (short) Math.max(-32767, Math.min(32767, Math.round(s * g)));
                            buf[i] = (byte) (scaled & 0xFF);
                            buf[i + 1] = (byte) ((scaled >> 8) & 0xFF);
                        }
                        line.write(buf, 0, n);
                        pos += n;
                        session.currentBytePos = pos;
                        if (session.fadeOut && fade <= 0.005f) break;
                    }
                    if (session.stopImmediate || !running || !bgmEnabled || isWorldExited()) {
                        line.stop();
                        line.flush();
                    } else {
                        line.drain();
                    }
                }
            } catch (Throwable ignored) {}
        }

        private static void decodeAndStreamWav(Path file, TrackSession session, float startFade) {
            try (AudioInputStream raw = AudioSystem.getAudioInputStream(file.toFile())) {
                AudioFormat base = raw.getFormat();
                int ch = Math.max(1, Math.min(2, base.getChannels()));
                AudioFormat decodedFmt = new AudioFormat(AudioFormat.Encoding.PCM_SIGNED, base.getSampleRate(), 16,
                        ch, ch * 2, base.getSampleRate(), false);
                try (AudioInputStream din = AudioSystem.getAudioInputStream(decodedFmt, raw)) {
                    byte[] pcm = din.readAllBytes();
                    if (!running || !bgmEnabled || session.stopImmediate || isWorldExited()) return;
                    streamRawPcm(pcm, decodedFmt, session, startFade);
                }
            } catch (Throwable t) {
                t.printStackTrace();
                selectedBgmKey = "";
            }
        }

        private static void decodeAndStreamOgg(Path file, TrackSession session, float startFade) {
            try (InputStream is = Files.newInputStream(file);
                 OggAudioStream ogg = new OggAudioStream(is)) {
                AudioFormat rawFmt = ogg.getFormat();
                int ch = Math.max(1, Math.min(2, rawFmt.getChannels()));
                AudioFormat fmt = new AudioFormat(
                        AudioFormat.Encoding.PCM_SIGNED,
                        rawFmt.getSampleRate(),
                        16,
                        ch,
                        ch * 2,
                        rawFmt.getSampleRate(),
                        false
                );
                if (!AudioSystem.isLineSupported(new DataLine.Info(SourceDataLine.class, fmt))) {
                    fmt = rawFmt;
                }
                ByteBuffer bb = ogg.readAll();
                if (bb == null || !bb.hasRemaining() || !running || !bgmEnabled || session.stopImmediate || isWorldExited()) return;
                byte[] pcm = new byte[bb.remaining()];
                bb.get(pcm);
                streamRawPcm(pcm, fmt, session, startFade);
            } catch (Throwable t) {
                t.printStackTrace();
                selectedBgmKey = "";
            }
        }
    }

    private void playSfx(UiSfx sfx) {
        if (!sfxEnabled || sfxVolume <= 0.005f) return;
        float master = (this.client != null && this.client.options != null)
                ? this.client.options.getSoundVolume(SoundCategory.MASTER) : 1.0f;
        GlassSoundEngine.play(sfx, Math.min(1f, sfxVolume * Math.max(0.15f, master)));
    }

    // 設定・言語・サウンド・写真フォルダ・背景画像管理
    private static Path getSettingsFile() { return FabricLoader.getInstance().getConfigDir().resolve("carpetgui-settings.json"); }
    private static Path getBackgroundFolder() { return FabricLoader.getInstance().getConfigDir().resolve("carpetgui-bg"); }
    private static Path getBgmFolder() { return FabricLoader.getInstance().getConfigDir().resolve("carpetgui-bgm"); }

    private static String normalizeLang(String raw) {
        if (raw == null) return "ja";
        String v = raw.trim().toLowerCase(Locale.ROOT);
        if (v.startsWith("en")) return "en";
        return "ja";
    }

    private static String escapeJson(String s) {
        return s == null ? "" : s.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    private static Integer parseHexString(String raw) {
        if (raw == null) return null;
        String h = raw.trim();
        if (h.startsWith("#")) h = h.substring(1);
        else if (h.startsWith("0x") || h.startsWith("0X")) h = h.substring(2);
        try {
            if (h.matches("^[0-9A-Fa-f]{8}$")) return (int) Long.parseLong(h, 16);
            if (h.matches("^[0-9A-Fa-f]{6}$")) return 0xFF000000 | (int) Long.parseLong(h, 16);
        } catch (Throwable ignored) {}
        return null;
    }

    private static Integer parseHexColor(JsonObject obj, String key) {
        return (key != null && obj.has(key)) ? parseHexString(obj.get(key).getAsString()) : null;
    }

    private static synchronized void ensureSettingsLoaded() {
        if (settingsLoaded) return;
        settingsLoaded = true;
        Path file = getSettingsFile();
        if (!Files.exists(file)) return;
        try {
            JsonElement elem = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8));
            if (elem != null && elem.isJsonObject()) {
                JsonObject obj = elem.getAsJsonObject();
                if (obj.has("usePhotoBackground")) usePhotoBackground = obj.get("usePhotoBackground").getAsBoolean();
                if (obj.has("selectedBackground")) selectedBgKey = obj.get("selectedBackground").getAsString();
                if (obj.has("language")) appLang = normalizeLang(obj.get("language").getAsString());
                else if (obj.has("uiLanguage")) appLang = normalizeLang(obj.get("uiLanguage").getAsString());
                if (obj.has("ruleDetailForceJa")) ruleDetailForceJa = obj.get("ruleDetailForceJa").getAsBoolean();
                if (obj.has("lastBotName")) { String bn = obj.get("lastBotName").getAsString().trim(); if (!bn.isEmpty()) lastBotName = bn; }
                if (obj.has("botHistory") && obj.get("botHistory").isJsonArray()) {
                    RECENT_BOT_NAMES.clear();
                    for (JsonElement el : obj.getAsJsonArray("botHistory")) {
                        String hn = el.getAsString().trim();
                        if (!hn.isEmpty() && !RECENT_BOT_NAMES.contains(hn)) RECENT_BOT_NAMES.add(hn);
                    }
                }
                if (obj.has("botGroups") && obj.get("botGroups").isJsonObject()) {
                    BOT_GROUPS.clear();
                    for (var e : obj.getAsJsonObject("botGroups").entrySet()) {
                        try {
                            int slot = Integer.parseInt(e.getKey());
                            if (slot >= 1 && slot <= 3 && e.getValue().isJsonArray()) {
                                List<String> list = new ArrayList<>();
                                for (JsonElement el : e.getValue().getAsJsonArray()) {
                                    String gn = el.getAsString().trim();
                                    if (!gn.isEmpty() && !list.contains(gn)) list.add(gn);
                                }
                                BOT_GROUPS.put(slot, list);
                            }
                        } catch (NumberFormatException ignored) {}
                    }
                }
                if (obj.has("lastBotInterval")) lastBotInterval = Math.max(1, Math.min(9999, obj.get("lastBotInterval").getAsInt()));
                if (obj.has("lastBotPerTick")) lastBotPerTick = Math.max(1, Math.min(64, obj.get("lastBotPerTick").getAsInt()));
                if (obj.has("playerAfterExecMode")) playerAfterExecMode = Math.max(0, Math.min(2, obj.get("playerAfterExecMode").getAsInt()));
                else if (obj.has("playerCloseAllOnExec")) playerAfterExecMode = obj.get("playerCloseAllOnExec").getAsBoolean() ? 1 : 0;
                if (obj.has("playerSpawnAtLastPos")) playerSpawnAtLastPos = obj.get("playerSpawnAtLastPos").getAsBoolean();
                if (obj.has("botLastPos") && obj.get("botLastPos").isJsonObject()) {
                    BOT_LAST_POS.clear();
                    for (var e : obj.getAsJsonObject("botLastPos").entrySet()) {
                        if (e.getValue().isJsonObject()) {
                            JsonObject po = e.getValue().getAsJsonObject();
                            if (po.has("x") && po.has("y") && po.has("z")) {
                                double x = po.get("x").getAsDouble(), y = po.get("y").getAsDouble(), z = po.get("z").getAsDouble();
                                float yaw = po.has("yaw") ? po.get("yaw").getAsFloat() : 0f;
                                float pitch = po.has("pitch") ? po.get("pitch").getAsFloat() : 0f;
                                String dim = po.has("dim") ? po.get("dim").getAsString() : "minecraft:overworld";
                                BOT_LAST_POS.put(e.getKey(), new BotPos(x, y, z, yaw, pitch, dim));
                            }
                        }
                    }
                }
                if (obj.has("sfxEnabled")) sfxEnabled = obj.get("sfxEnabled").getAsBoolean();
                if (obj.has("sfxVolume")) sfxVolume = (float) clamp01(obj.get("sfxVolume").getAsDouble());
                if (obj.has("sfxPitch")) sfxPitch = Math.max(0.5f, Math.min(1.8f, obj.get("sfxPitch").getAsFloat()));
                if (obj.has("sfxLength")) sfxLength = Math.max(0.5f, Math.min(1.8f, obj.get("sfxLength").getAsFloat()));
                if (obj.has("sfxPreset")) sfxPreset = SoundPreset.fromId(obj.get("sfxPreset").getAsString());
                if (obj.has("bgmEnabled")) bgmEnabled = obj.get("bgmEnabled").getAsBoolean();
                if (obj.has("bgmVolume")) bgmVolume = (float) clamp01(obj.get("bgmVolume").getAsDouble());
                if (obj.has("bgmPlayMode")) bgmPlayMode = Math.max(0, Math.min(2, obj.get("bgmPlayMode").getAsInt()));
                else if (obj.has("bgmRandom")) bgmPlayMode = obj.get("bgmRandom").getAsBoolean() ? 2 : 0;
                if (obj.has("bgmCrossfade")) bgmCrossfade = obj.get("bgmCrossfade").getAsBoolean();
                if (obj.has("bgmKeepPlayingOutsideGui")) bgmKeepPlayingOutsideGui = obj.get("bgmKeepPlayingOutsideGui").getAsBoolean();
                if (obj.has("selectedBgm")) selectedBgmKey = obj.get("selectedBgm").getAsString();
                if (obj.has("bgBlur")) bgBlur = (float) clamp01(obj.get("bgBlur").getAsDouble());
                if (obj.has("bgDim")) bgDim = Math.max(0.0f, Math.min(1.5f, obj.get("bgDim").getAsFloat()));
                if (obj.has("bgBrightness")) bgBrightness = Math.max(0.4f, Math.min(1.4f, obj.get("bgBrightness").getAsFloat()));
                if (obj.has("bgRandom")) bgRandom = obj.get("bgRandom").getAsBoolean();
                if (obj.has("bgSlideshowSec")) bgSlideshowSec = Math.max(0, Math.min(3600, obj.get("bgSlideshowSec").getAsInt()));
                if (obj.has("uiCloseAnimMode")) uiCloseAnimMode = Math.max(0, Math.min(2, obj.get("uiCloseAnimMode").getAsInt()));
                if (obj.has("subchunkMode")) SubchunkBorderRenderer.mode = Math.max(0, Math.min(2, obj.get("subchunkMode").getAsInt()));
                if (obj.has("subchunkThrough")) SubchunkBorderRenderer.throughBlocks = obj.get("subchunkThrough").getAsBoolean();
                if (obj.has("subchunkWidth")) SubchunkBorderRenderer.lineWidth = Math.max(1.0f, Math.min(6.0f, obj.get("subchunkWidth").getAsFloat()));
                if (obj.has("keepFloatingPortals")) PortalItems.keepFloatingPortals = obj.get("keepFloatingPortals").getAsBoolean();
                if (obj.has("uiCloseAnimSpeed")) uiCloseAnimSpeed = Math.max(0.5f, Math.min(2.0f, obj.get("uiCloseAnimSpeed").getAsFloat()));
                if (obj.has("toastEnabled")) toastEnabled = obj.get("toastEnabled").getAsBoolean();
                if (obj.has("uiGlassOpacity")) uiGlassOpacity = Math.max(0.25f, Math.min(1.60f, obj.get("uiGlassOpacity").getAsFloat()));
                if (obj.has("uiBorderOpacity")) uiBorderOpacity = Math.max(0.00f, Math.min(1.60f, obj.get("uiBorderOpacity").getAsFloat()));
                if (obj.has("uiCornerRadiusScale")) uiCornerRadiusScale = Math.max(0.00f, Math.min(1.80f, obj.get("uiCornerRadiusScale").getAsFloat()));
                if (obj.has("uiFontScale")) uiFontScale = Math.max(0.80f, Math.min(1.25f, obj.get("uiFontScale").getAsFloat()));
                if (obj.has("uiGlassFeel")) uiGlassFeel = Math.max(0.00f, Math.min(1.00f, obj.get("uiGlassFeel").getAsFloat()));
                if (obj.has("uiRippleStrength")) uiRippleStrength = Math.max(0.00f, Math.min(1.00f, obj.get("uiRippleStrength").getAsFloat()));
                if (obj.has("uiSpotlightStrength")) uiSpotlightStrength = Math.max(0.00f, Math.min(1.00f, obj.get("uiSpotlightStrength").getAsFloat()));
                if (obj.has("uiModalGlassOpacity")) uiModalGlassOpacity = Math.max(0.25f, Math.min(1.60f, obj.get("uiModalGlassOpacity").getAsFloat()));
                for (ColorSlot s : ColorSlot.values()) {
                    Integer v = parseHexColor(obj, s.jsonKey);
                    if (v == null) v = parseHexColor(obj, s.legacyKey);
                    if (v != null) THEME_COLORS.put(s, v);
                }
            }
        } catch (Throwable ignored) {}
    }

    private static synchronized void saveSettingsToDisk() {
        Path file = getSettingsFile();
        try {
            if (file.getParent() != null) Files.createDirectories(file.getParent());
            StringBuilder sb = new StringBuilder("{\n  \"usePhotoBackground\": ").append(usePhotoBackground);
            sb.append(",\n  \"selectedBackground\": \"").append(escapeJson(selectedBgKey)).append("\"");
            sb.append(",\n  \"language\": \"").append(escapeJson(appLang)).append("\"");
            sb.append(",\n  \"ruleDetailForceJa\": ").append(ruleDetailForceJa);
            sb.append(",\n  \"lastBotName\": \"").append(escapeJson(lastBotName)).append("\"");
            sb.append(",\n  \"botHistory\": [");
            for (int hi = 0; hi < RECENT_BOT_NAMES.size(); hi++) {
                if (hi > 0) sb.append(", ");
                sb.append("\"").append(escapeJson(RECENT_BOT_NAMES.get(hi))).append("\"");
            }
            sb.append("]");
            sb.append(",\n  \"lastBotInterval\": ").append(lastBotInterval);
            sb.append(",\n  \"lastBotPerTick\": ").append(lastBotPerTick);
            sb.append(",\n  \"playerAfterExecMode\": ").append(playerAfterExecMode);
            sb.append(",\n  \"playerSpawnAtLastPos\": ").append(playerSpawnAtLastPos);
            sb.append(",\n  \"botGroups\": {");
            int bgi = 0;
            for (int slot = 1; slot <= 3; slot++) {
                List<String> gl = BOT_GROUPS.get(slot);
                if (gl == null || gl.isEmpty()) continue;
                if (bgi++ > 0) sb.append(", ");
                sb.append("\"").append(slot).append("\": [");
                for (int gi = 0; gi < gl.size(); gi++) {
                    if (gi > 0) sb.append(", ");
                    sb.append("\"").append(escapeJson(gl.get(gi))).append("\"");
                }
                sb.append("]");
            }
            sb.append("}");
            sb.append(",\n  \"botLastPos\": {");
            int bpi = 0;
            for (var e : BOT_LAST_POS.entrySet()) {
                if (bpi++ > 0) sb.append(", ");
                BotPos bp = e.getValue();
                sb.append("\"").append(escapeJson(e.getKey())).append("\": {")
                        .append("\"x\": ").append(String.format(Locale.ROOT, "%.3f", bp.x))
                        .append(", \"y\": ").append(String.format(Locale.ROOT, "%.3f", bp.y))
                        .append(", \"z\": ").append(String.format(Locale.ROOT, "%.3f", bp.z))
                        .append(", \"yaw\": ").append(String.format(Locale.ROOT, "%.2f", bp.yaw))
                        .append(", \"pitch\": ").append(String.format(Locale.ROOT, "%.2f", bp.pitch))
                        .append(", \"dim\": \"").append(escapeJson(bp.dim)).append("\"}");
            }
            sb.append("}");
            sb.append(",\n  \"sfxEnabled\": ").append(sfxEnabled);
            sb.append(",\n  \"sfxVolume\": ").append(String.format(Locale.ROOT, "%.3f", sfxVolume));
            sb.append(",\n  \"sfxPitch\": ").append(String.format(Locale.ROOT, "%.3f", sfxPitch));
            sb.append(",\n  \"sfxLength\": ").append(String.format(Locale.ROOT, "%.3f", sfxLength));
            sb.append(",\n  \"sfxPreset\": \"").append(escapeJson(sfxPreset.id)).append("\"");
            sb.append(",\n  \"bgmEnabled\": ").append(bgmEnabled);
            sb.append(",\n  \"bgmVolume\": ").append(String.format(Locale.ROOT, "%.3f", bgmVolume));
            sb.append(",\n  \"bgmPlayMode\": ").append(bgmPlayMode);
            sb.append(",\n  \"bgmRandom\": ").append(bgmPlayMode == 2);
            sb.append(",\n  \"bgmCrossfade\": ").append(bgmCrossfade);
            sb.append(",\n  \"bgmKeepPlayingOutsideGui\": ").append(bgmKeepPlayingOutsideGui);
            sb.append(",\n  \"selectedBgm\": \"").append(escapeJson(selectedBgmKey)).append("\"");
            sb.append(",\n  \"bgBlur\": ").append(String.format(Locale.ROOT, "%.3f", bgBlur));
            sb.append(",\n  \"bgDim\": ").append(String.format(Locale.ROOT, "%.3f", bgDim));
            sb.append(",\n  \"bgBrightness\": ").append(String.format(Locale.ROOT, "%.3f", bgBrightness));
            sb.append(",\n  \"bgRandom\": ").append(bgRandom);
            sb.append(",\n  \"bgSlideshowSec\": ").append(bgSlideshowSec);
            sb.append(",\n  \"uiCloseAnimMode\": ").append(uiCloseAnimMode);
            sb.append(",\n  \"subchunkMode\": ").append(SubchunkBorderRenderer.mode);
            sb.append(",\n  \"subchunkThrough\": ").append(SubchunkBorderRenderer.throughBlocks);
            sb.append(",\n  \"subchunkWidth\": ").append(String.format(Locale.ROOT, "%.2f", SubchunkBorderRenderer.lineWidth));
            sb.append(",\n  \"keepFloatingPortals\": ").append(PortalItems.keepFloatingPortals);
            sb.append(",\n  \"uiCloseAnimSpeed\": ").append(String.format(Locale.ROOT, "%.3f", uiCloseAnimSpeed));
            sb.append(",\n  \"toastEnabled\": ").append(toastEnabled);
            sb.append(",\n  \"uiGlassOpacity\": ").append(String.format(Locale.ROOT, "%.3f", uiGlassOpacity));
            sb.append(",\n  \"uiBorderOpacity\": ").append(String.format(Locale.ROOT, "%.3f", uiBorderOpacity));
            sb.append(",\n  \"uiCornerRadiusScale\": ").append(String.format(Locale.ROOT, "%.3f", uiCornerRadiusScale));
            sb.append(",\n  \"uiFontScale\": ").append(String.format(Locale.ROOT, "%.3f", uiFontScale));
            sb.append(",\n  \"uiGlassFeel\": ").append(String.format(Locale.ROOT, "%.3f", uiGlassFeel));
            sb.append(",\n  \"uiRippleStrength\": ").append(String.format(Locale.ROOT, "%.3f", uiRippleStrength));
            sb.append(",\n  \"uiSpotlightStrength\": ").append(String.format(Locale.ROOT, "%.3f", uiSpotlightStrength));
            sb.append(",\n  \"uiModalGlassOpacity\": ").append(String.format(Locale.ROOT, "%.3f", uiModalGlassOpacity));
            for (ColorSlot s : ColorSlot.values()) {
                sb.append(",\n  \"").append(s.jsonKey).append("\": \"").append(String.format(Locale.ROOT, "%08X", rawCol(s))).append("\"");
            }
            Files.writeString(file, sb.append("\n}\n").toString(), StandardCharsets.UTF_8);
        } catch (IOException ignored) {}
    }

    private static void openDirectory(Path dir) {
        try {
            Files.createDirectories(dir);
            try {
                Object os = Util.getOperatingSystem();
                for (Class<?> t : new Class<?>[]{Path.class, File.class}) {
                    try { os.getClass().getMethod("open", t).invoke(os, t == Path.class ? dir : dir.toFile()); return; } catch (NoSuchMethodException ignored) {}
                }
            } catch (Throwable ignored) {}
            String osN = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
            new ProcessBuilder(osN.contains("win") ? "explorer.exe" : (osN.contains("mac") ? "open" : "xdg-open"), dir.toAbsolutePath().toString()).start();
        } catch (Throwable ignored) {}
    }

    private static void openBackgroundFolder() { openDirectory(getBackgroundFolder()); }
    private static void openSoundFolder() { openDirectory(getSoundFolder()); }

    private static boolean isSupportedImageFile(Path p) {
        if (!Files.isRegularFile(p)) return false;
        String fn = p.getFileName().toString().toLowerCase(Locale.ROOT);
        return fn.endsWith(".png") || fn.endsWith(".jpg") || fn.endsWith(".jpeg") || fn.endsWith(".gif") || fn.endsWith(".bmp");
    }

    private static long safeLastModified(Path p) { try { return Files.getLastModifiedTime(p).toMillis(); } catch (Throwable ignored) { return 0L; } }

    private static synchronized void refreshBackgroundEntries() {
        AVAILABLE_BACKGROUNDS.clear();
        Set<String> seenKeys = new HashSet<>();

        Path bgDir = getBackgroundFolder();
        if (Files.isDirectory(bgDir)) {
            try (var st = Files.list(bgDir)) {
                List<Path> files = st.filter(CarpetGuiScreen::isSupportedImageFile)
                        .sorted(Comparator.comparingLong(CarpetGuiScreen::safeLastModified).reversed()
                                .thenComparing(p -> p.getFileName().toString().toLowerCase(Locale.ROOT)))
                        .collect(Collectors.toList());
                for (Path p : files) {
                    String fn = p.getFileName().toString();
                    String key = "folder:" + fn;
                    if (seenKeys.add(key)) AVAILABLE_BACKGROUNDS.add(new BgEntry(key, fn, p, null));
                }
            } catch (Throwable ignored) {}
        }

        Path cfgDir = FabricLoader.getInstance().getConfigDir();
        if (Files.isDirectory(cfgDir)) {
            try (var st = Files.list(cfgDir)) {
                List<Path> files = st.filter(CarpetGuiScreen::isSupportedImageFile)
                        .filter(p -> {
                            String lo = p.getFileName().toString().toLowerCase(Locale.ROOT);
                            return lo.startsWith("carpetgui-bg") || lo.startsWith("preview");
                        })
                        .sorted(Comparator.comparingLong(CarpetGuiScreen::safeLastModified).reversed())
                        .collect(Collectors.toList());
                for (Path p : files) {
                    String fn = p.getFileName().toString();
                    String key = "config:" + fn;
                    if (seenKeys.add(key)) AVAILABLE_BACKGROUNDS.add(new BgEntry(key, fn, p, null));
                }
            } catch (Throwable ignored) {}
        }

        String[] builtinCandidates = {
                "/assets/carpetgui/textures/gui/bg.jpg", "/assets/carpetgui/textures/gui/bg.png", "/assets/carpetgui/textures/gui/bg.jpeg",
                "/assets/carpetgui/textures/gui/bg1.jpg", "/assets/carpetgui/textures/gui/bg1.png",
                "/assets/carpetgui/textures/gui/bg2.jpg", "/assets/carpetgui/textures/gui/bg2.png",
                "/assets/carpetgui/textures/gui/bg3.jpg", "/assets/carpetgui/textures/gui/bg3.png",
                "/assets/carpetgui/textures/gui/preview.jpg", "/assets/carpetgui/textures/gui/preview.png",
                "/assets/carpetgui/textures/gui/preview1.jpg", "/assets/carpetgui/textures/gui/preview1.png",
                "/assets/carpetgui/textures/gui/preview2.jpg", "/assets/carpetgui/textures/gui/preview2.png"
        };
        for (String res : builtinCandidates) {
            try (InputStream is = CarpetGuiScreen.class.getResourceAsStream(res)) {
                if (is != null) {
                    String key = "res:" + res;
                    String fn = res.substring(res.lastIndexOf('/') + 1);
                    String disp = fn.startsWith("bg.") ? "内蔵背景" : fn;
                    if (seenKeys.add(key)) AVAILABLE_BACKGROUNDS.add(new BgEntry(key, disp, null, res));
                }
            } catch (Throwable ignored) {}
        }
    }

    private static synchronized BgEntry resolveActiveBackgroundEntry() {
        refreshBackgroundEntries();
        if (AVAILABLE_BACKGROUNDS.isEmpty()) return null;
        if (selectedBgKey != null && !selectedBgKey.isEmpty()) {
            for (BgEntry e : AVAILABLE_BACKGROUNDS) {
                if (e.key.equals(selectedBgKey)) return e;
            }
        }
        BgEntry first = AVAILABLE_BACKGROUNDS.get(0);
        selectedBgKey = first.key;
        return first;
    }

    private static void snapshotCurrentBgAsPrev(MinecraftClient mc) {
        if (!customBgAvailable || customBgImg == null || customBgW <= 0 || customBgH <= 0 || mc == null || mc.getTextureManager() == null) return;
        boolean reuse = (customBgPrevImg != null && customBgPrevTex != null && customBgPrevImg.getWidth() == customBgW && customBgPrevImg.getHeight() == customBgH);
        NativeImage prevImg = reuse ? customBgPrevImg : new NativeImage(customBgW, customBgH, true);
        for (int y = 0; y < customBgH; y++) {
            for (int x = 0; x < customBgW; x++) prevImg.setColorArgb(x, y, customBgImg.getColorArgb(x, y));
        }
        if (reuse) {
            customBgPrevTex.upload();
        } else {
            customBgPrevImg = prevImg;
            customBgPrevTex = registerSmoothTex(mc, TEX_CUSTOM_BG_PREV, prevImg);
        }
        customBgPrevW = customBgW;
        customBgPrevH = customBgH;
        bgCrossfadeAlpha = 0.0f;
    }

    private static synchronized boolean applyPrefetchedRandomBgIfReady() {
        return applyPrefetchedRandomBgIfReady(false);
    }

    private static synchronized boolean applyPrefetchedRandomBgIfReady(boolean crossfade) {
        int[] raw = prefetchedBgPixels;
        if (raw == null) return false;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc == null || mc.getTextureManager() == null) return false;
        if (crossfade) snapshotCurrentBgAsPrev(mc);
        selectedBgKey = prefetchedBgKey;
        customBgRawPixels = raw;
        customBgRawW = prefetchedBgW;
        customBgRawH = prefetchedBgH;
        customBgSourceKey = prefetchedBgKey;
        customBgSourcePath = prefetchedBgPath;
        customBgResourcePath = prefetchedBgRes;
        customBgLastModified = prefetchedBgLastMod;
        customBgAvailable = true;
        appliedBgBlur = -1.0f;
        prefetchedBgPixels = null;
        rebuildCustomBgTextureIfNeeded(true);
        return true;
    }

    private static void prefetchNextRandomBgAsync() {
        if ((!bgRandom && bgSlideshowSec <= 0) || !usePhotoBackground || prefetchingAsync || prefetchedBgPixels != null) return;
        prefetchingAsync = true;
        Thread t = new Thread(() -> {
            try {
                refreshBackgroundEntries();
                if (AVAILABLE_BACKGROUNDS.size() <= 1) return;
                List<BgEntry> pool = new ArrayList<>();
                for (BgEntry e : AVAILABLE_BACKGROUNDS) {
                    if (!e.key.equals(selectedBgKey)) pool.add(e);
                }
                if (pool.isEmpty()) return;
                BgEntry entry = pool.get(new Random().nextInt(pool.size()));
                BufferedImage src = null;
                long lm = 0L;
                if (entry.file != null) {
                    lm = Files.getLastModifiedTime(entry.file).toMillis();
                    src = ImageIO.read(entry.file.toFile());
                } else if (entry.resourcePath != null) {
                    try (InputStream is = CarpetGuiScreen.class.getResourceAsStream(entry.resourcePath)) {
                        if (is != null) src = ImageIO.read(is);
                    }
                }
                if (src != null && src.getWidth() > 0 && src.getHeight() > 0) {
                    int sw = src.getWidth(), sh = src.getHeight(), dw = sw, dh = sh;
                    if (sw > CUSTOM_BG_MAX_DIM || sh > CUSTOM_BG_MAX_DIM) {
                        double sc = Math.min((double) CUSTOM_BG_MAX_DIM / sw, (double) CUSTOM_BG_MAX_DIM / sh);
                        dw = Math.max(1, (int) Math.round(sw * sc)); dh = Math.max(1, (int) Math.round(sh * sc));
                    }
                    BufferedImage argb = new BufferedImage(dw, dh, BufferedImage.TYPE_INT_ARGB);
                    Graphics2D g = argb.createGraphics();
                    g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                    g.drawImage(src, 0, 0, dw, dh, null); g.dispose();
                    int[] raw = new int[dw * dh];
                    argb.getRGB(0, 0, dw, dh, raw, 0, dw);
                    prefetchedBgW = dw; prefetchedBgH = dh;
                    prefetchedBgKey = entry.key; prefetchedBgPath = entry.file;
                    prefetchedBgRes = entry.resourcePath; prefetchedBgLastMod = lm;
                    prefetchedBgPixels = raw;
                }
            } catch (Throwable ignored) {
            } finally {
                prefetchingAsync = false;
            }
        }, "CarpetGui-BgPrefetch");
        t.setDaemon(true);
        t.start();
    }

    private static synchronized void applyPendingBgIfReady() {
        int[] raw = pendingBgPixels;
        if (raw == null) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc == null || mc.getTextureManager() == null) return;
        customBgRawPixels = raw;
        customBgRawW = pendingBgW;
        customBgRawH = pendingBgH;
        customBgSourceKey = pendingBgKey;
        customBgSourcePath = pendingBgPath;
        customBgResourcePath = pendingBgRes;
        customBgLastModified = pendingBgLastMod;
        customBgAvailable = true;
        appliedBgBlur = -1.0f;
        pendingBgPixels = null;
        rebuildCustomBgTextureIfNeeded(true);
    }

    private static synchronized void reloadCustomBackgroundIfNeeded() {
        applyPendingBgIfReady();
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc == null || mc.getTextureManager() == null) return;
        if (customBgAvailable && customBgSourceKey != null && (selectedBgKey == null || selectedBgKey.isEmpty() || selectedBgKey.equals(customBgSourceKey))) {
            try {
                if (customBgSourcePath != null && Files.isRegularFile(customBgSourcePath)) {
                    long lm = Files.getLastModifiedTime(customBgSourcePath).toMillis();
                    if (lm == customBgLastModified) return;
                } else if (customBgResourcePath != null) {
                    return;
                }
            } catch (Throwable ignored) {}
        }
        if (bgLoadingAsync && (selectedBgKey == null || selectedBgKey.equals(bgLoadingKey))) return;
        bgLoadingAsync = true;
        bgLoadingKey = selectedBgKey;
        Thread t = new Thread(() -> {
            try {
                BgEntry entry = resolveActiveBackgroundEntry();
                if (entry == null) {
                    customBgAvailable = false; customBgSourceKey = null; customBgSourcePath = null; customBgResourcePath = null; customBgLastModified = -1L;
                    return;
                }
                BufferedImage src = null;
                long lm = 0L;
                if (entry.file != null) {
                    lm = Files.getLastModifiedTime(entry.file).toMillis();
                    if (customBgAvailable && entry.key.equals(customBgSourceKey) && lm == customBgLastModified) return;
                    src = ImageIO.read(entry.file.toFile());
                } else if (entry.resourcePath != null) {
                    if (customBgAvailable && entry.key.equals(customBgSourceKey)) return;
                    try (InputStream is = CarpetGuiScreen.class.getResourceAsStream(entry.resourcePath)) {
                        if (is != null) src = ImageIO.read(is);
                    }
                }
                if (src != null && src.getWidth() > 0 && src.getHeight() > 0) {
                    int sw = src.getWidth(), sh = src.getHeight(), dw = sw, dh = sh;
                    if (sw > CUSTOM_BG_MAX_DIM || sh > CUSTOM_BG_MAX_DIM) {
                        double sc = Math.min((double) CUSTOM_BG_MAX_DIM / sw, (double) CUSTOM_BG_MAX_DIM / sh);
                        dw = Math.max(1, (int) Math.round(sw * sc)); dh = Math.max(1, (int) Math.round(sh * sc));
                    }
                    BufferedImage argb = new BufferedImage(dw, dh, BufferedImage.TYPE_INT_ARGB);
                    Graphics2D g = argb.createGraphics();
                    g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                    g.drawImage(src, 0, 0, dw, dh, null); g.dispose();
                    int[] raw = new int[dw * dh];
                    argb.getRGB(0, 0, dw, dh, raw, 0, dw);
                    pendingBgW = dw; pendingBgH = dh;
                    pendingBgKey = entry.key; pendingBgPath = entry.file; pendingBgRes = entry.resourcePath; pendingBgLastMod = lm;
                    pendingBgPixels = raw;
                }
            } catch (Throwable ignored) {
            } finally {
                bgLoadingAsync = false;
            }
        }, "CarpetGui-BgLoader");
        t.setDaemon(true);
        t.start();
    }

    private static synchronized void rebuildCustomBgTextureIfNeeded(boolean force) {
        if (!customBgAvailable || customBgRawPixels == null || customBgRawW <= 0 || customBgRawH <= 0) return;
        if (!force && Math.abs(bgBlur - appliedBgBlur) < 0.005f) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc == null || mc.getTextureManager() == null) return;
        appliedBgBlur = bgBlur;
        if (bgBlur <= 0.01f) {
            uploadCustomBgPixels(mc, customBgRawPixels, customBgRawW, customBgRawH);
            return;
        }
        int maxD = 480;
        double sc = Math.min(1.0, (double) maxD / Math.max(customBgRawW, customBgRawH));
        int bw = Math.max(8, (int) Math.round(customBgRawW * sc));
        int bh = Math.max(8, (int) Math.round(customBgRawH * sc));
        int[] buf = new int[bw * bh];
        for (int y = 0; y < bh; y++) {
            int sy = Math.min(customBgRawH - 1, (int) ((y + 0.5) / bh * customBgRawH));
            int sRow = sy * customBgRawW, dRow = y * bw;
            for (int x = 0; x < bw; x++) {
                int sx = Math.min(customBgRawW - 1, (int) ((x + 0.5) / bw * customBgRawW));
                buf[dRow + x] = customBgRawPixels[sRow + sx];
            }
        }
        int rad = Math.max(1, Math.round(bgBlur * 18.0f * (Math.max(bw, bh) / (float) maxD)));
        int[] tmp = new int[bw * bh];
        for (int pass = 0; pass < 3; pass++) {
            boxBlurH(buf, tmp, bw, bh, rad);
            boxBlurV(tmp, buf, bw, bh, rad);
        }
        uploadCustomBgPixels(mc, buf, bw, bh);
    }

    private static void uploadCustomBgPixels(MinecraftClient mc, int[] pixels, int w, int h) {
        boolean reuse = (customBgImg != null && customBgTex != null && customBgImg.getWidth() == w && customBgImg.getHeight() == h);
        NativeImage img = reuse ? customBgImg : new NativeImage(w, h, true);
        for (int y = 0; y < h; y++) {
            int row = y * w;
            for (int x = 0; x < w; x++) img.setColorArgb(x, y, pixels[row + x]);
        }
        if (reuse) {
            customBgTex.upload();
        } else {
            customBgImg = img;
            customBgTex = registerSmoothTex(mc, TEX_CUSTOM_BG, img);
        }
        customBgW = w;
        customBgH = h;
    }

    private static void boxBlurH(int[] src, int[] dst, int w, int h, int r) {
        float inv = 1.0f / (r * 2 + 1);
        for (int y = 0; y < h; y++) {
            int row = y * w;
            int sumR = 0, sumG = 0, sumB = 0;
            for (int i = -r; i <= r; i++) {
                int p = src[row + Math.max(0, Math.min(w - 1, i))];
                sumR += (p >>> 16) & 0xFF; sumG += (p >>> 8) & 0xFF; sumB += p & 0xFF;
            }
            for (int x = 0; x < w; x++) {
                dst[row + x] = 0xFF000000 | (clampByte(Math.round(sumR * inv)) << 16)
                        | (clampByte(Math.round(sumG * inv)) << 8) | clampByte(Math.round(sumB * inv));
                int addX = Math.min(w - 1, x + r + 1), remX = Math.max(0, x - r);
                int pAdd = src[row + addX], pRem = src[row + remX];
                sumR += ((pAdd >>> 16) & 0xFF) - ((pRem >>> 16) & 0xFF);
                sumG += ((pAdd >>> 8) & 0xFF) - ((pRem >>> 8) & 0xFF);
                sumB += (pAdd & 0xFF) - (pRem & 0xFF);
            }
        }
    }

    private static void boxBlurV(int[] src, int[] dst, int w, int h, int r) {
        float inv = 1.0f / (r * 2 + 1);
        for (int x = 0; x < w; x++) {
            int sumR = 0, sumG = 0, sumB = 0;
            for (int i = -r; i <= r; i++) {
                int p = src[Math.max(0, Math.min(h - 1, i)) * w + x];
                sumR += (p >>> 16) & 0xFF; sumG += (p >>> 8) & 0xFF; sumB += p & 0xFF;
            }
            for (int y = 0; y < h; y++) {
                dst[y * w + x] = 0xFF000000 | (clampByte(Math.round(sumR * inv)) << 16)
                        | (clampByte(Math.round(sumG * inv)) << 8) | clampByte(Math.round(sumB * inv));
                int addY = Math.min(h - 1, y + r + 1), remY = Math.max(0, y - r);
                int pAdd = src[addY * w + x], pRem = src[remY * w + x];
                sumR += ((pAdd >>> 16) & 0xFF) - ((pRem >>> 16) & 0xFF);
                sumG += ((pAdd >>> 8) & 0xFF) - ((pRem >>> 8) & 0xFF);
                sumB += (pAdd & 0xFF) - (pRem & 0xFF);
            }
        }
    }

    private boolean isPhotoBackgroundActive() { return usePhotoBackground && customBgAvailable; }

    private void renderSingleBgTexture(DrawContext ctx, Identifier tex, int texW, int texH, float alpha) {
        if (texW <= 0 || texH <= 0 || alpha <= 0.005f) return;
        double sA = (double) this.width / Math.max(1, this.height), iA = (double) texW / Math.max(1, texH);
        int rW, rH; float u, v;
        if (iA > sA) { rH = texH; rW = Math.max(1, Math.min(texW, (int) Math.round(texH * sA))); u = (texW - rW) * 0.5f; v = 0f; }
        else { rW = texW; rH = Math.max(1, Math.min(texH, (int) Math.round(texW / sA))); u = 0f; v = (texH - rH) * 0.42f; }
        int br = clampByte(Math.round(Math.min(1.0f, bgBrightness) * 255f));
        int tint = (clampByte(Math.round(255f * alpha)) << 24) | (br << 16) | (br << 8) | br;
        ctx.drawTexture(RenderLayer::getGuiTextured, tex, 0, 0, u, v, this.width, this.height, rW, rH, texW, texH, tint);
        if (bgBrightness > 1.005f) {
            int liftA = clampByte(Math.round((bgBrightness - 1.0f) * 0.45f * 255f * alpha));
            if (liftA > 0) ctx.fill(0, 0, this.width, this.height, (liftA << 24) | 0x00FFFFFF);
        }
    }

    private void renderCustomBackground(DrawContext ctx, float alpha) {
        if (!customBgAvailable || customBgW <= 0 || customBgH <= 0 || alpha <= 0.005f) return;
        if (bgCrossfadeAlpha < 0.999f && customBgPrevTex != null && customBgPrevW > 0 && customBgPrevH > 0) {
            float t = bgCrossfadeAlpha;
            float eased = t * t * (3.0f - 2.0f * t);
            renderSingleBgTexture(ctx, TEX_CUSTOM_BG_PREV, customBgPrevW, customBgPrevH, alpha);
            renderSingleBgTexture(ctx, TEX_CUSTOM_BG, customBgW, customBgH, alpha * eased);
        } else {
            renderSingleBgTexture(ctx, TEX_CUSTOM_BG, customBgW, customBgH, alpha);
        }
    }

    // テキストヘルパー
    private static String stripFormattingCodes(String s) { return (s == null || s.indexOf('§') < 0) ? s : s.replaceAll("§.", ""); }
    private int textWidth(String s, boolean t) { return (s == null || s.isEmpty()) ? 0 : (SmoothFont.ensureReady() ? (int) Math.ceil(SmoothFont.getWidth(s, t)) : this.textRenderer.getWidth(s)); }
    private int textWidth(String s) { return textWidth(s, false); }
    private void drawSmoothText(DrawContext ctx, String s, float x, float y, int c, boolean t) {
        if (s == null || s.isEmpty()) return;
        if (SmoothFont.ensureReady()) SmoothFont.draw(ctx, s, x, y, c, t, true);
        else ctx.drawText(this.textRenderer, s, Math.round(x), Math.round(y), c, false);
    }
    private void drawSmoothText(DrawContext ctx, String s, float x, float y, int c) { drawSmoothText(ctx, s, x, y, c, false); }
    private void drawSmoothCenteredText(DrawContext ctx, String s, float cx, float y, int c, boolean t, boolean snap) {
        if (s == null || s.isEmpty()) return;
        if (SmoothFont.ensureReady()) SmoothFont.draw(ctx, s, cx - SmoothFont.getWidth(s, t) * 0.5f, y, c, t, snap);
        else ctx.drawText(this.textRenderer, s, Math.round(cx - this.textRenderer.getWidth(s) * 0.5f), Math.round(y), c, false);
    }
    private void drawSmoothCenteredText(DrawContext ctx, String s, float cx, float y, int c) { drawSmoothCenteredText(ctx, s, cx, y, c, false, true); }

    private String trimSmoothText(String text, int maxW, boolean ellipsis) {
        if (text == null || text.isEmpty() || maxW <= 0) return "";
        if (!SmoothFont.ensureReady()) {
            String c = this.textRenderer.trimToWidth(text, maxW);
            return (ellipsis && !c.equals(text) && c.length() > 2) ? c.substring(0, c.length() - 1) + "…" : c;
        }
        if (SmoothFont.getWidth(text, false) <= maxW) return text;
        float lim = Math.max(0f, maxW - (ellipsis ? SmoothFont.getCharWidth('…', false) : 0f)), w = 0f;
        int end = 0;
        for (int i = 0; i < text.length(); i++) {
            float cw = SmoothFont.getCharWidth(text.charAt(i), false);
            if (w + cw > lim) break;
            w += cw; end = i + 1;
        }
        return ellipsis ? text.substring(0, end) + "…" : text.substring(0, end);
    }

    private List<String> wrapSmoothLines(String text, int maxW, boolean title) {
        List<String> out = new ArrayList<>();
        if (text == null || text.isEmpty()) return out;
        if (!SmoothFont.ensureReady()) {
            for (String para : text.split("\r?\n")) {
                if (para.isEmpty()) { out.add(""); continue; }
                String rem = para;
                while (!rem.isEmpty()) {
                    String p = this.textRenderer.trimToWidth(rem, Math.max(16, maxW));
                    if (p.isEmpty()) p = rem.substring(0, 1);
                    out.add(p); rem = rem.substring(p.length());
                }
            }
            return out;
        }
        float lim = Math.max(16f, (float) maxW);
        for (String para : text.split("\r?\n")) {
            if (para.isEmpty()) { out.add(""); continue; }
            int st = 0, len = para.length();
            while (st < len) {
                float w = 0f; int i = st, sp = -1;
                while (i < len) {
                    char c = para.charAt(i);
                    float cw = SmoothFont.getCharWidth(c, title);
                    if (w + cw > lim && i > st) break;
                    w += cw; if (c == ' ') sp = i; i++;
                }
                if (i < len && sp > st && para.charAt(i) < 128 && para.charAt(i - 1) < 128) { out.add(para.substring(st, sp)); st = sp + 1; }
                else { out.add(para.substring(st, i)); st = i; }
            }
        }
        return out;
    }

    private TextFieldWidget createSmoothField(int x, int y, int w, int h, String label) {
        return new TextFieldWidget(this.textRenderer, x, y, w, h, Text.literal(label)) {
            @Override
            public void renderWidget(DrawContext ctx, int mx, int my, float d) {
                if (!this.visible) return;
                if (!SmoothFont.ensureReady()) { super.renderWidget(ctx, mx, my, d); return; }
                String txt = this.getText();
                SmoothFont.ensureChars(txt, false); SmoothFont.uploadAllDirty();
                int fx = this.getX(), fy = this.getY(), fw = this.getWidth(), fh = this.getHeight();
                int cur = Math.max(0, Math.min(txt.length(), this.getCursor()));
                float curX = SmoothFont.getWidth(txt.substring(0, cur), false), scrollX = Math.max(0f, curX - (fw - 4));
                ctx.enableScissor(fx - 1, fy - 2, fx + fw + 1, fy + fh + 2);
                int txtCol = (this == CarpetGuiScreen.this.searchField) ? uiCol(ColorSlot.SEARCH_TEXT) : FIX_TXT_MAIN;
                if (!txt.isEmpty()) SmoothFont.draw(ctx, txt, fx - scrollX, fy + Math.max(0f, (fh - 8f) * 0.5f), txtCol, false, true);
                if (this.isFocused() && ((System.currentTimeMillis() / 500L) % 2L == 0L)) {
                    int cx = Math.round(fx + curX - scrollX);
                    ctx.fill(cx, fy + 1, cx + 1, fy + Math.min(fh, 8), FIX_SKY);
                }
                ctx.disableScissor();
            }
        };
    }

    private record OptionRect(String option, int x, int y, int w, int h) {}
    private record TabRect(String name, int x, int w) {}
    private record SwatchRect(int argb, int x, int y, int size) {}
    private record UiMaskRect(int x, int y, int w, int h, int radius) {}

    private static class DissolveShard {
        float x, y, vx, vy, life, maxLife; int size, rgb;
        DissolveShard(float x, float y, float vx, float vy, float mL, int sz, int rgb) {
            this.x = x; this.y = y; this.vx = vx; this.vy = vy; this.maxLife = mL; this.size = sz; this.rgb = rgb;
        }
    }

    private static volatile boolean prewarmStarted = false;

    /** クライアント初期化時などに呼ぶと、初回GUIオープン前の裏で重い初期化を完了させます */
    public static void prewarmAsync() {
        if (prewarmStarted) return;
        prewarmStarted = true;
        ensureSettingsLoaded(); ensureFavoritesLoaded(); ensurePresetsLoaded(); ensureModLangsLoaded();
        if (usePhotoBackground) {
            if (bgRandom || bgSlideshowSec > 0) prefetchNextRandomBgAsync();
            else reloadCustomBackgroundIfNeeded();
        }
        Thread t = new Thread(() -> {
            try {
                prebuildUiImagesAsync();
                CarpetGuiTranslations.getRuleName("");
                SmoothFont.prewarmAwtSubsystem();
                GlassSoundEngine.rebuildBankIfNeeded(false);
                findExtensionSettingsManagersSync();
            } catch (Throwable ignored) {}
        }, "CarpetGui-Prewarm");
        t.setDaemon(true);
        t.start();
    }

    public CarpetGuiScreen() {
        super(Text.literal("Carpet Mod GUI"));
        ensureChatFilterRegistered(); ensureSettingsLoaded(); ensureFavoritesLoaded(); ensurePresetsLoaded(); ensureModLangsLoaded();
    }

    private static synchronized void ensureChatFilterRegistered() {
        if (chatFilterRegistered) return;
        chatFilterRegistered = true;
        ClientReceiveMessageEvents.ALLOW_GAME.register((msg, overlay) -> overlay || System.currentTimeMillis() >= suppressGameMsgUntilMs);
    }

    private static void beginChatSuppression(long ms) {
        ensureChatFilterRegistered();
        suppressGameMsgUntilMs = Math.max(suppressGameMsgUntilMs, System.currentTimeMillis() + ms);
    }

    private static synchronized void ensureModLangsLoaded() {
        if (modLangsStarted) return;
        modLangsStarted = true;
        Thread t = new Thread(() -> {
            try {
            for (ModContainer mod : FabricLoader.getInstance().getAllMods()) {
                String id = mod.getMetadata().getId().toLowerCase(Locale.ROOT);
                if (id.equals("minecraft") || id.equals("java") || id.equals("fabricloader")
                        || id.equals("mixinextras") || (id.startsWith("fabric-") && !id.contains("carpet"))) continue;
                for (Path root : mod.getRootPaths()) {
                    Path ad = root.resolve("assets"); if (!Files.isDirectory(ad)) continue;
                    try (var w = Files.walk(ad, 6)) {
                        w.filter(Files::isRegularFile).forEach(p -> {
                            String rel = ad.relativize(p).toString().replace('\\', '/').toLowerCase(Locale.ROOT);
                            if (!rel.contains("/lang/")) return;
                            boolean ja = rel.endsWith("/ja_jp.json") || rel.endsWith("/ja_jp.yml");
                            boolean en = rel.endsWith("/en_us.json") || rel.endsWith("/en_us.yml");
                            boolean zh = rel.endsWith("/zh_cn.json") || rel.endsWith("/zh_cn.yml");
                            if (!ja && !en && !zh) return;
                            try {
                                String c = Files.readString(p, StandardCharsets.UTF_8);
                                if (!c.toLowerCase(Locale.ROOT).contains("rule")) return;
                                Map<String, String> flat = new LinkedHashMap<>();
                                if (rel.endsWith(".json")) collectJsonStrings("", JsonParser.parseString(c), flat);
                                else collectYmlStrings(c, flat);
                                if (ja) indexLangEntries(flat, MOD_DESC_JA, MOD_EXTRA_JA);
                                else if (en) indexLangEntries(flat, MOD_DESC_EN, MOD_EXTRA_EN);
                                else indexLangEntries(flat, MOD_DESC_ZH, MOD_EXTRA_ZH);
                            } catch (Throwable ignored) {}
                        });
                    } catch (Throwable ignored) {}
                }
            }
            } catch (Throwable ignored) {}
        }, "CarpetGui-LangLoader");
        t.setDaemon(true);
        t.start();
    }

    private static void collectJsonStrings(String pfx, JsonElement el, Map<String, String> out) {
        if (el == null || el.isJsonNull()) return;
        if (el.isJsonObject()) for (var e : el.getAsJsonObject().entrySet()) collectJsonStrings(pfx.isEmpty() ? e.getKey() : pfx + "." + e.getKey(), e.getValue(), out);
        else if (el.isJsonArray()) { int i = 0; for (JsonElement it : el.getAsJsonArray()) collectJsonStrings(pfx + "." + (i++), it, out); }
        else if (el.isJsonPrimitive() && el.getAsJsonPrimitive().isString()) out.put(pfx, el.getAsString());
    }

    private static void collectYmlStrings(String content, Map<String, String> out) {
        Deque<Integer> ind = new ArrayDeque<>(); Deque<String> ks = new ArrayDeque<>(); int li = 0;
        for (String raw : content.split("\r?\n")) {
            String tr = raw.trim(); if (tr.isEmpty() || tr.startsWith("#")) continue;
            int id = 0; while (id < raw.length() && raw.charAt(id) == ' ') id++;
            if (tr.startsWith("- ") && !ks.isEmpty()) {
                while (!ind.isEmpty() && ind.peek() > id) { ind.pop(); ks.pop(); }
                String v = stripQuotes(tr.substring(2).trim());
                if (!v.isEmpty()) out.put(joinStack(ks) + "." + (li++), v.replace("\\n", "\n"));
                continue;
            }
            int col = tr.indexOf(':'); if (col <= 0) continue;
            String k = stripQuotes(tr.substring(0, col).trim()), v = tr.substring(col + 1).trim();
            while (!ind.isEmpty() && ind.peek() >= id) { ind.pop(); ks.pop(); }
            li = 0;
            if (v.isEmpty()) { ind.push(id); ks.push(k); }
            else { String p = joinStack(ks); out.put(p.isEmpty() ? k : p + "." + k, stripQuotes(v).replace("\\n", "\n")); }
        }
    }

    private static String stripQuotes(String s) {
        return (s.length() >= 2 && ((s.startsWith("\"") && s.endsWith("\"")) || (s.startsWith("'") && s.endsWith("'")))) ? s.substring(1, s.length() - 1) : s;
    }

    private static String joinStack(Deque<String> st) {
        StringBuilder sb = new StringBuilder(); Iterator<String> it = st.descendingIterator();
        while (it.hasNext()) { if (sb.length() > 0) sb.append('.'); sb.append(it.next()); }
        return sb.toString();
    }

    private static void indexLangEntries(Map<String, String> flat, Map<String, String> desc, Map<String, List<String>> ex) {
        for (var e : flat.entrySet()) {
            String v = e.getValue(); if (v == null || v.isBlank()) continue;
            String rk = e.getKey(), lo = rk.toLowerCase(Locale.ROOT), rest;
            if (lo.startsWith("rule.")) rest = rk.substring(5);
            else { int idx = lo.lastIndexOf(".rule."); if (idx < 0) continue; rest = rk.substring(idx + 6); }
            int dot = rest.indexOf('.'); if (dot <= 0) continue;
            String rn = rest.substring(0, dot).toLowerCase(Locale.ROOT), fl = rest.substring(dot + 1).toLowerCase(Locale.ROOT);
            if (fl.equals("desc") || fl.equals("description")) desc.putIfAbsent(rn, v.trim());
            else if (fl.equals("extra") || fl.startsWith("extra.")) {
                List<String> l = ex.computeIfAbsent(rn, k -> new CopyOnWriteArrayList<>());
                String cl = v.trim(); if (!l.contains(cl)) l.add(cl);
            }
        }
    }

    private String getRuntimeCarpetDesc(CarpetRule<?> rule) {
        try {
            Object r = RuleHelper.class.getMethod("translatedDescription", CarpetRule.class).invoke(null, rule);
            if (r instanceof String s && !s.isBlank() && !s.equals(rule.name()) && !s.startsWith("carpet.rule.")) return s.trim();
        } catch (Throwable ignored) {}
        try {
            Object r = Class.forName("carpet.utils.Translations").getMethod("trOrNull", String.class).invoke(null, "carpet.rule." + rule.name() + ".desc");
            if (r instanceof String s && !s.isBlank()) return s.trim();
        } catch (Throwable ignored) {}
        return null;
    }

    private List<String> getRuntimeCarpetExtras(CarpetRule<?> rule) {
        List<String> ex = new ArrayList<>();
        try {
            Object r = rule.getClass().getMethod("extraInfo").invoke(rule);
            if (r instanceof Collection<?> c) for (Object o : c) { String s = (o instanceof Text t) ? t.getString() : String.valueOf(o); if (s != null && !s.isBlank()) ex.add(s.trim()); }
        } catch (Throwable ignored) {}
        if (ex.isEmpty()) {
            try {
                Method m = Class.forName("carpet.utils.Translations").getMethod("trOrNull", String.class);
                for (int i = 0; i < 10; i++) {
                    Object r = m.invoke(null, "carpet.rule." + rule.name() + ".extra." + i);
                    if (r instanceof String s && !s.isBlank()) ex.add(s.trim()); else break;
                }
            } catch (Throwable ignored) {}
        }
        return ex;
    }

    private static void putPrebuiltIfAbsent(Identifier id, Supplier<NativeImage> builder) {
        if (uiTexturesReady || PREBUILT_UI_IMAGES.containsKey(id)) return;
        NativeImage img = builder.get();
        if (uiTexturesReady) { img.close(); return; }
        NativeImage prev = PREBUILT_UI_IMAGES.putIfAbsent(id, img);
        if (prev != null) img.close();
    }

    private static NativeImage takePrebuiltOrBuild(Identifier id, Supplier<NativeImage> builder) {
        NativeImage img = PREBUILT_UI_IMAGES.remove(id);
        return (img != null) ? img : builder.get();
    }

    private static void prebuildUiImagesAsync() {
        putPrebuiltIfAbsent(TEX_TRACK_PILL, () -> buildPillImage(TOGGLE_TEX_W, TOGGLE_TEX_H, 0xFFFFFFFF));
        putPrebuiltIfAbsent(TEX_KNOB, () -> buildKnobImage(KNOB_TEX_SIZE));
        putPrebuiltIfAbsent(TEX_SLIDER_KNOB, () -> buildSliderKnobImage(SLIDER_KNOB_TEX_SIZE));
        putPrebuiltIfAbsent(TEX_GLASS_FILL, () -> buildGlassImage(ROUND_TEX_SIZE, ROUND_TEX_CORNER, false));
        putPrebuiltIfAbsent(TEX_GLASS_BORDER, () -> buildGlassImage(ROUND_TEX_SIZE, ROUND_TEX_CORNER, true));
        putPrebuiltIfAbsent(TEX_GLASS_LIQUID, () -> buildLiquidGlassImage(ROUND_TEX_SIZE, ROUND_TEX_CORNER));
        putPrebuiltIfAbsent(TEX_GLASS_SHADOW, () -> buildGlassShadowImage(ROUND_TEX_SIZE, ROUND_TEX_CORNER));
        putPrebuiltIfAbsent(TEX_RIPPLE, () -> buildRippleImage(FX_TEX_SIZE));
        putPrebuiltIfAbsent(TEX_STAR_OFF, () -> buildStarImage(STAR_TEX_SIZE, false));
        putPrebuiltIfAbsent(TEX_STAR_ON, () -> buildStarImage(STAR_TEX_SIZE, true));
        putPrebuiltIfAbsent(TEX_RESET, () -> buildResetIconImage(ICON_TEX_SIZE));
        putPrebuiltIfAbsent(TEX_SEARCH, () -> buildSearchIconImage(ICON_TEX_SIZE));
        putPrebuiltIfAbsent(TEX_CLEAR, () -> buildClearIconImage(ICON_TEX_SIZE));
        putPrebuiltIfAbsent(TEX_ARROW_DOWN, () -> buildChevronIconImage(ICON_TEX_SIZE, false));
        putPrebuiltIfAbsent(TEX_ARROW_UP, () -> buildChevronIconImage(ICON_TEX_SIZE, true));
        putPrebuiltIfAbsent(TEX_TRI_LEFT, () -> buildTriangleIconImage(ICON_TEX_SIZE, true));
        putPrebuiltIfAbsent(TEX_TRI_RIGHT, () -> buildTriangleIconImage(ICON_TEX_SIZE, false));
    }

    // 動的UIテクスチャ生成（事前生成済みNativeImageを優先してGL登録のみ行う）
    private static void ensureUiTextures() {
        if (uiTexturesReady) return;
        uiTexturesReady = true;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc == null || mc.getTextureManager() == null) return;

        registerSmoothTex(mc, TEX_TRACK_PILL, takePrebuiltOrBuild(TEX_TRACK_PILL, () -> buildPillImage(TOGGLE_TEX_W, TOGGLE_TEX_H, 0xFFFFFFFF)));
        registerSmoothTex(mc, TEX_KNOB, takePrebuiltOrBuild(TEX_KNOB, () -> buildKnobImage(KNOB_TEX_SIZE)));
        registerSmoothTex(mc, TEX_SLIDER_KNOB, takePrebuiltOrBuild(TEX_SLIDER_KNOB, () -> buildSliderKnobImage(SLIDER_KNOB_TEX_SIZE)));
        registerSmoothTex(mc, TEX_GLASS_FILL, takePrebuiltOrBuild(TEX_GLASS_FILL, () -> buildGlassImage(ROUND_TEX_SIZE, ROUND_TEX_CORNER, false)));
        registerSmoothTex(mc, TEX_GLASS_BORDER, takePrebuiltOrBuild(TEX_GLASS_BORDER, () -> buildGlassImage(ROUND_TEX_SIZE, ROUND_TEX_CORNER, true)));
        registerSmoothTex(mc, TEX_GLASS_LIQUID, takePrebuiltOrBuild(TEX_GLASS_LIQUID, () -> buildLiquidGlassImage(ROUND_TEX_SIZE, ROUND_TEX_CORNER)));
        registerSmoothTex(mc, TEX_GLASS_SHADOW, takePrebuiltOrBuild(TEX_GLASS_SHADOW, () -> buildGlassShadowImage(ROUND_TEX_SIZE, ROUND_TEX_CORNER)));
        registerSmoothTex(mc, TEX_RIPPLE, takePrebuiltOrBuild(TEX_RIPPLE, () -> buildRippleImage(FX_TEX_SIZE)));
        registerSmoothTex(mc, TEX_STAR_OFF, takePrebuiltOrBuild(TEX_STAR_OFF, () -> buildStarImage(STAR_TEX_SIZE, false)));
        registerSmoothTex(mc, TEX_STAR_ON, takePrebuiltOrBuild(TEX_STAR_ON, () -> buildStarImage(STAR_TEX_SIZE, true)));
        registerSmoothTex(mc, TEX_RESET, takePrebuiltOrBuild(TEX_RESET, () -> buildResetIconImage(ICON_TEX_SIZE)));
        registerSmoothTex(mc, TEX_SEARCH, takePrebuiltOrBuild(TEX_SEARCH, () -> buildSearchIconImage(ICON_TEX_SIZE)));
        registerSmoothTex(mc, TEX_CLEAR, takePrebuiltOrBuild(TEX_CLEAR, () -> buildClearIconImage(ICON_TEX_SIZE)));
        registerSmoothTex(mc, TEX_ARROW_DOWN, takePrebuiltOrBuild(TEX_ARROW_DOWN, () -> buildChevronIconImage(ICON_TEX_SIZE, false)));
        registerSmoothTex(mc, TEX_ARROW_UP, takePrebuiltOrBuild(TEX_ARROW_UP, () -> buildChevronIconImage(ICON_TEX_SIZE, true)));
        registerSmoothTex(mc, TEX_TRI_LEFT, takePrebuiltOrBuild(TEX_TRI_LEFT, () -> buildTriangleIconImage(ICON_TEX_SIZE, true)));
        registerSmoothTex(mc, TEX_TRI_RIGHT, takePrebuiltOrBuild(TEX_TRI_RIGHT, () -> buildTriangleIconImage(ICON_TEX_SIZE, false)));

        for (NativeImage leftover : PREBUILT_UI_IMAGES.values()) {
            try { leftover.close(); } catch (Throwable ignored) {}
        }
        PREBUILT_UI_IMAGES.clear();
    }

    private static void ensurePickerTextures() {
        if (pickerTexturesReady) return;
        pickerTexturesReady = true;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc == null || mc.getTextureManager() == null) return;
        registerSmoothTex(mc, TEX_COLOR_WHEEL, buildColorWheelImage(WHEEL_TEX_SIZE));
        registerSmoothTex(mc, TEX_WHEEL_RING, buildWheelRingImage(WHEEL_RING_TEX_SIZE));
        registerSmoothTex(mc, TEX_SLIDER_THUMB, buildSliderThumbImage(THUMB_TEX_W, THUMB_TEX_H));

        pickerBrightImg = new NativeImage(PICKER_BAR_TEX_W, PICKER_BAR_TEX_H, true);
        pickerBrightTex = registerSmoothTex(mc, TEX_PICKER_BRIGHT, pickerBrightImg);
        pickerAlphaImg = new NativeImage(PICKER_BAR_TEX_W, PICKER_BAR_TEX_H, true);
        pickerAlphaTex = registerSmoothTex(mc, TEX_PICKER_ALPHA, pickerAlphaImg);
    }

    private static NativeImageBackedTexture registerSmoothTex(MinecraftClient mc, Identifier id, NativeImage img) {
        NativeImageBackedTexture tex = new NativeImageBackedTexture(img);
        tex.setFilter(true, false);
        mc.getTextureManager().registerTexture(id, tex);
        tex.setFilter(true, false);
        return tex;
    }

    private static NativeImage buildLiquidGlassImage(int size, int cornerR) {
        NativeImage img = new NativeImage(size, size, true);
        double sc = size / 128.0;
        double half = (size - 1.0) / 2.0, r = cornerR - 2.5 * sc, b = half - r - 1.5 * sc, aa = 3.2 * sc;
        // Apple Liquid Glass 風のSDF屈折リム：
        // 極細シャープな対角ツインスペキュラ＋内側の柔らかいメニスカス厚み＋ごく淡いプリズム分散色
        double lx = -0.74, ly = -0.67;
        for (int y = 0; y < size; y++) {
            double ny = y / (double) (size - 1);
            for (int x = 0; x < size; x++) {
                double nxPos = x / (double) (size - 1);
                double dx = x - half, dy = y - half;
                double qx = Math.abs(dx) - b, qy = Math.abs(dy) - b;
                double ox = Math.max(0.0, qx), oy = Math.max(0.0, qy);
                double outLen = Math.hypot(ox, oy);
                double dist = outLen + Math.min(0.0, Math.max(qx, qy)) - r;

                double mask = clamp01(0.5 - dist / aa);
                if (mask <= 0.001) {
                    img.setColorArgb(x, y, 0x00FFFFFF);
                    continue;
                }

                double nx, nny;
                if (outLen > 1e-4) {
                    nx = (ox / outLen) * (dx >= 0 ? 1.0 : -1.0);
                    nny = (oy / outLen) * (dy >= 0 ? 1.0 : -1.0);
                } else if (qx > qy) {
                    nx = dx >= 0 ? 1.0 : -1.0; nny = 0.0;
                } else {
                    nx = 0.0; nny = dy >= 0 ? 1.0 : -1.0;
                }

                double edgeDist = Math.max(0.0, -dist);
                // 極薄でキリッと光る最外縁ハイライト
                double sharpRim = Math.exp(-edgeDist / (2.0 * sc));
                // 外縁のすぐ内側に溜まる柔らかなガラス厚み（メニスカス）
                double meniscus = Math.exp(-edgeDist / (9.5 * sc)) * 0.34;
                // 上端の澄んだトップライト線
                double topEdge = Math.exp(-edgeDist / (2.6 * sc)) * clamp01(-nny) * 0.55;

                double dot = nx * lx + nny * ly;
                double primary = Math.pow(clamp01(dot * 0.68 + 0.36), 2.1);
                double secondary = Math.pow(clamp01(-dot * 0.62 + 0.28), 2.4) * 0.72;
                double dir = clamp01(primary + secondary);

                // 上部だけの澄んだ柔らかいドーム反射（中央は濁らせず透明に抜く）
                double dome = clamp01(1.0 - ny * 2.15);
                dome = dome * dome * dome * 0.22;

                double a = mask * (sharpRim * (0.20 + 0.80 * dir) + topEdge + meniscus * (0.28 + 0.72 * dir) + dome);
                int alpha = clampByte((int) Math.round(clamp01(a) * 255.0));
                // 極薄プリズム色：左上はクールシアンホワイト、右下はほんのりペールラベンダー
                double prismBand = clamp01(Math.exp(-Math.pow((edgeDist - 4.2 * sc) / (3.8 * sc), 2.0)));
                double warmShift = clamp01((nxPos + ny) * 0.5);
                int rr = clampByte((int) Math.round(255.0 - prismBand * (16.0 - 8.0 * warmShift)));
                int gg = clampByte((int) Math.round(255.0 - prismBand * (6.0 + 10.0 * warmShift)));
                int bb = 255;
                img.setColorArgb(x, y, (alpha << 24) | (rr << 16) | (gg << 8) | bb);
            }
        }
        return img;
    }

    private static NativeImage buildGlassShadowImage(int size, int cornerR) {
        NativeImage img = new NativeImage(size, size, true);
        double sc = size / 128.0;
        double half = (size - 1.0) / 2.0;
        double inset = 14.0 * sc;
        double r = Math.max(4.0 * sc, cornerR - inset);
        double b = Math.max(0.0, half - inset - r);
        double spread = 13.5 * sc;
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                double dx = Math.abs(x - half) - b;
                double dy = Math.abs(y - half) - b;
                double dist = Math.hypot(Math.max(0.0, dx), Math.max(0.0, dy)) + Math.min(0.0, Math.max(dx, dy)) - r;
                if (dist <= -4.0 * sc) {
                    img.setColorArgb(x, y, 0x00000000);
                    continue;
                }
                double s = Math.max(0.0, dist) / spread;
                double falloff = Math.exp(-s * s * 2.55);
                // パネル内側へは軽く減衰させてガラスの透明感を損なわない
                double innerMask = dist < 0.0 ? clamp01(1.0 + dist / (4.0 * sc)) * 0.45 : 1.0;
                int alpha = clampByte((int) Math.round(falloff * innerMask * 255.0));
                img.setColorArgb(x, y, (alpha << 24));
            }
        }
        return img;
    }

    private static NativeImage buildGlassImage(int size, int cornerR, boolean border) {
        NativeImage img = new NativeImage(size, size, true);
        double sc = size / 128.0;
        double half = (size - 1.0) / 2.0, r = cornerR - 2.5 * sc, b = half - r - 1.5 * sc, aa = 4.0 * sc;
        double borderW = 4.2 * sc;
        for (int y = 0; y < size; y++) {
            double ny = y / (double) (size - 1);
            int lum = border ? 255 : (int) Math.round(clamp01(0.95 - ny * 0.22 + Math.exp(-ny * 6.5) * 0.20) * 255.0);
            double rim = border ? clamp01(0.66 + Math.exp(-ny * 8.0) * 0.34 + Math.exp(-(1.0 - ny) * 9.0) * 0.16) : 1.0;
            for (int x = 0; x < size; x++) {
                double dist = Math.hypot(Math.max(0.0, Math.abs(x - half) - b), Math.max(0.0, Math.abs(y - half) - b)) - r;
                double cov = border ? clamp01(clamp01(0.5 - dist / aa) - clamp01(0.5 - (dist + borderW) / aa)) * rim : clamp01(0.5 - dist / aa);
                img.setColorArgb(x, y, ((int) Math.round(255.0 * cov) << 24) | (lum << 16) | (lum << 8) | lum);
            }
        }
        return img;
    }

    private static NativeImage buildPillImage(int w, int h, int argb) {
        NativeImage img = new NativeImage(w, h, true);
        int baseA = (argb >>> 24) & 0xFF, rgb = argb & 0x00FFFFFF;
        double r = (h - 2.0) / 2.0, cy = (h - 1.0) / 2.0, lCx = r + 1.0, rCx = w - 1.0 - r - 1.0;
        for (int y = 0; y < h; y++)
            for (int x = 0; x < w; x++) {
                double dx = x < lCx ? lCx - x : (x > rCx ? x - rCx : 0.0);
                img.setColorArgb(x, y, ((int) Math.round(baseA * clamp01(0.5 - (Math.hypot(dx, y - cy) - r) / 1.5)) << 24) | rgb);
            }
        return img;
    }

    private static NativeImage buildKnobImage(int size) {
        NativeImage img = new NativeImage(size, size, true);
        double c = (size - 1.0) / 2.0, r = size * 0.38, sCy = c + size * 0.03;
        for (int y = 0; y < size; y++)
            for (int x = 0; x < size; x++) {
                double dx = x - c, kCov = clamp01(0.5 - (Math.hypot(dx, y - c) - r) / 3.2);
                double sCov = clamp01(0.5 - (Math.hypot(dx, y - sCy) - (r + 1.8)) / 5.2) * 0.24;
                double outA = kCov + sCov * (1.0 - kCov);
                if (outA <= 0.001) { img.setColorArgb(x, y, 0); continue; }
                int v = clampByte((int) Math.round((kCov * 0.98 / outA) * 255.0));
                img.setColorArgb(x, y, (clampByte((int) Math.round(outA * 255.0)) << 24) | (v << 16) | (v << 8) | v);
            }
        return img;
    }

    private static NativeImage buildSliderKnobImage(int size) {
        NativeImage img = new NativeImage(size, size, true);
        double c = (size - 1.0) / 2.0;
        double r = size * 0.37;
        double sCy = c + size * 0.025;
        double aa = size * 0.028;
        double[] offs = { -0.25, 0.25 };
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                double kAcc = 0.0, sAcc = 0.0;
                for (double oy : offs) {
                    double sy = y + oy;
                    for (double ox : offs) {
                        double sx = x + ox;
                        double kDist = Math.hypot(sx - c, sy - c) - r;
                        kAcc += clamp01(0.5 - kDist / aa);
                        double sDist = Math.hypot(sx - c, sy - sCy) - (r + size * 0.015);
                        sAcc += clamp01(0.5 - sDist / (size * 0.085)) * 0.26;
                    }
                }
                double kCov = kAcc * 0.25;
                double sCov = sAcc * 0.25;
                double outA = kCov + sCov * (1.0 - kCov);
                if (outA <= 0.001) { img.setColorArgb(x, y, 0); continue; }
                double ny = y / (double) (size - 1);
                double kLum = clamp01(1.0 - ny * 0.06);
                int cLum = clampByte((int) Math.round((kLum * kCov / outA) * 255.0));
                int a = clampByte((int) Math.round(outA * 255.0));
                img.setColorArgb(x, y, (a << 24) | (cLum << 16) | (cLum << 8) | cLum);
            }
        }
        return img;
    }

    private static NativeImage buildStarImage(int size, boolean filled) {
        NativeImage img = new NativeImage(size, size, true);
        double oR = size * 0.43, iR = oR * 0.41, cx = (size - 1.0) / 2.0, cy = cx + oR * 0.09;
        double[] vx = new double[10], vy = new double[10], ex = new double[10], ey = new double[10], invL2 = new double[10];
        for (int i = 0; i < 10; i++) {
            double ang = -Math.PI / 2.0 + i * (Math.PI / 5.0), r = (i % 2 == 0) ? oR : iR;
            vx[i] = cx + r * Math.cos(ang); vy[i] = cy + r * Math.sin(ang);
        }
        for (int i = 0, j = 9; i < 10; j = i++) {
            double dx = vx[i] - vx[j], dy = vy[i] - vy[j];
            ex[i] = dx; ey[i] = dy;
            double l2 = dx * dx + dy * dy;
            invL2[i] = (l2 > 1e-12) ? (1.0 / l2) : 0.0;
        }
        double rr = size * 0.032, sw = size * 0.095, aa = size * 0.042;
        double outerBound = oR + rr + aa + 1.5;
        double innerBound = Math.max(0.0, iR - sw - rr - aa - 1.5);
        double outerBound2 = outerBound * outerBound;
        double innerBound2 = innerBound * innerBound;
        double[] offs = { -0.25, 0.25 };
        for (int y = 0; y < size; y++) {
            double dyc = y - cy, dyc2 = dyc * dyc;
            int lum = (int) Math.round(clamp01(filled ? 1.0 - (y / (double) (size - 1)) * 0.10 : 1.0) * 255.0);
            for (int x = 0; x < size; x++) {
                double dxc = x - cx, d2c = dxc * dxc + dyc2;
                if (d2c > outerBound2) {
                    img.setColorArgb(x, y, (lum << 16) | (lum << 8) | lum);
                    continue;
                }
                if (d2c < innerBound2) {
                    int a = filled ? 255 : 0;
                    img.setColorArgb(x, y, (a << 24) | (lum << 16) | (lum << 8) | lum);
                    continue;
                }
                double acc = 0.0;
                for (double oy : offs) {
                    double sy = y + oy;
                    for (double ox : offs) {
                        double sx = x + ox;
                        double minD2 = Double.MAX_VALUE; boolean in = false;
                        for (int i = 0, j = 9; i < 10; j = i++) {
                            double t = ((sx - vx[j]) * ex[i] + (sy - vy[j]) * ey[i]) * invL2[i];
                            t = (t < 0.0) ? 0.0 : (t > 1.0 ? 1.0 : t);
                            double pdx = sx - (vx[j] + ex[i] * t), pdy = sy - (vy[j] + ey[i] * t);
                            double pd2 = pdx * pdx + pdy * pdy;
                            if (pd2 < minD2) minD2 = pd2;
                            if (((vy[i] > sy) != (vy[j] > sy)) && (sx < (vx[j] - vx[i]) * (sy - vy[i]) / (vy[j] - vy[i]) + vx[i])) in = !in;
                        }
                        double minD = Math.sqrt(minD2);
                        double sd = (in ? -minD : minD) - rr;
                        double cov = filled ? clamp01(0.5 - sd / aa) : clamp01(clamp01(0.5 - sd / aa) - clamp01(0.5 - (sd + sw) / aa));
                        acc += cov;
                    }
                }
                int a = clampByte((int) Math.round(255.0 * (acc * 0.25)));
                img.setColorArgb(x, y, (a << 24) | (lum << 16) | (lum << 8) | lum);
            }
        }
        return img;
    }

    private static NativeImage buildResetIconImage(int size) {
        NativeImage img = new NativeImage(size, size, true);
        double c = (size - 1.0) / 2.0, r = size * 0.305, sw = size * 0.095, sA = 0.16 * Math.PI, eA = 1.74 * Math.PI;
        double sx = c + r * Math.cos(sA), sy = c + r * Math.sin(sA), ex = c + r * Math.cos(eA), ey = c + r * Math.sin(eA);
        double tx = -Math.sin(eA), ty = Math.cos(eA), nx = Math.cos(eA), ny = Math.sin(eA), hl = size * 0.215, hw = size * 0.145;
        double v0x = ex + tx * hl * 0.62, v0y = ey + ty * hl * 0.62;
        double v1x = ex - tx * hl * 0.42 + nx * hw, v1y = ey - ty * hl * 0.42 + ny * hw;
        double v2x = ex - tx * hl * 0.42 - nx * hw, v2y = ey - ty * hl * 0.42 - ny * hw;
        for (int y = 0; y < size; y++)
            for (int x = 0; x < size; x++) {
                double ang = Math.atan2(y - c, x - c); if (ang < 0) ang += 2 * Math.PI;
                double arcD = (ang >= sA && ang <= eA) ? Math.abs(Math.hypot(x - c, y - c) - r) : Math.min(Math.hypot(x - sx, y - sy), Math.hypot(x - ex, y - ey));
                double c0 = (v1x - v0x) * (y - v0y) - (v1y - v0y) * (x - v0x);
                double c1 = (v2x - v1x) * (y - v1y) - (v2y - v1y) * (x - v1x);
                double c2 = (v0x - v2x) * (y - v2y) - (v0y - v2y) * (x - v2x);
                boolean inT = (c0 >= 0 && c1 >= 0 && c2 >= 0) || (c0 <= 0 && c1 <= 0 && c2 <= 0);
                double dT = Math.min(distToSegment(x, y, v0x, v0y, v1x, v1y), Math.min(distToSegment(x, y, v1x, v1y, v2x, v2y), distToSegment(x, y, v2x, v2y, v0x, v0y)));
                img.setColorArgb(x, y, ((int) Math.round(255.0 * clamp01(0.5 - Math.min(arcD - sw * 0.5, (inT ? -dT : dT) - size * 0.016) / 1.8)) << 24) | 0x00FFFFFF);
            }
        return img;
    }

    private static NativeImage buildSearchIconImage(int size) {
        NativeImage img = new NativeImage(size, size, true);
        double c = size * 0.415, r = size * 0.255, h0 = c + r * 0.70710678, h1 = size * 0.84;
        for (int y = 0; y < size; y++)
            for (int x = 0; x < size; x++) {
                double sd = Math.min(Math.abs(Math.hypot(x - c, y - c) - r) - size * 0.044, distToSegment(x, y, h0, h0, h1, h1) - size * 0.051);
                img.setColorArgb(x, y, ((int) Math.round(255.0 * clamp01(0.5 - sd / 1.8)) << 24) | 0x00FFFFFF);
            }
        return img;
    }

    private static NativeImage buildClearIconImage(int size) {
        NativeImage img = new NativeImage(size, size, true);
        double p0 = size * 0.24, p1 = size * 0.76, hs = size * 0.0525;
        for (int y = 0; y < size; y++)
            for (int x = 0; x < size; x++) {
                double sd = Math.min(distToSegment(x, y, p0, p0, p1, p1), distToSegment(x, y, p1, p0, p0, p1)) - hs;
                img.setColorArgb(x, y, ((int) Math.round(255.0 * clamp01(0.5 - sd / 1.8)) << 24) | 0x00FFFFFF);
            }
        return img;
    }

    private static NativeImage buildChevronIconImage(int size, boolean up) {
        NativeImage img = new NativeImage(size, size, true);
        double lx = size * 0.20, rx = size * 0.80, mx = size * 0.50, ye = up ? size * 0.64 : size * 0.36, yt = up ? size * 0.34 : size * 0.66;
        for (int y = 0; y < size; y++)
            for (int x = 0; x < size; x++) {
                double sd = Math.min(distToSegment(x, y, lx, ye, mx, yt), distToSegment(x, y, mx, yt, rx, ye)) - size * 0.06;
                img.setColorArgb(x, y, ((int) Math.round(255.0 * clamp01(0.5 - sd / 2.0)) << 24) | 0x00FFFFFF);
            }
        return img;
    }

    private static NativeImage buildTriangleIconImage(int size, boolean left) {
        NativeImage img = new NativeImage(size, size, true);
        double x0 = left ? size * 0.22 : size * 0.78, y0 = size * 0.50;
        double x1 = left ? size * 0.74 : size * 0.26, y1 = size * 0.18;
        double x2 = x1, y2 = size * 0.82;
        double rr = size * 0.08, aa = 4.8;
        for (int y = 0; y < size; y++)
            for (int x = 0; x < size; x++) {
                double c0 = (x1 - x0) * (y - y0) - (y1 - y0) * (x - x0);
                double c1 = (x2 - x1) * (y - y1) - (y2 - y1) * (x - x1);
                double c2 = (x0 - x2) * (y - y2) - (y0 - y2) * (x - x2);
                boolean inT = (c0 >= 0 && c1 >= 0 && c2 >= 0) || (c0 <= 0 && c1 <= 0 && c2 <= 0);
                double dT = Math.min(distToSegment(x, y, x0, y0, x1, y1),
                        Math.min(distToSegment(x, y, x1, y1, x2, y2), distToSegment(x, y, x2, y2, x0, y0)));
                double sd = (inT ? -dT : dT) - rr;
                img.setColorArgb(x, y, ((int) Math.round(255.0 * clamp01(0.5 - sd / aa)) << 24) | 0x00FFFFFF);
            }
        return img;
    }

    private static NativeImage buildColorWheelImage(int size) {
        NativeImage img = new NativeImage(size, size, true);
        double c = (size - 1.0) / 2.0, r = (size - 6.0) / 2.0;
        for (int y = 0; y < size; y++)
            for (int x = 0; x < size; x++) {
                double dx = x - c, dy = y - c, dist = Math.hypot(dx, dy), cov = clamp01(0.5 - (dist - r) / 1.8);
                if (cov <= 0.001) { img.setColorArgb(x, y, 0); continue; }
                float sat = (float) clamp01(dist / r), hue = (float) (((Math.atan2(dy, dx) / (2.0 * Math.PI)) % 1.0 + 1.0) % 1.0);
                img.setColorArgb(x, y, ((int) Math.round(255.0 * cov) << 24) | (Color.HSBtoRGB(hue, sat, 1f) & 0x00FFFFFF));
            }
        return img;
    }

    private static NativeImage buildWheelRingImage(int size) {
        NativeImage img = new NativeImage(size, size, true);
        double c = (size - 1.0) / 2.0, r = size * 0.34, hs = size * 0.055;
        for (int y = 0; y < size; y++)
            for (int x = 0; x < size; x++) {
                double sd = Math.abs(Math.hypot(x - c, y - c) - r) - hs;
                double wC = clamp01(0.5 - sd / 1.5), sC = clamp01(0.5 - (sd - 1.6) / 3.0) * 0.48, outA = wC + sC * (1.0 - wC);
                if (outA <= 0.001) { img.setColorArgb(x, y, 0); continue; }
                int v = clampByte((int) Math.round((wC / outA) * 255.0));
                img.setColorArgb(x, y, (clampByte((int) Math.round(outA * 255.0)) << 24) | (v << 16) | (v << 8) | v);
            }
        return img;
    }

    private static NativeImage buildSliderThumbImage(int w, int h) {
        NativeImage img = new NativeImage(w, h, true);
        double cx = (w - 1.0) / 2.0, cy = (h - 1.0) / 2.0, rx = w * 0.31, by = Math.max(0.0, h * 0.38 - rx);
        for (int y = 0; y < h; y++)
            for (int x = 0; x < w; x++) {
                double dx = Math.abs(x - cx), dy = Math.max(0.0, Math.abs(y - cy) - by);
                double bC = clamp01(0.5 - (Math.hypot(dx, dy) - rx) / 1.5);
                double sC = clamp01(0.5 - (Math.hypot(dx, Math.max(0.0, Math.abs((y - 1.5) - cy) - by)) - (rx + 1.2)) / 4.2) * 0.35;
                double outA = bC + sC * (1.0 - bC);
                if (outA <= 0.001) { img.setColorArgb(x, y, 0); continue; }
                int v = clampByte((int) Math.round((bC * 0.99 / outA) * 255.0));
                img.setColorArgb(x, y, (clampByte((int) Math.round(outA * 255.0)) << 24) | (v << 16) | (v << 8) | v);
            }
        return img;
    }

    private static double distToSegment(double px, double py, double ax, double ay, double bx, double by) {
        double abx = bx - ax, aby = by - ay, lSq = abx * abx + aby * aby;
        double t = lSq > 1e-9 ? clamp01(((px - ax) * abx + (py - ay) * aby) / lSq) : 0.0;
        return Math.hypot(px - (ax + t * abx), py - (ay + t * aby));
    }

    private static double clamp01(double v) { return v < 0.0 ? 0.0 : (v > 1.0 ? 1.0 : v); }

    private float stepKnob(String key, float target) {
        float cur = knobAnim.getOrDefault(key, target);
        float next = cur + (target - cur) * (1f - (float) Math.exp(-18f * dt));
        if (Math.abs(target - next) < 0.01f) next = target;
        knobAnim.put(key, next);
        return next;
    }

    // --- 背景写真選択モーダル ---

    private static final String[] PLAYER_ATTACK_MODES = {"continuous", "once", "interval"};
    private static final String[] PLAYER_USE_MODES = {"continuous", "once", "perTick"};

    private void layoutPlayerModal() {
        this.playerModalW = Math.min(238, Math.max(212, this.width - 20));
        this.playerModalH = Math.min(236, Math.max(222, this.height - 12));
        int baseX = (this.width - this.playerModalW) / 2;
        int baseY = (this.height - this.playerModalH) / 2;
        int maxX = Math.max(4, this.width - this.playerModalW - 4);
        int maxY = Math.max(4, this.height - this.playerModalH - 4);
        this.playerModalX = Math.max(4, Math.min(maxX, baseX + this.playerModalOffX));
        this.playerModalY = Math.max(4, Math.min(maxY, baseY + this.playerModalOffY));
        this.playerModalOffX = this.playerModalX - baseX;
        this.playerModalOffY = this.playerModalY - baseY;

        this.playerCloseSz = 10;
        this.playerCloseX = this.playerModalX + this.playerModalW - 14;
        this.playerCloseY = this.playerModalY + 4;

        int lx = this.playerModalX + 9, inW = this.playerModalW - 18;
        this.playerInputX = lx; this.playerInputY = this.playerModalY + 22;
        this.playerInputW = inW; this.playerInputH = 15;
        if (this.playerNameField != null) {
            this.playerNameField.setX(this.playerInputX + 5);
            this.playerNameField.setY(this.playerInputY + 3);
            this.playerNameField.setWidth(Math.max(40, this.playerInputW - 10));
        }

        int quadW = (inW - 9) / 4;
        this.playerSpawnX = lx; this.playerSpawnY = this.playerInputY + 19; this.playerSpawnW = quadW; this.playerSpawnH = 15;
        this.playerKillX = lx + quadW + 3; this.playerKillY = this.playerSpawnY; this.playerKillW = quadW; this.playerKillH = 15;
        this.playerKillAllX = lx + (quadW + 3) * 2; this.playerKillAllY = this.playerSpawnY; this.playerKillAllW = quadW; this.playerKillAllH = 15;
        this.playerStopX = lx + (quadW + 3) * 3; this.playerStopY = this.playerSpawnY; this.playerStopW = inW - (quadW + 3) * 3; this.playerStopH = 15;

        this.playerRowX = lx; this.playerRowW = inW; this.playerRowH = 18;
        this.playerArrowSz = 10;

        int halfW = (inW - 4) / 2;
        this.playerTpHereX = lx; this.playerTpHereY = this.playerSpawnY + 18; this.playerTpHereW = halfW; this.playerTpHereH = 14;
        this.playerTpToX = lx + halfW + 4; this.playerTpToY = this.playerTpHereY; this.playerTpToW = inW - halfW - 4; this.playerTpToH = 14;

        this.playerSpawnPosRowY = this.playerTpHereY + 17;
        this.playerSpawnPosArrowY = this.playerSpawnPosRowY + (this.playerRowH - this.playerArrowSz) / 2;
        this.playerSpawnPosNextX = lx + inW - 6 - this.playerArrowSz;
        this.playerSpawnPosPrevX = this.playerSpawnPosNextX - 72 - this.playerArrowSz;
        this.playerSpawnPosValCenterX = (this.playerSpawnPosPrevX + this.playerArrowSz + this.playerSpawnPosNextX) / 2;

        this.playerAtkRowY = this.playerSpawnPosRowY + 21;
        this.playerAtkArrowY = this.playerAtkRowY + (this.playerRowH - this.playerArrowSz) / 2;
        this.playerAtkNextX = this.playerSpawnPosNextX;
        this.playerAtkPrevX = lx + inW - 6 - this.playerArrowSz - 72 - this.playerArrowSz;
        this.playerAtkValCenterX = (this.playerAtkPrevX + this.playerArrowSz + this.playerAtkNextX) / 2;

        this.playerUseRowY = this.playerAtkRowY + 21;
        this.playerUseArrowY = this.playerUseRowY + (this.playerRowH - this.playerArrowSz) / 2;
        this.playerUseNextX = this.playerAtkNextX;
        this.playerUsePrevX = this.playerAtkPrevX;
        this.playerUseValCenterX = this.playerAtkValCenterX;

        int rstX = lx + inW - BG_RST_BTN_SIZE;
        this.playerTickBarX = lx + 64;
        this.playerTickBarY = this.playerUseRowY + 25;
        this.playerTickBarW = Math.max(52, (rstX - 5) - this.playerTickBarX);
        this.playerTickBarH = 6;
        this.playerTickRstX = rstX;
        this.playerTickRstY = this.playerTickBarY - 3;

        this.playerChipY = this.playerTickBarY + 14;
        this.playerChipH = 13;
        this.playerHistBtnW = 46;
        this.playerHistBtnH = 13;
        this.playerHistBtnX = lx + inW - this.playerHistBtnW;
        this.playerHistBtnY = this.playerChipY;

        this.playerHistGrpY = this.playerModalY + 21;
        this.playerHistGrpH = 14;
        int gw = 36, gx = lx;
        for (int i = 0; i < 3; i++) {
            this.playerHistGrpX[i] = gx;
            this.playerHistGrpW[i] = gw;
            gx += gw + 3;
        }
        this.playerHistSaveW = 36;
        this.playerHistSaveX = gx + 1;
        this.playerHistKillX = this.playerHistSaveX + this.playerHistSaveW + 3;
        this.playerHistKillW = Math.max(36, (lx + inW) - this.playerHistKillX);

        this.playerHistListX = lx;
        this.playerHistListY = this.playerHistGrpY + this.playerHistGrpH + 4;
        this.playerHistListW = inW;
        this.playerHistListH = this.playerModalH - 64;

        this.playerExecW = 52;
        this.playerExecH = 15;
        this.playerExecX = this.playerModalX + this.playerModalW - 9 - this.playerExecW;
        this.playerExecY = this.playerModalY + this.playerModalH - this.playerExecH - 6;

        this.playerHistSelAllW = 44;
        this.playerHistSelAllH = 12;
        this.playerHistSelAllX = this.playerCloseX - 6 - this.playerHistSelAllW;
        this.playerHistSelAllY = this.playerModalY + 4;

        int backW = 42;
        this.playerExecX = this.playerModalX + this.playerModalW - 9 - this.playerExecW;
        int histBackX = this.playerModalX + this.playerModalW - 9 - backW;
        int remW = histBackX - lx - 6;
        this.playerHistPosX = lx;
        this.playerHistPosW = Math.max(66, (int) (remW * 0.56));
        this.playerHistSpawnX = this.playerHistPosX + this.playerHistPosW + 3;
        this.playerHistSpawnW = Math.max(48, histBackX - 3 - this.playerHistSpawnX);
    }

    private void recordBotHistory(String name) {
        if (name == null || name.isEmpty()) return;
        RECENT_BOT_NAMES.remove(name);
        RECENT_BOT_NAMES.add(0, name);
        while (RECENT_BOT_NAMES.size() > MAX_BOT_HISTORY) RECENT_BOT_NAMES.remove(RECENT_BOT_NAMES.size() - 1);
    }

    private boolean captureBotPosition(String targetName) {
        if (this.client == null || targetName == null || targetName.isEmpty()) return false;
        try {
            if (this.client.getServer() != null) {
                var sp = this.client.getServer().getPlayerManager().getPlayer(targetName);
                if (sp != null) {
                    String dim = sp.getWorld().getRegistryKey().getValue().toString();
                    BOT_LAST_POS.put(targetName, new BotPos(sp.getX(), sp.getY(), sp.getZ(), sp.getYaw(), sp.getPitch(), dim));
                    return true;
                }
            }
            if (this.client.world != null) {
                String dim = this.client.world.getRegistryKey().getValue().toString();
                for (var p : this.client.world.getPlayers()) {
                    if (p.getGameProfile() != null && targetName.equals(p.getGameProfile().getName())) {
                        BOT_LAST_POS.put(targetName, new BotPos(p.getX(), p.getY(), p.getZ(), p.getYaw(), p.getPitch(), dim));
                        return true;
                    }
                }
            }
        } catch (Throwable ignored) {}
        return false;
    }

    private void syncActivePlayersToHistory() {
        if (this.client == null || this.client.player == null || this.client.player.networkHandler == null) return;
        String selfName = this.client.player.getGameProfile().getName();
        boolean changed = false;
        for (var entry : this.client.player.networkHandler.getPlayerList()) {
            if (entry.getProfile() != null) {
                String pName = entry.getProfile().getName();
                if (pName != null && !pName.isEmpty() && !pName.equals(selfName)) {
                    if (!RECENT_BOT_NAMES.contains(pName)) {
                        RECENT_BOT_NAMES.add(0, pName);
                        changed = true;
                    }
                    if (captureBotPosition(pName)) changed = true;
                }
            }
        }
        while (RECENT_BOT_NAMES.size() > MAX_BOT_HISTORY) { RECENT_BOT_NAMES.remove(RECENT_BOT_NAMES.size() - 1); changed = true; }
        if (changed) saveSettingsToDisk();
    }

    private int getPlayerHistMaxScroll() {
        return Math.max(0, RECENT_BOT_NAMES.size() * 16 - Math.max(1, this.playerHistListH - 4));
    }

    private void openPlayerModal() {
        this.settingsModalOpen = false;
        this.bgPickerOpen = false;
        this.playerModalOpen = true;
        this.playerHistoryOpen = false;
        this.playerHistScroll = 0;
        this.selectedHistoryBots.retainAll(RECENT_BOT_NAMES);
        this.draggingPlayerModal = this.draggingPlayerTick = false;
        if (this.searchField != null) this.searchField.setFocused(false);
        if (this.valueEditField != null) this.valueEditField.setFocused(false);
        syncActivePlayersToHistory();
        layoutPlayerModal();
        if (this.playerNameField != null) {
            this.playerNameField.setText(lastBotName);
            this.playerNameField.setFocused(true);
        }
    }

    private void closePlayerModal() {
        this.draggingPlayerModal = this.draggingPlayerTick = false;
        this.playerHistoryOpen = false;
        if (this.playerNameField != null) this.playerNameField.setFocused(false);
        this.playerModalOpen = false;
    }

    private String resolveBotNameInput() {
        String name = (this.playerNameField != null ? this.playerNameField.getText() : lastBotName).trim();
        name = name.replaceAll("[^A-Za-z0-9_]", "");
        return name.isEmpty() ? "Bot" : name;
    }

    private String resolveFullPlayerAction() {
        if ("spawn".equals(this.selectedPlayerAction) && playerSpawnAtLastPos) {
            BotPos bp = BOT_LAST_POS.get(resolveBotNameInput());
            if (bp != null) {
                return String.format(Locale.ROOT, "spawn at %.2f %.2f %.2f facing %.1f %.1f in %s",
                        bp.x, bp.y, bp.z, bp.yaw, bp.pitch, bp.dim);
            }
        }
        if ("attack interval".equals(this.selectedPlayerAction)) {
            return "attack interval " + lastBotInterval;
        }
        if ("use perTick".equals(this.selectedPlayerAction)) {
            return "use perTick " + lastBotPerTick;
        }
        return this.selectedPlayerAction;
    }

    private boolean isPlayerSliderPerTickMode() {
        return this.selectedPlayerAction.startsWith("use");
    }

    private void updatePlayerTickFromMouse(double mx) {
        float ratio = (float) clamp01((mx - this.playerTickBarX) / Math.max(1.0, (double) this.playerTickBarW));
        if (isPlayerSliderPerTickMode()) {
            lastBotPerTick = Math.max(1, Math.min(20, 1 + Math.round(ratio * 19.0f)));
            this.playerUseMode = "perTick";
            this.selectedPlayerAction = "use perTick";
        } else {
            lastBotInterval = Math.max(1, Math.min(100, 1 + Math.round(ratio * 99.0f)));
            this.playerAttackMode = "interval";
            this.selectedPlayerAction = "attack interval";
        }
    }

    private void spawnSelectedHistoryBots() {
        if (this.selectedHistoryBots.isEmpty()) return;
        List<String> targets = new ArrayList<>(this.selectedHistoryBots);
        for (String name : targets) {
            if (name == null || name.isEmpty()) continue;
            lastBotName = name;
            recordBotHistory(name);
            String action = "spawn";
            if (playerSpawnAtLastPos) {
                BotPos bp = BOT_LAST_POS.get(name);
                if (bp != null) {
                    action = String.format(Locale.ROOT, "spawn at %.2f %.2f %.2f facing %.1f %.1f in %s",
                            bp.x, bp.y, bp.z, bp.yaw, bp.pitch, bp.dim);
                }
            }
            if (this.client != null && this.client.player != null && this.client.player.networkHandler != null) {
                this.client.player.networkHandler.sendChatCommand("player " + name + " " + action);
            }
        }
        if (this.playerNameField != null) this.playerNameField.setText(lastBotName);
        saveSettingsToDisk();
        playSfx(UiSfx.TOGGLE);
        if (playerAfterExecMode == 0) {
            closePlayerModal();
        } else if (playerAfterExecMode == 1) {
            closePlayerModal();
            this.close();
        }
    }

    private void killSelectedHistoryBots() {
        if (this.selectedHistoryBots.isEmpty()) return;
        for (String name : new ArrayList<>(this.selectedHistoryBots)) {
            if (name == null || name.isEmpty()) continue;
            captureBotPosition(name);
            if (this.client != null && this.client.player != null && this.client.player.networkHandler != null) {
                this.client.player.networkHandler.sendChatCommand("player " + name + " kill");
            }
        }
        saveSettingsToDisk();
        playSfx(UiSfx.BACK);
        if (playerAfterExecMode == 0) {
            closePlayerModal();
        } else if (playerAfterExecMode == 1) {
            closePlayerModal();
            this.close();
        }
    }

    private void executeSelectedPlayerCommand() {
        if ("killall".equals(this.selectedPlayerAction)) {
            if (this.client != null && this.client.player != null && this.client.player.networkHandler != null) {
                String selfName = this.client.player.getGameProfile().getName();
                for (var entry : this.client.player.networkHandler.getPlayerList()) {
                    if (entry.getProfile() != null) {
                        String pName = entry.getProfile().getName();
                        if (pName != null && !pName.isEmpty() && !pName.equals(selfName)) {
                            captureBotPosition(pName);
                            this.client.player.networkHandler.sendChatCommand("player " + pName + " kill");
                        }
                    }
                }
                saveSettingsToDisk();
            }
            playSfx(UiSfx.BACK);
        } else {
            String name = resolveBotNameInput();
            lastBotName = name;
            recordBotHistory(name);
            if ("kill".equals(this.selectedPlayerAction)) captureBotPosition(name);
            saveSettingsToDisk();
            String cmd;
            if ("tp_here".equals(this.selectedPlayerAction)) cmd = "tp " + name + " @s";
            else if ("tp_to".equals(this.selectedPlayerAction)) cmd = "tp @s " + name;
            else cmd = "player " + name + " " + resolveFullPlayerAction();
            if (this.client != null && this.client.player != null && this.client.player.networkHandler != null) {
                this.client.player.networkHandler.sendChatCommand(cmd);
            }
            playSfx(UiSfx.TOGGLE);
        }
        if (playerAfterExecMode == 0) {
            closePlayerModal();
        } else if (playerAfterExecMode == 1) {
            closePlayerModal();
            this.close();
        }
    }

    private void drawPlayerActionBtn(DrawContext ctx, int x, int y, int w, int h, String label, String action, int col, int mx, int my) {
        boolean sel = action.equals(this.selectedPlayerAction);
        boolean hov = !this.draggingPlayerModal && !this.draggingPlayerTick && isInside(mx, my, x, y, w, h);
        int fill = sel ? uiCol(ColorSlot.TAB_ACTIVE_BG) : (hov ? 0x802C3A4E : 0x521B2230);
        int border = sel ? uiCol(ColorSlot.TAB_ACTIVE_BORDER) : (hov ? 0xDDE8F2FF : 0x6ADCE8F8);
        drawGlassBox(ctx, x, y, w, h, 5, fill, border);
        drawSmoothCenteredText(ctx, label, x + w * 0.5f, y + (h - 8) * 0.5f, (sel || hov) ? 0xFFFFFFFF : col);
    }

    private void renderPlayerModal(DrawContext ctx, int mx, int my, float delta) {
        ctx.fill(0, 0, this.width, this.height, 0x20060A12);
        drawGlassBox(ctx, this.playerModalX, this.playerModalY, this.playerModalW, this.playerModalH, 8, 0xC6161C26, 0xA8E8EFF8);
        drawSmoothText(ctx, this.playerHistoryOpen ? trUi("Player 履歴", "Player History") : "Player (Bot)", this.playerModalX + 9, this.playerModalY + 6, 0xFFF5F8FC, true);
        boolean xHov = !this.draggingPlayerModal && isInside(mx, my, this.playerCloseX - 2, this.playerCloseY - 2, this.playerCloseSz + 4, this.playerCloseSz + 4);
        drawClearIcon(ctx, this.playerCloseX, this.playerCloseY, this.playerCloseSz, xHov ? 0xFFFFFFFF : 0xFFAAB6C8);

        if (this.playerHistoryOpen) {
            if (this.playerNameField != null) this.playerNameField.visible = false;
            boolean allSel = !RECENT_BOT_NAMES.isEmpty() && this.selectedHistoryBots.containsAll(RECENT_BOT_NAMES);
            drawModalBtn(ctx, this.playerHistSelAllX, this.playerHistSelAllY, this.playerHistSelAllW, this.playerHistSelAllH,
                    allSel ? trUi("全解除", "Clear") : trUi("全選択", "All"), 0xFF9FD0FF, mx, my, false);

            for (int i = 0; i < 3; i++) {
                int slot = i + 1;
                List<String> gl = BOT_GROUPS.get(slot);
                int cnt = (gl == null) ? 0 : gl.size();
                boolean gSel = this.selectedBotGroupSlot == slot;
                boolean gHov = isInside(mx, my, this.playerHistGrpX[i], this.playerHistGrpY, this.playerHistGrpW[i], this.playerHistGrpH);
                drawGlassBox(ctx, this.playerHistGrpX[i], this.playerHistGrpY, this.playerHistGrpW[i], this.playerHistGrpH, 4,
                        gSel ? uiCol(ColorSlot.TAB_ACTIVE_BG) : (gHov ? 0x7A253042 : 0x4C1C2432),
                        gSel ? uiCol(ColorSlot.TAB_ACTIVE_BORDER) : (cnt > 0 ? 0x806EE7A0 : 0x58DCE8F8));
                String glbl = cnt > 0 ? String.format(Locale.ROOT, "G%d(%d)", slot, cnt) : ("G" + slot);
                drawSmoothCenteredText(ctx, glbl, this.playerHistGrpX[i] + this.playerHistGrpW[i] * 0.5f, this.playerHistGrpY + 3f,
                        gSel ? 0xFFFFFFFF : (cnt > 0 ? 0xFF6EE7A0 : 0xFFC6D0DE));
            }
            drawModalBtn(ctx, this.playerHistSaveX, this.playerHistGrpY, this.playerHistSaveW, this.playerHistGrpH,
                    trUi("保存", "Save"), this.selectedHistoryBots.isEmpty() ? 0xFF7A8698 : 0xFF9FD0FF, mx, my, false);
            drawModalBtn(ctx, this.playerHistKillX, this.playerHistGrpY, this.playerHistKillW, this.playerHistGrpH,
                    trUi("選択Kill", "Kill Sel"), this.selectedHistoryBots.isEmpty() ? 0xFF7A8698 : 0xFFFF9B9B, mx, my, false);

            drawGlassBox(ctx, this.playerHistListX, this.playerHistListY, this.playerHistListW, this.playerHistListH, 6, 0x48141A24, 0x6ADCE8F8);
            if (RECENT_BOT_NAMES.isEmpty()) {
                drawSmoothCenteredText(ctx, trUi("履歴はありません", "No history yet"),
                        this.playerHistListX + this.playerHistListW * 0.5f, this.playerHistListY + this.playerHistListH * 0.5f - 4f, 0xFF8896AA);
            } else {
                this.playerHistScroll = Math.max(0, Math.min(getPlayerHistMaxScroll(), this.playerHistScroll));
                ctx.enableScissor(this.playerHistListX + 2, this.playerHistListY + 2, this.playerHistListX + this.playerHistListW - 2, this.playerHistListY + this.playerHistListH - 2);
                int ry = this.playerHistListY + 3 - this.playerHistScroll;
                int rw = this.playerHistListW - 10;
                for (int i = 0; i < RECENT_BOT_NAMES.size(); i++) {
                    String rn = RECENT_BOT_NAMES.get(i);
                    if (ry + 14 >= this.playerHistListY && ry <= this.playerHistListY + this.playerHistListH) {
                        int rowX = this.playerHistListX + 3;
                        boolean rHov = isInside(mx, my, rowX, ry, rw, 14);
                        boolean delHov = isInside(mx, my, rowX + rw - 13, ry, 13, 14);
                        boolean sel = this.selectedHistoryBots.contains(rn);
                        drawGlassBox(ctx, rowX, ry, rw, 14, 4,
                                sel ? uiCol(ColorSlot.TAB_ACTIVE_BG) : (rHov ? 0x7A253042 : 0x381C2432),
                                sel ? uiCol(ColorSlot.TAB_ACTIVE_BORDER) : (rHov ? 0x90DCE8F8 : 0x38DCE8F8));
                        drawGlassBox(ctx, rowX + 5, ry + 3, 8, 8, 2,
                                sel ? 0xFF6EE7A0 : 0x40141A24, sel ? 0xFFFFFFFF : 0x80DCE8F8);
                        drawSmoothText(ctx, trimSmoothText(rn, rw - 32, true), rowX + 17, ry + 3f, rHov || sel ? 0xFFFFFFFF : 0xFFDCE6F4);
                        drawClearIcon(ctx, rowX + rw - 11, ry + 3, 8, delHov ? 0xFFFF8888 : 0xFF8896AA);
                    }
                    ry += 16;
                }
                ctx.disableScissor();
            }
            String posBtnLbl = trUi("位置: ", "Pos: ") + (playerSpawnAtLastPos ? trUi("最後の位置", "Last Pos") : trUi("自分のもと", "At Me"));
            drawModalBtn(ctx, this.playerHistPosX, this.playerExecY, this.playerHistPosW, this.playerExecH, posBtnLbl,
                    playerSpawnAtLastPos ? 0xFF6EE7A0 : 0xFFDCE6F4, mx, my, false);
            int selCount = this.selectedHistoryBots.size();
            String spLbl = selCount > 0 ? String.format(Locale.ROOT, "Spawn(%d)", selCount) : "Spawn";
            drawModalBtn(ctx, this.playerHistSpawnX, this.playerExecY, this.playerHistSpawnW, this.playerExecH, spLbl,
                    selCount > 0 ? 0xFF6EE7A0 : 0xFF7A8698, mx, my, selCount > 0);
            int backW = 42, histBackX = this.playerModalX + this.playerModalW - 9 - backW;
            drawModalBtn(ctx, histBackX, this.playerExecY, backW, this.playerExecH, trUi("戻る", "Back"), 0xFFDCE6F4, mx, my, false);
            return;
        }

        boolean inf = this.playerNameField != null && this.playerNameField.isFocused();
        drawGlassBox(ctx, this.playerInputX, this.playerInputY, this.playerInputW, this.playerInputH, 5,
                inf ? 0x6A1E2838 : 0x4C141A24, inf ? 0xDDFFFFFF : 0x7ADCE8F8);
        if (this.playerNameField != null) {
            this.playerNameField.visible = true;
            this.playerNameField.render(ctx, mx, my, delta);
            if (this.playerNameField.getText().isEmpty() && !inf) {
                drawSmoothText(ctx, trUi("名前を入力...", "Player name..."), this.playerInputX + 5, this.playerInputY + 3.5f, 0xFF8896AA);
            }
        }

        drawPlayerActionBtn(ctx, this.playerSpawnX, this.playerSpawnY, this.playerSpawnW, this.playerSpawnH, "Spawn", "spawn", 0xFF6EE7A0, mx, my);
        drawPlayerActionBtn(ctx, this.playerKillX, this.playerKillY, this.playerKillW, this.playerKillH, "Kill", "kill", 0xFFFF9B9B, mx, my);
        drawPlayerActionBtn(ctx, this.playerKillAllX, this.playerKillAllY, this.playerKillAllW, this.playerKillAllH, trUi("全Kill", "Kill All"), "killall", 0xFFFF7A7A, mx, my);
        drawPlayerActionBtn(ctx, this.playerStopX, this.playerStopY, this.playerStopW, this.playerStopH, "Stop", "stop", 0xFFFFC8A2, mx, my);
        drawPlayerActionBtn(ctx, this.playerTpHereX, this.playerTpHereY, this.playerTpHereW, this.playerTpHereH, trUi("TP 呼ぶ", "TP Here"), "tp_here", 0xFF9FD0FF, mx, my);
        drawPlayerActionBtn(ctx, this.playerTpToX, this.playerTpToY, this.playerTpToW, this.playerTpToH, trUi("TP 飛ぶ", "TP To"), "tp_to", 0xFF9FD0FF, mx, my);

        boolean spRowHov = !this.draggingPlayerModal && !this.draggingPlayerTick && isInside(mx, my, this.playerRowX, this.playerSpawnPosRowY, this.playerRowW, this.playerRowH);
        drawGlassBox(ctx, this.playerRowX, this.playerSpawnPosRowY, this.playerRowW, this.playerRowH, 5,
                spRowHov ? 0x7A253042 : 0x5C19212E, spRowHov ? 0xB0DCE8F8 : 0x78DCE8F8);
        drawSmoothText(ctx, trUi("Spawn位置", "Spawn Pos"), this.playerRowX + 8, this.playerSpawnPosRowY + (this.playerRowH - 8) * 0.5f, 0xFFF5F8FC);
        boolean spPrevHov = !this.draggingPlayerModal && isInside(mx, my, this.playerSpawnPosPrevX - 4, this.playerSpawnPosRowY, this.playerArrowSz + 8, this.playerRowH);
        boolean spNextHov = !this.draggingPlayerModal && isInside(mx, my, this.playerSpawnPosNextX - 4, this.playerSpawnPosRowY, this.playerArrowSz + 8, this.playerRowH);
        drawIcon(ctx, TEX_TRI_LEFT, this.playerSpawnPosPrevX, this.playerSpawnPosArrowY, this.playerArrowSz, 0xFFFFFFFF);
        drawIcon(ctx, TEX_TRI_RIGHT, this.playerSpawnPosNextX, this.playerSpawnPosArrowY, this.playerArrowSz, 0xFFFFFFFF);
        boolean hasSavedPos = BOT_LAST_POS.containsKey(resolveBotNameInput());
        String spVal = playerSpawnAtLastPos ? (hasSavedPos ? trUi("最後の位置", "Last Pos") : trUi("記録なし", "No Pos")) : trUi("自分のもと", "At Me");
        drawSmoothCenteredText(ctx, spVal, this.playerSpawnPosValCenterX, this.playerSpawnPosRowY + (this.playerRowH - 8) * 0.5f,
                playerSpawnAtLastPos ? (hasSavedPos ? 0xFF6EE7A0 : 0xFFFFC8A2) : 0xFFFFFFFF);

        boolean atkSel = this.selectedPlayerAction.startsWith("attack");
        boolean atkHov = !this.draggingPlayerModal && !this.draggingPlayerTick && isInside(mx, my, this.playerRowX, this.playerAtkRowY, this.playerRowW, this.playerRowH);
        drawGlassBox(ctx, this.playerRowX, this.playerAtkRowY, this.playerRowW, this.playerRowH, 5,
                atkSel ? uiCol(ColorSlot.TAB_ACTIVE_BG) : (atkHov ? 0x7A253042 : 0x5C19212E),
                atkSel ? uiCol(ColorSlot.TAB_ACTIVE_BORDER) : (atkHov ? 0xB0DCE8F8 : 0x78DCE8F8));
        drawSmoothText(ctx, "Attack", this.playerRowX + 8, this.playerAtkRowY + (this.playerRowH - 8) * 0.5f, 0xFFF5F8FC);
        boolean apHov = !this.draggingPlayerModal && isInside(mx, my, this.playerAtkPrevX - 4, this.playerAtkRowY, this.playerArrowSz + 8, this.playerRowH);
        boolean anHov = !this.draggingPlayerModal && isInside(mx, my, this.playerAtkNextX - 4, this.playerAtkRowY, this.playerArrowSz + 8, this.playerRowH);
        drawIcon(ctx, TEX_TRI_LEFT, this.playerAtkPrevX, this.playerAtkArrowY, this.playerArrowSz, 0xFFFFFFFF);
        drawIcon(ctx, TEX_TRI_RIGHT, this.playerAtkNextX, this.playerAtkArrowY, this.playerArrowSz, 0xFFFFFFFF);
        drawSmoothCenteredText(ctx, this.playerAttackMode, this.playerAtkValCenterX, this.playerAtkRowY + (this.playerRowH - 8) * 0.5f, 0xFFFFFFFF);

        boolean useSel = this.selectedPlayerAction.startsWith("use");
        boolean useHov = !this.draggingPlayerModal && !this.draggingPlayerTick && isInside(mx, my, this.playerRowX, this.playerUseRowY, this.playerRowW, this.playerRowH);
        drawGlassBox(ctx, this.playerRowX, this.playerUseRowY, this.playerRowW, this.playerRowH, 5,
                useSel ? uiCol(ColorSlot.TAB_ACTIVE_BG) : (useHov ? 0x7A253042 : 0x5C19212E),
                useSel ? uiCol(ColorSlot.TAB_ACTIVE_BORDER) : (useHov ? 0xB0DCE8F8 : 0x78DCE8F8));
        drawSmoothText(ctx, "Use", this.playerRowX + 8, this.playerUseRowY + (this.playerRowH - 8) * 0.5f, 0xFFF5F8FC);
        boolean upHov = !this.draggingPlayerModal && isInside(mx, my, this.playerUsePrevX - 4, this.playerUseRowY, this.playerArrowSz + 8, this.playerRowH);
        boolean unHov = !this.draggingPlayerModal && isInside(mx, my, this.playerUseNextX - 4, this.playerUseRowY, this.playerArrowSz + 8, this.playerRowH);
        drawIcon(ctx, TEX_TRI_LEFT, this.playerUsePrevX, this.playerUseArrowY, this.playerArrowSz, 0xFFFFFFFF);
        drawIcon(ctx, TEX_TRI_RIGHT, this.playerUseNextX, this.playerUseArrowY, this.playerArrowSz, 0xFFFFFFFF);
        drawSmoothCenteredText(ctx, this.playerUseMode, this.playerUseValCenterX, this.playerUseRowY + (this.playerRowH - 8) * 0.5f, 0xFFFFFFFF);

        boolean ptMode = isPlayerSliderPerTickMode();
        boolean sliderActiveCol = ptMode ? "use perTick".equals(this.selectedPlayerAction) : "attack interval".equals(this.selectedPlayerAction);
        String sliderLbl = ptMode ? String.format(Locale.ROOT, "perTick %d", lastBotPerTick) : String.format(Locale.ROOT, "Tick %dt", lastBotInterval);
        float sliderRatio = ptMode ? (float) clamp01((lastBotPerTick - 1) / 19.0f) : (float) clamp01((lastBotInterval - 1) / 99.0f);
        boolean sliderDef = ptMode ? (lastBotPerTick == 1) : (lastBotInterval == 20);
        drawSmoothText(ctx, sliderLbl, this.playerRowX + 2, this.playerTickBarY - 1, sliderActiveCol ? 0xFFF5F8FC : 0xFF9AA8BC);
        drawModalSlider(ctx, this.playerTickBarX, this.playerTickBarY, this.playerTickBarW, this.playerTickBarH,
                sliderRatio, sliderActiveCol ? 0xCC529BFF : 0x776C7A8E, mx, my);
        drawMiniResetBtn(ctx, this.playerTickRstX, this.playerTickRstY, sliderDef, mx, my);

        int cx = this.playerInputX;
        int row = 0;
        int maxR0 = this.playerHistBtnX - 4;
        int maxR1 = this.playerInputX + this.playerInputW;
        int rowStepY = this.playerChipH + 3;
        for (String rn : RECENT_BOT_NAMES) {
            int cw = Math.min(62, textWidth(rn) + 10);
            int maxR = (row == 0) ? maxR0 : maxR1;
            if (cx + cw > maxR) {
                if (row == 0) {
                    row = 1;
                    cx = this.playerInputX;
                    maxR = maxR1;
                    if (cx + cw > maxR) break;
                } else {
                    break;
                }
            }
            int cy = this.playerChipY + row * rowStepY;
            boolean ch = !this.draggingPlayerModal && isInside(mx, my, cx, cy, cw, this.playerChipH);
            drawGlassBox(ctx, cx, cy, cw, this.playerChipH, 4,
                    ch ? 0x802C3A4E : 0x4C1C2432, ch ? 0xCC7CC4FF : 0x58DCE8F8);
            drawSmoothCenteredText(ctx, trimSmoothText(rn, cw - 6, true), cx + cw * 0.5f, cy + 2.5f, ch ? 0xFFFFFFFF : 0xFFC6D0DE);
            cx += cw + 3;
        }
        String histLbl = RECENT_BOT_NAMES.isEmpty() ? trUi("履歴", "Hist") : String.format(Locale.ROOT, "%s(%d)", trUi("履歴", "Hist"), RECENT_BOT_NAMES.size());
        drawModalBtn(ctx, this.playerHistBtnX, this.playerHistBtnY, this.playerHistBtnW, this.playerHistBtnH, histLbl, 0xFF9FD0FF, mx, my, false);

        String previewAction = resolveFullPlayerAction();
        if ("spawn".equals(this.selectedPlayerAction)) {
            previewAction = playerSpawnAtLastPos
                    ? trUi("spawn (最後の位置)", "spawn (Last Pos)")
                    : "spawn";
        }
        String preview;
        if ("killall".equals(this.selectedPlayerAction)) preview = trUi("/player (全員) kill", "/player <all> kill");
        else if ("tp_here".equals(this.selectedPlayerAction)) preview = "/tp " + resolveBotNameInput() + " @s";
        else if ("tp_to".equals(this.selectedPlayerAction)) preview = "/tp @s " + resolveBotNameInput();
        else preview = "/player " + resolveBotNameInput() + " " + previewAction;
        int prevMaxW = Math.max(40, this.playerExecX - this.playerInputX - 6);
        drawSmoothText(ctx, trimSmoothText(preview, prevMaxW, true), this.playerInputX + 1, this.playerExecY + 3.5f, 0xFF9FD0FF);
        drawModalBtn(ctx, this.playerExecX, this.playerExecY, this.playerExecW, this.playerExecH, trUi("実行", "Run"), 0xFF6EE7A0, mx, my, true);
    }

    private boolean handlePlayerModalClick(double mx, double my, int btn) {
        if (btn == 1) {
            if (isInside(mx, my, this.playerInputX, this.playerInputY, this.playerInputW, this.playerInputH) && this.playerNameField != null) {
                this.playerNameField.setText("");
                playSfx(UiSfx.BACK);
                return true;
            }
            closePlayerModal();
            return true;
        }
        if (btn != 0) return true;
        if (!isInside(mx, my, this.playerModalX, this.playerModalY, this.playerModalW, this.playerModalH)) {
            playSfx(UiSfx.BACK); closePlayerModal(); return true;
        }
        if (isInside(mx, my, this.playerCloseX - 2, this.playerCloseY - 2, this.playerCloseSz + 4, this.playerCloseSz + 4)) {
            playSfx(UiSfx.BACK); closePlayerModal(); return true;
        }
        if (this.playerHistoryOpen && isInside(mx, my, this.playerHistSelAllX, this.playerHistSelAllY, this.playerHistSelAllW, this.playerHistSelAllH)) {
            if (!RECENT_BOT_NAMES.isEmpty() && this.selectedHistoryBots.containsAll(RECENT_BOT_NAMES)) {
                this.selectedHistoryBots.clear();
            } else {
                this.selectedHistoryBots.addAll(RECENT_BOT_NAMES);
            }
            playSfx(UiSfx.TAP);
            return true;
        }
        if (isInside(mx, my, this.playerModalX, this.playerModalY, this.playerModalW - 16, 16)) {
            this.draggingPlayerModal = true;
            this.playerDragGrabX = mx - this.playerModalX;
            this.playerDragGrabY = my - this.playerModalY;
            return true;
        }
        if (this.playerHistoryOpen) {
            for (int i = 0; i < 3; i++) {
                if (isInside(mx, my, this.playerHistGrpX[i], this.playerHistGrpY, this.playerHistGrpW[i], this.playerHistGrpH)) {
                    this.selectedBotGroupSlot = i + 1;
                    List<String> gl = BOT_GROUPS.get(this.selectedBotGroupSlot);
                    if (gl != null) {
                        this.selectedHistoryBots.clear();
                        for (String gn : gl) {
                            if (!RECENT_BOT_NAMES.contains(gn)) RECENT_BOT_NAMES.add(gn);
                            this.selectedHistoryBots.add(gn);
                        }
                    }
                    playSfx(UiSfx.TAP);
                    return true;
                }
            }
            if (isInside(mx, my, this.playerHistSaveX, this.playerHistGrpY, this.playerHistSaveW, this.playerHistGrpH)) {
                if (!this.selectedHistoryBots.isEmpty()) {
                    BOT_GROUPS.put(this.selectedBotGroupSlot, new ArrayList<>(this.selectedHistoryBots));
                    saveSettingsToDisk();
                    playSfx(UiSfx.STAR);
                }
                return true;
            }
            if (isInside(mx, my, this.playerHistKillX, this.playerHistGrpY, this.playerHistKillW, this.playerHistGrpH)) {
                killSelectedHistoryBots();
                return true;
            }
            if (isInside(mx, my, this.playerHistPosX, this.playerExecY, this.playerHistPosW, this.playerExecH)) {
                playerSpawnAtLastPos = !playerSpawnAtLastPos;
                saveSettingsToDisk();
                playSfx(UiSfx.TOGGLE);
                return true;
            }
            if (isInside(mx, my, this.playerHistSpawnX, this.playerExecY, this.playerHistSpawnW, this.playerExecH)) {
                spawnSelectedHistoryBots();
                return true;
            }
            int backW = 42, histBackX = this.playerModalX + this.playerModalW - 9 - backW;
            if (isInside(mx, my, histBackX, this.playerExecY, backW, this.playerExecH)) {
                this.playerHistoryOpen = false;
                playSfx(UiSfx.BACK);
                return true;
            }
            if (isInside(mx, my, this.playerHistListX, this.playerHistListY, this.playerHistListW, this.playerHistListH)) {
                int ry = this.playerHistListY + 3 - this.playerHistScroll;
                int rw = this.playerHistListW - 10;
                for (int i = 0; i < RECENT_BOT_NAMES.size(); i++) {
                    int rowX = this.playerHistListX + 3;
                    if (isInside(mx, my, rowX, ry, rw, 14)) {
                        String rn = RECENT_BOT_NAMES.get(i);
                        if (isInside(mx, my, rowX + rw - 13, ry, 13, 14)) {
                            RECENT_BOT_NAMES.remove(i);
                            this.selectedHistoryBots.remove(rn);
                            this.playerHistScroll = Math.max(0, Math.min(getPlayerHistMaxScroll(), this.playerHistScroll));
                            saveSettingsToDisk();
                            playSfx(UiSfx.BACK);
                            return true;
                        }
                        if (!this.selectedHistoryBots.remove(rn)) this.selectedHistoryBots.add(rn);
                        lastBotName = rn;
                        if (this.playerNameField != null) this.playerNameField.setText(rn);
                        playSfx(UiSfx.TAP);
                        return true;
                    }
                    ry += 16;
                }
            }
            return true;
        }
        if (isInside(mx, my, this.playerInputX, this.playerInputY, this.playerInputW, this.playerInputH) && this.playerNameField != null) {
            this.playerNameField.setFocused(true);
            this.playerNameField.mouseClicked(mx, my, btn);
            playSfx(UiSfx.TAP);
            return true;
        }
        if (this.playerNameField != null) this.playerNameField.setFocused(false);
        if (isInside(mx, my, this.playerSpawnX, this.playerSpawnY, this.playerSpawnW, this.playerSpawnH)) { this.selectedPlayerAction = "spawn"; playSfx(UiSfx.TAP); return true; }
        if (isInside(mx, my, this.playerKillX, this.playerKillY, this.playerKillW, this.playerKillH)) { this.selectedPlayerAction = "kill"; playSfx(UiSfx.TAP); return true; }
        if (isInside(mx, my, this.playerKillAllX, this.playerKillAllY, this.playerKillAllW, this.playerKillAllH)) { this.selectedPlayerAction = "killall"; playSfx(UiSfx.TAP); return true; }
        if (isInside(mx, my, this.playerStopX, this.playerStopY, this.playerStopW, this.playerStopH)) { this.selectedPlayerAction = "stop"; playSfx(UiSfx.TAP); return true; }
        if (isInside(mx, my, this.playerTpHereX, this.playerTpHereY, this.playerTpHereW, this.playerTpHereH)) { this.selectedPlayerAction = "tp_here"; playSfx(UiSfx.TAP); return true; }
        if (isInside(mx, my, this.playerTpToX, this.playerTpToY, this.playerTpToW, this.playerTpToH)) { this.selectedPlayerAction = "tp_to"; playSfx(UiSfx.TAP); return true; }

        if (isInside(mx, my, this.playerRowX, this.playerSpawnPosRowY, this.playerRowW, this.playerRowH)) {
            playerSpawnAtLastPos = !playerSpawnAtLastPos;
            this.selectedPlayerAction = "spawn";
            saveSettingsToDisk();
            playSfx(UiSfx.TOGGLE);
            return true;
        }

        if (isInside(mx, my, this.playerRowX, this.playerAtkRowY, this.playerRowW, this.playerRowH)) {
            if (mx >= this.playerAtkPrevX - 4) {
                int idx = 0;
                for (int i = 0; i < PLAYER_ATTACK_MODES.length; i++) if (PLAYER_ATTACK_MODES[i].equals(this.playerAttackMode)) { idx = i; break; }
                boolean goPrev = mx < this.playerAtkValCenterX;
                int nextIdx = (idx + (goPrev ? PLAYER_ATTACK_MODES.length - 1 : 1)) % PLAYER_ATTACK_MODES.length;
                this.playerAttackMode = PLAYER_ATTACK_MODES[nextIdx];
            }
            this.selectedPlayerAction = "attack " + this.playerAttackMode;
            playSfx(UiSfx.TAP);
            return true;
        }
        if (isInside(mx, my, this.playerTickBarX - 2, this.playerTickBarY - 3, this.playerTickBarW + 4, this.playerTickBarH + 6)) {
            this.draggingPlayerTick = true;
            updatePlayerTickFromMouse(mx);
            return true;
        }
        if (isInside(mx, my, this.playerTickRstX, this.playerTickRstY, BG_RST_BTN_SIZE, BG_RST_BTN_SIZE)) {
            if (isPlayerSliderPerTickMode()) {
                lastBotPerTick = 1;
                this.playerUseMode = "perTick";
                this.selectedPlayerAction = "use perTick";
            } else {
                lastBotInterval = 20;
                this.playerAttackMode = "interval";
                this.selectedPlayerAction = "attack interval";
            }
            saveSettingsToDisk();
            playSfx(UiSfx.BACK);
            return true;
        }
        if (isInside(mx, my, this.playerRowX, this.playerUseRowY, this.playerRowW, this.playerRowH)) {
            if (mx >= this.playerUsePrevX - 4) {
                int idx = 0;
                for (int i = 0; i < PLAYER_USE_MODES.length; i++) if (PLAYER_USE_MODES[i].equals(this.playerUseMode)) { idx = i; break; }
                boolean goPrev = mx < this.playerUseValCenterX;
                int nextIdx = (idx + (goPrev ? PLAYER_USE_MODES.length - 1 : 1)) % PLAYER_USE_MODES.length;
                this.playerUseMode = PLAYER_USE_MODES[nextIdx];
            }
            this.selectedPlayerAction = "use " + this.playerUseMode;
            playSfx(UiSfx.TAP);
            return true;
        }

        if (isInside(mx, my, this.playerExecX, this.playerExecY, this.playerExecW, this.playerExecH)) {
            executeSelectedPlayerCommand();
            return true;
        }
        if (isInside(mx, my, this.playerHistBtnX, this.playerHistBtnY, this.playerHistBtnW, this.playerHistBtnH)) {
            this.playerHistoryOpen = true;
            this.playerHistScroll = 0;
            playSfx(UiSfx.TAP);
            return true;
        }
        int cx = this.playerInputX;
        int row = 0;
        int maxR0 = this.playerHistBtnX - 4;
        int maxR1 = this.playerInputX + this.playerInputW;
        int rowStepY = this.playerChipH + 3;
        for (String rn : RECENT_BOT_NAMES) {
            int cw = Math.min(62, textWidth(rn) + 10);
            int maxR = (row == 0) ? maxR0 : maxR1;
            if (cx + cw > maxR) {
                if (row == 0) {
                    row = 1;
                    cx = this.playerInputX;
                    maxR = maxR1;
                    if (cx + cw > maxR) break;
                } else {
                    break;
                }
            }
            int cy = this.playerChipY + row * rowStepY;
            if (isInside(mx, my, cx, cy, cw, this.playerChipH)) {
                if (this.playerNameField != null) this.playerNameField.setText(rn);
                lastBotName = rn;
                playSfx(UiSfx.TAP);
                return true;
            }
            cx += cw + 3;
        }
        return true;
    }

    private void openBgPicker() {
        clearTextFieldFocus();
        this.presetMenuOpen = false;
        this.settingsModalOpen = false;
        this.bgPickerOpen = true;
        this.draggingBgListBar = this.draggingBgModal = false;
        refreshBackgroundEntries();
        layoutBgPicker();
    }

    private void closeBgPicker() {
        this.draggingBgListBar = this.draggingBgModal = false;
        this.bgPickerOpen = false;
    }

    private int getBgListMaxScroll() {
        return Math.max(0, AVAILABLE_BACKGROUNDS.size() * BG_ITEM_H - Math.max(1, this.bgListH - 4));
    }

    private void layoutBgPicker() {
        this.bgModalW = Math.min(204, Math.max(166, this.width - 24));
        this.bgModalH = Math.min(152, Math.max(118, this.height - 24));
        int baseX = (this.width - this.bgModalW) / 2;
        int baseY = (this.height - this.bgModalH) / 2;
        int minX = 4, minY = 4;
        int maxX = Math.max(minX, this.width - this.bgModalW - 4);
        int maxY = Math.max(minY, this.height - this.bgModalH - 4);
        this.bgModalX = Math.max(minX, Math.min(maxX, baseX + this.bgModalOffsetX));
        this.bgModalY = Math.max(minY, Math.min(maxY, baseY + this.bgModalOffsetY));
        this.bgModalOffsetX = this.bgModalX - baseX;
        this.bgModalOffsetY = this.bgModalY - baseY;

        this.bgCloseSize = 10;
        this.bgCloseX = this.bgModalX + this.bgModalW - 14;
        this.bgCloseY = this.bgModalY + 4;

        int footerH = 13, footerY = this.bgModalY + this.bgModalH - footerH - 5;
        this.bgListX = this.bgModalX + 7;
        this.bgListY = this.bgModalY + 18;
        this.bgListW = this.bgModalW - 14;
        this.bgListH = Math.max(46, (footerY - 5) - this.bgListY);
        this.bgListScroll = Math.max(0, Math.min(getBgListMaxScroll(), this.bgListScroll));

        this.bgFolderBtnX = this.bgModalX + 7;
        this.bgFolderBtnY = footerY;
        this.bgFolderBtnW = 68;
        this.bgFolderBtnH = footerH;

        this.bgDoneBtnW = 46;
        this.bgDoneBtnH = footerH;
        this.bgDoneBtnX = this.bgModalX + this.bgModalW - 7 - this.bgDoneBtnW;
        this.bgDoneBtnY = footerY;
    }

    private void updateBgListScrollFromMouse(double my) {
        int maxS = getBgListMaxScroll(); if (maxS <= 0) return;
        int tTop = this.bgListY + 3, tH = this.bgListH - 6;
        int thumbH = Math.max(14, (int) Math.round((double) tH * (this.bgListH - 4) / (AVAILABLE_BACKGROUNDS.size() * BG_ITEM_H)));
        this.bgListScroll = (int) Math.round(clamp01((my - this.bgListBarDragOffY - tTop) / Math.max(1, tH - thumbH)) * maxS);
    }

    private void renderBgPickerModal(DrawContext ctx, int mx, int my) {
        layoutBgPicker();
        ctx.fill(0, 0, this.width, this.height, 0x18060A12);
        drawGlassBox(ctx, this.bgModalX, this.bgModalY, this.bgModalW, this.bgModalH, 9, 0xC61D2738, 0xDCE6F0FF);
        drawSmoothText(ctx, trUi("背景写真を選択", "Select Background"), this.bgModalX + 8, this.bgModalY + 6, 0xFFF5F8FC, true);

        boolean cHov = !this.draggingBgModal && isInside(mx, my, this.bgCloseX, this.bgCloseY, this.bgCloseSize, this.bgCloseSize);
        drawGlassBox(ctx, this.bgCloseX, this.bgCloseY, this.bgCloseSize, this.bgCloseSize, 5,
                cHov ? 0x99FFFFFF : 0x48DCE8F8, cHov ? 0xEEFFFFFF : 0x80FFFFFF);
        drawClearIcon(ctx, this.bgCloseX + 2, this.bgCloseY + 2, 6, 0xFFF5F8FC);

        drawGlassBox(ctx, this.bgListX, this.bgListY, this.bgListW, this.bgListH, 6, 0x6A131A26, 0x68DCE8F8);

        if (SmoothFont.ensureReady()) {
            for (BgEntry e : AVAILABLE_BACKGROUNDS) SmoothFont.ensureChars(getTabDisplayLabel(e.displayName), false);
            SmoothFont.uploadAllDirty();
        }

        int itemRight = this.bgListX + this.bgListW - 6;
        ctx.enableScissor(this.bgListX + 2, this.bgListY + 2, itemRight, this.bgListY + this.bgListH - 2);
        if (AVAILABLE_BACKGROUNDS.isEmpty()) {
            drawSmoothCenteredText(ctx, trUi("写真がありません", "No images found"), this.bgListX + this.bgListW * 0.5f, this.bgListY + this.bgListH * 0.5f - 4f, FIX_TXT_DIM);
        } else {
            for (int i = 0; i < AVAILABLE_BACKGROUNDS.size(); i++) {
                int iy = this.bgListY + 2 + i * BG_ITEM_H - this.bgListScroll;
                if (iy + BG_ITEM_H < this.bgListY || iy > this.bgListY + this.bgListH) continue;
                BgEntry entry = AVAILABLE_BACKGROUNDS.get(i);
                boolean sel = entry.key.equals(selectedBgKey);
                boolean hov = !this.draggingBgModal && isInside(mx, my, this.bgListX + 2, iy, itemRight - (this.bgListX + 2), BG_ITEM_H - 1)
                        && my >= this.bgListY + 2 && my <= this.bgListY + this.bgListH - 2;
                if (sel) drawGlassBox(ctx, this.bgListX + 2, iy, itemRight - (this.bgListX + 2), BG_ITEM_H - 1, 4, 0xA82D5A88, 0xFF88CCFF);
                else if (hov) drawNineSlice(ctx, TEX_GLASS_FILL, this.bgListX + 2, iy, itemRight - (this.bgListX + 2), BG_ITEM_H - 1, 4, 0x38FFFFFF);

                int dotCol = sel ? 0xFF88CCFF : 0x66DCE8F8;
                ctx.fill(this.bgListX + 6, iy + 5, this.bgListX + 9, iy + 8, dotCol);
                drawSmoothText(ctx, trimSmoothText(getTabDisplayLabel(entry.displayName), Math.max(20, itemRight - (this.bgListX + 16)), true),
                        this.bgListX + 13, iy + 2.5f, sel ? 0xFFFFFFFF : 0xFFD4DEE9);
            }
        }
        ctx.disableScissor();

        int maxS = getBgListMaxScroll();
        if (maxS > 0) {
            int bx = this.bgListX + this.bgListW - 4, tTop = this.bgListY + 3, tH = this.bgListH - 6;
            int thumbH = Math.max(14, (int) Math.round((double) tH * (this.bgListH - 4) / (AVAILABLE_BACKGROUNDS.size() * BG_ITEM_H)));
            int thumbY = tTop + (int) Math.round((double) this.bgListScroll / maxS * (tH - thumbH));
            drawNineSlice(ctx, TEX_GLASS_FILL, bx, tTop, 2, tH, 1, 0x2AFFFFFF);
            drawNineSlice(ctx, TEX_GLASS_FILL, bx, thumbY, 2, thumbH, 1, this.draggingBgListBar ? 0xEEFFFFFF : 0xA8DCE8F8);
        }

        drawModalBtn(ctx, this.bgFolderBtnX, this.bgFolderBtnY, this.bgFolderBtnW, this.bgFolderBtnH, trUi("フォルダを開く", "Open Folder"), 0xFFD4DEE9, mx, my, false);
        drawModalBtn(ctx, this.bgDoneBtnX, this.bgDoneBtnY, this.bgDoneBtnW, this.bgDoneBtnH, trUi("閉じる", "Close"), 0xFFFFFFFF, mx, my, true);
    }

    private boolean handleBgPickerClick(double mx, double my, int btn) {
        if (btn != 0) return true;
        if (isInside(mx, my, this.bgCloseX, this.bgCloseY, this.bgCloseSize, this.bgCloseSize)
                || isInside(mx, my, this.bgDoneBtnX, this.bgDoneBtnY, this.bgDoneBtnW, this.bgDoneBtnH)) {
            playSfx(UiSfx.BACK); closeBgPicker(); return true;
        }
        if (isInside(mx, my, this.bgModalX, this.bgModalY, this.bgModalW, 16)) {
            this.draggingBgModal = true;
            this.bgModalGrabX = mx - this.bgModalX;
            this.bgModalGrabY = my - this.bgModalY;
            return true;
        }
        if (isInside(mx, my, this.bgFolderBtnX, this.bgFolderBtnY, this.bgFolderBtnW, this.bgFolderBtnH)) {
            openBackgroundFolder();
            playSfx(UiSfx.TAP);
            return true;
        }
        if (isInside(mx, my, this.bgListX, this.bgListY, this.bgListW, this.bgListH)) {
            int maxS = getBgListMaxScroll();
            if (maxS > 0 && mx >= this.bgListX + this.bgListW - 6) {
                int tTop = this.bgListY + 3, tH = this.bgListH - 6;
                int thumbH = Math.max(14, (int) Math.round((double) tH * (this.bgListH - 4) / (AVAILABLE_BACKGROUNDS.size() * BG_ITEM_H)));
                int thumbY = tTop + (int) Math.round((double) this.bgListScroll / maxS * (tH - thumbH));
                this.draggingBgListBar = true;
                if (my >= thumbY && my <= thumbY + thumbH) this.bgListBarDragOffY = my - thumbY;
                else { this.bgListBarDragOffY = thumbH * 0.5; updateBgListScrollFromMouse(my); }
                return true;
            }
            int idx = (int) ((my - (this.bgListY + 2) + this.bgListScroll) / BG_ITEM_H);
            if (idx >= 0 && idx < AVAILABLE_BACKGROUNDS.size()) {
                BgEntry chosen = AVAILABLE_BACKGROUNDS.get(idx);
                prefetchedBgPixels = null;
                selectedBgKey = chosen.key;
                usePhotoBackground = true;
                saveSettingsToDisk();
                reloadCustomBackgroundIfNeeded();
                playSfx(UiSfx.TAP);
            }
            return true;
        }
        return true;
    }

    // --- 「設定」モーダル（カラー / 言語 / サウンド） ---

    private void clearModalDragFlags(boolean includeModal) {
        this.draggingWheel = this.draggingBright = this.draggingAlpha = this.draggingPickerListBar = false;
        this.draggingSndVol = this.draggingSndPitch = this.draggingSndLen = this.draggingBgmVol = this.draggingBgmSeek = false;
        this.draggingBgBlur = this.draggingBgDim = this.draggingBgBright = this.draggingBgSlide = false;
        this.draggingUiSpeed = false; this.draggingSubchunkWidth = false;
        this.draggingThemeGlass = this.draggingThemeBorder = this.draggingThemeRadius = this.draggingThemeFont = this.draggingThemeFeel = this.draggingThemeRipple = this.draggingThemeSpot = this.draggingThemeModalOp = false;
        if (includeModal) this.draggingModal = false;
    }

    private void clearSettingsFieldFocus() {
        if (this.colorHexField != null) this.colorHexField.setFocused(false);
        if (this.bgSlideField != null) this.bgSlideField.setFocused(false);
    }

    private void openSettingsModal(SettingsTab tab) {
        clearTextFieldFocus();
        this.presetMenuOpen = false;
        this.bgPickerOpen = false;
        this.pickerBackupColors.clear();
        for (ColorSlot s : ColorSlot.values()) this.pickerBackupColors.put(s, rawCol(s));
        this.settingsModalOpen = true;
        this.activeSettingsTab = tab;
        clearModalDragFlags(true);
        layoutSettingsModal();
        selectColorSlot(this.activeColorSlot);
    }

    private void closeSettingsModal(boolean saveColors) {
        clearModalDragFlags(true);
        clearSettingsFieldFocus();
        if (saveColors) {
            saveSettingsToDisk();
            pushToast(trUi("設定を保存しました", "Settings saved"), 0xFF6EE7A0);
        } else {
            for (var e : this.pickerBackupColors.entrySet()) THEME_COLORS.put(e.getKey(), e.getValue());
        }
        this.settingsModalOpen = false;
    }

    private void switchSettingsTab(SettingsTab tab) {
        if (this.activeSettingsTab == tab) return;
        int prevX = this.modalX, prevY = this.modalY;
        clearModalDragFlags(false);
        clearSettingsFieldFocus();
        this.activeSettingsTab = tab;
        if (tab == SettingsTab.COLOR) {
            this.blinkStartMs = System.currentTimeMillis();
            loadHsvFromArgb(rawCol(this.activeColorSlot));
            syncHexFieldFromCurrent();
            this.pickerTexDirty = true;
        } else if (tab == SettingsTab.BG) {
            syncBgSlideFieldFromCurrent();
        } else if (tab == SettingsTab.SOUND && sfxPreset == SoundPreset.CUSTOM) {
            GlassSoundEngine.rebuildBankIfNeeded(true);
        }
        layoutSettingsModal();
        int newBaseX = (this.width - this.modalW) / 2;
        int newBaseY = (this.height - this.modalH) / 2;
        this.modalOffsetX = prevX - newBaseX;
        this.modalOffsetY = prevY - newBaseY;
        layoutSettingsModal();
    }

    private void setAppLanguage(String newLang) {
        appLang = normalizeLang(newLang);
        saveSettingsToDisk();
        layoutSettingsModal();
        if (this.activeSettingsTab == SettingsTab.COLOR) {
            syncHexFieldFromCurrent();
        }
    }

    private void selectColorSlot(ColorSlot slot) {
        this.activeColorSlot = slot;
        this.blinkStartMs = System.currentTimeMillis();
        loadHsvFromArgb(rawCol(slot));
        syncHexFieldFromCurrent();
        this.pickerTexDirty = true;
    }

    private void loadHsvFromArgb(int argb) {
        float[] hsb = Color.RGBtoHSB((argb >>> 16) & 0xFF, (argb >>> 8) & 0xFF, argb & 0xFF, null);
        this.pickerHue = hsb[0]; this.pickerSat = hsb[1]; this.pickerVal = hsb[2];
        this.pickerAlpha = ((argb >>> 24) & 0xFF) / 255f;
    }

    private int composeCurrentPickerArgb() {
        return (clampByte(Math.round(this.pickerAlpha * 255f)) << 24)
                | (Color.HSBtoRGB(this.pickerHue, this.pickerSat, this.pickerVal) & 0x00FFFFFF);
    }

    private void applyCurrentPickerColor() {
        THEME_COLORS.put(this.activeColorSlot, composeCurrentPickerArgb());
        syncHexFieldFromCurrent();
        this.pickerTexDirty = true;
    }

    private void applyArgbToActiveSlot(int argb) {
        THEME_COLORS.put(this.activeColorSlot, argb);
        loadHsvFromArgb(argb);
        syncHexFieldFromCurrent();
        this.pickerTexDirty = true;
        this.blinkStartMs = System.currentTimeMillis();
    }

    private void syncHexFieldFromCurrent() {
        if (this.colorHexField == null) return;
        this.updatingHexField = true;
        this.colorHexField.setText(String.format(Locale.ROOT, "%08X", composeCurrentPickerArgb()));
        this.updatingHexField = false;
    }

    private void syncBgSlideFieldFromCurrent() {
        if (this.bgSlideField == null) return;
        this.updatingHexField = true;
        this.bgSlideField.setText(bgSlideshowSec <= 0 ? "0" : String.valueOf(bgSlideshowSec));
        this.updatingHexField = false;
    }

    private List<Integer> collectUsedColors() {
        Set<Integer> uniq = new LinkedHashSet<>();
        for (ColorSlot s : ColorSlot.values()) uniq.add(rawCol(s));
        return new ArrayList<>(uniq);
    }

    private int getPickerListMaxScroll() {
        return Math.max(0, ColorSlot.values().length * PICKER_ITEM_H - Math.max(1, this.pickerListH - 4));
    }

    private void layoutSettingsModal() {
        if (this.activeSettingsTab == SettingsTab.LANG) {
            this.modalW = Math.min(232, Math.max(210, this.width - 20));
            this.modalH = Math.min(124, Math.max(112, this.height - 24));
        } else if (this.activeSettingsTab == SettingsTab.BGM) {
            this.modalW = Math.min(268, Math.max(228, this.width - 20));
            this.modalH = Math.min(198, Math.max(178, this.height - 14));
        } else if (this.activeSettingsTab == SettingsTab.THEME) {
            this.modalW = Math.min(286, Math.max(256, this.width - 20));
            this.modalH = Math.min(189, Math.max(174, this.height - 12));
        } else if (this.activeSettingsTab == SettingsTab.OTHER) {
            this.modalW = Math.min(264, Math.max(226, this.width - 20));
            this.modalH = Math.min(200, Math.max(182, this.height - 16));
        } else if (this.activeSettingsTab == SettingsTab.SOUND) {
            this.modalW = Math.min(254, Math.max(216, this.width - 20));
            this.modalH = Math.min(178, Math.max(162, this.height - 18));
        } else if (this.activeSettingsTab == SettingsTab.BG) {
            this.modalW = Math.min(254, Math.max(216, this.width - 20));
            this.modalH = Math.min(144, Math.max(132, this.height - 20));
        } else {
            this.modalW = Math.min(320, Math.max(250, this.width - 16));
            this.modalH = Math.min(176, Math.max(148, this.height - 16));
        }

        int baseX = (this.width - this.modalW) / 2;
        int baseY = (this.height - this.modalH) / 2;
        int minX = 4, minY = 4;
        int maxX = Math.max(minX, this.width - this.modalW - 4);
        int maxY = Math.max(minY, this.height - this.modalH - 4);
        this.modalX = Math.max(minX, Math.min(maxX, baseX + this.modalOffsetX));
        this.modalY = Math.max(minY, Math.min(maxY, baseY + this.modalOffsetY));
        this.modalOffsetX = this.modalX - baseX;
        this.modalOffsetY = this.modalY - baseY;

        this.modalCloseSize = 10;
        int effModalR = Math.max(0, Math.min(Math.min(this.modalW, this.modalH) / 2, Math.round(9 * uiCornerRadiusScale)));
        int closePad = Math.max(6, Math.min(11, Math.round(effModalR * 0.42f) + 3));
        this.modalCloseX = this.modalX + this.modalW - this.modalCloseSize - closePad;
        this.modalCloseY = this.modalY + Math.max(4, Math.min(7, closePad - 2));

        // 上部タブバー（7タブでも閉じるボタンに重ならないよう幅を自動調整）
        this.settingsTabRects.clear();
        int tabCount = SettingsTab.values().length;
        int tabGap = 2;
        int maxTabBarW = Math.max(120, this.modalCloseX - (this.modalX + 7) - 4);
        int rawTotalW = tabGap * (tabCount - 1);
        int[] rawTabW = new int[tabCount];
        for (int i = 0; i < tabCount; i++) {
            rawTabW[i] = Math.max(22, textWidth(SettingsTab.values()[i].label()) + 6);
            rawTotalW += rawTabW[i];
        }
        float tabShrink = rawTotalW > maxTabBarW ? (float) (maxTabBarW - tabGap * (tabCount - 1)) / Math.max(1, rawTotalW - tabGap * (tabCount - 1)) : 1.0f;
        int tabX = this.modalX + 7, tabY = this.modalY + 3, tabH = 12;
        for (int i = 0; i < tabCount; i++) {
            SettingsTab st = SettingsTab.values()[i];
            int tw = Math.max(18, Math.round(rawTabW[i] * tabShrink));
            this.settingsTabRects.add(new SettingsTabRect(st, tabX, tabY, tw, tabH));
            tabX += tw + tabGap;
        }

        int footerH = 13, footerY = this.modalY + this.modalH - footerH - 5;
        int topY = this.modalY + 18, availH = Math.max(82, (footerY - 4) - topY);

        if (this.activeSettingsTab == SettingsTab.THEME) {
            int lx = this.modalX + 8, rx = this.modalX + this.modalW - 8;
            int rstX = rx - BG_RST_BTN_SIZE;
            int barX = lx + 92, barW = Math.max(60, rstX - 6 - barX);
            int rowStep = 17, sy = topY + 7;
            this.themeGlassBarX = barX; this.themeGlassBarY = sy; this.themeGlassBarW = barW; this.themeGlassBarH = 6;
            this.themeGlassRstX = rstX; this.themeGlassRstY = sy - 3; sy += rowStep;
            this.themeBorderBarX = barX; this.themeBorderBarY = sy; this.themeBorderBarW = barW; this.themeBorderBarH = 6;
            this.themeBorderRstX = rstX; this.themeBorderRstY = sy - 3; sy += rowStep;
            this.themeRadiusBarX = barX; this.themeRadiusBarY = sy; this.themeRadiusBarW = barW; this.themeRadiusBarH = 6;
            this.themeRadiusRstX = rstX; this.themeRadiusRstY = sy - 3; sy += rowStep;
            this.themeFontBarX = barX; this.themeFontBarY = sy; this.themeFontBarW = barW; this.themeFontBarH = 6;
            this.themeFontRstX = rstX; this.themeFontRstY = sy - 3; sy += rowStep;
            this.themeFeelBarX = barX; this.themeFeelBarY = sy; this.themeFeelBarW = barW; this.themeFeelBarH = 6;
            this.themeFeelRstX = rstX; this.themeFeelRstY = sy - 3; sy += rowStep;
            this.themeRippleBarX = barX; this.themeRippleBarY = sy; this.themeRippleBarW = barW; this.themeRippleBarH = 6;
            this.themeRippleRstX = rstX; this.themeRippleRstY = sy - 3; sy += rowStep;
            this.themeSpotBarX = barX; this.themeSpotBarY = sy; this.themeSpotBarW = barW; this.themeSpotBarH = 6;
            this.themeSpotRstX = rstX; this.themeSpotRstY = sy - 3; sy += rowStep;
            this.themeModalOpBarX = barX; this.themeModalOpBarY = sy; this.themeModalOpBarW = barW; this.themeModalOpBarH = 6;
            this.themeModalOpRstX = rstX; this.themeModalOpRstY = sy - 3;

            this.themeResetBtnX = lx; this.themeResetBtnY = footerY; this.themeResetBtnW = 78; this.themeResetBtnH = footerH;
            this.themeCloseBtnW = 46; this.themeCloseBtnH = footerH;
            this.themeCloseBtnX = rx - this.themeCloseBtnW; this.themeCloseBtnY = footerY;
        } else if (this.activeSettingsTab == SettingsTab.LANG) {
            this.langRowX = this.modalX + 8;
            this.langRowY = topY + 6;
            this.langRowW = this.modalW - 16;
            this.langRowH = 22;
            this.langArrowSz = 10;
            this.langArrowY = this.langRowY + (this.langRowH - this.langArrowSz) / 2;
            this.langNextX = this.langRowX + this.langRowW - 6 - this.langArrowSz;
            this.langPrevX = this.langNextX - 66 - this.langArrowSz;
            this.langValCenterX = (this.langPrevX + this.langArrowSz + this.langNextX) / 2;

            this.langDetailRowY = this.langRowY + this.langRowH + 6;
            this.langDetailArrowY = this.langDetailRowY + (this.langRowH - this.langArrowSz) / 2;
            this.langDetailNextX = this.langNextX;
            this.langDetailPrevX = this.langPrevX;
            this.langDetailValCenterX = this.langValCenterX;

            this.langCloseBtnW = 46;
            this.langCloseBtnH = footerH;
            this.langCloseBtnX = this.modalX + this.modalW - 8 - this.langCloseBtnW;
            this.langCloseBtnY = footerY;
        } else if (this.activeSettingsTab == SettingsTab.BGM) {
            int lx = this.modalX + 8, rx = this.modalX + this.modalW - 8;
            this.bgmToggleBtnX = lx; this.bgmToggleBtnY = topY + 5;
            this.bgmToggleBtnW = 68; this.bgmToggleBtnH = 14;
            this.bgmVolBarX = lx + 114; this.bgmVolBarY = topY + 9;
            this.bgmVolBarW = Math.max(52, rx - this.bgmVolBarX); this.bgmVolBarH = 6;

            this.bgmPauseBtnX = lx; this.bgmPauseBtnY = this.bgmToggleBtnY + 18;
            this.bgmPauseBtnW = 58; this.bgmPauseBtnH = 14;
            this.bgmSeekBarX = lx + 118; this.bgmSeekBarY = this.bgmPauseBtnY + 4;
            this.bgmSeekBarW = Math.max(48, rx - this.bgmSeekBarX); this.bgmSeekBarH = 6;

            this.bgmRowX = lx; this.bgmRowW = this.modalW - 16; this.bgmRowH = 20; this.bgmArrowSz = 10;
            this.bgmTrackRowY = this.bgmPauseBtnY + 19;
            this.bgmTrackArrowY = this.bgmTrackRowY + (this.bgmRowH - this.bgmArrowSz) / 2;
            this.bgmTrackNextX = lx + this.bgmRowW - 6 - this.bgmArrowSz;
            this.bgmTrackPrevX = this.bgmTrackNextX - 110 - this.bgmArrowSz;
            this.bgmTrackValCenterX = (this.bgmTrackPrevX + this.bgmArrowSz + this.bgmTrackNextX) / 2;

            this.bgmModeRowY = this.bgmTrackRowY + 23;
            this.bgmModeArrowY = this.bgmModeRowY + (this.bgmRowH - this.bgmArrowSz) / 2;
            this.bgmModeNextX = this.bgmTrackNextX;
            this.bgmModePrevX = this.bgmModeNextX - 110 - this.bgmArrowSz;
            this.bgmModeValCenterX = (this.bgmModePrevX + this.bgmArrowSz + this.bgmModeNextX) / 2;

            this.bgmFadeRowY = this.bgmModeRowY + 23;
            this.bgmFadeArrowY = this.bgmFadeRowY + (this.bgmRowH - this.bgmArrowSz) / 2;
            this.bgmFadeNextX = this.bgmTrackNextX;
            this.bgmFadePrevX = this.bgmFadeNextX - 110 - this.bgmArrowSz;
            this.bgmFadeValCenterX = (this.bgmFadePrevX + this.bgmArrowSz + this.bgmFadeNextX) / 2;

            this.bgmPersistRowY = this.bgmFadeRowY + 23;
            this.bgmPersistArrowY = this.bgmPersistRowY + (this.bgmRowH - this.bgmArrowSz) / 2;
            this.bgmPersistNextX = this.bgmTrackNextX;
            this.bgmPersistPrevX = this.bgmPersistNextX - 110 - this.bgmArrowSz;
            this.bgmPersistValCenterX = (this.bgmPersistPrevX + this.bgmArrowSz + this.bgmPersistNextX) / 2;

            this.bgmFolderBtnX = lx; this.bgmFolderBtnY = footerY; this.bgmFolderBtnW = 72; this.bgmFolderBtnH = footerH;
            this.bgmNextBtnX = lx + 76; this.bgmNextBtnY = footerY; this.bgmNextBtnW = 54; this.bgmNextBtnH = footerH;
            this.bgmDoneBtnW = 42; this.bgmDoneBtnH = footerH;
            this.bgmDoneBtnX = rx - this.bgmDoneBtnW; this.bgmDoneBtnY = footerY;
        } else if (this.activeSettingsTab == SettingsTab.OTHER) {
            this.langRowX = this.modalX + 8;
            this.langRowW = this.modalW - 16;
            this.langRowH = 20;
            this.langArrowSz = 10;
            this.otherPlayerRowY = topY + 2;
            this.otherPlayerArrowY = this.otherPlayerRowY + (this.langRowH - this.langArrowSz) / 2;
            this.otherPlayerNextX = this.langRowX + this.langRowW - 6 - this.langArrowSz;
            this.otherPlayerPrevX = this.otherPlayerNextX - 74 - this.langArrowSz;
            this.otherPlayerValCenterX = (this.otherPlayerPrevX + this.langArrowSz + this.otherPlayerNextX) / 2;

            this.otherAnimRowY = topY + 25;
            this.otherAnimArrowY = this.otherAnimRowY + (this.langRowH - this.langArrowSz) / 2;
            this.otherAnimNextX = this.otherPlayerNextX;
            this.otherAnimPrevX = this.otherPlayerPrevX;
            this.otherAnimValCenterX = this.otherPlayerValCenterX;

            int lx = this.modalX + 8, rx = this.modalX + this.modalW - 8;
            int rstX = rx - BG_RST_BTN_SIZE;
            int barX = lx + 78, barW = Math.max(54, rstX - 6 - barX);
            this.otherSpeedBarX = barX; this.otherSpeedBarY = topY + 54; this.otherSpeedBarW = barW; this.otherSpeedBarH = 6;
            this.otherSpeedRstX = rstX; this.otherSpeedRstY = this.otherSpeedBarY - 3;

            this.otherSubModeRowY = topY + 70;
            this.otherSubModeArrowY = this.otherSubModeRowY + (this.langRowH - this.langArrowSz) / 2;
            this.otherSubModeNextX = this.otherPlayerNextX;
            this.otherSubModePrevX = this.otherPlayerPrevX;
            this.otherSubModeValCenterX = this.otherPlayerValCenterX;

            this.otherSubWidthBarX = barX; this.otherSubWidthBarY = topY + 99; this.otherSubWidthBarW = barW; this.otherSubWidthBarH = 6;
            this.otherSubWidthRstX = rstX; this.otherSubWidthRstY = this.otherSubWidthBarY - 3;

            int halfW = (rx - lx - 4) / 2;
            this.otherSubThroughBtnX = lx; this.otherSubThroughBtnY = topY + 114; this.otherSubThroughBtnW = halfW; this.otherSubThroughBtnH = 14;
            this.otherPortalKeepBtnX = lx + halfW + 4; this.otherPortalKeepBtnY = topY + 114; this.otherPortalKeepBtnW = rx - (lx + halfW + 4); this.otherPortalKeepBtnH = 14;

            this.otherToastBtnX = lx; this.otherToastBtnY = footerY; this.otherToastBtnW = 64; this.otherToastBtnH = footerH;
            this.otherResetBtnX = lx + 68; this.otherResetBtnY = footerY; this.otherResetBtnW = 68; this.otherResetBtnH = footerH;
            this.otherDoneBtnW = 46; this.otherDoneBtnH = footerH;
            this.otherDoneBtnX = rx - this.otherDoneBtnW; this.otherDoneBtnY = footerY;
        } else if (this.activeSettingsTab == SettingsTab.SOUND) {
            int lx = this.modalX + 8;
            int rx = this.modalX + this.modalW - 8;
            int innerW = rx - lx;

            // 1行目：効果音ON/OFF + 音量スライダー
            this.sndToggleBtnX = lx;
            this.sndToggleBtnY = topY + 2;
            this.sndToggleBtnW = 54;
            this.sndToggleBtnH = 13;

            this.sndVolBarX = this.sndToggleBtnX + this.sndToggleBtnW + 8;
            this.sndVolBarW = Math.max(60, rx - this.sndVolBarX);
            this.sndVolBarY = this.sndToggleBtnY + 6;
            this.sndVolBarH = 6;

            // 2行目：プリセット音色（5列×2行グリッド）
            this.sndPresetRects.clear();
            SoundPreset[] presets = SoundPreset.values();
            int cols = 5;
            int rows = (presets.length + cols - 1) / cols;
            int pGapX = 3, pGapY = 3;
            int pY = topY + 20;
            int pH = 13;
            int pW = (innerW - pGapX * (cols - 1)) / cols;
            for (int i = 0; i < presets.length; i++) {
                int col = i % cols;
                int row = i / cols;
                int x = lx + col * (pW + pGapX);
                int y = pY + row * (pH + pGapY);
                int w = (col == cols - 1) ? (rx - x) : pW;
                this.sndPresetRects.add(new SoundPresetRect(presets[i], x, y, w, pH));
            }

            // 3〜4行目：音程（ピッチ）＆余韻（長さ）スライダー
            int barX = lx + 64;
            int barW = Math.max(60, rx - barX);
            int afterPresetsY = pY + rows * pH + (rows - 1) * pGapY;
            this.sndPitchBarX = barX;
            this.sndPitchBarY = afterPresetsY + 9;
            this.sndPitchBarW = barW;
            this.sndPitchBarH = 6;

            this.sndLenBarX = barX;
            this.sndLenBarY = this.sndPitchBarY + 17;
            this.sndLenBarW = barW;
            this.sndLenBarH = 6;

            // フッター：フォルダを開く / 戻す / 完了
            this.sndFolderBtnX = lx;
            this.sndFolderBtnY = footerY;
            this.sndFolderBtnW = 62;
            this.sndFolderBtnH = footerH;

            this.sndResetBtnX = this.sndFolderBtnX + this.sndFolderBtnW + 4;
            this.sndResetBtnY = footerY;
            this.sndResetBtnW = 38;
            this.sndResetBtnH = footerH;

            this.sndDoneBtnW = 42;
            this.sndDoneBtnH = footerH;
            this.sndDoneBtnX = rx - this.sndDoneBtnW;
            this.sndDoneBtnY = footerY;
        } else if (this.activeSettingsTab == SettingsTab.BG) {
            int lx = this.modalX + 8;
            int rx = this.modalX + this.modalW - 8;
            int rstX = rx - BG_RST_BTN_SIZE;
            int barX = lx + 78;
            int barW = Math.max(52, (rstX - 5) - barX);

            this.bgBlurBarX = barX; this.bgBlurBarY = topY + 8; this.bgBlurBarW = barW; this.bgBlurBarH = 6;
            this.bgBlurRstX = rstX; this.bgBlurRstY = this.bgBlurBarY - 3;

            this.bgDimBarX = barX; this.bgDimBarY = this.bgBlurBarY + 21; this.bgDimBarW = barW; this.bgDimBarH = 6;
            this.bgDimRstX = rstX; this.bgDimRstY = this.bgDimBarY - 3;

            this.bgBrightBarX = barX; this.bgBrightBarY = this.bgDimBarY + 21; this.bgBrightBarW = barW; this.bgBrightBarH = 6;
            this.bgBrightRstX = rstX; this.bgBrightRstY = this.bgBrightBarY - 3;

            this.bgSlideBoxW = 34; this.bgSlideBoxH = 12;
            this.bgSlideBoxX = rstX - 4 - this.bgSlideBoxW;
            this.bgSlideBarX = barX; this.bgSlideBarY = this.bgBrightBarY + 21;
            this.bgSlideBarW = Math.max(36, (this.bgSlideBoxX - 5) - barX); this.bgSlideBarH = 6;
            this.bgSlideBoxY = this.bgSlideBarY - 3;
            this.bgSlideRstX = rstX; this.bgSlideRstY = this.bgSlideBarY - 3;
            if (this.bgSlideField != null) {
                this.bgSlideField.setX(this.bgSlideBoxX + 4);
                this.bgSlideField.setY(this.bgSlideBoxY + 2);
                this.bgSlideField.setWidth(Math.max(16, this.bgSlideBoxW - 8));
            }

            this.bgTabRandBtnX = lx; this.bgTabRandBtnY = footerY;
            this.bgTabRandBtnW = 72; this.bgTabRandBtnH = footerH;

            this.bgTabDoneBtnW = 42; this.bgTabDoneBtnH = footerH;
            this.bgTabDoneBtnX = rx - this.bgTabDoneBtnW; this.bgTabDoneBtnY = footerY;
        } else {
            this.pickerListX = this.modalX + 7;
            this.pickerListY = topY;
            this.pickerListW = Math.max(92, Math.min(116, (int) (this.modalW * 0.36)));
            this.pickerListH = availH;
            this.pickerListScroll = Math.max(0, Math.min(getPickerListMaxScroll(), this.pickerListScroll));

            int restX = this.pickerListX + this.pickerListW + 8;
            int restW = (this.modalX + this.modalW - 7) - restX;
            int usedAreaH = 34;
            int controlsH = Math.max(66, availH - usedAreaH - 4);
            this.wheelSize = Math.min(82, Math.min(controlsH - 4, (int) (restW * 0.45)));
            this.wheelX = restX;
            this.wheelY = topY + (controlsH - this.wheelSize) / 2;

            this.usedLabelY = topY + controlsH + 2;
            this.usedSwatchesY = this.usedLabelY + 10;

            int rx = this.wheelX + this.wheelSize + 8;
            int rw = Math.max(68, (this.modalX + this.modalW - 7) - rx);

            int rightTotalH = 14 + 4 + 12 + 12 + 9 + 12 + 9;
            int rStartY = topY + Math.max(0, (controlsH - rightTotalH) / 2);

            this.previewBoxX = rx; this.previewBoxY = rStartY; this.previewBoxW = 18; this.previewBoxH = 14;
            this.hexBoxX = rx + 21; this.hexBoxY = rStartY; this.hexBoxW = Math.max(36, rw - 21); this.hexBoxH = 14;

            int cpW = (rw - 4) / 2;
            this.copyBtnX = rx; this.copyBtnY = this.hexBoxY + this.hexBoxH + 4; this.copyBtnW = cpW; this.copyBtnH = 12;
            this.pasteBtnX = rx + cpW + 4; this.pasteBtnY = this.copyBtnY; this.pasteBtnW = rw - cpW - 4; this.pasteBtnH = 12;

            this.brightBarX = rx; this.brightBarY = this.copyBtnY + this.copyBtnH + 12; this.brightBarW = rw; this.brightBarH = 9;
            this.alphaBarX = rx; this.alphaBarY = this.brightBarY + this.brightBarH + 12; this.alphaBarW = rw; this.alphaBarH = 9;

            this.pickerResetAllW = 50; this.pickerResetAllH = footerH;
            this.pickerResetAllX = this.modalX + 7; this.pickerResetAllY = footerY;

            int actW = Math.min(50, Math.max(38, (rw - 4) / 2));
            this.pickerDoneW = actW; this.pickerDoneH = footerH;
            this.pickerDoneX = this.modalX + this.modalW - 7 - actW; this.pickerDoneY = footerY;
            this.pickerCancelW = actW; this.pickerCancelH = footerH;
            this.pickerCancelX = this.pickerDoneX - 4 - actW; this.pickerCancelY = footerY;

            if (this.colorHexField != null) {
                this.colorHexField.setX(this.hexBoxX + 5);
                this.colorHexField.setY(this.hexBoxY + 3);
                this.colorHexField.setWidth(Math.max(20, this.hexBoxW - 10));
            }
        }
    }

    private void rebuildPickerTexturesIfDirty() {
        ensurePickerTextures();
        if (!this.pickerTexDirty) return;
        this.pickerTexDirty = false;
        if (pickerBrightImg == null) return;
        int fullRgb = Color.HSBtoRGB(this.pickerHue, this.pickerSat, 1f) & 0x00FFFFFF;
        int curRgb = Color.HSBtoRGB(this.pickerHue, this.pickerSat, this.pickerVal) & 0x00FFFFFF;
        fillRoundedGradientBar(pickerBrightImg, 0x000000, fullRgb, false); pickerBrightTex.upload();
        fillRoundedGradientBar(pickerAlphaImg, curRgb, curRgb, true); pickerAlphaTex.upload();
    }

    private static void fillRoundedGradientBar(NativeImage img, int lRgb, int rRgb, boolean alphaMode) {
        int w = img.getWidth(), h = img.getHeight();
        double r = (h - 2.0) / 2.0, cy = (h - 1.0) / 2.0, lCx = r + 1.0, rCx = w - 1.0 - r - 1.0;
        int lr = (lRgb >>> 16) & 0xFF, lg = (lRgb >>> 8) & 0xFF, lb = lRgb & 0xFF;
        int rr = (rRgb >>> 16) & 0xFF, rg = (rRgb >>> 8) & 0xFF, rb = rRgb & 0xFF;
        for (int y = 0; y < h; y++)
            for (int x = 0; x < w; x++) {
                double dx = x < lCx ? lCx - x : (x > rCx ? x - rCx : 0.0);
                double cov = clamp01(0.5 - (Math.hypot(dx, y - cy) - r) / 1.5);
                if (cov <= 0.001) { img.setColorArgb(x, y, 0); continue; }
                double t = clamp01((double) x / Math.max(1, w - 1));
                int oR, oG, oB;
                if (alphaMode) {
                    int bg = (((x / 6) + (y / 6)) & 1) == 0 ? 132 : 206;
                    oR = (int) Math.round(bg * (1 - t) + rr * t); oG = (int) Math.round(bg * (1 - t) + rg * t); oB = (int) Math.round(bg * (1 - t) + rb * t);
                } else {
                    oR = (int) Math.round(lr + (rr - lr) * t); oG = (int) Math.round(lg + (rg - lg) * t); oB = (int) Math.round(lb + (rb - lb) * t);
                }
                img.setColorArgb(x, y, (clampByte((int) Math.round(255 * cov)) << 24) | (clampByte(oR) << 16) | (clampByte(oG) << 8) | clampByte(oB));
            }
    }

    private void updateWheelFromMouse(double mx, double my) {
        double dx = mx - (this.wheelX + this.wheelSize * 0.5), dy = my - (this.wheelY + this.wheelSize * 0.5);
        this.pickerSat = (float) clamp01(Math.hypot(dx, dy) / Math.max(1.0, (this.wheelSize - 2.0) * 0.5));
        this.pickerHue = (float) (((Math.atan2(dy, dx) / (2.0 * Math.PI)) % 1.0 + 1.0) % 1.0);
        applyCurrentPickerColor();
    }

    private void updateBrightFromMouse(double mx) { this.pickerVal = (float) clamp01((mx - this.brightBarX) / Math.max(1.0, (double) this.brightBarW)); applyCurrentPickerColor(); }
    private void updateAlphaFromMouse(double mx) { this.pickerAlpha = (float) clamp01((mx - this.alphaBarX) / Math.max(1.0, (double) this.alphaBarW)); applyCurrentPickerColor(); }

    private void updateSndVolFromMouse(double mx) {
        sfxVolume = (float) clamp01((mx - this.sndVolBarX) / Math.max(1.0, (double) this.sndVolBarW));
    }

    private void updateSndPitchFromMouse(double mx) {
        float ratio = (float) clamp01((mx - this.sndPitchBarX) / Math.max(1.0, (double) this.sndPitchBarW));
        sfxPitch = Math.round((0.5f + ratio * 1.3f) * 20f) / 20f;
    }

    private void updateSndLenFromMouse(double mx) {
        float ratio = (float) clamp01((mx - this.sndLenBarX) / Math.max(1.0, (double) this.sndLenBarW));
        sfxLength = Math.round((0.5f + ratio * 1.3f) * 20f) / 20f;
    }

    private void updateBgmVolFromMouse(double mx) {
        bgmVolume = (float) clamp01((mx - this.bgmVolBarX) / Math.max(1.0, (double) this.bgmVolBarW));
    }

    private void drawModalCycleRow(DrawContext ctx, int x, int y, int w, int h, int radius,
            String label, String valText, int valCol, int prevX, int nextX, int arrowY, int arrowSz, int valCenterX,
            boolean blockHover, int mx, int my) {
        boolean rowHov = !blockHover && isInside(mx, my, x, y, w, h);
        drawGlassBox(ctx, x, y, w, h, radius,
                rowHov ? 0x7A253042 : 0x5C19212E, rowHov ? 0xB0DCE8F8 : 0x78DCE8F8);
        drawSmoothText(ctx, label, x + (radius >= 6 ? 9 : 8), y + (h - 8) * 0.5f, 0xFFF5F8FC);
        boolean pHov = !this.draggingModal && isInside(mx, my, prevX - 4, y, arrowSz + 8, h);
        boolean nHov = !this.draggingModal && isInside(mx, my, nextX - 4, y, arrowSz + 8, h);
        drawIcon(ctx, TEX_TRI_LEFT, prevX, arrowY, arrowSz, 0xFFFFFFFF);
        drawIcon(ctx, TEX_TRI_RIGHT, nextX, arrowY, arrowSz, 0xFFFFFFFF);
        drawSmoothCenteredText(ctx, valText, valCenterX, y + (h - 8) * 0.5f, valCol);
    }

    private void renderBgmTabContent(DrawContext ctx, int mx, int my) {
        drawModalBtn(ctx, this.bgmToggleBtnX, this.bgmToggleBtnY, this.bgmToggleBtnW, this.bgmToggleBtnH,
                bgmEnabled ? "BGM: ON" : "BGM: OFF", bgmEnabled ? 0xFF6EE7A0 : 0xFFFF9B9B, mx, my, false);
        drawSmoothText(ctx, trUi("音量: ", "Vol: ") + Math.round(bgmVolume * 100f) + "%",
                this.bgmToggleBtnX + this.bgmToggleBtnW + 6, this.bgmToggleBtnY + 3, 0xFFDCE6F4);
        drawModalSlider(ctx, this.bgmVolBarX, this.bgmVolBarY, this.bgmVolBarW, this.bgmVolBarH, bgmVolume,
                bgmEnabled ? 0xCC529BFF : 0x666C7A8E, mx, my);

        boolean bgmPausedNow = BgmEngine.isPaused();
        drawModalBtn(ctx, this.bgmPauseBtnX, this.bgmPauseBtnY, this.bgmPauseBtnW, this.bgmPauseBtnH,
                bgmPausedNow ? trUi("▶ 再開", "▶ Play") : trUi("⏸ 停止", "⏸ Pause"),
                bgmPausedNow ? 0xFF6EE7A0 : 0xFFFFD480, mx, my, false);
        long posMs = BgmEngine.getPositionMs();
        long durMs = BgmEngine.getDurationMs();
        String timeStr = durMs > 0
                ? BgmEngine.formatTimeMs(posMs) + " / " + BgmEngine.formatTimeMs(durMs)
                : "--:-- / --:--";
        drawSmoothText(ctx, timeStr, this.bgmPauseBtnX + this.bgmPauseBtnW + 5, this.bgmPauseBtnY + 3, 0xFFDCE6F4);
        drawModalSlider(ctx, this.bgmSeekBarX, this.bgmSeekBarY, this.bgmSeekBarW, this.bgmSeekBarH,
                (float) BgmEngine.getProgressRatio(), bgmEnabled && durMs > 0 ? 0xCC6EE7A0 : 0x666C7A8E, mx, my);

        boolean blkBgm = this.draggingModal || this.draggingBgmVol || this.draggingBgmSeek;
        String trackName = trimSmoothText(BgmEngine.getBgmDisplayName(selectedBgmKey), Math.max(40, (this.bgmTrackNextX - this.bgmTrackPrevX - this.bgmArrowSz - 8)), true);
        drawModalCycleRow(ctx, this.bgmRowX, this.bgmTrackRowY, this.bgmRowW, this.bgmRowH, 5,
                trUi("曲", "Track"), trackName, 0xFFFFFFFF, this.bgmTrackPrevX, this.bgmTrackNextX, this.bgmTrackArrowY, this.bgmArrowSz, this.bgmTrackValCenterX, blkBgm, mx, my);

        String modeText = bgmPlayMode == 1 ? trUi("1曲リピート", "Repeat One") : (bgmPlayMode == 2 ? trUi("ランダム", "Shuffle") : trUi("全曲ループ", "Loop All"));
        int modeCol = bgmPlayMode == 2 ? 0xFF6EE7A0 : (bgmPlayMode == 1 ? 0xFF7CC4FF : 0xFFFFFFFF);
        drawModalCycleRow(ctx, this.bgmRowX, this.bgmModeRowY, this.bgmRowW, this.bgmRowH, 5,
                trUi("再生順", "Order"), modeText, modeCol, this.bgmModePrevX, this.bgmModeNextX, this.bgmModeArrowY, this.bgmArrowSz, this.bgmModeValCenterX, blkBgm, mx, my);

        drawModalCycleRow(ctx, this.bgmRowX, this.bgmFadeRowY, this.bgmRowW, this.bgmRowH, 5,
                trUi("クロスフェード", "Crossfade"), bgmCrossfade ? "ON" : "OFF", bgmCrossfade ? 0xFF6EE7A0 : 0xFFFF9B9B,
                this.bgmFadePrevX, this.bgmFadeNextX, this.bgmFadeArrowY, this.bgmArrowSz, this.bgmFadeValCenterX, blkBgm, mx, my);

        drawModalCycleRow(ctx, this.bgmRowX, this.bgmPersistRowY, this.bgmRowW, this.bgmRowH, 5,
                trUi("GUI外再生", "Keep Playing"), bgmKeepPlayingOutsideGui ? trUi("閉じた後も継続", "Keep in World") : trUi("GUI中のみ", "GUI Only"),
                bgmKeepPlayingOutsideGui ? 0xFF6EE7A0 : 0xFFFFFFFF,
                this.bgmPersistPrevX, this.bgmPersistNextX, this.bgmPersistArrowY, this.bgmArrowSz, this.bgmPersistValCenterX, blkBgm, mx, my);

        drawModalBtn(ctx, this.bgmFolderBtnX, this.bgmFolderBtnY, this.bgmFolderBtnW, this.bgmFolderBtnH,
                trUi("フォルダを開く", "Open Folder"), 0xFFD4DEE9, mx, my, false);
        drawModalBtn(ctx, this.bgmNextBtnX, this.bgmNextBtnY, this.bgmNextBtnW, this.bgmNextBtnH,
                trUi("次の曲", "Next"), 0xFF9FD0FF, mx, my, false);
        drawModalBtn(ctx, this.bgmDoneBtnX, this.bgmDoneBtnY, this.bgmDoneBtnW, this.bgmDoneBtnH,
                trUi("完了", "Done"), 0xFFFFFFFF, mx, my, true);
    }

    private void updateBgBlurFromMouse(double mx, boolean immediate) {
        bgBlur = (float) clamp01((mx - this.bgBlurBarX) / Math.max(1.0, (double) this.bgBlurBarW));
        long nowMs = System.currentTimeMillis();
        if (immediate || nowMs - lastBgBlurUpdateMs >= 75L) {
            lastBgBlurUpdateMs = nowMs;
            rebuildCustomBgTextureIfNeeded(false);
        }
    }

    private void updateBgDimFromMouse(double mx) {
        float ratio = (float) clamp01((mx - this.bgDimBarX) / Math.max(1.0, (double) this.bgDimBarW));
        bgDim = Math.round(ratio * 1.5f * 20f) / 20f;
    }

    private void updateBgBrightFromMouse(double mx) {
        float ratio = (float) clamp01((mx - this.bgBrightBarX) / Math.max(1.0, (double) this.bgBrightBarW));
        bgBrightness = Math.round((0.4f + ratio * 1.0f) * 20f) / 20f;
    }

    private void updateBgSlideFromMouse(double mx) {
        float ratio = (float) clamp01((mx - this.bgSlideBarX) / Math.max(1.0, (double) this.bgSlideBarW));
        bgSlideshowSec = Math.round(ratio * 120.0f);
        bgSlideshowLastSwitchMs = System.currentTimeMillis();
        syncBgSlideFieldFromCurrent();
        if (bgSlideshowSec > 0 && usePhotoBackground) prefetchNextRandomBgAsync();
    }

    private void updatePickerListScrollFromMouse(double my) {
        int maxS = getPickerListMaxScroll(); if (maxS <= 0) return;
        int tTop = this.pickerListY + 3, tH = this.pickerListH - 6;
        int thumbH = Math.max(14, (int) Math.round((double) tH * (this.pickerListH - 4) / (ColorSlot.values().length * PICKER_ITEM_H)));
        this.pickerListScroll = (int) Math.round(clamp01((my - this.pickerListBarDragOffY - tTop) / Math.max(1, tH - thumbH)) * maxS);
    }

    private void drawSwatchCell(DrawContext ctx, int x, int y, int sz, int argb, int borderCol) {
        int half = sz / 2;
        ctx.fill(x, y, x + sz, y + sz, 0xFF7A8594);
        ctx.fill(x, y, x + half, y + half, 0xFFBCC6D4);
        ctx.fill(x + half, y + half, x + sz, y + sz, 0xFFBCC6D4);
        ctx.fill(x, y, x + sz, y + sz, argb);
        ctx.drawBorder(x, y, sz, sz, borderCol);
    }

    private void renderSettingsModal(DrawContext ctx, int mx, int my, float delta) {
        layoutSettingsModal();
        if (this.activeSettingsTab == SettingsTab.COLOR) rebuildPickerTexturesIfDirty();

        if (this.activeSettingsTab != SettingsTab.BG) ctx.fill(0, 0, this.width, this.height, 0x20060A12);
        drawGlassBoxWithOpacity(ctx, this.modalX, this.modalY, this.modalW, this.modalH, 9, 0xC61D2738, 0xDCE6F0FF, uiModalGlassOpacity);

        for (SettingsTabRect tr : this.settingsTabRects) {
            boolean active = (tr.tab == this.activeSettingsTab);
            boolean hov = !this.draggingModal && isInside(mx, my, tr.x, tr.y, tr.w, tr.h);
            int bg = active ? 0xB83D82E8 : (hov ? 0x7A3A485C : 0x541D2634);
            int bd = active ? 0xFFAAD4FF : (hov ? 0xCCFFFFFF : 0x78DCE8F8);
            drawGlassBox(ctx, tr.x, tr.y, tr.w, tr.h, 5, bg, bd);
            drawSmoothCenteredText(ctx, tr.tab.label(), tr.x + tr.w * 0.5f, tr.y + (tr.h - 8) * 0.5f, active ? 0xFFFFFFFF : 0xFFD4DEE9);
        }

        boolean cHov = !this.draggingModal && isInside(mx, my, this.modalCloseX, this.modalCloseY, this.modalCloseSize, this.modalCloseSize);
        drawGlassBox(ctx, this.modalCloseX, this.modalCloseY, this.modalCloseSize, this.modalCloseSize, 5,
                cHov ? 0x99FFFFFF : 0x48DCE8F8, cHov ? 0xEEFFFFFF : 0x80FFFFFF);
        drawClearIcon(ctx, this.modalCloseX + 2, this.modalCloseY + 2, 6, 0xFFF5F8FC);

        if (this.activeSettingsTab == SettingsTab.THEME) {
            renderThemeTabContent(ctx, mx, my);
        } else if (this.activeSettingsTab == SettingsTab.LANG) {
            renderLangTabContent(ctx, mx, my);
        } else if (this.activeSettingsTab == SettingsTab.BGM) {
            renderBgmTabContent(ctx, mx, my);
        } else if (this.activeSettingsTab == SettingsTab.OTHER) {
            renderOtherTabContent(ctx, mx, my);
        } else if (this.activeSettingsTab == SettingsTab.SOUND) {
            renderSoundTabContent(ctx, mx, my);
        } else if (this.activeSettingsTab == SettingsTab.BG) {
            renderBgTabContent(ctx, mx, my);
        } else {
            renderColorTabContent(ctx, mx, my, delta);
        }
    }

    private void renderLangTabContent(DrawContext ctx, int mx, int my) {
        drawModalCycleRow(ctx, this.langRowX, this.langRowY, this.langRowW, this.langRowH, 6,
                trUi("言語", "Language"), getLangDisplayName(appLang), 0xFFFFFFFF,
                this.langPrevX, this.langNextX, this.langArrowY, this.langArrowSz, this.langValCenterX, this.draggingModal, mx, my);

        String dVal = ruleDetailForceJa ? trUi("日本語", "Japanese") : trUi("選択言語", "Follow UI");
        drawModalCycleRow(ctx, this.langRowX, this.langDetailRowY, this.langRowW, this.langRowH, 6,
                trUi("詳細", "Details"), dVal, ruleDetailForceJa ? 0xFF9FD0FF : 0xFFFFFFFF,
                this.langDetailPrevX, this.langDetailNextX, this.langDetailArrowY, this.langArrowSz, this.langDetailValCenterX, this.draggingModal, mx, my);

        drawModalBtn(ctx, this.langCloseBtnX, this.langCloseBtnY, this.langCloseBtnW, this.langCloseBtnH,
                trUi("完了", "Done"), 0xFFFFFFFF, mx, my, true);
    }

    private void updateUiSpeedFromMouse(double mx) {
        double t = clamp01((mx - this.otherSpeedBarX) / Math.max(1.0, (double) this.otherSpeedBarW));
        uiCloseAnimSpeed = Math.round((0.50f + (float) t * 1.50f) * 20f) / 20f;
    }

    private void updateSubchunkWidthFromMouse(double mx) {
        double t = clamp01((mx - this.otherSubWidthBarX) / Math.max(1.0, (double) this.otherSubWidthBarW));
        SubchunkBorderRenderer.lineWidth = Math.round((1.0f + (float) t * 5.0f) * 2f) / 2f;
    }

    private void resetThemeDefaults() {
        uiGlassOpacity = 1.0f;
        uiBorderOpacity = 1.0f;
        uiCornerRadiusScale = 1.0f;
        uiFontScale = 1.0f;
        uiGlassFeel = 0.50f;
        uiRippleStrength = 0.60f;
        uiSpotlightStrength = 0.55f;
        uiModalGlassOpacity = 1.00f;
        SmoothFont.fontSizeDragging = false;
        SmoothFont.invalidateFontScale();
        saveSettingsToDisk();
        layoutSettingsModal();
    }

    private void updateThemeFeelFromMouse(double mx) {
        double t = clamp01((mx - this.themeFeelBarX) / Math.max(1.0, (double) this.themeFeelBarW));
        uiGlassFeel = Math.round(((float) t) * 20f) / 20f;
    }

    private void updateThemeRippleFromMouse(double mx) {
        double t = clamp01((mx - this.themeRippleBarX) / Math.max(1.0, (double) this.themeRippleBarW));
        uiRippleStrength = Math.round(((float) t) * 20f) / 20f;
    }

    private void updateThemeSpotFromMouse(double mx) {
        double t = clamp01((mx - this.themeSpotBarX) / Math.max(1.0, (double) this.themeSpotBarW));
        uiSpotlightStrength = Math.round(((float) t) * 20f) / 20f;
    }

    private void updateThemeModalOpFromMouse(double mx) {
        double t = clamp01((mx - this.themeModalOpBarX) / Math.max(1.0, (double) this.themeModalOpBarW));
        uiModalGlassOpacity = Math.round((0.25f + (float) t * 1.35f) * 20f) / 20f;
    }

    private void updateThemeGlassFromMouse(double mx) {
        double t = clamp01((mx - this.themeGlassBarX) / Math.max(1.0, (double) this.themeGlassBarW));
        uiGlassOpacity = Math.round((0.25f + (float) t * 1.35f) * 20f) / 20f;
    }

    private void updateThemeBorderFromMouse(double mx) {
        double t = clamp01((mx - this.themeBorderBarX) / Math.max(1.0, (double) this.themeBorderBarW));
        uiBorderOpacity = Math.round(((float) t * 1.60f) * 20f) / 20f;
    }

    private void updateThemeRadiusFromMouse(double mx) {
        double t = clamp01((mx - this.themeRadiusBarX) / Math.max(1.0, (double) this.themeRadiusBarW));
        uiCornerRadiusScale = Math.round(((float) t * 1.80f) * 20f) / 20f;
    }

    private void updateThemeFontFromMouse(double mx) {
        double t = clamp01((mx - this.themeFontBarX) / Math.max(1.0, (double) this.themeFontBarW));
        uiFontScale = Math.round((0.80f + (float) t * 0.45f) * 20f) / 20f;
    }

    private void renderThemeTabContent(DrawContext ctx, int mx, int my) {
        int lx = this.modalX + 8;
        int accent = rawCol(ColorSlot.CARD_ACTIVE_BORDER);

        drawSmoothText(ctx, String.format(Locale.ROOT, "%s %d%%", trUi("透過濃度", "Opacity"), Math.round(uiGlassOpacity * 100)),
                lx, this.themeGlassBarY - 1, 0xFFDCE6F4);
        drawModalSlider(ctx, this.themeGlassBarX, this.themeGlassBarY, this.themeGlassBarW, this.themeGlassBarH,
                (float) clamp01((uiGlassOpacity - 0.25f) / 1.35f), scaleAlpha(accent, 0.85f), mx, my);
        drawMiniResetBtn(ctx, this.themeGlassRstX, this.themeGlassRstY, Math.abs(uiGlassOpacity - 1.0f) < 0.02f, mx, my);

        drawSmoothText(ctx, String.format(Locale.ROOT, "%s %d%%", trUi("枠線の濃さ", "Border"), Math.round(uiBorderOpacity * 100)),
                lx, this.themeBorderBarY - 1, 0xFFDCE6F4);
        drawModalSlider(ctx, this.themeBorderBarX, this.themeBorderBarY, this.themeBorderBarW, this.themeBorderBarH,
                (float) clamp01(uiBorderOpacity / 1.60f), scaleAlpha(accent, 0.85f), mx, my);
        drawMiniResetBtn(ctx, this.themeBorderRstX, this.themeBorderRstY, Math.abs(uiBorderOpacity - 1.0f) < 0.02f, mx, my);

        drawSmoothText(ctx, String.format(Locale.ROOT, "%s %.2fx", trUi("角丸サイズ", "Radius"), uiCornerRadiusScale),
                lx, this.themeRadiusBarY - 1, 0xFFDCE6F4);
        drawModalSlider(ctx, this.themeRadiusBarX, this.themeRadiusBarY, this.themeRadiusBarW, this.themeRadiusBarH,
                (float) clamp01(uiCornerRadiusScale / 1.80f), scaleAlpha(accent, 0.85f), mx, my);
        drawMiniResetBtn(ctx, this.themeRadiusRstX, this.themeRadiusRstY, Math.abs(uiCornerRadiusScale - 1.0f) < 0.02f, mx, my);

        drawSmoothText(ctx, String.format(Locale.ROOT, "%s %d%%", trUi("文字サイズ", "Font Sz"), Math.round(uiFontScale * 100)),
                lx, this.themeFontBarY - 1, 0xFFDCE6F4);
        drawModalSlider(ctx, this.themeFontBarX, this.themeFontBarY, this.themeFontBarW, this.themeFontBarH,
                (float) clamp01((uiFontScale - 0.80f) / 0.45f), scaleAlpha(accent, 0.85f), mx, my);
        drawMiniResetBtn(ctx, this.themeFontRstX, this.themeFontRstY, Math.abs(uiFontScale - 1.0f) < 0.02f, mx, my);

        drawSmoothText(ctx, String.format(Locale.ROOT, "%s %d%%", trUi("ガラス感", "Glass"), Math.round(uiGlassFeel * 100)),
                lx, this.themeFeelBarY - 1, 0xFFDCE6F4);
        drawModalSlider(ctx, this.themeFeelBarX, this.themeFeelBarY, this.themeFeelBarW, this.themeFeelBarH,
                uiGlassFeel, scaleAlpha(accent, 0.85f), mx, my);
        drawMiniResetBtn(ctx, this.themeFeelRstX, this.themeFeelRstY, Math.abs(uiGlassFeel - 0.50f) < 0.02f, mx, my);

        drawSmoothText(ctx, String.format(Locale.ROOT, "%s %d%%", trUi("波紋", "Ripple"), Math.round(uiRippleStrength * 100)),
                lx, this.themeRippleBarY - 1, 0xFFDCE6F4);
        drawModalSlider(ctx, this.themeRippleBarX, this.themeRippleBarY, this.themeRippleBarW, this.themeRippleBarH,
                uiRippleStrength, scaleAlpha(accent, 0.85f), mx, my);
        drawMiniResetBtn(ctx, this.themeRippleRstX, this.themeRippleRstY, Math.abs(uiRippleStrength - 0.60f) < 0.02f, mx, my);

        drawSmoothText(ctx, String.format(Locale.ROOT, "%s %d%%", trUi("追尾線", "Trail"), Math.round(uiSpotlightStrength * 100)),
                lx, this.themeSpotBarY - 1, 0xFFDCE6F4);
        drawModalSlider(ctx, this.themeSpotBarX, this.themeSpotBarY, this.themeSpotBarW, this.themeSpotBarH,
                uiSpotlightStrength, scaleAlpha(accent, 0.85f), mx, my);
        drawMiniResetBtn(ctx, this.themeSpotRstX, this.themeSpotRstY, Math.abs(uiSpotlightStrength - 0.55f) < 0.02f, mx, my);

        drawSmoothText(ctx, String.format(Locale.ROOT, "%s %d%%", trUi("設定透過", "Modal Op"), Math.round(uiModalGlassOpacity * 100)),
                lx, this.themeModalOpBarY - 1, 0xFFDCE6F4);
        drawModalSlider(ctx, this.themeModalOpBarX, this.themeModalOpBarY, this.themeModalOpBarW, this.themeModalOpBarH,
                (float) clamp01((uiModalGlassOpacity - 0.25f) / 1.35f), scaleAlpha(accent, 0.85f), mx, my);
        drawMiniResetBtn(ctx, this.themeModalOpRstX, this.themeModalOpRstY, Math.abs(uiModalGlassOpacity - 1.00f) < 0.02f, mx, my);

        drawModalBtn(ctx, this.themeResetBtnX, this.themeResetBtnY, this.themeResetBtnW, this.themeResetBtnH,
                trUi("テーマ初期化", "Reset Theme"), 0xFFFFC8A2, mx, my, false);
        drawModalBtn(ctx, this.themeCloseBtnX, this.themeCloseBtnY, this.themeCloseBtnW, this.themeCloseBtnH,
                trUi("閉じる", "Close"), 0xFFFFFFFF, mx, my, true);
    }

    private void renderOtherTabContent(DrawContext ctx, int mx, int my) {
        String pVal = switch (playerAfterExecMode) {
            case 1 -> trUi("画面を閉じる", "Close Screen");
            case 2 -> trUi("閉じない", "Stay Open");
            default -> trUi("GUIに戻す", "Keep GUI");
        };
        int pCol = switch (playerAfterExecMode) {
            case 1 -> 0xFFFFC8A2;
            case 2 -> 0xFF7CC4FF;
            default -> 0xFF6EE7A0;
        };
        drawModalCycleRow(ctx, this.langRowX, this.otherPlayerRowY, this.langRowW, this.langRowH, 6,
                trUi("Player実行後", "After Player"), pVal, pCol,
                this.otherPlayerPrevX, this.otherPlayerNextX, this.otherPlayerArrowY, this.langArrowSz, this.otherPlayerValCenterX, this.draggingModal, mx, my);

        String aVal = switch (uiCloseAnimMode) {
            case 1 -> trUi("フェード", "Fade");
            case 2 -> trUi("オフ (即時)", "Off (Instant)");
            default -> trUi("ディゾルブ", "Dissolve");
        };
        int aCol = switch (uiCloseAnimMode) {
            case 1 -> 0xFF7CC4FF;
            case 2 -> 0xFFFFB28A;
            default -> 0xFF6EE7A0;
        };
        drawModalCycleRow(ctx, this.langRowX, this.otherAnimRowY, this.langRowW, this.langRowH, 6,
                trUi("閉じる演出", "Close Anim"), aVal, aCol,
                this.otherAnimPrevX, this.otherAnimNextX, this.otherAnimArrowY, this.langArrowSz, this.otherAnimValCenterX, this.draggingModal, mx, my);

        drawSmoothText(ctx, String.format(Locale.ROOT, "%s %.1fx", trUi("演出速度", "Anim Spd"), uiCloseAnimSpeed),
                this.modalX + 8, this.otherSpeedBarY - 1, uiCloseAnimMode == 2 ? 0xFF8C98AA : 0xFFDCE6F4);
        drawModalSlider(ctx, this.otherSpeedBarX, this.otherSpeedBarY, this.otherSpeedBarW, this.otherSpeedBarH,
                (float) clamp01((uiCloseAnimSpeed - 0.50f) / 1.50f),
                uiCloseAnimMode == 2 ? 0x666C7A8E : 0xCC529BFF, mx, my);
        drawMiniResetBtn(ctx, this.otherSpeedRstX, this.otherSpeedRstY, Math.abs(uiCloseAnimSpeed - 1.0f) < 0.02f, mx, my);

        String subVal = switch (SubchunkBorderRenderer.mode) {
            case 1 -> trUi("常時オン", "Always On");
            case 2 -> trUi("オフ", "Off");
            default -> trUi("F3+G連動", "With F3+G");
        };
        int subCol = switch (SubchunkBorderRenderer.mode) {
            case 1 -> 0xFF7CC4FF;
            case 2 -> 0xFFFFB28A;
            default -> 0xFF6EE7A0;
        };
        drawModalCycleRow(ctx, this.langRowX, this.otherSubModeRowY, this.langRowW, this.langRowH, 6,
                trUi("サブチャンク", "Subchunk"), subVal, subCol,
                this.otherSubModePrevX, this.otherSubModeNextX, this.otherSubModeArrowY, this.langArrowSz, this.otherSubModeValCenterX, this.draggingModal, mx, my);

        drawSmoothText(ctx, String.format(Locale.ROOT, "%s %.1fx", trUi("線の太さ", "Line W"), SubchunkBorderRenderer.lineWidth),
                this.modalX + 8, this.otherSubWidthBarY - 1, SubchunkBorderRenderer.mode == 2 ? 0xFF8C98AA : 0xFFDCE6F4);
        drawModalSlider(ctx, this.otherSubWidthBarX, this.otherSubWidthBarY, this.otherSubWidthBarW, this.otherSubWidthBarH,
                (float) clamp01((SubchunkBorderRenderer.lineWidth - 1.0f) / 5.0f),
                SubchunkBorderRenderer.mode == 2 ? 0x666C7A8E : 0xCC529BFF, mx, my);
        drawMiniResetBtn(ctx, this.otherSubWidthRstX, this.otherSubWidthRstY, Math.abs(SubchunkBorderRenderer.lineWidth - 3.5f) < 0.05f, mx, my);

        drawModalBtn(ctx, this.otherSubThroughBtnX, this.otherSubThroughBtnY, this.otherSubThroughBtnW, this.otherSubThroughBtnH,
                SubchunkBorderRenderer.throughBlocks ? trUi("壁越し: ON", "Through: ON") : trUi("壁越し: OFF", "Through: OFF"),
                SubchunkBorderRenderer.throughBlocks ? 0xFF6EE7A0 : 0xFFFF8A8A, mx, my, false);
        drawModalBtn(ctx, this.otherPortalKeepBtnX, this.otherPortalKeepBtnY, this.otherPortalKeepBtnW, this.otherPortalKeepBtnH,
                PortalItems.keepFloatingPortals ? trUi("浮遊ポータル: ON", "Keep Portal: ON") : trUi("浮遊ポータル: OFF", "Keep Portal: OFF"),
                PortalItems.keepFloatingPortals ? 0xFF6EE7A0 : 0xFFFF8A8A, mx, my, false);

        drawModalBtn(ctx, this.otherToastBtnX, this.otherToastBtnY, this.otherToastBtnW, this.otherToastBtnH,
                toastEnabled ? trUi("通知: ON", "Toast: ON") : trUi("通知: OFF", "Toast: OFF"),
                toastEnabled ? 0xFF6EE7A0 : 0xFFFF8A8A, mx, my, false);
        drawModalBtn(ctx, this.otherResetBtnX, this.otherResetBtnY, this.otherResetBtnW, this.otherResetBtnH,
                trUi("標準に戻す", "Reset UI"), 0xFFE0ECFA, mx, my, false);
        drawModalBtn(ctx, this.otherDoneBtnX, this.otherDoneBtnY, this.otherDoneBtnW, this.otherDoneBtnH,
                trUi("完了", "Done"), 0xFFFFFFFF, mx, my, true);
    }

    private void renderSoundTabContent(DrawContext ctx, int mx, int my) {
        // 1行目：効果音ON/OFF + 音量スライダー
        String onOffLbl = sfxEnabled ? trUi("音: ON", "SFX: ON") : trUi("音: OFF", "SFX: OFF");
        drawModalBtn(ctx, this.sndToggleBtnX, this.sndToggleBtnY, this.sndToggleBtnW, this.sndToggleBtnH,
                onOffLbl, sfxEnabled ? 0xFF6EE7A0 : 0xFFFF8A8A, mx, my, false);

        String volTxt = trUi("音量: ", "Vol: ") + Math.round(sfxVolume * 100f) + "%";
        drawSmoothText(ctx, volTxt, this.sndVolBarX, this.sndVolBarY - 8, 0xFFDCE6F4);
        drawModalSlider(ctx, this.sndVolBarX, this.sndVolBarY, this.sndVolBarW, this.sndVolBarH, sfxVolume,
                sfxEnabled ? 0xCC529BFF : 0x666C7A8E, mx, my);

        // 2行目：プリセット音色
        for (SoundPresetRect pr : this.sndPresetRects) {
            boolean sel = (pr.preset == sfxPreset);
            boolean hov = !this.draggingModal && isInside(mx, my, pr.x, pr.y, pr.w, pr.h);
            int bg = sel ? 0xB83D82E8 : (hov ? 0x8C3A4658 : 0x68242D3B);
            int bd = sel ? 0xFFAAD4FF : (hov ? 0xDDFFFFFF : 0x88DCE8F8);
            drawGlassBox(ctx, pr.x, pr.y, pr.w, pr.h, 5, bg, bd);
            drawSmoothCenteredText(ctx, trimSmoothText(pr.preset.label(), Math.max(12, pr.w - 4), false),
                    pr.x + pr.w * 0.5f, pr.y + (pr.h - 8) * 0.5f, sel ? 0xFFFFFFFF : 0xFFD4DEE9);
        }

        // 3行目：音程（ピッチ）
        drawSmoothText(ctx, String.format(Locale.ROOT, "%s %.2fx", trUi("音程", "Pitch"), sfxPitch),
                this.modalX + 8, this.sndPitchBarY - 1, 0xFFDCE6F4);
        float pitchRatio = (float) clamp01((sfxPitch - 0.5f) / 1.3f);
        drawModalSlider(ctx, this.sndPitchBarX, this.sndPitchBarY, this.sndPitchBarW, this.sndPitchBarH, pitchRatio, 0xCC529BFF, mx, my);

        // 4行目：余韻（長さ）
        drawSmoothText(ctx, String.format(Locale.ROOT, "%s %.2fx", trUi("長さ", "Length"), sfxLength),
                this.modalX + 8, this.sndLenBarY - 1, 0xFFDCE6F4);
        float lenRatio = (float) clamp01((sfxLength - 0.5f) / 1.3f);
        drawModalSlider(ctx, this.sndLenBarX, this.sndLenBarY, this.sndLenBarW, this.sndLenBarH, lenRatio, 0xCC529BFF, mx, my);

        // フッターボタン
        drawModalBtn(ctx, this.sndFolderBtnX, this.sndFolderBtnY, this.sndFolderBtnW, this.sndFolderBtnH,
                trUi("フォルダを開く", "Open Folder"), 0xFFD4DEE9, mx, my, false);
        drawModalBtn(ctx, this.sndResetBtnX, this.sndResetBtnY, this.sndResetBtnW, this.sndResetBtnH,
                trUi("戻す", "Reset"), 0xFFFFC8A2, mx, my, false);
        drawModalBtn(ctx, this.sndDoneBtnX, this.sndDoneBtnY, this.sndDoneBtnW, this.sndDoneBtnH,
                trUi("完了", "Done"), 0xFFFFFFFF, mx, my, true);
    }

    private void drawMiniResetBtn(DrawContext ctx, int x, int y, boolean isDefault, int mx, int my) {
        boolean hov = !this.draggingModal && isInside(mx, my, x, y, BG_RST_BTN_SIZE, BG_RST_BTN_SIZE);
        drawGlassBox(ctx, x, y, BG_RST_BTN_SIZE, BG_RST_BTN_SIZE, 4,
                hov ? 0x8C3A4658 : 0x561E2634, hov ? 0xDDFFFFFF : 0x70DCE8F8);
        int iconCol = hov ? 0xFFFFFFFF : (isDefault ? 0x68A0AEC0 : 0xFFE6F0FF);
        drawResetIcon(ctx, x + 2, y + 2, BG_RST_BTN_SIZE - 4, iconCol);
    }

    private void renderBgTabContent(DrawContext ctx, int mx, int my) {
        drawSmoothText(ctx, String.format(Locale.ROOT, "%s %d%%", trUi("ぼかし", "Blur"), Math.round(bgBlur * 100f)),
                this.modalX + 8, this.bgBlurBarY - 1, 0xFFDCE6F4);
        drawModalSlider(ctx, this.bgBlurBarX, this.bgBlurBarY, this.bgBlurBarW, this.bgBlurBarH, bgBlur,
                usePhotoBackground ? 0xCC529BFF : 0x666C7A8E, mx, my);
        drawMiniResetBtn(ctx, this.bgBlurRstX, this.bgBlurRstY, bgBlur <= 0.01f, mx, my);

        drawSmoothText(ctx, String.format(Locale.ROOT, "%s %d%%", trUi("暗幕の濃さ", "Tint"), Math.round(bgDim * 100f)),
                this.modalX + 8, this.bgDimBarY - 1, 0xFFDCE6F4);
        drawModalSlider(ctx, this.bgDimBarX, this.bgDimBarY, this.bgDimBarW, this.bgDimBarH,
                (float) clamp01(bgDim / 1.5f), 0xCC529BFF, mx, my);
        drawMiniResetBtn(ctx, this.bgDimRstX, this.bgDimRstY, Math.abs(bgDim - 1.0f) < 0.01f, mx, my);

        drawSmoothText(ctx, String.format(Locale.ROOT, "%s %d%%", trUi("背景明るさ", "Bright"), Math.round(bgBrightness * 100f)),
                this.modalX + 8, this.bgBrightBarY - 1, 0xFFDCE6F4);
        drawModalSlider(ctx, this.bgBrightBarX, this.bgBrightBarY, this.bgBrightBarW, this.bgBrightBarH,
                (float) clamp01((bgBrightness - 0.4f) / 1.0f), usePhotoBackground ? 0xCC529BFF : 0x666C7A8E, mx, my);
        drawMiniResetBtn(ctx, this.bgBrightRstX, this.bgBrightRstY, Math.abs(bgBrightness - 1.0f) < 0.01f, mx, my);

        String slideLabel = (bgSlideshowSec <= 0) ? trUi("スライド OFF", "Slide OFF") : String.format(Locale.ROOT, "%s %ds", trUi("スライド", "Slide"), bgSlideshowSec);
        drawSmoothText(ctx, slideLabel, this.modalX + 8, this.bgSlideBarY - 1, 0xFFDCE6F4);
        drawModalSlider(ctx, this.bgSlideBarX, this.bgSlideBarY, this.bgSlideBarW, this.bgSlideBarH,
                (float) clamp01(bgSlideshowSec / 120.0f), (usePhotoBackground && bgSlideshowSec > 0) ? 0xCC529BFF : 0x666C7A8E, mx, my);
        boolean slideF = this.bgSlideField != null && this.bgSlideField.isFocused();
        drawGlassBox(ctx, this.bgSlideBoxX, this.bgSlideBoxY, this.bgSlideBoxW, this.bgSlideBoxH, 4,
                slideF ? 0x661C2432 : 0x48141A24, slideF ? 0xDDFFFFFF : 0x70DCE8F8);
        if (this.bgSlideField != null) {
            if (slideF) {
                this.bgSlideField.visible = true;
                this.bgSlideField.render(ctx, mx, my, 0f);
            } else {
                this.bgSlideField.visible = false;
                String boxTxt = bgSlideshowSec <= 0 ? "OFF" : (bgSlideshowSec + "s");
                drawSmoothCenteredText(ctx, boxTxt, this.bgSlideBoxX + this.bgSlideBoxW * 0.5f, this.bgSlideBoxY + 2,
                        bgSlideshowSec > 0 ? 0xFFE6F0FF : 0xFF8896AA);
            }
        }
        drawMiniResetBtn(ctx, this.bgSlideRstX, this.bgSlideRstY, bgSlideshowSec == 0, mx, my);

        drawModalBtn(ctx, this.bgTabRandBtnX, this.bgTabRandBtnY, this.bgTabRandBtnW, this.bgTabRandBtnH,
                bgRandom ? trUi("ランダム: ON", "Random: ON") : trUi("ランダム: OFF", "Random: OFF"),
                bgRandom ? 0xFF6EE7A0 : 0xFFD4DEE9, mx, my, false);
        drawModalBtn(ctx, this.bgTabDoneBtnX, this.bgTabDoneBtnY, this.bgTabDoneBtnW, this.bgTabDoneBtnH,
                trUi("完了", "Done"), 0xFFFFFFFF, mx, my, true);
    }

    private void drawSleekTrackAndKnob(DrawContext ctx, int x, int y, int w, int h, float ratio, int trackBg, int activeCol, int borderCol, boolean hov) {
        ensureUiTextures();
        int th = 4, ty = y + (h - th) / 2;
        float r = (float) clamp01(ratio);
        drawNineSlice(ctx, TEX_GLASS_FILL, x, ty, w, th, 2, trackBg);
        int fw = Math.round(r * w);
        if (fw >= 3) {
            drawNineSlice(ctx, TEX_GLASS_FILL, x, ty, Math.min(w, fw), th, 2, activeCol);
        }
        drawNineSlice(ctx, TEX_GLASS_BORDER, x, ty, w, th, 2, borderCol);

        int knobSz = hov ? 11 : 10;
        int cx = x + 3 + Math.round(r * Math.max(0, w - 6));
        int kx = cx - knobSz / 2;
        int ky = y + h / 2 - knobSz / 2;
        ctx.drawTexture(RenderLayer::getGuiTextured, TEX_SLIDER_KNOB, kx, ky, 0f, 0f,
                knobSz, knobSz, SLIDER_KNOB_TEX_SIZE, SLIDER_KNOB_TEX_SIZE, SLIDER_KNOB_TEX_SIZE, SLIDER_KNOB_TEX_SIZE,
                hov ? 0xFFFFFFFF : 0xFFF4F8FF);
    }

    private void drawModalSlider(DrawContext ctx, int x, int y, int w, int h, float ratio, int fillCol, int mx, int my) {
        boolean hov = !this.draggingModal && isInside(mx, my, x - 2, y - 3, w + 4, h + 6);
        drawSleekTrackAndKnob(ctx, x, y, w, h, ratio, 0x80151C26, uiCol(ColorSlot.SLIDER_FILL), hov ? 0xCCF4F9FF : 0x58DCE8F8, hov);
    }

    private void renderColorTabContent(DrawContext ctx, int mx, int my, float delta) {
        ensurePickerTextures();
        drawGlassBox(ctx, this.pickerListX, this.pickerListY, this.pickerListW, this.pickerListH, 6, 0x6A131A26, 0x68DCE8F8);
        ColorSlot[] slots = ColorSlot.values();
        int itemRight = this.pickerListX + this.pickerListW - 6;
        ctx.enableScissor(this.pickerListX + 2, this.pickerListY + 2, itemRight, this.pickerListY + this.pickerListH - 2);
        for (int i = 0; i < slots.length; i++) {
            int iy = this.pickerListY + 2 + i * PICKER_ITEM_H - this.pickerListScroll;
            if (iy + PICKER_ITEM_H < this.pickerListY || iy > this.pickerListY + this.pickerListH) continue;
            ColorSlot sl = slots[i];
            boolean sel = (sl == this.activeColorSlot);
            boolean hov = !this.draggingModal && isInside(mx, my, this.pickerListX + 2, iy, itemRight - (this.pickerListX + 2), PICKER_ITEM_H - 1)
                    && my >= this.pickerListY + 2 && my <= this.pickerListY + this.pickerListH - 2;
            if (sel) drawGlassBox(ctx, this.pickerListX + 2, iy, itemRight - (this.pickerListX + 2), PICKER_ITEM_H - 1, 4, 0xA82D5A88, 0xFF88CCFF);
            else if (hov) drawNineSlice(ctx, TEX_GLASS_FILL, this.pickerListX + 2, iy, itemRight - (this.pickerListX + 2), PICKER_ITEM_H - 1, 4, 0x38FFFFFF);

            int rstSz = 9, rstX = itemRight - rstSz - 1, rstY = iy + 1;
            boolean isDef = (rawCol(sl) == sl.defaultColor);
            boolean rHov = hov && mx >= rstX - 1 && mx < itemRight;
            drawSwatchCell(ctx, this.pickerListX + 5, iy + 3, 6, rawCol(sl), 0xAAFFFFFF);
            drawSmoothText(ctx, trimSmoothText(sl.label(), Math.max(12, rstX - (this.pickerListX + 15)), true),
                    this.pickerListX + 13, iy + 1.8f, sel ? 0xFFFFFFFF : 0xFFD4DEE9);
            if (rHov) drawNineSlice(ctx, TEX_GLASS_FILL, rstX, rstY, rstSz, rstSz, 3, 0x55FFFFFF);
            drawResetIcon(ctx, rstX + 1, rstY + 1, rstSz - 2,
                    rHov ? 0xFFFFFFFF : (isDef ? 0x48A0AEC0 : 0xFFE6F0FF));
        }
        ctx.disableScissor();

        int maxS = getPickerListMaxScroll();
        if (maxS > 0) {
            int bx = this.pickerListX + this.pickerListW - 4, tTop = this.pickerListY + 3, tH = this.pickerListH - 6;
            int thumbH = Math.max(14, (int) Math.round((double) tH * (this.pickerListH - 4) / (slots.length * PICKER_ITEM_H)));
            int thumbY = tTop + (int) Math.round((double) this.pickerListScroll / maxS * (tH - thumbH));
            drawNineSlice(ctx, TEX_GLASS_FILL, bx, tTop, 2, tH, 1, 0x2AFFFFFF);
            drawNineSlice(ctx, TEX_GLASS_FILL, bx, thumbY, 2, thumbH, 1, this.draggingPickerListBar ? 0xEEFFFFFF : 0xA8DCE8F8);
        }

        ctx.drawTexture(RenderLayer::getGuiTextured, TEX_COLOR_WHEEL, this.wheelX, this.wheelY, 0f, 0f,
                this.wheelSize, this.wheelSize, WHEEL_TEX_SIZE, WHEEL_TEX_SIZE, WHEEL_TEX_SIZE, WHEEL_TEX_SIZE, 0xFFFFFFFF);
        double rad = (this.wheelSize - 2.0) * 0.5, ang = this.pickerHue * 2.0 * Math.PI;
        double px = this.wheelX + this.wheelSize * 0.5 + Math.cos(ang) * this.pickerSat * rad;
        double py = this.wheelY + this.wheelSize * 0.5 + Math.sin(ang) * this.pickerSat * rad;
        ctx.drawTexture(RenderLayer::getGuiTextured, TEX_WHEEL_RING, (int) Math.round(px - 5.0), (int) Math.round(py - 5.0),
                0f, 0f, 10, 10, WHEEL_RING_TEX_SIZE, WHEEL_RING_TEX_SIZE, WHEEL_RING_TEX_SIZE, WHEEL_RING_TEX_SIZE, 0xFFFFFFFF);

        int curPickerArgb = composeCurrentPickerArgb();

        drawSmoothText(ctx, trUi("使用中の色", "Used Colors"), this.wheelX, this.usedLabelY, 0xFFDCE6F4);
        this.usedSwatchRects.clear();
        List<Integer> used = collectUsedColors();
        int swAreaW = Math.max(20, (this.modalX + this.modalW - 7) - this.wheelX);
        int swSz = 10, swGap = 3, cols = Math.max(1, (swAreaW + swGap) / (swSz + swGap));
        int maxSwatches = Math.min(used.size(), cols * 2);
        for (int i = 0; i < maxSwatches; i++) {
            int sx = this.wheelX + (i % cols) * (swSz + swGap);
            int sy = this.usedSwatchesY + (i / cols) * (swSz + swGap);
            int c = used.get(i);
            boolean hov = !this.draggingModal && isInside(mx, my, sx, sy, swSz, swSz);
            drawSwatchCell(ctx, sx, sy, swSz, c, hov ? 0xFFFFFFFF : ((c == curPickerArgb) ? 0xFF88CCFF : 0x88FFFFFF));
            this.usedSwatchRects.add(new SwatchRect(c, sx, sy, swSz));
        }

        // プレビュー（チェッカー背景＋選択色）とHEX入力欄
        int phX = this.previewBoxX, phY = this.previewBoxY, phW = this.previewBoxW, phH = this.previewBoxH;
        ctx.fill(phX, phY, phX + phW, phY + phH, 0xFF7A8594);
        ctx.fill(phX, phY, phX + phW / 2, phY + phH / 2, 0xFFBCC6D4);
        ctx.fill(phX + phW / 2, phY + phH / 2, phX + phW, phY + phH, 0xFFBCC6D4);
        ctx.fill(phX, phY, phX + phW, phY + phH, curPickerArgb);
        ctx.drawBorder(phX, phY, phW, phH, 0xCCDCE8F8);

        boolean hexF = this.colorHexField != null && this.colorHexField.isFocused();
        drawGlassBox(ctx, this.hexBoxX, this.hexBoxY, this.hexBoxW, this.hexBoxH, 6, 0x881A222E, hexF ? 0xFF88CCFF : 0x70DCE8F8);
        if (this.colorHexField != null) { this.colorHexField.visible = true; this.colorHexField.render(ctx, mx, my, delta); }

        drawSmoothText(ctx, trUi("明るさ ", "Bright ") + Math.round(this.pickerVal * 100f) + "%", this.brightBarX + 1, this.brightBarY - 8, 0xFFDCE6F4);
        ctx.drawTexture(RenderLayer::getGuiTextured, TEX_PICKER_BRIGHT, this.brightBarX, this.brightBarY, 0f, 0f,
                this.brightBarW, this.brightBarH, PICKER_BAR_TEX_W, PICKER_BAR_TEX_H, PICKER_BAR_TEX_W, PICKER_BAR_TEX_H, 0xFFFFFFFF);
        drawNineSlice(ctx, TEX_GLASS_BORDER, this.brightBarX, this.brightBarY, this.brightBarW, this.brightBarH, 4, 0x66FFFFFF);
        drawPickerThumb(ctx, this.brightBarX, this.brightBarY, this.brightBarW, this.brightBarH, this.pickerVal);

        drawSmoothText(ctx, trUi("不透明度 ", "Opacity ") + Math.round(this.pickerAlpha * 100f) + "%", this.alphaBarX + 1, this.alphaBarY - 8, 0xFFDCE6F4);
        ctx.drawTexture(RenderLayer::getGuiTextured, TEX_PICKER_ALPHA, this.alphaBarX, this.alphaBarY, 0f, 0f,
                this.alphaBarW, this.alphaBarH, PICKER_BAR_TEX_W, PICKER_BAR_TEX_H, PICKER_BAR_TEX_W, PICKER_BAR_TEX_H, 0xFFFFFFFF);
        drawNineSlice(ctx, TEX_GLASS_BORDER, this.alphaBarX, this.alphaBarY, this.alphaBarW, this.alphaBarH, 4, 0x66FFFFFF);
        drawPickerThumb(ctx, this.alphaBarX, this.alphaBarY, this.alphaBarW, this.alphaBarH, this.pickerAlpha);

        boolean copiedNow = System.currentTimeMillis() < this.copyFeedbackUntilMs;
        drawMiniModalBtn(ctx, this.copyBtnX, this.copyBtnY, this.copyBtnW, this.copyBtnH,
                copiedNow ? trUi("コピー済", "Copied") : trUi("コピー", "Copy"), copiedNow ? 0xFF6EE7A0 : 0xFFE6F0FF, mx, my);
        drawMiniModalBtn(ctx, this.pasteBtnX, this.pasteBtnY, this.pasteBtnW, this.pasteBtnH, trUi("貼付", "Paste"), 0xFF9FD0FF, mx, my);

        drawModalBtn(ctx, this.pickerResetAllX, this.pickerResetAllY, this.pickerResetAllW, this.pickerResetAllH, trUi("全初期化", "Reset All"), 0xFFFFC8A2, mx, my, false);
        drawModalBtn(ctx, this.pickerCancelX, this.pickerCancelY, this.pickerCancelW, this.pickerCancelH, trUi("キャンセル", "Cancel"), 0xFFF5F8FC, mx, my, false);
        drawModalBtn(ctx, this.pickerDoneX, this.pickerDoneY, this.pickerDoneW, this.pickerDoneH, trUi("完了", "Done"), 0xFFFFFFFF, mx, my, true);
    }

    private void drawMiniModalBtn(DrawContext ctx, int x, int y, int w, int h, String label, int col, int mx, int my) {
        boolean hov = !this.draggingModal && isInside(mx, my, x, y, w, h);
        drawGlassBox(ctx, x, y, w, h, 5, hov ? 0x8C3A4658 : 0x68242D3B, hov ? 0xDDFFFFFF : 0x88DCE8F8);
        drawSmoothCenteredText(ctx, label, x + w * 0.5f, y + (h - 8) * 0.5f, col);
    }

    private void drawModalBtn(DrawContext ctx, int x, int y, int w, int h, String label, int col, int mx, int my, boolean primary) {
        boolean hov = !this.draggingModal && !this.draggingBgModal && isInside(mx, my, x, y, w, h);
        int bg = primary ? (hov ? 0xDA2B8BFF : 0xBE1476F2) : (hov ? 0x7AFFFFFF : 0x521F2836);
        int bd = primary ? (hov ? 0xFFFFFFFF : 0xC8B8DCFF) : (hov ? 0xE8FFFFFF : 0x7CE6F0FF);
        drawGlassBox(ctx, x, y, w, h, 6, bg, bd);
        drawSmoothCenteredText(ctx, label, x + w * 0.5f, y + (h - 8) * 0.5f, col);
    }

    private void drawPickerThumb(DrawContext ctx, int bx, int by, int bw, int bh, float ratio) {
        ensureUiTextures();
        int sz = 11;
        int cx = bx + 4 + Math.round(Math.max(0, bw - 8) * (float) clamp01(ratio));
        ctx.drawTexture(RenderLayer::getGuiTextured, TEX_SLIDER_KNOB, cx - sz / 2, by + bh / 2 - sz / 2, 0f, 0f,
                sz, sz, SLIDER_KNOB_TEX_SIZE, SLIDER_KNOB_TEX_SIZE, SLIDER_KNOB_TEX_SIZE, SLIDER_KNOB_TEX_SIZE, 0xFFFFFFFF);
    }

    private boolean handleSettingsModalClick(double mx, double my, int btn) {
        if (btn == 1) {
            if (this.activeSettingsTab == SettingsTab.COLOR && this.colorHexField != null
                    && isInside(mx, my, this.hexBoxX, this.hexBoxY, this.hexBoxW, this.hexBoxH)) {
                this.colorHexField.setText(""); playSfx(UiSfx.BACK); return true;
            }
            if (this.colorHexField != null) this.colorHexField.setFocused(false);
            if (this.bgSlideField != null) this.bgSlideField.setFocused(false);
            return true;
        }
        if (btn != 0) return true;

        boolean clickedHex = this.activeSettingsTab == SettingsTab.COLOR && this.colorHexField != null
                && isInside(mx, my, this.hexBoxX, this.hexBoxY, this.hexBoxW, this.hexBoxH);
        if (!clickedHex && this.colorHexField != null) this.colorHexField.setFocused(false);
        boolean clickedSlideBox = this.activeSettingsTab == SettingsTab.BG && this.bgSlideField != null
                && isInside(mx, my, this.bgSlideBoxX, this.bgSlideBoxY, this.bgSlideBoxW, this.bgSlideBoxH);
        if (!clickedSlideBox && this.bgSlideField != null) this.bgSlideField.setFocused(false);

        if (isInside(mx, my, this.modalCloseX, this.modalCloseY, this.modalCloseSize, this.modalCloseSize)) {
            playSfx(UiSfx.BACK); closeSettingsModal(false); return true;
        }
        for (SettingsTabRect tr : this.settingsTabRects) {
            if (isInside(mx, my, tr.x, tr.y, tr.w, tr.h)) {
                playSfx(UiSfx.TAP); switchSettingsTab(tr.tab); return true;
            }
        }
        if (isInside(mx, my, this.modalX, this.modalY, this.modalW, 16)) {
            this.draggingModal = true;
            this.modalDragGrabX = mx - this.modalX;
            this.modalDragGrabY = my - this.modalY;
            return true;
        }

        if (this.activeSettingsTab == SettingsTab.LANG) {
            if (isInside(mx, my, this.langPrevX - 4, this.langRowY, (this.langNextX + this.langArrowSz + 4) - (this.langPrevX - 4), this.langRowH)) {
                int idx = 0;
                for (int i = 0; i < SUPPORTED_LANGS.length; i++) if (SUPPORTED_LANGS[i].equals(appLang)) { idx = i; break; }
                boolean goPrev = mx < this.langPrevX + this.langArrowSz + 4;
                int nextIdx = (idx + (goPrev ? SUPPORTED_LANGS.length - 1 : 1)) % SUPPORTED_LANGS.length;
                setAppLanguage(SUPPORTED_LANGS[nextIdx]);
                playSfx(UiSfx.TOGGLE);
                return true;
            }
            if (isInside(mx, my, this.langDetailPrevX - 4, this.langDetailRowY, (this.langDetailNextX + this.langArrowSz + 4) - (this.langDetailPrevX - 4), this.langRowH)) {
                ruleDetailForceJa = !ruleDetailForceJa;
                saveSettingsToDisk();
                updateFilteredRules();
                playSfx(UiSfx.TOGGLE);
                return true;
            }
            if (isInside(mx, my, this.langCloseBtnX, this.langCloseBtnY, this.langCloseBtnW, this.langCloseBtnH)) {
                playSfx(UiSfx.BACK); closeSettingsModal(true); return true;
            }
            return true;
        }

        if (this.activeSettingsTab == SettingsTab.BGM) {
            if (isInside(mx, my, this.bgmToggleBtnX, this.bgmToggleBtnY, this.bgmToggleBtnW, this.bgmToggleBtnH)) {
                bgmEnabled = !bgmEnabled;
                saveSettingsToDisk();
                if (bgmEnabled) BgmEngine.startIfNeeded();
                else BgmEngine.stopImmediate();
                playSfx(UiSfx.TOGGLE);
                return true;
            }
            if (isInside(mx, my, this.bgmVolBarX - 2, this.bgmVolBarY - 3, this.bgmVolBarW + 4, this.bgmVolBarH + 6)) {
                this.draggingBgmVol = true;
                updateBgmVolFromMouse(mx);
                return true;
            }
            if (isInside(mx, my, this.bgmPauseBtnX, this.bgmPauseBtnY, this.bgmPauseBtnW, this.bgmPauseBtnH)) {
                BgmEngine.togglePaused();
                playSfx(UiSfx.TOGGLE);
                return true;
            }
            if (isInside(mx, my, this.bgmSeekBarX - 2, this.bgmSeekBarY - 3, this.bgmSeekBarW + 4, this.bgmSeekBarH + 6)) {
                this.draggingBgmSeek = true;
                BgmEngine.seekToRatio(clamp01((mx - this.bgmSeekBarX) / Math.max(1.0, (double) this.bgmSeekBarW)));
                return true;
            }
            if (isInside(mx, my, this.bgmTrackPrevX - 4, this.bgmTrackRowY, (this.bgmTrackNextX + this.bgmArrowSz + 4) - (this.bgmTrackPrevX - 4), this.bgmRowH)) {
                BgmEngine.refreshBgmEntries();
                if (!AVAILABLE_BGMS.isEmpty()) {
                    int idx = Math.max(0, AVAILABLE_BGMS.indexOf(selectedBgmKey));
                    boolean goPrev = mx < this.bgmTrackValCenterX;
                    int nextIdx = (idx + (goPrev ? AVAILABLE_BGMS.size() - 1 : 1)) % AVAILABLE_BGMS.size();
                    selectedBgmKey = AVAILABLE_BGMS.get(nextIdx);
                    BgmEngine.triggerSwitch();
                    saveSettingsToDisk();
                }
                playSfx(UiSfx.TAP);
                return true;
            }
            if (isInside(mx, my, this.bgmModePrevX - 4, this.bgmModeRowY, (this.bgmModeNextX + this.bgmArrowSz + 4) - (this.bgmModePrevX - 4), this.bgmRowH)) {
                boolean goPrev = mx < this.bgmModeValCenterX;
                bgmPlayMode = (bgmPlayMode + (goPrev ? 2 : 1)) % 3;
                saveSettingsToDisk();
                playSfx(UiSfx.TOGGLE);
                return true;
            }
            if (isInside(mx, my, this.bgmFadePrevX - 4, this.bgmFadeRowY, (this.bgmFadeNextX + this.bgmArrowSz + 4) - (this.bgmFadePrevX - 4), this.bgmRowH)) {
                bgmCrossfade = !bgmCrossfade;
                saveSettingsToDisk();
                playSfx(UiSfx.TOGGLE);
                return true;
            }
            if (isInside(mx, my, this.bgmPersistPrevX - 4, this.bgmPersistRowY, (this.bgmPersistNextX + this.bgmArrowSz + 4) - (this.bgmPersistPrevX - 4), this.bgmRowH)) {
                bgmKeepPlayingOutsideGui = !bgmKeepPlayingOutsideGui;
                saveSettingsToDisk();
                playSfx(UiSfx.TOGGLE);
                return true;
            }
            if (isInside(mx, my, this.bgmFolderBtnX, this.bgmFolderBtnY, this.bgmFolderBtnW, this.bgmFolderBtnH)) {
                openDirectory(getBgmFolder());
                playSfx(UiSfx.TAP);
                return true;
            }
            if (isInside(mx, my, this.bgmNextBtnX, this.bgmNextBtnY, this.bgmNextBtnW, this.bgmNextBtnH)) {
                BgmEngine.requestNextTrack();
                saveSettingsToDisk();
                playSfx(UiSfx.TAP);
                return true;
            }
            if (isInside(mx, my, this.bgmDoneBtnX, this.bgmDoneBtnY, this.bgmDoneBtnW, this.bgmDoneBtnH)) {
                playSfx(UiSfx.BACK); closeSettingsModal(true); return true;
            }
            return true;
        }

        if (this.activeSettingsTab == SettingsTab.THEME) {
            if (isInside(mx, my, this.themeGlassBarX - 2, this.themeGlassBarY - 3, this.themeGlassBarW + 4, this.themeGlassBarH + 6)) {
                this.draggingThemeGlass = true; updateThemeGlassFromMouse(mx); playSfx(UiSfx.TAP); return true;
            }
            if (isInside(mx, my, this.themeGlassRstX, this.themeGlassRstY, BG_RST_BTN_SIZE, BG_RST_BTN_SIZE)) {
                uiGlassOpacity = 1.0f; saveSettingsToDisk(); playSfx(UiSfx.BACK); return true;
            }
            if (isInside(mx, my, this.themeBorderBarX - 2, this.themeBorderBarY - 3, this.themeBorderBarW + 4, this.themeBorderBarH + 6)) {
                this.draggingThemeBorder = true; updateThemeBorderFromMouse(mx); playSfx(UiSfx.TAP); return true;
            }
            if (isInside(mx, my, this.themeBorderRstX, this.themeBorderRstY, BG_RST_BTN_SIZE, BG_RST_BTN_SIZE)) {
                uiBorderOpacity = 1.0f; saveSettingsToDisk(); playSfx(UiSfx.BACK); return true;
            }
            if (isInside(mx, my, this.themeRadiusBarX - 2, this.themeRadiusBarY - 3, this.themeRadiusBarW + 4, this.themeRadiusBarH + 6)) {
                this.draggingThemeRadius = true; updateThemeRadiusFromMouse(mx); playSfx(UiSfx.TAP); return true;
            }
            if (isInside(mx, my, this.themeRadiusRstX, this.themeRadiusRstY, BG_RST_BTN_SIZE, BG_RST_BTN_SIZE)) {
                uiCornerRadiusScale = 1.0f; saveSettingsToDisk(); playSfx(UiSfx.BACK); return true;
            }
            if (isInside(mx, my, this.themeFontBarX - 2, this.themeFontBarY - 3, this.themeFontBarW + 4, this.themeFontBarH + 6)) {
                this.draggingThemeFont = true; SmoothFont.fontSizeDragging = true; updateThemeFontFromMouse(mx); playSfx(UiSfx.TAP); return true;
            }
            if (isInside(mx, my, this.themeFontRstX, this.themeFontRstY, BG_RST_BTN_SIZE, BG_RST_BTN_SIZE)) {
                uiFontScale = 1.0f; SmoothFont.fontSizeDragging = false; SmoothFont.invalidateFontScale(); layoutSettingsModal(); saveSettingsToDisk(); playSfx(UiSfx.BACK); return true;
            }
            if (isInside(mx, my, this.themeFeelBarX - 2, this.themeFeelBarY - 3, this.themeFeelBarW + 4, this.themeFeelBarH + 6)) {
                this.draggingThemeFeel = true; updateThemeFeelFromMouse(mx); playSfx(UiSfx.TAP); return true;
            }
            if (isInside(mx, my, this.themeFeelRstX, this.themeFeelRstY, BG_RST_BTN_SIZE, BG_RST_BTN_SIZE)) {
                uiGlassFeel = 0.50f; saveSettingsToDisk(); playSfx(UiSfx.BACK); return true;
            }
            if (isInside(mx, my, this.themeRippleBarX - 2, this.themeRippleBarY - 3, this.themeRippleBarW + 4, this.themeRippleBarH + 6)) {
                this.draggingThemeRipple = true; updateThemeRippleFromMouse(mx); playSfx(UiSfx.TAP); return true;
            }
            if (isInside(mx, my, this.themeRippleRstX, this.themeRippleRstY, BG_RST_BTN_SIZE, BG_RST_BTN_SIZE)) {
                uiRippleStrength = 0.60f; saveSettingsToDisk(); playSfx(UiSfx.BACK); return true;
            }
            if (isInside(mx, my, this.themeSpotBarX - 2, this.themeSpotBarY - 3, this.themeSpotBarW + 4, this.themeSpotBarH + 6)) {
                this.draggingThemeSpot = true; updateThemeSpotFromMouse(mx); playSfx(UiSfx.TAP); return true;
            }
            if (isInside(mx, my, this.themeSpotRstX, this.themeSpotRstY, BG_RST_BTN_SIZE, BG_RST_BTN_SIZE)) {
                uiSpotlightStrength = 0.55f; saveSettingsToDisk(); playSfx(UiSfx.BACK); return true;
            }
            if (isInside(mx, my, this.themeModalOpBarX - 2, this.themeModalOpBarY - 3, this.themeModalOpBarW + 4, this.themeModalOpBarH + 6)) {
                this.draggingThemeModalOp = true; updateThemeModalOpFromMouse(mx); playSfx(UiSfx.TAP); return true;
            }
            if (isInside(mx, my, this.themeModalOpRstX, this.themeModalOpRstY, BG_RST_BTN_SIZE, BG_RST_BTN_SIZE)) {
                uiModalGlassOpacity = 1.00f; saveSettingsToDisk(); playSfx(UiSfx.BACK); return true;
            }
            if (isInside(mx, my, this.themeResetBtnX, this.themeResetBtnY, this.themeResetBtnW, this.themeResetBtnH)) {
                resetThemeDefaults(); pushToast(trUi("テーマを初期化しました", "Theme reset"), 0xFF7CC4FF); playSfx(UiSfx.BACK); return true;
            }
            if (isInside(mx, my, this.themeCloseBtnX, this.themeCloseBtnY, this.themeCloseBtnW, this.themeCloseBtnH)) {
                closeSettingsModal(true); playSfx(UiSfx.BACK); return true;
            }
            return true;
        }

        if (this.activeSettingsTab == SettingsTab.OTHER) {
            if (isInside(mx, my, this.otherPlayerPrevX - 4, this.otherPlayerRowY, (this.otherPlayerNextX + this.langArrowSz + 4) - (this.otherPlayerPrevX - 4), this.langRowH)) {
                boolean goPrev = mx < this.otherPlayerValCenterX;
                playerAfterExecMode = (playerAfterExecMode + (goPrev ? 2 : 1)) % 3;
                saveSettingsToDisk();
                playSfx(UiSfx.TOGGLE);
                return true;
            }
            if (isInside(mx, my, this.otherAnimPrevX - 4, this.otherAnimRowY, (this.otherAnimNextX + this.langArrowSz + 4) - (this.otherAnimPrevX - 4), this.langRowH)) {
                boolean goPrev = mx < this.otherAnimValCenterX;
                uiCloseAnimMode = (uiCloseAnimMode + (goPrev ? 2 : 1)) % 3;
                saveSettingsToDisk();
                playSfx(UiSfx.TOGGLE);
                return true;
            }
            if (isInside(mx, my, this.otherSpeedBarX - 2, this.otherSpeedBarY - 3, this.otherSpeedBarW + 4, this.otherSpeedBarH + 6)) {
                this.draggingUiSpeed = true; updateUiSpeedFromMouse(mx); playSfx(UiSfx.TAP); return true;
            }
            if (isInside(mx, my, this.otherSpeedRstX, this.otherSpeedRstY, BG_RST_BTN_SIZE, BG_RST_BTN_SIZE)) {
                uiCloseAnimSpeed = 1.0f; saveSettingsToDisk(); playSfx(UiSfx.BACK); return true;
            }
            if (isInside(mx, my, this.otherSubModePrevX - 4, this.otherSubModeRowY, (this.otherSubModeNextX + this.langArrowSz + 4) - (this.otherSubModePrevX - 4), this.langRowH)) {
                boolean goPrev = mx < this.otherSubModeValCenterX;
                SubchunkBorderRenderer.mode = (SubchunkBorderRenderer.mode + (goPrev ? 2 : 1)) % 3;
                saveSettingsToDisk();
                playSfx(UiSfx.TOGGLE);
                return true;
            }
            if (isInside(mx, my, this.otherSubWidthBarX - 2, this.otherSubWidthBarY - 3, this.otherSubWidthBarW + 4, this.otherSubWidthBarH + 6)) {
                this.draggingSubchunkWidth = true; updateSubchunkWidthFromMouse(mx); playSfx(UiSfx.TAP); return true;
            }
            if (isInside(mx, my, this.otherSubWidthRstX, this.otherSubWidthRstY, BG_RST_BTN_SIZE, BG_RST_BTN_SIZE)) {
                SubchunkBorderRenderer.lineWidth = 3.5f; saveSettingsToDisk(); playSfx(UiSfx.BACK); return true;
            }
            if (isInside(mx, my, this.otherSubThroughBtnX, this.otherSubThroughBtnY, this.otherSubThroughBtnW, this.otherSubThroughBtnH)) {
                SubchunkBorderRenderer.throughBlocks = !SubchunkBorderRenderer.throughBlocks;
                saveSettingsToDisk(); playSfx(UiSfx.TOGGLE); return true;
            }
            if (isInside(mx, my, this.otherPortalKeepBtnX, this.otherPortalKeepBtnY, this.otherPortalKeepBtnW, this.otherPortalKeepBtnH)) {
                PortalItems.keepFloatingPortals = !PortalItems.keepFloatingPortals;
                saveSettingsToDisk(); playSfx(UiSfx.TOGGLE); return true;
            }
            if (isInside(mx, my, this.otherToastBtnX, this.otherToastBtnY, this.otherToastBtnW, this.otherToastBtnH)) {
                toastEnabled = !toastEnabled;
                saveSettingsToDisk();
                playSfx(UiSfx.TOGGLE);
                if (toastEnabled) pushToast(trUi("トースト通知を有効にしました", "Toast notifications enabled"), 0xFF6EE7A0);
                return true;
            }
            if (isInside(mx, my, this.otherResetBtnX, this.otherResetBtnY, this.otherResetBtnW, this.otherResetBtnH)) {
                uiCloseAnimMode = 0; uiCloseAnimSpeed = 1.0f; toastEnabled = true;
                SubchunkBorderRenderer.mode = 0; SubchunkBorderRenderer.throughBlocks = true; SubchunkBorderRenderer.lineWidth = 3.5f;
                PortalItems.keepFloatingPortals = true;
                saveSettingsToDisk();
                playSfx(UiSfx.BACK);
                pushToast(trUi("UI設定を標準に戻しました", "UI settings reset to default"), 0xFF7CC4FF);
                return true;
            }
            if (isInside(mx, my, this.otherDoneBtnX, this.otherDoneBtnY, this.otherDoneBtnW, this.otherDoneBtnH)) {
                playSfx(UiSfx.BACK); closeSettingsModal(true); return true;
            }
            return true;
        }

        if (this.activeSettingsTab == SettingsTab.SOUND) {
            if (isInside(mx, my, this.sndToggleBtnX, this.sndToggleBtnY, this.sndToggleBtnW, this.sndToggleBtnH)) {
                sfxEnabled = !sfxEnabled;
                saveSettingsToDisk();
                if (sfxEnabled) playSfx(UiSfx.TOGGLE);
                return true;
            }
            for (SoundPresetRect pr : this.sndPresetRects) {
                if (isInside(mx, my, pr.x, pr.y, pr.w, pr.h)) {
                    sfxPreset = pr.preset;
                    GlassSoundEngine.rebuildBankIfNeeded(true);
                    saveSettingsToDisk();
                    playSfx(UiSfx.TOGGLE);
                    return true;
                }
            }
            if (isInside(mx, my, this.sndVolBarX - 2, this.sndVolBarY - 3, this.sndVolBarW + 4, this.sndVolBarH + 6)) {
                this.draggingSndVol = true;
                updateSndVolFromMouse(mx);
                return true;
            }
            if (isInside(mx, my, this.sndPitchBarX - 2, this.sndPitchBarY - 3, this.sndPitchBarW + 4, this.sndPitchBarH + 6)) {
                this.draggingSndPitch = true;
                updateSndPitchFromMouse(mx);
                return true;
            }
            if (isInside(mx, my, this.sndLenBarX - 2, this.sndLenBarY - 3, this.sndLenBarW + 4, this.sndLenBarH + 6)) {
                this.draggingSndLen = true;
                updateSndLenFromMouse(mx);
                return true;
            }
            if (isInside(mx, my, this.sndFolderBtnX, this.sndFolderBtnY, this.sndFolderBtnW, this.sndFolderBtnH)) {
                openSoundFolder();
                playSfx(UiSfx.TAP);
                return true;
            }
            if (isInside(mx, my, this.sndResetBtnX, this.sndResetBtnY, this.sndResetBtnW, this.sndResetBtnH)) {
                sfxEnabled = true;
                sfxVolume = 0.85f;
                sfxPitch = 1.0f;
                sfxLength = 1.0f;
                sfxPreset = SoundPreset.GLASS;
                GlassSoundEngine.rebuildBankIfNeeded(true);
                saveSettingsToDisk();
                playSfx(UiSfx.BACK);
                return true;
            }
            if (isInside(mx, my, this.sndDoneBtnX, this.sndDoneBtnY, this.sndDoneBtnW, this.sndDoneBtnH)) {
                playSfx(UiSfx.BACK);
                closeSettingsModal(true);
                return true;
            }
            return true;
        }

        if (this.activeSettingsTab == SettingsTab.BG) {
            if (isInside(mx, my, this.bgBlurBarX - 2, this.bgBlurBarY - 3, this.bgBlurBarW + 4, this.bgBlurBarH + 6)) {
                this.draggingBgBlur = true;
                updateBgBlurFromMouse(mx, true);
                return true;
            }
            if (isInside(mx, my, this.bgBlurRstX, this.bgBlurRstY, BG_RST_BTN_SIZE, BG_RST_BTN_SIZE)) {
                bgBlur = 0.0f;
                rebuildCustomBgTextureIfNeeded(true);
                saveSettingsToDisk();
                playSfx(UiSfx.BACK);
                return true;
            }
            if (isInside(mx, my, this.bgDimBarX - 2, this.bgDimBarY - 3, this.bgDimBarW + 4, this.bgDimBarH + 6)) {
                this.draggingBgDim = true;
                updateBgDimFromMouse(mx);
                return true;
            }
            if (isInside(mx, my, this.bgDimRstX, this.bgDimRstY, BG_RST_BTN_SIZE, BG_RST_BTN_SIZE)) {
                bgDim = 1.0f;
                saveSettingsToDisk();
                playSfx(UiSfx.BACK);
                return true;
            }
            if (isInside(mx, my, this.bgBrightBarX - 2, this.bgBrightBarY - 3, this.bgBrightBarW + 4, this.bgBrightBarH + 6)) {
                this.draggingBgBright = true;
                updateBgBrightFromMouse(mx);
                return true;
            }
            if (isInside(mx, my, this.bgBrightRstX, this.bgBrightRstY, BG_RST_BTN_SIZE, BG_RST_BTN_SIZE)) {
                bgBrightness = 1.0f;
                saveSettingsToDisk();
                playSfx(UiSfx.BACK);
                return true;
            }
            if (isInside(mx, my, this.bgSlideBarX - 2, this.bgSlideBarY - 3, this.bgSlideBarW + 4, this.bgSlideBarH + 6)) {
                this.draggingBgSlide = true;
                updateBgSlideFromMouse(mx);
                return true;
            }
            if (clickedSlideBox && this.bgSlideField != null) {
                this.bgSlideField.visible = true;
                this.bgSlideField.setFocused(true);
                this.bgSlideField.mouseClicked(mx, my, btn);
                playSfx(UiSfx.TAP);
                return true;
            }
            if (isInside(mx, my, this.bgSlideRstX, this.bgSlideRstY, BG_RST_BTN_SIZE, BG_RST_BTN_SIZE)) {
                bgSlideshowSec = 0;
                bgSlideshowLastSwitchMs = System.currentTimeMillis();
                syncBgSlideFieldFromCurrent();
                if (!bgRandom) prefetchedBgPixels = null;
                saveSettingsToDisk();
                playSfx(UiSfx.BACK);
                return true;
            }
            if (isInside(mx, my, this.bgTabRandBtnX, this.bgTabRandBtnY, this.bgTabRandBtnW, this.bgTabRandBtnH)) {
                bgRandom = !bgRandom;
                saveSettingsToDisk();
                if ((bgRandom || bgSlideshowSec > 0) && usePhotoBackground) prefetchNextRandomBgAsync();
                else prefetchedBgPixels = null;
                playSfx(UiSfx.TOGGLE);
                pushToast(bgRandom ? trUi("背景ランダム: ON", "Random BG: ON") : trUi("背景ランダム: OFF", "Random BG: OFF"), 0xFF7CC4FF);
                return true;
            }
            if (isInside(mx, my, this.bgTabDoneBtnX, this.bgTabDoneBtnY, this.bgTabDoneBtnW, this.bgTabDoneBtnH)) {
                playSfx(UiSfx.BACK);
                closeSettingsModal(true);
                return true;
            }
            return true;
        }

        // カラータブ操作
        if (isInside(mx, my, this.pickerCancelX, this.pickerCancelY, this.pickerCancelW, this.pickerCancelH)) {
            playSfx(UiSfx.BACK); closeSettingsModal(false); return true;
        }
        if (isInside(mx, my, this.pickerDoneX, this.pickerDoneY, this.pickerDoneW, this.pickerDoneH)) {
            playSfx(UiSfx.BACK); closeSettingsModal(true); return true;
        }
        if (isInside(mx, my, this.pickerResetAllX, this.pickerResetAllY, this.pickerResetAllW, this.pickerResetAllH)) {
            for (ColorSlot s : ColorSlot.values()) THEME_COLORS.put(s, s.defaultColor);
            applyArgbToActiveSlot(this.activeColorSlot.defaultColor); playSfx(UiSfx.BACK); return true;
        }
        if (isInside(mx, my, this.copyBtnX, this.copyBtnY, this.copyBtnW, this.copyBtnH)) {
            int cur = composeCurrentPickerArgb();
            this.copiedColorArgb = cur;
            if (this.client != null && this.client.keyboard != null) {
                this.client.keyboard.setClipboard(String.format(Locale.ROOT, "%08X", cur));
            }
            this.copyFeedbackUntilMs = System.currentTimeMillis() + 1200L;
            playSfx(UiSfx.TAP);
            return true;
        }
        if (isInside(mx, my, this.pasteBtnX, this.pasteBtnY, this.pasteBtnW, this.pasteBtnH)) {
            Integer pasted = (this.client != null && this.client.keyboard != null)
                    ? parseHexString(this.client.keyboard.getClipboard()) : null;
            if (pasted == null) pasted = this.copiedColorArgb;
            if (pasted != null) { applyArgbToActiveSlot(pasted); playSfx(UiSfx.TAP); }
            else playSfx(UiSfx.BACK);
            return true;
        }
        for (SwatchRect sr : this.usedSwatchRects) {
            if (isInside(mx, my, sr.x, sr.y, sr.size, sr.size)) {
                applyArgbToActiveSlot(sr.argb);
                this.copiedColorArgb = sr.argb;
                playSfx(UiSfx.TAP);
                return true;
            }
        }
        if (isInside(mx, my, this.pickerListX, this.pickerListY, this.pickerListW, this.pickerListH)) {
            int maxS = getPickerListMaxScroll();
            if (maxS > 0 && mx >= this.pickerListX + this.pickerListW - 6) {
                int tTop = this.pickerListY + 3, tH = this.pickerListH - 6;
                int thumbH = Math.max(14, (int) Math.round((double) tH * (this.pickerListH - 4) / (ColorSlot.values().length * PICKER_ITEM_H)));
                int thumbY = tTop + (int) Math.round((double) this.pickerListScroll / maxS * (tH - thumbH));
                this.draggingPickerListBar = true;
                if (my >= thumbY && my <= thumbY + thumbH) this.pickerListBarDragOffY = my - thumbY;
                else { this.pickerListBarDragOffY = thumbH * 0.5; updatePickerListScrollFromMouse(my); }
                return true;
            }
            int idx = (int) ((my - (this.pickerListY + 2) + this.pickerListScroll) / PICKER_ITEM_H);
            ColorSlot[] slots = ColorSlot.values();
            if (idx >= 0 && idx < slots.length) {
                int itemRight = this.pickerListX + this.pickerListW - 6;
                if (mx >= itemRight - 11 && mx < itemRight) {
                    ColorSlot target = slots[idx];
                    if (target == this.activeColorSlot) applyArgbToActiveSlot(target.defaultColor);
                    else THEME_COLORS.put(target, target.defaultColor);
                    playSfx(UiSfx.BACK);
                } else {
                    selectColorSlot(slots[idx]); playSfx(UiSfx.TAP);
                }
            }
            return true;
        }
        if (clickedHex && this.colorHexField != null) {
            this.colorHexField.setFocused(true); this.colorHexField.mouseClicked(mx, my, btn); playSfx(UiSfx.TAP); return true;
        }
        if (Math.hypot(mx - (this.wheelX + this.wheelSize * 0.5), my - (this.wheelY + this.wheelSize * 0.5)) <= this.wheelSize * 0.5 + 2.0) {
            this.draggingWheel = true; updateWheelFromMouse(mx, my); playSfx(UiSfx.TAP); return true;
        }
        if (isInside(mx, my, this.brightBarX - 2, this.brightBarY - 3, this.brightBarW + 4, this.brightBarH + 6)) {
            this.draggingBright = true; updateBrightFromMouse(mx); playSfx(UiSfx.TAP); return true;
        }
        if (isInside(mx, my, this.alphaBarX - 2, this.alphaBarY - 3, this.alphaBarW + 4, this.alphaBarH + 6)) {
            this.draggingAlpha = true; updateAlphaFromMouse(mx); playSfx(UiSfx.TAP); return true;
        }
        return true;
    }

    // クローズ崩壊ディゾルブ演出
    @Override
    public void close() {
        if (!bgmKeepPlayingOutsideGui) BgmEngine.beginFadeOut();
        if (uiCloseAnimMode == 2 || this.closing || this.client == null || this.width <= 0 || this.height <= 0) { super.close(); return; }
        playSfx(UiSfx.CLOSE);
        clearTextFieldFocus();
        this.draggingScrollbar = this.draggingSlider = this.draggingTabs = this.draggingMiniBgmSeek = this.settingsModalOpen = this.bgPickerOpen = this.bgmTrackPickerOpen = this.draggingModal = this.draggingBgModal = false;
        this.closing = this.capturePending = true;
        this.closeProgress = 0f;
        this.dissolveShards.clear();
    }

    @Override
    public void resize(MinecraftClient client, int width, int height) {
        if (this.closing) { super.close(); return; }
        super.resize(client, width, height);
    }

    @Override
    public void removed() {
        this.dissolveImage = null; this.dissolveTexture = null;
        this.capturedRgb = null; this.dissolveMask = null; this.dissolveField = null;
        this.tileMinField = null; this.tileMaxField = null; this.dissolveShards.clear();
        if (!bgmKeepPlayingOutsideGui) BgmEngine.stopImmediate();
        if ((bgRandom || bgSlideshowSec > 0) && usePhotoBackground) prefetchNextRandomBgAsync();
        super.removed();
    }

    private void recordMaskRect(int x, int y, int w, int h, int r) {
        if (this.capturePending && w > 0 && h > 0) this.capturedUiRects.add(new UiMaskRect(x, y, w, h, r));
    }

    private static float hash2D(int ix, int iy, int seed) {
        int n = ix * 374761393 + iy * 668265263 + seed * 1442695041;
        n = (n ^ (n >>> 13)) * 1274126177;
        return ((n ^ (n >>> 16)) & 0x00FFFFFF) / 16777216f;
    }

    private static float valueNoise(float x, float y, int seed) {
        int ix = (int) Math.floor(x), iy = (int) Math.floor(y);
        float fx = x - ix, fy = y - iy, ux = fx * fx * (3 - 2 * fx), uy = fy * fy * (3 - 2 * fy);
        float a = hash2D(ix, iy, seed) + (hash2D(ix + 1, iy, seed) - hash2D(ix, iy, seed)) * ux;
        float b = hash2D(ix, iy + 1, seed) + (hash2D(ix + 1, iy + 1, seed) - hash2D(ix, iy + 1, seed)) * ux;
        return a + (b - a) * uy;
    }

    private void fillRoundedMask(byte[] mask, int tw, int th, UiMaskRect rect) {
        double sx = (double) tw / Math.max(1, this.width), sy = (double) th / Math.max(1, this.height);
        double rx0 = rect.x * sx, ry0 = rect.y * sy, rx1 = (rect.x + rect.w) * sx, ry1 = (rect.y + rect.h) * sy;
        int px0 = Math.max(0, (int) Math.floor(rx0)), py0 = Math.max(0, (int) Math.floor(ry0));
        int px1 = Math.min(tw - 1, (int) Math.ceil(rx1)), py1 = Math.min(th - 1, (int) Math.ceil(ry1));
        if (px0 > px1 || py0 > py1) return;
        double hw = (rx1 - rx0) * 0.5, hh = (ry1 - ry0) * 0.5, cx = (rx0 + rx1) * 0.5, cy = (ry0 + ry1) * 0.5;
        double r = Math.min(rect.radius * Math.min(sx, sy), Math.min(hw, hh));
        double bx = Math.max(0.0, hw - r), by = Math.max(0.0, hh - r);
        for (int y = py0; y <= py1; y++) {
            double dy = Math.max(0.0, Math.abs(y + 0.5 - cy) - by);
            int row = y * tw;
            for (int x = px0; x <= px1; x++) {
                double dx = Math.max(0.0, Math.abs(x + 0.5 - cx) - bx);
                if (r >= 1.0 && dx == 0.0 && dy == 0.0) mask[row + x] = (byte) 255;
                else {
                    double dist = Math.hypot(dx, dy) - r;
                    if (dist < 0.5) {
                        int a = (int) Math.round(255.0 * clamp01(0.5 - dist));
                        if (a > (mask[row + x] & 0xFF)) mask[row + x] = (byte) a;
                    }
                }
            }
        }
    }

    private void captureDissolveFrame() {
        try {
            if (this.client == null) { super.close(); return; }
            int fbW = this.client.getWindow().getFramebufferWidth(), fbH = this.client.getWindow().getFramebufferHeight();
            if (fbW <= 0 || fbH <= 0) { super.close(); return; }
            ByteBuffer buf = BufferUtils.createByteBuffer(fbW * fbH * 4);
            GL11.glPixelStorei(GL11.GL_PACK_ALIGNMENT, 1);
            GL11.glReadPixels(0, 0, fbW, fbH, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, buf);

            if (fbW <= DISSOLVE_MAX_DIM && fbH <= DISSOLVE_MAX_DIM) { this.dissolveW = fbW; this.dissolveH = fbH; }
            else {
                double sc = Math.min((double) DISSOLVE_MAX_DIM / fbW, (double) DISSOLVE_MAX_DIM / fbH);
                this.dissolveW = Math.max(64, (int) Math.round(fbW * sc));
                this.dissolveH = Math.max(36, (int) Math.round(fbH * sc));
            }
            boolean exact = (this.dissolveW == fbW && this.dissolveH == fbH);
            int w = this.dissolveW, h = this.dissolveH, total = w * h;
            this.capturedRgb = new int[total]; this.dissolveMask = new byte[total]; this.dissolveField = new short[total];
            for (UiMaskRect rect : this.capturedUiRects) fillRoundedMask(this.dissolveMask, w, h, rect);

            int s1 = this.shardRng.nextInt(100000), s2 = s1 + 7919, s3 = s2 + 15485;
            int nW = Math.max(64, Math.min(480, w / 3)), nH = Math.max(36, Math.min(270, h / 3));
            float[] nGrid = new float[nW * nH];
            float asp = (float) h / Math.max(1f, (float) w), minN = Float.MAX_VALUE, maxN = -Float.MAX_VALUE;
            for (int ny = 0; ny < nH; ny++) {
                float v = (ny + 0.5f) / nH;
                for (int nx = 0; nx < nW; nx++) {
                    float u = (nx + 0.5f) / nW;
                    float f = (valueNoise(u * 12, v * 12 * asp, s1) * 0.54f
                            + valueNoise(u * 26, v * 26 * asp, s2) * 0.30f
                            + valueNoise(u * 56, v * 56 * asp, s3) * 0.16f) * 0.68f + (u * 0.22f + v * 0.44f) * 0.52f;
                    nGrid[ny * nW + nx] = f;
                    if (f < minN) minN = f; if (f > maxN) maxN = f;
                }
            }
            float nRng = Math.max(0.001f, maxN - minN);
            for (int i = 0; i < nGrid.length; i++) nGrid[i] = (nGrid[i] - minN) / nRng;

            this.dissolveTileCols = (w + DISSOLVE_TILE_SIZE - 1) / DISSOLVE_TILE_SIZE;
            this.dissolveTileRows = (h + DISSOLVE_TILE_SIZE - 1) / DISSOLVE_TILE_SIZE;
            int tCnt = this.dissolveTileCols * this.dissolveTileRows;
            this.tileMinField = new short[tCnt]; this.tileMaxField = new short[tCnt];
            Arrays.fill(this.tileMinField, (short) 10001); Arrays.fill(this.tileMaxField, (short) -1);

            NativeImage img = new NativeImage(w, h, true);
            float scNX = (float) (nW - 1) / Math.max(1, w - 1), scNY = (float) (nH - 1) / Math.max(1, h - 1);
            for (int y = 0; y < h; y++) {
                int srcY = exact ? (fbH - 1 - y) : Math.max(0, Math.min(fbH - 1, fbH - 1 - (int) (((y + 0.5f) / h) * fbH)));
                int srcRow = srcY * fbW, row = y * w, tRow = (y / DISSOLVE_TILE_SIZE) * this.dissolveTileCols;
                float gfy = y * scNY; int gy0 = Math.min(nH - 2, Math.max(0, (int) gfy)); float fy = gfy - gy0;
                int gR0 = gy0 * nW, gR1 = (gy0 + 1) * nW;
                for (int x = 0; x < w; x++) {
                    int idx = row + x, mA = this.dissolveMask[idx] & 0xFF;
                    if (mA == 0) { img.setColorArgb(x, y, 0); continue; }
                    int srcX = exact ? x : Math.max(0, Math.min(fbW - 1, (int) (((x + 0.5f) / w) * fbW)));
                    int off = (srcRow + srcX) * 4;
                    int rgb = ((buf.get(off) & 0xFF) << 16) | ((buf.get(off + 1) & 0xFF) << 8) | (buf.get(off + 2) & 0xFF);
                    this.capturedRgb[idx] = rgb; img.setColorArgb(x, y, (mA << 24) | rgb);
                    float gfx = x * scNX; int gx0 = Math.min(nW - 2, Math.max(0, (int) gfx)); float fx = gfx - gx0;
                    float a0 = nGrid[gR0 + gx0] + (nGrid[gR0 + gx0 + 1] - nGrid[gR0 + gx0]) * fx;
                    float a1 = nGrid[gR1 + gx0] + (nGrid[gR1 + gx0 + 1] - nGrid[gR1 + gx0]) * fx;
                    short fv = (short) Math.max(0, Math.min(10000, Math.round((a0 + (a1 - a0) * fy) * 10000f)));
                    this.dissolveField[idx] = fv;
                    int ti = tRow + (x / DISSOLVE_TILE_SIZE);
                    if (fv < this.tileMinField[ti]) this.tileMinField[ti] = fv;
                    if (fv > this.tileMaxField[ti]) this.tileMaxField[ti] = fv;
                }
            }
            NativeImageBackedTexture tex = new NativeImageBackedTexture(img);
            tex.setFilter(!exact, false);
            this.client.getTextureManager().registerTexture(TEX_DISSOLVE, tex);
            this.dissolveImage = img; this.dissolveTexture = tex; this.dissolveRngState = s1 ^ 0x5A5A5A5A;
            if (this.searchField != null) this.searchField.visible = false;
            if (this.valueEditField != null) this.valueEditField.visible = false;
        } catch (Throwable ignored) { super.close(); }
    }

    private int nextFastRand() {
        int x = this.dissolveRngState; x ^= (x << 13); x ^= (x >>> 17); x ^= (x << 5);
        this.dissolveRngState = x; return x & 0x7FFFFFFF;
    }

    private void renderClosingDissolve(DrawContext ctx) {
        if (this.dissolveImage == null || this.dissolveTexture == null) { super.close(); return; }
        float baseDur = (uiCloseAnimMode == 1) ? 0.28f : CLOSE_DURATION_SEC;
        this.closeProgress += this.dt / (baseDur / Math.max(0.5f, uiCloseAnimSpeed));
        if (this.closeProgress >= 1f) { super.close(); return; }
        float p = this.closeProgress, bgFade = Math.max(0f, 1f - p * 1.25f);
        if (bgFade > 0.01f) {
            if (isPhotoBackgroundActive()) renderCustomBackground(ctx, bgFade);
            int ov = scaleAlpha(rawCol(ColorSlot.BG_OVERLAY), bgDim);
            ctx.fillGradient(0, 0, this.width, this.height, scaleAlpha(ov, 0.65f * bgFade), scaleAlpha(ov, bgFade));
        }
        if (uiCloseAnimMode == 1) {
            int sinkY = Math.round(p * p * 10f);
            ctx.drawTexture(RenderLayer::getGuiTextured, TEX_DISSOLVE, 0, sinkY, 0f, 0f,
                    this.width, this.height, this.dissolveW, this.dissolveH, this.dissolveW, this.dissolveH,
                    scaleAlpha(0xFFFFFFFF, Math.max(0f, 1f - p)));
            return;
        }
        int threshold = Math.round(((float) Math.pow(p, 1.08) * 1.14f - 0.04f) * 10000f);
        int whiteB = 190, glowB = 560, sinkY = Math.round(p * p * 7f), w = this.dissolveW, h = this.dissolveH;
        float toGX = (float) this.width / Math.max(1, w), toGY = (float) this.height / Math.max(1, h);
        int shardDiv = Math.max(340, (w * h) / 680);
        boolean dirty = false;
        for (int ty = 0; ty < this.dissolveTileRows; ty++) {
            int tRow = ty * this.dissolveTileCols, y0 = ty * DISSOLVE_TILE_SIZE, y1 = Math.min(h, y0 + DISSOLVE_TILE_SIZE);
            for (int tx = 0; tx < this.dissolveTileCols; tx++) {
                int ti = tRow + tx;
                if (this.tileMaxField[ti] < 0 || this.tileMinField[ti] > threshold + glowB) continue;
                int x0 = tx * DISSOLVE_TILE_SIZE, x1 = Math.min(w, x0 + DISSOLVE_TILE_SIZE);
                boolean rem = false;
                for (int y = y0; y < y1; y++) {
                    int row = y * w;
                    for (int x = x0; x < x1; x++) {
                        int idx = row + x, mA = this.dissolveMask[idx] & 0xFF;
                        if (mA == 0) continue;
                        int d = this.dissolveField[idx] - threshold;
                        if (d >= glowB) { rem = true; continue; }
                        dirty = true;
                        if (d <= 0) {
                            this.dissolveImage.setColorArgb(x, y, 0); this.dissolveMask[idx] = 0;
                            if (this.dissolveShards.size() < MAX_SHARDS && (nextFastRand() % shardDiv) == 0) {
                                this.dissolveShards.add(new DissolveShard(x * toGX, y * toGY + sinkY,
                                        ((nextFastRand() % 100) / 100f - 0.5f) * 28f, 16f + (nextFastRand() % 40),
                                        0.22f + (nextFastRand() % 20) * 0.01f, (nextFastRand() % 3 == 0) ? 2 : 1,
                                        (nextFastRand() % 2 == 0) ? 0xE6F6FF : this.capturedRgb[idx]));
                            }
                        } else if (d < whiteB) {
                            rem = true;
                            this.dissolveImage.setColorArgb(x, y, (Math.round(mA * Math.min(1f, d / 75f)) << 24) | 0x00FFFFFF);
                        } else {
                            rem = true;
                            float t = 1f - (float) (d - whiteB) / (float) (glowB - whiteB), gT = t * t;
                            int rgb = this.capturedRgb[idx], r = (rgb >>> 16) & 0xFF, g = (rgb >>> 8) & 0xFF, b = rgb & 0xFF;
                            this.dissolveImage.setColorArgb(x, y, (mA << 24)
                                    | (Math.min(255, (int) (r + (205 - r) * gT + 50 * gT * gT)) << 16)
                                    | (Math.min(255, (int) (g + (235 - g) * gT + 20 * gT * gT)) << 8)
                                    | Math.min(255, (int) (b + (255 - b) * gT)));
                        }
                    }
                }
                if (!rem) this.tileMaxField[ti] = -1;
            }
        }
        if (dirty) this.dissolveTexture.upload();
        ctx.drawTexture(RenderLayer::getGuiTextured, TEX_DISSOLVE, 0, sinkY, 0f, 0f, this.width, this.height, w, h, w, h, 0xFFFFFFFF);
        Iterator<DissolveShard> it = this.dissolveShards.iterator();
        while (it.hasNext()) {
            DissolveShard s = it.next(); s.life += this.dt;
            if (s.life >= s.maxLife) { it.remove(); continue; }
            s.vy += 260f * this.dt; s.x += s.vx * this.dt; s.y += s.vy * this.dt;
            int sx = Math.round(s.x), sy = Math.round(s.y);
            ctx.fill(sx, sy, sx + s.size, sy + s.size, ((int) (230 * Math.max(0f, 1f - s.life / s.maxLife)) << 24) | (s.rgb & 0x00FFFFFF));
        }
    }

    // お気に入り・プリセット
    private static Path getGlobalFavoritesFile() { return FabricLoader.getInstance().getConfigDir().resolve("carpetgui-favorites.json"); }
    private static Path getGlobalPresetsFile() { return FabricLoader.getInstance().getConfigDir().resolve("carpetgui-presets.json"); }

    private static synchronized void ensureFavoritesLoaded() {
        if (favoritesLoaded) return;
        favoritesLoaded = true;
        Path f = getGlobalFavoritesFile(); if (!Files.exists(f)) return;
        try {
            Matcher m = Pattern.compile("\"([^\"]+)\"").matcher(Files.readString(f, StandardCharsets.UTF_8));
            while (m.find()) if (!m.group(1).isBlank()) GLOBAL_FAVORITES.add(m.group(1));
        } catch (IOException ignored) {}
    }

    private static synchronized void saveFavoritesToDisk() {
        Path f = getGlobalFavoritesFile();
        try {
            if (f.getParent() != null) Files.createDirectories(f.getParent());
            List<String> sorted = new ArrayList<>(GLOBAL_FAVORITES); Collections.sort(sorted);
            StringBuilder sb = new StringBuilder("[\n");
            for (int i = 0; i < sorted.size(); i++)
                sb.append("  \"").append(escapeJson(sorted.get(i))).append(i < sorted.size() - 1 ? "\",\n" : "\"\n");
            Files.writeString(f, sb.append("]\n").toString(), StandardCharsets.UTF_8);
        } catch (IOException ignored) {}
    }

    private boolean isRuleFavorite(String name) { ensureFavoritesLoaded(); return GLOBAL_FAVORITES.contains(name); }
    private void toggleRuleFavorite(String name) { ensureFavoritesLoaded(); if (!GLOBAL_FAVORITES.remove(name)) GLOBAL_FAVORITES.add(name); saveFavoritesToDisk(); }

    private static synchronized void ensurePresetsLoaded() {
        if (presetsLoaded) return;
        presetsLoaded = true;
        for (int s = 1; s <= 3; s++) GLOBAL_PRESETS.put(s, new LinkedHashMap<>());
        Path f = getGlobalPresetsFile(); if (!Files.exists(f)) return;
        try {
            int cur = -1;
            for (String raw : Files.readString(f, StandardCharsets.UTF_8).split("\n")) {
                String l = raw.trim();
                if (l.startsWith("\"1\"")) cur = 1; else if (l.startsWith("\"2\"")) cur = 2; else if (l.startsWith("\"3\"")) cur = 3;
                else if (l.startsWith("}")) cur = -1;
                else if (cur >= 1 && cur <= 3) {
                    Matcher m = Pattern.compile("\"([^\"]+)\"\\s*:\\s*\"([^\"]*)\"").matcher(l);
                    if (m.find()) GLOBAL_PRESETS.get(cur).put(m.group(1), m.group(2));
                }
            }
        } catch (IOException ignored) {}
    }

    private static synchronized void savePresetsToDisk() {
        Path f = getGlobalPresetsFile();
        try {
            if (f.getParent() != null) Files.createDirectories(f.getParent());
            StringBuilder sb = new StringBuilder("{\n");
            for (int s = 1; s <= 3; s++) {
                sb.append("  \"").append(s).append("\": {\n");
                var entries = new ArrayList<>(GLOBAL_PRESETS.getOrDefault(s, Collections.emptyMap()).entrySet());
                for (int i = 0; i < entries.size(); i++)
                    sb.append("    \"").append(escapeJson(entries.get(i).getKey()))
                            .append("\": \"").append(escapeJson(entries.get(i).getValue()))
                            .append(i < entries.size() - 1 ? "\",\n" : "\"\n");
                sb.append(s < 3 ? "  },\n" : "  }\n");
            }
            Files.writeString(f, sb.append("}\n").toString(), StandardCharsets.UTF_8);
        } catch (IOException ignored) {}
    }

    private void saveCurrentToPreset(int slot) {
        ensurePresetsLoaded();
        Map<String, String> snap = new LinkedHashMap<>();
        for (CarpetRule<?> r : allRules) {
            String eff = pendingChanges.getOrDefault(r.name(), RuleHelper.toRuleString(r.value()));
            if (!eff.equals(RuleHelper.toRuleString(r.defaultValue()))) snap.put(r.name(), eff);
        }
        GLOBAL_PRESETS.put(slot, snap); savePresetsToDisk(); playSfx(UiSfx.BACK);
        showPresetStatus("saved", slot, snap.size());
    }

    private void applyPresetSlot(int slot) {
        ensurePresetsLoaded();
        Map<String, String> saved = GLOBAL_PRESETS.getOrDefault(slot, Collections.emptyMap());
        if (saved.isEmpty()) { playSfx(UiSfx.BACK); showPresetStatus("empty", slot, 0); return; }
        Map<String, CarpetRule<?>> byName = new HashMap<>();
        for (CarpetRule<?> r : allRules) byName.put(r.name(), r);
        int applied = 0;
        for (var e : saved.entrySet()) {
            CarpetRule<?> r = byName.get(e.getKey());
            if (r != null) {
                if (!e.getValue().equals(RuleHelper.toRuleString(r.value()))) pendingChanges.put(r.name(), e.getValue());
                applied++;
            }
        }
        if (!pendingChanges.isEmpty()) applyChanges();
        if (selectedRule != null) { configureControlsForRule(selectedRule); syncValueEditField(); }
        if (TAB_MODIFIED_ID.equals(selectedTab)) updateFilteredRules();
        playSfx(UiSfx.BACK); showPresetStatus("applied", slot, applied);
    }

    private void showPresetStatus(String key, int slot, int count) {
        this.presetStatusKey = key;
        this.presetStatusSlot = slot;
        this.presetStatusCount = count;
        this.presetStatusExpireMs = System.currentTimeMillis() + 3000L;
    }

    private void clearTextFieldFocus() {
        if (this.searchField != null) this.searchField.setFocused(false);
        if (this.valueEditField != null) this.valueEditField.setFocused(false);
        if (this.colorHexField != null) this.colorHexField.setFocused(false);
        this.setFocused(null);
    }

    private int getSearchIconX() { return this.width - 18; }
    private int getSearchClearX() { return getSearchIconX() - 10; }
    private int getSearchInputX() { return Math.max(120, getSearchIconX() - SEARCH_INPUT_W - SEARCH_GAP_FROM_ICON); }

    @Override
    protected void init() {
        super.init();
        ensureUiTextures();
        if (SmoothFont.ensureReady()) {
            SmoothFont.ensureChars("0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz_-./:%()[]設定テーマ言語カラーサウンド背景BGMその他閉じる初期化 ", false);
            SmoothFont.uploadAllDirty();
        }
        ensureChatFilterRegistered(); ensureSettingsLoaded();
        bgSlideshowLastSwitchMs = System.currentTimeMillis();
        bgCrossfadeAlpha = 1.0f;
        if (!(bgRandom && usePhotoBackground && applyPrefetchedRandomBgIfReady(false))) {
            reloadCustomBackgroundIfNeeded();
        }
        lastBgPollMs = System.currentTimeMillis(); SmoothFont.ensureReady();
        Thread sfxWarm = new Thread(() -> { GlassSoundEngine.rebuildBankIfNeeded(false); BgmEngine.startIfNeeded(); }, "CarpetGui-SfxWarm");
        sfxWarm.setDaemon(true); sfxWarm.start();
        lastTimeNs = System.nanoTime(); ensureFavoritesLoaded(); ensurePresetsLoaded(); ensureModLangsLoaded();
        loadRulesFromCarpet();

        this.rightPanelX = (int) (this.width * 0.62) + 8;
        this.rightPanelWidth = Math.max(80, this.width - this.rightPanelX - 10);

        this.searchField = createSmoothField(getSearchInputX(), 8, SEARCH_INPUT_W, 12, "");
        this.searchField.setDrawsBackground(false); this.searchField.setMaxLength(16);
        this.searchField.setChangedListener(text -> { this.scrollOffset = 0; updateFilteredRules(); });
        this.addDrawableChild(this.searchField);

        int btnW = Math.min(76, this.rightPanelWidth), btnH = 14, btnGap = 3, btnX = this.rightPanelX + this.rightPanelWidth - btnW;
        this.saveBtnX = btnX; this.saveBtnY = this.height - 6 - btnH; this.saveBtnW = btnW; this.saveBtnH = btnH;
        this.cancelBtnX = btnX; this.cancelBtnY = this.saveBtnY - btnGap - btnH; this.cancelBtnW = btnW; this.cancelBtnH = btnH;
        this.modeBtnX = btnX; this.modeBtnY = this.cancelBtnY - btnGap - btnH; this.modeBtnW = btnW; this.modeBtnH = btnH;

        this.presetAreaX = this.rightPanelX; this.presetAreaW = Math.max(48, Math.min(82, btnX - this.rightPanelX - 6));
        this.presetToggleY = this.modeBtnY; this.presetToggleH = btnH;
        this.presetSlotsY = this.cancelBtnY; this.presetSlotsH = btnH;
        this.presetActionsY = this.saveBtnY; this.presetActionsH = btnH;

        this.editFieldX = this.rightPanelX; this.editFieldW = this.rightPanelWidth; this.editFieldH = 14;
        this.editFieldY = this.modeBtnY - 4 - this.editFieldH;
        this.valueEditField = createSmoothField(this.editFieldX + 6, this.editFieldY + 3, this.editFieldW - 12, 10, "Value");
        this.valueEditField.setDrawsBackground(false);
        this.valueEditField.setChangedListener(t -> {
            if (!updatingValueField && selectedRule != null && !currentRuleIsBoolean) {
                if (t.equals(RuleHelper.toRuleString(selectedRule.value()))) pendingChanges.remove(selectedRule.name());
                else pendingChanges.put(selectedRule.name(), t);
            }
        });
        this.addDrawableChild(this.valueEditField);

        this.colorHexField = createSmoothField(0, 0, 70, 8, "HEX");
        this.colorHexField.setDrawsBackground(false); this.colorHexField.setMaxLength(8);
        this.colorHexField.setChangedListener(text -> {
            if (this.updatingHexField || !this.settingsModalOpen || this.activeSettingsTab != SettingsTab.COLOR) return;
            String cl = text.trim(); if (cl.startsWith("#")) cl = cl.substring(1);
            if (cl.matches("^[0-9A-Fa-f]{8}$")) {
                int p = (int) Long.parseLong(cl, 16);
                THEME_COLORS.put(this.activeColorSlot, p); loadHsvFromArgb(p); this.pickerTexDirty = true;
            } else if (cl.matches("^[0-9A-Fa-f]{6}$")) {
                int p = (clampByte(Math.round(this.pickerAlpha * 255f)) << 24) | (int) Long.parseLong(cl, 16);
                THEME_COLORS.put(this.activeColorSlot, p); loadHsvFromArgb(p); this.pickerTexDirty = true;
            }
        });
        this.bgSlideField = createSmoothField(0, 0, 28, 8, "0");
        this.bgSlideField.setDrawsBackground(false); this.bgSlideField.setMaxLength(4);
        this.bgSlideField.setChangedListener(text -> {
            if (this.updatingHexField || !this.settingsModalOpen || this.activeSettingsTab != SettingsTab.BG) return;
            String clean = text.trim();
            if (clean.isEmpty()) return;
            try {
                int sec = Math.max(0, Math.min(3600, Integer.parseInt(clean)));
                bgSlideshowSec = sec;
                bgSlideshowLastSwitchMs = System.currentTimeMillis();
                if (bgSlideshowSec > 0 && usePhotoBackground) prefetchNextRandomBgAsync();
                saveSettingsToDisk();
            } catch (NumberFormatException ignored) {}
        });
        this.playerNameField = createSmoothField(0, 0, 120, 10, "");
        this.playerNameField.setDrawsBackground(false); this.playerNameField.setMaxLength(16);
        layoutSettingsModal();
        layoutBgPicker();
        layoutPlayerModal();

        this.sliderX = this.rightPanelX; this.sliderWidth = this.rightPanelWidth; this.sliderY = this.editFieldY - 11;
        updateFilteredRules();


    }

    private void loadRulesFromCarpet() {
        allRules.clear(); ruleSources.clear(); ccaRules.clear(); miniTweaksRules.clear(); tabs.clear();
        tabs.addAll(Arrays.asList(TAB_FAVORITES, TAB_ALL_ID, TAB_MODIFIED_ID, "Carpet", TAB_CCA));
        Set<String> seen = new HashSet<>();
        if (CarpetServer.settingsManager != null) {
            for (CarpetRule<?> r : CarpetServer.settingsManager.getCarpetRules()) {
                if (seen.add(r.name())) {
                    allRules.add(r);
                    String srcName = classifyByCategoryOrName(r, false);
                    if (TAB_CCA.equals(srcName)) ccaRules.add(r);
                    else if (TAB_MINITWEAKS.equals(srcName)) miniTweaksRules.add(r);
                    ruleSources.put(r, srcName);
                }
            }
        }
        if (cachedCrystalManagers != null) {
            mergeExtensionManagers(cachedCrystalManagers, cachedMiniTweaksManagers);
        } else {
            startCrystalScanIfNeeded();
        }
        for (CarpetRule<?> r : allRules) {
            String srcName = ruleSources.getOrDefault(r, "Carpet");
            if (!tabs.contains(srcName)) tabs.add(srcName);
        }
        if (!tabs.contains(TAB_PLAYER_ID)) tabs.add(TAB_PLAYER_ID);
    }

    private void mergeExtensionManagers(List<SettingsManager> crystalMgrs, List<SettingsManager> miniMgrs) {
        if (this.crystalMerged || crystalMgrs == null) return;
        this.crystalMerged = true;
        boolean added = false;
        if (!crystalMgrs.isEmpty()) {
            Set<String> seen = new HashSet<>(allRules.size() * 2);
            for (CarpetRule<?> r : allRules) seen.add(r.name());
            for (SettingsManager mgr : crystalMgrs) {
                for (CarpetRule<?> r : mgr.getCarpetRules()) {
                    if (seen.add(r.name())) {
                        allRules.add(r); ccaRules.add(r); ruleSources.put(r, TAB_CCA);
                        added = true;
                    }
                }
            }
            if (added && !tabs.contains(TAB_CCA)) tabs.add(TAB_CCA);
        }
        if (miniMgrs != null && !miniMgrs.isEmpty()) {
            Map<String, CarpetRule<?>> byName = new HashMap<>(allRules.size() * 2);
            for (CarpetRule<?> r : allRules) byName.put(r.name(), r);
            boolean miniAdded = false;
            for (SettingsManager mgr : miniMgrs) {
                for (CarpetRule<?> r : mgr.getCarpetRules()) {
                    CarpetRule<?> existing = byName.get(r.name());
                    if (existing == null) {
                        allRules.add(r); miniTweaksRules.add(r); ruleSources.put(r, TAB_MINITWEAKS);
                        byName.put(r.name(), r);
                        miniAdded = true;
                    } else if (!ccaRules.contains(existing) && !miniTweaksRules.contains(existing)) {
                        miniTweaksRules.add(existing); ruleSources.put(existing, TAB_MINITWEAKS);
                        miniAdded = true;
                    }
                }
            }
            if (miniAdded) {
                if (!tabs.contains(TAB_MINITWEAKS)) {
                    int pIdx = tabs.indexOf(TAB_PLAYER_ID);
                    if (pIdx >= 0) tabs.add(pIdx, TAB_MINITWEAKS);
                    else tabs.add(TAB_MINITWEAKS);
                }
                added = true;
            }
        }
        if (added) updateFilteredRules();
    }

    private static volatile List<SettingsManager> cachedCrystalManagers = null;
    private static volatile List<SettingsManager> cachedMiniTweaksManagers = null;
    private static volatile boolean crystalScanStarted = false;
    private volatile boolean crystalMerged = false;

    private static void startCrystalScanIfNeeded() {
        if (cachedCrystalManagers != null || crystalScanStarted) return;
        crystalScanStarted = true;
        Thread t = new Thread(CarpetGuiScreen::findExtensionSettingsManagersSync, "CarpetGui-ExtScan");
        t.setDaemon(true);
        t.start();
    }

    private static void collectSettingsManagersFromClasses(Collection<String> classes, List<SettingsManager> out) {
        for (String cn : classes) {
            try {
                Class<?> cl = Class.forName(cn, false, CarpetGuiScreen.class.getClassLoader());
                for (Field f : cl.getDeclaredFields())
                    if (Modifier.isStatic(f.getModifiers()) && SettingsManager.class.isAssignableFrom(f.getType())) {
                        try { f.setAccessible(true); if (f.get(null) instanceof SettingsManager sm && !out.contains(sm)) out.add(sm); } catch (Throwable ignored) {}
                    }
                for (Method m : cl.getDeclaredMethods())
                    if (Modifier.isStatic(m.getModifiers()) && m.getParameterCount() == 0 && SettingsManager.class.isAssignableFrom(m.getReturnType())) {
                        try { m.setAccessible(true); if (m.invoke(null) instanceof SettingsManager sm && !out.contains(sm)) out.add(sm); } catch (Throwable ignored) {}
                    }
            } catch (Throwable ignored) {}
        }
    }

    private static void scanModClasses(ModContainer mod, String[] jarKeywords, Set<String> classes) {
        for (Path root : mod.getRootPaths()) {
            try (var w = Files.walk(root)) {
                w.filter(Files::isRegularFile).filter(p -> p.toString().endsWith(".class")).forEach(p -> {
                    String rel = root.relativize(p).toString().replace('\\', '/');
                    if (rel.endsWith(".class") && !rel.contains("$")) classes.add(rel.substring(0, rel.length() - 6).replace('/', '.'));
                });
            } catch (Throwable ignored) {}
        }
        Path modsDir = FabricLoader.getInstance().getGameDir().resolve("mods");
        if (Files.isDirectory(modsDir)) {
            try (var st = Files.list(modsDir)) {
                st.filter(p -> {
                    String fn = p.getFileName().toString().toLowerCase(Locale.ROOT);
                    if (!fn.endsWith(".jar")) return false;
                    for (String kw : jarKeywords) if (fn.contains(kw)) return true;
                    return false;
                }).forEach(jar -> {
                    try (JarInputStream jis = new JarInputStream(Files.newInputStream(jar))) {
                        JarEntry e;
                        while ((e = jis.getNextJarEntry()) != null)
                            if (!e.isDirectory() && e.getName().endsWith(".class") && !e.getName().contains("$"))
                                classes.add(e.getName().substring(0, e.getName().length() - 6).replace('/', '.'));
                    } catch (Throwable ignored) {}
                });
            } catch (Throwable ignored) {}
        }
    }

    private static void findExtensionSettingsManagersSync() {
        if (cachedCrystalManagers != null) return;
        List<SettingsManager> foundCca = new ArrayList<>();
        List<SettingsManager> foundMini = new ArrayList<>();
        Set<String> ccaClasses = new LinkedHashSet<>();
        Set<String> miniClasses = new LinkedHashSet<>();
        if (FabricLoader.getInstance().isModLoaded("minitweaks")) {
            miniClasses.add("minitweaks.MiniTweaksCarpetExtension");
        }
        try {
            for (ModContainer mod : FabricLoader.getInstance().getAllMods()) {
                String id = mod.getMetadata().getId().toLowerCase(Locale.ROOT), n = mod.getMetadata().getName().toLowerCase(Locale.ROOT);
                if (id.contains("cca") || id.contains("crystal") || n.contains("crystal")) {
                    scanModClasses(mod, new String[]{"cca", "crystal"}, ccaClasses);
                } else if (id.contains("minitweaks") || n.contains("minitweaks")) {
                    scanModClasses(mod, new String[]{"minitweaks"}, miniClasses);
                }
            }
        } catch (Throwable ignored) {}
        collectSettingsManagersFromClasses(ccaClasses, foundCca);
        collectSettingsManagersFromClasses(miniClasses, foundMini);
        cachedMiniTweaksManagers = Collections.unmodifiableList(foundMini);
        cachedCrystalManagers = Collections.unmodifiableList(foundCca);
    }

    private String classifyByCategoryOrName(CarpetRule<?> rule, boolean fromCca) {
        if (fromCca) return TAB_CCA;
        if (rule.categories() != null) {
            for (String cat : rule.categories()) {
                if (cat == null) continue;
                String lo = cat.toLowerCase(Locale.ROOT);
                if (lo.contains("cca") || lo.contains("crystal")) return TAB_CCA;
                if (lo.contains("extras")) return "Extra";
                if (lo.contains("tis")) return "TIS";
                if (lo.contains("igny")) return "IGNY";
                if (lo.contains("gca") || lo.equals("gugle")) return "Gugle";
                if (lo.contains("minitweaks")) return TAB_MINITWEAKS;
            }
        }
        String rn = rule.name().toLowerCase(Locale.ROOT);
        return (rn.startsWith("cca") || rn.contains("crystal")) ? TAB_CCA : "Carpet";
    }

    private String detectModSource(CarpetRule<?> rule) { return ruleSources.getOrDefault(rule, "Carpet"); }

    private String getLocalizedDescription(CarpetRule<?> rule) {
        String name = rule.name(), k = name.toLowerCase(Locale.ROOT);
        String targetLang = ruleDetailForceJa ? "ja" : appLang;
        if ("ja".equals(targetLang)) {
            String tr = CarpetGuiTranslations.getDescription(name);
            if (tr != null && !tr.isBlank()) return stripFormattingCodes(tr);
            if (MOD_DESC_JA.containsKey(k)) return stripFormattingCodes(joinDescAndExtra(MOD_DESC_JA.get(k), MOD_EXTRA_JA.get(k)));
            String rt = getRuntimeCarpetDesc(rule);
            if (rt != null && !rt.isBlank()) return stripFormattingCodes(joinDescAndExtra(rt, getRuntimeCarpetExtras(rule)));
            for (String pfx : new String[]{"carpet", "carpettisaddition", "cca", "gca", "igny", "minitweaks"}) {
                String key = pfx + ".rule." + name + ".desc";
                if (I18n.hasTranslation(key)) return stripFormattingCodes(I18n.translate(key));
            }
            if (MOD_DESC_EN.containsKey(k)) return stripFormattingCodes(joinDescAndExtra(MOD_DESC_EN.get(k), MOD_EXTRA_EN.get(k)));
            if (MOD_DESC_ZH.containsKey(k)) return stripFormattingCodes(joinDescAndExtra(MOD_DESC_ZH.get(k), MOD_EXTRA_ZH.get(k)));
            return stripFormattingCodes(CarpetGuiTranslations.getRuleName(name));
        }
        if ("en".equals(targetLang)) {
            if (MOD_DESC_EN.containsKey(k)) return stripFormattingCodes(joinDescAndExtra(MOD_DESC_EN.get(k), MOD_EXTRA_EN.get(k)));
        }
        String rt = getRuntimeCarpetDesc(rule);
        if (rt != null && !rt.isBlank()) return stripFormattingCodes(joinDescAndExtra(rt, getRuntimeCarpetExtras(rule)));
        for (String pfx : new String[]{"carpet", "carpettisaddition", "cca", "gca", "igny", "minitweaks"}) {
            String key = pfx + ".rule." + name + ".desc";
            if (I18n.hasTranslation(key)) return stripFormattingCodes(I18n.translate(key));
        }
        if (MOD_DESC_EN.containsKey(k)) return stripFormattingCodes(joinDescAndExtra(MOD_DESC_EN.get(k), MOD_EXTRA_EN.get(k)));
        String tr = CarpetGuiTranslations.getDescription(name);
        if (tr != null && !tr.isBlank()) return stripFormattingCodes(tr);
        if (MOD_DESC_JA.containsKey(k)) return stripFormattingCodes(joinDescAndExtra(MOD_DESC_JA.get(k), MOD_EXTRA_JA.get(k)));
        return stripFormattingCodes(name);
    }

    private static String joinDescAndExtra(String d, List<String> ex) {
        if (ex == null || ex.isEmpty()) return d;
        StringBuilder sb = new StringBuilder(d);
        for (String s : ex) sb.append('\n').append(s);
        return sb.toString();
    }

    private static String getJapaneseRuleNameFull(String rawName) {
        if (rawName == null) return "";
        String mini = MINITWEAKS_JA_NAMES.get(rawName.toLowerCase(Locale.ROOT));
        if (mini != null) return mini + " (" + rawName + ")";
        return CarpetGuiTranslations.getRuleName(rawName);
    }

    private String getRuleTitleText(String rawName) {
        if (!ruleDetailForceJa && !"ja".equals(appLang)) return rawName;
        return stripFormattingCodes(getJapaneseRuleNameFull(rawName));
    }

    private String extractJapaneseNameOnly(String raw) {
        if (!ruleDetailForceJa && !"ja".equals(appLang)) return raw;
        return cachedJpNames.computeIfAbsent(raw, k -> {
            String full = getJapaneseRuleNameFull(k);
            int idx = full.lastIndexOf(" (");
            return (idx > 0 && full.endsWith(")")) ? full.substring(0, idx) : full;
        });
    }

    private String getTrimmedRuleStr(String str, int maxW, boolean isTitle) {
        if (!appLang.equals(cachedTrimLang)) {
            cachedRuleTrim.clear();
            cachedTrimLang = appLang;
        }
        long key = (((long) str.hashCode()) << 32) ^ (((long) maxW) << 1) ^ (isTitle ? 1L : 0L);
        String hit = cachedRuleTrim.get(key);
        if (hit != null) return hit;
        String res = trimSmoothText(str, maxW, true);
        if (cachedRuleTrim.size() > 2048) cachedRuleTrim.clear();
        cachedRuleTrim.put(key, res);
        return res;
    }

    private void updateFilteredRules() {
        String q = searchField != null ? searchField.getText().toLowerCase(Locale.ROOT).trim() : "";
        this.filteredRules = allRules.stream().filter(rule -> {
            if (TAB_FAVORITES.equals(selectedTab)) return isRuleFavorite(rule.name());
            if (TAB_MODIFIED_ID.equals(selectedTab)) {
                String eff = pendingChanges.getOrDefault(rule.name(), RuleHelper.toRuleString(rule.value()));
                return !eff.equals(RuleHelper.toRuleString(rule.defaultValue()));
            }
            return TAB_ALL_ID.equals(selectedTab) || detectModSource(rule).equals(selectedTab);
        }).filter(rule -> q.isEmpty()
                || rule.name().toLowerCase(Locale.ROOT).contains(q)
                || getJapaneseRuleNameFull(rule.name()).toLowerCase(Locale.ROOT).contains(q)
                || getLocalizedDescription(rule).toLowerCase(Locale.ROOT).contains(q))
                .sorted(Comparator.comparing(CarpetRule::name)).collect(Collectors.toList());
        this.scrollOffset = Math.min(this.scrollOffset, getMaxScrollOffset());
        if (!filteredRules.isEmpty()) {
            if (selectedRule == null || !filteredRules.contains(selectedRule)) selectRule(filteredRules.get(0));
        } else selectRule(null);
    }

    private int getRuleListBottom() { return this.height - (bgmEnabled ? 24 : 6); }

    private int getMaxScrollOffset() { return Math.max(0, (filteredRules.size() * ROW_HEIGHT) - Math.max(1, getRuleListBottom() - CONTENT_TOP)); }
    private void selectRule(CarpetRule<?> rule) { this.selectedRule = rule; this.detailScrollOffset = 0; configureControlsForRule(rule); syncValueEditField(); }
    private boolean isBooleanValue(String v) { return "true".equalsIgnoreCase(v.trim()) || "false".equalsIgnoreCase(v.trim()); }

    private List<String> extractOptionsForRule(CarpetRule<?> rule, String raw) {
        Set<String> opts = new LinkedHashSet<>();
        String ln = rule.name().toLowerCase(Locale.ROOT);
        if (ln.equals("lightupdates")) opts.addAll(Arrays.asList("ignored", "off", "on", "suppressed"));
        else if (ln.contains("permission") || ln.equals("carpetcommandpermissionlevel")) opts.addAll(Arrays.asList("ops", "true", "false", "0", "1", "2", "3", "4"));
        else if (ln.contains("mode")) opts.addAll(Arrays.asList("true", "false", "on", "off"));
        String def = RuleHelper.toRuleString(rule.defaultValue());
        if (def != null && !def.isBlank()) opts.add(def.trim());
        if (raw != null && !raw.isBlank()) opts.add(raw.trim());
        if (opts.size() <= 1 || (opts.size() <= 2 && opts.containsAll(Arrays.asList("true", "false")))) return Collections.emptyList();
        return new ArrayList<>(opts);
    }

    private void configureControlsForRule(CarpetRule<?> rule) {
        this.currentRuleIsBoolean = false; this.currentRuleOptions = Collections.emptyList();
        this.sliderActive = this.draggingSlider = false;
        if (rule == null) return;
        String raw = pendingChanges.getOrDefault(rule.name(), RuleHelper.toRuleString(rule.value()));
        if (isBooleanValue(raw)) { this.currentRuleIsBoolean = true; return; }
        List<String> opts = extractOptionsForRule(rule, raw);
        if (!opts.isEmpty()) { this.currentRuleOptions = opts; return; }
        try {
            double p = Double.parseDouble(raw.trim()); if (!Double.isFinite(p)) return;
            this.sliderActive = true;
            this.sliderIsFloat = raw.contains(".") || rule.value() instanceof Float || rule.value() instanceof Double;
            if (p < 0) { this.sliderMin = Math.min(-10, Math.floor(p * 1.5)); this.sliderMax = Math.max(32, Math.ceil(Math.abs(p) * 2)); }
            else if (p <= 1 && this.sliderIsFloat) { this.sliderMin = 0; this.sliderMax = 5; }
            else if (p <= 16) { this.sliderMin = 0; this.sliderMax = 64; }
            else if (p <= 128) { this.sliderMin = 0; this.sliderMax = Math.max(128, Math.ceil(p * 1.5)); }
            else { this.sliderMin = 0; this.sliderMax = Math.ceil(p * 2); }
        } catch (NumberFormatException ignored) { this.sliderActive = false; }
    }

    private void syncValueEditField() {
        if (this.valueEditField == null) return;
        updatingValueField = true;
        boolean show = selectedRule != null && !currentRuleIsBoolean && currentRuleOptions.isEmpty();
        this.valueEditField.visible = show; this.valueEditField.setEditable(show);
        if (!show) { this.valueEditField.setText(""); this.valueEditField.setFocused(false); }
        else this.valueEditField.setText(pendingChanges.getOrDefault(selectedRule.name(), RuleHelper.toRuleString(selectedRule.value())));
        updatingValueField = false;
    }

    private void applyChanges() {
        if (this.client == null || this.client.player == null || pendingChanges.isEmpty()) return;
        beginChatSuppression(Math.min(4000L, 1200L + pendingChanges.size() * 40L));
        Map<String, CarpetRule<?>> byName = new HashMap<>();
        for (CarpetRule<?> r : allRules) byName.put(r.name(), r);
        for (var e : pendingChanges.entrySet()) {
            CarpetRule<?> r = byName.get(e.getKey());
            String pfx = (r != null && ccaRules.contains(r)) ? "cca " : "carpet ";
            this.client.player.networkHandler.sendChatCommand(
                    permanentMode ? (pfx + "setDefault " + e.getKey() + " " + e.getValue()) : (pfx + e.getKey() + " " + e.getValue()));
        }
        committedChanges.putAll(pendingChanges);
        pendingChanges.clear();
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {}

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        long now = System.nanoTime();
        dt = lastTimeNs == 0 ? 0.016f : Math.min(0.1f, (now - lastTimeNs) / 1e9f);
        lastTimeNs = now;

        if (this.closing && !this.capturePending) { renderClosingDissolve(context); return; }
        if (!this.crystalMerged && cachedCrystalManagers != null) mergeExtensionManagers(cachedCrystalManagers, cachedMiniTweaksManagers);

        if (bgCrossfadeAlpha < 1.0f) bgCrossfadeAlpha = Math.min(1.0f, bgCrossfadeAlpha + dt * 1.15f);
        if ((usePhotoBackground || this.bgPickerOpen) && !this.closing) {
            applyPendingBgIfReady();
            long nowMs = System.currentTimeMillis();
            if (bgSlideshowSec > 0 && usePhotoBackground && customBgAvailable && !this.bgPickerOpen
                    && nowMs - bgSlideshowLastSwitchMs >= bgSlideshowSec * 1000L) {
                if (applyPrefetchedRandomBgIfReady(true)) {
                    bgSlideshowLastSwitchMs = nowMs;
                    prefetchNextRandomBgAsync();
                } else {
                    prefetchNextRandomBgAsync();
                }
            }
            if (nowMs - lastBgPollMs >= 600L) { lastBgPollMs = nowMs; reloadCustomBackgroundIfNeeded(); }
        }
        if (this.capturePending) this.capturedUiRects.clear();

        float zenTarget = this.zenMode ? 1.0f : 0.0f;
        if (Math.abs(this.zenFade - zenTarget) > 0.002f) {
            this.zenFade += (zenTarget - this.zenFade) * Math.min(1.0f, dt * 10.0f);
        } else {
            this.zenFade = zenTarget;
        }

        if (isPhotoBackgroundActive()) renderCustomBackground(context, 1f);
        else this.applyBlur();
        float effDim = this.zenMode ? bgDim * (1.0f - 0.35f * this.zenFade) : bgDim;
        int ov = scaleAlpha(uiCol(ColorSlot.BG_OVERLAY), effDim);
        context.fillGradient(0, 0, this.width, this.height, scaleAlpha(ov, 0.65f), ov);

        if (this.zenMode) {
            renderZenOverlay(context, this.capturePending ? -1000 : mouseX, this.capturePending ? -1000 : mouseY);
        } else {
            boolean modalOpen = this.settingsModalOpen || this.bgPickerOpen || this.playerModalOpen || this.bgmTrackPickerOpen;
            int effMX = (this.capturePending || modalOpen) ? -1000 : mouseX;
            int effMY = (this.capturePending || modalOpen) ? -1000 : mouseY;
            renderTabsAndIcons(context, effMX, effMY);
            renderRuleList(context, effMX, effMY);
            if (bgmEnabled) renderMiniBgmPlayer(context, effMX, effMY);
            renderRightPanel(context, effMX, effMY);
            super.render(context, effMX, effMY, delta);
        }

        if (this.settingsModalOpen && !this.capturePending) renderSettingsModal(context, mouseX, mouseY, delta);
        else if (this.bgPickerOpen && !this.capturePending) renderBgPickerModal(context, mouseX, mouseY);
        else if (this.playerModalOpen && !this.capturePending) renderPlayerModal(context, mouseX, mouseY, delta);
        else if (this.bgmTrackPickerOpen && !this.capturePending) renderBgmTrackPickerPopup(context, mouseX, mouseY);
        if (!this.capturePending) {
            renderCursorTrail(context, mouseX, mouseY);
            renderRipples(context);
            renderToasts(context);
        }
        if (this.capturePending) { context.draw(); captureDissolveFrame(); this.capturePending = false; }
    }

    private void drawNineSlice(DrawContext ctx, Identifier tex, int x, int y, int w, int h, int radius, int col) {
        if (w <= 0 || h <= 0) return;
        int c = Math.min(radius, Math.min(w / 2, h / 2)), tc = ROUND_TEX_CORNER, ts = ROUND_TEX_SIZE, tm = ts - tc * 2;
        int mw = w - c * 2, mh = h - c * 2;
        if (c <= 0) {
            if (tex == TEX_GLASS_FILL) ctx.fill(x, y, x + w, y + h, col);
            else if (tex == TEX_GLASS_BORDER) ctx.drawBorder(x, y, w, h, col);
            return;
        }
        ctx.drawTexture(RenderLayer::getGuiTextured, tex, x, y, 0, 0, c, c, tc, tc, ts, ts, col);
        ctx.drawTexture(RenderLayer::getGuiTextured, tex, x + w - c, y, ts - tc, 0, c, c, tc, tc, ts, ts, col);
        ctx.drawTexture(RenderLayer::getGuiTextured, tex, x, y + h - c, 0, ts - tc, c, c, tc, tc, ts, ts, col);
        ctx.drawTexture(RenderLayer::getGuiTextured, tex, x + w - c, y + h - c, ts - tc, ts - tc, c, c, tc, tc, ts, ts, col);
        if (mw > 0) {
            ctx.drawTexture(RenderLayer::getGuiTextured, tex, x + c, y, tc, 0, mw, c, tm, tc, ts, ts, col);
            ctx.drawTexture(RenderLayer::getGuiTextured, tex, x + c, y + h - c, tc, ts - tc, mw, c, tm, tc, ts, ts, col);
        }
        if (mh > 0) {
            ctx.drawTexture(RenderLayer::getGuiTextured, tex, x, y + c, 0, tc, c, mh, tc, tm, ts, ts, col);
            ctx.drawTexture(RenderLayer::getGuiTextured, tex, x + w - c, y + c, ts - tc, tc, c, mh, tc, tm, ts, ts, col);
        }
        if (mw > 0 && mh > 0) ctx.drawTexture(RenderLayer::getGuiTextured, tex, x + c, y + c, tc, tc, mw, mh, tm, tm, ts, ts, col);
    }

    private static NativeImage buildRippleImage(int sz) {
        NativeImage img = new NativeImage(sz, sz, true);
        float half = sz * 0.5f;
        for (int y = 0; y < sz; y++) {
            for (int x = 0; x < sz; x++) {
                float dx = (x + 0.5f - half) / half;
                float dy = (y + 0.5f - half) / half;
                float d = (float) Math.hypot(dx, dy);
                if (d >= 1.0f) { img.setColorArgb(x, y, 0); continue; }
                float ring = (float) Math.exp(-Math.pow((d - 0.80f) / 0.105f, 2.0));
                float inner = (d < 0.82f) ? (d / 0.82f) * (d / 0.82f) * 0.22f : 0.0f;
                float edgeFade = (d > 0.90f) ? (1.0f - (d - 0.90f) / 0.10f) : 1.0f;
                int a = clampByte(Math.round(Math.min(1.0f, ring + inner) * Math.max(0.0f, edgeFade) * 255.0f));
                img.setColorArgb(x, y, (a << 24) | 0x00FFFFFF);
            }
        }
        return img;
    }

    private static int mixRgbColor(int c1, int c2, float t) {
        int r = Math.round(((c1 >>> 16) & 0xFF) * (1.0f - t) + ((c2 >>> 16) & 0xFF) * t);
        int g = Math.round(((c1 >>> 8) & 0xFF) * (1.0f - t) + ((c2 >>> 8) & 0xFF) * t);
        int b = Math.round((c1 & 0xFF) * (1.0f - t) + (c2 & 0xFF) * t);
        return (clampByte(r) << 16) | (clampByte(g) << 8) | clampByte(b);
    }

    private void spawnRipple(float x, float y) {
        if (uiRippleStrength <= 0.01f) return;
        long now = System.currentTimeMillis();
        this.activeRipples.add(new RippleEntry(x, y, now, 420L));
        while (this.activeRipples.size() > 12) this.activeRipples.remove(0);
    }

    private void renderRipples(DrawContext ctx) {
        if (this.activeRipples.isEmpty() || uiRippleStrength <= 0.01f) {
            if (uiRippleStrength <= 0.01f) this.activeRipples.clear();
            return;
        }
        ensureUiTextures();
        long now = System.currentTimeMillis();
        this.activeRipples.removeIf(r -> now - r.createdMs >= r.durationMs);
        if (this.activeRipples.isEmpty()) return;
        int accent = rawCol(ColorSlot.CARD_ACTIVE_BORDER) & 0x00FFFFFF;
        int tint = mixRgbColor(0xFFFFFF, accent, 0.28f);
        for (RippleEntry r : this.activeRipples) {
            float t = (float) Math.max(0.0, Math.min(1.0, (now - r.createdMs) / (double) r.durationMs));
            float ease = 1.0f - (float) Math.pow(1.0f - t, 3.0);
            float radius = 4.0f + ease * 46.0f;
            float alpha = (1.0f - t) * (1.0f - t * 0.35f) * 0.55f * uiRippleStrength;
            int a = clampByte(Math.round(alpha * 255.0f));
            if (a <= 1) continue;
            int sz = Math.max(2, Math.round(radius * 2.0f));
            int dx = Math.round(r.x - radius);
            int dy = Math.round(r.y - radius);
            ctx.drawTexture(RenderLayer::getGuiTextured, TEX_RIPPLE, dx, dy, 0f, 0f, sz, sz, FX_TEX_SIZE, FX_TEX_SIZE, FX_TEX_SIZE, FX_TEX_SIZE, (a << 24) | tint);
        }
    }

    private void renderCursorTrail(DrawContext ctx, int mx, int my) {
        if (uiSpotlightStrength <= 0.01f || this.zenMode) {
            if (!this.cursorTrail.isEmpty()) this.cursorTrail.clear();
            this.trailSmoothX = Float.NaN;
            this.trailSmoothY = Float.NaN;
            this.trailLastNano = 0L;
            return;
        }
        long nowNano = System.nanoTime();
        long nowMs = System.currentTimeMillis();
        float dt = (this.trailLastNano == 0L) ? 0.016f : Math.min(0.05f, Math.max(0.001f, (nowNano - this.trailLastNano) / 1_000_000_000.0f));
        this.trailLastNano = nowNano;

        final long lifeMs = 340L;
        this.cursorTrail.removeIf(p -> nowMs - p.createdMs >= lifeMs);

        // サブピクセル精度のカーソル座標を取得し、わずかな指数平滑化で手ブレ・1pxステップを除去
        float rawX = mx, rawY = my;
        boolean validCursor = (mx >= -50 && my >= -50);
        if (validCursor && this.client != null && this.client.mouse != null && this.client.getWindow() != null) {
            int winW = Math.max(1, this.client.getWindow().getWidth());
            int winH = Math.max(1, this.client.getWindow().getHeight());
            rawX = (float) (this.client.mouse.getX() * this.width / (double) winW);
            rawY = (float) (this.client.mouse.getY() * this.height / (double) winH);
        }

        if (validCursor) {
            if (Float.isNaN(this.trailSmoothX) || Float.isNaN(this.trailSmoothY)) {
                this.trailSmoothX = rawX;
                this.trailSmoothY = rawY;
                this.cursorTrail.add(new TrailPoint(rawX, rawY, nowMs));
            } else {
                // フレームレート非依存の高速追従スムージング（遅延感は最小、滑らかさ最大）
                float follow = 1.0f - (float) Math.exp(-34.0 * dt);
                this.trailSmoothX += (rawX - this.trailSmoothX) * follow;
                this.trailSmoothY += (rawY - this.trailSmoothY) * follow;
                int sz = this.cursorTrail.size();
                if (sz == 0) {
                    this.cursorTrail.add(new TrailPoint(this.trailSmoothX, this.trailSmoothY, nowMs));
                } else {
                    TrailPoint last = this.cursorTrail.get(sz - 1);
                    double dist = Math.hypot(this.trailSmoothX - last.x, this.trailSmoothY - last.y);
                    if (dist >= 0.45) {
                        this.cursorTrail.add(new TrailPoint(this.trailSmoothX, this.trailSmoothY, nowMs));
                        while (this.cursorTrail.size() > 96) this.cursorTrail.remove(0);
                    }
                }
            }
        }

        int rawCount = this.cursorTrail.size();
        if (rawCount < 2) return;

        List<TrailPoint> smooth = buildSmoothTrail(this.cursorTrail);
        int count = smooth.size();
        if (count < 2) return;

        int rawTrail = rawCol(ColorSlot.CURSOR_TRAIL);
        float userAlpha = ((rawTrail >>> 24) & 0xFF) / 255.0f;
        if (userAlpha <= 0.005f) return;
        int trailRgb = rawTrail & 0x00FFFFFF;
        int glowRgb = mixRgbColor(trailRgb, 0xFFFFFF, 0.22f);
        int coreRgb = mixRgbColor(trailRgb, 0xFFFFFF, 0.58f);
        float gr = ((glowRgb >>> 16) & 0xFF) / 255.0f;
        float gg = ((glowRgb >>> 8) & 0xFF) / 255.0f;
        float gb = (glowRgb & 0xFF) / 255.0f;
        float cr = ((coreRgb >>> 16) & 0xFF) / 255.0f;
        float cg = ((coreRgb >>> 8) & 0xFF) / 255.0f;
        float cb = (coreRgb & 0xFF) / 255.0f;

        Matrix4f mat = ctx.getMatrices().peek().getPositionMatrix();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.setShader(ShaderProgramKeys.POSITION_COLOR);

        // フェザーエッジ（左右エッジ→透明）の2層リボンで完全アンチエイリアス描画
        float glowW = 3.0f + 3.4f * uiSpotlightStrength;
        float coreW = 1.25f + 1.35f * uiSpotlightStrength;
        float glowA = 0.26f * uiSpotlightStrength * userAlpha;
        float coreA = 0.88f * uiSpotlightStrength * userAlpha;

        drawTrailRibbonAA(mat, smooth, nowMs, lifeMs, glowW, glowA, gr, gg, gb);
        drawTrailRibbonAA(mat, smooth, nowMs, lifeMs, coreW, coreA, cr, cg, cb);

        TrailPoint head = smooth.get(count - 1);
        float headAge = 1.0f - Math.min(1.0f, (nowMs - head.createdMs) / (float) lifeMs);
        if (headAge > 0.02f) {
            drawTrailCapAA(mat, head.x, head.y, glowW * headAge, glowA * headAge * headAge, gr, gg, gb);
            drawTrailCapAA(mat, head.x, head.y, coreW * headAge, coreA * headAge * headAge, cr, cg, cb);
        }

        RenderSystem.enableCull();
        RenderSystem.disableBlend();
    }

    private static List<TrailPoint> buildSmoothTrail(List<TrailPoint> raw) {
        int n = raw.size();
        if (n < 3) return raw;
        List<TrailPoint> out = new ArrayList<>(n * 7);
        for (int i = 0; i < n - 1; i++) {
            TrailPoint p0 = raw.get(Math.max(0, i - 1));
            TrailPoint p1 = raw.get(i);
            TrailPoint p2 = raw.get(i + 1);
            TrailPoint p3 = raw.get(Math.min(n - 1, i + 2));
            float segLen = (float) Math.hypot(p2.x - p1.x, p2.y - p1.y);
            int steps = Math.max(4, Math.min(14, Math.round(segLen / 1.8f)));
            for (int s = 0; s < steps; s++) {
                float t = s / (float) steps;
                float t2 = t * t;
                float t3 = t2 * t;
                // オーバーシュートを抑えた Catmull-Rom 補間
                float x = 0.5f * ((2.0f * p1.x)
                        + (-p0.x + p2.x) * t
                        + (2.0f * p0.x - 5.0f * p1.x + 4.0f * p2.x - p3.x) * t2
                        + (-p0.x + 3.0f * p1.x - 3.0f * p2.x + p3.x) * t3);
                float y = 0.5f * ((2.0f * p1.y)
                        + (-p0.y + p2.y) * t
                        + (2.0f * p0.y - 5.0f * p1.y + 4.0f * p2.y - p3.y) * t2
                        + (-p0.y + 3.0f * p1.y - 3.0f * p2.y + p3.y) * t3);
                long ms = p1.createdMs + Math.round((p2.createdMs - p1.createdMs) * t);
                out.add(new TrailPoint(x, y, ms));
            }
        }
        out.add(raw.get(n - 1));
        return out;
    }

    private void drawTrailRibbonAA(Matrix4f mat, List<TrailPoint> pts, long nowMs, long lifeMs,
                                   float maxHalfWidth, float maxAlpha, float r, float g, float b) {
        int count = pts.size();
        if (count < 2) return;
        float[] cx = new float[count], cy = new float[count];
        float[] lx = new float[count], ly = new float[count];
        float[] rx = new float[count], ry = new float[count];
        float[] al = new float[count];

        for (int i = 0; i < count; i++) {
            TrailPoint prev = pts.get(Math.max(0, i - 1));
            TrailPoint next = pts.get(Math.min(count - 1, i + 1));
            float dx = next.x - prev.x;
            float dy = next.y - prev.y;
            float len = (float) Math.hypot(dx, dy);
            float nx = (len > 0.0001f) ? (-dy / len) : 0.0f;
            float ny = (len > 0.0001f) ? (dx / len) : 0.0f;

            TrailPoint p = pts.get(i);
            float age = 1.0f - Math.min(1.0f, (nowMs - p.createdMs) / (float) lifeMs);
            float pos = (float) i / (count - 1);
            float smoothPos = pos * pos * (3.0f - 2.0f * pos);
            float k = Math.max(0.0f, age * (0.05f + 0.95f * smoothPos));
            float w = maxHalfWidth * k;
            al[i] = maxAlpha * k * k;
            cx[i] = p.x;
            cy[i] = p.y;
            lx[i] = p.x - nx * w;
            ly[i] = p.y - ny * w;
            rx[i] = p.x + nx * w;
            ry[i] = p.y + ny * w;
        }

        // 中央線(alpha=al[i]) → 左/右エッジ(alpha=0.0f) の2帯フェザーで完全なサブピクセルAA
        BufferBuilder buf = Tessellator.getInstance().begin(VertexFormat.DrawMode.TRIANGLES, VertexFormats.POSITION_COLOR);
        for (int i = 0; i < count - 1; i++) {
            float a0 = al[i], a1 = al[i + 1];
            if (a0 <= 0.002f && a1 <= 0.002f) continue;

            // 左半分フェザー
            buf.vertex(mat, lx[i], ly[i], 0).color(r, g, b, 0.0f);
            buf.vertex(mat, cx[i], cy[i], 0).color(r, g, b, a0);
            buf.vertex(mat, cx[i + 1], cy[i + 1], 0).color(r, g, b, a1);

            buf.vertex(mat, lx[i], ly[i], 0).color(r, g, b, 0.0f);
            buf.vertex(mat, cx[i + 1], cy[i + 1], 0).color(r, g, b, a1);
            buf.vertex(mat, lx[i + 1], ly[i + 1], 0).color(r, g, b, 0.0f);

            // 右半分フェザー
            buf.vertex(mat, cx[i], cy[i], 0).color(r, g, b, a0);
            buf.vertex(mat, rx[i], ry[i], 0).color(r, g, b, 0.0f);
            buf.vertex(mat, rx[i + 1], ry[i + 1], 0).color(r, g, b, 0.0f);

            buf.vertex(mat, cx[i], cy[i], 0).color(r, g, b, a0);
            buf.vertex(mat, rx[i + 1], ry[i + 1], 0).color(r, g, b, 0.0f);
            buf.vertex(mat, cx[i + 1], cy[i + 1], 0).color(r, g, b, a1);
        }
        BuiltBuffer built = buf.endNullable();
        if (built != null) {
            BufferRenderer.drawWithGlobalProgram(built);
        }
    }

    private static void drawTrailCapAA(Matrix4f mat, float cx, float cy, float radius, float alpha, float r, float g, float b) {
        if (radius <= 0.1f || alpha <= 0.002f) return;
        final int segs = 16;
        BufferBuilder buf = Tessellator.getInstance().begin(VertexFormat.DrawMode.TRIANGLES, VertexFormats.POSITION_COLOR);
        for (int i = 0; i < segs; i++) {
            float a0 = (float) (Math.PI * 2.0 * i / segs);
            float a1 = (float) (Math.PI * 2.0 * (i + 1) / segs);
            buf.vertex(mat, cx, cy, 0).color(r, g, b, alpha);
            buf.vertex(mat, cx + (float) Math.cos(a0) * radius, cy + (float) Math.sin(a0) * radius, 0).color(r, g, b, 0.0f);
            buf.vertex(mat, cx + (float) Math.cos(a1) * radius, cy + (float) Math.sin(a1) * radius, 0).color(r, g, b, 0.0f);
        }
        BuiltBuffer built = buf.endNullable();
        if (built != null) {
            BufferRenderer.drawWithGlobalProgram(built);
        }
    }

    private void pushToast(String text, int accentCol) {
        if (!toastEnabled || text == null || text.isBlank()) return;
        long now = System.currentTimeMillis();
        this.activeToasts.add(new ToastEntry(text, accentCol, now, 2400L));
        while (this.activeToasts.size() > 3) this.activeToasts.remove(0);
    }

    private void renderToasts(DrawContext ctx) {
        if (this.activeToasts.isEmpty()) return;
        long now = System.currentTimeMillis();
        this.activeToasts.removeIf(t -> now - t.createdMs >= t.durationMs);
        if (this.activeToasts.isEmpty()) return;

        int th = 19;
        int curY = 4;
        for (int i = this.activeToasts.size() - 1; i >= 0; i--) {
            ToastEntry t = this.activeToasts.get(i);
            long elapsed = now - t.createdMs;
            long rem = t.durationMs - elapsed;
            float inT = Math.min(1f, elapsed / 160f);
            float outT = rem < 320L ? Math.max(0f, rem / 320f) : 1f;
            float easeIn = 1f - (1f - inT) * (1f - inT) * (1f - inT);
            float alpha = Math.min(easeIn, outT);
            if (alpha <= 0.02f) continue;

            int maxW = Math.max(90, Math.min(this.width / 2, this.width - 16));
            int tw = Math.min(maxW, textWidth(t.text) + 18);
            int slideOff = Math.round((1f - easeIn) * -12f);
            int tx = 6 + slideOff;
            int ty = curY;
            curY += (th + 4);

            drawGlassBox(ctx, tx, ty, tw, th, 6, scaleAlpha(0xDE141B26, alpha), scaleAlpha(t.accentCol, 0.85f * alpha));
            ctx.fill(tx + 4, ty + 4, tx + 6, ty + th - 4, scaleAlpha(t.accentCol, alpha));
            String trimmed = trimSmoothText(t.text, tw - 14, true);
            drawSmoothText(ctx, trimmed, tx + 10, ty + 5.5f, scaleAlpha(0xFFF5F8FC, alpha));
        }
    }

    private void drawGlassBox(DrawContext ctx, int x, int y, int w, int h, int r, int fill, int border) {
        drawGlassBoxWithOpacity(ctx, x, y, w, h, r, fill, border, uiGlassOpacity);
    }

    private void drawGlassBoxWithOpacity(DrawContext ctx, int x, int y, int w, int h, int r, int fill, int border, float opacityScale) {
        ensureUiTextures();
        int effR = Math.max(0, Math.min(Math.min(w, h) / 2, Math.round(r * uiCornerRadiusScale)));
        int effFill = (opacityScale == 1.0f) ? fill : scaleAlpha(fill, opacityScale);
        int effBorder = (uiBorderOpacity == 1.0f) ? border : scaleAlpha(border, uiBorderOpacity);
        // パネル・モーダル背後に柔らかい浮遊ドロップシャドウ（Apple Liquid Glassの奥行き感）
        if (uiGlassFeel > 0.05f && w >= 36 && h >= 22 && (effFill >>> 24) >= 40) {
            int pad = Math.min(8, Math.max(4, Math.round(6.0f * uiGlassFeel)));
            int shadowA = clampByte(Math.round(78.0f * uiGlassFeel));
            drawNineSlice(ctx, TEX_GLASS_SHADOW, x - pad, y - pad + 2, w + pad * 2, h + pad * 2, effR + pad, shadowA << 24);
        }
        drawNineSlice(ctx, TEX_GLASS_FILL, x, y, w, h, effR, effFill);
        // ガラス感に合わせて枠線のシャープさとLiquid Glass光沢を連動させる（0%でフラット、100%で高光沢ガラス）
        int borderWithFeel = (uiGlassFeel < 0.99f) ? scaleAlpha(effBorder, 0.35f + 0.65f * uiGlassFeel) : effBorder;
        if ((borderWithFeel >>> 24) > 0) drawNineSlice(ctx, TEX_GLASS_BORDER, x, y, w, h, effR, borderWithFeel);
        if (uiGlassFeel > 0.01f && w >= 6 && h >= 6 && (effFill >>> 24) > 0) {
            int liquidAlpha = clampByte(Math.round(255.0f * uiGlassFeel));
            drawNineSlice(ctx, TEX_GLASS_LIQUID, x, y, w, h, effR, (liquidAlpha << 24) | 0x00FFFFFF);
        }
    }

    private void drawIcon(DrawContext ctx, Identifier tex, int x, int y, int sz, int col) {
        ensureUiTextures();
        ctx.drawTexture(RenderLayer::getGuiTextured, tex, x, y, 0f, 0f, sz, sz, ICON_TEX_SIZE, ICON_TEX_SIZE, ICON_TEX_SIZE, ICON_TEX_SIZE, col);
    }

    private void drawStarIcon(DrawContext ctx, int x, int y, int sz, boolean filled, int col) {
        ensureUiTextures();
        ctx.drawTexture(RenderLayer::getGuiTextured, filled ? TEX_STAR_ON : TEX_STAR_OFF, x, y, 0f, 0f, sz, sz, STAR_TEX_SIZE, STAR_TEX_SIZE, STAR_TEX_SIZE, STAR_TEX_SIZE, col);
    }
    private void drawResetIcon(DrawContext ctx, int x, int y, int sz, int col) { drawIcon(ctx, TEX_RESET, x, y, sz, col); }
    private void drawSearchIcon(DrawContext ctx, int x, int y, int sz, int col) { drawIcon(ctx, TEX_SEARCH, x, y, sz, col); }
    private void drawClearIcon(DrawContext ctx, int x, int y, int sz, int col) { drawIcon(ctx, TEX_CLEAR, x, y, sz, col); }
    private void drawChevronIcon(DrawContext ctx, int x, int y, int sz, boolean up, int col) { drawIcon(ctx, up ? TEX_ARROW_UP : TEX_ARROW_DOWN, x, y, sz, col); }

    private void setZenMode(boolean on) {
        if (this.zenMode == on) return;
        this.zenMode = on;
        this.draggingZenBgmSeek = false;
        if (on) {
            this.zenEnteredAtMs = System.currentTimeMillis();
            clearTextFieldFocus();
            if (this.searchField != null) this.searchField.visible = false;
            if (this.valueEditField != null) this.valueEditField.visible = false;
        } else {
            if (this.searchField != null) this.searchField.visible = true;
            syncValueEditField();
        }
    }

    private static void ensureZenClockTexture() {
        if (zenClockTex != null) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc == null) return;
        BufferedImage buf = new BufferedImage(ZEN_CELL_W * ZEN_GLYPH_COUNT, ZEN_CELL_H, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = buf.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        Font font = new Font(Font.SANS_SERIF, Font.PLAIN, 68);
        g.setFont(font);
        g.setColor(Color.WHITE);
        java.awt.FontMetrics fm = g.getFontMetrics();
        int baseline = (ZEN_CELL_H + fm.getAscent() - fm.getDescent()) / 2;
        String glyphs = "0123456789:";
        for (int i = 0; i < ZEN_GLYPH_COUNT; i++) {
            String ch = glyphs.substring(i, i + 1);
            int w = fm.stringWidth(ch);
            ZEN_GLYPH_ADV[i] = w;
            int gx = i * ZEN_CELL_W + (ZEN_CELL_W - w) / 2;
            g.drawString(ch, gx, baseline);
        }
        g.dispose();

        NativeImage img = new NativeImage(buf.getWidth(), buf.getHeight(), true);
        for (int y = 0; y < buf.getHeight(); y++) {
            for (int x = 0; x < buf.getWidth(); x++) {
                img.setColorArgb(x, y, buf.getRGB(x, y));
            }
        }
        zenClockTex = registerSmoothTex(mc, TEX_ZEN_CLOCK, img);
    }

    private static int zenGlyphIndex(char c) {
        if (c >= '0' && c <= '9') return c - '0';
        if (c == ':') return 10;
        return -1;
    }

    private static float measureZenClockWidth(String s, float scale) {
        float w = 0f;
        for (int i = 0; i < s.length(); i++) {
            int idx = zenGlyphIndex(s.charAt(i));
            if (idx >= 0) w += (ZEN_GLYPH_ADV[idx] + (s.charAt(i) == ':' ? 2f : 1.5f)) * scale;
        }
        return w;
    }

    private static void drawZenClockString(DrawContext ctx, String s, float x, float y, float scale, int color) {
        if (zenClockTex == null) return;
        float curX = x;
        int texW = ZEN_CELL_W * ZEN_GLYPH_COUNT;
        for (int i = 0; i < s.length(); i++) {
            int idx = zenGlyphIndex(s.charAt(i));
            if (idx < 0) continue;
            float adv = ZEN_GLYPH_ADV[idx];
            float padOffset = (ZEN_CELL_W - adv) * 0.5f * scale;
            ctx.getMatrices().push();
            ctx.getMatrices().translate(curX - padOffset, y, 0f);
            ctx.getMatrices().scale(scale, scale, 1f);
            ctx.drawTexture(RenderLayer::getGuiTextured, TEX_ZEN_CLOCK, 0, 0, idx * (float) ZEN_CELL_W, 0f,
                    ZEN_CELL_W, ZEN_CELL_H, texW, ZEN_CELL_H, color);
            ctx.getMatrices().pop();
            curX += (adv + (s.charAt(i) == ':' ? 2f : 1.5f)) * scale;
        }
    }

    private void renderZenOverlay(DrawContext ctx, int mx, int my) {
        ensureZenClockTexture();
        float a = Math.max(0.05f, this.zenFade);
        LocalDateTime now = LocalDateTime.now();
        String timeStr = now.format(ZEN_TIME_FMT);
        String secStr = ":" + now.format(ZEN_SEC_FMT);
        String dateStr = !isEn() ? now.format(ZEN_DATE_JA_FMT) : now.format(ZEN_DATE_EN_FMT);
        String exitLbl = trUi("戻す (Z)", "Exit (Z)");
        String bgLbl = usePhotoBackground ? trUi("背景: 写真", "BG: Photo") : trUi("背景: ワールド", "BG: World");

        if (SmoothFont.ensureReady()) {
            SmoothFont.ensureChars(dateStr + exitLbl + bgLbl, false);
            SmoothFont.uploadAllDirty();
        }

        float cx = this.width * 0.5f;
        int clockY = Math.max(24, (int) (this.height * 0.30f));
        float timeScale = 0.44f;
        float secScale = 0.19f;
        float timeW = measureZenClockWidth(timeStr, timeScale);
        float secW = measureZenClockWidth(secStr, secScale);
        float totalTimeW = timeW + secW + 3f;
        float timeStartX = cx - totalTimeW * 0.5f;
        float secY = clockY + ZEN_CELL_H * (timeScale - secScale) * 0.72f;

        drawZenClockString(ctx, timeStr, timeStartX + 1.0f, clockY + 1.0f, timeScale, scaleAlpha(0x78080C14, a));
        drawZenClockString(ctx, timeStr, timeStartX, clockY, timeScale, scaleAlpha(0xFFFFFFFF, a));

        drawZenClockString(ctx, secStr, timeStartX + timeW + 3.8f, secY + 0.8f, secScale, scaleAlpha(0x78080C14, a));
        drawZenClockString(ctx, secStr, timeStartX + timeW + 3.0f, secY, secScale, scaleAlpha(0xFFDCE6F4, a * 0.88f));

        float dateY = clockY + ZEN_CELL_H * timeScale + 2f;
        drawSmoothCenteredText(ctx, dateStr, cx + 0.6f, dateY + 0.6f, scaleAlpha(0x78080C14, a));
        drawSmoothCenteredText(ctx, dateStr, cx, dateY, scaleAlpha(0xFFEAF2FC, a * 0.92f));

        if (bgmEnabled) {
            int pw = Math.min(236, Math.max(150, this.width - 36));
            int ph = 22;
            int px = (this.width - pw) / 2;
            int py = (int) dateY + 18;
            this.zenBgmPillY = py;
            this.zenBgmPillH = ph;
            this.zenBgmBarX = px + 8;
            this.zenBgmBarW = Math.max(24, pw - 16);
            this.zenBgmBarY = py + ph - 4;

            boolean barHov = isInside(mx, my, this.zenBgmBarX - 2, this.zenBgmBarY - 3, this.zenBgmBarW + 4, 6);
            boolean barActive = this.draggingZenBgmSeek || barHov;
            boolean hov = barActive || isInside(mx, my, px, py, pw, ph);
            int bgCol = scaleAlpha(hov ? uiHoverBg(ColorSlot.MINI_BGM_BG) : uiCol(ColorSlot.MINI_BGM_BG), a * 0.92f);
            int bdCol = scaleAlpha(hov ? adjustArgb(uiCol(ColorSlot.MINI_BGM_BORDER), 45, 20, 20, 20) : uiCol(ColorSlot.MINI_BGM_BORDER), a * 0.90f);
            drawGlassBox(ctx, px, py, pw, ph, 7, bgCol, bdCol);
            recordMaskRect(px, py, pw, ph, 7);

            this.zenBgmNextX = px + pw - 17;
            this.zenBgmPlayX = this.zenBgmNextX - 15;
            this.zenBgmPrevX = this.zenBgmPlayX - 14;
            int iconY = py + 5;
            boolean pHov = !barActive && isInside(mx, my, this.zenBgmPrevX - 2, py, 13, ph - 5);
            boolean tHov = !barActive && isInside(mx, my, this.zenBgmPlayX - 2, py, 14, ph - 5);
            boolean nHov = !barActive && isInside(mx, my, this.zenBgmNextX - 2, py, 13, ph - 5);
            int iconCol = scaleAlpha(uiCol(ColorSlot.MINI_BGM_ICON), a);
            drawIcon(ctx, TEX_TRI_LEFT, this.zenBgmPrevX, iconY, 8, pHov ? scaleAlpha(0xFFFFFFFF, a) : iconCol);
            boolean isPausedNow = BgmEngine.isPaused();
            drawSmoothCenteredText(ctx, isPausedNow ? "▶" : "⏸", this.zenBgmPlayX + 5f, py + 4.5f,
                    tHov ? scaleAlpha(0xFFFFFFFF, a) : (isPausedNow ? scaleAlpha(uiCol(ColorSlot.MINI_BGM_BAR), a) : iconCol));
            drawIcon(ctx, TEX_TRI_RIGHT, this.zenBgmNextX, iconY, 8, nHov ? scaleAlpha(0xFFFFFFFF, a) : iconCol);

            String title = "♪ " + BgmEngine.getBgmDisplayName(selectedBgmKey);
            int maxTitleW = Math.max(24, this.zenBgmPrevX - (px + 8) - 6);
            String trimmed = trimSmoothText(title, maxTitleW, true);
            drawSmoothText(ctx, trimmed, px + 8, py + 4.5f, scaleAlpha(uiCol(ColorSlot.MINI_BGM_TEXT), a));

            int barTop = barActive ? this.zenBgmBarY - 1 : this.zenBgmBarY;
            int barBot = this.zenBgmBarY + 1;
            ctx.fill(this.zenBgmBarX, barTop, this.zenBgmBarX + this.zenBgmBarW, barBot, scaleAlpha(barActive ? 0x55FFFFFF : 0x30FFFFFF, a));
            int fillW = Math.min(this.zenBgmBarW, (int) Math.round(this.zenBgmBarW * BgmEngine.getProgressRatio()));
            if (fillW > 0) ctx.fill(this.zenBgmBarX, barTop, this.zenBgmBarX + fillW, barBot, scaleAlpha(uiCol(ColorSlot.MINI_BGM_BAR), a));
            if (barActive) {
                ctx.drawTexture(RenderLayer::getGuiTextured, TEX_SLIDER_KNOB, this.zenBgmBarX + fillW - 3, this.zenBgmBarY - 2, 0f, 0f,
                        5, 5, 5, 5, scaleAlpha(0xFFFFFFFF, a));
            }
        }

        // Top-right subtle background-toggle + exit buttons
        int ew = Math.max(46, textWidth(exitLbl) + 14), eh = 16, ex = this.width - ew - 10, ey = 6;
        this.zenExitBtnX = ex; this.zenExitBtnY = ey; this.zenExitBtnW = ew; this.zenExitBtnH = eh;
        boolean eHov = isInside(mx, my, ex, ey, ew, eh);
        float exitAlpha = a * (eHov ? 0.96f : 0.45f);
        drawGlassBox(ctx, ex, ey, ew, eh, 6, scaleAlpha(uiCol(ColorSlot.BOTTOM_BTN_BG), exitAlpha),
                scaleAlpha(eHov ? uiBorderHover() : uiCol(ColorSlot.BORDER), exitAlpha));
        recordMaskRect(ex, ey, ew, eh, 6);
        drawSmoothCenteredText(ctx, exitLbl, ex + ew * 0.5f, ey + (eh - 8) * 0.5f, scaleAlpha(uiCol(ColorSlot.BOTTOM_BTN_TEXT), exitAlpha));

        int bw = Math.max(54, textWidth(bgLbl) + 14), bx = ex - bw - 5;
        this.zenBgBtnX = bx; this.zenBgBtnY = ey; this.zenBgBtnW = bw; this.zenBgBtnH = eh;
        boolean bHov = isInside(mx, my, bx, ey, bw, eh);
        float bgBtnAlpha = a * (bHov ? 0.96f : 0.45f);
        drawGlassBox(ctx, bx, ey, bw, eh, 6, scaleAlpha(uiCol(ColorSlot.BOTTOM_BTN_BG), bgBtnAlpha),
                scaleAlpha(bHov ? uiBorderHover() : uiCol(ColorSlot.BORDER), bgBtnAlpha));
        recordMaskRect(bx, ey, bw, eh, 6);
        drawSmoothCenteredText(ctx, bgLbl, bx + bw * 0.5f, ey + (eh - 8) * 0.5f, scaleAlpha(uiCol(ColorSlot.BOTTOM_BTN_TEXT), bgBtnAlpha));

        long elapsed = System.currentTimeMillis() - this.zenEnteredAtMs;
        if (elapsed < 2600L) {
            float hintA = a * Math.max(0f, Math.min(1f, (2600L - elapsed) / 900f)) * 0.72f;
            if (hintA > 0.03f) {
                String hint = trUi("Z / 右クリック / ESC で通常画面に戻る", "Press Z, Right-Click, or ESC to return");
                drawSmoothCenteredText(ctx, hint, cx, this.height - 16f, scaleAlpha(0xFFE4ECF8, hintA));
            }
        }
    }

    private void renderTabsAndIcons(DrawContext ctx, int mx, int my) {
        tabRects.clear();
        int barY = 3, barH = 19, startX = 4, availW = Math.max(80, getSearchInputX() - 6 - startX);
        float utilScale = 0.90f, modScale = 0.98f;
        int count = tabs.size();
        if (count > 0) {
            for (String t : tabs) if (!TAB_FAVORITES.equals(t)) SmoothFont.ensureChars(getTabDisplayLabel(t), false);
            SmoothFont.uploadAllDirty();
            int[] ideal = new int[count]; int total = 0;
            for (int i = 0; i < count; i++) {
                String n = tabs.get(i);
                String lbl = getTabDisplayLabel(n);
                if (TAB_FAVORITES.equals(n)) ideal[i] = 22;
                else if (TAB_ALL_ID.equals(n) || TAB_MODIFIED_ID.equals(n)) ideal[i] = Math.max(24, (int) Math.ceil(textWidth(lbl) * utilScale) + 10);
                else ideal[i] = Math.max(28, (int) Math.ceil(textWidth(lbl) * modScale) + 14);
                total += ideal[i];
            }
            int barW = Math.min(availW, total + 4);
            drawGlassBox(ctx, startX, barY, barW, barH, 8, uiCol(ColorSlot.TAB_BAR_BG), scaleAlpha(uiCol(ColorSlot.BORDER), 0.65f));
            recordMaskRect(startX, barY, barW, barH, 8);

            int inX = startX + 2, inW = Math.max(20, barW - 4), curX = inX, selIdx = -1, hovIdx = -1;
            boolean fits = total <= inW;
            for (int i = 0; i < count; i++) {
                String n = tabs.get(i);
                int w = (i == count - 1) ? (inX + inW - curX) : (fits ? ideal[i] : Math.max(16, (int) Math.round((double) inW * ideal[i] / Math.max(1, total))));
                tabRects.add(new TabRect(n, curX, w));
                if (n.equals(selectedTab)) selIdx = i;
                if (mx >= curX && mx < curX + w && my >= barY && my <= barY + barH) hovIdx = i;
                curX += w;
            }
            float centerY = barY + barH * 0.5f;
            for (int i = 0; i < tabRects.size(); i++) {
                TabRect tr = tabRects.get(i);
                String lbl = getTabDisplayLabel(tr.name);
                boolean isPlayerTab = TAB_PLAYER_ID.equals(tr.name);
                boolean sel = isPlayerTab ? this.playerModalOpen : (i == selIdx), hov = i == hovIdx, fav = TAB_FAVORITES.equals(tr.name);
                float baseScale = (TAB_ALL_ID.equals(tr.name) || TAB_MODIFIED_ID.equals(tr.name)) ? utilScale : modScale;
                if (i > 0 && !sel && !hov && i - 1 != selIdx && i - 1 != hovIdx) {
                    ctx.fill(tr.x, barY + 4, tr.x + 1, barY + barH - 4, TAB_MODIFIED_ID.equals(tabRects.get(i - 1).name) ? 0x48FFFFFF : 0x28FFFFFF);
                }
                if (sel) {
                    drawGlassBox(ctx, tr.x, barY + 1, tr.w, barH - 2, 7, uiCol(ColorSlot.TAB_ACTIVE_BG), uiCol(ColorSlot.TAB_ACTIVE_BORDER));
                    int lw = fav ? 9 : Math.max(10, Math.min(tr.w - 8, (int) (textWidth(lbl) * baseScale)));
                    int lx = tr.x + (tr.w - lw) / 2;
                    ctx.fill(lx, barY + barH - 2, lx + lw, barY + barH - 1, uiCol(ColorSlot.TAB_ACTIVE_BORDER));
                } else if (hov) drawNineSlice(ctx, TEX_GLASS_FILL, tr.x, barY + 1, tr.w, barH - 2, 7, 0x36FFFFFF);

                if (fav) {
                    int ss = Math.min(STAR_TAB_SIZE, Math.max(9, tr.w - 6));
                    int tabStarCol = sel ? uiCol(ColorSlot.TAB_TEXT_ACTIVE)
                            : (hov ? adjustArgb(uiCol(ColorSlot.TAB_TEXT), 32, 34, 34, 34) : uiCol(ColorSlot.TAB_TEXT));
                    drawStarIcon(ctx, tr.x + (tr.w - ss) / 2, barY + (barH - ss) / 2, ss, sel, tabStarCol);
                } else {
                    int rawW = textWidth(lbl), maxW = Math.max(12, tr.w - 6);
                    float sc = (rawW * baseScale > maxW) ? (float) maxW / Math.max(1, rawW) : baseScale;
                    ctx.getMatrices().push();
                    ctx.getMatrices().translate(tr.x + tr.w * 0.5f, centerY, 0f);
                    ctx.getMatrices().scale(sc, sc, 1f);
                    drawSmoothCenteredText(ctx, lbl, 0f, -4f,
                            sel ? uiCol(ColorSlot.TAB_TEXT_ACTIVE) : (hov ? adjustArgb(uiCol(ColorSlot.TAB_TEXT), 0, 26, 26, 26) : uiCol(ColorSlot.TAB_TEXT)), false, false);
                    ctx.getMatrices().pop();
                }
            }
        }
        String q = searchField != null ? searchField.getText() : "";
        if (!q.isEmpty()) {
            int cx = getSearchClearX();
            boolean ch = mx >= cx - 2 && mx < getSearchIconX() - 1 && my >= 0 && my <= TOP_BAR_HEIGHT;
            drawClearIcon(ctx, cx - 1, barY + (barH - CLEAR_ICON_SIZE) / 2, CLEAR_ICON_SIZE, ch ? FIX_TXT_MAIN : FIX_TXT_SUB);
        }
        boolean lh = mx >= getSearchIconX() - 2 && mx <= this.width - 2 && my >= 0 && my <= TOP_BAR_HEIGHT;
        int lc = ((searchField != null && searchField.isFocused()) || !q.isEmpty()) ? FIX_SKY : (lh ? FIX_TXT_MAIN : FIX_TXT_SUB);
        drawSearchIcon(ctx, getSearchIconX() + 2, barY + (barH - SEARCH_ICON_SIZE) / 2, SEARCH_ICON_SIZE, lc);
        int smx = q.isEmpty() ? getSearchIconX() - 2 : getSearchInputX() - 2;
        recordMaskRect(smx, 4, this.width - 4 - smx, 16, 5);
    }

    private void drawToggleSwitch(DrawContext ctx, String key, int rightX, int cy, boolean isOn) {
        ensureUiTextures();
        float t = stepKnob(key, isOn ? 1f : 0f);
        int x = rightX - TOGGLE_DRAW_W, y = cy - TOGGLE_DRAW_H / 2;
        ctx.drawTexture(RenderLayer::getGuiTextured, TEX_TRACK_PILL, x, y, 0f, 0f,
                TOGGLE_DRAW_W, TOGGLE_DRAW_H, TOGGLE_TEX_W, TOGGLE_TEX_H, TOGGLE_TEX_W, TOGGLE_TEX_H,
                isOn ? FIX_TOGGLE_ON : FIX_TOGGLE_OFF);
        ctx.drawTexture(RenderLayer::getGuiTextured, TEX_KNOB, Math.round(x + (TOGGLE_DRAW_W - TOGGLE_DRAW_H) * t), y, 0f, 0f,
                TOGGLE_DRAW_H, TOGGLE_DRAW_H, KNOB_TEX_SIZE, KNOB_TEX_SIZE, KNOB_TEX_SIZE, KNOB_TEX_SIZE, FIX_TOGGLE_KNOB);
    }

    private void renderRuleList(DrawContext ctx, int mx, int my) {
        int listBottom = getRuleListBottom(), listW = (int) (this.width * 0.62), cardR = listW - 10;
        if (SmoothFont.ensureReady()) {
            for (int i = 0; i < filteredRules.size(); i++) {
                int y = CONTENT_TOP + i * ROW_HEIGHT - scrollOffset;
                if (y + ROW_HEIGHT < CONTENT_TOP || y > listBottom) continue;
                CarpetRule<?> r = filteredRules.get(i);
                SmoothFont.ensureChars(extractJapaneseNameOnly(r.name()), false);
                SmoothFont.ensureChars(r.name(), false);
                SmoothFont.ensureChars(formatRuleValueStr(pendingChanges.getOrDefault(r.name(), RuleHelper.toRuleString(r.value()))), false);
            }
            SmoothFont.uploadAllDirty();
        }
        ctx.enableScissor(0, CONTENT_TOP, listW, listBottom);
        if (filteredRules.isEmpty()) {
            String msg = TAB_FAVORITES.equals(selectedTab)
                    ? trUi("お気に入り登録されたルールはありません（左端の星で追加）", "No favorite rules yet (click the star on the left)")
                    : (TAB_MODIFIED_ID.equals(selectedTab)
                            ? trUi("変更されたルールはありません", "No modified rules")
                            : trUi("該当するルールが見つかりません", "No matching rules found"));
            drawSmoothCenteredText(ctx, msg, cardR * 0.5f, CONTENT_TOP + 30, uiCol(ColorSlot.EMPTY_TEXT));
            int mw = textWidth(msg) + 8;
            recordMaskRect(cardR / 2 - mw / 2, CONTENT_TOP + 28, mw, 14, 4);
        }
        for (int i = 0; i < filteredRules.size(); i++) {
            int y = CONTENT_TOP + i * ROW_HEIGHT - scrollOffset;
            if (y + ROW_HEIGHT < CONTENT_TOP || y > listBottom) continue;
            CarpetRule<?> rule = filteredRules.get(i);
            boolean sel = rule == selectedRule, mod = pendingChanges.containsKey(rule.name());
            int boxH = ROW_HEIGHT - 2;
            boolean hov = mx >= 4 && mx <= cardR && my >= y && my < y + boxH;
            drawGlassBox(ctx, 4, y, cardR - 4, boxH, 8,
                    sel ? uiCol(ColorSlot.CARD_ACTIVE_BG) : (hov ? uiHoverBg(ColorSlot.CARD_BG) : uiCol(ColorSlot.CARD_BG)),
                    sel ? uiCol(ColorSlot.CARD_ACTIVE_BORDER) : (mod ? FIX_MODIFIED_BORDER : (hov ? uiBorderHover() : uiCol(ColorSlot.BORDER))));
            int cTop = Math.max(CONTENT_TOP, y), cBot = Math.min(listBottom, y + boxH);
            if (cBot > cTop) recordMaskRect(4, cTop, cardR - 4, cBot - cTop, 8);

            boolean fav = isRuleFavorite(rule.name());
            int starBase = uiCol(ColorSlot.DETAIL_DESC);
            int starCol = fav ? FIX_STAR_ON
                    : ((hov && mx <= 20) ? adjustArgb(starBase, 40, 42, 42, 42) : starBase);
            drawStarIcon(ctx, 8, y + (boxH - STAR_LIST_SIZE) / 2, STAR_LIST_SIZE, fav, starCol);

            int sepX = cardR - 19;
            String curV = getEffectiveRuleValue(rule);
            boolean isOn = "true".equalsIgnoreCase(curV.trim()), isOff = "false".equalsIgnoreCase(curV.trim());
            int rW; String fVal = null; int vX = 0;
            if (isOn || isOff) rW = TOGGLE_DRAW_W;
            else { fVal = formatRuleValueStr(curV); rW = textWidth(fVal); vX = sepX - rW - 6; }

            int availW = Math.max(10, sepX - rW - 34);
            if (isEn()) {
                drawSmoothText(ctx, getTrimmedRuleStr(rule.name(), availW, false), 22, y + 9.5f, uiCol(ColorSlot.RULE_JP));
            } else {
                drawSmoothText(ctx, getTrimmedRuleStr(extractJapaneseNameOnly(rule.name()), availW, true), 22, y + 5f, uiCol(ColorSlot.RULE_JP));
                drawSmoothText(ctx, getTrimmedRuleStr(rule.name(), availW, false), 22, y + 14f, uiCol(ColorSlot.RULE_EN));
            }
            if (isOn || isOff) drawToggleSwitch(ctx, rule.name(), sepX - 6, y + boxH / 2, isOn);
            else if (fVal != null) drawSmoothText(ctx, fVal, vX, y + (boxH - 8) * 0.5f, uiCol(ColorSlot.RULE_JP));

            ctx.fill(sepX, y + 5, sepX + 1, y + boxH - 5, 0x38FFFFFF);
            boolean isDef = curV.equals(RuleHelper.toRuleString(rule.defaultValue()));
            int resetCol = (hov && mx >= sepX) ? adjustArgb(uiCol(ColorSlot.RESET_ICON), 40, 42, 42, 42)
                    : (isDef ? uiColDim(ColorSlot.RESET_ICON) : uiCol(ColorSlot.RESET_ICON));
            drawResetIcon(ctx, sepX + 5, y + (boxH - RESET_DRAW_SIZE) / 2, RESET_DRAW_SIZE, resetCol);
        }
        ctx.disableScissor();

        int contentH = filteredRules.size() * ROW_HEIGHT, viewH = listBottom - CONTENT_TOP;
        if (contentH > viewH && viewH > 20) {
            int barX = listW - 6, tTop = CONTENT_TOP + 2, tH = viewH - 4;
            int thumbH = Math.max(18, (int) Math.round((double) tH * viewH / contentH));
            int thumbY = tTop + (int) Math.round((double) scrollOffset / Math.max(1, contentH - viewH) * (tH - thumbH));
            boolean bh = draggingScrollbar || (mx >= barX - 3 && mx <= listW && my >= tTop && my <= tTop + tH);
            drawNineSlice(ctx, TEX_GLASS_FILL, barX, tTop, 4, tH, 2, 0x30FFFFFF);
            drawNineSlice(ctx, TEX_GLASS_FILL, barX, thumbY, 4, thumbH, 2, draggingScrollbar ? 0xEEFFFFFF : (bh ? 0xCCF0F6FF : 0x99DCE4F0));
            recordMaskRect(barX, tTop, 4, tH, 2);
        }
    }

    private String formatRuleValueStr(String v) {
        if ("true".equalsIgnoreCase(v)) return trUi("オン", "ON");
        if ("false".equalsIgnoreCase(v)) return trUi("オフ", "OFF");
        return v.length() > 12 ? v.substring(0, 11) + "…" : v;
    }

    private void renderMiniBgmPlayer(DrawContext ctx, int mx, int my) {
        int px = 4, listW = (int) (this.width * 0.62), pw = Math.max(110, listW - 14), ph = 15, py = this.height - 20;
        int barX = px + 5, barW = Math.max(20, pw - 10), barY = py + ph - 2;
        boolean barHov = !this.bgmTrackPickerOpen && isInside(mx, my, barX - 2, py + ph - 4, barW + 4, 5);
        boolean barActive = this.draggingMiniBgmSeek || barHov;
        boolean hov = barActive || isInside(mx, my, px, py, pw, ph);
        int bgCol = hov ? uiHoverBg(ColorSlot.MINI_BGM_BG) : uiCol(ColorSlot.MINI_BGM_BG);
        int bdCol = hov ? adjustArgb(uiCol(ColorSlot.MINI_BGM_BORDER), 45, 20, 20, 20) : uiCol(ColorSlot.MINI_BGM_BORDER);
        drawGlassBox(ctx, px, py, pw, ph, 5, bgCol, bdCol);
        recordMaskRect(px, py, pw, ph, 5);

        int barTop = barActive ? barY - 1 : barY;
        int barBottom = barY + 1;
        ctx.fill(barX, barTop, barX + barW, barBottom, barActive ? 0x55FFFFFF : 0x30FFFFFF);
        int fillW = Math.min(barW, (int) Math.round(barW * BgmEngine.getProgressRatio()));
        if (fillW > 0) ctx.fill(barX, barTop, barX + fillW, barBottom, uiCol(ColorSlot.MINI_BGM_BAR));
        if (barActive) {
            int kx = barX + fillW - 3, ky = barY - 2;
            ctx.drawTexture(RenderLayer::getGuiTextured, TEX_SLIDER_KNOB, kx, ky, 0f, 0f,
                    5, 5, 5, 5, 0xFFFFFFFF);
        }

        int listX = px + pw - 15;
        int nextX = listX - 14;
        int playX = nextX - 15;
        int prevX = playX - 14;
        int iconY = py + 3;

        boolean pHov = !barActive && isInside(mx, my, prevX - 2, py, 13, ph - 4);
        boolean tHov = !barActive && isInside(mx, my, playX - 2, py, 14, ph - 4);
        boolean nHov = !barActive && isInside(mx, my, nextX - 2, py, 13, ph - 4);
        boolean lHov = !barActive && isInside(mx, my, listX - 2, py, 14, ph - 4);
        int iconCol = uiCol(ColorSlot.MINI_BGM_ICON);
        drawIcon(ctx, TEX_TRI_LEFT, prevX, iconY, 8, pHov ? 0xFFFFFFFF : iconCol);
        boolean isPausedNow = BgmEngine.isPaused();
        drawSmoothCenteredText(ctx, isPausedNow ? "▶" : "⏸", playX + 5f, py + 2.5f,
                tHov ? 0xFFFFFFFF : (isPausedNow ? uiCol(ColorSlot.MINI_BGM_BAR) : iconCol));
        drawIcon(ctx, TEX_TRI_RIGHT, nextX, iconY, 8, nHov ? 0xFFFFFFFF : iconCol);
        drawSmoothCenteredText(ctx, "♫", listX + 5f, py + 2.5f,
                (lHov || this.bgmTrackPickerOpen) ? 0xFFFFFFFF : iconCol);

        String title = "♪ " + BgmEngine.getBgmDisplayName(selectedBgmKey);
        int maxTitleW = Math.max(24, prevX - (px + 6) - 4);
        String trimmed = trimSmoothText(title, maxTitleW, true);
        int txtCol = uiCol(ColorSlot.MINI_BGM_TEXT);
        drawSmoothText(ctx, trimmed, px + 6, py + 2.5f, hov ? adjustArgb(txtCol, 24, 24, 24, 24) : txtCol);
    }

    private int[] getBgmTrackPickerBounds() {
        int listW = (int) (this.width * 0.62);
        int w = Math.min(240, Math.max(150, listW - 14));
        int itemH = 16;
        int count = Math.max(1, AVAILABLE_BGMS.size());
        int h = Math.min(Math.max(60, this.height - 56), Math.max(46, count * itemH + 24));
        int x = 4;
        int y = Math.max(TOP_BAR_HEIGHT + 4, (this.height - 22) - h);
        return new int[] { x, y, w, h };
    }

    private int getBgmTrackPickerMaxScroll() {
        int[] b = getBgmTrackPickerBounds();
        int viewH = Math.max(16, b[3] - 22);
        int totalH = AVAILABLE_BGMS.size() * 16;
        return Math.max(0, totalH - viewH);
    }

    private void renderBgmTrackPickerPopup(DrawContext ctx, int mx, int my) {
        int[] b = getBgmTrackPickerBounds();
        int x = b[0], y = b[1], w = b[2], h = b[3];
        ctx.fill(0, 0, this.width, this.height, 0x18060A12);
        drawGlassBox(ctx, x, y, w, h, 7, 0xDF182130, uiCol(ColorSlot.MINI_BGM_BORDER));

        String header = trUi("♫ 曲を選択 (", "♫ Select Track (") + AVAILABLE_BGMS.size() + ")";
        drawSmoothText(ctx, header, x + 8, y + 5.5f, uiCol(ColorSlot.MINI_BGM_TEXT));

        int closeSz = 10, closeX = x + w - 14, closeY = y + 4;
        boolean cHov = isInside(mx, my, closeX, closeY, closeSz, closeSz);
        drawGlassBox(ctx, closeX, closeY, closeSz, closeSz, 4,
                cHov ? 0x99FFFFFF : 0x48DCE8F8, cHov ? 0xEEFFFFFF : 0x80FFFFFF);
        drawClearIcon(ctx, closeX + 2, closeY + 2, 6, 0xFFF5F8FC);

        int lx = x + 5, ly = y + 18, lw = w - 10, lh = h - 22;
        int maxS = getBgmTrackPickerMaxScroll();
        if (this.bgmTrackPickerScroll > maxS) this.bgmTrackPickerScroll = maxS;

        ctx.enableScissor(lx, ly, lx + lw, ly + lh);
        if (AVAILABLE_BGMS.isEmpty()) {
            drawSmoothCenteredText(ctx, trUi("曲ファイルがありません", "No tracks in folder"),
                    lx + lw * 0.5f, ly + lh * 0.5f - 4, 0xFFAAB6C6);
        } else {
            int rowW = maxS > 0 ? lw - 7 : lw;
            for (int i = 0; i < AVAILABLE_BGMS.size(); i++) {
                int iy = ly + i * 16 - this.bgmTrackPickerScroll;
                if (iy + 16 < ly || iy > ly + lh) continue;
                String key = AVAILABLE_BGMS.get(i);
                boolean cur = key.equals(selectedBgmKey);
                boolean hov = isInside(mx, my, lx, iy, rowW, 15) && my >= ly && my <= ly + lh;
                if (cur) {
                    drawGlassBox(ctx, lx, iy, rowW, 15, 4, 0xA62B4568, uiCol(ColorSlot.MINI_BGM_BAR));
                } else if (hov) {
                    drawNineSlice(ctx, TEX_GLASS_FILL, lx, iy, rowW, 15, 4, 0x42FFFFFF);
                }
                String label = (cur ? "▶ " : "  ") + BgmEngine.getBgmDisplayName(key);
                String trimmed = trimSmoothText(label, Math.max(20, rowW - 10), true);
                drawSmoothText(ctx, trimmed, lx + 5, iy + 3.5f,
                        cur ? 0xFFFFFFFF : (hov ? 0xFFF5F8FC : uiCol(ColorSlot.MINI_BGM_TEXT)));
            }
        }
        ctx.disableScissor();

        if (maxS > 0) {
            int sbX = lx + lw - 4, sbH = lh - 2;
            int totalH = AVAILABLE_BGMS.size() * 16;
            int thumbH = Math.max(12, (int) Math.round((double) sbH * lh / totalH));
            int thumbY = ly + 1 + (int) Math.round((double) this.bgmTrackPickerScroll / maxS * Math.max(1, sbH - thumbH));
            drawNineSlice(ctx, TEX_GLASS_FILL, sbX, ly + 1, 3, sbH, 1, 0x28FFFFFF);
            drawNineSlice(ctx, TEX_GLASS_FILL, sbX, thumbY, 3, thumbH, 1, 0xAAE0ECFA);
        }
    }

    private boolean handleBgmTrackPickerClick(double mx, double my, int btn) {
        int[] b = getBgmTrackPickerBounds();
        int x = b[0], y = b[1], w = b[2], h = b[3];
        if (btn == 1) {
            this.bgmTrackPickerOpen = false;
            playSfx(UiSfx.BACK);
            return true;
        }
        int px = 4, listW = (int) (this.width * 0.62), pw = Math.max(110, listW - 14), ph = 15, py = this.height - 20;
        int listX = px + pw - 15;
        if (isInside(mx, my, listX - 2, py, 14, ph)) {
            this.bgmTrackPickerOpen = false;
            playSfx(UiSfx.BACK);
            return true;
        }
        if (!isInside(mx, my, x, y, w, h)) {
            this.bgmTrackPickerOpen = false;
            playSfx(UiSfx.BACK);
            return true;
        }
        int closeX = x + w - 14, closeY = y + 4;
        if (isInside(mx, my, closeX, closeY, 10, 10)) {
            this.bgmTrackPickerOpen = false;
            playSfx(UiSfx.BACK);
            return true;
        }
        int lx = x + 5, ly = y + 18, lw = w - 10, lh = h - 22;
        if (isInside(mx, my, lx, ly, lw, lh)) {
            int row = (int) ((my - ly + this.bgmTrackPickerScroll) / 16);
            if (row >= 0 && row < AVAILABLE_BGMS.size()) {
                selectedBgmKey = AVAILABLE_BGMS.get(row);
                BgmEngine.triggerSwitch();
                saveSettingsToDisk();
                this.bgmTrackPickerOpen = false;
                playSfx(UiSfx.TAP);
                pushToast("♪ " + BgmEngine.getBgmDisplayName(selectedBgmKey), uiCol(ColorSlot.MINI_BGM_BAR));
            }
        }
        return true;
    }

    private void renderRightPanel(DrawContext ctx, int mx, int my) {
        optionRects.clear();
        int pX = (int) (this.width * 0.62) + 4, pY = CONTENT_TOP, pW = this.width - pX - 8;
        int botTop = (!currentRuleOptions.isEmpty() && selectedRule != null) ? (this.modeBtnY - 46)
                : ((!currentRuleIsBoolean && selectedRule != null) ? ((sliderActive ? sliderY - 5 : editFieldY) - 4) : (this.modeBtnY - 4));
        int pH = Math.max(48, botTop - pY - 4);
        drawGlassBox(ctx, pX, pY, pW, pH, 8, uiCol(ColorSlot.DETAIL_BG), uiCol(ColorSlot.BORDER));
        recordMaskRect(pX, pY, pW, pH, 8);

        int cTop = pY + 6, cBot = pY + pH - 6, cView = Math.max(10, cBot - cTop);
        if (selectedRule != null) {
            int wrapW = Math.max(40, pW - 20);
            String detailLangKey = appLang + ":" + ruleDetailForceJa;
            if (selectedRule != cachedDetailRule || wrapW != cachedDetailW || !detailLangKey.equals(cachedDetailLang)) {
                String title = getRuleTitleText(selectedRule.name());
                String defLabel = trUi("デフォルト: ", "Default: ");
                String tag = "[" + detectModSource(selectedRule) + "]  " + defLabel + RuleHelper.toRuleString(selectedRule.defaultValue());
                String desc = getLocalizedDescription(selectedRule);
                if (SmoothFont.ensureReady()) {
                    SmoothFont.ensureChars(title, true); SmoothFont.ensureChars(tag, false); SmoothFont.ensureChars(desc, false);
                    SmoothFont.uploadAllDirty();
                }
                cachedTitleLines = wrapSmoothLines(title, wrapW, true);
                cachedDescLines = wrapSmoothLines(desc, wrapW, false);
                cachedDetailTag = trimSmoothText(tag, wrapW, false);
                cachedDetailRule = selectedRule;
                cachedDetailW = wrapW;
                cachedDetailLang = detailLangKey;
            }
            String tag = cachedDetailTag;
            List<String> tLines = cachedTitleLines;
            List<String> dLines = cachedDescLines;
            int step = 9, totalH = 2 + tLines.size() * step + 15 + dLines.size() * step;
            this.detailMaxScroll = Math.max(0, totalH - cView);
            this.detailScrollOffset = Math.max(0, Math.min(this.detailMaxScroll, this.detailScrollOffset));

            ctx.enableScissor(pX + 2, cTop, pX + pW - 2, cBot);
            int curY = pY + 8 - this.detailScrollOffset;
            for (String l : tLines) { if (curY + step >= cTop && curY <= cBot) drawSmoothText(ctx, l, pX + 8, curY, uiCol(ColorSlot.DETAIL_TITLE), true); curY += step; }
            curY += 3;
            if (curY + step >= cTop && curY <= cBot) drawSmoothText(ctx, tag, pX + 8, curY, uiCol(ColorSlot.DETAIL_TAG));
            curY += 12;
            for (String l : dLines) { if (curY + step >= cTop && curY <= cBot && !l.isEmpty()) drawSmoothText(ctx, l, pX + 8, curY, uiCol(ColorSlot.DETAIL_DESC)); curY += step; }
            ctx.disableScissor();

            if (this.detailMaxScroll > 0 && cView > 24) {
                int bx = pX + pW - 5, tt = cTop + 2, th = Math.max(12, cBot - tt);
                int thumbH = Math.max(12, (int) Math.round((double) th * cView / totalH));
                int thumbY = tt + (int) Math.round((double) this.detailScrollOffset / this.detailMaxScroll * (th - thumbH));
                drawNineSlice(ctx, TEX_GLASS_FILL, bx, tt, 3, th, 1, 0x28FFFFFF);
                drawNineSlice(ctx, TEX_GLASS_FILL, bx, thumbY, 3, thumbH, 1, 0x99DCE4F0);
            }
        } else { this.detailMaxScroll = this.detailScrollOffset = 0; }

        if (!currentRuleOptions.isEmpty() && selectedRule != null) renderOptionButtons(ctx, pX);
        else {
            if (sliderActive && selectedRule != null) renderSleekSlider(ctx, mx, my);
            if (!currentRuleIsBoolean && selectedRule != null) {
                boolean foc = valueEditField != null && valueEditField.isFocused();
                drawGlassBox(ctx, editFieldX, editFieldY, editFieldW, editFieldH, 6, uiCol(ColorSlot.BOTTOM_BTN_BG), foc ? uiBorderHover() : uiCol(ColorSlot.BORDER));
                recordMaskRect(editFieldX, editFieldY, editFieldW, editFieldH, 6);
            }
        }
        renderBottomButtons(ctx, mx, my);
    }

    private int getBgSelectBtnW() { return Math.min(24, Math.max(18, presetAreaW / 3)); }

    private void renderBottomButtons(DrawContext ctx, int mx, int my) {
        int btnText = uiCol(ColorSlot.BOTTOM_BTN_TEXT);
        int btnBg = uiCol(ColorSlot.BOTTOM_BTN_BG);
        int btnHov = uiHoverBg(ColorSlot.BOTTOM_BTN_BG);
        int border = uiCol(ColorSlot.BORDER);
        int borderHov = uiBorderHover();

        boolean tHov = isInside(mx, my, presetAreaX, presetToggleY, presetAreaW, presetToggleH);
        drawGlassBox(ctx, presetAreaX, presetToggleY, presetAreaW, presetToggleH, 7, tHov ? btnHov : btnBg, tHov ? borderHov : border);
        recordMaskRect(presetAreaX, presetToggleY, presetAreaW, presetToggleH, 7);

        if (!presetMenuOpen && System.currentTimeMillis() < presetStatusExpireMs && !presetStatusKey.isEmpty()) {
            String stMsg = formatPresetStatusText(this.presetStatusKey, this.presetStatusSlot, this.presetStatusCount);
            drawSmoothCenteredText(ctx, trimSmoothText(stMsg, Math.max(20, presetAreaW - 6), false),
                    presetAreaX + presetAreaW * 0.5f, presetToggleY + (presetToggleH - 8) * 0.5f, btnText);
        } else {
            String lbl = trUi("プリセット", "Presets"); int lw = textWidth(lbl);
            float sx = presetAreaX + (presetAreaW - (lw + 3 + ARROW_ICON_SIZE)) * 0.5f;
            drawSmoothText(ctx, lbl, sx, presetToggleY + (presetToggleH - 8) * 0.5f, btnText);
            drawChevronIcon(ctx, Math.round(sx + lw + 3), presetToggleY + (presetToggleH - ARROW_ICON_SIZE) / 2,
                    ARROW_ICON_SIZE, presetMenuOpen, btnText);
        }

        if (presetMenuOpen) {
            int gap = 2, slotW = (presetAreaW - gap * 2) / 3;
            for (int s = 1; s <= 3; s++) {
                int sx = presetAreaX + (s - 1) * (slotW + gap), sw = (s == 3) ? (presetAreaX + presetAreaW - sx) : slotW;
                boolean sel = selectedPresetSlot == s, hov = isInside(mx, my, sx, presetSlotsY, sw, presetSlotsH);
                int sBg = sel ? adjustArgb(btnBg, 34, 24, 34, 52) : (hov ? btnHov : btnBg);
                drawGlassBox(ctx, sx, presetSlotsY, sw, presetSlotsH, 6, sBg, (sel || hov) ? borderHov : border);
                recordMaskRect(sx, presetSlotsY, sw, presetSlotsH, 6);
                drawSmoothCenteredText(ctx, String.valueOf(s), sx + sw * 0.5f, presetSlotsY + 3, sel ? btnText : uiColDim(ColorSlot.BOTTOM_BTN_TEXT));
            }
            int actW = (presetAreaW - gap) / 2, apX = presetAreaX + actW + gap;
            drawBottomBtn(ctx, presetAreaX, presetActionsY, actW, presetActionsH, trUi("保存", "Save"), mx, my);
            drawBottomBtn(ctx, apX, presetActionsY, presetAreaX + presetAreaW - apX, presetActionsH, trUi("適用", "Apply"), mx, my);
        } else {
            if (usePhotoBackground) {
                int gap = 2, selW = getBgSelectBtnW(), toggleW = Math.max(22, presetAreaW - selW - gap);
                drawBottomBtn(ctx, presetAreaX, presetSlotsY, toggleW, presetSlotsH,
                        trimSmoothText(trUi("背景: 写真", "BG: Photo"), Math.max(16, toggleW - 4), false), mx, my);
                drawBottomBtn(ctx, presetAreaX + toggleW + gap, presetSlotsY, presetAreaW - toggleW - gap, presetSlotsH,
                        trUi("選択", "Pick"), mx, my);
            } else {
                drawBottomBtn(ctx, presetAreaX, presetSlotsY, presetAreaW, presetSlotsH,
                        trimSmoothText(trUi("背景: ワールド", "BG: World"), Math.max(20, presetAreaW - 6), false), mx, my);
            }
            int gap = 2, zenW = getBgSelectBtnW(), setW = Math.max(22, presetAreaW - zenW - gap), zenX = presetAreaX + setW + gap;
            drawBottomBtn(ctx, presetAreaX, presetActionsY, setW, presetActionsH,
                    trimSmoothText(trUi("設定", "Settings"), Math.max(16, setW - 4), false), mx, my);
            drawBottomBtn(ctx, zenX, presetActionsY, presetAreaX + presetAreaW - zenX, presetActionsH,
                    trimSmoothText(trUi("観賞", "Zen"), Math.max(14, presetAreaX + presetAreaW - zenX - 4), false), mx, my);
        }

        drawBottomBtn(ctx, modeBtnX, modeBtnY, modeBtnW, modeBtnH,
                permanentMode ? trUi("永続的", "Perm") : trUi("一時", "Temp"), mx, my);
        drawBottomBtn(ctx, cancelBtnX, cancelBtnY, cancelBtnW, cancelBtnH, trUi("キャンセル", "Cancel"), mx, my);
        drawBottomBtn(ctx, saveBtnX, saveBtnY, saveBtnW, saveBtnH, trUi("変更を保存", "Save"), mx, my);
    }

    private void drawBottomBtn(DrawContext ctx, int x, int y, int w, int h, String label, int mx, int my) {
        boolean hov = mx >= x && mx <= x + w && my >= y && my <= y + h;
        drawGlassBox(ctx, x, y, w, h, 7, hov ? uiHoverBg(ColorSlot.BOTTOM_BTN_BG) : uiCol(ColorSlot.BOTTOM_BTN_BG),
                hov ? uiBorderHover() : uiCol(ColorSlot.BORDER));
        recordMaskRect(x, y, w, h, 7);
        drawSmoothCenteredText(ctx, label, x + w * 0.5f, y + (h - 8) * 0.5f, uiCol(ColorSlot.BOTTOM_BTN_TEXT));
    }

    private boolean isInside(double mx, double my, int x, int y, int w, int h) { return mx >= x && mx <= x + w && my >= y && my <= y + h; }

    private void renderOptionButtons(DrawContext ctx, int panelX) {
        String active = getEffectiveRuleValue(selectedRule);
        int ly = this.modeBtnY - 42;
        drawSmoothText(ctx, trUi("選択肢:", "Options:"), panelX + 4, ly, FIX_TXT_SUB);
        recordMaskRect(panelX + 2, ly - 1, 44, 11, 2);
        int by = ly + 10, bh = 14, cx = this.rightPanelX, maxR = this.rightPanelX + this.rightPanelWidth;
        for (String opt : currentRuleOptions) {
            int bw = Math.min(this.rightPanelWidth, Math.max(34, textWidth(opt) + 10));
            if (cx + bw > maxR && cx > this.rightPanelX) { cx = this.rightPanelX; by += bh + 3; }
            boolean cur = opt.equalsIgnoreCase(active);
            int bg = cur ? adjustArgb(uiCol(ColorSlot.BOTTOM_BTN_BG), 34, 24, 34, 52) : uiCol(ColorSlot.BOTTOM_BTN_BG);
            drawGlassBox(ctx, cx, by, bw, bh, 6, bg, cur ? uiBorderHover() : uiCol(ColorSlot.BORDER));
            recordMaskRect(cx, by, bw, bh, 6);
            drawSmoothCenteredText(ctx, trimSmoothText(opt, Math.max(8, bw - 4), false), cx + bw * 0.5f, by + 3, uiCol(ColorSlot.BOTTOM_BTN_TEXT));
            optionRects.add(new OptionRect(opt, cx, by, bw, bh));
            cx += bw + 3;
        }
    }

    private void renderSleekSlider(DrawContext ctx, int mx, int my) {
        double val = sliderMin;
        try { val = Double.parseDouble(getEffectiveRuleValue(selectedRule).trim()); } catch (NumberFormatException ignored) {}
        double ratio = sliderMax > sliderMin ? clamp01((val - sliderMin) / (sliderMax - sliderMin)) : 0.0;
        boolean hov = this.draggingSlider || (mx >= sliderX && mx <= sliderX + sliderWidth && my >= sliderY - 4 && my <= sliderY + SLIDER_HEIGHT + 4);
        drawSleekTrackAndKnob(ctx, sliderX, sliderY, sliderWidth, SLIDER_HEIGHT, (float) ratio,
                0x781A202A, 0xE05E9EFF, hov ? uiBorderHover() : scaleAlpha(uiCol(ColorSlot.BORDER), 0.70f), hov);
        recordMaskRect(sliderX - 2, sliderY - 3, sliderWidth + 4, SLIDER_HEIGHT + 6, 3);
    }

    private void updateValueFromMouseSlider(double mx) {
        if (!sliderActive || selectedRule == null) return;
        double v = sliderMin + clamp01((mx - sliderX) / Math.max(1.0, (double) sliderWidth)) * (sliderMax - sliderMin);
        setPendingRuleValue(selectedRule, sliderIsFloat ? Double.toString(Math.round(v * 100.0) / 100.0) : Long.toString(Math.round(v)));
    }

    private void stepNumericValue(int dir) {
        if (selectedRule == null || currentRuleIsBoolean || !currentRuleOptions.isEmpty()) return;
        String s = pendingChanges.getOrDefault(selectedRule.name(), RuleHelper.toRuleString(selectedRule.value()));
        try {
            double n = Double.parseDouble(s.trim()); if (!Double.isFinite(n)) return;
            boolean fl = s.contains(".") || selectedRule.value() instanceof Float || selectedRule.value() instanceof Double;
            setPendingRuleValue(selectedRule, fl ? Double.toString(Math.round((n + dir * 0.1) * 100.0) / 100.0) : Long.toString(Math.round(n) + dir));
            playSfx(UiSfx.TAP);
        } catch (NumberFormatException ignored) {}
    }

    private void setPendingRuleValue(CarpetRule<?> rule, String val) {
        if (val.equals(RuleHelper.toRuleString(rule.value()))) pendingChanges.remove(rule.name());
        else pendingChanges.put(rule.name(), val);
        syncValueEditField();
    }

    private void updateScrollFromMouseY(double my) {
        int viewH = getRuleListBottom() - CONTENT_TOP, contentH = filteredRules.size() * ROW_HEIGHT;
        if (contentH <= viewH) return;
        int tTop = CONTENT_TOP + 2, tH = viewH - 4, thumbH = Math.max(18, (int) Math.round((double) tH * viewH / contentH));
        this.scrollOffset = (int) Math.round(clamp01((my - scrollbarDragOffsetY - tTop) / Math.max(1, tH - thumbH)) * (contentH - viewH));
    }

    private boolean selectTabAtX(double mx, boolean clampToEdges) {
        if (tabRects.isEmpty()) return false;
        double targetX = mx;
        if (clampToEdges) {
            TabRect first = tabRects.get(0);
            TabRect last = tabRects.get(tabRects.size() - 1);
            targetX = Math.max(first.x, Math.min(last.x + last.w - 0.1, mx));
        }
        for (TabRect tr : tabRects) {
            if (targetX >= tr.x && targetX < tr.x + tr.w) {
                if (TAB_PLAYER_ID.equals(tr.name)) {
                    if (!clampToEdges) {
                        playSfx(UiSfx.TAP);
                        openPlayerModal();
                    }
                    return false;
                }
                if (!tr.name.equals(this.selectedTab)) {
                    this.selectedTab = tr.name;
                    this.scrollOffset = 0;
                    updateFilteredRules();
                    playSfx(UiSfx.TAP);
                }
                return true;
            }
        }
        return false;
    }

    private static List<KeyBinding> cachedOpenKeyBindings = null;

    private static List<KeyBinding> getClientOpenKeyBindings() {
        if (cachedOpenKeyBindings != null) return cachedOpenKeyBindings;
        List<KeyBinding> list = new ArrayList<>();
        try {
            Class<?> cls = Class.forName("com.example.carpetgui.CarpetGuiClient");
            for (Field f : cls.getDeclaredFields()) {
                if (Modifier.isStatic(f.getModifiers()) && KeyBinding.class.isAssignableFrom(f.getType())) {
                    f.setAccessible(true);
                    Object v = f.get(null);
                    if (v instanceof KeyBinding kb) list.add(kb);
                }
            }
        } catch (Throwable ignored) {}
        cachedOpenKeyBindings = list;
        return list;
    }

    private boolean isOpenKey(int key, int scan) {
        for (KeyBinding kb : getClientOpenKeyBindings()) {
            if (kb != null && kb.matchesKey(key, scan)) return true;
        }
        if (this.client == null || this.client.options == null) return false;
        for (KeyBinding kb : this.client.options.allKeys) {
            if (kb == null) continue;
            String tk = kb.getTranslationKey().toLowerCase(Locale.ROOT);
            String cat = kb.getCategory().toLowerCase(Locale.ROOT);
            if ((tk.contains("carpet") || cat.contains("carpet") || tk.contains("opengui") || tk.contains("open_gui"))
                    && kb.matchesKey(key, scan)) return true;
        }
        return false;
    }

    @Override
    public boolean charTyped(char chr, int modifiers) {
        if (this.closing || this.bgPickerOpen) return true;
        if (this.playerModalOpen) {
            if (this.playerNameField != null && this.playerNameField.isFocused()
                    && ((chr >= '0' && chr <= '9') || (chr >= 'a' && chr <= 'z') || (chr >= 'A' && chr <= 'Z') || chr == '_')) {
                return this.playerNameField.charTyped(chr, modifiers);
            }
            return true;
        }
        if (this.settingsModalOpen) {
            if (this.activeSettingsTab == SettingsTab.COLOR && this.colorHexField != null && this.colorHexField.isFocused()
                    && ((chr >= '0' && chr <= '9') || (chr >= 'a' && chr <= 'f') || (chr >= 'A' && chr <= 'F')))
                return this.colorHexField.charTyped(Character.toUpperCase(chr), modifiers);
            if (this.activeSettingsTab == SettingsTab.BG && this.bgSlideField != null && this.bgSlideField.isFocused()
                    && (chr >= '0' && chr <= '9'))
                return this.bgSlideField.charTyped(chr, modifiers);
            return true;
        }
        if (searchField != null && !searchField.isFocused() && (valueEditField == null || !valueEditField.isFocused()) && !Character.isISOControl(chr)) {
            this.setFocused(searchField); searchField.setFocused(true);
            return searchField.charTyped(chr, modifiers);
        }
        return super.charTyped(chr, modifiers);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (this.closing) {
            if (!this.capturePending && (keyCode == GLFW.GLFW_KEY_ESCAPE || isOpenKey(keyCode, scanCode))) super.close();
            return true;
        }
        if (this.zenMode) {
            if (keyCode == GLFW.GLFW_KEY_ESCAPE || keyCode == GLFW.GLFW_KEY_Z) { playSfx(UiSfx.BACK); setZenMode(false); return true; }
            if (isOpenKey(keyCode, scanCode)) { playSfx(UiSfx.BACK); this.close(); return true; }
            return true;
        }
        if (this.bgPickerOpen) {
            if (keyCode == GLFW.GLFW_KEY_ESCAPE) { playSfx(UiSfx.BACK); closeBgPicker(); }
            else if (isOpenKey(keyCode, scanCode)) { playSfx(UiSfx.BACK); this.close(); }
            return true;
        }
        if (this.bgmTrackPickerOpen) {
            if (keyCode == GLFW.GLFW_KEY_ESCAPE) { playSfx(UiSfx.BACK); this.bgmTrackPickerOpen = false; }
            else if (isOpenKey(keyCode, scanCode)) { playSfx(UiSfx.BACK); this.close(); }
            return true;
        }
        if (this.playerModalOpen) {
            if (keyCode == GLFW.GLFW_KEY_ESCAPE) { playSfx(UiSfx.BACK); closePlayerModal(); return true; }
            if (this.playerNameField != null && this.playerNameField.isFocused()) {
                if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) {
                    executeSelectedPlayerCommand();
                    return true;
                }
                return this.playerNameField.keyPressed(keyCode, scanCode, modifiers);
            }
            if (isOpenKey(keyCode, scanCode)) { playSfx(UiSfx.BACK); this.close(); return true; }
            return true;
        }
        if (this.settingsModalOpen) {
            if (keyCode == GLFW.GLFW_KEY_ESCAPE) { playSfx(UiSfx.BACK); closeSettingsModal(false); return true; }
            if (this.activeSettingsTab == SettingsTab.COLOR && this.colorHexField != null && this.colorHexField.isFocused()) {
                if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) {
                    this.colorHexField.setFocused(false); syncHexFieldFromCurrent(); playSfx(UiSfx.TAP); return true;
                }
                return this.colorHexField.keyPressed(keyCode, scanCode, modifiers);
            }
            if (this.activeSettingsTab == SettingsTab.BG && this.bgSlideField != null && this.bgSlideField.isFocused()) {
                if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) {
                    this.bgSlideField.setFocused(false); syncBgSlideFieldFromCurrent(); saveSettingsToDisk(); playSfx(UiSfx.TAP); return true;
                }
                return this.bgSlideField.keyPressed(keyCode, scanCode, modifiers);
            }
            if (isOpenKey(keyCode, scanCode)) { playSfx(UiSfx.BACK); this.close(); return true; }
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_ESCAPE) return super.keyPressed(keyCode, scanCode, modifiers);
        boolean typing = (searchField != null && searchField.isFocused()) || (valueEditField != null && valueEditField.isFocused());
        if (typing && (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER)) { clearTextFieldFocus(); playSfx(UiSfx.TAP); return true; }
        if (!typing && isOpenKey(keyCode, scanCode)) { this.close(); return true; }
        if (!typing && keyCode == GLFW.GLFW_KEY_Z) { playSfx(UiSfx.TAP); setZenMode(true); return true; }
        if ((keyCode == GLFW.GLFW_KEY_LEFT || keyCode == GLFW.GLFW_KEY_RIGHT)
                && selectedRule != null && !currentRuleIsBoolean && currentRuleOptions.isEmpty()
                && (searchField == null || !searchField.isFocused())) {
            stepNumericValue(keyCode == GLFW.GLFW_KEY_RIGHT ? 1 : -1); return true;
        }
        if (searchField != null && !typing && keyCode != GLFW.GLFW_KEY_UP && keyCode != GLFW.GLFW_KEY_DOWN
                && keyCode != GLFW.GLFW_KEY_LEFT && keyCode != GLFW.GLFW_KEY_RIGHT && keyCode != GLFW.GLFW_KEY_TAB && keyCode != GLFW.GLFW_KEY_ENTER) {
            this.setFocused(searchField); searchField.setFocused(true);
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int btn) {
        if (this.closing) return true;
        if (btn == 0 && !this.zenMode) spawnRipple((float) mx, (float) my);
        if (this.zenMode) {
            if (btn == 1) { playSfx(UiSfx.BACK); setZenMode(false); return true; }
            if (btn == 0) {
                if (isInside(mx, my, this.zenExitBtnX, this.zenExitBtnY, this.zenExitBtnW, this.zenExitBtnH)) {
                    playSfx(UiSfx.BACK); setZenMode(false); return true;
                }
                if (isInside(mx, my, this.zenBgBtnX, this.zenBgBtnY, this.zenBgBtnW, this.zenBgBtnH)) {
                    usePhotoBackground = !usePhotoBackground;
                    saveSettingsToDisk();
                    playSfx(UiSfx.TOGGLE);
                    if (usePhotoBackground) {
                        refreshBackgroundEntries();
                        if (AVAILABLE_BACKGROUNDS.isEmpty()) openBackgroundFolder();
                        else reloadCustomBackgroundIfNeeded();
                        lastBgPollMs = System.currentTimeMillis();
                    }
                    return true;
                }
                if (bgmEnabled) {
                    if (isInside(mx, my, this.zenBgmBarX - 2, this.zenBgmBarY - 4, this.zenBgmBarW + 4, 8)) {
                        this.draggingZenBgmSeek = true;
                        BgmEngine.seekToRatio(clamp01((mx - this.zenBgmBarX) / Math.max(1.0, (double) this.zenBgmBarW)));
                        playSfx(UiSfx.TAP);
                        return true;
                    }
                    if (isInside(mx, my, this.zenBgmPrevX - 2, this.zenBgmPillY, 13, this.zenBgmPillH - 5)) {
                        BgmEngine.requestPrevTrack();
                        playSfx(UiSfx.TAP);
                        return true;
                    }
                    if (isInside(mx, my, this.zenBgmPlayX - 2, this.zenBgmPillY, 14, this.zenBgmPillH - 5)) {
                        BgmEngine.togglePaused();
                        playSfx(UiSfx.TAP);
                        return true;
                    }
                    if (isInside(mx, my, this.zenBgmNextX - 2, this.zenBgmPillY, 13, this.zenBgmPillH - 5)) {
                        BgmEngine.requestNextTrack();
                        playSfx(UiSfx.TAP);
                        return true;
                    }
                }
            }
            return true;
        }
        if (this.settingsModalOpen) return handleSettingsModalClick(mx, my, btn);
        if (this.bgPickerOpen) return handleBgPickerClick(mx, my, btn);
        if (this.playerModalOpen) return handlePlayerModalClick(mx, my, btn);
        if (this.bgmTrackPickerOpen) return handleBgmTrackPickerClick(mx, my, btn);

        if (btn == 1) {
            if (!presetMenuOpen && usePhotoBackground && isInside(mx, my, presetAreaX, presetSlotsY, presetAreaW, presetSlotsH)) {
                playSfx(UiSfx.TAP); openBgPicker(); return true;
            }
            boolean inVal = valueEditField != null && valueEditField.visible && isInside(mx, my, editFieldX, editFieldY, editFieldW, editFieldH);
            if (inVal && valueEditField != null && !valueEditField.getText().isEmpty()) {
                valueEditField.setText(""); clearTextFieldFocus(); playSfx(UiSfx.BACK); return true;
            }
            if (searchField != null && !searchField.getText().isEmpty()) {
                searchField.setText(""); this.scrollOffset = 0; updateFilteredRules(); clearTextFieldFocus(); playSfx(UiSfx.BACK); return true;
            }
            clearTextFieldFocus();
            playSfx(UiSfx.BACK);
            this.close();
            return true;
        }

        boolean inSearch = searchField != null && mx >= searchField.getX() - 2 && mx <= searchField.getX() + searchField.getWidth() + 2 && my >= 0 && my <= TOP_BAR_HEIGHT;
        boolean inLens = my >= 0 && my <= TOP_BAR_HEIGHT && mx >= getSearchIconX() - 2;
        boolean inVal = valueEditField != null && valueEditField.visible && isInside(mx, my, editFieldX, editFieldY, editFieldW, editFieldH);
        if (!inSearch && !inLens && !inVal) clearTextFieldFocus();

        if (btn == 0) {
            if (searchField != null && !searchField.getText().isEmpty() && my >= 0 && my <= TOP_BAR_HEIGHT
                    && mx >= getSearchClearX() - 2 && mx < getSearchIconX() - 1) {
                searchField.setText(""); clearTextFieldFocus(); this.scrollOffset = 0; updateFilteredRules(); playSfx(UiSfx.BACK); return true;
            }
            if (isInside(mx, my, presetAreaX, presetToggleY, presetAreaW, presetToggleH)) {
                this.presetMenuOpen = !this.presetMenuOpen; playSfx(this.presetMenuOpen ? UiSfx.TAP : UiSfx.BACK); return true;
            }
            if (presetMenuOpen) {
                int gap = 2, slotW = (presetAreaW - gap * 2) / 3;
                for (int s = 1; s <= 3; s++) {
                    int sx = presetAreaX + (s - 1) * (slotW + gap), sw = (s == 3) ? (presetAreaX + presetAreaW - sx) : slotW;
                    if (isInside(mx, my, sx, presetSlotsY, sw, presetSlotsH)) { this.selectedPresetSlot = s; playSfx(UiSfx.TAP); return true; }
                }
                int actW = (presetAreaW - gap) / 2, apX = presetAreaX + actW + gap;
                if (isInside(mx, my, presetAreaX, presetActionsY, actW, presetActionsH)) { saveCurrentToPreset(selectedPresetSlot); this.presetMenuOpen = false; pushToast(trUi("プリセット保存: スロット " + selectedPresetSlot, "Saved Preset " + selectedPresetSlot), 0xFF6EE7A0); return true; }
                if (isInside(mx, my, apX, presetActionsY, presetAreaX + presetAreaW - apX, presetActionsH)) { applyPresetSlot(selectedPresetSlot); this.presetMenuOpen = false; pushToast(trUi("プリセット適用: スロット " + selectedPresetSlot, "Applied Preset " + selectedPresetSlot), 0xFF7CC4FF); return true; }
            } else {
                if (isInside(mx, my, presetAreaX, presetSlotsY, presetAreaW, presetSlotsH)) {
                    if (usePhotoBackground) {
                        int gap = 2, selW = getBgSelectBtnW(), toggleW = Math.max(22, presetAreaW - selW - gap);
                        if (mx >= presetAreaX + toggleW + gap) {
                            playSfx(UiSfx.TAP); openBgPicker(); return true;
                        }
                        usePhotoBackground = false;
                        saveSettingsToDisk();
                        playSfx(UiSfx.TOGGLE);
                        return true;
                    } else {
                        usePhotoBackground = true;
                        saveSettingsToDisk();
                        playSfx(UiSfx.TOGGLE);
                        refreshBackgroundEntries();
                        if (AVAILABLE_BACKGROUNDS.isEmpty()) {
                            openBackgroundFolder();
                        } else {
                            reloadCustomBackgroundIfNeeded();
                        }
                        lastBgPollMs = System.currentTimeMillis();
                        return true;
                    }
                }
                if (isInside(mx, my, presetAreaX, presetActionsY, presetAreaW, presetActionsH)) {
                    int gap = 2, zenW = getBgSelectBtnW(), setW = Math.max(22, presetAreaW - zenW - gap);
                    playSfx(UiSfx.TAP);
                    if (mx >= presetAreaX + setW + gap) setZenMode(true);
                    else openSettingsModal(SettingsTab.COLOR);
                    return true;
                }
            }
            if (isInside(mx, my, modeBtnX, modeBtnY, modeBtnW, modeBtnH)) { this.permanentMode = !this.permanentMode; playSfx(UiSfx.TOGGLE); return true; }
            if (isInside(mx, my, cancelBtnX, cancelBtnY, cancelBtnW, cancelBtnH)) { playSfx(UiSfx.BACK); this.close(); return true; }
            if (isInside(mx, my, saveBtnX, saveBtnY, saveBtnW, saveBtnH)) { playSfx(UiSfx.BACK); applyChanges(); this.close(); return true; }
        }

        if (inLens && searchField != null) {
            if (valueEditField != null) valueEditField.setFocused(false);
            this.setFocused(searchField); searchField.setFocused(true); playSfx(UiSfx.TAP); return true;
        }
        if (!currentRuleOptions.isEmpty() && selectedRule != null && btn == 0) {
            for (OptionRect r : optionRects) if (isInside(mx, my, r.x, r.y, r.w, r.h)) { setPendingRuleValue(selectedRule, r.option); playSfx(UiSfx.TAP); return true; }
        }
        if (sliderActive && btn == 0 && mx >= sliderX && mx <= sliderX + sliderWidth && my >= sliderY - 4 && my <= sliderY + SLIDER_HEIGHT + 4) {
            this.draggingSlider = true; updateValueFromMouseSlider(mx); playSfx(UiSfx.TAP); return true;
        }
        if (btn == 0 && my >= 0 && my <= TOP_BAR_HEIGHT && selectTabAtX(mx, false)) {
            this.draggingTabs = true;
            return true;
        }

        if (bgmEnabled && btn == 0) {
            int px = 4, mw = (int) (this.width * 0.62), pw = Math.max(110, mw - 14), ph = 15, py = this.height - 20;
            int barX = px + 5, barW = Math.max(20, pw - 10);
            if (isInside(mx, my, barX - 2, py + ph - 4, barW + 4, 5)) {
                this.draggingMiniBgmSeek = true;
                BgmEngine.seekToRatio(clamp01((mx - barX) / Math.max(1.0, (double) barW)));
                playSfx(UiSfx.TAP);
                return true;
            }
            if (isInside(mx, my, px, py, pw, ph)) {
                int listX = px + pw - 15;
                int nextX = listX - 14;
                int playX = nextX - 15;
                int prevX = playX - 14;
                if (mx >= prevX - 2 && mx <= prevX + 11) {
                    BgmEngine.requestPrevTrack();
                    saveSettingsToDisk();
                    playSfx(UiSfx.TAP);
                    pushToast("♪ " + BgmEngine.getBgmDisplayName(selectedBgmKey), uiCol(ColorSlot.MINI_BGM_BAR));
                    return true;
                }
                if (mx >= playX - 2 && mx <= playX + 12) {
                    BgmEngine.togglePaused();
                    playSfx(UiSfx.TOGGLE);
                    return true;
                }
                if (mx >= nextX - 2 && mx <= nextX + 11) {
                    BgmEngine.requestNextTrack();
                    saveSettingsToDisk();
                    playSfx(UiSfx.TAP);
                    pushToast("♪ " + BgmEngine.getBgmDisplayName(selectedBgmKey), uiCol(ColorSlot.MINI_BGM_BAR));
                    return true;
                }
                if (mx >= listX - 2 && mx <= listX + 12) {
                    BgmEngine.refreshBgmEntries();
                    this.bgmTrackPickerOpen = !this.bgmTrackPickerOpen;
                    this.bgmTrackPickerScroll = 0;
                    playSfx(UiSfx.TAP);
                    return true;
                }
                this.activeSettingsTab = SettingsTab.BGM;
                this.settingsModalOpen = true;
                layoutSettingsModal();
                playSfx(UiSfx.TAP);
                return true;
            }
        }

        int listB = getRuleListBottom(), listW = (int) (this.width * 0.62), cardR = listW - 10;
        int contentH = filteredRules.size() * ROW_HEIGHT, viewH = listB - CONTENT_TOP;
        if (btn == 0 && contentH > viewH && mx >= listW - 9 && mx <= listW && my >= CONTENT_TOP && my <= listB) {
            int tTop = CONTENT_TOP + 2, tH = viewH - 4, thumbH = Math.max(18, (int) Math.round((double) tH * viewH / contentH));
            int thumbY = tTop + (int) Math.round((double) scrollOffset / Math.max(1, contentH - viewH) * (tH - thumbH));
            this.draggingScrollbar = true;
            if (my >= thumbY && my <= thumbY + thumbH) this.scrollbarDragOffsetY = my - thumbY;
            else { this.scrollbarDragOffsetY = thumbH * 0.5; updateScrollFromMouseY(my); }
            return true;
        }
        if (mx >= 4 && mx <= cardR && my >= CONTENT_TOP && my <= listB) {
            int row = (int) ((my - CONTENT_TOP + scrollOffset) / ROW_HEIGHT);
            if (row >= 0 && row < filteredRules.size()) {
                CarpetRule<?> rule = filteredRules.get(row);
                int sepX = cardR - 19, boxH = ROW_HEIGHT - 2, rowY = CONTENT_TOP + row * ROW_HEIGHT - scrollOffset;
                if (mx <= 20) {
                    toggleRuleFavorite(rule.name()); playSfx(isRuleFavorite(rule.name()) ? UiSfx.STAR : UiSfx.BACK);
                    if (TAB_FAVORITES.equals(selectedTab)) updateFilteredRules();
                    return true;
                }
                if (mx >= sepX) {
                    String def = RuleHelper.toRuleString(rule.defaultValue());
                    if (def.equals(RuleHelper.toRuleString(rule.value()))) pendingChanges.remove(rule.name());
                    else pendingChanges.put(rule.name(), def);
                    playSfx(UiSfx.BACK);
                    if (this.selectedRule == rule) { configureControlsForRule(rule); syncValueEditField(); }
                    if (TAB_MODIFIED_ID.equals(selectedTab)) updateFilteredRules();
                    return true;
                }
                boolean toggled = false;
                selectRule(rule);
                if (isBooleanValue(pendingChanges.getOrDefault(rule.name(), RuleHelper.toRuleString(rule.value())))) {
                    int tR = sepX - 6, tL = tR - TOGGLE_DRAW_W, tT = rowY + (boxH - TOGGLE_DRAW_H) / 2;
                    if (mx >= tL - 2 && mx <= tR + 2 && my >= tT - 2 && my <= tT + TOGGLE_DRAW_H + 2) { toggleRuleValue(rule); toggled = true; }
                }
                if (!toggled) playSfx(UiSfx.TAP);
                return true;
            }
        }
        return super.mouseClicked(mx, my, btn);
    }

    @Override
    public boolean mouseDragged(double mx, double my, int btn, double dx, double dy) {
        if (this.closing) return true;
        if (this.zenMode) {
            if (this.draggingZenBgmSeek && btn == 0 && bgmEnabled) {
                BgmEngine.seekToRatio(clamp01((mx - this.zenBgmBarX) / Math.max(1.0, (double) this.zenBgmBarW)));
            }
            return true;
        }
        if (this.playerModalOpen) {
            if (btn == 0) {
                if (this.draggingPlayerTick) { updatePlayerTickFromMouse(mx); return true; }
                if (this.draggingPlayerModal) {
                    int baseX = (this.width - this.playerModalW) / 2;
                    int baseY = (this.height - this.playerModalH) / 2;
                    this.playerModalOffX = (int) Math.round(mx - this.playerDragGrabX) - baseX;
                    this.playerModalOffY = (int) Math.round(my - this.playerDragGrabY) - baseY;
                    layoutPlayerModal();
                    return true;
                }
            }
            return true;
        }
        if (this.bgPickerOpen) {
            if (btn == 0) {
                if (this.draggingBgModal) {
                    int baseX = (this.width - this.bgModalW) / 2;
                    int baseY = (this.height - this.bgModalH) / 2;
                    this.bgModalOffsetX = (int) Math.round(mx - this.bgModalGrabX) - baseX;
                    this.bgModalOffsetY = (int) Math.round(my - this.bgModalGrabY) - baseY;
                    layoutBgPicker();
                    return true;
                }
                if (this.draggingBgListBar) { updateBgListScrollFromMouse(my); return true; }
            }
            return true;
        }
        if (this.settingsModalOpen) {
            if (btn == 0) {
                if (this.draggingModal) {
                    int baseX = (this.width - this.modalW) / 2;
                    int baseY = (this.height - this.modalH) / 2;
                    this.modalOffsetX = (int) Math.round(mx - this.modalDragGrabX) - baseX;
                    this.modalOffsetY = (int) Math.round(my - this.modalDragGrabY) - baseY;
                    layoutSettingsModal();
                    return true;
                }
                if (this.activeSettingsTab == SettingsTab.SOUND) {
                    if (this.draggingSndVol) { updateSndVolFromMouse(mx); return true; }
                    if (this.draggingSndPitch) { updateSndPitchFromMouse(mx); return true; }
                    if (this.draggingSndLen) { updateSndLenFromMouse(mx); return true; }

                } else if (this.activeSettingsTab == SettingsTab.BGM) {
                    if (this.draggingBgmVol) { updateBgmVolFromMouse(mx); return true; }
                    if (this.draggingBgmSeek) { BgmEngine.seekToRatio(clamp01((mx - this.bgmSeekBarX) / Math.max(1.0, (double) this.bgmSeekBarW))); return true; }
                } else if (this.activeSettingsTab == SettingsTab.BG) {
                    if (this.draggingBgBlur) { updateBgBlurFromMouse(mx, false); return true; }
                    if (this.draggingBgDim) { updateBgDimFromMouse(mx); return true; }
                    if (this.draggingBgBright) { updateBgBrightFromMouse(mx); return true; }
                    if (this.draggingBgSlide) { updateBgSlideFromMouse(mx); return true; }
                } else if (this.activeSettingsTab == SettingsTab.THEME) {
                    if (this.draggingThemeGlass) { updateThemeGlassFromMouse(mx); return true; }
                    if (this.draggingThemeBorder) { updateThemeBorderFromMouse(mx); return true; }
                    if (this.draggingThemeRadius) { updateThemeRadiusFromMouse(mx); return true; }
                    if (this.draggingThemeFont) { updateThemeFontFromMouse(mx); return true; }
                    if (this.draggingThemeFeel) { updateThemeFeelFromMouse(mx); return true; }
                    if (this.draggingThemeRipple) { updateThemeRippleFromMouse(mx); return true; }
                    if (this.draggingThemeSpot) { updateThemeSpotFromMouse(mx); return true; }
                    if (this.draggingThemeModalOp) { updateThemeModalOpFromMouse(mx); return true; }
                } else if (this.activeSettingsTab == SettingsTab.OTHER) {
                    if (this.draggingUiSpeed) { updateUiSpeedFromMouse(mx); return true; }
                    if (this.draggingSubchunkWidth) { updateSubchunkWidthFromMouse(mx); return true; }
                } else if (this.activeSettingsTab == SettingsTab.COLOR) {
                    if (this.draggingWheel) { updateWheelFromMouse(mx, my); return true; }
                    if (this.draggingBright) { updateBrightFromMouse(mx); return true; }
                    if (this.draggingAlpha) { updateAlphaFromMouse(mx); return true; }
                    if (this.draggingPickerListBar) { updatePickerListScrollFromMouse(my); return true; }
                }
            }
            return true;
        }
        if (this.draggingTabs && btn == 0) { if (my >= 0 && my <= TOP_BAR_HEIGHT) selectTabAtX(mx, true); return true; }
        if (this.draggingScrollbar && btn == 0) { updateScrollFromMouseY(my); return true; }
        if (this.draggingMiniBgmSeek && btn == 0) {
            int mw = (int) (this.width * 0.62), pw = Math.max(110, mw - 14), barX = 9, barW = Math.max(20, pw - 10);
            BgmEngine.seekToRatio(clamp01((mx - barX) / Math.max(1.0, (double) barW)));
            return true;
        }
        if (this.draggingSlider && btn == 0) { updateValueFromMouseSlider(mx); return true; }
        if (btn == 0 && my >= 0 && my <= TOP_BAR_HEIGHT
                && (this.searchField == null || !this.searchField.isFocused())
                && (this.valueEditField == null || !this.valueEditField.isFocused())
                && selectTabAtX(mx, false)) {
            this.draggingTabs = true;
            return true;
        }
        return super.mouseDragged(mx, my, btn, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int btn) {
        if (this.closing) return true;
        if (this.zenMode) {
            this.draggingZenBgmSeek = false;
            return true;
        }
        if (this.playerModalOpen) { if (this.draggingPlayerTick) { saveSettingsToDisk(); playSfx(UiSfx.TAP); } this.draggingPlayerModal = this.draggingPlayerTick = false; return true; }
        if (this.bgPickerOpen) { this.draggingBgListBar = this.draggingBgModal = false; return true; }
        if (this.settingsModalOpen) {
            if (this.draggingSndVol || this.draggingSndPitch || this.draggingSndLen) {
                GlassSoundEngine.rebuildBankIfNeeded(true);
                saveSettingsToDisk();
                playSfx(UiSfx.TAP);
            }
            if (this.draggingBgmVol) { saveSettingsToDisk(); playSfx(UiSfx.TAP); }
            if (this.draggingBgBlur || this.draggingBgDim || this.draggingBgBright || this.draggingBgSlide) {
                if (this.draggingBgBlur) rebuildCustomBgTextureIfNeeded(false);
                saveSettingsToDisk();
                playSfx(UiSfx.TAP);
            }
            if (this.draggingThemeGlass || this.draggingThemeBorder || this.draggingThemeRadius || this.draggingThemeFont || this.draggingThemeFeel || this.draggingThemeRipple || this.draggingThemeSpot || this.draggingThemeModalOp) {
                if (this.draggingThemeFont) {
                    SmoothFont.fontSizeDragging = false;
                    SmoothFont.invalidateFontScale();
                    layoutSettingsModal();
                }
                saveSettingsToDisk();
                playSfx(UiSfx.TAP);
            }
            if (this.draggingUiSpeed) { saveSettingsToDisk(); playSfx(UiSfx.TAP); }
            if (this.draggingSubchunkWidth) { saveSettingsToDisk(); playSfx(UiSfx.TAP); }
            if (this.draggingWheel || this.draggingBright || this.draggingAlpha) this.blinkStartMs = System.currentTimeMillis();
            clearModalDragFlags(true);
            return true;
        }
        if (this.draggingTabs) { this.draggingTabs = false; return true; }
        if (this.draggingScrollbar) { this.draggingScrollbar = false; return true; }
        if (this.draggingMiniBgmSeek) { this.draggingMiniBgmSeek = false; return true; }
        if (this.draggingSlider) { this.draggingSlider = false; return true; }
        return super.mouseReleased(mx, my, btn);
    }

    private void toggleRuleValue(CarpetRule<?> rule) {
        String cur = pendingChanges.getOrDefault(rule.name(), RuleHelper.toRuleString(rule.value())).trim();
        String next = "true".equalsIgnoreCase(cur) ? "false" : ("false".equalsIgnoreCase(cur) ? "true" : null);
        if (next != null) {
            if (next.equals(RuleHelper.toRuleString(rule.value()))) pendingChanges.remove(rule.name());
            else pendingChanges.put(rule.name(), next);
            playSfx(UiSfx.TOGGLE); configureControlsForRule(rule); syncValueEditField();
        }
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double hAmt, double vAmt) {
        if (this.closing) return true;
        if (this.zenMode) return true;
        if (this.playerModalOpen) {
            if (this.playerHistoryOpen && isInside(mx, my, this.playerHistListX, this.playerHistListY, this.playerHistListW, this.playerHistListH)) {
                this.playerHistScroll = Math.max(0, Math.min(getPlayerHistMaxScroll(), this.playerHistScroll - (int) (vAmt * 16)));
                return true;
            }
            if (!this.playerHistoryOpen && isInside(mx, my, this.playerTickBarX - 2, this.playerTickBarY - 3, this.playerTickBarW + 4, this.playerTickBarH + 6)) {
                if (isPlayerSliderPerTickMode()) {
                    lastBotPerTick = Math.max(1, Math.min(20, lastBotPerTick + (vAmt > 0 ? 1 : -1)));
                    this.playerUseMode = "perTick";
                    this.selectedPlayerAction = "use perTick";
                } else {
                    lastBotInterval = Math.max(1, Math.min(100, lastBotInterval + (vAmt > 0 ? 1 : -1)));
                    this.playerAttackMode = "interval";
                    this.selectedPlayerAction = "attack interval";
                }
                saveSettingsToDisk();
            }
            return true;
        }
        if (this.bgPickerOpen) {
            if (isInside(mx, my, this.bgListX, this.bgListY, this.bgListW, this.bgListH)) {
                this.bgListScroll = (int) Math.max(0, Math.min(getBgListMaxScroll(), this.bgListScroll - vAmt * 18));
            }
            return true;
        }
        if (this.bgmTrackPickerOpen) {
            int[] b = getBgmTrackPickerBounds();
            if (isInside(mx, my, b[0], b[1], b[2], b[3])) {
                this.bgmTrackPickerScroll = (int) Math.max(0, Math.min(getBgmTrackPickerMaxScroll(), this.bgmTrackPickerScroll - vAmt * 18));
            }
            return true;
        }
        if (this.settingsModalOpen) {
            if (this.activeSettingsTab == SettingsTab.COLOR && isInside(mx, my, this.pickerListX, this.pickerListY, this.pickerListW, this.pickerListH)) {
                this.pickerListScroll = (int) Math.max(0, Math.min(getPickerListMaxScroll(), this.pickerListScroll - vAmt * 18));
            } else if (this.activeSettingsTab == SettingsTab.BG && isInside(mx, my, this.bgSlideBarX - 2, this.bgSlideBarY - 3, this.bgSlideBarW + 4, this.bgSlideBarH + 6)) {
                bgSlideshowSec = Math.max(0, Math.min(3600, bgSlideshowSec + (vAmt > 0 ? 1 : -1)));
                bgSlideshowLastSwitchMs = System.currentTimeMillis();
                syncBgSlideFieldFromCurrent();
                if (bgSlideshowSec > 0 && usePhotoBackground) prefetchNextRandomBgAsync();
                saveSettingsToDisk();
            }
            return true;
        }
        if (mx <= (int) (this.width * 0.62)) {
            this.scrollOffset = (int) Math.max(0, Math.min(getMaxScrollOffset(), this.scrollOffset - vAmt * 24));
            return true;
        } else if (this.detailMaxScroll > 0) {
            this.detailScrollOffset = (int) Math.max(0, Math.min(this.detailMaxScroll, this.detailScrollOffset - vAmt * 16));
            return true;
        }
        return super.mouseScrolled(mx, my, hAmt, vAmt);
    }

    @Override
    public boolean shouldPause() { return false; }
}
