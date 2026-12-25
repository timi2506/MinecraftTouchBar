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
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Built-in Live Activity plugin that detects incoming /tpa and /tpahere requests
 * across German servers (e.g. [BibelTp] with /ja, /nein, [JA], [NEIN], [ID: ...])
 * and standard English/international servers (/tpaccept, /tpdeny, /tpyes, /tpno, etc.).
 */
public class TpaRequestPlugin implements MinecraftTouchBarPlugin {
    public static final String PLUGIN_ID = "minecrafttouchbar:tpa_requests";

    private static final Pattern PLAYER_CHAT_PREFIX = Pattern.compile("^<[A-Za-z0-9_]{1,16}>\\s.*");
    private static final Pattern REQUEST_ID_PATTERN = Pattern.compile("(?i)\\[\\s*ID\\s*:\\s*(\\d+)\\s*]");

    // German TPA (sender wants to teleport TO YOU)
    private static final List<Pattern> GERMAN_TPA_PATTERNS = List.of(
            Pattern.compile("(?i)([A-Za-z0-9_]{3,16})\\s+(?:möchte|will)\\s+sich\\s+zu\\s+dir\\s+teleportieren"),
            Pattern.compile("(?i)([A-Za-z0-9_]{3,16})\\s+(?:hat\\s+(?:dir\\s+)?eine\\s+(?:tpa|teleport(?:ations)?)[- ]?anfrage\\s+(?:an\\s+dich\\s+)?gesendet|fragt,?\\s+ob\\s+(?:er|sie)\\s+sich\\s+zu\\s+dir\\s+teleportieren\\s+darf)")
    );

    // German TPAHERE (sender wants YOU to teleport TO THEM)
    private static final List<Pattern> GERMAN_TPAHERE_PATTERNS = List.of(
            Pattern.compile("(?i)([A-Za-z0-9_]{3,16})\\s+(?:möchte|will),?\\s+dass\\s+du\\s+dich\\s+zu\\s+(?:ihm|ihr|sich)\\s+teleportierst"),
            Pattern.compile("(?i)([A-Za-z0-9_]{3,16})\\s+(?:möchte|will)\\s+dich\\s+zu\\s+sich\\s+teleportieren"),
            Pattern.compile("(?i)([A-Za-z0-9_]{3,16})\\s+hat\\s+dich\\s+gebeten,?\\s+dich\\s+zu\\s+(?:ihm|ihr)\\s+zu\\s+teleportieren")
    );

    // English TPA (sender wants to teleport TO YOU)
    private static final List<Pattern> ENGLISH_TPA_PATTERNS = List.of(
            Pattern.compile("(?i)([A-Za-z0-9_]{3,16})\\s+(?:has\\s+)?(?:requested|wants)\\s+to\\s+teleport\\s+to\\s+you"),
            Pattern.compile("(?i)([A-Za-z0-9_]{3,16})\\s+(?:has\\s+)?sent\\s+(?:you\\s+)?a\\s+(?:tpa|teleport)\\s+request"),
            Pattern.compile("(?i)teleport\\s+request\\s+from\\s+(?:\\[[^\\]]+\\]\\s*)*([A-Za-z0-9_]{3,16})")
    );

    // English TPAHERE (sender wants YOU to teleport TO THEM)
    private static final List<Pattern> ENGLISH_TPAHERE_PATTERNS = List.of(
            Pattern.compile("(?i)([A-Za-z0-9_]{3,16})\\s+(?:has\\s+)?(?:requested\\s+that\\s+you|wants\\s+you\\s+to)\\s+teleport\\s+to\\s+(?:them|him|her)"),
            Pattern.compile("(?i)([A-Za-z0-9_]{3,16})\\s+(?:has\\s+)?sent\\s+(?:you\\s+)?a\\s+tpahere\\s+request")
    );

