package cam72cam.immersiveboating.util;

import cam72cam.immersiveboating.registry.BoatDefinition;
import cam72cam.mod.math.Vec3d;
import cam72cam.mod.math.Vec3i;
import cam72cam.mod.world.World;
import net.minecraft.block.material.Material;

public final class BoatWaterUtil {
    private BoatWaterUtil() {
    }

    public static boolean isWater(World world, Vec3i pos) {
        if (world == null || !world.isBlockLoaded(pos)) {
            return false;
        }
        return world.internal.getBlockState(pos.internal()).getMaterial() == Material.WATER;
    }

    public static Double findWaterSurface(World world, Vec3d position) {
        int x = floor(position.x);
        int z = floor(position.z);
        int startY = floor(position.y) + 2;
        int endY = floor(position.y) - 4;

        for (int y = startY; y >= endY; y--) {
            Vec3i water = new Vec3i(x, y, z);
            if (isWater(world, water) && !isWater(world, water.up())) {
                return y + 1.0;
            }
        }
        return null;
    }

    public static boolean hasWaterSupport(World world, BoatDefinition definition, Vec3d position, float yaw) {
        if (findWaterSurface(world, position) != null) {
            return true;
        }

        double halfLength = definition.lengthMeters() * 0.35;
        double halfWidth = definition.widthMeters() * 0.35;
        return findWaterSurface(world, sample(position, yaw, halfLength, 0)) != null
                || findWaterSurface(world, sample(position, yaw, -halfLength, 0)) != null
                || findWaterSurface(world, sample(position, yaw, 0, halfWidth)) != null
                || findWaterSurface(world, sample(position, yaw, 0, -halfWidth)) != null;
    }

    private static Vec3d sample(Vec3d position, float yaw, double forward, double right) {
        double radians = Math.toRadians(yaw);
        double forwardX = -Math.sin(radians);
        double forwardZ = Math.cos(radians);
        double rightX = Math.cos(radians);
        double rightZ = Math.sin(radians);
        return new Vec3d(
                position.x + forwardX * forward + rightX * right,
                position.y,
                position.z + forwardZ * forward + rightZ * right
        );
    }

    private static int floor(double value) {
        int i = (int) value;
        return i > value ? i - 1 : i;
    }
}
