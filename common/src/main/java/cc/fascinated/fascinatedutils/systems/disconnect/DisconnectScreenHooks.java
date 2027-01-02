package cc.fascinated.fascinatedutils.systems.disconnect;

import cc.fascinated.fascinatedutils.platform.gui.screen.GuiScreens;
import cc.fascinated.fascinatedutils.platform.gui.text.AdventureText;
import cc.fascinated.fascinatedutils.platform.gui.text.MinecraftTextLine;
import cc.fascinated.fascinatedutils.platform.gui.text.TextLine;
import cc.fascinated.fascinatedutils.systems.modules.ModuleRegistry;
import cc.fascinated.fascinatedutils.systems.modules.impl.translation.TranslationModule;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

import java.util.Optional;

/**
 * The disconnect screen behaviour: the reason the server gave is translated line by line through the translation module, and
 * the screen is laid out again when a translation arrives. The disconnect screen mixin only hooks the vanilla layout and
 * delegates here, so the behaviour is written once for every game version.
 */
public class DisconnectScreenHooks {
    /**
     * The disconnect screen that last laid out its reason, which a refresh re-lays out while it is still the open screen.
     */
    private @Nullable Screen screen;
    /**
     * Lays out the screen again, bound by the mixin because the layout method is protected.
     */
    private @Nullable Runnable relayout;

    /**
     * Translates the reason the disconnect screen is laying out. The screen's layout is remembered so it can be laid out again
     * when a translation arrives or a translation setting changes.
     *
     * @param screen   the disconnect screen that is laying out its reason
     * @param reason   the reason as the game sent it, which may be a server kick or a login failure
     * @param relayout the action that lays the screen out again
     * @return the reason to show, which is the game's reason when it has no translated lines
     */
    public @Nullable Component translatedReason(Screen screen, Component reason, Runnable relayout) {
        this.screen = screen;
        this.relayout = relayout;
        Optional<TranslationModule> translationModuleOptional = ModuleRegistry.INSTANCE.getModule(TranslationModule.class);
        if (translationModuleOptional.isEmpty()) {
            return reason;
        }
        TranslationModule translationModule = translationModuleOptional.get();
        // Bound on every call, so the module never lays out a screen that was not yet registered with it.
        translationModule.setDisconnectScreenRefresher(this::refresh);
        TextLine translated = AdventureText.translate(new MinecraftTextLine(reason), translationModule::translateDisconnectScreen);
        return ((MinecraftTextLine) translated).getContents();
    }

    /**
     * Lays the remembered disconnect screen out again, so translated lines that have arrived show up. Does nothing when the
     * game has moved on to another screen.
     */
    private void refresh() {
        if (screen == null || relayout == null || GuiScreens.currentScreen() != screen) {
            return;
        }
        relayout.run();
    }
}
