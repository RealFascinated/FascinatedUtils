package cc.fascinated.fascinatedutils.platform.environment;

import cc.fascinated.fascinatedutils.platform.gui.AssetId;
import cc.fascinated.fascinatedutils.platform.gui.MinecraftAsset;
import net.minecraft.client.Minecraft;

/**
 * Checks the vanilla resource manager, which sees every active resource pack.
 */
public class MinecraftResourceProbe implements ResourceProbe {

    @Override
    public boolean exists(AssetId assetId) {
        return Minecraft.getInstance().getResourceManager().getResource(MinecraftAsset.identifier(assetId)).isPresent();
    }
}
