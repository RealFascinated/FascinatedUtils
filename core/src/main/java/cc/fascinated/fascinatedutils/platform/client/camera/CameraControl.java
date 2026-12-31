package cc.fascinated.fascinatedutils.platform.client.camera;

/**
 * Controls the client camera perspective while freelook is active.
 */
public interface CameraControl {
    /**
     * Saves the current perspective and switches to third-person rear view.
     */
    void beginFreelook();

    /**
     * Restores the perspective saved when freelook began.
     */
    void endFreelook();
}