    // ClickEvent command matchers
    private static final Pattern EXPLICIT_ACCEPT_CMD_PATTERN = Pattern.compile(
            "(?i)^/?(?:[a-z0-9_]+:)?(?:cmi\\s+)?(?:tpaccept|tpyes|tpallow|tpaaccept|etpaccept|tpja|(?:tpa|tp|bibeltp)\\s+(?:accept|yes|ja|annehmen))(?:\\s+(?:[A-Za-z0-9_]{1,16}|\\d+))?(?:\\s.*)?$"
    );
    private static final Pattern EXPLICIT_DENY_CMD_PATTERN = Pattern.compile(
            "(?i)^/?(?:[a-z0-9_]+:)?(?:cmi\\s+)?(?:tpdeny|tpno|tpadeny|etpdeny|tpareject|tpnein|(?:tpa|tp|bibeltp)\\s+(?:deny|no|reject|decline|nein|ablehnen))(?:\\s+(?:[A-Za-z0-9_]{1,16}|\\d+))?(?:\\s.*)?$"
    );
    private static final Pattern GENERIC_ACCEPT_CMD_PATTERN = Pattern.compile(
            "(?i)^/?(?:ja|annehmen|accept)(?:\\s+(?:[A-Za-z0-9_]{1,16}|\\d+))?(?:\\s.*)?$"
    );
    private static final Pattern GENERIC_DENY_CMD_PATTERN = Pattern.compile(
            "(?i)^/?(?:nein|ablehnen|deny|decline|reject)(?:\\s+(?:[A-Za-z0-9_]{1,16}|\\d+))?(?:\\s.*)?$"
    );

    // Sibling button label matchers (for custom server plugins like [JA] / [NEIN])
    private static final Pattern ACCEPT_LABEL_PATTERN = Pattern.compile(
            "(?i)^[\\[\\(✔✓+\\s]*(?:ja|yes|accept|annehmen|allow)[\\]\\)\\s]*$"
    );
    private static final Pattern DENY_LABEL_PATTERN = Pattern.compile(
            "(?i)^[\\[\\(✖✗×\\-\\s]*(?:nein|no|deny|decline|reject|ablehnen)[\\]\\)\\s]*$"
    );

    // Inline slash commands inside plain text (e.g. "Type /tpaccept or /tpdeny" or "/ja /nein")
    private static final Pattern INLINE_ACCEPT_PATTERN = Pattern.compile(
            "(?i)(/(?:tpaccept|tpyes|tpallow|tpaaccept|etpaccept|tpja|ja|annehmen)(?:\\s+(?:[A-Za-z0-9_]{1,16}|\\d+))?)"
    );
    private static final Pattern INLINE_DENY_PATTERN = Pattern.compile(
            "(?i)(/(?:tpdeny|tpno|tpadeny|etpdeny|tpareject|tpnein|nein|ablehnen)(?:\\s+(?:[A-Za-z0-9_]{1,16}|\\d+))?)"
    );

    private static final Pattern CMD_PLAYER_ARG_PATTERN = Pattern.compile(
            "(?i)^/?(?:[a-z0-9_]+:)?(?:cmi\\s+)?(?:tpaccept|tpyes|tpallow|tpaaccept|etpaccept)\\s+([A-Za-z0-9_]{3,16})(?:\\s.*)?$"
    );
    private static final Pattern TPA_RESOLVED_PATTERN = Pattern.compile(
            "(?i)(?:teleport(?:ations)?[- ]?anfrage.*?(?:angenommen|akzeptiert|abgelehnt|abgebrochen|zurückgezogen|abgelaufen|verfallen)|anfrage.*?(?:angenommen|akzeptiert|abgelehnt|abgebrochen|zurückgezogen|abgelaufen|verfallen)|(?:wird|teleportiert sich)\\s+zu\\s+dir\\s+teleportiert|keine\\s+(?:offene|aktive).*anfrage|teleport\\s+request.*?(?:accepted|denied|declined|rejected|cancelled|canceled|expired|timed\\s+out)|accepting\\s+teleport\\s+request|you\\s+(?:accepted|denied|declined|rejected).*?teleport|cancelled\\s+(?:their|his|her)\\s+teleport\\s+request|no\\s+pending\\s+teleport)"
    );

