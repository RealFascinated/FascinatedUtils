package cc.fascinated.fascinatedutils.systems.modules.impl.hypixel;

import cc.fascinated.fascinatedutils.client.branding.ModUiTextures;
import cc.fascinated.fascinatedutils.platform.client.view.ClientView;
import cc.fascinated.fascinatedutils.platform.environment.Translator;
import cc.fascinated.fascinatedutils.common.setting.impl.BooleanSetting;
import cc.fascinated.fascinatedutils.systems.modules.Module;
import cc.fascinated.fascinatedutils.systems.modules.metadata.ModuleCategory;
import cc.fascinated.fascinatedutils.systems.modules.metadata.ModuleId;
import cc.fascinated.fascinatedutils.systems.modules.metadata.ModuleRestriction;
import cc.fascinated.fascinatedutils.systems.modules.impl.hypixel.feature.AutoGG;
import lombok.Getter;

import java.util.regex.Pattern;
import cc.fascinated.fascinatedutils.platform.client.thread.MainThread;
import cc.fascinated.fascinatedutils.platform.client.player.PlayerActions;

@Getter
public class HypixelModule extends Module {

    private static final Pattern HYPIXEL_BRAND_PATTERN = Pattern.compile("Hypixel BungeeCord \\(.+\\) <- .+");
    private final ClientView clientView;

    private final BooleanSetting autoGG = BooleanSetting.builder().id("auto_gg").defaultValue(false).build();

    public HypixelModule(Translator translator, ClientView clientView, MainThread mainThread, PlayerActions playerActions) {
        super(translator, ModuleId.HYPIXEL, ModUiTextures.SERVER, ModuleCategory.GENERAL);
        this.clientView = clientView;
        addSetting(autoGG);
        addRestriction(ModuleRestriction.serverOnly("Hypixel", this::isOnHypixel));

        new AutoGG(this, mainThread, playerActions);
    }

    /**
     * Checks whether the connected server reports a Hypixel proxy brand.
     *
     * @return whether the current server is Hypixel
     */
    public boolean isOnHypixel() {
        return HYPIXEL_BRAND_PATTERN.matcher(clientView.serverBrand()).matches();
    }
}
