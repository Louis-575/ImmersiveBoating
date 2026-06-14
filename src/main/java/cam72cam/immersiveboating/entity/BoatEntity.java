package cam72cam.immersiveboating.entity;

import cam72cam.immersiveboating.item.BoatItems;
import cam72cam.immersiveboating.net.BoatMotionPacket;
import cam72cam.immersiveboating.registry.BoatDefinition;
import cam72cam.immersiveboating.registry.BoatDefinitionManager;
import cam72cam.immersiveboating.util.BoatWaterUtil;
import cam72cam.mod.entity.DamageType;
import cam72cam.mod.entity.Entity;
import cam72cam.mod.entity.Player;
import cam72cam.mod.entity.boundingbox.IBoundingBox;
import cam72cam.mod.entity.custom.IClickable;
import cam72cam.mod.entity.custom.ICollision;
import cam72cam.mod.entity.custom.IKillable;
import cam72cam.mod.entity.custom.IRidable;
import cam72cam.mod.entity.custom.ITickable;
import cam72cam.mod.entity.sync.TagSync;
import cam72cam.mod.item.ClickResult;
import cam72cam.mod.item.ItemStack;
import cam72cam.mod.math.Vec3d;
import cam72cam.mod.serialization.TagField;

public class BoatEntity extends cam72cam.mod.entity.CustomEntity implements ITickable, IClickable, IRidable, ICollision, IKillable {
    @TagField("definition")
    @TagSync
    private String definitionId = BoatDefinitionManager.DEFAULT_BOAT;

    @TagField("lastWaterSurface")
    @TagSync
    private double lastWaterSurface = Double.NaN;

    @Override
    public boolean allowsDefaultMovement() {
        return false;
    }

    public void setDefinition(BoatDefinition definition) {
        if (definition != null) {
            this.definitionId = definition.id();
        }
    }

    public BoatDefinition getDefinition() {
        return BoatDefinitionManager.get(definitionId);
    }

    @Override
    public void onTick() {
        BoatDefinition definition = getDefinition();
        if (definition == null) {
            return;
        }

        Vec3d position = getPosition();
        Vec3d velocity = getVelocity();
        boolean hasWater = BoatWaterUtil.hasWaterSupport(getWorld(), definition, position, getRotationYaw());
        Double waterSurface = BoatWaterUtil.findWaterSurface(getWorld(), position);
        if (waterSurface != null) {
            lastWaterSurface = waterSurface;
        }

        if (getWorld().isServer) {
            velocity = applyDriverInput(definition, velocity);
        }

        if (hasWater && !Double.isNaN(lastWaterSurface)) {
            double targetY = lastWaterSurface - definition.draftMeters();
            double buoyancy = clamp((targetY - position.y) * 0.08, -0.04, 0.04);
            velocity = new Vec3d(velocity.x * 0.92, (velocity.y + buoyancy) * 0.65, velocity.z * 0.92);
        } else {
            velocity = new Vec3d(velocity.x * 0.8, velocity.y - 0.04, velocity.z * 0.8);
        }

        velocity = limitHorizontalSpeed(velocity, definition.maxSpeedBlocksPerTick());
        MoveResult move = moveWithBlockCollision(definition, position, velocity);
        setVelocity(move.velocity);
        setPosition(move.position);

        if (getWorld().isServer) {
            new BoatMotionPacket(this).sendToObserving(this);
        }
    }

    public void applyRemoteMotion(Vec3d position, Vec3d velocity, float yaw) {
        if (getWorld().isClient) {
            setPosition(position);
            setVelocity(velocity);
            setRotationYaw(yaw);
        }
    }

    private Vec3d applyDriverInput(BoatDefinition definition, Vec3d velocity) {
        Player driver = getDriver();
        if (driver == null) {
            return velocity;
        }

        Vec3d input = driver.getMovementInput();
        double forwardInput = clamp(input.z / 0.2, -1, 1);
        double turnInput = clamp(input.x / 0.2, -1, 1);
        double horizontalSpeed = Math.sqrt(velocity.x * velocity.x + velocity.z * velocity.z);
        double speedFactor = definition.maxSpeedBlocksPerTick() <= 0 ? 0 : horizontalSpeed / definition.maxSpeedBlocksPerTick();

        if (Math.abs(turnInput) > 0.01) {
            double turn = definition.turnDegreesPerTick() * clamp(0.25 + speedFactor, 0.25, 1.0);
            setRotationYaw((float) (getRotationYaw() - turnInput * turn));
        }

        if (Math.abs(forwardInput) > 0.01) {
            Vec3d forward = forwardVector(getRotationYaw());
            velocity = velocity.add(forward.scale(forwardInput * definition.accelerationBlocksPerTick()));
        }

        return velocity;
    }

    private Player getDriver() {
        for (Entity passenger : getPassengers()) {
            if (passenger.isPlayer()) {
                return passenger.asPlayer();
            }
        }
        return null;
    }

