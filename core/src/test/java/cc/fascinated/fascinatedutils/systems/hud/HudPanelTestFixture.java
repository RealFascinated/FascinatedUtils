package cc.fascinated.fascinatedutils.systems.hud;

import cc.fascinated.fascinatedutils.client.branding.ModUiTextures;
import cc.fascinated.fascinatedutils.platform.environment.Translator;
import cc.fascinated.fascinatedutils.platform.gui.text.TextLine;
import cc.fascinated.fascinatedutils.platform.gui.text.TextService;
import cc.fascinated.fascinatedutils.platform.hud.HudInputSignature;
import cc.fascinated.fascinatedutils.platform.input.binding.BindingHandle;
import cc.fascinated.fascinatedutils.platform.input.binding.InputBinding;
import cc.fascinated.fascinatedutils.platform.input.binding.Keybinds;
import cc.fascinated.fascinatedutils.systems.hud.appearance.HudDefaults;
import cc.fascinated.fascinatedutils.systems.hud.panel.HudComposeContext;
import cc.fascinated.fascinatedutils.systems.hud.panel.HudPanel;
import cc.fascinated.fascinatedutils.gui.core.compose.UiNode;
import cc.fascinated.fascinatedutils.systems.modules.metadata.ModuleId;
import cc.fascinated.fascinatedutils.systems.settings.Settings;
import net.kyori.adventure.text.Component;
import org.jspecify.annotations.Nullable;

/**
 * Builds HUD panels and their host module without a game, so HUD layout rules can be tested directly.
 */
public class HudPanelTestFixture {
    private static final Translator TRANSLATOR = new Translator() {
        @Override
        public String translate(String key, Object... arguments) {
            return key;
        }

        @Override
        public boolean has(String key) {
            return false;
        }

        @Override
        public int generation() {
            return 0;
        }

        @Override
        public String language() {
            return "en_us";
        }
    };

    private static final TextService TEXT_SERVICE = new TextService() {
        @Override
        public TextLine miniMessage(String source) {
            return null;
        }

        @Override
        public TextLine component(Component component) {
            return null;
        }

        @Override
        public int width(String text, boolean bold, boolean guiFont) {
            return 0;
        }

        @Override
        public int lineHeight(boolean guiFont) {
            return 9;
        }

        @Override
        public void clearCaches() {
        }
    };

    /**
     * Creates a host module that owns panels in tests. Its panels draw chrome by default.
     *
     * @return a host module with default settings
     */
    public static HudHostModule createHost() {
        return new TestHudHost();
    }

    /**
     * A host module with the shared appearance settings, which panels read when they draw chrome.
     */
    public static class TestHudHost extends HudHostModule {
        /**
         * Creates a host with default appearance settings.
         */
        public TestHudHost() {
            super(TRANSLATOR, TEXT_SERVICE, ModuleId.BLUR, ModUiTextures.DROPLET, HudDefaults.builder().build());
            addAppearanceSettings(false);
        }
    }

    /**
     * Creates a settings object whose keybinds are inert; only the seamless panels toggle matters to the merger.
     *
     * @return settings with default values
     */
    public static Settings createSettings() {
        BindingHandle idleBinding = new BindingHandle() {
            @Override
            public boolean isDown() {
                return false;
            }

            @Override
            public void bind(InputBinding binding) {
            }

            @Override
            public String label() {
                return "";
            }

            @Override
            public boolean isDefault() {
                return true;
            }

            @Override
            public void reset() {
            }
        };
        Keybinds keybinds = new Keybinds() {
            @Override
            public BindingHandle register(String translationKey, String defaultName) {
                return idleBinding;
            }

            @Override
            public BindingHandle register(String translationKey, String defaultName, Runnable callback) {
                return idleBinding;
            }
        };
        return new Settings(TRANSLATOR, null, keybinds, null, () -> {
        });
    }

    /**
     * Creates a panel at a fixed position and committed size with scale 1.
     *
     * @param host the host module that owns the panel
     * @param panelId the panel id
     * @param positionX the left edge in canvas pixels
     * @param positionY the top edge in canvas pixels
     * @param width the committed layout width before scaling
     * @param height the committed layout height before scaling
     * @return the placed panel
     */
    public static TestHudPanel createPanel(HudHostModule host, String panelId, float positionX, float positionY, float width, float height) {
        TestHudPanel panel = new TestHudPanel(host, panelId);
        panel.getHudState().setPositionX(positionX);
        panel.getHudState().setPositionY(positionY);
        panel.getHudState().setScale(1f);
        panel.getHudState().setCommittedLayoutWidth(width);
        panel.getHudState().setCommittedLayoutHeight(height);
        return panel;
    }

    /**
     * A panel with no content, whose size comes only from its committed layout.
     */
    public static class TestHudPanel extends HudPanel {
        /**
         * Creates an empty panel owned by the given host.
         *
         * @param host the host module that owns the panel
         * @param panelId the panel id
         */
        public TestHudPanel(HudHostModule host, String panelId) {
            super(host, TEXT_SERVICE, panelId, 0f);
        }

        @Override
        protected void hashInputs(HudInputSignature signature) {
        }

        @Override
        protected @Nullable UiNode compose(HudComposeContext context) {
            return null;
        }
    }
}
