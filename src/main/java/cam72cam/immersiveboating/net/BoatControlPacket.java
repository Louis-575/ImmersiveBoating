package cam72cam.immersiveboating.net;

import cam72cam.immersiveboating.entity.Boat;
import cam72cam.mod.net.Packet;
import cam72cam.mod.serialization.TagField;

public class BoatControlPacket extends Packet {
    @TagField
    private Boat boat;

    @TagField
    private double throttleInput;

    @TagField
    private double rudderInput;

    public BoatControlPacket() {
    }

    public BoatControlPacket(Boat boat, double throttleInput, double rudderInput) {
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
