package cam72cam.immersiveboating.net;

import cam72cam.immersiveboating.entity.BoatEntity;
import cam72cam.mod.math.Vec3d;
import cam72cam.mod.net.Packet;
import cam72cam.mod.serialization.TagField;

public class BoatMotionPacket extends Packet {
    @TagField
    private BoatEntity boat;

    @TagField
    private Vec3d position;

    @TagField
    private Vec3d velocity;

    @TagField
    private float yaw;

    public BoatMotionPacket() {
    }

    public BoatMotionPacket(BoatEntity boat) {
        this.boat = boat;
        this.position = boat.getPosition();
        this.velocity = boat.getVelocity();
        this.yaw = boat.getRotationYaw();
    }

    @Override
    public void handle() {
        if (boat != null && position != null && velocity != null) {
            boat.applyRemoteMotion(position, velocity, yaw);
        }
    }
}
