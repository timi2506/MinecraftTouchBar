# MinecraftTouchBar — Custom Plugin Controls Guide

In addition to Live Activities, third-party mods can register **custom Touch Bar controls** (buttons, toggles, hold-to-activate keys, dynamic status badges, and 1-click preset sub-menus). Registered controls appear under your mod's own entry (with your mod's icon) in the Touch Bar Config Screen sidebar, where users can drag or click `+` to place them anywhere on their main Touch Bar or inside sub-menus.

Because the main Touch Bar widget area is horizontally scrollable, users can add as many custom controls as they want without running out of space.

---

## 1. Entrypoint Setup

Implement `MinecraftTouchBarPlugin` and register it in `fabric.mod.json` under `"minecrafttouchbar"`:

```json
{
  "entrypoints": {
    "minecrafttouchbar": [
      "com.example.mymod.MyTouchBarPlugin"
    ]
  }
}
```

Register your controls inside `onInitializeTouchBar(TouchBarAPI api)`:

```java
@Override
public void onInitializeTouchBar(TouchBarAPI api) {
    registerMyControls();
}
```

---

## 2. Control Types (`TouchBarControlKind`)

| Kind | Behavior |
| :--- | :--- |
| `TouchBarControlKind.BUTTON` | Fires `onClick` once when tapped on the Touch Bar. |
| `TouchBarControlKind.TOGGLE` | Flips an active boolean state on tap (or reads `stateSupplier`) and highlights in its `activeColor` when active. |
| `TouchBarControlKind.HOLD_KEY` | Fires `onPress` on touch-down and `onRelease` on touch-up (ideal for zoom, freelook, or push-to-talk). |
| `TouchBarControlKind.STATUS_BADGE` | Read-only or clickable live badge whose text is polled from `labelSupplier` (e.g. FPS, CPS, biome, ping). |

---

## 3. Examples

### A. Action Button with Item Icon

```java
TouchBarAPI.registerControl(
    TouchBarControl.builder("quick_home")
        .pluginId("mymod")
        .label("Home")
        .kind(TouchBarControlKind.BUTTON)
        .iconItem("minecraft:red_bed")
        .backgroundColor(0xFF283A52)
        .onClick(() -> {
            // Run your mod action or send command
        })
        .build()
);
```

### B. Toggle Button (with Live State Supplier)

```java
TouchBarAPI.registerControl(
    TouchBarControl.builder("fullbright")
        .pluginId("mymod")
        .label("Fullbright")
        .kind(TouchBarControlKind.TOGGLE)
        .iconItem("minecraft:glowstone_dust")
        .backgroundColor(0xFF2A2635)
        .activeColor(0xFF227830)
        .stateSupplier(() -> MyModConfig.isFullbrightEnabled())
        .onToggle(newState -> {
            MyModConfig.setFullbrightEnabled(newState);
        })
        .build()
);
```

### C. Hold Key (Touch-Down / Touch-Up)

```java
TouchBarAPI.registerControl(
    TouchBarControl.builder("zoom_hold")
        .pluginId("mymod")
        .label("Zoom")
        .kind(TouchBarControlKind.HOLD_KEY)
        .iconItem("minecraft:spyglass")
        .backgroundColor(0xFF233945)
        .onPress(() -> MyZoomMod.setZooming(true))
        .onRelease(() -> MyZoomMod.setZooming(false))
        .build()
);
```

### D. Dynamic Status Badge

```java
TouchBarAPI.registerControl(
    TouchBarControl.builder("coords_badge")
        .pluginId("mymod")
        .label("Coords")
        .kind(TouchBarControlKind.STATUS_BADGE)
        .iconItem("minecraft:compass")
        .labelSupplier(() -> {
            var player = Minecraft.getInstance().player;
            if (player == null) return "Coords";
            return (int) player.getX() + ", " + (int) player.getY() + ", " + (int) player.getZ();
        })
        .onClick(() -> MyMod.copyCoordsToClipboard())
        .build()
);
```

---

## 4. Registering a Preset Sub-Menu

If your mod provides several controls, you can also register a **Preset Sub-Menu**. It appears as a `+ Menu: <Name>` button at the top of the **Mod Controls** tab so users can add all of your mod's controls inside a collapsible Touch Bar menu with one click:

```java
TouchBarAPI.registerPresetMenu(
    "mymod",
    "My Mod",
    "minecraft:nether_star",
    List.of(
        "plugin:fullbright",
        "plugin:zoom_hold",
        "plugin:coords_badge"
    )
);
```

Note the widget ID format for plugin controls: `"plugin:<controlId>"` (also accessible via `control.getWidgetId()`).

---

## 5. Updating & Unregistering Controls at Runtime

- `TouchBarAPI.updateControl(TouchBarControl updatedControl)` — Immediately replaces/updates a registered control's label, icon, or state on the Touch Bar.
- `TouchBarAPI.refreshControl("fullbright")` — Forces an immediate re-evaluation of `labelSupplier` and `stateSupplier` for the given control ID.
- `TouchBarAPI.unregisterControl("quick_home")` — Removes a control by ID and refreshes the Touch Bar if it was active.

