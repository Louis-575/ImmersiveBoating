# Immersive Boating

Immersive Boating is a UMC-based Minecraft mod for British-style canal boats and barges.

The first development slice contains:

- JSON-defined boats.
- OBJ model loading for boat hulls.
- A spawn item for each loaded boat definition.
- A ridable boat entity that floats on water and can be steered by the driver.

## Boat assets

Boat definitions live in `src/main/resources/assets/immersiveboating/boats`.
The `boats.json` file is the index; a boat JSON is only loaded if its ID is listed there.

Boat OBJ models live in `src/main/resources/assets/immersiveboating/models/boats`.

Use the IR modelling convention for boat assets:

- X is the length of the boat.
- The bow/front points toward negative X.
- Z is up in the modelling/export convention.
- Put the centreline across the width at 0.
- Put the middle of the boat length around X = 0.
- Put the lowest point of the hull/keel at Z = 0.
- The waterline should be around `draft_m` above the hull bottom.

By default the renderer assumes a Z-up OBJ and rotates it into Minecraft's Y-up world. If a test model is already exported Y-up, add this to that boat JSON:

```json
"model_up_axis": "y"
```

Boat JSON uses IR-style logical positions rather than raw Minecraft entity offsets. For `driver_seat`:

- `x` is along the boat length; negative is bow/front and positive is stern/rear.
- `y` is upward.
- `z` is across the boat width.

For example, a stern driver position 1 m behind the model centre and 1 m above the hull bottom is:

```json
"driver_seat": {
  "x": 1.0,
  "y": 1.0,
  "z": 0.0
}
```

The first-pass boat controls use persistent throttle and rudder settings:

- W increases throttle toward +100%.
- S decreases throttle toward -100%, giving reverse thrust.
- A/D change the rudder angle between -90 and +90 degrees.

The HUD shows throttle, rudder angle, and speed while riding a boat.

Rudder physics can be tuned per boat:

```json
"rudder_position": {
  "x": 1.9,
  "y": 0.25,
  "z": 0.0
},
"rudder_area_m2": 0.2
```

Run `java -jar UMCSetup.jar 1.12.2-forge` to regenerate the local build target, or swap the target for another UMC-supported Minecraft loader/version.
