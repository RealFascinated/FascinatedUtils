package cc.fascinated.fascinatedutils.platform.client.session;

import net.minecraft.client.Minecraft;

/**
 * Reads the vanilla session's account identifier and access token.
 */
public class MinecraftSessionService implements SessionService {

    @Override
    public String accountId() {
        return Minecraft.getInstance().getUser().getProfileId().toString();
    }

    @Override
    public String username() {
        return Minecraft.getInstance().getUser().getName();
    }

    @Override
    public String minecraftAccessToken() {
        return Minecraft.getInstance().getUser().getAccessToken();
    }
}
