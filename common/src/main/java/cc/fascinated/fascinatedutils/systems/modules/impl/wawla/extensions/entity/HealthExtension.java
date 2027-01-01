package cc.fascinated.fascinatedutils.systems.modules.impl.wawla.extensions.entity;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

import java.util.List;

public class HealthExtension {
    /**
     * Reports whether this extension has health to show for the entity.
     *
     * @param entity the targeted entity
     * @return whether the entity is a living entity
     */
    public boolean matches(Entity entity) {
        return entity instanceof LivingEntity;
    }

    private static String format(float value) {
        if (!Float.isFinite(value)) {
            return "0";
        }
        float rounded = Math.round(value * 10f) / 10f;
        return Math.abs(rounded - Math.round(rounded)) < 0.001f ? Integer.toString(Math.round(rounded)) : Float.toString(rounded);
    }

    public List<String> getExtension(LivingEntity entity) {
        return List.of(format(entity.getHealth()) + "/" + format(entity.getMaxHealth()) + " <color:#ff5555>\u2764</color>");
    }
}