    private static Vec3d forwardVector(float yaw) {
        double radians = Math.toRadians(yaw);
        return new Vec3d(-Math.sin(radians), 0, Math.cos(radians));
    }

    private static Vec3d limitHorizontalSpeed(Vec3d velocity, double maxSpeed) {
        double horizontalSpeed = Math.sqrt(velocity.x * velocity.x + velocity.z * velocity.z);
        if (horizontalSpeed <= maxSpeed || horizontalSpeed <= 0) {
            return velocity;
        }
        double scale = maxSpeed / horizontalSpeed;
        return new Vec3d(velocity.x * scale, velocity.y, velocity.z * scale);
    }

    @Override
    public ClickResult onClick(Player player, Player.Hand hand) {
        if (player.isCrouching()) {
            return ClickResult.PASS;
        }
        if (canFitPassenger(player)) {
            addPassenger(player);
            return ClickResult.ACCEPTED;
        }
        return ClickResult.PASS;
    }

    @Override
    public boolean canFitPassenger(Entity passenger) {
        BoatDefinition definition = getDefinition();
        return passenger != null
                && passenger.isPlayer()
                && definition != null
                && getPassengerCount() < definition.passengerSeats();
    }

    @Override
    public boolean shouldRiderSit(Entity passenger) {
        return true;
    }

    @Override
    public Vec3d getMountOffset(Entity passenger, Vec3d offset) {
        BoatDefinition definition = getDefinition();
        if (definition == null) {
            return Vec3d.ZERO;
        }
        return definition.seatForIndex(getPassengerCount());
    }

    @Override
    public Vec3d onPassengerUpdate(Entity passenger, Vec3d offset) {
        return offset;
    }

    @Override
    public Vec3d onDismountPassenger(Entity passenger, Vec3d offset) {
        BoatDefinition definition = getDefinition();
        if (definition == null) {
            return offset;
        }
        return new Vec3d(definition.widthMeters() / 2 + 0.8, offset.y, offset.z);
    }

    @Override
    public IBoundingBox getCollision() {
        BoatDefinition definition = getDefinition();
        if (definition == null) {
            return IBoundingBox.ORIGIN;
        }
        return collisionAt(definition, getPosition(), getRotationYaw());
    }

    private MoveResult moveWithBlockCollision(BoatDefinition definition, Vec3d position, Vec3d velocity) {
        Vec3d next = position;
        Vec3d adjusted = velocity;

        if (velocity.x != 0) {
            Vec3d candidate = next.add(velocity.x, 0, 0);
            if (!collidesWithBlocks(definition, candidate)) {
                next = candidate;
            } else {
                adjusted = new Vec3d(0, adjusted.y, adjusted.z);
            }
        }

        if (velocity.y != 0) {
            Vec3d candidate = next.add(0, velocity.y, 0);
            if (!collidesWithBlocks(definition, candidate)) {
                next = candidate;
            } else {
                adjusted = new Vec3d(adjusted.x, 0, adjusted.z);
            }
        }

        if (velocity.z != 0) {
            Vec3d candidate = next.add(0, 0, velocity.z);
            if (!collidesWithBlocks(definition, candidate)) {
                next = candidate;
            } else {
                adjusted = new Vec3d(adjusted.x, adjusted.y, 0);
            }
        }

        return new MoveResult(next, adjusted);
    }

    private boolean collidesWithBlocks(BoatDefinition definition, Vec3d position) {
        return !getWorld().blocksInBounds(collisionAt(definition, position, getRotationYaw())).isEmpty();
    }

    private static IBoundingBox collisionAt(BoatDefinition definition, Vec3d position, float yaw) {
        double halfLength = definition.lengthMeters() / 2.0;
        double halfWidth = definition.widthMeters() / 2.0;
        double radians = Math.toRadians(yaw);
        double forwardX = -Math.sin(radians);
        double forwardZ = Math.cos(radians);
        double rightX = Math.cos(radians);
        double rightZ = Math.sin(radians);
        double halfX = Math.abs(forwardX) * halfLength + Math.abs(rightX) * halfWidth;
        double halfZ = Math.abs(forwardZ) * halfLength + Math.abs(rightZ) * halfWidth;
        return IBoundingBox.from(
                position.add(-halfX, -0.05, -halfZ),
                position.add(halfX, definition.heightMeters(), halfZ)
        );
    }

    @Override
    public void onDamage(DamageType type, Entity source, float amount, boolean bypassesArmor) {
        if (getWorld().isClient || source == null || !source.isPlayer()) {
            return;
        }
        Player player = source.asPlayer();
        if (player.isCrouching()) {
            getWorld().dropItem(new ItemStack(BoatItems.NARROWBOAT, 1), getPosition());
            kill();
        }
    }

    @Override
    public void onRemoved() {
    }

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }

    private static class MoveResult {
        private final Vec3d position;
        private final Vec3d velocity;

        private MoveResult(Vec3d position, Vec3d velocity) {
            this.position = position;
            this.velocity = velocity;
        }
    }
}
