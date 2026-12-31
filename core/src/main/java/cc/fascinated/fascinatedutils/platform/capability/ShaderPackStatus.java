package cc.fascinated.fascinatedutils.platform.capability;

/**
 * Reports shader pack state through the platform shader integration.
 */
public interface ShaderPackStatus {
    /**
     * Checks whether a shader pack is active.
     *
     * @return whether a shader pack is active
     */
    boolean isActive();
}
