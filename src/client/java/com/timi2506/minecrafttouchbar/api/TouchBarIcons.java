package com.timi2506.minecrafttouchbar.api;

import com.mojang.blaze3d.platform.NativeImage;
import com.timi2506.minecrafttouchbar.client.liveactivity.PngEncoder;
import com.timi2506.minecrafttouchbar.client.touchbar.ItemTextureResolver;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.item.ItemStack;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import java.util.UUID;

/**
 * Helper utilities for plugins to resolve Minecraft item icons, resource textures,
 * and player head PNG icons for Touch Bar Live Activities.
 */
public final class TouchBarIcons {
    // Classic 8x8 Steve head fallback in case player skin resources cannot be loaded yet
    private static final int[] FALLBACK_STEVE_FACE = new int[]{
            0xFF2B1C10, 0xFF2B1C10, 0xFF2B1C10, 0xFF2B1C10, 0xFF2B1C10, 0xFF2B1C10, 0xFF2B1C10, 0xFF2B1C10,
            0xFF2B1C10, 0xFF2B1C10, 0xFF2B1C10, 0xFF2B1C10, 0xFF2B1C10, 0xFF2B1C10, 0xFF2B1C10, 0xFF2B1C10,
            0xFF2B1C10, 0xFFB88764, 0xFFB88764, 0xFFB88764, 0xFFB88764, 0xFFB88764, 0xFFB88764, 0xFF2B1C10,
            0xFFB88764, 0xFFB88764, 0xFFB88764, 0xFFB88764, 0xFFB88764, 0xFFB88764, 0xFFB88764, 0xFFB88764,
            0xFFB88764, 0xFFFFFFFF, 0xFF493A98, 0xFFB88764, 0xFFB88764, 0xFF493A98, 0xFFFFFFFF, 0xFFB88764,
            0xFFB88764, 0xFFB88764, 0xFFB88764, 0xFF9E6B4F, 0xFF9E6B4F, 0xFFB88764, 0xFFB88764, 0xFFB88764,
            0xFFB88764, 0xFFB88764, 0xFF6B3E2B, 0xFF9E6B4F, 0xFF9E6B4F, 0xFF6B3E2B, 0xFFB88764, 0xFFB88764,
            0xFFB88764, 0xFFB88764, 0xFF6B3E2B, 0xFF6B3E2B, 0xFF6B3E2B, 0xFF6B3E2B, 0xFFB88764, 0xFFB88764
    };

    private TouchBarIcons() {
    }

    public static byte[] fromItemId(String itemId) {
        return ItemTextureResolver.getItemTextureById(itemId);
    }

    public static byte[] fromItemStack(ItemStack stack) {
        return ItemTextureResolver.getItemTexture(stack);
    }

    public static byte[] fromResource(Identifier id) {
        if (id == null) return null;
        return ItemTextureResolver.loadResource(Minecraft.getInstance(), id);
    }

    /**
     * Resolves an 8x8 ARGB player head grid (base face + alpha-blended hat layer)
     * for the given player name, falling back gracefully to default skins.
     */
    public static int[] extractPlayerFace8x8(String playerName) {
        Minecraft mc = Minecraft.getInstance();
        Identifier texturePath = null;

        if (mc != null) {
            if (playerName != null && !playerName.isEmpty() && mc.getConnection() != null) {
                PlayerInfo info = mc.getConnection().getPlayerInfoIgnoreCase(playerName);
                if (info == null) {
                    info = mc.getConnection().getPlayerInfo(playerName);
                }
                if (info != null) {
                    PlayerSkin skin = info.getSkin();
                    if (skin != null && skin.body() != null) {
                        texturePath = skin.body().texturePath();
                    }
                }
            }

            if (texturePath == null && mc.player != null && playerName != null &&
                    mc.player.getGameProfile() != null &&
                    playerName.equalsIgnoreCase(mc.player.getGameProfile().name())) {
                PlayerSkin skin = mc.player.getSkin();
                if (skin != null && skin.body() != null) {
                    texturePath = skin.body().texturePath();
                }
            }

            if (texturePath == null) {
                UUID uuid = (playerName != null && !playerName.isEmpty())
                        ? UUID.nameUUIDFromBytes(("OfflinePlayer:" + playerName).getBytes(StandardCharsets.UTF_8))
                        : UUID.randomUUID();
                PlayerSkin defSkin = DefaultPlayerSkin.get(uuid);
                if (defSkin != null && defSkin.body() != null) {
                    texturePath = defSkin.body().texturePath();
                }
            }

            if (texturePath != null) {
                int[] face = readFaceFromTextureOrResource(mc, texturePath);
                if (face != null) {
                    return face;
                }
            }
        }

        return FALLBACK_STEVE_FACE.clone();
    }

    /**
     * Returns PNG bytes (16x16 scaled crisp pixel art) of a player's head icon.
     */
    public static byte[] fromPlayerHead(String playerName) {
        int[] face8x8 = extractPlayerFace8x8(playerName);
        return PngEncoder.scaleAndEncodeArgb(8, 8, face8x8, 2);
    }

    private static int[] readFaceFromTextureOrResource(Minecraft mc, Identifier texturePath) {
        try {
            if (mc.getTextureManager() != null) {
                AbstractTexture tex = mc.getTextureManager().getTexture(texturePath);
                if (tex instanceof DynamicTexture dynTex) {
                    NativeImage pixels = dynTex.getPixels();
                    if (pixels != null) {
                        return extractFaceFromNativeImage(pixels);
                    }
                }
            }

            if (mc.getResourceManager() != null) {
                Optional<Resource> res = mc.getResourceManager().getResource(texturePath);
                if (res.isPresent()) {
                    try (InputStream in = res.get().open();
                         NativeImage img = NativeImage.read(in)) {
                        return extractFaceFromNativeImage(img);
                    }
                }
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    private static int[] extractFaceFromNativeImage(NativeImage img) {
        if (img == null || img.getWidth() < 64 || img.getHeight() < 32) {
            return null;
        }
        int[] face = new int[64];
        boolean hasHatLayer = img.getWidth() >= 64 && img.getHeight() >= 32;
        for (int y = 0; y < 8; y++) {
            for (int x = 0; x < 8; x++) {
                int baseArgb = ARGB.opaque(img.getPixel(8 + x, 8 + y));
                if (hasHatLayer) {
                    int hatArgb = img.getPixel(40 + x, 8 + y);
                    int hatAlpha = ARGB.alpha(hatArgb);
                    if (hatAlpha > 0) {
                        baseArgb = ARGB.alphaBlend(baseArgb, hatArgb);
                    }
                }
                face[y * 8 + x] = ARGB.opaque(baseArgb);
            }
        }
        return face;
    }
}
