# Changelog

## 2027-01-02

### Highlights
- **Translation:** a new module translates chat written in other languages into yours. It is on by default and sends those messages to translate.fascinated.cc
- **Translation:** tab list headers and footers, disconnect reasons and server descriptions are translated too
- **Server list:** opening the multiplayer screen no longer crashes the game `26.4.1`

### Other changes
- **Translation:** translated chat and servers show a globe icon; hover it to see the original text
- **Translation:** you can choose the language to translate into from a dropdown list in settings
- **Sizes:** file and memory sizes no longer show trailing zeros

## 2027-01-01

### Highlights
- **Interface:** every Alumite screen has a new neutral glass design that blurs the game behind it
- **Interface:** menus follow your GUI scale, so controls are the same size as Minecraft's own
- **Settings:** the settings screen is redesigned with clearer groups and collapsed sub-settings
- **Account:** a failed token refresh no longer logs you out
- **Obfuscated text:** scrambled `&k` text is much faster to draw, so large amounts of it no longer drop your FPS as much
- **Background FPS:** your framerate is limited to 15 while the game window is in the background, and you can change the limit or turn it off in settings
- **Turbo rendering:** Turbo no longer hides things you should see, such as distant players, items and armour stands, name tags and glowing outlines behind walls, and leashes

### Other changes
- **Interface:** the blur behind Alumite screens no longer shows as coloured noise with some launchers `26.3-26.4.1`
- **Interface:** new icons throughout
- **Interface:** tooltips are smaller, wrap long text and stay off the screen edge
- **Interface:** scrolling one step at a time is smooth
- **Interface:** Escape clears a search before it closes the screen
- **Interface:** clicking a disabled control no longer activates the row behind it
- **Interface:** switches no longer animate by mistake when rows appear or disappear
- **Settings:** your scroll position and search are kept when you come back from another screen
- **Settings:** HUD settings have their own group
- **Colour picker:** redesigned, and the right end of the hue bar gives red again
- **HUD editor:** redesigned, and closing it returns to settings when you opened it from there
- **Waypoints:** the waypoint screens are redesigned
- **Waypoints:** Enter saves a waypoint or a profile name
- **Screenshots:** the gallery opens full screen and long names are shortened
- **Pause menu:** the Alumite buttons are redesigned
- **Toasts:** notifications are redesigned
- **World size:** the size is no longer cut off in the world list
- **Scoreboard:** sidebars with a custom server frame are laid out correctly
- **Turbo rendering:** the Turbo Weather option is removed
- **Turbo rendering:** mobs behind walls keep their shadows when a shader pack is on
- **Turbo rendering:** the backs of item frames and maps show again
- **Turbo rendering:** mobs hidden behind walls no longer freeze their animations
- **Turbo rendering:** end gateways no longer disappear
- **Performance:** saving chat history and reading CPU usage no longer cause short stutters
- **Flight:** the flight speed boost uses your sprint binding
- **Window:** the window title starts with Alumite and the mod version
- **Mod list:** Alumite shows its own icon
- **Settings:** the settings menu is larger and keeps the same shape on every screen
- **Settings:** hovering a module in the list shows what it does
- **Settings:** new buttons reset a single setting or all settings to default
- **Settings:** module and setting descriptions are rewritten in plain language, and tooltips that only repeated the name are gone
- **Pause menu:** a new Mods button
- **Pause menu:** the Alumite buttons fill their frame
- **Debug screen:** the [Alumite] prefix is no longer repeated on each line `26.4.1`
- **McUtils:** the module is removed

## 2026-12-31

### Highlights
- **Versions:** Alumite runs on Minecraft 1.21.11, 26.1.2, 26.2, 26.3 and 26.4.1
- **Settings:** values this version cannot read are kept when saving instead of being dropped

### Other changes
- **Entities:** entities hidden by culling keep updating normally `26.3-26.4.1`
- **Block outline:** the outline and block colours can be changed in settings
- **Waypoints:** the death waypoint colour can be changed in settings
- **Waypoints:** labels keep the world's field of view `1.21.11`
- **Keyboard:** letter shortcuts such as Ctrl+C follow your keyboard layout
- **Exit:** the game closes even while background tasks are still running
- **Screenshots:** the gallery no longer overflows
- **Screenshots:** arrow keys are ignored while the delete popup is open
- **Updates:** an update is checked before it is staged
- **Updates:** the Windows updater handles folder paths with non-ASCII characters
- **HUD:** widget text follows the selected language
- **Screens:** clicks and keys keep working after the window is resized
- **Profiles:** a profile name can be changed to a different capitalisation
- **Profiles:** an unreadable default profile is kept instead of being replaced
- **Settings:** a config file is never overwritten when it cannot be backed up
- **Saving:** files are written through a temp file, so an interrupted save cannot leave them half written
- **Chat:** history is kept when a line is not valid UTF-8
- **McUtils:** timers start once the game has finished starting
- **Vibrancy:** spectator post effects are no longer replaced `1.21.11/26.2-26.4.1`
- **Vibrancy:** the world renders correctly with vibrancy and blur on 26.2 `26.2`
- **Blur:** the box blur effect renders on 1.21.11 `1.21.11`
