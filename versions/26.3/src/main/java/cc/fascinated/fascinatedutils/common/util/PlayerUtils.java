package cc.fascinated.fascinatedutils.common.util;

import cc.fascinated.fascinatedutils.systems.modules.ModuleRegistry;
import cc.fascinated.fascinatedutils.systems.modules.impl.movement.MovementModule;
import com.mojang.blaze3d.platform.InputConstants;
import lombok.experimental.UtilityClass;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Player;
import java.nio.FloatBuffer;
import org.lwjgl.sdl.SDLMouse;

import java.util.Optional;

@UtilityClass
public class PlayerUtils {

    /**
     * Applies the client flight speed modifier when the local creative or
     * spectator player is flying and holding the sprint key.
     */
    public static float scaleFlyingSpeed(Player player, float vanillaSpeed) {
        Minecraft minecraftClient = Minecraft.getInstance();
        if (player != minecraftClient.player) {
            return vanillaSpeed;
        }
        if (!player.getAbilities().flying || player.isPassenger()) {
            return vanillaSpeed;
        }
        if ((!player.isCreative() && !player.isSpectator()) || !isSprintBindingPhysicallyHeld(minecraftClient)) {
            return vanillaSpeed;
        }
        Optional<MovementModule> movementOptional = ModuleRegistry.INSTANCE.getModule(MovementModule.class);
        if (movementOptional.isEmpty()) {
            return vanillaSpeed;
        }
        MovementModule module = movementOptional.get();
        if (!module.isEnabled()) {
            return vanillaSpeed;
        }
        if (module.getEnableFlightSpeedModifier().isDisabled()) {
            return vanillaSpeed;
        }
        return vanillaSpeed * module.getFlightSpeedModifier().getValue().floatValue();
    }

    /**
     * Return whether sprint is toggled on via sticky sprint, not by physically holding the key.
     */
    public static boolean isSprintBindingToggledOn(Minecraft minecraftClient) {
        if (minecraftClient.options == null) {
            return false;
        }
        return minecraftClient.options.keySprint.isDown() && !isSprintBindingPhysicallyHeld(minecraftClient);
    }

    /**
     * Return whether the sprint key binding is physically held, ignoring toggle-sprint sticky state.
     */
    public static boolean isSprintBindingPhysicallyHeld(Minecraft minecraftClient) {
        if (minecraftClient.options == null) {
            return false;
        }
        KeyMapping sprintBinding = minecraftClient.options.keySprint;
        InputConstants.Key boundKey = KeyMappingHelper.getBoundKeyOf(sprintBinding);
        return switch (boundKey.getType()) {
            case KEYBOARD -> InputConstants.isKeyDown(boundKey.getValue());
            case MOUSE -> (SDLMouse.SDL_GetMouseState((FloatBuffer) null, null) & (1 << (boundKey.getValue() - 1))) != 0;
        };
    }

    public static void runCommand(String command) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        player.connection.sendCommand(command);
    }

    public static void sendMessage(String message) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        player.connection.sendChat(message);
    }
}
