package cc.fascinated.fascinatedutils.systems.tab;

import cc.fascinated.fascinatedutils.common.setting.impl.SliderSetting;
import cc.fascinated.fascinatedutils.platform.gui.text.AdventureText;
import cc.fascinated.fascinatedutils.platform.gui.text.MinecraftTextLine;
import cc.fascinated.fascinatedutils.platform.gui.text.TextLine;
import cc.fascinated.fascinatedutils.systems.modules.ModuleRegistry;
import cc.fascinated.fascinatedutils.systems.modules.impl.tab.TabModule;
import cc.fascinated.fascinatedutils.systems.modules.impl.translation.TranslationModule;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

import java.util.Optional;

/**
 * The tab list behaviour: the player slot count, the ping column width and the ping labels. The tab overlay mixins only
 * hook the vanilla methods and delegate here, so the behaviour is written once for every game version.
 */
public class TabListHooks {
    private static final int MILLISECONDS_PING_EXTRA_COLUMN_PX = 45;

    /**
     * The tab overlay that last set a header or footer, which {@link #refreshHeaderAndFooter()} sets again.
     */
    private @Nullable PlayerTabOverlay overlay;
    /**
     * The header as the game last sent it, before translation.
     */
    private @Nullable Component header;
    /**
     * The footer as the game last sent it, before translation.
     */
    private @Nullable Component footer;

    /**
     * Returns the number of player slots the tab list shows, honouring the max player slots setting.
     *
     * @param vanillaCount the vanilla slot count
     * @return the configured slot count when the tab module is enabled and the setting is not at its default, otherwise the vanilla count
     */
    public long maxPlayerSlots(long vanillaCount) {
        Optional<TabModule> optionalTabModule = ModuleRegistry.INSTANCE.getModule(TabModule.class);
        if (optionalTabModule.isPresent()) {
            TabModule tabModule = optionalTabModule.get();
            if (!tabModule.isEnabled()) {
                return vanillaCount;
            }
            SliderSetting maxPlayerSlots = tabModule.getMaxPlayerSlots();
            return maxPlayerSlots.isDefault() ? vanillaCount : maxPlayerSlots.getValue().longValue();
        }
        return vanillaCount;
    }

    /**
     * Returns the width of the ping column, widened when the ping is shown in milliseconds.
     *
     * @param vanillaWidth the vanilla column width
     * @return the vanilla width, plus the extra milliseconds column when the tab module shows milliseconds
     */
    public int pingColumnWidth(int vanillaWidth) {
        Optional<TabModule> tabModuleOptional = ModuleRegistry.INSTANCE.getModule(TabModule.class);
        if (tabModuleOptional.isEmpty() || !tabModuleOptional.get().isEnabled() || tabModuleOptional.get().getPingMode().getValue() != TabModule.PingMode.MILLISECONDS) {
            return vanillaWidth;
        }
        return vanillaWidth + MILLISECONDS_PING_EXTRA_COLUMN_PX;
    }

    /**
     * Returns the tab module when it is present and enabled, which is the only state in which the ping icon is replaced.
     * Looked up once per ping icon so the caller can pass the module to the label and colour methods.
     *
     * @return the enabled tab module, or null when the module is absent or disabled
     */
    public TabModule enabledTabModule() {
        Optional<TabModule> tabModuleOptional = ModuleRegistry.INSTANCE.getModule(TabModule.class);
        if (tabModuleOptional.isEmpty() || !tabModuleOptional.get().isEnabled()) {
            return null;
        }
        return tabModuleOptional.get();
    }

    /**
     * Returns the label drawn for a latency when the ping is shown in milliseconds.
     *
     * @param tabModule the enabled tab module the label is built from
     * @param latency   the player's latency in milliseconds
     * @return the millisecond label for the latency
     */
    public Component millisecondsPingLabel(TabModule tabModule, int latency) {
        return ((MinecraftTextLine) tabModule.millisecondsPingLine(latency)).getContents();
    }

    /**
     * Translates the header the game is setting on the tab list. The game's header is remembered so it can be set again when
     * a translation arrives or a translation setting changes.
     *
     * @param overlay the tab overlay that is setting the header
     * @param header  the header as the game sent it, or null to clear it
     * @return the header to show, which is the game's header when it has no translated lines
     */
    public @Nullable Component translatedHeader(PlayerTabOverlay overlay, @Nullable Component header) {
        this.overlay = overlay;
        this.header = header;
        return translate(header);
    }

    /**
     * Translates the footer the game is setting on the tab list. The game's footer is remembered so it can be set again when
     * a translation arrives or a translation setting changes.
     *
     * @param overlay the tab overlay that is setting the footer
     * @param footer  the footer as the game sent it, or null to clear it
     * @return the footer to show, which is the game's footer when it has no translated lines
     */
    public @Nullable Component translatedFooter(PlayerTabOverlay overlay, @Nullable Component footer) {
        this.overlay = overlay;
        this.footer = footer;
        return translate(footer);
    }

    /**
     * Forgets the header and footer of the previous server. The game clears them directly when its tab list resets, which the
     * header and footer setters never see, so a later refresh would otherwise set the old server's lines again.
     */
    public void forgetHeaderAndFooter() {
        overlay = null;
        header = null;
        footer = null;
    }

    /**
     * Sets the remembered header and footer on the tab overlay again, so translated lines that have arrived show up.
     */
    public void refreshHeaderAndFooter() {
        if (overlay == null) {
            return;
        }
        overlay.setHeader(header);
        overlay.setFooter(footer);
    }

    /**
     * Translates one header or footer line by line through the translation module.
     *
     * @param original the component the game sent, or null when it is cleared
     * @return the component to show
     */
    private @Nullable Component translate(@Nullable Component original) {
        if (original == null) {
            return null;
        }
        Optional<TranslationModule> translationModuleOptional = ModuleRegistry.INSTANCE.getModule(TranslationModule.class);
        if (translationModuleOptional.isEmpty()) {
            return original;
        }
        TranslationModule translationModule = translationModuleOptional.get();
        // Bound on every call, so the module never refreshes a tab overlay that was not yet registered with it.
        translationModule.setTabListRefresher(this::refreshHeaderAndFooter);
        TextLine translated = AdventureText.translate(new MinecraftTextLine(original), translationModule::translateTabList);
        return ((MinecraftTextLine) translated).getContents();
    }
}
