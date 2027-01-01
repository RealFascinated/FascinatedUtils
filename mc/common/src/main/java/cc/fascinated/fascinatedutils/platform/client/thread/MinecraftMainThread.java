package cc.fascinated.fascinatedutils.platform.client.thread;

import net.minecraft.client.Minecraft;

/**
 * Hands work to the vanilla client thread.
 */
public class MinecraftMainThread implements MainThread {

    @Override
    public void execute(Runnable task) {
        Minecraft.getInstance().execute(task);
    }
}
