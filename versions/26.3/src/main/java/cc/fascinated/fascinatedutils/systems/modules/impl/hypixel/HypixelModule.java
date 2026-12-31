package cc.fascinated.fascinatedutils.systems.modules.impl.hypixel;

import cc.fascinated.fascinatedutils.platform.client.ClientView;
import cc.fascinated.fascinatedutils.platform.client.MinecraftClientView;
import cc.fascinated.fascinatedutils.platform.environment.Translator;
import cc.fascinated.fascinatedutils.common.setting.impl.BooleanSetting;
import cc.fascinated.fascinatedutils.systems.modules.Module;
import cc.fascinated.fascinatedutils.systems.modules.ModuleCategory;
import cc.fascinated.fascinatedutils.systems.modules.ModuleId;
import cc.fascinated.fascinatedutils.systems.modules.ModuleRestriction;
import cc.fascinated.fascinatedutils.systems.modules.impl.hypixel.feature.AutoGG;
import lombok.Getter;

import java.util.regex.Pattern;

@Getter
public class HypixelModule extends Module {

    private static final Pattern HYPIXEL_BRAND_PATTERN = Pattern.compile("Hypixel BungeeCord \\(.+\\) <- .+");
    private static final ClientView CLIENT_VIEW = new MinecraftClientView();

    private final BooleanSetting autoGG = BooleanSetting.builder().id("auto_gg").defaultValue(false).build();

    public HypixelModule(Translator translator) {
        super(translator, ModuleId.HYPIXEL, "Hypixel", ModuleCategory.GENERAL);
        addSetting(autoGG);
        addRestriction(ModuleRestriction.serverOnly("Hypixel", this::isOnHypixel));

        new AutoGG(this);
    }

    /**
     * Checks whether the connected server reports a Hypixel proxy brand.
     *
     * @return whether the current server is Hypixel
     */
    public boolean isOnHypixel() {
        return HYPIXEL_BRAND_PATTERN.matcher(CLIENT_VIEW.serverBrand()).matches();
    }
}
