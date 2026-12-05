package dev.yoru.client.gui;

import dev.yoru.client.YoruClient;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import net.minecraft.client.renderer.RenderPipelines;

/** Shared Geass loading presentation used by resource reloads and world loading. */
public final class YoruLoadingRenderer {
    private static final Identifier EYE = Identifier.fromNamespaceAndPath(YoruClient.ID, "textures/gui/geass_eye.png");
    private static final Identifier GLOW = Identifier.fromNamespaceAndPath(YoruClient.ID, "textures/gui/geass_eye_glow.png");

    private YoruLoadingRenderer() {}

    public static void drawBackground(GuiGraphicsExtractor g, long now) {
        int w = g.guiWidth(), h = g.guiHeight();
        g.fill(0, 0, w, h, 0xFF08020D);
        // Subtle crimson atmosphere; no vanilla panorama or Mojang branding.
        for (int i = 0; i < 24; i++) {
            float t = i / 23f;
            int y = (int)(h * t);
            int alpha = 8 + (int)(18 * (0.5 + 0.5 * Math.sin(now / 1300.0 + t * 4.0)));
            g.fill(0, y, w, y + Math.max(1, h / 180), (alpha << 24) | 0x00A01642);
        }
        int horizon = (int)(h * .78f);
        g.fill(0, horizon, w, horizon + 2, 0x40F01850);
    }

    public static void drawEye(GuiGraphicsExtractor g, long now, float sizeFactor) {
        drawEye(g, now, sizeFactor, true);
    }

    public static void drawEye(GuiGraphicsExtractor g, long now, float sizeFactor, boolean showLabel) {
        int w = g.guiWidth(), h = g.guiHeight();
        float fade = Math.max(0f, Math.min(1f, sizeFactor));
        float pulse = 1f + .025f * (float)Math.sin(now / 360.0);
        int eyeW = Math.max(32, Math.min((int)(w * .22f), 190));
        eyeW = (int)(eyeW * pulse);
        int eyeH = Math.max(20, eyeW * 378 / 600);
        int glowW = (int)(eyeW * 1.55f), glowH = (int)(eyeH * 1.55f);
        int cx = w / 2, cy = (int)(h * .39f);
        int tint = ((int)(255 * fade) << 24) | 0x00FFFFFF;
        g.blit(RenderPipelines.GUI_TEXTURED, GLOW, cx - glowW / 2, cy - glowH / 2,
                0f, 0f, glowW, glowH, 600, 378, 600, 378, tint);
        g.blit(RenderPipelines.GUI_TEXTURED, EYE, cx - eyeW / 2, cy - eyeH / 2,
                0f, 0f, eyeW, eyeH, 600, 378, 600, 378, tint);
        if (showLabel) {
            int labelColor = ((int)(255 * fade) << 24) | 0x00FF567A;
            g.centeredText(net.minecraft.client.Minecraft.getInstance().font, "YORU CLIENT",
                    cx, cy + eyeH / 2 + 26, labelColor);
        }
    }
}
