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

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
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
    private static final Pattern PARTY_RESOLVED_PATTERN = Pattern.compile(
            "(?i)(?:you\\s+(?:have\\s+)?joined\\s+(?:the\\s+)?party|you\\s+(?:declined|denied|rejected)\\s+.*party\\s+invite|party\\s+invite\\s+(?:from\\s+(?:\\[[^\\]]+\\]\\s*)*([A-Za-z0-9_]{3,16})\\s+)?(?:has\\s+)?(?:expired|been\\s+cancelled|been\\s+canceled|was\\s+cancelled)|([A-Za-z0-9_]{3,16})'s\\s+party\\s+invite\\s+(?:has\\s+)?expired|the\\s+party\\s+was\\s+disbanded|that\\s+player\\s+is\\s+not\\s+in\\s+a\\s+party|you\\s+don't\\s+have\\s+a\\s+party\\s+invite)"
    );

    private static final Set<String> ACTIVE_INVITE_IDS = ConcurrentHashMap.newKeySet();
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
            return;
        }

        if (!ACTIVE_INVITE_IDS.isEmpty()) {
            Matcher res = PARTY_RESOLVED_PATTERN.matcher(stripped);
            if (res.find()) {
                String inviter = res.group(1) != null ? res.group(1) : res.group(2);
                if (inviter != null && !inviter.isEmpty()) {
                    String actId = "party_invite:" + inviter.toLowerCase();
                    ACTIVE_INVITE_IDS.remove(actId);
                    TouchBarAPI.dismissLiveActivity(actId);
                } else {
                    List<String> snapshot = new ArrayList<>(ACTIVE_INVITE_IDS);
                    ACTIVE_INVITE_IDS.clear();
                    for (String actId : snapshot) {
                        TouchBarAPI.dismissLiveActivity(actId);
                    }
                }
            }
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

        String activityId = "party_invite:" + inviter.toLowerCase();
        ACTIVE_INVITE_IDS.add(activityId);

        TouchBarLiveActivity alert = TouchBarLiveActivity.builder(activityId)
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
                .autoMinimizeAfterMs(6000)
                .compactLabel("Party")
                .autoCountdownProgress(false)
                .progressStyle(LiveActivityProgressStyle.NONE)
                .iconPlayerHead(inviter)
                .addButton(LiveActivityButton.builder("accept", "")
                        .sfSymbol("checkmark")
                        .backgroundColor(0xFF1E6B24)
                        .closeOnClick(true)
                        .onClick(() -> {
                            ACTIVE_INVITE_IDS.remove(activityId);
                            TouchBarAPI.sendPlayerCommand(acceptCommand);
                        })
                        .build())
                .addButton(LiveActivityButton.builder("deny", "")
                        .sfSymbol("xmark")
                        .backgroundColor(0xFF7A1C1C)
                        .closeOnClick(true)
                        .onClick(() -> {
                            ACTIVE_INVITE_IDS.remove(activityId);
                            TouchBarAPI.sendPlayerCommand(denyCommand);
                        })
                        .build())
                .onDismiss(() -> ACTIVE_INVITE_IDS.remove(activityId))
                .durationMs(0)
                .priority(LiveActivityPriority.HIGH)
                .build();

        TouchBarAPI.showLiveActivity(alert);
    }

    public static void triggerDemoPartyInvite() {
        Minecraft mc = Minecraft.getInstance();
        String playerName = (mc != null && mc.player != null && mc.player.getGameProfile() != null)
                ? mc.player.getGameProfile().name()
                : "Technoblade";

        String activityId = "party_invite:demo";
        ACTIVE_INVITE_IDS.add(activityId);

        TouchBarLiveActivity demo = TouchBarLiveActivity.builder(activityId)
                .pluginId(PLUGIN_ID)
                .title("Party Invite: " + playerName)
                .subtitle("[MVP+] " + playerName + " invited you")
                .titleColor(0xFFFFAA00)
                .subtitleColor(0xFF55FFFF)
                .backgroundColor(0xFF212121)
                .flashColor(0xFF555555)
                .flashCount(0)
                .dismissible(true)
                .minimizable(true)
                .autoMinimizeAfterMs(6000)
                .compactLabel("Party")
                .autoCountdownProgress(false)
                .progressStyle(LiveActivityProgressStyle.NONE)
                .iconPlayerHead(playerName)
                .addButton(LiveActivityButton.builder("accept", "")
                        .sfSymbol("checkmark")
                        .backgroundColor(0xFF1E6B24)
                        .closeOnClick(true)
                        .onClick(() -> {
                            ACTIVE_INVITE_IDS.remove(activityId);
                            sendFeedbackMessage("§a[TouchBar] §fAccepted party invite from §e" + playerName);
                        })
                        .build())
                .addButton(LiveActivityButton.builder("deny", "")
                        .sfSymbol("xmark")
                        .backgroundColor(0xFF7A1C1C)
                        .closeOnClick(true)
                        .onClick(() -> {
                            ACTIVE_INVITE_IDS.remove(activityId);
                            sendFeedbackMessage("§c[TouchBar] §fDenied party invite from §e" + playerName);
                        })
                        .build())
                .onDismiss(() -> ACTIVE_INVITE_IDS.remove(activityId))
                .durationMs(0)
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
