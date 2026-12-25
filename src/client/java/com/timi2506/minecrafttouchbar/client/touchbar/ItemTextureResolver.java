package com.timi2506.minecrafttouchbar.client.touchbar;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.NativeImage;
import com.timi2506.minecrafttouchbar.client.liveactivity.PngEncoder;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.world.item.ItemStack;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public class ItemTextureResolver {
    private static final Map<String, byte[]> TEXTURE_CACHE = new ConcurrentHashMap<>();
    private static final List<String> PREFERRED_TEXTURE_KEYS = List.of(
            "layer0", "all", "front", "side", "top", "particle"
    );

    private static Object lastResourceManager = null;
    private static byte[] hudHeartCache = null;
    private static byte[] hudFoodCache = null;
    private static byte[] hudArmorCache = null;

    public static void clearCache() {
        TEXTURE_CACHE.clear();
        hudHeartCache = null;
        hudFoodCache = null;
        hudArmorCache = null;
    }

    private static void checkResourceManagerChanged(Minecraft mc) {
        if (mc == null) return;
        Object rm = mc.getResourceManager();
        if (rm != null && rm != lastResourceManager) {
            lastResourceManager = rm;
            clearCache();
        }
    }

    public static byte[] getItemTextureById(String itemIdStr) {
        if (itemIdStr == null || itemIdStr.trim().isEmpty()) {
            return null;
        }
        try {
            Minecraft mc = Minecraft.getInstance();
            checkResourceManagerChanged(mc);

            String s = itemIdStr.trim();
            Identifier itemId = s.contains(":") ? Identifier.parse(s) : Identifier.fromNamespaceAndPath("minecraft", s);
            String key = itemId.toString();

            byte[] cached = TEXTURE_CACHE.get(key);
            if (cached != null && cached.length > 0) {
                return cached;
            }

            byte[] resolved = resolveItemTexture(mc, itemId);
            if (resolved != null && resolved.length > 0) {
                byte[] normalized = normalizeSquarePng(resolved);
                if (normalized != null && normalized.length > 0) {
                    TEXTURE_CACHE.put(key, normalized);
                    return normalized;
                }
            }
            return null;
        } catch (Exception e) {
            return null;
        }
    }

    public static byte[] getItemTexture(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return null;
        }
        Minecraft mc = Minecraft.getInstance();
        checkResourceManagerChanged(mc);

        Identifier itemId = BuiltInRegistries.ITEM.getKey(stack.getItem());
        String key = itemId.toString();

        byte[] cached = TEXTURE_CACHE.get(key);
        if (cached != null && cached.length > 0) {
            return cached;
        }

        byte[] resolved = resolveItemTexture(mc, itemId);
        if (resolved != null && resolved.length > 0) {
            byte[] normalized = normalizeSquarePng(resolved);
            if (normalized != null && normalized.length > 0) {
                TEXTURE_CACHE.put(key, normalized);
                return normalized;
            }
        }
        return null;
    }

    private static byte[] resolveItemTexture(Minecraft mc, Identifier itemId) {
        if (mc == null || mc.getResourceManager() == null) {
            return null;
        }
        String ns = itemId.getNamespace();
        String path = itemId.getPath();

        // 1. Direct item texture
        byte[] bytes = loadResource(mc, Identifier.fromNamespaceAndPath(ns, "textures/item/" + path + ".png"));
        if (bytes != null) return bytes;

        // 2. Direct block texture
        bytes = loadResource(mc, Identifier.fromNamespaceAndPath(ns, "textures/block/" + path + ".png"));
        if (bytes != null) return bytes;

        // 3. Walk item definition: items/<path>.json (handles model, select, condition, range_dispatch, composite, special)
        try {
            Identifier itemJsonId = Identifier.fromNamespaceAndPath(ns, "items/" + path + ".json");
            JsonObject itemJson = readJson(mc, itemJsonId);
            if (itemJson != null && itemJson.has("model")) {
                bytes = resolveItemModelNode(mc, itemJson.get("model"), 0);
                if (bytes != null) return bytes;
            }
        } catch (Exception ignored) {
        }

        // 4. Fallback check models/item/<path>.json
        try {
            bytes = resolveModelTexture(mc, ns + ":item/" + path, 0);
            if (bytes != null) return bytes;
        } catch (Exception ignored) {
        }

        // 5. Fallback check models/block/<path>.json
        try {
            bytes = resolveModelTexture(mc, ns + ":block/" + path, 0);
            if (bytes != null) return bytes;
        } catch (Exception ignored) {
        }

        return null;
    }

    private static byte[] resolveItemModelNode(Minecraft mc, JsonElement node, int depth) {
        if (depth > 8 || node == null || !node.isJsonObject()) {
            return null;
        }
        JsonObject obj = node.getAsJsonObject();

        String type = obj.has("type") && obj.get("type").isJsonPrimitive()
                ? obj.get("type").getAsString()
                : "";
        if ("minecraft:special".equals(type) || "special".equals(type)) {
            if (obj.has("model") && obj.get("model").isJsonObject()) {
                byte[] special = resolveSpecialModelTexture(mc, obj.getAsJsonObject("model"));
                if (special != null) return special;
            }
            if (obj.has("base") && obj.get("base").isJsonPrimitive()) {
                byte[] base = resolveModelTexture(mc, obj.get("base").getAsString(), 0);
                if (base != null) return base;
            }
        }

        if (obj.has("model") && obj.get("model").isJsonPrimitive()) {
            byte[] direct = resolveModelTexture(mc, obj.get("model").getAsString(), 0);
            if (direct != null) return direct;
        }

        if (obj.has("on_false")) {
            byte[] b = resolveItemModelNode(mc, obj.get("on_false"), depth + 1);
            if (b != null) return b;
        }
        if (obj.has("on_true")) {
            byte[] b = resolveItemModelNode(mc, obj.get("on_true"), depth + 1);
            if (b != null) return b;
        }

        if (obj.has("fallback")) {
            byte[] b = resolveItemModelNode(mc, obj.get("fallback"), depth + 1);
            if (b != null) return b;
        }

        if (obj.has("cases") && obj.get("cases").isJsonArray()) {
            JsonArray cases = obj.getAsJsonArray("cases");
            for (JsonElement el : cases) {
                if (el.isJsonObject() && el.getAsJsonObject().has("model")) {
                    byte[] b = resolveItemModelNode(mc, el.getAsJsonObject().get("model"), depth + 1);
                    if (b != null) return b;
                }
            }
        }

        if (obj.has("entries") && obj.get("entries").isJsonArray()) {
            JsonArray entries = obj.getAsJsonArray("entries");
            for (JsonElement el : entries) {
                if (el.isJsonObject() && el.getAsJsonObject().has("model")) {
                    byte[] b = resolveItemModelNode(mc, el.getAsJsonObject().get("model"), depth + 1);
                    if (b != null) return b;
                }
            }
        }

        if (obj.has("models") && obj.get("models").isJsonArray()) {
            JsonArray models = obj.getAsJsonArray("models");
            for (JsonElement el : models) {
                byte[] b = resolveItemModelNode(mc, el, depth + 1);
                if (b != null) return b;
            }
        }

        return null;
    }

    private static byte[] resolveSpecialModelTexture(Minecraft mc, JsonObject specialModel) {
        if (specialModel == null) return null;
        String type = specialModel.has("type") && specialModel.get("type").isJsonPrimitive()
                ? specialModel.get("type").getAsString()
                : "";

        if ("minecraft:chest".equals(type) || "chest".equals(type)) {
            String texName = specialModel.has("texture") && specialModel.get("texture").isJsonPrimitive()
                    ? specialModel.get("texture").getAsString()
                    : "minecraft:normal";
            Identifier texId = parseChestTextureId(texName);
            byte[] raw = loadResource(mc, texId);
            if (raw != null) {
                byte[] cropped = renderChestIcon(raw);
                if (cropped != null) return cropped;
            }
            return loadResource(mc, Identifier.fromNamespaceAndPath("minecraft", "textures/block/oak_planks.png"));
        }

        if ("minecraft:bed".equals(type) || "bed".equals(type)) {
            String texName = specialModel.has("texture") && specialModel.get("texture").isJsonPrimitive()
                    ? specialModel.get("texture").getAsString()
                    : "minecraft:white";
            Identifier id = parseModelId(texName);
            byte[] raw = loadResource(mc, Identifier.fromNamespaceAndPath(id.getNamespace(), "textures/entity/bed/" + id.getPath() + ".png"));
            if (raw != null) {
                byte[] cropped = cropRegion(raw, 6, 6, 16, 16);
                if (cropped != null) return cropped;
            }
            return loadResource(mc, Identifier.fromNamespaceAndPath(id.getNamespace(), "textures/block/" + id.getPath() + "_wool.png"));
        }

        if ("minecraft:shulker_box".equals(type) || "shulker_box".equals(type)) {
            String texName = specialModel.has("texture") && specialModel.get("texture").isJsonPrimitive()
                    ? specialModel.get("texture").getAsString()
                    : "";
            String file = texName.isEmpty() ? "shulker" : ("shulker_" + parseModelId(texName).getPath());
            byte[] raw = loadResource(mc, Identifier.fromNamespaceAndPath("minecraft", "textures/entity/shulker/" + file + ".png"));
            if (raw != null) {
                byte[] cropped = cropRegion(raw, 16, 0, 16, 16);
                if (cropped != null) return cropped;
            }
        }

        if ("minecraft:shield".equals(type) || "shield".equals(type)) {
            byte[] raw = loadResource(mc, Identifier.fromNamespaceAndPath("minecraft", "textures/entity/shield_base_nopattern.png"));
            if (raw == null) {
                raw = loadResource(mc, Identifier.fromNamespaceAndPath("minecraft", "textures/entity/shield_base.png"));
            }
            if (raw != null) {
                byte[] cropped = cropCenteredSquare(raw, 1, 1, 12, 22, 22);
                if (cropped != null) return cropped;
            }
        }

        return null;
    }

    private static Identifier parseChestTextureId(String ref) {
        Identifier id = parseModelId(ref);
        String p = id.getPath();
        if (!p.startsWith("entity/chest/")) {
            p = "entity/chest/" + p;
        }
        return Identifier.fromNamespaceAndPath(id.getNamespace(), "textures/" + p + ".png");
    }

    private static byte[] renderChestIcon(byte[] raw) {
        try (NativeImage img = NativeImage.read(raw)) {
            int w = img.getWidth();
            int h = img.getHeight();
            if (w < 28 || h < 42) return null;
            int outSize = 16;
            int[] out = new int[outSize * outSize];
            // Lid front (14x5 at 14,14) -> placed at y=2..6, x=1..14
            copyBox(img, 14, 14, 14, 5, out, outSize, 1, 2);
            // Base front (14x9 at 14,33) -> placed at y=7..15, x=1..14
            copyBox(img, 14, 33, 14, 9, out, outSize, 1, 7);
            // Latch (2x4 at 1,1) -> placed at y=5..8, x=7..8
            copyBox(img, 1, 1, 2, 4, out, outSize, 7, 5);
            return PngEncoder.encodeArgb(outSize, outSize, out);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static void copyBox(NativeImage src, int sx0, int sy0, int bw, int bh, int[] dst, int dstSize, int dx0, int dy0) {
        for (int y = 0; y < bh; y++) {
            for (int x = 0; x < bw; x++) {
                int dx = dx0 + x;
                int dy = dy0 + y;
                if (dx >= 0 && dx < dstSize && dy >= 0 && dy < dstSize) {
                    dst[dy * dstSize + dx] = src.getPixel(sx0 + x, sy0 + y);
                }
            }
        }
    }

    private static byte[] cropRegion(byte[] raw, int sx0, int sy0, int w, int h) {
        try (NativeImage img = NativeImage.read(raw)) {
            if (img.getWidth() < sx0 + w || img.getHeight() < sy0 + h) return null;
            int[] out = new int[w * h];
            copyBox(img, sx0, sy0, w, h, out, w, 0, 0);
            return PngEncoder.encodeArgb(w, h, out);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static byte[] cropCenteredSquare(byte[] raw, int sx0, int sy0, int bw, int bh, int squareSize) {
        try (NativeImage img = NativeImage.read(raw)) {
            if (img.getWidth() < sx0 + bw || img.getHeight() < sy0 + bh) return null;
            int[] out = new int[squareSize * squareSize];
            int dx0 = Math.max(0, (squareSize - bw) / 2);
            int dy0 = Math.max(0, (squareSize - bh) / 2);
            copyBox(img, sx0, sy0, bw, bh, out, squareSize, dx0, dy0);
            return PngEncoder.encodeArgb(squareSize, squareSize, out);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static byte[] normalizeSquarePng(byte[] rawBytes) {
        if (rawBytes == null || rawBytes.length == 0) return rawBytes;
        try (NativeImage img = NativeImage.read(rawBytes)) {
            int srcW = img.getWidth();
            int srcH = img.getHeight();
            if (srcW <= 0 || srcH <= 0) return rawBytes;

            // Animated spritesheets are vertical strips (height > width): crop the top frame
            int outW = srcW;
            int outH = (srcH > srcW) ? srcW : srcH;
            int[] pixels = new int[outW * outH];
            for (int y = 0; y < outH; y++) {
                int rowOffset = y * outW;
                for (int x = 0; x < outW; x++) {
                    pixels[rowOffset + x] = img.getPixel(x, y);
                }
            }
            byte[] encoded = PngEncoder.encodeArgb(outW, outH, pixels);
            return (encoded != null && encoded.length > 0) ? encoded : rawBytes;
        } catch (Throwable ignored) {
            return rawBytes;
        }
    }

    private static byte[] resolveModelTexture(Minecraft mc, String modelRef, int depth) {
        if (depth > 4 || modelRef == null || modelRef.isEmpty()) return null;

        Identifier modelId = parseModelId(modelRef);
        JsonObject modelJson = readJson(mc, Identifier.fromNamespaceAndPath(modelId.getNamespace(), "models/" + modelId.getPath() + ".json"));
        if (modelJson == null) return null;

        if (modelJson.has("textures")) {
            JsonObject textures = modelJson.getAsJsonObject("textures");
            for (String preferredKey : PREFERRED_TEXTURE_KEYS) {
                if (textures.has(preferredKey) && textures.get(preferredKey).isJsonPrimitive()) {
                    String texRef = textures.get(preferredKey).getAsString();
                    if (!texRef.startsWith("#")) {
                        byte[] data = loadResource(mc, parseTextureId(texRef));
                        if (data != null) return data;
                    }
                }
            }
            for (Map.Entry<String, JsonElement> entry : textures.entrySet()) {
                if (!entry.getValue().isJsonPrimitive()) continue;
                String texRef = entry.getValue().getAsString();
                if (!texRef.startsWith("#")) {
                    byte[] data = loadResource(mc, parseTextureId(texRef));
                    if (data != null) return data;
                }
            }
        }

        if (modelJson.has("parent") && modelJson.get("parent").isJsonPrimitive()) {
            String parentRef = modelJson.get("parent").getAsString();
            return resolveModelTexture(mc, parentRef, depth + 1);
        }

        return null;
    }

    private static Identifier parseModelId(String ref) {
        if (ref.contains(":")) {
            String[] parts = ref.split(":", 2);
            return Identifier.fromNamespaceAndPath(parts[0], parts[1]);
        }
        return Identifier.fromNamespaceAndPath("minecraft", ref);
    }

    private static Identifier parseTextureId(String ref) {
        String ns = "minecraft";
        String path = ref;
        if (ref.contains(":")) {
            String[] parts = ref.split(":", 2);
            ns = parts[0];
            path = parts[1];
        }
        return Identifier.fromNamespaceAndPath(ns, "textures/" + path + ".png");
    }

    public static byte[] loadResource(Minecraft mc, Identifier id) {
        try {
            Optional<Resource> res = mc.getResourceManager().getResource(id);
            if (res.isPresent()) {
                try (InputStream in = res.get().open()) {
                    return in.readAllBytes();
                }
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    private static JsonObject readJson(Minecraft mc, Identifier id) {
        try {
            Optional<Resource> res = mc.getResourceManager().getResource(id);
            if (res.isPresent()) {
                try (InputStream in = res.get().open();
                     InputStreamReader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
                    return JsonParser.parseReader(reader).getAsJsonObject();
                }
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    public static byte[] getHudHeart(Minecraft mc) {
        checkResourceManagerChanged(mc);
        if (hudHeartCache == null) {
            hudHeartCache = loadResource(mc, Identifier.fromNamespaceAndPath("minecraft", "textures/gui/sprites/hud/heart/full.png"));
        }
        return hudHeartCache;
    }

    public static byte[] getHudFood(Minecraft mc) {
        checkResourceManagerChanged(mc);
        if (hudFoodCache == null) {
            hudFoodCache = loadResource(mc, Identifier.fromNamespaceAndPath("minecraft", "textures/gui/sprites/hud/food_full.png"));
        }
        return hudFoodCache;
    }

    public static byte[] getHudArmor(Minecraft mc) {
        checkResourceManagerChanged(mc);
        if (hudArmorCache == null) {
            hudArmorCache = loadResource(mc, Identifier.fromNamespaceAndPath("minecraft", "textures/gui/sprites/hud/armor_full.png"));
        }
        return hudArmorCache;
    }
}
