package cc.fascinated.fascinatedutils.systems.modules.impl.freelook;

import cc.fascinated.fascinatedutils.client.branding.ModUiTextures;
import cc.fascinated.fascinatedutils.platform.client.camera.CameraControl;
import cc.fascinated.fascinatedutils.platform.input.binding.BindingHandle;
import cc.fascinated.fascinatedutils.platform.input.binding.Keybinds;
import cc.fascinated.fascinatedutils.platform.environment.Translator;
import cc.fascinated.fascinatedutils.common.setting.impl.KeybindSetting;
import cc.fascinated.fascinatedutils.event.impl.ClientTickEvent;
import cc.fascinated.fascinatedutils.systems.modules.Module;
import cc.fascinated.fascinatedutils.systems.modules.metadata.ModuleCategory;
import cc.fascinated.fascinatedutils.systems.modules.metadata.ModuleId;
import lombok.Getter;
import meteordevelopment.orbit.EventHandler;

@Getter
public class FreelookModule extends Module {
    private static final float MAX_PITCH = 90f;
    private final CameraControl cameraControl;

    private final BindingHandle freelookKeyBinding;
    private final KeybindSetting freelookKeySetting;

    private float freelookYaw = 0f;
    private float freelookPitch = 0f;
    private boolean wasActive = false;

    public FreelookModule(Translator translator, Keybinds keybinds, CameraControl cameraControl) {
        super(translator, ModuleId.FREELOOK, ModUiTextures.EYE, ModuleCategory.GENERAL, true);
        this.cameraControl = cameraControl;
        freelookKeyBinding = keybinds.register("key.alumite.freelook", "key.keyboard.z");
        freelookKeySetting = KeybindSetting.builder().id("freelook_key").defaultValue("").binding(freelookKeyBinding).categoryDisplayKey("alumite.setting.category.controls").build();
        addSetting(freelookKeySetting);
    }

    public boolean isFreelookActive() {
        return isEnabled() && freelookKeyBinding.isDown();
    }

    public void addMouseDelta(double dx, double dy) {
        freelookYaw += (float) dx * 0.15f;
        freelookPitch = Math.clamp(freelookPitch + (float) dy * 0.15f, -MAX_PITCH, MAX_PITCH);
    }

    @EventHandler
    private void onClientTick(ClientTickEvent event) {
        boolean active = isFreelookActive();
        if (active == wasActive) {
            return;
        }
        wasActive = active;
        if (active) {
            cameraControl.beginFreelook();
        }
        else {
            freelookYaw = 0f;
            freelookPitch = 0f;
            cameraControl.endFreelook();
        }
    }
}
