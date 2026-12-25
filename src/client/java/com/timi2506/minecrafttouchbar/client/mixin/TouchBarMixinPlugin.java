package com.timi2506.minecrafttouchbar.client.mixin;

import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;
import org.spongepowered.asm.service.MixinService;

import java.util.List;
import java.util.Set;

/**
 * Selects the matching InputConstants mixin depending on whether Minecraft uses
 * InputConstants.isKeyDown(Window, int) (26.2) or InputConstants.isKeyDown(int) (26.3+).
 */
public class TouchBarMixinPlugin implements IMixinConfigPlugin {
    private Boolean hasModernIsKeyDown;
    private Boolean hasModernHudHotbar;

    private boolean isModernInputConstants() {
        if (this.hasModernIsKeyDown != null) {
            return this.hasModernIsKeyDown;
        }
        boolean found = false;
        try {
            ClassNode node = MixinService.getService().getBytecodeProvider()
                    .getClassNode("com/mojang/blaze3d/platform/InputConstants");
            if (node != null && node.methods != null) {
                for (MethodNode m : node.methods) {
                    if ("isKeyDown".equals(m.name) && "(I)Z".equals(m.desc)) {
                        found = true;
                        break;
                    }
                }
            }
        } catch (Throwable ignored) {
        }
        this.hasModernIsKeyDown = found;
        return found;
    }

    private boolean isModernHudHotbar() {
        if (this.hasModernHudHotbar != null) {
            return this.hasModernHudHotbar;
        }
        boolean found = false;
        try {
            ClassNode node = MixinService.getService().getBytecodeProvider()
                    .getClassNode("net/minecraft/client/gui/Hud");
            if (node != null && node.methods != null) {
                for (MethodNode m : node.methods) {
                    if ("extractItemHotbar".equals(m.name)
                            && "(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V".equals(m.desc)) {
                        found = true;
                        break;
                    }
                }
            }
        } catch (Throwable ignored) {
        }
        this.hasModernHudHotbar = found;
        return found;
    }

    @Override
    public void onLoad(String mixinPackage) {
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        if (mixinClassName.endsWith(".InputConstantsModernMixin")) {
            return isModernInputConstants();
        }
        if (mixinClassName.endsWith(".InputConstantsLegacyMixin")) {
            return !isModernInputConstants();
        }
        if (mixinClassName.endsWith(".HudHotbarModernMixin")) {
            return isModernHudHotbar();
        }
        if (mixinClassName.endsWith(".HudHotbarLegacyMixin")) {
            return !isModernHudHotbar();
        }
        return true;
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
    }

    @Override
    public List<String> getMixins() {
        return null;
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }
}
