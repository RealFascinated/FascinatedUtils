package cc.fascinated.fascinatedutils.platform.hud;

/**
 * A running 64-bit fingerprint of everything a HUD panel reads while composing. The framework compares the
 * fingerprint of this frame with the one the panel's node tree was built from and only composes again when it
 * differs. Each panel owns one instance that is reset and refilled every frame, so hashing never allocates.
 */
public class HudInputSignature {
    private static final long SEED = 0xcbf29ce484222325L;
    private static final long PRIME = 0x100000001b3L;

    private long value = SEED;

    /**
     * Restarts the fingerprint so the next frame's inputs are hashed from scratch.
     */
    public void reset() {
        value = SEED;
    }

    /**
     * Mixes a value into the fingerprint.
     *
     * @param input the value to mix in
     * @return this signature
     */
    public HudInputSignature add(long input) {
        value = (value ^ input) * PRIME;
        value ^= value >>> 32;
        return this;
    }

    /**
     * Mixes a value into the fingerprint.
     *
     * @param input the value to mix in
     * @return this signature
     */
    public HudInputSignature add(int input) {
        return add((long) input);
    }

    /**
     * Mixes a flag into the fingerprint.
     *
     * @param input the flag to mix in
     * @return this signature
     */
    public HudInputSignature add(boolean input) {
        return add(input ? 1L : 0L);
    }

    /**
     * Mixes the exact bits of a float into the fingerprint.
     *
     * @param input the value to mix in
     * @return this signature
     */
    public HudInputSignature add(float input) {
        return add(Float.floatToIntBits(input));
    }

    /**
     * Mixes the exact bits of a double into the fingerprint.
     *
     * @param input the value to mix in
     * @return this signature
     */
    public HudInputSignature add(double input) {
        return add(Double.doubleToLongBits(input));
    }

    /**
     * Mixes the {@link Object#hashCode()} of a value into the fingerprint; the object's equality decides when it counts
     * as changed, so pass types with value equality (strings, components, enums) or ones where identity is meant.
     *
     * @param input the value to mix in, or {@code null}
     * @return this signature
     */
    public HudInputSignature add(Object input) {
        return add(input == null ? 0 : input.hashCode());
    }

    /**
     * The fingerprint of everything added since the last reset.
     *
     * @return the fingerprint
     */
    public long value() {
        return value;
    }
}
