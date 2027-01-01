# Changelog

## 2027-01-01

### Highlights
- **Account:** a failed token refresh no longer logs you out

### Other changes
- **Turbo rendering:** the Turbo Weather option is removed
- **Flight:** the flight speed boost uses your sprint binding
- **Window:** the window title starts with Alumite and the mod version
- **Mod list:** Alumite shows its own icon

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
