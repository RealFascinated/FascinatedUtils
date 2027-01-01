package cc.fascinated.fascinatedutils.systems.modules.impl.reach;

import cc.fascinated.fascinatedutils.client.branding.ModUiTextures;
import cc.fascinated.fascinatedutils.platform.gui.text.TextService;
import cc.fascinated.fascinatedutils.platform.client.view.ClientView;
import cc.fascinated.fascinatedutils.platform.environment.Translator;
import cc.fascinated.fascinatedutils.event.impl.ClientTickEvent;
import cc.fascinated.fascinatedutils.systems.hud.appearance.HudDefaults;
import cc.fascinated.fascinatedutils.systems.hud.HudHostModule;
import cc.fascinated.fascinatedutils.systems.modules.metadata.ModuleId;
import cc.fascinated.fascinatedutils.systems.modules.impl.reach.hud.ReachHudPanel;
import lombok.Getter;
import meteordevelopment.orbit.EventHandler;

public class ReachWidget extends HudHostModule {

    private final ClientView clientView;

    @Getter
    private float lastEntityReach = Float.NaN;


    public ReachWidget(Translator translator, ClientView clientView, TextService textService) {
        super(translator, textService, ModuleId.REACH_WIDGET, ModUiTextures.RULER_MEASURE, HudDefaults.builder().build());
        this.clientView = clientView;
        addAppearanceSettings(true);
        registerHudPanel(new ReachHudPanel(this, textService));
    }

    /**
     * Records the reach distance from an entity interaction or attack.
     *
     * @param distance the distance in blocks between the player and the entity
     */
    public void recordEntityReach(float distance) {
        this.lastEntityReach = distance;
    }

    @EventHandler
    private void alumite$onClientTick(ClientTickEvent event) {
        if (!clientView.inWorld()) {
            lastEntityReach = Float.NaN;
        }
    }
}