---

## 6. Builder Options Reference (`TouchBarControl.Builder`)

- `.pluginId(String)` — Your plugin ID.
- `.label(String)` — Display text (default fallback when no `labelSupplier` is set).
- `.kind(TouchBarControlKind)` — `BUTTON`, `TOGGLE`, `HOLD_KEY`, or `STATUS_BADGE`.
- `.iconItem(String itemId)` — Minecraft item ID (e.g. `"minecraft:emerald"`).
- `.iconPng(byte[] pngBytes)` — Custom PNG icon bytes.
- `.iconOnly(boolean)` — If `true`, shows only the icon on the Touch Bar.
- `.backgroundColor(int argb)` — Default background tint/accent color (`0xFF...`).
- `.activeColor(int argb)` — Active tint color for `TOGGLE` controls (`0xFF227830` by default).
- `.progressColor(int argb)` — Progress bar color when `progressSupplier` is used.
- `.onClick(Runnable)` — Click callback (`BUTTON`, `TOGGLE`, `STATUS_BADGE`).
- `.onToggle(Consumer<Boolean>)` — Called with the new boolean state on `TOGGLE` tap.
- `.onPress(Runnable)` / `.onRelease(Runnable)` — Touch-down / touch-up callbacks for `HOLD_KEY`.
- `.labelSupplier(Supplier<String>)` — Dynamic text polled periodically while in-game.
- `.stateSupplier(BooleanSupplier)` — Dynamic active state polled periodically for `TOGGLE` controls.
- `.progressSupplier(DoubleSupplier)` — Dynamic `0.0`–`1.0` progress indicator polled periodically.
- `.addOption(TouchBarControlOption)` / `.options(List<TouchBarControlOption>)` — Declarative options shown when the user clicks the settings cog on this control.
- `.configScreen(Function<Screen, Screen>)` — Optional custom Fabric `Screen` factory for advanced configuration.

---

## 7. Per-Item Configuration (Settings Cog)

Each registered control (or `MinecraftTouchBarPlugin`) can expose its own settings menu. When options or a custom screen are present, MinecraftTouchBar automatically draws a **settings cog icon** directly on that item's card in **Mod Controls** (or **Live Activities & Plugins**).

### Declarative Options (`TouchBarControlOption`)

Supported option types:
- `TouchBarControlOption.toggle(key, label, description, defaultValue [, onChange])`
- `TouchBarControlOption.integer(key, label, description, defaultValue, min, max, step [, onChange])`
- `TouchBarControlOption.text(key, label, description, defaultValue [, onChange])`
- `TouchBarControlOption.choice(key, label, description, defaultValue, choices [, onChange])`

```java
TouchBarControl zoomCtrl = TouchBarControl.builder("zoom_hold")
    .pluginId("mymod")
    .label("Zoom")
    .kind(TouchBarControlKind.HOLD_KEY)
    .iconItem("minecraft:spyglass")
    .addOption(TouchBarControlOption.integer(
        "fov", "Zoom FOV", "Target field of view while holding", 30, 10, 70, 5,
        newFov -> MyZoomMod.setTargetFov(newFov)
    ))
    .addOption(TouchBarControlOption.toggle(
        "smoothCamera", "Smooth Camera", "Enable cinematic camera while zooming", true
    ))
    .onPress(() -> {
        int fov = TouchBarAPI.getControlIntOption("zoom_hold", "fov", 30);
        boolean smooth = TouchBarAPI.getControlBooleanOption("zoom_hold", "smoothCamera", true);
        MyZoomMod.startZoom(fov, smooth);
    })
    .onRelease(() -> MyZoomMod.stopZoom())
    .build();

TouchBarAPI.registerControl(zoomCtrl);
```

### Reading & Writing Option Values

- `control.getBooleanOption(key, defaultValue)` / `TouchBarAPI.getControlBooleanOption(controlId, key, defaultValue)`
- `control.getIntOption(key, defaultValue)` / `TouchBarAPI.getControlIntOption(controlId, key, defaultValue)`
- `control.getStringOption(key, defaultValue)` / `TouchBarAPI.getControlStringOption(controlId, key, defaultValue)`
- `TouchBarAPI.setControlOption(controlId, key, value)`

Values are persisted automatically in `config/minecrafttouchbar.json`.

### Custom Fabric Config Screen (Optional)

You can attach a custom `Screen` either alongside declarative options (adds an **Open Mod Screen** button to the item's settings modal) or by itself (clicking the cog opens your screen directly):

```java
TouchBarControl.builder("mymod_panel")
    .pluginId("mymod")
    .label("Mod Menu")
    .configScreen(parentScreen -> new MyModSettingsScreen(parentScreen))
    .onClick(() -> MyMod.openQuickOverlay())
    .build();
```

Plugins can also override `getOptions()`, `hasConfigScreen()`, and `createConfigScreen(Screen parent)` on `MinecraftTouchBarPlugin` to expose plugin-wide settings from the **Live Activities & Plugins** tab.
