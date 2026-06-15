package cam72cam.immersiveboating.entity;

import cam72cam.immersiveboating.block.BoatBlocks;
import cam72cam.immersiveboating.item.BoatItems;
import cam72cam.immersiveboating.item.ItemBoat;
import cam72cam.immersiveboating.item.ItemMooringRope;
import cam72cam.immersiveboating.net.BoatMotionPacket;
import cam72cam.immersiveboating.registry.BoatDefinition;
import cam72cam.immersiveboating.registry.BoatDefinitionManager;
import cam72cam.immersiveboating.util.BoatBoundingBox;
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
import cam72cam.mod.math.Vec3i;
import cam72cam.mod.serialization.TagField;

import java.util.List;
import java.util.UUID;

public class Boat extends cam72cam.mod.entity.CustomEntity implements ITickable, IClickable, IRidable, ICollision, IKillable {
    @TagField("definition")
    @TagSync
    private String definitionId = BoatDefinitionManager.DEFAULT_BOAT;

    @TagField("lastWaterSurface")
    @TagSync
    private double lastWaterSurface = Double.NaN;

    @TagField("throttle")
    @TagSync
    private double throttle;

    @TagField("rudder")
    @TagSync
    private double rudderAngleDegrees;

    @TagField("yawVelocity")
    @TagSync
    private double yawVelocityDegreesPerTick;

    @TagField("velocityX")
    @TagSync
    private double boatVelocityX;

    @TagField("velocityY")
    @TagSync
    private double boatVelocityY;

    @TagField("velocityZ")
    @TagSync
    private double boatVelocityZ;

    @TagField("mooringBoat")
    @TagSync
    private UUID mooringBoatId;

    @TagField("mooringPost")
    @TagSync
    private Vec3i mooringPostPos;

    @TagField("mooringLength")
    @TagSync
    private double mooringLength;

    private double throttleInput;
    private double rudderInput;
    private Vec3d remoteTargetPosition;
    private Float remoteTargetYaw;

    @Override
    public boolean allowsDefaultMovement() {
        return false;
    }

    @Override
    public boolean canBePushed() {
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

        if (getWorld().isClient) {
            updateClientMotion();
            return;
        }

        Vec3d position = getPosition();
        Vec3d velocity = getBoatVelocity();
        boolean hasWater = BoatWaterUtil.hasWaterSupport(getWorld(), definition, position, getRotationYaw());
        Double waterSurface = BoatWaterUtil.findWaterSurface(getWorld(), position);
        if (waterSurface != null) {
            lastWaterSurface = waterSurface;
        }

        updateDriverControls();

        velocity = applyBoatForces(definition, velocity, hasWater);
        velocity = applyMooringForces(definition, velocity);

        if (hasWater && !Double.isNaN(lastWaterSurface)) {
            double targetY = lastWaterSurface - definition.draftMeters();
            double buoyancy = clamp((targetY - position.y) * 0.08, -0.04, 0.04);
            velocity = new Vec3d(velocity.x, (velocity.y + buoyancy) * 0.65, velocity.z);
        } else {
            velocity = new Vec3d(velocity.x * 0.8, velocity.y - 0.04, velocity.z * 0.8);
        }

        setRotationYaw((float) normalizeYaw(getRotationYaw() + yawVelocityDegreesPerTick));
        velocity = limitHorizontalSpeed(velocity, definition.maxSpeedBlocksPerTick() * 1.2);
        MoveResult move = moveWithCollision(definition, position, velocity);
        setBoatVelocity(move.velocity);
        setPosition(move.position);

        if (getWorld().isServer) {
            new BoatMotionPacket(this).sendToObserving(this);
        }
    }

    public void applyRemoteMotion(Vec3d position, Vec3d velocity, float yaw, double throttle, double rudderAngleDegrees, double yawVelocityDegreesPerTick) {
        if (getWorld().isClient) {
            this.throttle = throttle;
            this.rudderAngleDegrees = rudderAngleDegrees;
            this.yawVelocityDegreesPerTick = yawVelocityDegreesPerTick;
            setBoatVelocity(velocity);
            this.remoteTargetPosition = position;
            this.remoteTargetYaw = yaw;
        }
    }

    public Vec3d getBoatVelocity() {
        return new Vec3d(boatVelocityX, boatVelocityY, boatVelocityZ);
    }

    public double getThrottle() {
        return throttle;
    }

    public double getRudderAngleDegrees() {
        return rudderAngleDegrees;
    }

