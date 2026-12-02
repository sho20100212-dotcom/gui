package com.example.carpetgui;

import java.util.HashMap;
import java.util.Map;

public class CarpetGuiTranslations {
    private static final Map<String, String> DESCRIPTIONS = new HashMap<>();

    static {
        loadChunk0(DESCRIPTIONS);
        loadChunk1(DESCRIPTIONS);
        loadChunk2(DESCRIPTIONS);
        loadChunk3(DESCRIPTIONS);
        loadChunk4(DESCRIPTIONS);
        loadChunk5(DESCRIPTIONS);
        loadChunk6(DESCRIPTIONS);
        loadChunk7(DESCRIPTIONS);
        loadChunk8(DESCRIPTIONS);
        loadChunk9(DESCRIPTIONS);
    }

    public static String getDescription(String ruleName) {
        return DESCRIPTIONS.get(ruleName);
    }

    private static void loadChunk0(Map<String, String> map) {
        map.put("AnvilCanCrushItemEntities", "高い位置から落下した金床でアイテムエンティティを押し潰して破壊できるようにします。");
        map.put("ComparatorIgnoresStateUpdatesFromBelow", "コンパレーターが下側からのブロック状態更新を無視するようにします（トラップドア開閉による破損防止など）。");
        map.put("EnderDragonPartCanUseEndPortal", "エンダードラゴンの部位エンティティがエンドポータルを通過できるようにします。");
        map.put("EndermanCannotPickUpBlocksInNether", "ネザーでエンダーマンがブロックを持ち去るのを防ぎ、ブロック保持によるデスポーン不能個体の増加を抑えます。");
        map.put("GatewayCannotLoadingChunks", "エンティティがエンドゲートウェイを通過した際、ゲートウェイがチャンクを読み込まないようにします。");
        map.put("HUDLoggerUpdateInterval", "HUDロガーの更新間隔（ゲームティック単位）を上書き設定します。");
        map.put("ItemShadowing", "1.16.5当時のItemStack挙動を利用したアイテムシャドーイング（複製・共有スタック）を有効にします。");
        map.put("MagicBox", "CastSuppressor（CCEサプレッサー）の利用可否を制御します。");
        map.put("NoBatSpawn", "コウモリが自然スポーンしないようにします。");
        map.put("ReIntroduceOldVersionRaid", "1.20.1以前の襲撃（レイド）仕様を再現します。");
        map.put("ReIntroduceOldVersionWitchLootTable", "ウィッチ撃破時のドロップテーブルを旧バージョンの仕様に戻します。");
        map.put("RemoveHighSpeedPearls", "高速で飛び続けるエンダーパールを一定時間後に削除します。");
        map.put("RemoveHighSpeedPearlsTime", "高速移動中のエンダーパールが削除されるまでの生存時間を設定します。");
        map.put("RemoveVillagerTradeDistanceLimit", "プレイヤーが村人から離れても交易画面が閉じないようにします。");
        map.put("ShulkerBoxPowerOutputExpansion", "シュルカーボックスを検知するコンパレーターの出力ロジックを拡張します。");
        map.put("accelerateBabyVillagerGrowth", "子供の村人にパン・ニンジン・ジャガイモ・小麦・種などを与えて成長を促進できるようにします。");
        map.put("accurateBlockPlacement", "クライアント側でブロックの向きや設置位置を細かく指定して設置できるようにします。");
        map.put("airCompost", "アイテムを消費せず、コンポスターを右クリックするだけで堆肥レベルを進められるようにします。");
        map.put("allowBrittleIceGenerated", "水と青氷が接する場所に脆い氷（brittle ice）が生成されるようにします。");
        map.put("allowInvalidBeaconEffect", "ビーコン効果の再適用時の検証を緩め、26.2-pre-1以前の重複効果バグ挙動を再現します。");
        map.put("allowInvalidMotion", "エンティティの移動ベクトル（Motion）に無限大（Double.MAX_VALUE）を設定可能にします。");
        map.put("allowMultipleMovePacketsPerTick", "1ティック内に複数の移動パケットを送信してもキックされないようにします。");
        map.put("allowRectangularEndPortal", "各辺が3ブロック以上の長方形のエンドポータル枠を許可します（maxEndPortalSizeが-1以外の時）。");
        map.put("allowSpawningOfflinePlayers", "オフラインモード環境でもプレイヤーボットを生成できるようにします。");
        map.put("alwaysAvailableGameMasterBlocks", "ゲームモードや権限に関わらず、デバッグ棒やコマンドブロック等のGMブロックを利用可能にします。");
        map.put("antiCheatDisabled", "高速移動時のアンチチート制限・巻き戻し判定を無効化します。");
        map.put("antiSpamDisabled", "チャット連投クールダウンやクリエイティブ時のアイテムドロップ制限などのスパム判定を無効化します。");
        map.put("autoCraftingDropper", "作業台に向けてドロッパーからアイテムを射出すると、自動クラフトして取り出します。");
        map.put("betterBonemeal", "骨粉をサトウキビ・サボテン・スイレンの葉にも使って成長させられるようにします。");
        map.put("betterFenceGatePlacement", "クリックしたフェンスゲートと同じ開閉状態・向きで新しいフェンスゲートを設置します。");
        map.put("betterItemFrameInteraction", "額縁を右クリックした際、背面のブロック（チェストや作業台等）にもインタラクトできるようにします。");
        map.put("betterQuickCrafting", "クイッククラフト時にインベントリ内のアイテムを保持しやすくします。");
        map.put("betterSignEditing", "名前に「pen」を含む羽根を使うことで看板の文字を編集できるようにします。");
        map.put("betterSignInteraction", "看板を右クリックした際、背面のブロックにもインタラクトできるようにします。");
        map.put("betterWoodStrip", "名前に「Strip」を含む斧でのみ原木の樹皮剥ぎを行えるようにします。");
        map.put("blazeMeal", "ブレイズパウダーをネザーウォートに骨粉のように使用して成長させられるようにします。");
        map.put("blockEventPacketRange", "ブロックイベント発生時に、周辺プレイヤーへパケットを送信する範囲を設定します。");
        map.put("blockPlacementIgnoreEntity", "ブロック設置前のエンティティ衝突判定を無効化し、エンティティと重なる位置にも設置できるようにします。");
        map.put("blockStateSyncing", "F3デバッグ画面のブロック状態表示が更新されない一部のブロックを同期させます。");
        map.put("breedingCooldownDisabled", "すべてのMobの繁殖クールダウンをなくし、連続で繁殖できるようにします。");
        map.put("carpetCommandPermissionLevel", "/carpet コマンドを実行するために必要な権限レベルを設定します（.confでも指定可能）。");
        map.put("carpets", "カーペットを使った特定の挙動や権限制限を制御します。");
        map.put("cauldronBlockItemInteractFix", "大釜にブロックを設置する際の操作判定を修正します。");
        map.put("chainStone", "特定の石ブロックがピストン等で連鎖して押し引きされるようにします。");
        map.put("chatMessageLengthLimitUnlocked", "チャットメッセージやコマンド文字列の長さ制限を解除します。");
        map.put("chickenShearing", "ニワトリにハサミを使って羽根を刈り取れるようにします（刈るたびにニワトリにダメージが入ります）。");
        map.put("chunkTickInEntityTickingChunksBackport", "1.21.5以降のように、周囲にプレイヤーがいなくてもエンティティ処理チャンクでチャンクティックを実行します。");
        map.put("cleanLogs", "サーバーログから不要なメッセージを削減して見やすくします。");
        map.put("clericsFarmWarts", "聖職者の村人がネザーウォートを収穫・栽培できるようにします。");
        map.put("combineXPOrbs", "近くの経験値オーブを結合して1つの大きなオーブにし、負荷を軽減します。");
        map.put("commandBlist", "BANリスト管理用の /blist コマンドを有効にします。");
        map.put("commandBot", "ボット管理メニュー用の /bot コマンドを有効にします。");
        map.put("commandCameramode", "/c でスペクテイター、/s でサバイバルに素早く切り替えられるコマンドを有効にします。");
        map.put("commandPing", "プレイヤーが自分のPing（通信遅延）を確認できる /ping コマンドを有効にします。");
    }

