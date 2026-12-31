package cc.fascinated.fascinatedutils.systems.modules.impl.vibrancy;

import cc.fascinated.fascinatedutils.platform.capability.MinecraftShaderPackStatus;
import cc.fascinated.fascinatedutils.platform.capability.ShaderPackStatus;
import cc.fascinated.fascinatedutils.platform.environment.MinecraftResourceReload;
import cc.fascinated.fascinatedutils.platform.environment.ResourceReload;
import cc.fascinated.fascinatedutils.platform.gui.AssetId;
import cc.fascinated.fascinatedutils.platform.environment.Translator;
import cc.fascinated.fascinatedutils.event.impl.ClientTickEvent;
import cc.fascinated.fascinatedutils.gui.toast.Toast;
import cc.fascinated.fascinatedutils.systems.modules.Module;
import cc.fascinated.fascinatedutils.systems.modules.ModuleCategory;
import cc.fascinated.fascinatedutils.systems.modules.ModuleId;
import cc.fascinated.fascinatedutils.systems.modules.ModuleRestriction;
import meteordevelopment.orbit.EventHandler;
import net.kyori.adventure.text.Component;
import org.jspecify.annotations.Nullable;

public class VibrancyModule extends Module {
    private static final ShaderPackStatus SHADER_PACK_STATUS = new MinecraftShaderPackStatus();
    private static final ResourceReload RESOURCE_RELOAD = new MinecraftResourceReload();

    /**
     * Post effect id the module appends to the game renderer's requested post effects while enabled.
     */
    public static final AssetId POST_EFFECT_ID = new AssetId("alumite", "vibrancy");

    /**
     * Last-observed Iris shader-pack-in-use state. Null until first observed. Used to detect a
     * shader-pack enable/disable so the stale vibrancy PostChain can be rebuilt.
     */
    @Nullable
    private Boolean lastIrisPackInUse;

    public VibrancyModule(Translator translator) {
        super(translator, ModuleId.VIBRANCY, "Vibrancy", ModuleCategory.GENERAL);
        addRestriction(ModuleRestriction.when(this::isIrisShaderPackInUse, Component.translatable("alumite.module.vibrancy.restriction.shaders")));
    }

    @EventHandler
    private void onClientTickEvent(ClientTickEvent event) {
        if (isUserEnabled() && isIrisShaderPackStateChange()) {
            boolean shadersOn = isIrisShaderPackInUse();
            Toast.show(getTranslator()).message(getTranslator().translate(shadersOn ? "alumite.module.vibrancy.disabled_shaders" : "alumite.module.vibrancy.enabled_shaders")).info();
            RESOURCE_RELOAD.reload();
        }
    }

    /**
     * Detects a change in the Iris shader-pack-in-use state. Enabling or disabling a shader pack
     * swaps Iris's rendering pipeline, which leaves the cached vibrancy PostChain and its compiled
     * pipeline stale; the post effect then stops applying until the game is restarted.
     *
     * @return true when the in-use state changed since the last tick, signalling that a resource
     *         reload is needed to rebuild the stale PostChain and compiled pipeline
     */
    private boolean isIrisShaderPackStateChange() {
        boolean inUse = isIrisShaderPackInUse();
        Boolean previous = lastIrisPackInUse;
        lastIrisPackInUse = inUse;
        return previous != null && previous != inUse;
    }

    private boolean isIrisShaderPackInUse() {
        return SHADER_PACK_STATUS.isActive();
    }

    @Override
    public void setEnabled(boolean enabled) {
        super.setEnabled(enabled);
        // Re-observe the Iris state from scratch so a pack toggled while disabled doesn't trigger a reload now.
        lastIrisPackInUse = null;
    }
}
