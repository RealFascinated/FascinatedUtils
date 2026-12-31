package cc.fascinated.fascinatedutils.platform.client.player;

import cc.fascinated.fascinatedutils.platform.gui.asset.AssetId;
import cc.fascinated.fascinatedutils.platform.gui.asset.MinecraftAsset;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;

/**
 * Reads local player state from the vanilla client. Keeps the last biome lookup so per-frame reads allocate nothing.
 */
public class MinecraftPlayerView implements PlayerView {

    private static final long TICKS_PER_DAY = 24000L;

    private ClientLevel trackedLevel;
    private LocalPlayer trackedPlayer;
    private int generation;
    private Holder<Biome> trackedBiome;
    private String biomeName = "";

    @Override
    public boolean present() {
        return Minecraft.getInstance().player != null;
    }

    @Override
    public double x() {
        LocalPlayer player = Minecraft.getInstance().player;
        return player != null ? player.getX() : 0.0;
    }

    @Override
    public double y() {
        LocalPlayer player = Minecraft.getInstance().player;
        return player != null ? player.getY() : 0.0;
    }

    @Override
    public double z() {
        LocalPlayer player = Minecraft.getInstance().player;
        return player != null ? player.getZ() : 0.0;
    }

    @Override
    public float yaw() {
        LocalPlayer player = Minecraft.getInstance().player;
        return player != null ? player.getYRot() : 0f;
    }

    @Override
    public boolean isSprinting() {
        LocalPlayer player = Minecraft.getInstance().player;
        return player != null && player.isSprinting();
    }

    @Override
    public boolean sprintKeyDown() {
        return Minecraft.getInstance().options.keySprint.isDown();
    }

    @Override
    public boolean isFlying() {
        LocalPlayer player = Minecraft.getInstance().player;
        return player != null && player.getAbilities().flying && !player.isPassenger();
    }

    @Override
    public boolean isCreativeOrSpectator() {
        LocalPlayer player = Minecraft.getInstance().player;
        return player != null && (player.isCreative() || player.isSpectator());
    }

    @Override
    public AssetId dimension() {
        ClientLevel level = Minecraft.getInstance().level;
        return level != null ? MinecraftAsset.id(level.dimension().identifier()) : null;
    }

    @Override
    public long worldDay() {
        ClientLevel level = Minecraft.getInstance().level;
        return level != null ? Math.floorDiv(level.getGameTime(), TICKS_PER_DAY) + 1L : 0L;
    }

    @Override
    public int worldMinY() {
        LocalPlayer player = Minecraft.getInstance().player;
        return player != null ? player.level().getMinY() : 0;
    }

    @Override
    public int worldMaxY() {
        LocalPlayer player = Minecraft.getInstance().player;
        return player != null ? player.level().getMaxY() : 0;
    }

    @Override
    public String biome() {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return "";
        }
        Holder<Biome> biome = player.level().getBiome(player.blockPosition());
        if (biome != trackedBiome) {
            trackedBiome = biome;
            biomeName = biome.getRegisteredName();
        }
        return biomeName;
    }

    @Override
    public int generation() {
        Minecraft minecraftClient = Minecraft.getInstance();
        if (minecraftClient.level != trackedLevel || minecraftClient.player != trackedPlayer) {
            trackedLevel = minecraftClient.level;
            trackedPlayer = minecraftClient.player;
            generation++;
        }
        return generation;
    }
}