    private static void loadChunk1(Map<String, String> map) {
        map.put("commandPlayer", "/player コマンドでボットプレイヤーの召喚・操作・放置を行えるようにします。");
        map.put("commandProfile", "/profile コマンドでサーバーの負荷箇所を計測できるようにします。");
        map.put("commandScript", "/script コマンドでScarpetスクリプトの読み込みと実行を行えるようにします。");
        map.put("commandSpawn", "/spawn コマンドで湧き状況の確認やモブキャップの調査を行えるようにします。");
        map.put("commandTick", "/tick コマンドでゲームのティック速度変更・一時停止・コマ送りを行えるようにします。");
        map.put("creativeFlyDrag", "クリエイティブ飛行時の空気抵抗（慣性）を調整します。");
        map.put("creativeFlySpeed", "クリエイティブ飛行時の移動速度倍率を変更します。");
        map.put("creativeNoClip", "クリエイティブ飛行中にブロックをすり抜けて移動できるようにします。");
        map.put("ctrlQCraftingFix", "作業台の結果スロットでCtrl+Qを押した際にスタック全体を一括ドロップできるようにします。");
        map.put("customMOTD", "サーバーリストに表示されるMOTDメッセージをカスタム設定します。");
        map.put("defaultLoggers", "プレイヤーログイン時に自動で有効化されるロガーを指定します。");
        map.put("desertShrubs", "砂漠バイオームで枯れ木が生成・増殖する挙動を有効にします。");
        map.put("displayMobCaps", "Tabリストに現在のモブキャップを表示します。");
        map.put("dispenserPlacesBlocks", "ディスペンサーがブロックアイテムをそのまま目の前に設置できるようにします。");
        map.put("dispenserScansBlocks", "ディスペンサーのコンパレーター出力で目の前のブロック状態を読み取れるようにします。");
        map.put("dragonEggBedrockBreaking", "エンダードラゴンの卵の落下挙動を利用して岩盤を破壊する仕様を有効にします。");
        map.put("emptyShulkerBoxStackAlways", "インベントリ・チェスト・地面のどこでも空のシュルカーボックスを64スタック可能にします。");
        map.put("enderPearlChunkLoading", "投げたエンダーパールが飛んでいる間、通過するチャンクを読み込み続けます。");
        map.put("explosionNoBlockDamage", "爆発によるブロック破壊を無効化します。");
        map.put("extremeBehaviors", "乱数生成の偏りを極端にし、低確率イベントのテストを行えるようにします。");
        map.put("fastRedstoneDust", "レッドストーンダストの更新アルゴリズムを高速化し、回路のラグを大幅に軽減します。");
        map.put("fillLimit", "/fill や /clone コマンドで一度に操作できる最大ブロック数を変更します。");
        map.put("fillUpdates", "/fill・/clone・ストラクチャーブロック設置時のブロック更新の有無を設定します。");
        map.put("flatWorldOptimization", "スーパーフラットワールドでの不要な処理を省略して軽量化します。");
        map.put("flippinCactus", "サボテンを手に持って右クリックすることで、ピストン・オブザーバー・リピーター等の向きを反転できます。");
        map.put("fogOff", "ディメンション固有の濃い霧を無効化します。");
        map.put("forceloadLimit", "/forceload コマンドで常時読み込みできる最大チャンク数を変更します。");
        map.put("hopperCounters", "羊毛の上に置いたホッパーにアイテムを入れると消去・カウントし、/counter で効率を計測できます。");
        map.put("hopperNoItemCost", "ホッパーがアイテムを吸っても元のアイテムが減らないモードにします。");
        map.put("huskSpawningInTemples", "砂漠の寺院内でハスクがスポーンするようにします。");
        map.put("impendingDoomTakeDamage", "特定の条件下での落下・衝撃ダメージ計算を有効にします。");
        map.put("instantFallAnvil", "金床や砂などの落下ブロックが遅延なく瞬時に着地するようにします。");
        map.put("interactionUpdates", "プレイヤーのブロック操作時に周囲へブロック更新を伝えるかどうかを制御します。");
        map.put("itemEntitySkipMovementDisabled", "ドロップアイテムの移動スキップ最適化を無効にし、水流や氷上での挙動を安定させます。");
        map.put("lagFreeSpawning", "Mobスポーン判定のアルゴリズムを最適化してサーバー負荷を軽減します。");
        map.put("leadFix", "リードが距離やチャンク読み込みで不自然に切れる不具合を修正します。");
        map.put("lightUpdates", "光源アップデート（ライティング更新）の有効・無効を切り替えます。");
        map.put("lightningKillsDropsFix", "雷に打たれたMobのドロップアイテムが落雷の炎で消滅しないようにします。");
        map.put("liquidDamageDisabled", "水や溶岩によるブロックの破壊・アイテム化を無効にします。");
        map.put("maxEntityCollisions", "1つのエンティティが1ティックに処理する最大衝突回数を制限し、密集時のラグを防ぎます。");
        map.put("microTiming", "TIS Additionのマイクロタイミング計測・可視化ロガーを有効にします。");
        map.put("miningGhostBlocksFix", "採掘速度が速すぎるときに発生するゴーストブロックを防ぎます。");
        map.put("missingTools", "ガラスやピストン等の特定ブロックに対する適正ツール判定を補完します。");
        map.put("mobcapMultiplier", "全体のモブキャップに掛ける倍率を設定します。");
        map.put("movableAmethyst", "アメジストの芽生えたブロックをピストンで押して動かせるようにします。");
        map.put("movableBlockEntities", "チェスト・かまど・ホッパー・ビーコンなどのブロックエンティティをピストンで押せるようにします。");
        map.put("netherMaps", "ネザーでも地図が正常に地形を描画するようにします。");
        map.put("noFeatherFallingTrampling", "落下耐性エンチャント付きのブーツを履いていれば耕地を踏み荒らさないようにします。");
        map.put("obsidianPlatformBreakLimit", "エンドの黒曜石プラットフォーム再生成によるブロック破壊範囲を制限します。");
        map.put("onePlayerSleeping", "マルチプレイ時、1人がベッドで寝るだけで朝にできるようにします。");
        map.put("opPlayerNoCheat", "OP権限を持つプレイヤーがクリエイティブやコマンドを誤用しないよう制限します。");
        map.put("optimizedFastEntityMovement", "高速移動するエンティティの当たり判定計算を高速化します。");
        map.put("optimizedTNT", "TNTの爆発計算を最適化し、大量起爆時のサーバーラグを劇的に軽減します。");
        map.put("overlayRenderer", "クライアント側の各種デバッグ・情報オーバーレイ描画を有効にします。");
    }

