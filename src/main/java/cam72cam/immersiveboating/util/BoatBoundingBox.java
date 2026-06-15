package cam72cam.immersiveboating.util;

import cam72cam.mod.entity.boundingbox.IBoundingBox;
import cam72cam.mod.math.Vec3d;

import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Rectangle2D;

public class BoatBoundingBox implements IBoundingBox {
    private final Vec3d min;
    private final Vec3d center;
    private final Vec3d max;
    private final double front;
    private final double rear;
    private final double width;
    private final double height;
    private final float yaw;
    private final double centerX;
    private final double centerY;
    private final double centerZ;

    public BoatBoundingBox(double front, double rear, double width, double height, float yaw) {
        this(front, rear, width, height, yaw, 0, 0, 0);
    }

    private BoatBoundingBox(double front, double rear, double width, double height, float yaw, double centerX, double centerY, double centerZ) {
        this.front = front;
        this.rear = rear;
        this.width = width;
        this.height = height;
        this.yaw = yaw;
        this.centerX = centerX;
        this.centerY = centerY;
        this.centerZ = centerZ;

        Vec3d frontPos = fromWrongYaw(front, yaw);
        Vec3d rearPos = fromWrongYaw(rear, yaw);
        Vec3d offsetRight = fromWrongYaw(width / 2.0, yaw + 90);
        Vec3d offsetLeft = fromWrongYaw(width / 2.0, yaw - 90);

        double[] x = new double[]{
                frontPos.x + offsetRight.x,
                rearPos.x + offsetRight.x,
                frontPos.x + offsetLeft.x,
                rearPos.x + offsetLeft.x
        };
        double[] z = new double[]{
                frontPos.z + offsetRight.z,
                rearPos.z + offsetRight.z,
                frontPos.z + offsetLeft.z,
                rearPos.z + offsetLeft.z
        };

        double xMin = x[0];
        double xMax = x[0];
        double zMin = z[0];
        double zMax = z[0];
        for (int i = 1; i < x.length; i++) {
            xMin = Math.min(xMin, x[i]);
            xMax = Math.max(xMax, x[i]);
            zMin = Math.min(zMin, z[i]);
            zMax = Math.max(zMax, z[i]);
        }

        this.min = new Vec3d(xMin + centerX, centerY, zMin + centerZ);
        this.center = new Vec3d(centerX, centerY, centerZ);
        this.max = new Vec3d(xMax + centerX, centerY + height, zMax + centerZ);
    }

    @Override
    public Vec3d min() {
        return min;
    }

    @Override
    public Vec3d center() {
        return center;
    }

    @Override
    public Vec3d max() {
        return max;
    }

    @Override
    public IBoundingBox contract(Vec3d val) {
        double nextFront = front;
        double nextRear = rear;
        double nextWidth = width;
        double nextHeight = height;
        double nextCenterY = centerY;

        if (val.x > 0) {
            nextFront -= val.x;
        } else {
            nextRear -= val.x;
        }

        if (val.y > 0) {
            nextHeight -= val.y;
        } else {
            nextCenterY -= val.y;
        }

        nextWidth -= val.z;
        return new BoatBoundingBox(nextFront, nextRear, nextWidth, nextHeight, yaw, centerX, nextCenterY, centerZ);
    }

    @Override
    public IBoundingBox expand(Vec3d val) {
        double nextFront = front;
        double nextRear = rear;
        double nextWidth = width;
        double nextHeight = height;
        double nextCenterY = centerY;

        if (val.x > 0) {
            nextFront += val.x;
        } else {
            nextRear += val.x;
        }

        if (val.y > 0) {
            nextHeight += val.y;
        } else {
            nextCenterY += val.y;
        }

        nextWidth += val.z;
        return new BoatBoundingBox(nextFront, nextRear, nextWidth, nextHeight, yaw, centerX, nextCenterY, centerZ);
    }

    @Override
    public IBoundingBox grow(Vec3d val) {
        return new BoatBoundingBox(
                front + val.x,
                rear - val.x,
                width + val.z + val.z,
                height + val.y,
                yaw,
                centerX,
                centerY + val.y,
                centerZ
        );
    }

    @Override
    public BoatBoundingBox offset(Vec3d val) {
        return new BoatBoundingBox(front, rear, width, height, yaw, centerX + val.x, centerY + val.y, centerZ + val.z);
    }

    public boolean intersects(BoatBoundingBox other) {
        if (!(min.x < other.max.x && max.x > other.min.x && min.y < other.max.y && max.y > other.min.y && min.z < other.max.z && max.z > other.min.z)) {
            return false;
        }

        Vec3d[] myCorners = horizontalCorners();
        Vec3d[] otherCorners = other.horizontalCorners();
        Vec3d[] axes = new Vec3d[]{
                fromWrongYaw(1, yaw),
                fromWrongYaw(1, yaw + 90),
                fromWrongYaw(1, other.yaw),
                fromWrongYaw(1, other.yaw + 90)
        };

        for (Vec3d axis : axes) {
            Projection mine = project(myCorners, axis);
            Projection theirs = project(otherCorners, axis);
            if (mine.max <= theirs.min || theirs.max <= mine.min) {
                return false;
            }
        }

        return true;
    }

