package cc.fascinated.fascinatedutils.platform.client.camera;

import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;

/**
 * Switches the vanilla camera to rear third person while freelook is held and restores the saved perspective after.
 */
public class MinecraftCameraControl implements CameraControl {

    private CameraType savedCameraType;

    @Override
    public void beginFreelook() {
        Options options = Minecraft.getInstance().options;
        savedCameraType = options.getCameraType();
        options.setCameraType(CameraType.THIRD_PERSON_BACK);
    }

    @Override
    public void endFreelook() {
        if (savedCameraType == null) {
            return;
        }
        Minecraft.getInstance().options.setCameraType(savedCameraType);
        savedCameraType = null;
    }
}
