package com.example.carpetgui;

import carpet.CarpetServer;
import carpet.api.settings.CarpetRule;
import carpet.api.settings.RuleHelper;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.resource.language.I18n;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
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

    // 全ModのJARから自動抽出した翻訳キャッシュ（キー -> 説明文）
    private static final Map<String, String> AUTO_EXTRACTED_LANG = new HashMap<>();
    // ユーザー編集可能な外部日本語ファイル (config/carpetgui_ja_jp.json)
    private static final Map<String, String> CUSTOM_JP_LANG = new LinkedHashMap<>();
    private static boolean langLoaded = false;

    private int scrollOffset = 0;
    private static final int ROW_HEIGHT = 20;

    private TextFieldWidget searchField;
    private TextFieldWidget valueEditField;
    private boolean updatingValueField = false;

    // よく使う全6Modの日本語翻訳辞書
    private static final Map<String, String> BUILTIN_JP_DESCRIPTIONS = Map.ofEntries(
            // --- Fabric Carpet 本体 ---
            Map.entry("accurateBlockPlacement", "クライアント側でブロックの向きや配置位置を細かく指定して設置できるようにします。"),
            Map.entry("antiCheatDisabled", "サーバー側の移動速度・飛行に関するアンチチート判定を無効化します。"),
            Map.entry("blazeMeal", "ブレイズパウダーをネザーウォートに対して骨粉のように使用して成長させられるようにします。"),
            Map.entry("carpets", "カーペットを敷いた状態でブロックの湧き潰しや特殊な判定を制御します。"),
            Map.entry("chainStone", "スライムブロックやハチミツブロックのように、特定の石ブロックが連鎖して押し引きされるようにします。"),
            Map.entry("combineXPOrbs", "近くの経験値オーブ同士を1つに結合してエンティティ数とラグを削減します。"),
            Map.entry("commandCameraMode", "/c と /s コマンドでサバイバルとスペクテイターを切り替えられるようにします。"),
            Map.entry("commandDistance", "/distance コマンドで2点間の距離やブロック数を計測できるようにします。"),
            Map.entry("commandInfo", "/info コマンドでブロックやエンティティの詳細データを調査できるようにします。"),
            Map.entry("commandLog", "/log コマンドでTPS・モブキャップ・ホッパーカウンター等のリアルタイムHUDを表示できるようにします。"),
            Map.entry("commandPerimeterInfo", "/perimeterinfo コマンドで周辺領域の湧き範囲や条件を確認できるようにします。"),
            Map.entry("commandPlayer", "/player コマンドでボットプレイヤー（Fake Player）の召喚・操作・放置を行えるようにします。"),
            Map.entry("commandProfile", "/profile コマンド（/tick health 等）でサーバーの負荷箇所を計測できるようにします。"),
            Map.entry("commandScript", "/script コマンドでScarpetスクリプトの読み込みと実行を行えるようにします。"),
            Map.entry("commandSpawn", "/spawn コマンドで湧き状況の確認やモブキャップの調査を行えるようにします。"),
            Map.entry("commandTick", "/tick コマンドでゲームのティック速度変更・一時停止・コマ送り（step）を行えるようにします。"),
            Map.entry("creativeFlyDrag", "クリエイティブ飛行時の空気抵抗（慣性）を調整します。"),
            Map.entry("creativeFlySpeed", "クリエイティブ飛行時の移動速度倍率を変更します。"),
            Map.entry("creativeNoClip", "クリエイティブ飛行中にブロックをすり抜けて移動できるようにします。"),
            Map.entry("ctrlQCraftingFix", "作業台の結果スロットでCtrl+Qを押した際にスタック全体を一括ドロップできるようにします。"),
            Map.entry("customMOTD", "サーバーリストに表示されるMOTDメッセージをカスタム設定します。"),
            Map.entry("defaultLoggers", "プレイヤーログイン時に自動で有効化されるロガー（tps, mobcaps等）を指定します。"),
            Map.entry("desertShrubs", "砂漠バイオームで枯れ木が生成・増殖する挙動を有効にします。"),
            Map.entry("displayMobCaps", "Tabリストに現在のモブキャップ（敵対・友好等の湧き数/上限）を表示します。"),
            Map.entry("dragonEggBedrockBreaking", "エンダードラゴンの卵の落下挙動を利用して岩盤を破壊する仕様を有効にします。"),
            Map.entry("explosionNoBlockDamage", "爆発によるブロック破壊を無効化します（エンティティへのダメージやノックバックは維持）。"),
            Map.entry("extremeBehaviors", "乱数生成の偏りを極端にし、低確率イベントのテストを行えるようにします。"),
            Map.entry("fastRedstoneDust", "レッドストーンダストの更新アルゴリズムを高速化し、回路のラグを大幅に軽減します。"),
            Map.entry("fillLimit", "/fill や /clone コマンドで一度に操作できる最大ブロック数を変更します。"),
            Map.entry("fillUpdates", "/fill・/clone・ストラクチャーブロック設置時のブロック更新（BUD反応）の有無を設定します。"),
            Map.entry("flatWorldOptimization", "スーパーフラットワールドでの不要な処理を省略して軽量化します。"),
            Map.entry("flippinCactus", "サボテンを手に持って右クリックすることで、ピストン・オブザーバー・リピーター等の向きを反転できます。"),
            Map.entry("fogOff", "ディメンション固有の濃い霧（ネザーや水中など）を無効化します。"),
            Map.entry("forceloadLimit", "/forceload コマンドで常時読み込みできる最大チャンク数を変更します。"),
            Map.entry("hopperCounters", "羊毛の上に置いたホッパーにアイテムを入れると消去・カウントし、/counter で効率を計測できます。"),
            Map.entry("huskSpawningInTemples", "砂漠の寺院内でハスクがスポーンするようにします。"),
            Map.entry("impendingDoomTakeDamage", "特定の条件下での落下・衝撃ダメージ計算を有効にします。"),
            Map.entry("interactionUpdates", "プレイヤーのブロック操作時に周囲へブロック更新を伝えるかどうかを制御します。"),
            Map.entry("lagFreeSpawning", "Mobスポーン判定のアルゴリズムを最適化してサーバー負荷を軽減します。"),
            Map.entry("leadFix", "リード（首ひも）が距離やチャンク読み込みで不自然に切れる不具合を修正します。"),
            Map.entry("lightningKillsDropsFix", "雷に打たれたMobのドロップアイテムが落雷の炎で消滅しないようにします。"),
            Map.entry("liquidDamageDisabled", "水や溶岩によるブロック（レッドストーンや松明等）の破壊・アイテム化を無効にします。"),
            Map.entry("maxEntityCollisions", "1つのエンティティが1ティックに処理する最大衝突回数を制限し、密集時のラグを防ぎます（0で無制限）。"),
            Map.entry("miningGhostBlocksFix", "採掘速度が速すぎるときに発生するゴーストブロック（見えない壁）を防ぎます。"),
            Map.entry("missingTools", "ガラスやピストン等の特定ブロックに対する適正ツール判定を補完します。"),
            Map.entry("mobcapMultiplier", "全体のモブキャップ（Mob湧き上限）に掛ける倍率を設定します。"),
            Map.entry("movableAmethyst", "アメジストの芽生えたブロックをピストンで押して動かせるようにします。"),
            Map.entry("movableBlockEntities", "チェスト・かまど・ホッパー・ビーコンなどのブロックエンティティをピストンで押せるようにします。"),
            Map.entry("netherMaps", "ネザーでも地図が正常に地形を描画するようにします。"),
            Map.entry("noFeatherFallingTrampling", "落下耐性エンチャント付きのブーツを履いていれば耕地を踏み荒らさないようにします。"),
            Map.entry("onePlayerSleeping", "マルチプレイ時、1人がベッドで寝るだけで朝にできるようにします。"),
            Map.entry("optimizedTNT", "TNTの爆発計算を最適化し、大量起爆時のサーバーラグを劇的に軽減します。"),
            Map.entry("overlayRenderer", "クライアント側の各種デバッグ・情報オーバーレイ描画を有効にします。"),
            Map.entry("persistentParrots", "プレイヤーがジャンプしたり段差を降りても肩に乗ったオウムが離れないようにします。"),
            Map.entry("piglinsSpawningInBastions", "砦の遺跡（ピグリン要塞）内でピグリンが自然スポーンし続けるようにします。"),
            Map.entry("placementRotationFix", "高速移動しながらブロックを連続設置した際の向きずれを修正します。"),
            Map.entry("portalCaching", "ネザーポータルの検索結果をキャッシュし、ポータル移動時のラグを軽減します。"),
            Map.entry("portalCreativeDelay", "クリエイティブモードでネザーポータルに入る際の待機時間を設定します。"),
            Map.entry("portalSuffocationFix", "ネザーポータル移動時に壁の中に埋まって窒息ダメージを受ける不具合を防ぎます。"),
            Map.entry("pushLimit", "ピストンが一度に押せるブロックの最大数を変更します（デフォルト: 12）。"),
            Map.entry("quasiConnectivity", "ピストンやドロッパー等の準接続（QC / BUD）の有効・無効を切り替えます。"),
            Map.entry("railPowerLimit", "パワードレール・アクティベーターレールに動力信号が伝わる最大距離を変更します（デフォルト: 9）。"),
            Map.entry("renewableBamboo", "パンダや竹の再生産に関する挙動を調整します。"),
            Map.entry("renewableCoral", "サンゴブロックやサンゴファンを骨粉等で再生産できるようにします。"),
            Map.entry("renewableDeepslate", "溶岩と水の接触などにより深層岩を生成・再生産できるようにします。"),
            Map.entry("renewableSand", "ハスクが砂をドロップするなど、砂を再生産可能にします。"),
            Map.entry("renewableSoulSand", "ソウルサンドを再生産可能にします。"),
            Map.entry("renewableSponges", "ガーディアンが雷に打たれるとエルダーガーディアンに変化し、スポンジを再生産できるようにします。"),
            Map.entry("rotatorBlock", "特定のブロック配置や操作で隣接ブロックを回転させられるようにします。"),
            Map.entry("safePointedDripstone", "鍾乳石（ドリップストーン）による落下ダメージや破壊挙動を安全化します。"),
            Map.entry("savePlayerActions", "サーバー再起動後も /player で召喚したボットプレイヤーの行動を記憶・復元します。"),
            Map.entry("sculkSensorRange", "スカルクセンサーが振動を検知する半径距離を設定します（デフォルト: 8）。"),
            Map.entry("sendPlayerDeathLocation", "プレイヤーが死亡した際、チャット欄に死亡座標を自動送信します。"),
            Map.entry("setAnvilExperienceConsumptionLimit", "金床で消費される経験値レベルの上限を設定します（-1でバニラ通り）。"),
            Map.entry("shulkerBoxStackable", "空のシュルカーボックスを最大64個までスタックできるようにします（ホッパー等の挙動は変わりません）。"),
            Map.entry("shulkerGolem", "シュルカーをゴーレムのようにクラフト・召喚できるようにします。"),
            Map.entry("shulkerSpawningInEndCities", "エンドシティ内でシュルカーが自然スポーンし続けるようにします。"),
            Map.entry("silverFishDropGravel", "シルバーフィッシュが石から出た際、砂利をドロップするようにします。"),
            Map.entry("simulationDistance", "サーバーのシミュレーション距離を動的に変更します（0でserver.propertiesに従う）。"),
            Map.entry("smoothClientAnimations", "ティック速度変更時（/tick rate）にクライアント側のアニメーションを滑らかに補間します。"),
            Map.entry("sneakInvisibility", "スニーク中に敵対Mobからの感知範囲を大幅に狭めます。"),
            Map.entry("softNetherite", "ネザライトブロックをピストンで動かせるようにしたり採掘速度を調整します。"),
            Map.entry("stackableShulkerBoxes", "中身が入った状態でもシュルカーボックスをスタックできるようにします。"),
            Map.entry("structureBlockLimit", "ストラクチャーブロックで保存・読み込みできる1辺の最大サイズを変更します（デフォルト: 48）。"),
            Map.entry("structureBlockOutline", "ストラクチャーブロックの範囲枠線の表示距離を拡張します。"),
            Map.entry("summonNaturalLightning", "/summon lightning_bolt で召喚した雷でも帯電クリーパー化等の自然現象が起きるようにします。"),
            Map.entry("superSecretSetting", "実験的な隠し機能を有効にします。"),
            Map.entry("tntDoNotUpdate", "設置されたTNTが隣接ブロックの更新で即座に着火しないようにします。"),
            Map.entry("tntPrimerMomentumRemoved", "着火したTNTのランダムな横方向への跳ね飛びをなくし、真下に落ちるようにします。"),
            Map.entry("tntRandomRange", "TNT爆発のランダム性を固定化し、実験の再現性を高めます。"),
            Map.entry("unloadedEntityFix", "未読み込みチャンク境界付近でのエンティティ消失・重複不具合を修正します。"),
            Map.entry("updateSuppressionBlock", "アップデートサプレッサー（更新抑制装置）用のブロック挙動を有効にします。"),
            Map.entry("updateSuppressionCrashFix", "アップデートサプレッション発生時にサーバーがクラッシュするのを防ぎます。"),
            Map.entry("viewDistance", "サーバーの描画距離を動的に変更します（0でserver.propertiesに従う）。"),
            Map.entry("villagerAutoTrader", "村人がドロップされたアイテムを自動で拾って取引（自動交易）を行うようにします。"),
            Map.entry("villagerTargetingFix", "ゾンビ等が村人をターゲットする際の経路探索不具合を修正します。"),
            Map.entry("xpNoCooldown", "プレイヤーが経験値オーブを回収する際のクールダウン（待機時間）をなくし、瞬時に全回収します。"),

            // --- Carpet Extra / TIS / IGNY / Crystal / Gugle 共通・人気ルール ---
            Map.entry("autoCraftingDropper", "作業台に向かってドロッパーがアイテムを射出すると、自動クラフトして排出します。"),
            Map.entry("dispenserPlacesBlocks", "ディスペンサーがブロックアイテムをそのまま目の前に設置できるようにします。"),
            Map.entry("dispenserScansBlocks", "ディスペンサーのコンパレーター出力で目の前のブロック状態を読み取れるようにします。"),
            Map.entry("emptyShulkerBoxStackAlways", "インベントリ・チェスト・地面のどこでも空のシュルカーボックスを64スタック可能にします。"),
            Map.entry("enderPearlChunkLoading", "投げたエンダーパールが飛んでいる間、通過するチャンクを読み込み続けます。"),
            Map.entry("hopperNoItemCost", "ホッパーがアイテムを吸っても元のアイテムが減らない（無限供給）モードにします。"),
            Map.entry("instantFallAnvil", "金床や砂などの落下ブロックが遅延なく瞬時に着地するようにします。"),
            Map.entry("itemEntitySkipMovementDisabled", "ドロップアイテムの移動スキップ最適化を無効にし、水流や氷上での挙動を安定させます。"),
            Map.entry("lightUpdates", "光源アップデート（ライティング更新）の有効・無効を切り替えます。"),
            Map.entry("microTiming", "TIS Additionのマイクロタイミング計測・可視化ロガーを有効にします。"),
            Map.entry("obsidianPlatformBreakLimit", "エンドの黒曜石プラットフォーム再生成によるブロック破壊範囲を制限します。"),
            Map.entry("opPlayerNoCheat", "OP権限を持つプレイヤーがクリエイティブやコマンドを誤用しないよう制限します。"),
            Map.entry("optimizedFastEntityMovement", "高速移動するエンティティの当たり判定計算を高速化します。"),
            Map.entry("poiUpdates", "職業ブロックやベッドなどのPOI（興味地点）の更新処理をオン・オフします。"),
            Map.entry("redstoneDustRandomUpdateOrder", "レッドストーンダストの更新順序のランダム性を制御します。"),
            Map.entry("repeaterHalfDelay", "レッドストーンリピーターの遅延を半減（1〜4gt → 0.5〜2gt）させます。"),
            Map.entry("sandDuper", "エンドポータルを利用した砂・コンクリートパウダー複製を有効にします。"),
            Map.entry("serverRestart", "サーバー再起動コマンドや自動再起動機能を有効にします。"),
            Map.entry("simpleInGameCalculator", "チャット欄に数式を入力するだけで計算結果を表示できるようにします。"),
            Map.entry("syncServerMsptMetricsData", "クライアント側のデバッグ画面にサーバーのMSPT詳細グラフを同期表示します。"),
            Map.entry("tickProfiler", "サーバーのティック処理時間を詳細に計測・出力します。"),
            Map.entry("tntDuping", "ピストンとスライムブロックを使ったTNT複製挙動を有効にします。"),
            Map.entry("totallyNoBlockUpdate", "すべてのブロック更新を完全に停止します（建築・破壊テスト用）。"),
            Map.entry("turtleEggTrampling", "カメの卵の踏みつけ破壊の有効・無効を切り替えます。"),
            Map.entry("voidTrade", "ディメンション移動を利用した無限交易（Void Trade）を有効にします。"),
            Map.entry("yeetUpdateSuppressionCrash", "更新抑制による例外エラーを完全に握りつぶしてサーバー稼働を継続させます。")
    );

    public CarpetGuiScreen() {
        super(Text.literal("Carpet Mod GUI"));
    }

    @Override
    protected void init() {
        super.init();
        ensureAllModLanguagesLoaded();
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

    // 導入されている全ModのJAR内から en_us.json / ja_jp.json / zh_cn.json を自動抽出し、全1000+ルールの説明文を取得
    private static void ensureAllModLanguagesLoaded() {
        if (langLoaded) return;
        langLoaded = true;

        String[] langFiles = new String[]{"en_us.json", "zh_cn.json", "ja_jp.json"};
        for (ModContainer mod : FabricLoader.getInstance().getAllMods()) {
            String modId = mod.getMetadata().getId();
            for (String langFile : langFiles) {
                Optional<Path> pathOpt = mod.findPath("assets/" + modId + "/lang/" + langFile);
                if (pathOpt.isPresent()) {
                    parseLangFile(pathOpt.get(), langFile.equals("ja_jp.json"));
                }
            }
        }

        // カスタム日本語ファイル (config/carpetgui_ja_jp.json) の読み込み・初期生成
        loadCustomJapaneseFile();
    }

    private static void parseLangFile(Path path, boolean overwriteExisting) {
        try (InputStream is = Files.newInputStream(path);
             InputStreamReader reader = new InputStreamReader(is, StandardCharsets.UTF_8)) {
            JsonElement root = JsonParser.parseReader(reader);
            if (root != null && root.isJsonObject()) {
                JsonObject obj = root.getAsJsonObject();
                for (Map.Entry<String, JsonElement> entry : obj.entrySet()) {
                    if (entry.getValue().isJsonPrimitive()) {
                        String key = entry.getKey();
                        String val = entry.getValue().getAsString();
                        if (overwriteExisting || !AUTO_EXTRACTED_LANG.containsKey(key)) {
                            AUTO_EXTRACTED_LANG.put(key, val);
                        }
                    }
                }
            }
        } catch (Exception ignored) {
        }
    }

    private static void loadCustomJapaneseFile() {
        Path customPath = FabricLoader.getInstance().getConfigDir().resolve("carpetgui_ja_jp.json");
        Gson gson = new GsonBuilder().setPrettyPrinting().create();
        try {
            if (!Files.exists(customPath)) {
                Map<String, String> template = new LinkedHashMap<>();
                template.put("_comment", "ここに 'ルール名': '日本語の説明文' を追加するとGUIに反映されます");
                template.put("shulkerBoxStackable", "空のシュルカーボックスを最大64個までスタックできるようにします。");
                Files.createDirectories(customPath.getParent());
                Files.writeString(customPath, gson.toJson(template), StandardCharsets.UTF_8);
            } else {
                String json = Files.readString(customPath, StandardCharsets.UTF_8);
                JsonObject obj = JsonParser.parseString(json).getAsJsonObject();
                for (Map.Entry<String, JsonElement> entry : obj.entrySet()) {
                    if (!entry.getKey().startsWith("_") && entry.getValue().isJsonPrimitive()) {
                        CUSTOM_JP_LANG.put(entry.getKey(), entry.getValue().getAsString());
                    }
                }
            }
        } catch (Exception ignored) {
        }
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

        // 1. config/carpetgui_ja_jp.json のユーザー定義訳
        if (CUSTOM_JP_LANG.containsKey(name)) {
            return CUSTOM_JP_LANG.get(name);
        }

        // 2. 内蔵の日本語翻訳辞書
        if (BUILTIN_JP_DESCRIPTIONS.containsKey(name)) {
            return BUILTIN_JP_DESCRIPTIONS.get(name);
        }

        // 3. Minecraft標準のI18n翻訳キー（日本語リソースパック導入時）
        String[] prefixes = new String[]{"carpet", "carpettisaddition", "cca", "gca", "igny", "carpetextra"};
        for (String prefix : prefixes) {
            String descKey = prefix + ".rule." + name + ".desc";
            if (I18n.hasTranslation(descKey)) {
                return I18n.translate(descKey);
            }
        }

        // 4. 全ModのJARから自動抽出した公式説明文（英語/中国語）をフォールバック表示
        for (String prefix : prefixes) {
            String descKey = prefix + ".rule." + name + ".desc";
            if (AUTO_EXTRACTED_LANG.containsKey(descKey)) {
                String desc = AUTO_EXTRACTED_LANG.get(descKey);
                String extraKey = prefix + ".rule." + name + ".extra.0";
                if (AUTO_EXTRACTED_LANG.containsKey(extraKey)) {
                    desc += "\n" + AUTO_EXTRACTED_LANG.get(extraKey);
                }
                return desc;
            }
        }

        // 5. キー suffix ".rule.<name>.desc" に一致する任意のModキーを検索
        String targetSuffix = ".rule." + name + ".desc";
        for (Map.Entry<String, String> entry : AUTO_EXTRACTED_LANG.entrySet()) {
            if (entry.getKey().endsWith(targetSuffix)) {
                return entry.getValue();
            }
        }

        return "カテゴリ: " + String.join(", ", rule.categories());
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
                    String desc = getLocalizedDescription(rule).toLowerCase(Locale.ROOT);
                    return rule.name().toLowerCase(Locale.ROOT).contains(query) || desc.contains(query);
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

            context.drawTextWithShadow(this.textRenderer, rule.name(), 22, y + 5, 0xFFFFFFFF);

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
                    Text.literal(selectedRule.name()).formatted(Formatting.BOLD),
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
