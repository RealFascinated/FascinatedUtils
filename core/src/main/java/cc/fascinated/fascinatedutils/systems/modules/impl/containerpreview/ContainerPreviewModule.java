package cc.fascinated.fascinatedutils.systems.modules.impl.containerpreview;

import cc.fascinated.fascinatedutils.client.branding.ModUiTextures;
import cc.fascinated.fascinatedutils.platform.environment.Translator;
import cc.fascinated.fascinatedutils.systems.modules.Module;
import cc.fascinated.fascinatedutils.systems.modules.metadata.ModuleCategory;
import cc.fascinated.fascinatedutils.systems.modules.metadata.ModuleId;

public class ContainerPreviewModule extends Module {

    public ContainerPreviewModule(Translator translator) {
        super(translator, ModuleId.CONTAINER_PREVIEW, ModUiTextures.PACKAGE, ModuleCategory.GENERAL);
    }
}