    private static void loadChunk2(Map<String, String> map) {
        map.put("persistentParrots", "プレイヤーがジャンプしたり段差を降りても肩に乗ったオウムが離れないようにします。");
        map.put("piglinsSpawningInBastions", "砦の遺跡内でピグリンが自然スポーンし続けるようにします。");
        map.put("placementRotationFix", "高速移動しながらブロックを連続設置した際の向きずれを修正します。");
        map.put("poiUpdates", "職業ブロックやベッドなどのPOIの更新処理をオン・オフします。");
        map.put("portalCaching", "ネザーポータルの検索結果をキャッシュし、ポータル移動時のラグを軽減します。");
        map.put("portalCreativeDelay", "クリエイティブモードでネザーポータルに入る際の待機時間を設定します。");
        map.put("portalSuffocationFix", "ネザーポータル移動時に壁の中に埋まって窒息ダメージを受ける不具合を防ぎます。");
        map.put("pushLimit", "ピストンが一度に押せるブロックの最大数を変更します（デフォルト: 12）。");
        map.put("quasiConnectivity", "ピストンやドロッパー等の準接続の有効・無効を切り替えます。");
        map.put("railPowerLimit", "パワードレール・アクティベーターレールに動力信号が伝わる最大距離を変更します（デフォルト: 9）。");
        map.put("redstoneDustRandomUpdateOrder", "レッドストーンダストの更新順序のランダム性を制御します。");
        map.put("renewableBamboo", "パンダや竹の再生産に関する挙動を調整します。");
        map.put("renewableCoral", "サンゴブロックやサンゴファンを骨粉等で再生産できるようにします。");
        map.put("renewableDeepslate", "溶岩と水の接触などにより深層岩を生成・再生産できるようにします。");
        map.put("renewableSand", "ハスクが砂をドロップするなど、砂を再生産可能にします。");
        map.put("renewableSoulSand", "ソウルサンドを再生産可能にします。");
        map.put("renewableSponges", "ガーディアンが雷に打たれるとエルダーガーディアンに変化し、スポンジを再生産できるようにします。");
        map.put("repeaterHalfDelay", "レッドストーンリピーターの遅延を半減させます。");
        map.put("rotatorBlock", "特定のブロック配置や操作で隣接ブロックを回転させられるようにします。");
        map.put("safePointedDripstone", "鍾乳石による落下ダメージや破壊挙動を安全化します。");
        map.put("sandDuper", "エンドポータルを利用した砂・コンクリートパウダー複製を有効にします。");
        map.put("savePlayerActions", "サーバー再起動後も /player で召喚したボットプレイヤーの行動を記憶・復元します。");
        map.put("sculkSensorRange", "スカルクセンサーが振動を検知する半径距離を設定します（デフォルト: 8）。");
        map.put("sendPlayerDeathLocation", "プレイヤーが死亡した際、チャット欄に死亡座標を自動送信します。");
        map.put("serverRestart", "サーバー再起動コマンドや自動再起動機能を有効にします。");
        map.put("setAnvilExperienceConsumptionLimit", "金床で消費される経験値レベルの上限を設定します（-1でバニラ通り）。");
        map.put("shulkerBoxStackable", "空のシュルカーボックスを最大64個までスタックできるようにします（ホッパー等の挙動は変わりません）。");
        map.put("shulkerGolem", "シュルカーをゴーレムのようにクラフト・召喚できるようにします。");
        map.put("shulkerSpawningInEndCities", "エンドシティ内でシュルカーが自然スポーンし続けるようにします。");
        map.put("silverFishDropGravel", "シルバーフィッシュが石から出た際、砂利をドロップするようにします。");
        map.put("simpleInGameCalculator", "チャット欄に数式を入力するだけで計算結果を表示できるようにします。");
        map.put("simulationDistance", "サーバーのシミュレーション距離を動的に変更します。");
        map.put("smoothClientAnimations", "ティック速度変更時にクライアント側のアニメーションを滑らかに補間します。");
        map.put("sneakInvisibility", "スニーク中に敵対Mobからの感知範囲を大幅に狭めます。");
        map.put("softNetherite", "ネザライトブロックの挙動や採掘特性を調整します。");
        map.put("stackableShulkerBoxes", "中身が入った状態でもシュルカーボックスをスタックできるようにします。");
        map.put("structureBlockLimit", "ストラクチャーブロックで保存・読み込みできる1辺の最大サイズを変更します（デフォルト: 48）。");
        map.put("structureBlockOutline", "ストラクチャーブロックの範囲枠線の表示距離を拡張します。");
        map.put("summonNaturalLightning", "/summon lightning_bolt で召喚した雷でも帯電クリーパー化等の自然現象が起きるようにします。");
        map.put("superSecretSetting", "実験的な隠し機能を有効にします。");
        map.put("syncServerMsptMetricsData", "クライアント側のデバッグ画面にサーバーのMSPT詳細グラフを同期表示します。");
        map.put("tickProfiler", "サーバーのティック処理時間を詳細に計測・出力します。");
        map.put("tntDoNotUpdate", "設置されたTNTが隣接ブロックの更新で即座に着火しないようにします。");
        map.put("tntDuping", "ピストンとスライムブロックを使ったTNT複製挙動を有効にします。");
        map.put("tntPrimerMomentumRemoved", "着火したTNTのランダムな横方向への跳ね飛びをなくし、真下に落ちるようにします。");
        map.put("tntRandomRange", "TNT爆発のランダム性を固定化し、実験の再現性を高めます。");
        map.put("totallyNoBlockUpdate", "すべてのブロック更新を完全に停止します。");
        map.put("turtleEggTrampling", "カメの卵の踏みつけ破壊の有効・無効を切り替えます。");
        map.put("unloadedEntityFix", "未読み込みチャンク境界付近でのエンティティ消失・重複不具合を修正します。");
        map.put("updateSuppressionBlock", "アップデートサプレッサー用のブロック挙動を有効にします。");
        map.put("updateSuppressionCrashFix", "アップデートサプレッション発生時にサーバーがクラッシュするのを防ぎます。");
        map.put("viewDistance", "サーバーの描画距離を動的に変更します。");
        map.put("villagerAutoTrader", "村人がドロップされたアイテムを自動で拾って取引を行うようにします。");
        map.put("villagerTargetingFix", "ゾンビ等が村人をターゲットする際の経路探索不具合を修正します。");
    }

    private static void loadChunk3(Map<String, String> map) {
        map.put("voidTrade", "ディメンション移動を利用した無限交易を有効にします。");
        map.put("xpNoCooldown", "プレイヤーが経験値オーブを回収する際のクールダウンをなくし、瞬時に全回収します。");
        map.put("yeetUpdateSuppressionCrash", "更新抑制による例外エラーを完全に握りつぶしてサーバー稼働を継続させます。");
    }

    private static void loadChunk4(Map<String, String> map) {}
    private static void loadChunk5(Map<String, String> map) {}
    private static void loadChunk6(Map<String, String> map) {}
    private static void loadChunk7(Map<String, String> map) {}
    private static void loadChunk8(Map<String, String> map) {}
    private static void loadChunk9(Map<String, String> map) {}
}
```[cite: 2]

もし「この特定のルール名（英語のまま残っているもの）の説明文も日本語にしてほしい」というものがあれば、ルール名をそのまま送っていただければ個別に追加します。
