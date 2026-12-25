<img align="left" width="80" height="80" alt="Logo" src="https://github.com/timi2506/MinecraftTouchBar/blob/main/src/main/resources/assets/minecrafttouchbar/icon.png?raw=true" />

# MinecraftTouchBar
Minecraft 26.1 – 26.4.1 · Fabric Loader 0.18.4+ · macOS 10.12.2+ (Touch Bar)

<br clear="left" />

A Minecraft Mod that allows using the Touch Bar on supported MacBooks to enhance your Minecraft Gameplay

I created this mod since i was sick of my Touch Bar being just a black bar (or even worse: Static Function Keys) while playing Minecraft so I decided to make this mod. Be advised this mod was created using Gemini 4 Neon since I do not know Java. I have tested every feature myself on my own Mac (MacBook Pro M1 13" on macOS 27.4 + Minecraft 26.4.1 and 26.2). If you have any issues feel free to [open an issue](https://github.com/timi2506/MinecraftTouchBar/issues/new/choose)

## Features
### Customization
You can customize the Touch Bar to your liking with the items you want and reorder them how you like them most.

<img width="1680" height="1050" alt="Screenshot 2026-12-25 at 21 25 10" src="https://github.com/user-attachments/assets/5145b066-6dd3-4c78-929b-907fd03c1854" />

<img width="1004" height="30" alt="Touch Bar Shot 2026-12-25 at 21 25 13" src="https://github.com/user-attachments/assets/ef8cf12c-d8f7-42ea-a31a-5d1215d60540" />


You can also create sub-menus to fit even more items into the Touch Bar while keeping the main menu clean or if you want to group items together.

<img width="1680" height="1050" alt="Screenshot 2026-12-25 at 21 29 32" src="https://github.com/user-attachments/assets/0c1ae8be-2858-486a-80e5-889731285757" />


Lastly, you can also create Profiles to apply a certain Touch Bar Configuration per Server/World.

<img width="1680" height="1050" alt="Screenshot 2026-12-25 at 21 31 19" src="https://github.com/user-attachments/assets/bf88074e-f832-4692-b9fd-a88b22e7d6b5" />

### Third Party Integration
MinecraftTouchBar offers custom integrations other mods can offer (this requires the developer to integrate it themselves except for Litematica for which i have already added some controls.)

<img width="1680" height="1050" alt="Screenshot 2026-12-25 at 21 30 09" src="https://github.com/user-attachments/assets/e28d3e30-946b-420d-b9bb-a5237cc47dee" />


Run custom Commands with just one button using Command Macros

<img width="1680" height="1050" alt="Screenshot 2026-12-25 at 21 29 56" src="https://github.com/user-attachments/assets/7caace0b-0dd9-4575-99f1-794b981e5b2c" />


Party and Teleport Requests (Party invites optimized for Hypixel, if you want Integration for other servers where it doesn't work let me know)

<img width="1004" height="30" alt="Touch Bar Shot 2026-12-25 at 21 30 39" src="https://github.com/user-attachments/assets/4edc1b9b-3232-4406-ad40-eacf9e14e3f7" />


Live Activities allow other Mods (given the Developer integrates them, more on that below) and things like TPA, Party Invites and Achievements.

<img width="1004" height="30" alt="Touch Bar Shot 2026-12-25 at 21 30 37" src="https://github.com/user-attachments/assets/f11891ec-57d4-4c20-b3e2-a8cb0751be13" />

<img width="1004" height="30" alt="Touch Bar Shot 2026-12-25 at 21 30 24" src="https://github.com/user-attachments/assets/d30605ed-ff89-4016-b81c-aa48f01a3ff0" />

<img width="1680" height="1050" alt="image" src="https://github.com/user-attachments/assets/0f11d033-5c0e-4a39-85e2-9e645ebab1f9" />

## Configuring the Touch Bar
### 1. Mod Menu (easiest if you have Mod Menu)
If you already have the [Mod Menu](https://modrinth.com/mod/modmenu) Mod this is the easiest, just go to the Pause Menu -> Mods -> MinecraftTouchBar

<img width="1680" height="1050" alt="image" src="https://github.com/user-attachments/assets/854acf6a-7b4b-4908-a491-47d248d2c9e5" />


### 2. Command (if you don't have Mod Menu)
If you don't have Mod Menu or prefer commands, type /touchbar in chat to open the configuration UI.

<img width="358" height="88" alt="image" src="https://github.com/user-attachments/assets/5f714559-c153-4e27-8eb3-0468d6342c1e" />


## For Developers
DISCLAIMER: This Part of the Readme was written by AI (the part before was written by hand), as it knows the codebase best and i don't know Java.

If you want your own mod to show things on the Touch Bar, you don't need any hard dependency—just implement `MinecraftTouchBarPlugin` and add the `"minecrafttouchbar"` entrypoint to your `fabric.mod.json`:

```json
{
  "entrypoints": {
    "minecrafttouchbar": [
      "com.example.mymod.MyTouchBarPlugin"
    ]
  }
}
```

### Live Activities
Live Activities let your mod pop up a banner across the Touch Bar (with an item icon or player head, a title, a subtitle, an optional progress indicator, and action buttons on the right). If you set them to be minimizable, they can also shrink down into the small tray on the far right of the Touch Bar (either when the player taps the minimize arrow or automatically after a few seconds) so they stay out of the way until tapped again.

```java
TouchBarLiveActivity activity = TouchBarLiveActivity.builder("party_invite")
        .pluginId("mymod")
        .title("Party Invite")
        .subtitle("From Steve")
        .iconPlayerHead("Steve")
        .minimizable(true)
        .autoMinimizeAfterMs(6000)
        .durationMs(0)
        .addButton(LiveActivityButton.builder("accept", "")
                .sfSymbol("checkmark")
                .backgroundColor(0xFF1E6B24)
                .closeOnClick(true)
                .onClick(() -> TouchBarAPI.sendPlayerCommand("/party accept Steve"))
                .build())
        .addButton(LiveActivityButton.builder("deny", "")
                .sfSymbol("xmark")
                .backgroundColor(0xFF7A1C1C)
                .closeOnClick(true)
                .onClick(() -> TouchBarAPI.sendPlayerCommand("/party deny Steve"))
                .build())
        .build();

TouchBarAPI.showLiveActivity(activity);
```

You can also update progress on the fly with `TouchBarAPI.updateLiveActivityProgress(...)`, or minimize, expand, and dismiss activities with `minimizeLiveActivity(...)`, `expandLiveActivity(...)`, and `dismissLiveActivity(...)`. For all options (like progress rings, custom PNG icons, and priority levels), check out [LIVE_ACTIVITIES_GUIDE.md](https://github.com/timi2506/MinecraftTouchBar/blob/main/LIVE_ACTIVITIES_GUIDE.md).

### Actions
Other mods can also register their own Touch Bar buttons, toggles, hold-to-activate keys, and live status badges (like coordinates or FPS). Everything you register automatically shows up under your mod's own tab in the Touch Bar settings sidebar (with your mod's icon), and if you attach settings options to an item, players get a settings cog right on that item. You can even bundle multiple controls into a one-click preset sub-menu.

```java
@Override
public void onInitializeTouchBar(TouchBarAPI api) {
    TouchBarAPI.registerControl(
            TouchBarControl.builder("fullbright")
                    .pluginId(getPluginId())
                    .label("Fullbright")
                    .kind(TouchBarControlKind.TOGGLE)
                    .iconItem("minecraft:glowstone_dust")
                    .stateSupplier(() -> MyModConfig.fullbright)
                    .onToggle(enabled -> MyModConfig.fullbright = enabled)
                    .addOption(TouchBarControlOption.toggle(
                            "smooth", "Smooth Transition", "Fade brightness smoothly", true
                    ))
                    .build()
    );

    // Optional: bundle controls into a 1-click sub-menu in the config screen
    TouchBarAPI.registerPresetMenu(
            getPluginId(),
            "My Mod",
            "minecraft:nether_star",
            List.of("plugin:fullbright")
    );
}
```

For the full list of builder options, holdable keys, live badges, and custom config screens, check out [PLUGIN_CONTROLS_GUIDE.md](https://github.com/timi2506/MinecraftTouchBar/blob/main/PLUGIN_CONTROLS_GUIDE.md).
