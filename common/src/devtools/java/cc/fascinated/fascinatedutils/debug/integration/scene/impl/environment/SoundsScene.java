package cc.fascinated.fascinatedutils.debug.integration.scene.impl.environment;

import cc.fascinated.fascinatedutils.debug.integration.helpers.checks.FilterCheck;
import cc.fascinated.fascinatedutils.debug.integration.run.version.IntegrationVersionCalls;
import cc.fascinated.fascinatedutils.debug.integration.scene.Scene;
import cc.fascinated.fascinatedutils.debug.integration.scene.SceneContext;
import cc.fascinated.fascinatedutils.systems.modules.ModuleRegistry;
import cc.fascinated.fascinatedutils.systems.modules.impl.soundfilter.SoundFilterModule;
import net.minecraft.client.sounds.SoundEngine;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.resources.Identifier;

public class SoundsScene extends Scene {
    public static final String ID = "sounds";

    public SoundsScene() {
        super(ID, "Filter stone steps while allowing wooden steps, then disable filtering");
    }

    @Override
    public void verify(SceneContext context) {
        SoundFilterModule filter = ModuleRegistry.INSTANCE.getModule(SoundFilterModule.class).orElseThrow();
        SoundManager manager = context.getMinecraft().getSoundManager();
        new FilterCheck<Identifier>(filter,
                sound -> filter.getTogglesById().get(sound.toString()),
                sound -> manager.play(IntegrationVersionCalls.INSTANCE.uiSound(sound)) != SoundEngine.PlayResult.NOT_STARTED)
                .verify(Identifier.withDefaultNamespace("block.stone.step"), Identifier.withDefaultNamespace("block.wood.step"));
    }
}
