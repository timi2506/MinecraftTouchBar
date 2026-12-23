package com.timi2506.minecrafttouchbar.client.config;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

public class ProfileEntry {
    public String id;
    public String name;
    public List<String> activeWidgetIds;
    public List<String> autoApplyServers;
    /** Optional per-profile alignment override: "", "left", or "center". */
    public String touchBarAlignment;

    public ProfileEntry() {
        this.id = UUID.randomUUID().toString().substring(0, 8);
        this.name = "New Profile";
        this.activeWidgetIds = new ArrayList<>();
        this.autoApplyServers = new ArrayList<>();
        this.touchBarAlignment = "";
    }

    public ProfileEntry(String id, String name, List<String> activeWidgetIds, List<String> autoApplyServers, String touchBarAlignment) {
        this.id = (id == null || id.isBlank()) ? UUID.randomUUID().toString().substring(0, 8) : id;
        this.name = (name == null || name.isBlank()) ? "Profile" : name;
        this.activeWidgetIds = activeWidgetIds != null ? new ArrayList<>(activeWidgetIds) : new ArrayList<>();
        this.autoApplyServers = autoApplyServers != null ? new ArrayList<>(autoApplyServers) : new ArrayList<>();
        this.touchBarAlignment = touchBarAlignment != null ? touchBarAlignment : "";
    }

    public boolean matchesServer(String worldOrServer) {
        if (worldOrServer == null || worldOrServer.isBlank() || autoApplyServers == null || autoApplyServers.isEmpty()) {
            return false;
        }
        String target = normalizeTarget(worldOrServer);
        String targetNoPort = stripPort(target);

        for (String rawPattern : autoApplyServers) {
            if (rawPattern == null || rawPattern.isBlank()) continue;
            String pattern = normalizeTarget(rawPattern);
            if (pattern.equals(target) || pattern.equals(targetNoPort)) {
                return true;
            }
            if (pattern.startsWith("*.")) {
                String suffix = pattern.substring(1); // ".domain.com"
                String root = pattern.substring(2);   // "domain.com"
                if (targetNoPort.equals(root) || targetNoPort.endsWith(suffix)) {
                    return true;
                }
            } else if (!pattern.contains(":") && !pattern.contains(" ") && targetNoPort.endsWith("." + pattern)) {
                // Allow bare domain like "hypixel.net" to match "mc.hypixel.net"
                return true;
            }
        }
        return false;
    }

    private static String normalizeTarget(String s) {
        String trimmed = s.trim().toLowerCase(Locale.ROOT);
        if (trimmed.endsWith(".")) {
            trimmed = trimmed.substring(0, trimmed.length() - 1);
        }
        return trimmed;
    }

    private static String stripPort(String s) {
        int colon = s.lastIndexOf(':');
        if (colon > 0 && s.indexOf(']') < colon) {
            String after = s.substring(colon + 1);
            if (after.chars().allMatch(Character::isDigit)) {
                return s.substring(0, colon);
            }
        }
        return s;
    }

    public String formatServersCsv() {
        if (autoApplyServers == null || autoApplyServers.isEmpty()) return "";
        return String.join(", ", autoApplyServers);
    }

    public void setServersFromCsv(String csv) {
        List<String> parsed = new ArrayList<>();
        if (csv != null && !csv.isBlank()) {
            for (String part : csv.split("[,\\n]+")) {
                String trimmed = part.trim();
                if (!trimmed.isEmpty() && !parsed.contains(trimmed)) {
                    parsed.add(trimmed);
                }
            }
        }
        this.autoApplyServers = parsed;
    }
}
