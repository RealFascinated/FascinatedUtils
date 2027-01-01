package cc.fascinated.fascinatedutils.common.culling.visibility;

/**
 * Box test against a camera frustum, so the cull passes depend on this view rather than the game's frustum class. The
 * frustum accessor is the game-side implementation.
 */
@FunctionalInterface
public interface FrustumView {

    /**
     * Tests a box given by its corners against the frustum.
     *
     * @param minX the box minimum x
     * @param minY the box minimum y
     * @param minZ the box minimum z
     * @param maxX the box maximum x
     * @param maxY the box maximum y
     * @param maxZ the box maximum z
     * @return the JOML intersection result; -2 (inside) and -1 (intersecting) mean visible
     */
    int cubeInFrustum(double minX, double minY, double minZ, double maxX, double maxY, double maxZ);
}
