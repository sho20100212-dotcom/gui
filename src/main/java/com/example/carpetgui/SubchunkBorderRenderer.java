package com.example.carpetgui;

import com.mojang.blaze3d.systems.RenderSystem;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.ShaderProgramKeys;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.BuiltBuffer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.render.debug.DebugRenderer;
import net.minecraft.client.util.InputUtil;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Vec3d;
import org.lwjgl.glfw.GLFW;

import java.lang.reflect.Field;

/**
 * Minecraft 1.21.4 向けに 1.21.11 風のサブチャンク境界強調（16ブロックごとの太い青線＋現在サブチャンク強調）を描画するクライアント用レンダラー。
 * ClientModInitializer の onInitializeClient() 内で SubchunkBorderRenderer.register() を呼び出して使用します。
 */
public final class SubchunkBorderRenderer {

    /**
     * 0: F3+G に連動（デフォルト）
     * 1: 常時オン
     * 2: オフ
     */
    public static int mode = 0;

    /** true の場合、1.21.11 と同様にブロック越し（壁越し）にサブチャンク線を描画します。 */
    public static boolean throughBlocks = true;

    /** true の場合、プレイヤーが現在いる 16x16x16 サブチャンクの枠をシアン系で強調します。 */
    public static boolean highlightCurrentSubchunk = true;

    /** サブチャンク境界線の太さ（ピクセル相当） */
    public static float lineWidth = 3.5f;

    /** 通常サブチャンク境界の色（1.21.11 風の濃い青） */
    public static int subchunkColor = 0xFF2848FF;

    /** 現在サブチャンク強調の色（明るいシアン） */
    public static int currentSubchunkColor = 0xFF00E5FF;

    /** 近接時に片端がカメラ背後に回って線全体が消えるのを防ぐための分割長（ブロック単位） */
    private static final float SEGMENT_STEP = 0.5f;

    private static KeyBinding toggleModeKey;
    private static KeyBinding toggleThroughKey;
    private static Field showChunkBorderField;
    private static boolean fieldLookupDone = false;
    private static boolean registered = false;

    private SubchunkBorderRenderer() {}

