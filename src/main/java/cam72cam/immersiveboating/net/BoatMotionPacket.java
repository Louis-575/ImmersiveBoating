package cam72cam.immersiveboating.net;

import cam72cam.immersiveboating.entity.Boat;
import cam72cam.mod.math.Vec3d;
import cam72cam.mod.net.Packet;
import cam72cam.mod.serialization.TagField;

public class BoatMotionPacket extends Packet {
    @TagField
    private Boat boat;

    @TagField
    private Vec3d position;

    @TagField
    private Vec3d velocity;

    @TagField
    private float yaw;

    @TagField
    private double throttle;

    @TagField
    private double rudderAngleDegrees;

    @TagField
    private double yawVelocityDegreesPerTick;

    public BoatMotionPacket() {
    }

    public BoatMotionPacket(Boat boat) {
        this.boat = boat;
        this.position = boat.getPosition();
        this.velocity = boat.getBoatVelocity();
        this.yaw = boat.getRotationYaw();
        this.throttle = boat.getThrottle();
        this.rudderAngleDegrees = boat.getRudderAngleDegrees();
        this.yawVelocityDegreesPerTick = boat.getYawVelocityDegreesPerTick();
    }

    @Override
    public void handle() {
        if (boat != null && position != null && velocity != null) {
            boat.applyRemoteMotion(position, velocity, yaw, throttle, rudderAngleDegrees, yawVelocityDegreesPerTick);
        }
    }
}
