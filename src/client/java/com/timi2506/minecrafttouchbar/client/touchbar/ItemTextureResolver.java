package com.timi2506.minecrafttouchbar.client.touchbar;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.world.item.ItemStack;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public class ItemTextureResolver {
    private static final Map<String, byte[]> TEXTURE_CACHE = new ConcurrentHashMap<>();
    private static final byte[] EMPTY_BYTES = new byte[0];

    private static byte[] hudHeartCache = null;
    private static byte[] hudFoodCache = null;
    private static byte[] hudArmorCache = null;

    public static byte[] getItemTextureById(String itemIdStr) {
        if (itemIdStr == null || itemIdStr.trim().isEmpty()) {
            return null;
        }
        try {
            String s = itemIdStr.trim();
            Identifier itemId = s.contains(":") ? Identifier.parse(s) : Identifier.fromNamespaceAndPath("minecraft", s);
            String key = itemId.toString();

            byte[] cached = TEXTURE_CACHE.get(key);
            if (cached != null) {
                return cached.length > 0 ? cached : null;
            }

            byte[] resolved = resolveItemTexture(itemId);
            if (resolved != null && resolved.length > 0) {
                TEXTURE_CACHE.put(key, resolved);
                return resolved;
            } else {
                TEXTURE_CACHE.put(key, EMPTY_BYTES);
                return null;
            }
        } catch (Exception e) {
            return null;
        }
    }

    public static byte[] getItemTexture(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return null;
        }

        Identifier itemId = BuiltInRegistries.ITEM.getKey(stack.getItem());
        String key = itemId.toString();

        byte[] cached = TEXTURE_CACHE.get(key);
        if (cached != null) {
            return cached.length > 0 ? cached : null;
        }

        byte[] resolved = resolveItemTexture(itemId);
        if (resolved != null && resolved.length > 0) {
            TEXTURE_CACHE.put(key, resolved);
            return resolved;
        } else {
            TEXTURE_CACHE.put(key, EMPTY_BYTES);
            return null;
        }
    }

    private static byte[] resolveItemTexture(Identifier itemId) {
        Minecraft mc = Minecraft.getInstance();
        String ns = itemId.getNamespace();
        String path = itemId.getPath();

        // 1. Direct item texture
        byte[] bytes = loadResource(mc, Identifier.fromNamespaceAndPath(ns, "textures/item/" + path + ".png"));
        if (bytes != null) return bytes;

        // 2. Direct block texture
        bytes = loadResource(mc, Identifier.fromNamespaceAndPath(ns, "textures/block/" + path + ".png"));
        if (bytes != null) return bytes;

        // 3. Check item definition: items/<path>.json
        try {
            Identifier itemJsonId = Identifier.fromNamespaceAndPath(ns, "items/" + path + ".json");
            JsonObject itemJson = readJson(mc, itemJsonId);
            if (itemJson != null && itemJson.has("model")) {
                JsonObject modelObj = itemJson.getAsJsonObject("model");
                if (modelObj.has("model")) {
                    String modelRef = modelObj.get("model").getAsString();
                    bytes = resolveModelTexture(mc, modelRef, 0);
                    if (bytes != null) return bytes;
                }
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

    private static byte[] resolveModelTexture(Minecraft mc, String modelRef, int depth) {
        if (depth > 4 || modelRef == null || modelRef.isEmpty()) return null;

        Identifier modelId = parseModelId(modelRef);
        JsonObject modelJson = readJson(mc, Identifier.fromNamespaceAndPath(modelId.getNamespace(), "models/" + modelId.getPath() + ".json"));
        if (modelJson == null) return null;

        // Check textures dictionary
        if (modelJson.has("textures")) {
            JsonObject textures = modelJson.getAsJsonObject("textures");
            for (Map.Entry<String, JsonElement> entry : textures.entrySet()) {
                String texRef = entry.getValue().getAsString();
                if (!texRef.startsWith("#")) {
                    Identifier texFullId = parseTextureId(texRef);
                    byte[] data = loadResource(mc, texFullId);
                    if (data != null) return data;
                }
            }
        }

        // Check parent model
        if (modelJson.has("parent")) {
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
        if (hudHeartCache == null) {
            hudHeartCache = loadResource(mc, Identifier.fromNamespaceAndPath("minecraft", "textures/gui/sprites/hud/heart/full.png"));
        }
        return hudHeartCache;
    }

    public static byte[] getHudFood(Minecraft mc) {
        if (hudFoodCache == null) {
            hudFoodCache = loadResource(mc, Identifier.fromNamespaceAndPath("minecraft", "textures/gui/sprites/hud/food_full.png"));
        }
        return hudFoodCache;
    }

    public static byte[] getHudArmor(Minecraft mc) {
        if (hudArmorCache == null) {
            hudArmorCache = loadResource(mc, Identifier.fromNamespaceAndPath("minecraft", "textures/gui/sprites/hud/armor_full.png"));
        }
        return hudArmorCache;
    }
}
