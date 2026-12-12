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

    /** サブチャンク境界線の太さ倍率 */
    public static float lineWidth = 3.5f;

    /** 通常サブチャンク境界の色（1.21.11 風の濃い青） */
    public static int subchunkColor = 0xFF2848FF;

    /** 現在サブチャンク強調の色（明るいシアン） */
    public static int currentSubchunkColor = 0xFF00E5FF;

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

        float halfThick = Math.max(0.01f, lineWidth * 0.007f);
        float curHalfThick = Math.max(0.014f, (lineWidth + 1.0f) * 0.007f);

        Vec3d cam = context.camera().getPos();
        matrices.push();
        matrices.translate(-cam.x, -cam.y, -cam.z);
        MatrixStack.Entry entry = matrices.peek();

        RenderSystem.setShader(ShaderProgramKeys.POSITION_COLOR);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.depthMask(false);
        if (throughBlocks) {
            RenderSystem.disableDepthTest();
        } else {
            RenderSystem.enableDepthTest();
        }

        // 1. 太さのある3Dリボン（QUADS）で描画：RENDERTYPE_LINES と違い近接クリッピングで消えない
        BufferBuilder quadBuf = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_COLOR);
        for (int y = firstSubY; y <= maxY; y += 16) {
            if (highlightCurrentSubchunk && (y == curSubY || y == curSubY + 16)) {
                continue;
            }
            addHorizontalRectQuads(quadBuf, entry, startX, (float) y, startZ, endX, endZ, halfThick, subchunkColor);
        }
        if (mode == 1 && !vanillaChunkBorder) {
            addVerticalLineQuads(quadBuf, entry, startX, minY, maxY, startZ, halfThick, 0xFFFF3030);
            addVerticalLineQuads(quadBuf, entry, endX, minY, maxY, startZ, halfThick, 0xFFFF3030);
            addVerticalLineQuads(quadBuf, entry, endX, minY, maxY, endZ, halfThick, 0xFFFF3030);
            addVerticalLineQuads(quadBuf, entry, startX, minY, maxY, endZ, halfThick, 0xFFFF3030);
        }
        if (highlightCurrentSubchunk) {
            float y0 = (float) curSubY;
            float y1 = (float) (curSubY + 16);
            addHorizontalRectQuads(quadBuf, entry, startX, y0, startZ, endX, endZ, curHalfThick, currentSubchunkColor);
            addHorizontalRectQuads(quadBuf, entry, startX, y1, startZ, endX, endZ, curHalfThick, currentSubchunkColor);
            addVerticalLineQuads(quadBuf, entry, startX, y0, y1, startZ, curHalfThick, currentSubchunkColor);
            addVerticalLineQuads(quadBuf, entry, endX, y0, y1, startZ, curHalfThick, currentSubchunkColor);
            addVerticalLineQuads(quadBuf, entry, endX, y0, y1, endZ, curHalfThick, currentSubchunkColor);
            addVerticalLineQuads(quadBuf, entry, startX, y0, y1, endZ, curHalfThick, currentSubchunkColor);
        }
        BuiltBuffer builtQuads = quadBuf.endNullable();
        if (builtQuads != null) {
            BufferRenderer.drawWithGlobalProgram(builtQuads);
        }

        // 2. 遠距離でも線が途切れないよう 1px の DEBUG_LINES を重ねて描画
        BufferBuilder lineBuf = Tessellator.getInstance().begin(VertexFormat.DrawMode.DEBUG_LINES, VertexFormats.POSITION_COLOR);
        for (int y = firstSubY; y <= maxY; y += 16) {
            if (highlightCurrentSubchunk && (y == curSubY || y == curSubY + 16)) {
                continue;
            }
            addHorizontalRectLines(lineBuf, entry, startX, (float) y, startZ, endX, endZ, subchunkColor);
        }
        if (mode == 1 && !vanillaChunkBorder) {
            addDebugLine(lineBuf, entry, startX, minY, startZ, startX, maxY, startZ, 0xFFFF3030);
            addDebugLine(lineBuf, entry, endX, minY, startZ, endX, maxY, startZ, 0xFFFF3030);
            addDebugLine(lineBuf, entry, endX, minY, endZ, endX, maxY, endZ, 0xFFFF3030);
            addDebugLine(lineBuf, entry, startX, minY, endZ, startX, maxY, endZ, 0xFFFF3030);
        }
        if (highlightCurrentSubchunk) {
            float y0 = (float) curSubY;
            float y1 = (float) (curSubY + 16);
            addHorizontalRectLines(lineBuf, entry, startX, y0, startZ, endX, endZ, currentSubchunkColor);
            addHorizontalRectLines(lineBuf, entry, startX, y1, startZ, endX, endZ, currentSubchunkColor);
            addDebugLine(lineBuf, entry, startX, y0, startZ, startX, y1, startZ, currentSubchunkColor);
            addDebugLine(lineBuf, entry, endX, y0, startZ, endX, y1, startZ, currentSubchunkColor);
            addDebugLine(lineBuf, entry, endX, y0, endZ, endX, y1, endZ, currentSubchunkColor);
            addDebugLine(lineBuf, entry, startX, y0, endZ, startX, y1, endZ, currentSubchunkColor);
        }
        BuiltBuffer builtLines = lineBuf.endNullable();
        if (builtLines != null) {
            BufferRenderer.drawWithGlobalProgram(builtLines);
        }

        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
        matrices.pop();
    }

    private static void addHorizontalRectQuads(BufferBuilder buf, MatrixStack.Entry entry,
                                               float x0, float y, float z0, float x1, float z1,
                                               float t, int argb) {
        addXLineQuads(buf, entry, x0, x1, y, z0, t, argb);
        addXLineQuads(buf, entry, x0, x1, y, z1, t, argb);
        addZLineQuads(buf, entry, x0, y, z0, z1, t, argb);
        addZLineQuads(buf, entry, x1, y, z0, z1, t, argb);
    }

    private static void addXLineQuads(BufferBuilder buf, MatrixStack.Entry entry,
                                      float x0, float x1, float y, float z, float t, int argb) {
        int a = (argb >>> 24) & 0xFF, r = (argb >>> 16) & 0xFF, g = (argb >>> 8) & 0xFF, b = argb & 0xFF;
        buf.vertex(entry, x0, y - t, z).color(r, g, b, a);
        buf.vertex(entry, x1, y - t, z).color(r, g, b, a);
        buf.vertex(entry, x1, y + t, z).color(r, g, b, a);
        buf.vertex(entry, x0, y + t, z).color(r, g, b, a);

        buf.vertex(entry, x0, y, z - t).color(r, g, b, a);
        buf.vertex(entry, x1, y, z - t).color(r, g, b, a);
        buf.vertex(entry, x1, y, z + t).color(r, g, b, a);
        buf.vertex(entry, x0, y, z + t).color(r, g, b, a);
    }

    private static void addZLineQuads(BufferBuilder buf, MatrixStack.Entry entry,
                                      float x, float y, float z0, float z1, float t, int argb) {
        int a = (argb >>> 24) & 0xFF, r = (argb >>> 16) & 0xFF, g = (argb >>> 8) & 0xFF, b = argb & 0xFF;
        buf.vertex(entry, x, y - t, z0).color(r, g, b, a);
        buf.vertex(entry, x, y - t, z1).color(r, g, b, a);
        buf.vertex(entry, x, y + t, z1).color(r, g, b, a);
        buf.vertex(entry, x, y + t, z0).color(r, g, b, a);

        buf.vertex(entry, x - t, y, z0).color(r, g, b, a);
        buf.vertex(entry, x - t, y, z1).color(r, g, b, a);
        buf.vertex(entry, x + t, y, z1).color(r, g, b, a);
        buf.vertex(entry, x + t, y, z0).color(r, g, b, a);
    }

    private static void addVerticalLineQuads(BufferBuilder buf, MatrixStack.Entry entry,
                                             float x, float y0, float y1, float z, float t, int argb) {
        int a = (argb >>> 24) & 0xFF, r = (argb >>> 16) & 0xFF, g = (argb >>> 8) & 0xFF, b = argb & 0xFF;
        buf.vertex(entry, x - t, y0, z).color(r, g, b, a);
        buf.vertex(entry, x - t, y1, z).color(r, g, b, a);
        buf.vertex(entry, x + t, y1, z).color(r, g, b, a);
        buf.vertex(entry, x + t, y0, z).color(r, g, b, a);

        buf.vertex(entry, x, y0, z - t).color(r, g, b, a);
        buf.vertex(entry, x, y1, z - t).color(r, g, b, a);
        buf.vertex(entry, x, y1, z + t).color(r, g, b, a);
        buf.vertex(entry, x, y0, z + t).color(r, g, b, a);
    }

    private static void addHorizontalRectLines(BufferBuilder buf, MatrixStack.Entry entry,
                                               float x0, float y, float z0, float x1, float z1, int argb) {
        addDebugLine(buf, entry, x0, y, z0, x1, y, z0, argb);
        addDebugLine(buf, entry, x1, y, z0, x1, y, z1, argb);
        addDebugLine(buf, entry, x1, y, z1, x0, y, z1, argb);
        addDebugLine(buf, entry, x0, y, z1, x0, y, z0, argb);
    }

    private static void addDebugLine(BufferBuilder buf, MatrixStack.Entry entry,
                                     float x1, float y1, float z1,
                                     float x2, float y2, float z2,
                                     int argb) {
        int a = (argb >>> 24) & 0xFF, r = (argb >>> 16) & 0xFF, g = (argb >>> 8) & 0xFF, b = argb & 0xFF;
        buf.vertex(entry, x1, y1, z1).color(r, g, b, a);
        buf.vertex(entry, x2, y2, z2).color(r, g, b, a);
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
