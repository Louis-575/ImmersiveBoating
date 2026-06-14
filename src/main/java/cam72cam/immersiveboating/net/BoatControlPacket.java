package cam72cam.immersiveboating.net;

import cam72cam.immersiveboating.entity.BoatEntity;
import cam72cam.mod.net.Packet;
import cam72cam.mod.serialization.TagField;

public class BoatControlPacket extends Packet {
    @TagField
    private BoatEntity boat;

    @TagField
    private double throttleInput;

    @TagField
    private double rudderInput;

    public BoatControlPacket() {
    }

    public BoatControlPacket(BoatEntity boat, double throttleInput, double rudderInput) {
        this.boat = boat;
        this.throttleInput = throttleInput;
        this.rudderInput = rudderInput;
    }

    @Override
    protected void handle() {
        if (boat != null) {
            boat.setDriverInput(getPlayer(), throttleInput, rudderInput);
        }
    }
}
