package cc.fascinated.fascinatedutils.systems.itemicon;

import net.minecraft.util.Mth;

/**
 * Fades item atlas icons with the alpha captured when their render state was submitted. The GUI renderer mixins only
 * read that alpha and pass it here, so the premultiplied tint is written once for every game version.
 */
public class ItemIconFadeHooks {
    /**
     * Returns the premultiplied tint for an item icon blit. The blit pipeline is premultiplied, so every channel is scaled
     * by the alpha.
     *
     * @param vanillaTint the vanilla tint (always opaque white)
     * @param alpha       the alpha captured at submit time
     * @return the vanilla tint when the icon is opaque, otherwise the tint with every channel scaled by the alpha
     */
    public int premultipliedTint(int vanillaTint, float alpha) {
        if (alpha >= 1f) {
            return vanillaTint;
        }
        int channel = Math.clamp(Mth.floor(alpha * 255f), 0, 255);
        return (channel << 24) | (channel << 16) | (channel << 8) | channel;
    }
}
