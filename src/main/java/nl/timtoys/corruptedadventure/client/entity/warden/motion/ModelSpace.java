package nl.timtoys.corruptedadventure.client.entity.warden.motion;

/**
 * GeckoLib's model space of an entity, for the procedural motion: the renderer turns the model by {@code 180° − body
 * yaw} round +y, so in model space +x is the entity's right, −z its front and +z its back (GeckoLib mirrors the x of
 * Blockbench; {@code GeoBone.getPivotX} is already mirrored). A bone's rotation is Rz·Ry·Rx round its pivot: for a bone
 * hanging down, a positive rotation x swings its lower end forward (−z) and a positive rotation z to the right (+x);
 * for a bone standing up, a positive rotation x leans its top back (+z) and a positive rotation z to the left (−x).
 */
final class ModelSpace {
    private ModelSpace() {
    }

    /** A horizontal world offset into model space for a body yaw in degrees: {@code {x, z}}, same unit. */
    static double[] toModel(double worldX, double worldZ, float bodyYaw) {
        double angle = Math.toRadians(bodyYaw - 180.0F);
        double cos = Math.cos(angle);
        double sin = Math.sin(angle);
        return new double[]{worldX * cos + worldZ * sin, -worldX * sin + worldZ * cos};
    }
}
