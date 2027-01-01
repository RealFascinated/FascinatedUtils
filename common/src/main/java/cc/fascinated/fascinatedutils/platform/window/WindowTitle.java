package cc.fascinated.fascinatedutils.platform.window;

import cc.fascinated.fascinatedutils.platform.environment.BuildInfo;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;

import java.util.Optional;

/**
 * Prefixes the game window title with the running mod name and version, so the window shows
 * "Alumite/&lt;mod version&gt; - &lt;vanilla title&gt;". The version comes from the loader metadata so it
 * always matches the jar that is actually running.
 */
public class WindowTitle {
    /**
     * The shared instance used by the window title mixin.
     */
    public static final WindowTitle INSTANCE = new WindowTitle();

    private static final String MOD_NAME = "Alumite";

    private final String modVersion;

    /**
     * Reads the mod version from the loader metadata once, when the title is first needed.
     */
    private WindowTitle() {
        Optional<ModContainer> modContainer = FabricLoader.getInstance().getModContainer(BuildInfo.MOD_ID);
        this.modVersion = modContainer.map(container -> container.getMetadata().getVersion().getFriendlyString()).orElse("?");
    }

    /**
     * Builds the window title from the vanilla title.
     *
     * @param vanillaTitle the title vanilla would show without the mod
     * @return the title with the mod name and version in front
     */
    public String apply(String vanillaTitle) {
        return MOD_NAME + "/" + modVersion + " - " + vanillaTitle;
    }
}