    public double getYawVelocityDegreesPerTick() {
        return yawVelocityDegreesPerTick;
    }

    public double getSpeedKph() {
        Vec3d velocity = getBoatVelocity();
        double horizontalSpeed = Math.sqrt(velocity.x * velocity.x + velocity.z * velocity.z);
        return horizontalSpeed * 20.0 * 3.6;
    }

    public Vec3d getMooringTargetPosition() {
        if (mooringPostPos != null) {
            return new Vec3d(mooringPostPos.x + 0.5, mooringPostPos.y + 0.75, mooringPostPos.z + 0.5);
        }
        Boat boat = getMooredBoat();
        return boat == null ? null : boat.getPosition().add(0, 0.25, 0);
    }

    public void tieToPost(Vec3i pos) {
        mooringBoatId = null;
        mooringPostPos = pos;
        mooringLength = Math.max(1.5, getPosition().distanceTo(new Vec3d(pos.x + 0.5, pos.y + 0.75, pos.z + 0.5)));
    }

    public void tieToBoat(Boat boat) {
        if (boat == null || boat.getUUID().equals(getUUID())) {
            return;
        }
        mooringBoatId = boat.getUUID();
        mooringPostPos = null;
        mooringLength = Math.max(1.5, getPosition().distanceTo(boat.getPosition()));
    }

    public void clearMooringLink() {
        Boat boat = getMooredBoat();
        clearMooring();
        if (boat != null && getUUID().equals(boat.mooringBoatId)) {
            boat.clearMooring();
        }
    }

    private void clearMooring() {
        mooringBoatId = null;
        mooringPostPos = null;
        mooringLength = 0;
    }

    public void setDriverInput(Player player, double throttleInput, double rudderInput) {
        if (getWorld().isClient || !isDriver(player)) {
            return;
        }
        this.throttleInput = clamp(throttleInput, -1, 1);
        this.rudderInput = clamp(rudderInput, -1, 1);
    }

    private void updateDriverControls() {
        Player driver = getDriver();
        if (driver == null) {
            throttle = approach(throttle, 0, 0.01);
            throttleInput = 0;
            rudderInput = 0;
            return;
        }

        double throttleChange = deadzone(throttleInput, 0.05);
        double rudderChange = deadzone(rudderInput, 0.05);
        if (throttleChange != 0) {
            throttle = clamp(throttle + throttleChange * 0.025, -1, 1);
        }

        if (rudderChange != 0) {
            rudderAngleDegrees = clamp(rudderAngleDegrees + rudderChange * 3.0, -90, 90);
        }
    }

    private Vec3d applyBoatForces(BoatDefinition definition, Vec3d velocity, boolean hasWater) {
        if (!hasWater) {
            yawVelocityDegreesPerTick *= 0.75;
            return new Vec3d(velocity.x * 0.78, velocity.y, velocity.z * 0.78);
        }

        Vec3d forward = forwardVector(getRotationYaw());
        Vec3d right = rightVector(getRotationYaw());
        double thrust = throttle * definition.accelerationBlocksPerTick();
        if (thrust < 0) {
            thrust *= 0.65;
        }
        velocity = velocity.add(forward.scale(thrust));

        double forwardSpeed = dotHorizontal(velocity, forward);
        double lateralSpeed = dotHorizontal(velocity, right);

        applyRudderTorque(definition, forwardSpeed);

        double slenderness = definition.lengthMeters() / Math.max(0.25, definition.widthMeters());
        double draftRatio = definition.draftMeters() / Math.max(0.25, definition.widthMeters());
        double longitudinalDrag = clamp(0.004 + draftRatio / Math.max(1.0, slenderness) * 0.035, 0.004, 0.025);
        double lateralDrag = clamp(0.10 + slenderness * definition.draftMeters() * 0.018, 0.10, 0.42);

        forwardSpeed = dampComponent(forwardSpeed, longitudinalDrag, 0.030);
        lateralSpeed = dampComponent(lateralSpeed, lateralDrag, 0.090);

        Vec3d horizontal = forward.scale(forwardSpeed).add(right.scale(lateralSpeed));
        yawVelocityDegreesPerTick *= clamp(0.96 - lateralDrag * 0.25, 0.82, 0.94);
        return new Vec3d(horizontal.x, velocity.y, horizontal.z);
    }

