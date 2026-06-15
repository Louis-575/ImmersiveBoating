# Immersive Boating

Immersive Boating is a UMC-based Minecraft mod for boats and barges. Based on [Immersive Railroading](https://github.com/TeamOpenIndustry/ImmersiveRailroading).

The first development slice contains:

- JSON-defined boats.
- OBJ model loading for boat hulls.
- A spawn item for each loaded boat definition.
- A ridable boat entity that floats on water and can be steered by the driver.

## Boat assets

Boat definitions live in `src/main/resources/assets/immersiveboating/boats`.
The `boats.json` file is the index; a boat JSON is only loaded if its ID is listed there.

Boat OBJ models live in `src/main/resources/assets/immersiveboating/models/boats`.

Use IR-style modelling convention for boat assets:

- X is the length of the boat.
- The bow/front points toward negative X.
- Y is up in the exported OBJ. This matches Blender's default OBJ export, even though Blender's modelling viewport is Z-up.
- Put the centreline across the width at 0.
- Put the middle of the boat length around X = 0.
- Put the lowest point of the hull/keel at Y = 0.
- The waterline should be around `draft_m` above the hull bottom.

Example boat JSON:

```json
{
  "name": "Wooden Boat",
  "model": "immersiveboating:models/boats/wooden_boat/wooden_boat.obj",
  "model_scale": 1.0,
  "length_m": 4.0,
  "width_m": 2.0,
  "height_m": 0.8,
  "draft_m": 0.3,
  "weight_kg": 2000,
  "horsepower": 10,
  "fuel_capacity_l": 180,
  "max_speed_kph": 6.4,
  "power_type": "diesel",
  "passenger_seats": 2,
  "cargo_slots": 27,
  "cargo_capacity_kg": 6000,
  "driver_seat": {
    "x": 1.0,
    "y": 0.3,
    "z": 0.0
  },
  "rudder_position": {
    "x": 1.9,
    "y": 0.25,
    "z": 0.0
  },
  "rudder_area_m2": 0.2
}
```

Run `java -jar UMCSetup.jar 1.12.2-forge` to regenerate the local build target, or swap the target for another UMC-supported Minecraft loader/version.
