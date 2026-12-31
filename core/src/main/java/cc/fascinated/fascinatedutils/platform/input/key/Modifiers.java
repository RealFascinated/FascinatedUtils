package cc.fascinated.fascinatedutils.platform.input.key;

/**
 * Platform-independent modifier bits carried by input events.
 */
public enum Modifiers {
    ;

    /**
     * The bit for Shift.
     */
    public static final int SHIFT = 1 << 0;

    /**
     * The bit for Control.
     */
    public static final int CONTROL = 1 << 1;

    /**
     * The bit for Alt.
     */
    public static final int ALT = 1 << 2;

    /**
     * The bit for Command or Super.
     */
    public static final int COMMAND = 1 << 3;
}
