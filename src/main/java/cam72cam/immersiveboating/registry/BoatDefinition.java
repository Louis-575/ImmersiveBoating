package cam72cam.immersiveboating.registry;

import cam72cam.immersiveboating.ImmersiveBoating;
import cam72cam.mod.math.Vec3d;
import cam72cam.mod.resource.Identifier;
import com.google.gson.JsonObject;

public class BoatDefinition {
    private final String id;
    private final String name;
    private final Identifier model;
    private final double modelScale;
    private final String modelUpAxis;
    private final double lengthMeters;
    private final double widthMeters;
    private final double heightMeters;
    private final double draftMeters;
    private final double weightKg;
    private final double horsepower;
    private final double maxSpeedKph;
    private final int passengerSeats;
    private final int cargoSlots;
    private final double cargoCapacityKg;
    private final int fuelCapacityLitres;
    private final String powerType;
    private final Vec3d driverSeatOffset;
    private final Vec3d rudderOffset;
    private final double rudderAreaSqMeters;

    public BoatDefinition(String id, JsonObject json) {
        this.id = id;
        this.name = getString(json, "name", id);
        this.model = new Identifier(getString(json, "model", ImmersiveBoating.MODID + ":models/boats/wooden_boat/wooden_boat.obj"));
        this.modelScale = getDouble(json, "model_scale", 1);
        this.modelUpAxis = getString(json, "model_up_axis", "y");
        this.lengthMeters = getDouble(json, "length_m", 14.3);
        this.widthMeters = getDouble(json, "width_m", 2.08);
        this.heightMeters = getDouble(json, "height_m", 1.5);
        this.draftMeters = getDouble(json, "draft_m", 0.55);
        this.weightKg = getDouble(json, "weight_kg", 8000);
        this.horsepower = getDouble(json, "horsepower", 18);
        this.maxSpeedKph = getDouble(json, "max_speed_kph", 6.4);
        this.passengerSeats = getInt(json, "passenger_seats", 2);
        this.cargoSlots = getInt(json, "cargo_slots", 27);
        this.cargoCapacityKg = getDouble(json, "cargo_capacity_kg", 6000);
        this.fuelCapacityLitres = getInt(json, "fuel_capacity_l", 180);
        this.powerType = getString(json, "power_type", "diesel");
        this.driverSeatOffset = modelToMountOffset(readVec(json, "driver_seat", new Vec3d(4.6, 0.65, 0)));
        this.rudderOffset = modelToMountOffset(readVec(json, "rudder_position", new Vec3d(lengthMeters / 2.0, draftMeters * 0.5, 0)));
        this.rudderAreaSqMeters = getDouble(json, "rudder_area_m2", Math.max(0.15, widthMeters * draftMeters * 0.25));
    }

    public String id() {
        return id;
    }

    public String name() {
        return name;
    }

    public Identifier model() {
        return model;
    }

    public double modelScale() {
        return modelScale;
    }

    public String modelUpAxis() {
        return modelUpAxis;
    }

    public double lengthMeters() {
        return lengthMeters;
    }

    public double widthMeters() {
        return widthMeters;
    }

    public double heightMeters() {
        return heightMeters;
    }

    public double draftMeters() {
        return draftMeters;
    }

    public double weightKg() {
        return weightKg;
    }

    public double horsepower() {
        return horsepower;
    }

    public double maxSpeedBlocksPerTick() {
        return maxSpeedKph / 3.6 / 20.0;
    }

    public double accelerationBlocksPerTick() {
        if (horsepower <= 0) {
            return 0.0006;
        }
        double acceleration = horsepower / Math.max(1000, weightKg) * 0.35;
        return clamp(acceleration, 0.0006, 0.020);
    }

    public double turnDegreesPerTick() {
        return clamp(120.0 / Math.max(5, lengthMeters), 1.2, 5.0);
    }

    public int passengerSeats() {
        return passengerSeats;
    }

    public int cargoSlots() {
        return cargoSlots;
    }

    public double cargoCapacityKg() {
        return cargoCapacityKg;
    }

    public int fuelCapacityLitres() {
        return fuelCapacityLitres;
    }

    public String powerType() {
        return powerType;
    }

    public Vec3d rudderOffset() {
        return rudderOffset;
    }

    public double rudderAreaSqMeters() {
        return rudderAreaSqMeters;
    }

    public Vec3d seatForIndex(int index) {
        if (index <= 0) {
            return driverSeatOffset;
        }
        double side = index % 2 == 0 ? -0.45 : 0.45;
        double z = driverSeatOffset.z + 0.7 + index * 0.45;
        return new Vec3d(side, driverSeatOffset.y, z);
    }

    private static Vec3d modelToMountOffset(Vec3d modelPosition) {
        return new Vec3d(modelPosition.z, modelPosition.y, -modelPosition.x);
    }

    private static String getString(JsonObject json, String key, String fallback) {
        return json.has(key) ? json.get(key).getAsString() : fallback;
    }

    private static int getInt(JsonObject json, String key, int fallback) {
        return json.has(key) ? json.get(key).getAsInt() : fallback;
    }

    private static double getDouble(JsonObject json, String key, double fallback) {
        return json.has(key) ? json.get(key).getAsDouble() : fallback;
    }

    private static Vec3d readVec(JsonObject json, String key, Vec3d fallback) {
        if (!json.has(key) || !json.get(key).isJsonObject()) {
            return fallback;
        }
        JsonObject obj = json.getAsJsonObject(key);
        return new Vec3d(
                getDouble(obj, "x", fallback.x),
                getDouble(obj, "y", fallback.y),
                getDouble(obj, "z", fallback.z)
        );
    }

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }
}
