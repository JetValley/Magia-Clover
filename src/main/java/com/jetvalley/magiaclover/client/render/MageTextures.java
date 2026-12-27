package com.jetvalley.magiaclover.client.render;

import com.jetvalley.magiaclover.MagiaClover;
import com.jetvalley.magiaclover.magic.BookType;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import java.io.InputStream;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Texturas de los magos errantes. Cada libro puede traer sus propias texturas hechas a mano
 * (textures/entity/mage/skin_<libro>_<nivel>.png, gear_..., glow_...). Si un libro nuevo no las tiene, se genera
 * al vuelo una túnica, sombrero y capa a partir de una plantilla en grises teñida con el color del libro
 * (BookType.color), de modo que un libro nuevo ya tiene magos sin crear ninguna skin.
 *
 * En la plantilla el canal alfa marca qué se tiñe: 254 = tela, 253 = ribetes, 252 = detalles, 251 = brillo; el resto no se toca.
 * Para probar el modo automático con un libro que sí tiene texturas: -Dmagiaclover.genericMage=baraja,rey_maldito
 */
public final class MageTextures {
    private static final Map<String, ResourceLocation> CACHE = new HashMap<>();
    private static final Set<String> FORCED = new HashSet<>();

    static {
        String f = System.getProperty("magiaclover.genericMage", "");
        for (String s : f.split(",")) {
            if (!s.isBlank()) {
                FORCED.add(s.trim().toLowerCase());
            }
        }
    }

    private MageTextures() {
    }

    private static ResourceLocation rl(String path) {
        return new ResourceLocation(MagiaClover.MODID, path);
    }

    /** kind: "skin", "gear" o "glow". */
    public static ResourceLocation get(String kind, BookType book, int tier) {
        return CACHE.computeIfAbsent(kind + "/" + book.key + "/" + tier, k -> {
            ResourceLocation own = rl("textures/entity/mage/" + kind + "_" + book.key + "_" + tier + ".png");
            var rm = Minecraft.getInstance().getResourceManager();
            if (!FORCED.contains(book.key) && rm.getResource(own).isPresent()) {
                return own;
            }
            try {
                return generate(kind, book, tier);
            } catch (Exception e) {
                com.mojang.logging.LogUtils.getLogger().warn("No se pudo generar la textura del mago {} {}", kind, book.key, e);
                return rl("textures/entity/mage/" + kind + "_generic_" + tier + ".png");
            }
        });
    }

    private static ResourceLocation generate(String kind, BookType book, int tier) throws Exception {
        ResourceLocation tpl = rl("textures/entity/mage/" + kind + "_generic_" + tier + ".png");
        NativeImage img;
        try (InputStream in = Minecraft.getInstance().getResourceManager().getResource(tpl).orElseThrow().open()) {
            img = NativeImage.read(in);
        }
        float[] c = {((book.color >> 16) & 255) / 255f, ((book.color >> 8) & 255) / 255f, (book.color & 255) / 255f};
        float[] hsv = rgbToHsv(c);
        float[] cloth = hsvToRgb(hsv[0], Math.min(1f, hsv[1] * 0.95f), Math.min(0.62f, hsv[2] * 0.62f));
        float[] trim = hsvToRgb(hsv[0], hsv[1] * 0.55f, 1f);
        float[] detail = hsvToRgb((hsv[0] + 0.45f) % 1f, Math.max(0.55f, hsv[1] * 0.8f), 0.95f);
        float[] glow = hsvToRgb(hsv[0], hsv[1] * 0.5f, 1f);
        for (int y = 0; y < img.getHeight(); y++) {
            for (int x = 0; x < img.getWidth(); x++) {
                int p = img.getPixelRGBA(x, y);
                int a = (p >>> 24) & 255;
                if (a < 250 || a > 254) {
                    continue;
                }
                float lum = (p & 255) / 200f;   // R de la plantilla: 200 = tono base
                float[] t = a >= 254 ? cloth : a == 253 ? trim : a == 252 ? detail : glow;
                float k = a == 251 ? 1f : lum;
                int r = Mth.clamp((int) (t[0] * k * 255f), 0, 255);
                int g = Mth.clamp((int) (t[1] * k * 255f), 0, 255);
                int b = Mth.clamp((int) (t[2] * k * 255f), 0, 255);
                img.setPixelRGBA(x, y, (255 << 24) | (b << 16) | (g << 8) | r);
            }
        }
        ResourceLocation out = rl("dyn/mage_" + kind + "_" + book.key + "_" + tier);
        Minecraft.getInstance().getTextureManager().register(out, new DynamicTexture(img));
        return out;
    }

    private static float[] rgbToHsv(float[] c) {
        float max = Math.max(c[0], Math.max(c[1], c[2])), min = Math.min(c[0], Math.min(c[1], c[2])), d = max - min;
        float h = 0;
        if (d > 1e-5) {
            if (max == c[0]) {
                h = ((c[1] - c[2]) / d) % 6f;
            } else if (max == c[1]) {
                h = (c[2] - c[0]) / d + 2f;
            } else {
                h = (c[0] - c[1]) / d + 4f;
            }
            h /= 6f;
            if (h < 0) {
                h += 1f;
            }
        }
        return new float[]{h, max <= 0 ? 0 : d / max, max};
    }

    private static float[] hsvToRgb(float h, float s, float v) {
        float c = v * s, x = c * (1 - Math.abs((h * 6f) % 2f - 1)), m = v - c;
        float r, g, b;
        int i = (int) (h * 6f) % 6;
        switch (i) {
            case 0 -> { r = c; g = x; b = 0; }
            case 1 -> { r = x; g = c; b = 0; }
            case 2 -> { r = 0; g = c; b = x; }
            case 3 -> { r = 0; g = x; b = c; }
            case 4 -> { r = x; g = 0; b = c; }
            default -> { r = c; g = 0; b = x; }
        }
        return new float[]{r + m, g + m, b + m};
    }
}
