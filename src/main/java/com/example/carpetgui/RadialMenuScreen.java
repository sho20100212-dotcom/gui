package com.example.carpetgui;

import com.mojang.blaze3d.systems.RenderSystem;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.ShaderProgramKeys;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.BuiltBuffer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import org.joml.Matrix4f;
import org.lwjgl.glfw.GLFW;

/**
 * 指定キー長押しで開くガラス風ラジアルメニュー（円形メニュー）。
 * 既存の CarpetGuiScreen のテーマ設定（ガラス透明度・枠線透明度・ガラス感・言語）に連動します。
 */
public class RadialMenuScreen extends Screen {

    private final KeyBinding holdKey;
    private final long openNanos;
    private int hoveredIndex = -1;
    private boolean actionExecuted = false;
    private boolean wasKeyDownOnOpen = true;
    private final float[] hoverAnim = new float[8];
    private long lastFrameNanos;

    public RadialMenuScreen(KeyBinding holdKey) {
        super(Text.literal("Carpet GUI Radial"));
        this.holdKey = holdKey;
        this.openNanos = System.nanoTime();
        this.lastFrameNanos = this.openNanos;
    }

    @Override
    protected void init() {
        super.init();
        this.wasKeyDownOnOpen = isHoldKeyDown();
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        // バニラの重い背景ぼかしを避け、自前の薄いビネットでガラス感を際立たせる
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        if (this.client == null) return;

        long now = System.nanoTime();
        float dt = Math.min(0.05f, Math.max(0.001f, (now - this.lastFrameNanos) / 1_000_000_000.0f));
        this.lastFrameNanos = now;

        // キーが離されたら即実行して閉じる
        if (!this.actionExecuted && this.wasKeyDownOnOpen && !isHoldKeyDown()) {
            executeAndClose(this.hoveredIndex);
            return;
        }
        if (!this.wasKeyDownOnOpen && isHoldKeyDown()) {
            this.wasKeyDownOnOpen = true;
        }

        float openT = Math.min(1.0f, (now - this.openNanos) / 140_000_000.0f);
        float ease = 1.0f - (float) Math.pow(1.0f - openT, 3.0);
        float scale = 0.84f + 0.16f * ease;

        // テーマ設定を CarpetGuiScreen から反映
        float glassAlphaScale = clamp(CarpetGuiScreen.uiGlassOpacity, 0.25f, 1.60f);
        float borderAlphaScale = clamp(CarpetGuiScreen.uiBorderOpacity, 0.0f, 1.60f);
        float glassFeel = clamp(CarpetGuiScreen.uiGlassFeel, 0.0f, 1.0f);
        boolean en = CarpetGuiScreen.isEn();

        int cx = this.width / 2;
        int cy = this.height / 2;
        float baseInnerR = 46.0f * scale;
        float baseOuterR = 122.0f * scale;
        float cancelR = 42.0f * scale;

        // マウス位置からセクター判定
        double dx = mouseX - cx;
        double dy = mouseY - cy;
        double dist = Math.hypot(dx, dy);
        int count = 8;
        float sectorSpan = (float) (Math.PI * 2.0 / count);

        if (dist > cancelR) {
            // 真上 (-PI/2) を 0 番にして時計回りに 0..7
            double angle = Math.atan2(dy, dx) + Math.PI / 2.0 + sectorSpan / 2.0;
            if (angle < 0) angle += Math.PI * 2.0;
            this.hoveredIndex = ((int) (angle / sectorSpan)) % count;
        } else {
            this.hoveredIndex = -1;
        }

        // ホバーアニメーション更新
        for (int i = 0; i < count; i++) {
            float target = (i == this.hoveredIndex) ? 1.0f : 0.0f;
            float speed = (target > this.hoverAnim[i]) ? 16.0f : 11.0f;
            this.hoverAnim[i] += (target - this.hoverAnim[i]) * Math.min(1.0f, dt * speed);
        }

        // 画面全体をうっすら暗くする
        int dimAlpha = Math.round(92 * ease);
        context.fill(0, 0, this.width, this.height, (dimAlpha << 24));

        Matrix4f mat = context.getMatrices().peek().getPositionMatrix();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.setShader(ShaderProgramKeys.POSITION_COLOR);

        // 外側うっすらグローリング
        float glowOuter = baseOuterR + 10.0f * scale;
        drawRingSector(mat, cx, cy, baseOuterR - 1.0f, glowOuter, 0.0f, (float) (Math.PI * 2.0), 64,
                0.78f, 0.88f, 1.0f, 0.06f * ease * borderAlphaScale,
                0.78f, 0.88f, 1.0f, 0.0f);

        float gapRad = 0.032f;
        boolean frozen = isTickFrozen();
        boolean hasBot = hasLastBot();

        // 8セクター描画
        for (int i = 0; i < count; i++) {
            float h = this.hoverAnim[i];
            float startA = (float) (-Math.PI / 2.0) + i * sectorSpan - sectorSpan / 2.0f + gapRad;
            float endA = (float) (-Math.PI / 2.0) + i * sectorSpan + sectorSpan / 2.0f - gapRad;
            float innerR = baseInnerR + h * 1.5f;
            float outerR = baseOuterR + h * 9.0f;

            // アクティブ状態に応じた色合い
            boolean activeTint = (i == 1 && frozen) || (i == 4 && SubchunkBorderRenderer.mode == 1) || (i == 5 && SubchunkBorderRenderer.throughBlocks);
            float baseR = activeTint ? 0.24f : 0.10f;
            float baseG = activeTint ? 0.48f : 0.13f;
            float baseB = activeTint ? 0.78f : 0.20f;

            if (i >= 6 && !hasBot) {
                baseR = 0.12f;
                baseG = 0.12f;
                baseB = 0.14f;
            }

            float inAlpha = clamp((0.36f + 0.18f * h) * glassAlphaScale * ease, 0.0f, 0.88f);
            float outAlpha = clamp((0.46f + 0.22f * h) * glassAlphaScale * ease, 0.0f, 0.92f);

            // ガラス本体
            drawRingSector(mat, cx, cy, innerR, outerR, startA, endA, 20,
                    baseR + 0.14f * h, baseG + 0.18f * h, baseB + 0.24f * h, inAlpha,
                    baseR + 0.24f * h, baseG + 0.30f * h, baseB + 0.40f * h, outAlpha);

            // 上面スペキュラ反射（ガラス感に連動）
            float specAlpha = (0.06f + 0.12f * glassFeel + 0.14f * h) * ease;
            drawRingSector(mat, cx, cy, outerR - 14.0f * scale, outerR - 1.5f, startA, endA, 20,
                    1.0f, 1.0f, 1.0f, 0.0f,
                    1.0f, 1.0f, 1.0f, clamp(specAlpha, 0.0f, 0.42f));

            // 外縁ハイライト線
            float rimAlpha = clamp((0.28f + 0.56f * h) * borderAlphaScale * ease, 0.0f, 0.95f);
            float rimR = h > 0.01f ? 0.78f : 0.90f;
            float rimG = h > 0.01f ? 0.92f : 0.95f;
            float rimB = 1.0f;
            if (rimAlpha > 0.005f) {
                drawArcStroke(mat, cx, cy, outerR - 1.6f, outerR, startA, endA, 20, rimR, rimG, rimB, rimAlpha);
                drawArcStroke(mat, cx, cy, innerR, innerR + 1.2f, startA, endA, 20, 1.0f, 1.0f, 1.0f, rimAlpha * 0.65f);
            }
        }

        // 中央のキャンセル / 情報コア（ガラス円）
        float coreFillAlpha = clamp(0.58f * glassAlphaScale * ease, 0.0f, 0.90f);
        drawCircleGradient(mat, cx, cy, cancelR, 40,
                0.13f, 0.16f, 0.24f, coreFillAlpha,
                0.08f, 0.10f, 0.16f, coreFillAlpha);
        float coreRimAlpha = clamp((0.36f + (this.hoveredIndex == -1 ? 0.22f : 0.0f)) * borderAlphaScale * ease, 0.0f, 0.92f);
        if (coreRimAlpha > 0.005f) {
            drawArcStroke(mat, cx, cy, cancelR - 1.4f, cancelR, 0.0f, (float) (Math.PI * 2.0), 48,
                    0.88f, 0.94f, 1.0f, coreRimAlpha);
        }

        RenderSystem.enableCull();
        RenderSystem.disableBlend();

        // ラベル描画
        int textAlpha = Math.round(255 * ease);
        if (textAlpha > 8) {
            for (int i = 0; i < count; i++) {
                float h = this.hoverAnim[i];
                float midA = (float) (-Math.PI / 2.0) + i * sectorSpan;
                float labelR = (baseInnerR + baseOuterR) * 0.5f + h * 4.5f;
                int lx = Math.round(cx + (float) Math.cos(midA) * labelR);
                int ly = Math.round(cy + (float) Math.sin(midA) * labelR);

                String title = getSlotShortLabel(i, en, frozen);
                String badge = getSlotSubBadge(i, en, frozen, hasBot);
                boolean dimmed = (i >= 6 && !hasBot);

                int mainColor = dimmed
                        ? ((textAlpha * 140 / 255) << 24) | 0x9CA3AF
                        : (textAlpha << 24) | (h > 0.3f ? 0xFFFFFF : 0xE5ECF6);
                int subColor = dimmed
                        ? ((textAlpha * 110 / 255) << 24) | 0x6B7280
                        : ((textAlpha * 205 / 255) << 24) | (h > 0.3f ? 0x93C5FD : 0xA8B6CC);

                int tw = this.textRenderer.getWidth(title);
                int sw = this.textRenderer.getWidth(badge);
                context.drawText(this.textRenderer, title, lx - tw / 2, ly - 7, mainColor, true);
                context.drawText(this.textRenderer, badge, lx - sw / 2, ly + 4, subColor, true);
            }

            // 中央コアのテキスト
            if (this.hoveredIndex >= 0) {
                String cTitle = getSlotShortLabel(this.hoveredIndex, en, frozen);
                String cSub = getSlotDetailLabel(this.hoveredIndex, en, frozen, hasBot);
                int cw = this.textRenderer.getWidth(cTitle);
                int csw = this.textRenderer.getWidth(cSub);
                context.drawText(this.textRenderer, cTitle, cx - cw / 2, cy - 8, (textAlpha << 24) | 0xFFFFFF, true);
                context.drawText(this.textRenderer, cSub, cx - csw / 2, cy + 4, ((textAlpha * 210 / 255) << 24) | 0x93C5FD, true);
            } else {
                String cTitle = en ? "Cancel" : "キャンセル";
                String cSub = en ? "Release to close" : "離して閉じる";
                int cw = this.textRenderer.getWidth(cTitle);
                int csw = this.textRenderer.getWidth(cSub);
                context.drawText(this.textRenderer, cTitle, cx - cw / 2, cy - 8, ((textAlpha * 210 / 255) << 24) | 0xCBD5E1, true);
                context.drawText(this.textRenderer, cSub, cx - csw / 2, cy + 4, ((textAlpha * 165 / 255) << 24) | 0x94A3B8, true);
            }
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            executeAndClose(this.hoveredIndex);
            return true;
        }
        if (button == 1) {
            this.actionExecuted = true;
            close();
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean keyReleased(int keyCode, int scanCode, int modifiers) {
        InputUtil.Key bound = KeyBindingHelper.getBoundKeyOf(this.holdKey);
        if (bound.getCategory() == InputUtil.Type.KEYSYM && bound.getCode() == keyCode) {
            executeAndClose(this.hoveredIndex);
            return true;
        }
        return super.keyReleased(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            this.actionExecuted = true;
            close();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private boolean isHoldKeyDown() {
        if (this.client == null || this.client.getWindow() == null) return false;
        long handle = this.client.getWindow().getHandle();
        InputUtil.Key bound = KeyBindingHelper.getBoundKeyOf(this.holdKey);
        if (bound.getCategory() == InputUtil.Type.KEYSYM && bound.getCode() != GLFW.GLFW_KEY_UNKNOWN) {
            return GLFW.glfwGetKey(handle, bound.getCode()) == GLFW.GLFW_PRESS;
        }
        if (bound.getCategory() == InputUtil.Type.MOUSE) {
            return GLFW.glfwGetMouseButton(handle, bound.getCode()) == GLFW.GLFW_PRESS;
        }
        return false;
    }

    private void executeAndClose(int index) {
        if (this.actionExecuted) return;
        this.actionExecuted = true;
        MinecraftClient mc = this.client;
        if (mc == null) return;

        boolean en = CarpetGuiScreen.isEn();
        switch (index) {
            case 0 -> {
                mc.setScreen(new CarpetGuiScreen());
                return;
            }
            case 1 -> {
                if (isTickFrozen()) {
                    sendCommand(mc, "tick unfreeze");
                    actionBar(mc, en ? "Tick: Unfrozen" : "Tick: 再開");
                } else {
                    sendCommand(mc, "tick freeze");
                    actionBar(mc, en ? "Tick: Frozen" : "Tick: 停止");
                }
            }
            case 2 -> {
                sendCommand(mc, "tick step 1");
                actionBar(mc, en ? "Tick: Step +1" : "Tick: +1 進める");
            }
            case 3 -> {
                sendCommand(mc, "tick rate 20");
                actionBar(mc, en ? "Tick Rate: 20" : "Tick速度: 20");
            }
            case 4 -> {
                SubchunkBorderRenderer.mode = (SubchunkBorderRenderer.mode + 1) % 3;
                String modeLabel = switch (SubchunkBorderRenderer.mode) {
                    case 0 -> en ? "F3+G" : "F3+G連動";
                    case 1 -> en ? "Always ON" : "常時ON";
                    default -> en ? "OFF" : "OFF";
                };
                actionBar(mc, (en ? "Subchunk Border: " : "サブチャンク枠: ") + modeLabel);
            }
            case 5 -> {
                SubchunkBorderRenderer.throughBlocks = !SubchunkBorderRenderer.throughBlocks;
                actionBar(mc, (en ? "Through Blocks: " : "壁越し表示: ")
                        + (SubchunkBorderRenderer.throughBlocks ? "ON" : "OFF"));
            }
            case 6 -> {
                if (hasLastBot()) {
                    String name = CarpetGuiScreen.lastBotName.trim();
                    sendCommand(mc, "player " + name + " spawn");
                    actionBar(mc, (en ? "Spawn: " : "Spawn: ") + name);
                } else {
                    actionBar(mc, en ? "No recent bot" : "直近のボット履歴なし");
                }
            }
            case 7 -> {
                if (hasLastBot()) {
                    String name = CarpetGuiScreen.lastBotName.trim();
                    sendCommand(mc, "player " + name + " kill");
                    actionBar(mc, (en ? "Kill: " : "Kill: ") + name);
                } else {
                    actionBar(mc, en ? "No recent bot" : "直近のボット履歴なし");
                }
            }
            default -> {
                // キャンセル
            }
        }
        mc.setScreen(null);
    }

    private void sendCommand(MinecraftClient mc, String cmd) {
        if (mc.player != null && mc.player.networkHandler != null) {
            mc.player.networkHandler.sendChatCommand(cmd);
        }
    }

    private void actionBar(MinecraftClient mc, String message) {
        if (mc.player != null) {
            mc.player.sendMessage(Text.literal(message), true);
        }
    }

    private boolean isTickFrozen() {
        if (this.client == null || this.client.world == null) return false;
        return this.client.world.getTickManager().isFrozen();
    }

    private boolean hasLastBot() {
        return CarpetGuiScreen.lastBotName != null && !CarpetGuiScreen.lastBotName.trim().isEmpty();
    }

    private String getSlotShortLabel(int i, boolean en, boolean frozen) {
        return switch (i) {
            case 0 -> "GUI";
            case 1 -> frozen ? (en ? "Resume" : "再開") : (en ? "Freeze" : "停止");
            case 2 -> "Step +1";
            case 3 -> "Rate 20";
            case 4 -> en ? "Border" : "枠表示";
            case 5 -> en ? "X-Ray" : "壁越し";
            case 6 -> "Spawn";
            case 7 -> "Kill";
            default -> "";
        };
    }

    private String getSlotSubBadge(int i, boolean en, boolean frozen, boolean hasBot) {
        return switch (i) {
            case 0 -> en ? "Open" : "開く";
            case 1 -> frozen ? "FROZEN" : "RUN";
            case 2 -> "Tick";
            case 3 -> "Reset";
            case 4 -> switch (SubchunkBorderRenderer.mode) {
                case 0 -> "F3+G";
                case 1 -> "ON";
                default -> "OFF";
            };
            case 5 -> SubchunkBorderRenderer.throughBlocks ? "ON" : "OFF";
            case 6, 7 -> {
                if (!hasBot) yield en ? "None" : "なし";
                String n = CarpetGuiScreen.lastBotName.trim();
                yield n.length() > 7 ? n.substring(0, 6) + ".." : n;
            }
            default -> "";
        };
    }

    private String getSlotDetailLabel(int i, boolean en, boolean frozen, boolean hasBot) {
        return switch (i) {
            case 0 -> "Carpet GUI";
            case 1 -> frozen ? "/tick unfreeze" : "/tick freeze";
            case 2 -> "/tick step 1";
            case 3 -> "/tick rate 20";
            case 4 -> en ? "Cycle mode" : "モード切替";
            case 5 -> en ? "Toggle" : "ON/OFF";
            case 6 -> hasBot ? CarpetGuiScreen.lastBotName.trim() : (en ? "No bot" : "履歴なし");
            case 7 -> hasBot ? CarpetGuiScreen.lastBotName.trim() : (en ? "No bot" : "履歴なし");
            default -> "";
        };
    }

    private static float clamp(float v, float min, float max) {
        return Math.max(min, Math.min(max, v));
    }

    private static void drawRingSector(Matrix4f mat, float cx, float cy,
                                       float innerR, float outerR,
                                       float startA, float endA, int segments,
                                       float inR, float inG, float inB, float inA,
                                       float outR, float outG, float outB, float outA) {
        BufferBuilder buf = Tessellator.getInstance().begin(VertexFormat.DrawMode.TRIANGLES, VertexFormats.POSITION_COLOR);
        for (int s = 0; s < segments; s++) {
            float a0 = startA + (endA - startA) * (s / (float) segments);
            float a1 = startA + (endA - startA) * ((s + 1) / (float) segments);
            float c0 = (float) Math.cos(a0);
            float s0 = (float) Math.sin(a0);
            float c1 = (float) Math.cos(a1);
            float s1 = (float) Math.sin(a1);

            float ix0 = cx + c0 * innerR;
            float iy0 = cy + s0 * innerR;
            float ox0 = cx + c0 * outerR;
            float oy0 = cy + s0 * outerR;
            float ix1 = cx + c1 * innerR;
            float iy1 = cy + s1 * innerR;
            float ox1 = cx + c1 * outerR;
            float oy1 = cy + s1 * outerR;

            buf.vertex(mat, ix0, iy0, 0).color(inR, inG, inB, inA);
            buf.vertex(mat, ox0, oy0, 0).color(outR, outG, outB, outA);
            buf.vertex(mat, ox1, oy1, 0).color(outR, outG, outB, outA);

            buf.vertex(mat, ix0, iy0, 0).color(inR, inG, inB, inA);
            buf.vertex(mat, ox1, oy1, 0).color(outR, outG, outB, outA);
            buf.vertex(mat, ix1, iy1, 0).color(inR, inG, inB, inA);
        }
        BuiltBuffer built = buf.endNullable();
        if (built != null) {
            BufferRenderer.drawWithGlobalProgram(built);
        }
    }

    private static void drawArcStroke(Matrix4f mat, float cx, float cy,
                                      float rInner, float rOuter,
                                      float startA, float endA, int segments,
                                      float r, float g, float b, float a) {
        drawRingSector(mat, cx, cy, rInner, rOuter, startA, endA, segments, r, g, b, a, r, g, b, a);
    }

    private static void drawCircleGradient(Matrix4f mat, float cx, float cy, float radius, int segments,
                                           float cR, float cG, float cB, float cA,
                                           float eR, float eG, float eB, float eA) {
        BufferBuilder buf = Tessellator.getInstance().begin(VertexFormat.DrawMode.TRIANGLES, VertexFormats.POSITION_COLOR);
        for (int s = 0; s < segments; s++) {
            float a0 = (float) (Math.PI * 2.0 * s / segments);
            float a1 = (float) (Math.PI * 2.0 * (s + 1) / segments);
            buf.vertex(mat, cx, cy, 0).color(cR, cG, cB, cA);
            buf.vertex(mat, cx + (float) Math.cos(a0) * radius, cy + (float) Math.sin(a0) * radius, 0).color(eR, eG, eB, eA);
            buf.vertex(mat, cx + (float) Math.cos(a1) * radius, cy + (float) Math.sin(a1) * radius, 0).color(eR, eG, eB, eA);
        }
        BuiltBuffer built = buf.endNullable();
        if (built != null) {
            BufferRenderer.drawWithGlobalProgram(built);
        }
    }
}
