package cc.fascinated.fascinatedutils.platform;

import cc.fascinated.fascinatedutils.platform.capability.PlatformCapabilities;
import cc.fascinated.fascinatedutils.platform.capability.ShaderPackStatus;
import cc.fascinated.fascinatedutils.platform.client.camera.CameraControl;
import cc.fascinated.fascinatedutils.platform.client.chat.ChatLog;
import cc.fascinated.fascinatedutils.platform.client.chat.ChatDecorator;
import cc.fascinated.fascinatedutils.platform.client.view.ClientView;
import cc.fascinated.fascinatedutils.platform.client.thread.MainThread;
import cc.fascinated.fascinatedutils.platform.client.player.PlayerActions;
import cc.fascinated.fascinatedutils.platform.client.player.PlayerView;
import cc.fascinated.fascinatedutils.platform.client.session.SessionService;
import cc.fascinated.fascinatedutils.platform.client.sound.SoundControl;
import cc.fascinated.fascinatedutils.platform.client.session.WorldIdentity;
import cc.fascinated.fascinatedutils.platform.environment.BuildInfo;
import cc.fascinated.fascinatedutils.platform.environment.desktop.Desktop;
import cc.fascinated.fascinatedutils.platform.environment.ModInstall;
import cc.fascinated.fascinatedutils.platform.environment.resource.ResourceReload;
import cc.fascinated.fascinatedutils.platform.environment.Translator;
import cc.fascinated.fascinatedutils.platform.gui.asset.GuiAssets;
import cc.fascinated.fascinatedutils.platform.gui.text.TextService;
import cc.fascinated.fascinatedutils.platform.gui.screen.WindowMetrics;
import cc.fascinated.fascinatedutils.platform.input.binding.Keybinds;

/**
 * Everything core needs from the running game. The version entrypoint builds it once and unpacks it into the classes that
 * use each part, so no shared class constructs a per-version implementation or reaches a static holder for one.
 *
 * @param build the running mod build
 * @param install where the mod's files live
 * @param capabilities which optimisations this game version provides
 * @param translator the active translations
 * @param window the game window's size and pointer
 * @param keybinds the platform keybind registry
 * @param text text measurement and layout
 * @param assets GUI asset handles
 * @param chatDecorator applies native styling to chat messages
 * @param desktop opens folders and files in the operating system
 * @param client the client's world and screen state
 * @param player the local player's state
 * @param playerActions actions the local player can perform
 * @param session the signed-in account
 * @param chatLog the chat window's messages
 * @param camera the camera a freelook can move
 * @param sounds the game's sound engine controls
 * @param mainThread runs work on the game's main thread
 * @param world identifies the world or server being played
 * @param shaders reports the active shader pack
 * @param resources reloads the game's resources
 */
public record Platform(
        BuildInfo build,
        ModInstall install,
        PlatformCapabilities capabilities,
        Translator translator,
        WindowMetrics window,
        Keybinds keybinds,
        TextService text,
        GuiAssets assets,
        ChatDecorator chatDecorator,
        Desktop desktop,
        ClientView client,
        PlayerView player,
        PlayerActions playerActions,
        SessionService session,
        ChatLog chatLog,
        CameraControl camera,
        SoundControl sounds,
        MainThread mainThread,
        WorldIdentity world,
        ShaderPackStatus shaders,
        ResourceReload resources) {
}