    private Vec3d applyMooringForces(BoatDefinition definition, Vec3d velocity) {
        setBoatVelocity(velocity);
        if (mooringPostPos != null) {
            if (!getWorld().isBlock(mooringPostPos, BoatBlocks.MOORING_POST)) {
                clearMooring();
                return velocity;
            }
            return applyPostMooringForce(velocity, new Vec3d(mooringPostPos.x + 0.5, mooringPostPos.y + 0.75, mooringPostPos.z + 0.5));
        }

        Boat other = getMooredBoat();
        if (other == null || getUUID().compareTo(other.getUUID()) > 0) {
            return velocity;
        }

        applyBoatMooringForce(definition, other);
        return getBoatVelocity();
    }

    private Vec3d applyPostMooringForce(Vec3d velocity, Vec3d anchor) {
        Vec3d delta = anchor.subtract(getPosition().add(0, 0.25, 0));
        double distance = delta.length();
        double stretch = distance - Math.max(1.5, mooringLength);
        if (stretch <= 0 || distance <= 0.001) {
            return velocity;
        }

        Vec3d direction = delta.scale(1.0 / distance);
        double speedAway = Math.max(0, -dotHorizontal(velocity, direction));
        double pull = clamp(stretch * 0.018 + speedAway * 0.45, 0, 0.035);
        return velocity.add(direction.scale(pull));
    }

    private void applyBoatMooringForce(BoatDefinition definition, Boat other) {
        BoatDefinition otherDefinition = other.getDefinition();
        if (otherDefinition == null) {
            return;
        }

        double length = Math.max(1.5, mooringLength);
        if (other.mooringBoatId != null && getUUID().equals(other.mooringBoatId)) {
            length = Math.max(length, other.mooringLength);
        }

        Vec3d delta = other.getPosition().subtract(getPosition());
        double distance = delta.length();
        double stretch = distance - length;
        if (stretch <= 0 || distance <= 0.001) {
            return;
        }

        Vec3d direction = delta.scale(1.0 / distance);
        Vec3d relativeVelocity = other.getBoatVelocity().subtract(getBoatVelocity());
        double separatingSpeed = Math.max(0, dotHorizontal(relativeVelocity, direction));
        double correction = clamp(stretch * 0.018 + separatingSpeed * 0.35, 0, 0.030);
        applyWeightedImpulse(other, direction, correction, definition.weightKg(), otherDefinition.weightKg());
    }

    private void applyRudderTorque(BoatDefinition definition, double forwardSpeed) {
        double effectiveFlow = forwardSpeed;
        double flowSign = Math.signum(effectiveFlow);
        if (Math.abs(effectiveFlow) < 0.003 || Math.abs(rudderAngleDegrees) < 0.1) {
            return;
        }

        double referenceFlow = 8.0 / 3.6 / 20.0;
        double normalizedFlow = clamp(Math.abs(effectiveFlow) / referenceFlow, 0, 2.0);
        double armFactor = clamp(Math.abs(definition.rudderOffset().z) / Math.max(1.0, definition.lengthMeters() / 2.0), 0.2, 1.5);
        double areaFactor = clamp(definition.rudderAreaSqMeters() / Math.max(0.05, definition.widthMeters() * definition.draftMeters()), 0.05, 2.5);
        double rudder = Math.sin(Math.toRadians(rudderAngleDegrees));
        double yawAcceleration = rudder * flowSign * normalizedFlow * normalizedFlow * armFactor * areaFactor * 0.35;
        double maxYawRate = clamp(definition.turnDegreesPerTick() * 1.4, 0.7, 4.5);
        yawVelocityDegreesPerTick = clamp(yawVelocityDegreesPerTick + yawAcceleration, -maxYawRate, maxYawRate);
    }

    private void setBoatVelocity(Vec3d velocity) {
        boatVelocityX = velocity.x;
        boatVelocityY = velocity.y;
        boatVelocityZ = velocity.z;
        setVelocity(velocity);
    }

    private void updateClientMotion() {
        Vec3d velocity = getBoatVelocity();
        Vec3d position = getPosition();
        Vec3d next = position.add(velocity);

        if (remoteTargetPosition != null) {
            Vec3d correction = remoteTargetPosition.subtract(position);
            double correctionDistance = correction.length();
            if (correctionDistance > 3.0) {
                next = remoteTargetPosition;
            } else {
                next = next.add(correction.scale(0.35));
            }
        }

        if (remoteTargetYaw != null) {
            double yawError = normalizeYaw(remoteTargetYaw - getRotationYaw());
            setRotationYaw((float) normalizeYaw(getRotationYaw() + yawError * 0.45));
        }

        setVelocity(velocity);
        setPosition(next);
    }

