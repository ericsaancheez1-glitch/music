package com.faypond.music;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.text.Normalizer;
import java.util.Locale;

@Mod.EventBusSubscriber(modid = "faypondmusic", value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public class Title {
    private static final ResourceLocation LOGO = new ResourceLocation("faypondmusic", "textures/gui/faypond.png");
    private static final ResourceLocation AMBAR = new ResourceLocation("faypondmusic", "textures/gui/ambar.png");
    private static final int AW = 905, AH = 474;
    private static final int W = 768, H = 429;
    private static final float START = 100, END = 220; // ticks: segundo 5 al 11
    private static String text = "";
    private static int t;

    static void start(String s) { text = s.trim(); t = 0; }
    static void clear() { text = ""; }
    static void tick() { if (!text.isEmpty() && ++t > END) clear(); }

    @SubscribeEvent
    public static void register(RegisterGuiOverlaysEvent e) {
        e.registerAboveAll("title", (gui, g, partial, sw, sh) -> render(g, t + partial, sw, sh));
    }

    private static void render(GuiGraphics g, float time, int sw, int sh) {
        if (text.isEmpty() || time < START || time > END) return;
        float a = Mth.clamp(Math.min((time - START) / 20f, (END - time) / 20f), 0.02f, 1f);
        float pulse = 0.5f + 0.5f * Mth.sin(time * 0.15f);
        g.pose().pushPose();
        g.pose().translate(sw / 2f, sh * 0.3f + Mth.sin(time * 0.08f) * 6f, 0); // levitación
        RenderSystem.enableBlend();
        String key = Normalizer.normalize(text, Normalizer.Form.NFD).replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT).replaceAll("\\s+", " ").replace("reino", "reyno");
        if (key.equals("faypond ciudad del nexo")) {
            image(g, LOGO, W, H, sw, a, pulse);
        } else if (key.equals("ambar reyno de las arenas")) {
            image(g, AMBAR, AW, AH, sw, a, pulse);
        } else {
            // estilo automatico: primera palabra grande en oro, el resto en piedra
            String[] parts = text.toUpperCase(Locale.ROOT).split("\\s+", 2);
            int mid = (int) (sh * 0.3f + Mth.sin(time * 0.08f) * 6f);
            blockText(g, parts[0], 6f, -12, 0xFFE97A, 0xF28A12, 0x964608, a, sw, mid);
            if (parts.length > 1) blockText(g, parts[1], 2.5f, 24, 0xF4F1E8, 0xC3BCAC, 0x6E675C, a, sw, mid);
        }
        g.setColor(1, 1, 1, 1);
        g.pose().popPose();
    }

    private static void image(GuiGraphics g, ResourceLocation tex, int tw, int th, int sw, float a, float pulse) {
        int w = (int) Math.min(sw * 0.6f, 320), h = w * th / tw;
        logo(g, tex, tw, th, w, h, a);
        RenderSystem.blendFunc(770, 1); // brillo aditivo
        logo(g, tex, tw, th, (int) (w * 1.04f), (int) (h * 1.04f), a * 0.25f * pulse);
        RenderSystem.defaultBlendFunc();
    }

    private static void logo(GuiGraphics g, ResourceLocation tex, int tw, int th, int w, int h, float a) {
        g.setColor(1, 1, 1, a);
        g.blit(tex, -w / 2, -h / 2, w, h, 0, 0, tw, th, tw, th);
    }

    private static void blockText(GuiGraphics g, String line, float size, int y, int top, int bottom, int side,
                                  float a, int sw, int mid) {
        var font = Minecraft.getInstance().font;
        var c = Component.literal(line).withStyle(s -> s.withBold(true));
        float scale = Math.min(size, sw * 0.85f / font.width(c));
        int x = -font.width(c) / 2, alpha = Math.max(4, (int) (a * 255)) << 24;
        g.pose().pushPose();
        g.pose().translate(0, y, 0);
        g.pose().scale(scale, scale, 1);
        for (float d = 2f; d >= 0; d -= 0.5f)          // borde oscuro
            for (int dx = -1; dx <= 1; dx++)
                for (int dy = -1; dy <= 1; dy++)
                    layer(g, c, x, dx * 0.7f, d + dy * 0.7f, alpha | 0x2D1408);
        for (float d = 2f; d > 0; d -= 0.25f) layer(g, c, x, 0, d, alpha | side); // relieve
        layer(g, c, x, 0, 0, alpha | bottom);
        g.enableScissor(0, 0, sw, mid + y);            // mitad superior mas clara
        layer(g, c, x, 0, 0, alpha | top);
        g.disableScissor();
        g.pose().popPose();
    }

    private static void layer(GuiGraphics g, Component c, int x, float dx, float dy, int color) {
        g.pose().pushPose();
        g.pose().translate(dx, dy, 0);
        g.drawString(Minecraft.getInstance().font, c, x, -4, color, false);
        g.pose().popPose();
    }
}
