package com.timi2506.minecrafttouchbar.client.liveactivity.plugins;

import com.timi2506.minecrafttouchbar.api.LiveActivityButton;
import com.timi2506.minecrafttouchbar.api.LiveActivityPriority;
import com.timi2506.minecrafttouchbar.api.LiveActivityProgressStyle;
import com.timi2506.minecrafttouchbar.api.MinecraftTouchBarPlugin;
import com.timi2506.minecrafttouchbar.api.TouchBarAPI;
import com.timi2506.minecrafttouchbar.api.TouchBarLiveActivity;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Built-in example Live Activity plugin simulating a Hypixel-oriented mod:
 * detects incoming party invites in game chat and presents an interactive
 * Touch Bar dialogue with leftmost ✕ dismiss, player head icon, party info,
 * and Accept / Deny action buttons.
 */
public class HypixelPartyInvitePlugin implements MinecraftTouchBarPlugin {
    public static final String PLUGIN_ID = "minecrafttouchbar:party_invites";

    private static final Pattern INVITE_TEXT_PATTERN = Pattern.compile(
            "(?i)(?:\\[[^\\]]+\\]\\s*)*([A-Za-z0-9_]{3,16})\\s+(?:has\\s+)?invited you to join (?:their|his|her|the) party"
    );
    private static final Pattern ACCEPT_CMD_PATTERN = Pattern.compile(
            "(?i)^/(p|party)\\s+accept\\s+([A-Za-z0-9_]{3,16})(?:\\s.*)?$"
    );

    private static String lastInviter = "";
    private static long lastInviteTimestamp = 0L;

    @Override
    public String getPluginId() {
        return PLUGIN_ID;
    }

    @Override
    public String getPluginName() {
        return "Party Invite Dialogue Alert";
    }

    @Override
    public String getPluginDescription() {
        return "Shows an interactive Touch Bar alert (head, info, ✕, Accept/Deny) for party invites.";
    }

    @Override
    public void onInitializeTouchBar(TouchBarAPI api) {
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (overlay || message == null) return;
            handleIncomingMessage(message);
        });
    }

    private static void handleIncomingMessage(Component message) {
        String cmdFromClick = findPartyAcceptCommand(message);
        if (cmdFromClick != null) {
            Matcher cmdMatcher = ACCEPT_CMD_PATTERN.matcher(cmdFromClick.trim());
            if (cmdMatcher.matches()) {
                String baseCmd = cmdMatcher.group(1).toLowerCase();
                String inviter = cmdMatcher.group(2);
                triggerInvite(inviter, "/" + baseCmd + " accept " + inviter, "/" + baseCmd + " deny " + inviter);
                return;
            }
        }

        String raw = message.getString();
        if (raw == null || raw.isEmpty()) return;
        String stripped = ChatFormatting.stripFormatting(raw);
        if (stripped == null) stripped = raw;

        Matcher m = INVITE_TEXT_PATTERN.matcher(stripped);
        if (m.find()) {
            String inviter = m.group(1);
            triggerInvite(inviter, "/p accept " + inviter, "/p deny " + inviter);
        }
    }

    private static String findPartyAcceptCommand(Component component) {
        if (component == null) return null;
        ClickEvent clickEvent = component.getStyle().getClickEvent();
        if (clickEvent instanceof ClickEvent.RunCommand runCmd) {
            if (ACCEPT_CMD_PATTERN.matcher(runCmd.command().trim()).matches()) {
                return runCmd.command().trim();
            }
        } else if (clickEvent instanceof ClickEvent.SuggestCommand suggestCmd) {
            if (ACCEPT_CMD_PATTERN.matcher(suggestCmd.command().trim()).matches()) {
                return suggestCmd.command().trim();
            }
        }
        for (Component sibling : component.getSiblings()) {
            String found = findPartyAcceptCommand(sibling);
            if (found != null) {
                return found;
            }
        }
        return null;
    }

    private static void triggerInvite(String inviter, String acceptCommand, String denyCommand) {
        long now = System.currentTimeMillis();
        if (inviter.equalsIgnoreCase(lastInviter) && (now - lastInviteTimestamp) < 4000L) {
            return;
        }
        lastInviter = inviter;
        lastInviteTimestamp = now;

        TouchBarLiveActivity alert = TouchBarLiveActivity.builder("party_invite:" + inviter.toLowerCase())
                .pluginId(PLUGIN_ID)
                .title("Party Invite: " + inviter)
                .subtitle(inviter + " invited you to their party")
                .titleColor(0xFFFFAA00)
                .subtitleColor(0xFF55FFFF)
                .backgroundColor(0xFF212121)
                .flashColor(0xFF555555)
                .flashCount(0)
                .dismissible(true)
                .minimizable(true)
                .autoCountdownProgress(true)
                .progressStyle(LiveActivityProgressStyle.RING)
                .progressColor(0xFFFFAA00)
                .iconPlayerHead(inviter)
                .addButton(LiveActivityButton.builder("accept", "✔ Accept")
                        .backgroundColor(0xFF1E6B24)
                        .closeOnClick(true)
                        .onClick(() -> TouchBarAPI.sendPlayerCommand(acceptCommand))
                        .build())
                .addButton(LiveActivityButton.builder("deny", "✖ Deny")
                        .backgroundColor(0xFF7A1C1C)
                        .closeOnClick(true)
                        .onClick(() -> TouchBarAPI.sendPlayerCommand(denyCommand))
                        .build())
                .durationMs(15000)
                .priority(LiveActivityPriority.HIGH)
                .build();

        TouchBarAPI.showLiveActivity(alert);
    }

    public static void triggerDemoPartyInvite() {
        Minecraft mc = Minecraft.getInstance();
        String playerName = (mc != null && mc.player != null && mc.player.getGameProfile() != null)
                ? mc.player.getGameProfile().name()
                : "Technoblade";

        TouchBarLiveActivity demo = TouchBarLiveActivity.builder("party_invite:demo")
                .pluginId(PLUGIN_ID)
                .title("Party Invite: " + playerName)
                .subtitle("[MVP+] " + playerName + " invited you (60s)")
                .titleColor(0xFFFFAA00)
                .subtitleColor(0xFF55FFFF)
                .backgroundColor(0xFF212121)
                .flashColor(0xFF555555)
                .flashCount(0)
                .dismissible(true)
                .minimizable(true)
                .autoCountdownProgress(true)
                .progressStyle(LiveActivityProgressStyle.RING)
                .progressColor(0xFFFFAA00)
                .iconPlayerHead(playerName)
                .addButton(LiveActivityButton.builder("accept", "✔ Accept")
                        .backgroundColor(0xFF1E6B24)
                        .closeOnClick(true)
                        .onClick(() -> sendFeedbackMessage("§a[TouchBar] §fAccepted party invite from §e" + playerName))
                        .build())
                .addButton(LiveActivityButton.builder("deny", "✖ Deny")
                        .backgroundColor(0xFF7A1C1C)
                        .closeOnClick(true)
                        .onClick(() -> sendFeedbackMessage("§c[TouchBar] §fDenied party invite from §e" + playerName))
                        .build())
                .durationMs(15000)
                .priority(LiveActivityPriority.HIGH)
                .build();

        TouchBarAPI.showLiveActivity(demo);
    }

    private static void sendFeedbackMessage(String msg) {
        Minecraft mc = Minecraft.getInstance();
        if (mc != null) {
            mc.execute(() -> {
                if (mc.player != null) {
                    mc.player.sendSystemMessage(Component.literal(msg));
                }
            });
        }
    }
}
