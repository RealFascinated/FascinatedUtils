package cc.fascinated.fascinatedutils.systems.events;

/**
 * Receives one world-space box that shared code has worked out, ready to be drawn. Each game version draws it with its
 * own render context, so the box math is written once and only the submission is per version.
 */
@FunctionalInterface
public interface WorldBoxSink {

    /**
     * Submits the box as translucent faces.
     *
     * @param minX        the minimum x corner, relative to the camera
     * @param minY        the minimum y corner, relative to the camera
     * @param minZ        the minimum z corner, relative to the camera
     * @param maxX        the maximum x corner, relative to the camera
     * @param maxY        the maximum y corner, relative to the camera
     * @param maxZ        the maximum z corner, relative to the camera
     * @param argb        the color of the faces
     * @param includeCaps whether the top and bottom faces are drawn
     */
    void submit(float minX, float minY, float minZ, float maxX, float maxY, float maxZ, int argb, boolean includeCaps);
}
