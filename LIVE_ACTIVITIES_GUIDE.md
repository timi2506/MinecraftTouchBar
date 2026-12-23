# MinecraftTouchBar — Live Activities Creation Guide

MinecraftTouchBar supports **Apple-style Live Activities** on the MacBook Touch Bar. A Live Activity can appear in two states:

1. **Expanded Banner** — Temporarily takes over the Touch Bar (with an optional **▾** minimize button on the left, symbol/item/player-head icon, title, subtitle, optional progress bar, and up to 2–3 action buttons on the right).
2. **Minimized Pill** — Lives in a **reserved tray on the far right** of the Touch Bar (to the right of the scrollable main widget strip), showing a compact symbol (Minecraft item or custom PNG icon), optional short label, and an optional **progress ring or progress bar** on the right. Tapping a minimized pill expands it back into the full Live Activity banner.

---

## 1. Registering a Plugin

Implement `com.timi2506.minecrafttouchbar.api.MinecraftTouchBarPlugin` and register it in your mod's `fabric.mod.json` under the `"minecrafttouchbar"` entrypoint:

```json
{
  "entrypoints": {
    "minecrafttouchbar": [
      "com.example.mymod.MyTouchBarPlugin"
    ]
  }
}
```

```java
package com.example.mymod;

import com.timi2506.minecrafttouchbar.api.MinecraftTouchBarPlugin;
import com.timi2506.minecrafttouchbar.api.TouchBarAPI;

public class MyTouchBarPlugin implements MinecraftTouchBarPlugin {
    @Override
    public String getPluginId() {
        return "mymod_plugin";
    }

    @Override
    public String getPluginName() {
        return "My Mod Integration";
    }

    @Override
    public String getPluginDescription() {
        return "Shows live timers and alerts on the Touch Bar.";
    }

    @Override
    public void onInitialize() {
        // Register Fabric client events, chat listeners, or custom controls here.
    }
}
```

---

## 2. Showing a Live Activity

Build a `TouchBarLiveActivity` using `TouchBarLiveActivity.builder(id)` and pass it to `TouchBarAPI.showLiveActivity(...)`.

### Example A: Minimizable Progress / Timer Activity (Apple Live Activity Style)

```java
TouchBarLiveActivity timer = TouchBarLiveActivity.builder("boss_respawn")
        .title("Wither Respawn")
        .subtitle("30s remaining")
        .iconItem("minecraft:nether_star")          // Main banner icon
        .compactIconItem("minecraft:nether_star")   // Minimized pill icon (falls back to iconItem if omitted)
        .compactLabel("30s")                        // Optional short label next to icon when minimized
        .accentColor(0xFFAA55FF)                    // ARGB accent color
        .minimizable(true)                          // Shows ▾ minimize button & allows minimizing to right tray
        .startMinimized(false)                      // true = starts directly in the right-hand minimized tray
        .progressStyle(LiveActivityProgressStyle.RING) // NONE, RING (circular), or BAR
        .progressColor(0xFF55FF55)                  // Optional progress indicator ARGB color
        .autoCountdownProgress(true)                // Smoothly counts down from 1.0 -> 0.0 over durationMs
        .durationMs(30_000L)                        // 0 = persistent until dismissed
        .addButton(LiveActivityButton.builder("Cancel", () -> {
            TouchBarAPI.dismissLiveActivity("boss_respawn");
        }).color(0xFFFF5555).build())
        .build();

TouchBarAPI.showLiveActivity(timer);
```

### Example B: Interactive Request Alert (TPA / Party Invite Style)

```java
TouchBarLiveActivity invite = TouchBarLiveActivity.builder("guild_invite")
        .title("Guild Invite")
        .subtitle("From Steve")
        .iconPlayerHead("Steve")                    // Downloads/caches player skin head asynchronously
        .accentColor(0xFF55FFFF)
        .minimizable(true)
        .durationMs(60_000L)
        .autoCountdownProgress(true)
        .progressStyle(LiveActivityProgressStyle.RING)
        .addButton(LiveActivityButton.builder("Accept", () -> {
            // Execute client command or action
        }).color(0xFF55FF55).dismissOnClick(true).build())
        .addButton(LiveActivityButton.builder("Deny", () -> {
            // Execute deny action
        }).color(0xFFFF5555).dismissOnClick(true).build())
        .build();

TouchBarAPI.showLiveActivity(invite);
```