    public static void register() {
        if (registered) return;
        registered = true;

        toggleModeKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.carpetgui.subchunk_mode",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_F8,
                "category.carpetgui.subchunk"
        ));

        toggleThroughKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.carpetgui.subchunk_through",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_UNKNOWN,
                "category.carpetgui.subchunk"
        ));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null) return;
            while (toggleModeKey.wasPressed()) {
                mode = (mode + 1) % 3;
                String label = switch (mode) {
                    case 0 -> "F3+G連動";
                    case 1 -> "常時オン";
                    default -> "オフ";
                };
                client.player.sendMessage(Text.literal("§b[Subchunk] §f表示モード: §e" + label), true);
            }
            while (toggleThroughKey.wasPressed()) {
                throughBlocks = !throughBlocks;
                client.player.sendMessage(Text.literal("§b[Subchunk] §f壁越し描画: " + (throughBlocks ? "§aON" : "§cOFF")), true);
            }
        });

        WorldRenderEvents.LAST.register(SubchunkBorderRenderer::onWorldRenderLast);
    }

    private static void onWorldRenderLast(WorldRenderContext context) {
        if (mode == 2) return;

        MinecraftClient client = MinecraftClient.getInstance();
        if (client.world == null || client.player == null) return;

        boolean vanillaChunkBorder = isVanillaChunkBorderEnabled(client);
        if (mode == 0 && !vanillaChunkBorder) return;

        MatrixStack matrices = context.matrixStack();
        if (matrices == null) return;

        PlayerEntity player = client.player;
        ChunkPos chunkPos = new ChunkPos(player.getBlockPos());
        float startX = chunkPos.getStartX();
        float startZ = chunkPos.getStartZ();
        float endX = startX + 16.0f;
        float endZ = startZ + 16.0f;

        int minY = client.world.getBottomY();
        int maxY = minY + client.world.getHeight();
        int firstSubY = Math.floorDiv(minY, 16) * 16;
        int curSubY = Math.floorDiv(player.getBlockY(), 16) * 16;

        Vec3d cam = context.camera().getPos();
        matrices.push();
        matrices.translate(-cam.x, -cam.y, -cam.z);
        MatrixStack.Entry entry = matrices.peek();

        RenderSystem.setShader(ShaderProgramKeys.RENDERTYPE_LINES);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.depthMask(false);
        if (throughBlocks) {
            RenderSystem.disableDepthTest();
        } else {
            RenderSystem.enableDepthTest();
        }

        // 1. 全サブチャンク境界（Y = 16ごと）の太い青線
        RenderSystem.lineWidth(lineWidth);
        BufferBuilder blueBuf = Tessellator.getInstance().begin(VertexFormat.DrawMode.LINES, VertexFormats.LINES);
        for (int y = firstSubY; y <= maxY; y += 16) {
            if (highlightCurrentSubchunk && (y == curSubY || y == curSubY + 16)) {
                continue;
            }
            addHorizontalRect(blueBuf, entry, startX, (float) y, startZ, endX, endZ, subchunkColor);
        }
        // 常時オンモードでバニラ F3+G がオフのときはチャンク四隅の赤線も補助描画
        if (mode == 1 && !vanillaChunkBorder) {
            addLine(blueBuf, entry, startX, minY, startZ, startX, maxY, startZ, 0xFFFF3030);
            addLine(blueBuf, entry, endX, minY, startZ, endX, maxY, startZ, 0xFFFF3030);
            addLine(blueBuf, entry, endX, minY, endZ, endX, maxY, endZ, 0xFFFF3030);
            addLine(blueBuf, entry, startX, minY, endZ, startX, maxY, endZ, 0xFFFF3030);
        }
        BuiltBuffer builtBlue = blueBuf.endNullable();
        if (builtBlue != null) {
            BufferRenderer.drawWithGlobalProgram(builtBlue);
        }

        // 2. プレイヤーがいる現在のサブチャンク（16x16x16）の強調枠
        if (highlightCurrentSubchunk) {
            RenderSystem.lineWidth(lineWidth + 1.0f);
            BufferBuilder curBuf = Tessellator.getInstance().begin(VertexFormat.DrawMode.LINES, VertexFormats.LINES);
            float y0 = (float) curSubY;
            float y1 = (float) (curSubY + 16);
            addHorizontalRect(curBuf, entry, startX, y0, startZ, endX, endZ, currentSubchunkColor);
            addHorizontalRect(curBuf, entry, startX, y1, startZ, endX, endZ, currentSubchunkColor);
            addLine(curBuf, entry, startX, y0, startZ, startX, y1, startZ, currentSubchunkColor);
            addLine(curBuf, entry, endX, y0, startZ, endX, y1, startZ, currentSubchunkColor);
            addLine(curBuf, entry, endX, y0, endZ, endX, y1, endZ, currentSubchunkColor);
            addLine(curBuf, entry, startX, y0, endZ, startX, y1, endZ, currentSubchunkColor);
            BuiltBuffer builtCur = curBuf.endNullable();
            if (builtCur != null) {
                BufferRenderer.drawWithGlobalProgram(builtCur);
            }
        }

        RenderSystem.lineWidth(1.0f);
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
        matrices.pop();
    }

    private static void addHorizontalRect(BufferBuilder buf, MatrixStack.Entry entry,
                                          float x0, float y, float z0, float x1, float z1, int argb) {
        addLine(buf, entry, x0, y, z0, x1, y, z0, argb);
        addLine(buf, entry, x1, y, z0, x1, y, z1, argb);
        addLine(buf, entry, x1, y, z1, x0, y, z1, argb);
        addLine(buf, entry, x0, y, z1, x0, y, z0, argb);
    }

    private static void addLine(BufferBuilder buf, MatrixStack.Entry entry,
                                float x1, float y1, float z1,
                                float x2, float y2, float z2,
                                int argb) {
        float dx = x2 - x1;
        float dy = y2 - y1;
        float dz = z2 - z1;
        float len = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (len < 1e-6f) return;
        float nx = dx / len;
        float ny = dy / len;
        float nz = dz / len;
        int a = (argb >>> 24) & 0xFF;
        int r = (argb >>> 16) & 0xFF;
        int g = (argb >>> 8) & 0xFF;
        int b = argb & 0xFF;

        int steps = Math.max(1, (int) Math.ceil(len / SEGMENT_STEP));
        for (int i = 0; i < steps; i++) {
            float t0 = (float) i / steps;
            float t1 = (float) (i + 1) / steps;
            float sx = x1 + dx * t0;
            float sy = y1 + dy * t0;
            float sz = z1 + dz * t0;
            float ex = x1 + dx * t1;
            float ey = y1 + dy * t1;
            float ez = z1 + dz * t1;
            buf.vertex(entry, sx, sy, sz).color(r, g, b, a).normal(entry, nx, ny, nz);
            buf.vertex(entry, ex, ey, ez).color(r, g, b, a).normal(entry, nx, ny, nz);
        }
    }

    private static boolean isVanillaChunkBorderEnabled(MinecraftClient client) {
        DebugRenderer dr = client.debugRenderer;
        if (dr == null) return false;
        if (!fieldLookupDone) {
            fieldLookupDone = true;
            try {
                Field f = DebugRenderer.class.getDeclaredField("showChunkBorder");
                f.setAccessible(true);
                showChunkBorderField = f;
            } catch (NoSuchFieldException ignored) {
                for (Field f : DebugRenderer.class.getDeclaredFields()) {
                    if (f.getType() == boolean.class) {
                        f.setAccessible(true);
                        showChunkBorderField = f;
                        break;
                    }
                }
            }
        }
        if (showChunkBorderField == null) return false;
        try {
            return showChunkBorderField.getBoolean(dr);
        } catch (IllegalAccessException e) {
            return false;
        }
    }
}