    @Override
    public double calculateXOffset(IBoundingBox other, double offsetX) {
        return offsetX;
    }

    @Override
    public double calculateYOffset(IBoundingBox other, double offsetY) {
        double padding = 0.05;
        double intersectY = intersectsAt(other.min().subtract(padding, 0, padding), other.max().add(padding, 0, padding)).height;
        double minY = other.min().y;
        return clamp(intersectY - minY, -0.1, 0.1);
    }

    @Override
    public double calculateZOffset(IBoundingBox other, double offsetZ) {
        return offsetZ;
    }

    @Override
    public boolean intersects(Vec3d otherMin, Vec3d otherMax) {
        return intersectsAt(otherMin, otherMax).intersects;
    }

    @Override
    public IBoundingBox expandToFit(IBoundingBox other) {
        return IBoundingBox.from(min.min(other.min()), max.max(other.max()));
    }

    @Override
    public boolean intersectsSegment(Vec3d start, Vec3d end) {
        int steps = 10;
        Vec3d delta = end.subtract(start).scale(1.0 / steps);
        for (int step = 0; step <= steps; step++) {
            if (contains(start.add(delta.scale(step)))) {
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean contains(Vec3d vec) {
        return intersectsAt(vec, vec).intersects;
    }

    private IntersectResult intersectsAt(Vec3d otherMin, Vec3d otherMax) {
        if (!(min.x < otherMax.x && max.x > otherMin.x && min.y < otherMax.y && max.y > otherMin.y && min.z < otherMax.z && max.z > otherMin.z)) {
            return new IntersectResult(false, otherMin.y);
        }

        double actualYMin = centerY;
        double actualYMax = centerY + height;
        if (!(actualYMin < otherMax.y && actualYMax > otherMin.y)) {
            return new IntersectResult(false, otherMin.y);
        }

        Rectangle2D otherRect = new Rectangle2D.Double(otherMin.x, otherMin.z, 0, 0);
        if (otherMin.x == otherMax.x && otherMin.z == otherMax.z) {
            otherRect.add(otherMax.x + 0.2, otherMax.z + 0.2);
        } else {
            otherRect.add(otherMax.x, otherMax.z);
        }

        Rectangle2D myRect = new Rectangle2D.Double(
                rear + centerX,
                -width / 2.0 + centerZ,
                front - rear,
                width
        );

        AffineTransform transform = new AffineTransform();
        transform.rotate(Math.toRadians(180 - yaw + 90), centerX, centerZ);
        Shape otherShape = transform.createTransformedShape(otherRect);
        if (!otherShape.intersects(myRect)) {
            return new IntersectResult(false, otherMin.y);
        }

        return new IntersectResult(true, max.y);
    }

    private Vec3d[] horizontalCorners() {
        return new Vec3d[]{
                worldPoint(front, width / 2.0),
                worldPoint(front, -width / 2.0),
                worldPoint(rear, width / 2.0),
                worldPoint(rear, -width / 2.0)
        };
    }

    private Vec3d worldPoint(double localForward, double localRight) {
        Vec3d forward = fromWrongYaw(localForward, yaw);
        Vec3d right = fromWrongYaw(localRight, yaw + 90);
        return new Vec3d(centerX + forward.x + right.x, centerY, centerZ + forward.z + right.z);
    }

    private static Projection project(Vec3d[] corners, Vec3d axis) {
        double min = dotHorizontal(corners[0], axis);
        double max = min;
        for (int i = 1; i < corners.length; i++) {
            double projection = dotHorizontal(corners[i], axis);
            min = Math.min(min, projection);
            max = Math.max(max, projection);
        }
        return new Projection(min, max);
    }

    private static double dotHorizontal(Vec3d a, Vec3d b) {
        return a.x * b.x + a.z * b.z;
    }

    private static Vec3d fromWrongYaw(double distance, float yaw) {
        return new Vec3d(-Math.sin(Math.toRadians(yaw)) * distance, 0, Math.cos(Math.toRadians(yaw)) * distance);
    }

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }

    private static class IntersectResult {
        private final boolean intersects;
        private final double height;

        private IntersectResult(boolean intersects, double height) {
            this.intersects = intersects;
            this.height = height;
        }
    }

    private static class Projection {
        private final double min;
        private final double max;

        private Projection(double min, double max) {
            this.min = min;
            this.max = max;
        }
    }
}