---

## 3. Symbols & Icons

You can set icons for both the expanded banner and the minimized pill:

| Method | Description |
| :--- | :--- |
| `.iconItem("minecraft:diamond_sword")` | Renders a Minecraft item texture on the expanded banner |
| `.iconItemStack(ItemStack)` | Renders a specific `ItemStack` |
| `.iconPlayerHead(String playerName)` | Renders a player's 2D skin head |
| `.iconPng(byte[] pngBytes)` | Renders a custom PNG image |
| `.compactIconItem("minecraft:clock")` | Overrides the icon used in the minimized pill |
| `.compactIconItemStack(ItemStack)` | Overrides the minimized pill icon with an `ItemStack` |
| `.compactIconPlayerHead(String playerName)` | Overrides the minimized pill icon with a player head |
| `.compactIconPng(byte[] pngBytes)` | Overrides the minimized pill icon with a custom PNG |

If no `compactIcon*` is specified, the minimized pill automatically reuses the main `icon*` (PNG, item, or player head).

---

## 4. Progress Indicators & In-Place Updates

You can drive progress either automatically via `.autoCountdownProgress(true)` + `.durationMs(...)`, or manually in real time (e.g. schematic build progress, smelter progress, download progress, cooldowns):

```java
// Manual progress (0.0f to 1.0f)
TouchBarAPI.updateLiveActivityProgress("schematic_build", 0.65f, "65%");
```

For richer in-place updates (changing title, subtitle, compact label, progress, or style without dismissing):

```java
TouchBarAPI.updateLiveActivity("schematic_build", current ->
        current.withProgressUpdate(0.85f, "85%", "425 / 500 blocks placed")
);
```

### Progress Styles (`LiveActivityProgressStyle`)
- `LiveActivityProgressStyle.NONE` — No progress indicator.
- `LiveActivityProgressStyle.RING` — Circular progress ring on the right side of the minimized pill (plus thin bottom progress bar when expanded).
- `LiveActivityProgressStyle.BAR` — Horizontal progress bar on the right side of the minimized pill (and bottom bar when expanded).

---

## 5. Minimizing, Expanding & Dismissing

Users can minimize an expanded Live Activity by tapping **▾**, or expand a minimized pill by tapping it in the right-hand Touch Bar tray. You can also control this programmatically:

```java
TouchBarAPI.minimizeLiveActivity("boss_respawn");
TouchBarAPI.expandLiveActivity("boss_respawn");
TouchBarAPI.dismissLiveActivity("boss_respawn");
TouchBarAPI.dismissAllLiveActivities();
```

Querying active state:
- `TouchBarAPI.isLiveActivityActive()` — returns `true` if an expanded banner is currently displayed.
- `TouchBarAPI.getExpandedLiveActivity()` — returns the current expanded `TouchBarLiveActivity` (or `null`).
- `TouchBarAPI.getMinimizedLiveActivities()` — returns an unmodifiable list of currently minimized `TouchBarLiveActivity` instances.

---

## 6. Best Practices

- **Keep minimized labels short** (e.g. `"30s"`, `"65%"`, `"TPA"`), or omit `.compactLabel(...)` to show just the symbol + progress ring so multiple minimized activities fit comfortably in the right tray.
- **Always use `TouchBarAPI`** rather than internal classes under `client.*` so your mod remains compatible across Minecraft `26.2`, `26.3`, `26.4`, and `26.4.1`.
- **Honor user settings**: `TouchBarAPI.showLiveActivity(...)` automatically respects the user's global Live Activities toggle and per-plugin enable/disable setting in the Touch Bar config screen.
