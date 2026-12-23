package com.timi2506.minecrafttouchbar.client.liveactivity.plugins;

import com.timi2506.minecrafttouchbar.api.LiveActivityPriority;
import com.timi2506.minecrafttouchbar.api.MinecraftTouchBarPlugin;
import com.timi2506.minecrafttouchbar.api.TouchBarAPI;
import com.timi2506.minecrafttouchbar.api.TouchBarLiveActivity;
import com.timi2506.minecrafttouchbar.client.compat.McCompat;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementType;
import net.minecraft.advancements.DisplayInfo;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Built-in Live Activity plugin that displays the official Minecraft
 * Advancement Toast (dark #212121 interior, #555555 2px bezel, yellow/purple header,
 * white advancement title, and item icon) on the Touch Bar.
 */
public class AdvancementLiveActivityPlugin implements MinecraftTouchBarPlugin {
    public static final String PLUGIN_ID = "minecrafttouchbar:advancements";

    @Override
    public String getPluginId() {
        return PLUGIN_ID;
    }

    @Override
    public String getPluginName() {
        return "Advancement Toast";
    }

    @Override
    public String getPluginDescription() {
        return "Shows the official Minecraft advancement toast on the Touch Bar when you earn an advancement.";
    }

    @Override
    public void onInitializeTouchBar(TouchBarAPI api) {
        // Triggered via AdvancementToastMixin when advancements are awarded on the client
    }

    public static void onAdvancementUnlocked(AdvancementHolder holder) {
        if (holder == null || holder.value() == null) return;
        DisplayInfo display = holder.value().display().orElse(null);
        if (display == null || !McCompat.shouldShowToast(display)) {
            return;
        }

        AdvancementType type = McCompat.getAdvancementType(display);
        String header = type.getDisplayName().getString();
        int titleColor = (type == AdvancementType.CHALLENGE) ? 0xFFFF88FF : 0xFFFFFF00;

        String advTitle = McCompat.getAdvancementTitle(display).getString();
        ItemStack iconStack = McCompat.getAdvancementIcon(display);

        TouchBarLiveActivity activity = TouchBarLiveActivity.builder("advancement:" + holder.id())
                .pluginId(PLUGIN_ID)
                .title(header)
                .subtitle(advTitle)
                .titleColor(titleColor)
                .subtitleColor(0xFFFFFFFF)
                .backgroundColor(0xFF212121)
                .flashColor(0xFFFFF4B8)
                .flashCount(2)
                .dismissible(false)
                .iconItemStack(iconStack)
                .durationMs(3000)
                .priority(LiveActivityPriority.HIGH)
                .build();

        TouchBarAPI.showLiveActivity(activity);
    }

    public static void triggerDemoAdvancement() {
        String header = AdvancementType.TASK.getDisplayName().getString();
        TouchBarLiveActivity demo = TouchBarLiveActivity.builder("advancement:demo")
                .pluginId(PLUGIN_ID)
                .title(header)
                .subtitle("Diamonds!")
                .titleColor(0xFFFFFF00)
                .subtitleColor(0xFFFFFFFF)
                .backgroundColor(0xFF212121)
                .flashColor(0xFFFFF4B8)
                .flashCount(2)
                .dismissible(false)
                .iconItemStack(McCompat.createItemStack(Items.DIAMOND))
                .durationMs(3000)
                .priority(LiveActivityPriority.HIGH)
                .build();

        TouchBarAPI.showLiveActivity(demo);
    }
}