    private static final Set<String> ACTIVE_TPA_IDS = ConcurrentHashMap.newKeySet();
    private static final Map<String, String> ACTIVE_TPA_BY_REQ_ID = new ConcurrentHashMap<>();

    private static final class PendingTpa {
        String sender;
        boolean tpaHere;
        boolean german;
        String requestId;
        String acceptCommand;
        String denyCommand;
        long timestampMs;
    }

    private static PendingTpa lastPending = null;
    private static boolean demoToggleHere = false;

    @Override
    public String getPluginId() {
        return PLUGIN_ID;
    }

    @Override
    public String getPluginName() {
        return "TPA Request Alert";
    }

    @Override
    public String getPluginDescription() {
        return "Detects incoming /tpa & /tpahere requests (German /ja /nein & English /tpaccept /tpdeny).";
    }

    @Override
    public void onInitializeTouchBar(TouchBarAPI api) {
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (overlay || message == null) return;
            handleIncomingMessage(message);
        });
    }

    private static void handleIncomingMessage(Component message) {
        String raw = message.getString();
        if (raw == null || raw.isEmpty()) return;

        String stripped = ChatFormatting.stripFormatting(raw);
        if (stripped == null) stripped = raw;
        String trimmedLine = stripped.trim();

        // Ignore normal player chat messages
        if (PLAYER_CHAT_PREFIX.matcher(trimmedLine).matches()) {
            return;
        }

        // 1. Match request text patterns (German & English, TPA & TPAHERE)
        String sender = null;
        boolean tpaHere = false;
        boolean german = false;

        for (Pattern p : GERMAN_TPA_PATTERNS) {
            Matcher m = p.matcher(trimmedLine);
            if (m.find()) {
                sender = m.group(1);
                tpaHere = false;
                german = true;
                break;
            }
        }
        if (sender == null) {
            for (Pattern p : GERMAN_TPAHERE_PATTERNS) {
                Matcher m = p.matcher(trimmedLine);
                if (m.find()) {
                    sender = m.group(1);
                    tpaHere = true;
                    german = true;
                    break;
                }
            }
        }
        if (sender == null) {
            for (Pattern p : ENGLISH_TPA_PATTERNS) {
                Matcher m = p.matcher(trimmedLine);
                if (m.find()) {
                    sender = m.group(1);
                    tpaHere = false;
                    german = false;
                    break;
                }
            }
        }
        if (sender == null) {
            for (Pattern p : ENGLISH_TPAHERE_PATTERNS) {
                Matcher m = p.matcher(trimmedLine);
                if (m.find()) {
                    sender = m.group(1);
                    tpaHere = true;
                    german = false;
                    break;
                }
            }
        }

        // Extract optional [ID: 123]
        String requestId = "";
        Matcher idMatcher = REQUEST_ID_PATTERN.matcher(trimmedLine);
        if (idMatcher.find()) {
            requestId = idMatcher.group(1);
        }

        long now = System.currentTimeMillis();
        boolean hasRecentPending = (lastPending != null && (now - lastPending.timestampMs) <= 2500L);
        boolean isTpaContext = (sender != null) || hasRecentPending;

        // 2. Inspect ClickEvents recursively (explicit TPA commands + label-matched buttons)
        ClickExtraction extracted = new ClickExtraction();
        extractClickCommands(message, isTpaContext, extracted);

        // 3. Fallback: inspect inline slash commands in plain text (only when TPA context is active)
        if (isTpaContext) {
            if (extracted.acceptCmd == null) {
                Matcher m = INLINE_ACCEPT_PATTERN.matcher(trimmedLine);
                if (m.find()) {
                    extracted.acceptCmd = normalizeCommand(m.group(1));
                }
            }
            if (extracted.denyCmd == null) {
                Matcher m = INLINE_DENY_PATTERN.matcher(trimmedLine);
                if (m.find()) {
                    extracted.denyCmd = normalizeCommand(m.group(1));
                }
            }
        }

        // 4. Process matched request or follow-up command line
        if (sender != null) {
            if (!german && (trimmedLine.contains("[JA]") || trimmedLine.contains("[NEIN]") ||
                    trimmedLine.toLowerCase().contains("bibeltp") ||
                    (extracted.acceptCmd != null && (extracted.acceptCmd.startsWith("/ja") || extracted.acceptCmd.startsWith("/annehmen"))))) {
                german = true;
            }

            String acceptCmd = extracted.acceptCmd != null ? extracted.acceptCmd : (german ? "/ja" : "/tpaccept");
            String denyCmd = extracted.denyCmd != null ? extracted.denyCmd : (german ? "/nein" : "/tpdeny");

            PendingTpa pending = new PendingTpa();
            pending.sender = sender;
            pending.tpaHere = tpaHere;
            pending.german = german;
            pending.requestId = requestId;
            pending.acceptCommand = acceptCmd;
            pending.denyCommand = denyCmd;
            pending.timestampMs = now;
            lastPending = pending;

            showTpaAlert(pending);
        } else if (hasRecentPending && (extracted.acceptCmd != null || extracted.denyCmd != null)) {
            if (extracted.acceptCmd != null) {
                lastPending.acceptCommand = extracted.acceptCmd;
                if (extracted.acceptCmd.startsWith("/ja") || extracted.acceptCmd.startsWith("/annehmen")) {
                    lastPending.german = true;
                }
            }
            if (extracted.denyCmd != null) {
                lastPending.denyCommand = extracted.denyCmd;
            }
            if (!requestId.isEmpty()) {
                lastPending.requestId = requestId;
            }
            lastPending.timestampMs = now;
            showTpaAlert(lastPending);
        } else if (extracted.explicitAcceptCmd != null) {
            // Standalone unambiguous TPA click line without matched header text
            String inferredSender = "Player";
            Matcher pm = CMD_PLAYER_ARG_PATTERN.matcher(extracted.explicitAcceptCmd);
            if (pm.matches()) {
                inferredSender = pm.group(1);
            }
            PendingTpa standalone = new PendingTpa();
            standalone.sender = inferredSender;
            standalone.tpaHere = false;
            standalone.german = extracted.explicitAcceptCmd.startsWith("/tpja");
            standalone.requestId = requestId;
            standalone.acceptCommand = extracted.explicitAcceptCmd;
            standalone.denyCommand = extracted.explicitDenyCmd != null
                    ? extracted.explicitDenyCmd
                    : (standalone.german ? "/nein" : "/tpdeny");
            standalone.timestampMs = now;
            lastPending = standalone;

            showTpaAlert(standalone);
        } else if (!ACTIVE_TPA_IDS.isEmpty() && TPA_RESOLVED_PATTERN.matcher(trimmedLine).find()) {
            dismissMatchingTpa(requestId, trimmedLine);
        }
    }

    private static void dismissMatchingTpa(String requestId, String line) {
        if (requestId != null && !requestId.isEmpty()) {
            String actId = ACTIVE_TPA_BY_REQ_ID.remove(requestId);
            if (actId != null) {
                ACTIVE_TPA_IDS.remove(actId);
                TouchBarAPI.dismissLiveActivity(actId);
                return;
            }
        }
        String lower = line.toLowerCase();
        List<String> matched = new ArrayList<>();
        for (String actId : ACTIVE_TPA_IDS) {
            if (actId.startsWith("tpa:")) {
                String name = actId.substring("tpa:".length());
                if (!name.isEmpty() && !"demo".equals(name) && lower.contains(name)) {
                    matched.add(actId);
                }
            }
        }
        if (matched.isEmpty()) {
            matched.addAll(ACTIVE_TPA_IDS);
        }
        for (String actId : matched) {
            ACTIVE_TPA_IDS.remove(actId);
            ACTIVE_TPA_BY_REQ_ID.values().removeIf(actId::equals);
            TouchBarAPI.dismissLiveActivity(actId);
        }
    }

    private static final class ClickExtraction {
        String acceptCmd;
        String denyCmd;
        String explicitAcceptCmd;
        String explicitDenyCmd;
    }

    private static void extractClickCommands(Component component, boolean allowGenericOrLabel, ClickExtraction out) {
        if (component == null) return;

        ClickEvent clickEvent = component.getStyle().getClickEvent();
        String cmd = null;
        if (clickEvent instanceof ClickEvent.RunCommand runCmd) {
            cmd = runCmd.command();
        } else if (clickEvent instanceof ClickEvent.SuggestCommand suggestCmd) {
            cmd = suggestCmd.command();
        }

        if (cmd != null && !cmd.trim().isEmpty()) {
            String trimmedCmd = cmd.trim();
            if (EXPLICIT_ACCEPT_CMD_PATTERN.matcher(trimmedCmd).matches()) {
                String norm = normalizeCommand(trimmedCmd);
                if (out.explicitAcceptCmd == null) out.explicitAcceptCmd = norm;
                if (out.acceptCmd == null) out.acceptCmd = norm;
            } else if (EXPLICIT_DENY_CMD_PATTERN.matcher(trimmedCmd).matches()) {
                String norm = normalizeCommand(trimmedCmd);
                if (out.explicitDenyCmd == null) out.explicitDenyCmd = norm;
                if (out.denyCmd == null) out.denyCmd = norm;
            } else if (allowGenericOrLabel) {
                if (GENERIC_ACCEPT_CMD_PATTERN.matcher(trimmedCmd).matches()) {
                    if (out.acceptCmd == null) out.acceptCmd = normalizeCommand(trimmedCmd);
                } else if (GENERIC_DENY_CMD_PATTERN.matcher(trimmedCmd).matches()) {
                    if (out.denyCmd == null) out.denyCmd = normalizeCommand(trimmedCmd);
                } else {
                    String ownText = component.getString();
                    String strippedOwn = ownText != null ? ChatFormatting.stripFormatting(ownText) : "";
                    if (strippedOwn != null) {
                        strippedOwn = strippedOwn.trim();
                        if (ACCEPT_LABEL_PATTERN.matcher(strippedOwn).matches() && out.acceptCmd == null) {
                            out.acceptCmd = normalizeCommand(trimmedCmd);
                        } else if (DENY_LABEL_PATTERN.matcher(strippedOwn).matches() && out.denyCmd == null) {
                            out.denyCmd = normalizeCommand(trimmedCmd);
                        }
                    }
                }
            }
        }

        for (Component sibling : component.getSiblings()) {
            extractClickCommands(sibling, allowGenericOrLabel, out);
        }
    }

    private static String normalizeCommand(String cmd) {
        String c = cmd.trim();
        return c.startsWith("/") ? c : ("/" + c);
    }

    private static void showTpaAlert(PendingTpa req) {
        String title = (req.tpaHere ? "TPA Here: " : "TPA: ") + req.sender;
        String subtitle;
        if (req.german) {
            subtitle = req.tpaHere
                    ? "Möchte, dass du zu ihm/ihr kommst"
                    : "Möchte sich zu dir teleportieren";
        } else {
            subtitle = req.tpaHere
                    ? "Wants you to teleport to them"
                    : "Wants to teleport to you";
        }
        if (req.requestId != null && !req.requestId.isEmpty()) {
            subtitle += " • ID " + req.requestId;
        }

        String activityId = "tpa:" + req.sender.toLowerCase();
        ACTIVE_TPA_IDS.add(activityId);
        if (req.requestId != null && !req.requestId.isEmpty()) {
            ACTIVE_TPA_BY_REQ_ID.put(req.requestId, activityId);
        }

        TouchBarLiveActivity alert = TouchBarLiveActivity.builder(activityId)
                .pluginId(PLUGIN_ID)
                .title(title)
                .subtitle(subtitle)
                .titleColor(req.tpaHere ? 0xFFFF55FF : 0xFF55FFFF)
                .subtitleColor(0xFFDDDDDD)
                .backgroundColor(0xFF212121)
                .flashColor(0xFF555555)
                .flashCount(0)
                .dismissible(true)
                .minimizable(true)
                .autoMinimizeAfterMs(6000)
                .compactLabel("TPA")
                .autoCountdownProgress(false)
                .progressStyle(LiveActivityProgressStyle.NONE)
                .iconPlayerHead(req.sender)
                .addButton(LiveActivityButton.builder("accept", "")
                        .sfSymbol("checkmark")
                        .backgroundColor(0xFF1E6B24)
                        .closeOnClick(true)
                        .onClick(() -> {
                            cleanupTpaTracking(activityId, req.requestId);
                            TouchBarAPI.sendPlayerCommand(req.acceptCommand);
                        })
                        .build())
                .addButton(LiveActivityButton.builder("deny", "")
                        .sfSymbol("xmark")
                        .backgroundColor(0xFF7A1C1C)
                        .closeOnClick(true)
                        .onClick(() -> {
                            cleanupTpaTracking(activityId, req.requestId);
                            TouchBarAPI.sendPlayerCommand(req.denyCommand);
                        })
                        .build())
                .onDismiss(() -> cleanupTpaTracking(activityId, req.requestId))
                .durationMs(0)
                .priority(LiveActivityPriority.HIGH)
                .build();

        TouchBarAPI.showLiveActivity(alert);
    }

    private static void cleanupTpaTracking(String activityId, String requestId) {
        ACTIVE_TPA_IDS.remove(activityId);
        if (requestId != null && !requestId.isEmpty()) {
            ACTIVE_TPA_BY_REQ_ID.remove(requestId, activityId);
        }
        ACTIVE_TPA_BY_REQ_ID.values().removeIf(activityId::equals);
    }

    public static void triggerDemoTpaRequest() {
        demoToggleHere = !demoToggleHere;
        Minecraft mc = Minecraft.getInstance();
        String sender = (mc != null && mc.player != null && mc.player.getGameProfile() != null)
                ? mc.player.getGameProfile().name()
                : "Spebelgenenst";

        boolean tpaHere = !demoToggleHere;
        String reqId = tpaHere ? "351" : "350";
        String subtitle = (tpaHere
                ? "Möchte, dass du zu ihm/ihr kommst"
                : "Möchte sich zu dir teleportieren") + " • ID " + reqId;

        String activityId = "tpa:demo";
        ACTIVE_TPA_IDS.add(activityId);
        ACTIVE_TPA_BY_REQ_ID.put(reqId, activityId);

        TouchBarLiveActivity demo = TouchBarLiveActivity.builder(activityId)
                .pluginId(PLUGIN_ID)
                .title((tpaHere ? "TPA Here: " : "TPA: ") + sender)
                .subtitle(subtitle)
                .titleColor(tpaHere ? 0xFFFF55FF : 0xFF55FFFF)
                .subtitleColor(0xFFDDDDDD)
                .backgroundColor(0xFF212121)
                .flashColor(0xFF555555)
                .flashCount(0)
                .dismissible(true)
                .minimizable(true)
                .autoMinimizeAfterMs(6000)
                .compactLabel("TPA")
                .autoCountdownProgress(false)
                .progressStyle(LiveActivityProgressStyle.NONE)
                .iconPlayerHead(sender)
                .addButton(LiveActivityButton.builder("accept", "")
                        .sfSymbol("checkmark")
                        .backgroundColor(0xFF1E6B24)
                        .closeOnClick(true)
                        .onClick(() -> {
                            cleanupTpaTracking(activityId, reqId);
                            sendFeedbackMessage("§a[TouchBar] §fExecuted §e/ja §ffor TPA ID " + reqId + " (" + sender + ")");
                        })
                        .build())
                .addButton(LiveActivityButton.builder("deny", "")
                        .sfSymbol("xmark")
                        .backgroundColor(0xFF7A1C1C)
                        .closeOnClick(true)
                        .onClick(() -> {
                            cleanupTpaTracking(activityId, reqId);
                            sendFeedbackMessage("§c[TouchBar] §fExecuted §e/nein §ffor TPA ID " + reqId + " (" + sender + ")");
                        })
                        .build())
                .onDismiss(() -> cleanupTpaTracking(activityId, reqId))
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
