package cc.fascinated.fascinatedutils.platform.environment;

import net.minecraft.client.Minecraft;

/**
 * Reloads resource packs through the vanilla client.
 */
public class MinecraftResourceReload implements ResourceReload {

    @Override
    public void reload() {
        Minecraft.getInstance().reloadResourcePacks();
    }
}