    private static double dampComponent(double value, double linearDrag, double quadraticDrag) {
        double factor = Math.max(0, 1.0 - linearDrag - Math.abs(value) * quadraticDrag);
        return value * factor;
    }

    private static Vec3d rightVector(float yaw) {
        double radians = Math.toRadians(yaw);
        return new Vec3d(Math.cos(radians), 0, Math.sin(radians));
    }

    private static double dotHorizontal(Vec3d a, Vec3d b) {
        return a.x * b.x + a.z * b.z;
    }

    private static double deadzone(double value, double zone) {
        return Math.abs(value) < zone ? 0 : value;
    }

    private static double approach(double value, double target, double step) {
        if (value < target) {
            return Math.min(target, value + step);
        }
        if (value > target) {
            return Math.max(target, value - step);
        }
        return value;
    }

    private static double normalizeYaw(double yaw) {
        while (yaw < -180) {
            yaw += 360;
        }
        while (yaw >= 180) {
            yaw -= 360;
        }
        return yaw;
    }

    private Player getDriver() {
        for (Entity passenger : getPassengers()) {
            if (passenger.isPlayer()) {
                return passenger.asPlayer();
            }
        }
        return null;
    }

    private boolean isDriver(Player player) {
        Player driver = getDriver();
        return player != null && driver != null && player.getUUID().equals(driver.getUUID());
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
        if (ItemMooringRope.onClickBoat(this, player, hand)) {
            return ClickResult.ACCEPTED;
        }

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

    private MoveResult moveWithCollision(BoatDefinition definition, Vec3d position, Vec3d velocity) {
        Vec3d next = position;
        Vec3d adjusted = velocity;
        int collisionScore = collisionScore(definition, next);

        if (velocity.x != 0) {
            Vec3d candidate = next.add(velocity.x, 0, 0);
            int candidateScore = collisionScore(definition, candidate);
            if (canUseCollisionCandidate(collisionScore, candidateScore)) {
                next = candidate;
                collisionScore = candidateScore;
            } else {
                adjusted = applyBoatCollisionImpulse(definition, candidate, adjusted);
                adjusted = new Vec3d(0, adjusted.y, adjusted.z);
            }
        }

        if (velocity.y != 0) {
            Vec3d candidate = next.add(0, velocity.y, 0);
            int candidateScore = collisionScore(definition, candidate);
            if (canUseCollisionCandidate(collisionScore, candidateScore)) {
                next = candidate;
                collisionScore = candidateScore;
            } else {
                adjusted = applyBoatCollisionImpulse(definition, candidate, adjusted);
                adjusted = new Vec3d(adjusted.x, 0, adjusted.z);
            }
        }

        if (velocity.z != 0) {
            Vec3d candidate = next.add(0, 0, velocity.z);
            int candidateScore = collisionScore(definition, candidate);
            if (canUseCollisionCandidate(collisionScore, candidateScore)) {
                next = candidate;
                collisionScore = candidateScore;
            } else {
                adjusted = applyBoatCollisionImpulse(definition, candidate, adjusted);
                adjusted = new Vec3d(adjusted.x, adjusted.y, 0);
            }
        }

        if (collisionScore > 0) {
            adjusted = new Vec3d(adjusted.x * 0.55, adjusted.y, adjusted.z * 0.55);
            yawVelocityDegreesPerTick *= 0.55;
        }

        return new MoveResult(next, adjusted);
    }

    private int collisionScore(BoatDefinition definition, Vec3d position) {
        return blockCollisionScore(definition, position) + boatCollisionScore(definition, position);
    }

    private int blockCollisionScore(BoatDefinition definition, Vec3d position) {
        return getWorld().blocksInBounds(blockCollisionAt(definition, position, getRotationYaw())).size();
    }

    private int boatCollisionScore(BoatDefinition definition, Vec3d position) {
        BoatBoundingBox collision = collisionAt(definition, position, getRotationYaw());
        List<Boat> boats = getWorld().getEntities((Boat boat) ->
                        collidesWithBoat(collision, boat),
                Boat.class
        );
        return boats.size();
    }

    private boolean collidesWithBoat(BoatBoundingBox collision, Boat boat) {
        if (boat == null || boat.getUUID().equals(getUUID())) {
            return false;
        }

        BoatDefinition otherDefinition = boat.getDefinition();
        return otherDefinition != null
                && collision.intersects(collisionAt(otherDefinition, boat.getPosition(), boat.getRotationYaw()));
    }

    private List<Boat> collidingBoatsAt(BoatDefinition definition, Vec3d position) {
        BoatBoundingBox collision = collisionAt(definition, position, getRotationYaw());
        return getWorld().getEntities((Boat boat) ->
                        collidesWithBoat(collision, boat),
                Boat.class
        );
    }

    private static boolean canUseCollisionCandidate(int currentScore, int candidateScore) {
        return candidateScore == 0 || currentScore > 0 && candidateScore <= currentScore;
    }

    private static BoatBoundingBox collisionAt(BoatDefinition definition, Vec3d position, float yaw) {
        return new BoatBoundingBox(
                definition.lengthMeters() / 2.0,
                -definition.lengthMeters() / 2.0,
                definition.widthMeters(),
                definition.heightMeters() + 0.05,
                yaw
        ).offset(position.add(0, -0.05, 0));
    }

    private static IBoundingBox blockCollisionAt(BoatDefinition definition, Vec3d position, float yaw) {
        double hullHeight = Math.max(definition.draftMeters() + 0.15, definition.heightMeters() * 0.45);
        return new BoatBoundingBox(
                definition.lengthMeters() * 0.49,
                -definition.lengthMeters() * 0.49,
                definition.widthMeters() * 0.90,
                hullHeight,
                yaw
        ).offset(position.add(0, -0.04, 0));
    }

    private Vec3d applyBoatCollisionImpulse(BoatDefinition definition, Vec3d candidatePosition, Vec3d velocity) {
        Vec3d adjusted = velocity;
        for (Boat other : collidingBoatsAt(definition, candidatePosition)) {
            BoatDefinition otherDefinition = other.getDefinition();
            if (otherDefinition == null) {
                continue;
            }

            Vec3d delta = other.getPosition().subtract(candidatePosition);
            double distance = Math.sqrt(delta.x * delta.x + delta.z * delta.z);
            Vec3d normal = distance > 0.001
                    ? new Vec3d(delta.x / distance, 0, delta.z / distance)
                    : forwardVector(getRotationYaw());
            Vec3d relativeVelocity = adjusted.subtract(other.getBoatVelocity());
            double closingSpeed = dotHorizontal(relativeVelocity, normal);
            if (closingSpeed <= 0) {
                continue;
            }

            double myInverseMass = 1.0 / Math.max(100.0, definition.weightKg());
            double otherInverseMass = 1.0 / Math.max(100.0, otherDefinition.weightKg());
            double impulse = closingSpeed * 0.65 / (myInverseMass + otherInverseMass);
            Vec3d myDelta = normal.scale(-impulse * myInverseMass);
            Vec3d otherDelta = normal.scale(impulse * otherInverseMass);

            adjusted = adjusted.add(myDelta);
            other.setBoatVelocity(other.getBoatVelocity().add(otherDelta));

            double sideHit = dotHorizontal(normal, rightVector(getRotationYaw()));
            yawVelocityDegreesPerTick += sideHit * closingSpeed * 7.5;
            other.yawVelocityDegreesPerTick -= dotHorizontal(normal, rightVector(other.getRotationYaw())) * closingSpeed * 7.5;
        }
        return adjusted;
    }

    private Boat getMooredBoat() {
        return mooringBoatId == null ? null : getWorld().getEntity(mooringBoatId, Boat.class);
    }

    private void applyWeightedImpulse(Boat other, Vec3d direction, double correction, double myWeight, double otherWeight) {
        double myInverseMass = 1.0 / Math.max(100.0, myWeight);
        double otherInverseMass = 1.0 / Math.max(100.0, otherWeight);
        double inverseTotal = myInverseMass + otherInverseMass;
        if (inverseTotal <= 0) {
            return;
        }

        Vec3d myDelta = direction.scale(correction * myInverseMass / inverseTotal);
        Vec3d otherDelta = direction.scale(-correction * otherInverseMass / inverseTotal);
        setBoatVelocity(getBoatVelocity().add(myDelta));
        other.setBoatVelocity(other.getBoatVelocity().add(otherDelta));
    }

    @Override
    public void onDamage(DamageType type, Entity source, float amount, boolean bypassesArmor) {
        if (getWorld().isClient || source == null || !source.isPlayer()) {
            return;
        }
        Player player = source.asPlayer();
        if (player.isCrouching()) {
            BoatDefinition definition = getDefinition();
            if (definition != null) {
                getWorld().dropItem(ItemBoat.stackFor(definition), getPosition());
            } else {
                getWorld().dropItem(new ItemStack(BoatItems.BOAT, 1), getPosition());
            }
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
