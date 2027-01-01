package cc.fascinated.fascinatedutils.platform.capability;

import net.fabricmc.loader.api.FabricLoader;
import net.irisshaders.iris.api.v0.IrisApi;

/**
 * Reads whether Iris has a shader pack in use. Iris is only touched when it is loaded.
 */
public class MinecraftShaderPackStatus implements ShaderPackStatus {

    @Override
    public boolean isActive() {
        return FabricLoader.getInstance().isModLoaded("iris") && IrisApi.getInstance().isShaderPackInUse();
    }
}
