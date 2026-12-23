package com.timi2506.minecrafttouchbar.client.gui;

import com.mojang.blaze3d.platform.NativeImage;
import com.timi2506.minecrafttouchbar.client.touchbar.ItemTextureResolver;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Loads, downsamples, caches, and draws mod icons across MC 26.2-26.4.1 using NativeImage + fill().
 */
public final class ModIconCache {
    private static final Map<String, Optional<int[]>> ICON_CACHE = new ConcurrentHashMap<>();

    private ModIconCache() {
    }

    public static void drawModIcon(GuiGraphicsExtractor extractor, Font font, int x, int y, int size,
                                   String modId, String modName, ItemStack fallbackItem, byte[] fallbackPng) {
        int[] pixels = getOrLoadPixels(modId, size, fallbackItem, fallbackPng);
        if (pixels != null && pixels.length == size * size) {
            for (int py = 0; py < size; py++) {
                int rowOffset = py * size;
                for (int px = 0; px < size; px++) {
                    int argb = pixels[rowOffset + px];
                    if (((argb >>> 24) & 0xFF) > 16) {
                        extractor.fill(x + px, y + py, x + px + 1, y + py + 1, argb);
                    }
                }
            }
            return;
        }

        // Crisp monogram fallback when no mod icon or item sprite is available
        TouchBarUi.drawBox(extractor, x, y, size, size,
                TouchBarUi.withAlpha(TouchBarUi.ACCENT, 0.22f),
                TouchBarUi.withAlpha(TouchBarUi.ACCENT, 0.55f));
        String letter = (modName != null && !modName.isBlank())
                ? modName.trim().substring(0, 1).toUpperCase()
                : "?";
        extractor.centeredText(font, letter, x + size / 2, y + Math.max(1, (size - 8) / 2), TouchBarUi.TEXT);
    }

    private static int[] getOrLoadPixels(String modId, int size, ItemStack fallbackItem, byte[] fallbackPng) {
        String key = (modId != null ? modId : "") + ":" + size;
        Optional<int[]> cached = ICON_CACHE.get(key);
        if (cached != null) {
            return cached.orElse(null);
        }
        int[] loaded = loadIconPixels(modId, size, fallbackItem, fallbackPng);
        ICON_CACHE.put(key, Optional.ofNullable(loaded));
        return loaded;
    }

    private static int[] loadIconPixels(String modId, int size, ItemStack fallbackItem, byte[] fallbackPng) {
        // 1. Fabric mod metadata icon
        if (modId != null && !modId.isEmpty()) {
            Optional<ModContainer> containerOpt = FabricLoader.getInstance().getModContainer(modId);
            if (containerOpt.isPresent()) {
                ModContainer container = containerOpt.get();
                Optional<String> iconPathOpt = container.getMetadata().getIconPath(size * 4);
                if (iconPathOpt.isPresent()) {
                    Optional<Path> pathOpt = container.findPath(iconPathOpt.get());
                    if (pathOpt.isPresent()) {
                        try (InputStream is = Files.newInputStream(pathOpt.get());
                             NativeImage img = NativeImage.read(is)) {
                            return downsample(img, size);
                        } catch (Throwable ignored) {
                        }
                    }
                }
            }
        }

        // 2. Fallback PNG bytes from plugin control
        if (fallbackPng != null && fallbackPng.length > 0) {
            try (NativeImage img = NativeImage.read(fallbackPng)) {
                return downsample(img, size);
            } catch (Throwable ignored) {
            }
        }

        // 3. Fallback ItemStack sprite
        if (fallbackItem != null && !fallbackItem.isEmpty()) {
            try {
                byte[] png = ItemTextureResolver.getItemTexture(fallbackItem);
                if (png != null && png.length > 0) {
                    try (NativeImage img = NativeImage.read(png)) {
                        return downsample(img, size);
                    }
                }
            } catch (Throwable ignored) {
            }
        }

        return null;
    }

    private static int[] downsample(NativeImage img, int size) {
        int srcW = img.getWidth();
        int srcH = img.getHeight();
        if (srcW <= 0 || srcH <= 0) {
            return null;
        }
        int[] out = new int[size * size];
        for (int dy = 0; dy < size; dy++) {
            int sy0 = (dy * srcH) / size;
            int sy1 = Math.max(sy0 + 1, ((dy + 1) * srcH) / size);
            for (int dx = 0; dx < size; dx++) {
                int sx0 = (dx * srcW) / size;
                int sx1 = Math.max(sx0 + 1, ((dx + 1) * srcW) / size);

                long sumA = 0, sumR = 0, sumG = 0, sumB = 0;
                int count = 0;
                for (int sy = sy0; sy < sy1 && sy < srcH; sy++) {
                    for (int sx = sx0; sx < sx1 && sx < srcW; sx++) {
                        int argb = img.getPixel(sx, sy);
                        int a = (argb >>> 24) & 0xFF;
                        sumA += a;
                        sumR += (long) ((argb >>> 16) & 0xFF) * a;
                        sumG += (long) ((argb >>> 8) & 0xFF) * a;
                        sumB += (long) (argb & 0xFF) * a;
                        count++;
                    }
                }
                if (count == 0 || sumA == 0) {
                    out[dy * size + dx] = 0;
                } else {
                    int a = (int) Math.min(255, sumA / count);
                    int r = (int) Math.min(255, sumR / sumA);
                    int g = (int) Math.min(255, sumG / sumA);
                    int b = (int) Math.min(255, sumB / sumA);
                    out[dy * size + dx] = (a << 24) | (r << 16) | (g << 8) | b;
                }
            }
        }
        return out;
    }
}
